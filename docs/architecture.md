# Arquitectura de Nyx — estado actual

> Documento vivo: describe **lo que hay en el repo ahora**. Última revisión completa:
> **5 oct 2026** (plan 6.2), sobre la build que lleva el doble ratchet (DB v9).
>
> Dónde está el resto: el **porqué** del transporte descentralizado (rendezvous, DHT, relay,
> buzón) en [PLAN-senalizacion-descentralizada.md](PLAN-senalizacion-descentralizada.md),
> escrito para Krypta y vigente salvo los IDs de protocolo; el **plan de producto** en
> [PLAN-NYX.md](PLAN-NYX.md); el diseño criptográfico heredado de Krypta en
> [krypta/](krypta/) (ratchet, buzón ciego, especificación del protocolo, modelo de
> seguridad); el motor de avatar en [avatar/INTEGRACION-NYX.md](avatar/INTEGRACION-NYX.md); la
> operación de los nodos en [../infra/nyx-node/OPERACION.md](../infra/nyx-node/OPERACION.md) y
> la moderación en [../infra/nyx-node/MODERACION.md](../infra/nyx-node/MODERACION.md).
> El historial de cómo se llegó a cada pieza vive en `CLAUDE.md` y en git, no aquí.

## Resumen

Nyx es una app Android (Kotlin + Jetpack Compose) para **conocer gente, solo 18+**, construida
sobre el transporte P2P cifrado de Krypta, su proyecto hermano. Hay dos superficies con
régimen de privacidad opuesto:

| Superficie | Qué viaja | Quién lo ve |
|---|---|---|
| **Conversación** (texto, fotos, archivos, notas de voz, llamadas) | Cifrado de extremo a extremo, con secreto hacia adelante | Solo los dos extremos |
| **Tablón** (tarjeta: apodo, edad, intereses, bio, avatar dibujado) | **En claro**, a propósito: ser descubrible es su función | Los nodos y cualquier usuario, 48 h como máximo |

La regla que une las dos es el **doble consentimiento**: un "me interesa" recibido nunca abre
la conversación (`Like.canMessage`); solo el match la abre, y al cerrarse crea el contacto.

No hay servidor central de conversaciones ni cuentas. La identidad es un par Ed25519 en el
teléfono; el **PeerID** es su clave pública. La infraestructura son **dos nodos** propios
(go-libp2p) que hacen de bootstrap de la DHT, relay, buzón, wake, tablón, bandeja de likes y
buzón de denuncias.

## Módulos Gradle

| Módulo | Namespace | Responsabilidad |
|--------|-----------|-----------------|
| `:app` | `chat.neto.nyx` | UI Compose, ViewModels, servicio en primer plano, avisos, motores de audio/vídeo, `AvatarRenderer`, preferencias de producto (`AgeGate`, `MyProfilePrefs`, `BoardNames`, `AppLock`, `ThemePreference`) |
| `:core` | `chat.neto.nyx.core` | Dominio puro: interfaces, modelos y la lógica de decisión que merece test en JVM (`LikeState`, `ReportDraft`, `BoardCard`, la mitad Android-free del avatar) |
| `:data` | `chat.neto.nyx.data` | Room sobre **SQLCipher** (v10, abierta en la primera consulta: `DeferredOpenHelperFactory`), DAOs, migraciones, repositorios, clave de la base envuelta por el Keystore |
| `:native-bridge` | `chat.neto.nyx.nativebridge` | `Libp2pNode`: envoltorio Kotlin sobre el AAR gomobile de go-libp2p; identidad (`IdentityStore` + `KeystoreKeyWrapper`) |
| `:p2p-signaling` | `chat.neto.nyx.p2p` | Orquestación: `ChatService` (cifrar → persistir → enviar / recibir → abrir → persistir) y sus piezas `Outbox`, `FileTransfer`, `ReadReceipts`, `CapabilityNegotiator`, `WanLoop`, `ContactService`, `DiagnosticsLog`; `CallService`, `LikeService`, `BoardService`, `ReportService`, ratchet, rendezvous, cifrado, sobres, respaldo |

```
:app ──► :core, :data, :p2p-signaling, :native-bridge
:p2p-signaling ──► :core, :native-bridge
:data ──► :core
:native-bridge ──► :core
```

Las **interfaces** viven en `:core` y las implementaciones se inyectan con Hilt (`@Binds`/
`@Provides` en `SingletonComponent`), así que cada pieza se prueba en JVM con fakes. El criterio
para repartir código entre `:core` y `:app` es **qué necesita Android**, porque eso decide dónde
se puede probar: lo que puede vivir sin `android.*` va a `:core` y se cubre con
`testDebugUnitTest`.

## Identidad y claves

- **Identidad**: Ed25519 generada en el primer arranque. `IdentityStore` la guarda **envuelta
  con una clave AES del Android Keystore** (pref `ed25519_wrapped`); una copia en claro de una
  build antigua se migra sola al primer arranque.
- **Secreto por contacto**: X25519 ECDH entre tu privada (convertida de Ed25519) y la pública
  embebida en el PeerID del contacto (`Libp2pKeyExchange` → `Bridge.sharedSecretFor`). Por eso
  dar de alta a alguien solo pide su PeerID. **No se guarda**: `RoomContactRepository` lo
  deriva al leer (desde la v6), porque el valor almacenado bastaba para descifrar todo el
  historial.
- **Anti-MITM**: el intercambio no tiene MITM en la matemática; el único vector es sustituir el
  PeerID en el canal por el que se comparte. `SafetyNumber` (60 dígitos de
  `SHA-256(dominio ‖ PeerID menor ‖ PeerID mayor)`, simétrico) y el QR `nyx:verify:<PeerID>`
  lo cubren; `Contact.verified` lo recuerda.
- **Respaldo**: `IdentityBackup` → archivo `.nybk` = `"NYXB1" ‖ salt ‖ nonce ‖ AES-256-GCM`,
  clave PBKDF2-HMAC-SHA256 (310 000 iteraciones) de la frase del usuario, magic como AAD. Lleva
  la identidad y la lista de contactos; los secretos se re-derivan al importar. La identidad
  importada rige al reiniciar el proceso. `allowBackup="false"`: no hay copia en Google Drive.

## Conversación: de la tecla al otro teléfono

### Sobres
`MessageEnvelope` es el formato de aplicación **dentro** del cifrado: cabecera por líneas +
cuerpo binario. Tipos:

| Tipo | Uso |
|---|---|
| `T` / `I` | Texto / imagen en línea (≤58 KiB, JPEG o WebP si tiene alfa) |
| `F` / `K` | Meta / trozo (48 KiB) de archivo; también notas de voz y GIF |
| `R` | Acuse de lectura |
| `C` | Señal de llamada (invite/accept/reject/hangup/busy + clave de llamada) |
| `V` | Anuncio de versión de protocolo del emisor |
| `Y` | Respuesta a un mensaje; **solo puede envolver contenido**, nunca un `L` |
| `L` | "Me interesa" (`L\n<ts>`): sin id ni cuerpo; único sobre aceptado de desconocidos |
| `D` | Descriptor local de archivo; no viaja |

### Cifrado y secreto hacia adelante
- **Doble ratchet por épocas** (`Ratchet`, función pura; `RatchetSessions`, con el
  almacenamiento): la época 0 se deriva del secreto de la pareja, así que cualquiera escribe
  primero sin ronda previa; cada mensaje propone la clave de la época siguiente y se avanza en
  cuanto se tienen las dos públicas. Clave por mensaje de un solo uso, privada de época borrada
  tras derivar su raíz. Diseño y desviaciones respecto a Signal en
  [krypta/DISENO-ratchet.md](krypta/DISENO-ratchet.md).
- **Dos garantías viven en `RatchetSessions`**: el guardado del mensaje va **dentro de la misma
  transacción** que el avance del ratchet (si no, una reentrega del buzón sería indescifrable),
  y hay **exclusión por conversación** (sin ella, dos envíos cruzados reutilizaban clave y nonce
  de AES-GCM).
- **Se enciende por contacto**: el sobre `V` anuncia la versión de cada lado
  (`contacts.peerProtocol`, nunca baja). Con quien no ha anunciado, la clave sigue siendo la
  estática `HKDF(secreto, …)` de `AesGcmMessageCipher`. `ChatService.RATCHET_SEND` es el
  interruptor de emergencia.
- **Relleno** (`Padding`): tramos de 160 B (≤4 KiB) y 1 KiB (≤64 KiB) dentro del cifrado, para
  que el nodo no distinga un acuse de un "hola" por el tamaño.

### Transporte
1. **Directo**: stream `/nyx/msg/1.1.0` al PeerID del contacto (admite conexiones por relay,
   `WithAllowLimitedConn`). El receptor **guarda y luego contesta un acuse de 1 byte**; solo con
   ese acuse queda `SENT`. Con un móvil anterior se negocia `/nyx/msg/1.0.0`, sin acuse. La
   lectura entrante está acotada a 1 MiB. (O-7 de la auditoría de Krypta del 12 oct 2026,
   portado el 14 dic 2026: antes un fallo al guardar en el receptor perdía el mensaje en
   silencio.)
2. **Buzón** si el directo falla: depósito en el **primer nodo que acepte**. Con contactos en
   protocolo ≥ 2 es **ciego** (`/nyx/mbx/put/2.0.0`): se deposita bajo
   `MailboxLabel = HKDF(secreto, "nyx-mbx:" ‖ semana ‖ sentido)`, sin PeerID de remitente ni de
   destinatario en el disco del nodo; se retiran dos etiquetas por contacto (semana actual y
   anterior). Con los demás, v1 (`to` = PeerID). Diseño en
   [krypta/DISENO-buzon-ciego.md](krypta/DISENO-buzon-ciego.md).
3. **Wake**: el nodo avisa por `/nyx/wake/2.0.0` al instante del depósito y el teléfono retira.
   El registro v2 incluye etiquetas **y el PeerID**: sin lo segundo, un like (que va por PeerID)
   no despertaría al móvil.
4. Si directo y buzón fallan, el mensaje queda `FAILED` y se puede reintentar (mismo id).

**Recepción**: todo entra por `ChatService.onReceived`. El buzón **y el directo** son
**ack-tras-persistir** (procesadores síncronos desde el hilo Go; solo se confirma lo que se
guardó, y un error de persistencia se propaga en vez de tragarse como "no abre"). **Una sola
retirada a la vez**: el wake, el ciclo WAN y el latido la piden por separado y `fetchMailbox` las
pone en serie con un `Mutex` (la bandeja de likes va dentro, con el mismo disparador); en
paralelo cada una bajaba el mismo lote (Krypta, 18 oct 2026). Un archivo del buzón lleva la hora
de depósito del sobre que lo completa, y una llamada perdida la del invite, acotada a los 7 días
del buzón. Un sobre
**definitivamente** descartado (bloqueado, etiqueta rota, limitado) también se ack'ea para no
crear un bucle de reentrega. Un remitente que no es contacto se descarta, salvo un `L`, que va
a `LikeService`.

**En reposo**: la base es SQLCipher, con la frase envuelta por el Keystore (`nyx_db` prefs;
abrir siempre con `SqlCipher.openHelperFactory`). `messages.payload` guarda el sobre en claro
**dentro** de la base cifrada, porque con ratchet la clave de cada mensaje ya no existe tras
usarla. Los adjuntos van cifrados en disco (`FileVault`); `DiskFileStore` reensambla trozos
con staging atómico en disco y nunca borra fuera de su directorio.

### Llamadas
`CallService` (`:p2p-signaling`): señalización por sobres `C` por el camino de mensajes;
medios por `/nyx/call/1.0.0` (audio, framing uint16) y `/nyx/video/1.0.0` (vídeo, uint32, tope
1 MiB), cada uno con hello cifrado. Clave de llamada negociada en el `C` (cae a
`HKDF(secreto, callId)` con clientes antiguos). Audio: `MediaCodecAudioEngine` (Opus 48 kHz o
AMR-WB, códec anunciado en banda con `H` y **reanunciado cada ~2 s**). Vídeo: Camera2 → H.264
320×240 / 12 fps / 250 kbps, descarte por GOP bajo congestión. Sin WebRTC ni TURN: el relay del
nodo y DCUtR hacen la travesía de NAT.

## Red

- **Bootstrap**: `Libp2pNode.DEFAULT_BOOTSTRAP` = dos líneas, **el orden es la política**:
  `nyx.neto.chat` (Vultr São Paulo) y `nyx2.neto.chat` (InterServer Secaucus), ambas
  `/dns4/…/tcp/4001/p2p/<PeerID>`. Van por nombre para poder mover una caja sin publicar otra
  versión; la seguridad la da el `/p2p/<PeerID>`. Los registros DNS van en **nube gris**.
- **Multi-nodo** (en el puente Go): la DHT conecta a todos y basta con uno; `ReserveRelay` en
  todos; `MailboxPut`, `LikePut`, `PublishCard` y `SendReport` al **primero que acepte**;
  `MailboxFetch` y `QueryBoard` **drenan todos** y fusionan; `DeleteCard` va a todos y **falla
  si uno falla** (si no, la tarjeta seguiría pública en ese nodo); wake con un stream por nodo.
- **Rendezvous** por contacto: `HKDF(secreto, "nyx-rdv:" + fecha)`, rota a diario y no es
  enumerable sin el secreto. Lo recorre `ChatService.wanLoop`, auto-reparable, cada 30 s sin
  wake y cada 3 min con wake.
- **ConnectionGater** (`gater.go`): solo pueden abrirnos conexión **los contactos y los
  nodos**. Con una tarjeta pública tu PeerID es público, y sin el gater cualquiera podía
  sacarte la IP forzando hole punching. Las salidas no se filtran.
- `dial_ranker.go` y `conn_prune.go` (heredados de Krypta) dan preferencia a la vía directa
  frente a `wss` y cierran WebSockets redundantes; hoy el bootstrap de Nyx solo tiene TCP
  directo, así que solo entran en juego si se añade una dirección `wss`.
- **mDNS** es opt-in (Ajustes › Red local); el producto es WAN.

## Producto de citas

### Tablón (`BoardService` + nodo `board.go`)
- **Formato** `BoardCard` (`:core`): binario propio `P1`, no JSON (el avatar ≤58 KiB crecería
  un 35 % en base64 y `org.json` es un stub en tests JVM). Campos: apodo, edad mín./máx.,
  intereses, bio y avatar, más una línea reservada **siempre vacía** (la propina descartada,
  ver [MONETIZACION.md](MONETIZACION.md): se escribe vacía y se tira al leer). El PeerID **no** va dentro: lo fija
  el nodo desde la identidad del stream, así que nadie publica en nombre de otro y `delete`
  solo puede borrar la propia. El apodo se sanea al serializar y el lector recorta a los topes
  (la tarjeta puede venir de un cliente que no es el nuestro).
- **Nodo**: `/nyx/board/{publish,query,delete}/1.0.0`, `boarddir/<categoría>/<peerId>.json`,
  **una tarjeta viva por autor y categoría** (republicar sobrescribe), tope 96 KiB, ≤5000 por
  categoría, **TTL 48 h** comprobado también al leer. La categoría se valida con
  `^[a-z0-9_-]{1,32}$` porque es un nombre de directorio. La app usa `citas`.
- **Filtrado en el cliente**: tu propia tarjeta y las de bloqueados. El nodo no sabe quién
  pregunta y no se le cuenta.
- `DiscoveryTopic` (`HKDF("nyx-discover-v1", categoría)`, separado del espacio del rendezvous)
  existe con tests pero **hoy no lo usa la producción**: el tablón consulta la categoría
  directamente al nodo.
- **UI**: `DiscoveryScreen`/`DiscoveryViewModel` (estados `Vacío` y `Error` separados: uno se
  resuelve esperando, el otro reintentando); `ProfileEditorScreen` edita en local y publica una
  **instantánea** con un botón aparte; la primera publicación exige `TermsScreen`.

### Me interesa y match (`LikeService` + nodo `like.go`)
- Envío: sobre `L` cifrado a la pareja (ECDH desde el PeerID: una etiqueta GCM válida ya prueba
  quién lo cifró) → `/nyx/like/put/1.0.0`. **Almacén y cuota propios**, no los del buzón: si
  compartieran cuota, un abusador llenaría tu buzón de likes y bloquearía tus mensajes reales.
  Clave `<to>/<from>.json`, una viva por emisor; TTL 30 días; ≤500 pendientes.
- Recepción: `LikeService` existe aparte de `ChatService` porque `onReceived` exige contacto y
  un like viene por definición de un desconocido. **Rate limit 5/hora por emisor antes de
  derivar el X25519** (lo caro), secretos en LRU, limitador con techo de claves.
- **Estado**: `LikeState` (`:core`, puro) sobre la tabla `likes`. Cada dispositivo detecta el
  match por su cuenta con los dos likes unidireccionales; `matchedAt` se fija una vez.
- **Match**: lo observa `IncomingNotifier` (no un ViewModel: el like que cierra puede llegar
  con la app muerta) y crea el contacto (`addContact` es idempotente; con un bloqueado falla:
  el bloqueo gana al match). `BoardNames` guarda el apodo de la tarjeta **antes** de enviar el
  like, porque el `L` no lleva nombre.
- La tarjeta muestra cuatro estados distintos: "Me interesa", "Le has dicho que te interesa",
  "Le interesas · corresponder" y "Match · abrir conversación".

### Bloquear y denunciar
- **Bloqueo** (`blocked_peers`, local y silencioso): un único guard al principio de
  `ChatService.onReceived` corta mensajes, archivos, acuses **y llamadas** (las señales de
  llamada son sobres `C` del mismo embudo); con buzón ciego se comprueba contra el contacto
  resuelto por etiqueta. `CallService.onInvite` repite el chequeo como defensa en profundidad.
  `addContact` rechaza un PeerID bloqueado; `BoardService` oculta su tarjeta;
  `ChatViewModel.blockContact` cuelga una llamada en curso. Se conserva contacto e historial,
  porque la denuncia los necesita.
- **Denuncia**: `ReportDraft` (`:core`) → `ReportService` → `SealReport`/`SendReport` (Go) →
  `/nyx/report/1.0.0` → `nyx-report decrypt` en la máquina del operador. Sellada a la **clave
  X25519 del operador** (pública compilada en el APK; privada en `~/keys/nyx-operator/`, nunca
  en el VPS) con **clave efímera** del emisor. El nodo ve quién la entregó, y lo usa para
  limitar. Tres reglas con test: **bloquear antes de enviar**, pase lo que pase; el fragmento
  de conversación es **la única excepción al E2EE** (`includeExcerpt = false` por defecto,
  solo texto); un fallo de entrega **devuelve el texto** para exportarlo en local.
- **Expulsión**: `banned.txt` por caja, releído al cambiar su mtime, aplicado al publicar,
  **al consultar** y en el barrido. Como el cliente pasa al siguiente nodo si uno rechaza,
  `nyx-report ban` escribe en **todas** las cajas. No hay protocolo de administración: se opera
  por SSH.

### Edad y términos
`AgeGate` (pref en `nyx_settings`, decisiones puras en `AgeGateTest`): autodeclaración 18+
como **primera rama del `when` de `NyxApp`**, por encima incluso de una llamada entrante y del
bloqueo de la app; rechazar cierra la app. Los términos van con versión (`TERMS_VERSION`,
comparación `>=`) y bloquean la **primera publicación**, no el primer arranque.

### Avatar
- **Motor**: texto → atributos → **dibujo vectorial por código**, sin modelo ni red (18–20 ms a
  256 px en el TECNO). Geometría, paleta, atributos, parser, vocabulario y el filtro adulto
  **RF-09** (`AvatarPrompt`) en `:core/avatar/`; solo `AvatarRenderer` en `:app`. Gemelo en
  Python en `tools/avatar/`.
- **`AvatarIdentity`**: avatar por defecto derivado **solo** del PeerID
  (`SHA-256("nyx-avatar-v1" ‖ contador ‖ PeerID)`, vocabularios ponderados, reglas de contraste
  pelo/piel). Reduce la superficie de RF-09 y no se puede falsificar escribiendo una
  descripción. **No es verificación**: ~9 bits perceptibles a 40 dp y generar un PeerID
  parecido cuesta menos de un segundo. Eso es trabajo del número de seguridad.
- En el tablón **no hay fotos**: la imagen de la tarjeta siempre es un avatar dibujado,
  comprimido con `ImageCodec.compress(Bitmap)`.

## Aplicación Android

- **Servicio en primer plano** `NyxForegroundService` (`specialUse`, y `|microphone` durante
  una llamada; `START_STICKY`): mantiene el nodo y el wake con la app cerrada. Lo apoyan
  `BootReceiver`, `HeartbeatReceiver` (alarma `setAndAllowWhileIdle` ~2 min → `pollOnce`, que cabe en 45 s bajo un wake lock de 55 s; la
  red de seguridad cuando el OEM suspende la red con la pantalla apagada), un `WifiLock` y
  `kickWan()` en cada cambio de red.
- **Avisos**: los posee `IncomingNotifier`, enganchado desde `NyxApplication.onCreate` (existe en
  **cualquier** arranque del proceso, también uno revivido solo por la alarma) mediante ganchos
  directos de `ChatService`, no un `SharedFlow`. `NyxNotifications`: `MessagingStyle` por
  contacto, `CallStyle` con `setFullScreenIntent` (único uso) para llamadas, canal de servicio
  sin badge. Se calla solo la conversación que estás mirando. **Contenido de los avisos**
  (`NotificationPrivacy`, Ajustes): Todo / Solo nombre / Nada; con el bloqueo de la app nunca
  se enseña el texto, y la versión de la pantalla de bloqueo no lleva nombre ni texto. El aviso
  de match lo respeta también (con «Nada» no dice con quién).
- **ViewModels**: `ChatViewModel` (lista, chat, bloqueo y denuncia), `CallViewModel` (llamada),
  `SettingsViewModel` (identidad, nodos, copia, diagnóstico), más `DiscoveryViewModel` y
  `ProfileViewModel`. El chat carga **por tramos de 100** (`observeRecent`) y salta a una cita
  antigua ampliando la ventana (`windowToInclude`).
- **Navegación por estado** en `NyxApp` (`ui/NyxApp.kt`; la pantalla de chat en `ui/ChatScreens.kt` y la burbuja en `ui/MessageBubble.kt`), por orden de prioridad: puerta de
  edad → llamada en curso → bloqueo de la app → chat abierto → Ayuda → perfil → tablón →
  Bloqueados → Ajustes → lista de conversaciones. Ayuda y Bloqueados van antes que Ajustes
  para que "atrás" vuelva a Ajustes cuando se abrieron desde allí.
- **`FLAG_SECURE` solo en el chat** (`SecureScreenEffect`); la captura propia
  (`ScreenSecurity.captureToGallery`) dibuja la vista sobre un `Canvas` por software, no con
  `PixelCopy`, que saldría en negro.
- **Bloqueo de la app** (`AppLock`, `BiometricPrompt` del framework, `BIOMETRIC_WEAK |
  DEVICE_CREDENTIAL`): Nyx no guarda ningún secreto de desbloqueo.
- **Tema**: paleta M3 índigo/ciruela/oro rosado generada con `tools/nyx-palette.py` (rotación de
  tono en CIELAB LCh sobre la base de M3); claro/oscuro/sistema con `ThemePreference`.
- **Chat** (portado de Krypta `d820f5f`, 14 dic 2026): burbuja con cola en triángulo en todas
  (`BubbleShape`), foto/GIF a sangre con la hora encima (`MediaShape`), y la recibida con colores
  propios del chat (`ui/theme/ChatColors.kt`, `LocalChatColors` en `NyxTheme`): los de Krypta con
  el matiz rotado a los neutros de aquí, mismos contrastes (relleno 1,80:1 y borde 3,36:1 en
  oscuro), sin tocar los roles M3 globales. **Fondo del chat**: cinco plantillas dibujadas con
  colores del tema (`ui/ChatWallpaperLayer.kt`), elegidas en Ajustes → Apariencia
  (`ui/ChatWallpaperPicker.kt`) y guardadas en `nyx_settings` (`ChatWallpaperPreference`, por
  defecto "Nyx": la luna del icono con candados, llaves y escudos; local, no va en la copia).

## Datos (`:data`)

`NyxDatabase` **v9**, `exportSchema` → `data/src/androidTest/assets/`. Tablas: `contacts`,
`messages`, `likes`, `blocked_peers`, `ratchet_sessions`, `ratchet_seen`.

| Migración | Cambio |
|---|---|
| 2→3, 3→4 | `verified`; índice `messages(conversationId, timestamp)` (heredadas) |
| 4→5 | Tablas `likes` y `blocked_peers` (Nyx) |
| 5→6 | Fuera `contacts.sharedSecret` (se deriva al leer) |
| 6→7 | Estado del ratchet y huellas de lo ya visto |
| 7→8 | `messages.ciphertext` → `payload` + `encrypted` (lo antiguo se convierte en segundo plano, `ChatService.unsealHistory`) |
| 8→9 | `contacts.peerProtocol` / `announcedProtocol` |

Destructiva solo desde la v1. **Cada cambio de esquema es una `Migration` + subir versión.**
`MigrationSqlTest` (JVM) compara el SQL con el esquema exportado; `MigrationTest`
(`:data:connectedDebugAndroidTest`, no destructivo) migra SQLite real.

## Puente Go (`native-bridge/libp2p/`)

go-libp2p **v0.48**, Go 1.26, compilado con `build-aar.sh` a `native-bridge/libs/nyx-p2p.aar`
(fuera de git, ~79 MB, 4 ABIs). Flags obligatorias: `-checklinkname=0` (por `wlynxg/anet`) y
páginas de **16 KB** (`-z,max-page-size=16384`, exigido por Play). Gradle no lo regenera:
tras tocar un `.go` hay que correr el script. Archivos: `bridge.go` (host, DHT, mensajería,
llamadas, buzón v1/v2, wake, relay), `board.go` (tablón y likes), `report.go` (sellado y envío
de denuncias), `gater.go`, `dial_ranker.go`, `conn_prune.go`. Solo tipos compatibles con
gomobile en la API; lo asíncrono va por interfaces de callback.

## Nodo (`infra/nyx-node/`)

Binario Go independiente, go-libp2p **v0.38 + Go 1.22** (fijado para poder compilarlo para la
Mac Catalina; interopera con los móviles en v0.48). Servicios, cada uno en su archivo:

| Archivo | Protocolos | Almacenamiento y límites |
|---|---|---|
| `main.go` | DHT servidor, `/nyx/msg/1.0.0` (sonda) | identidad `node.key` (PeerID estable) |
| `relay.go` | Circuit Relay v2 | 1 GiB por dirección y circuito, 6 h, 512 reservas (32 por IP, 512 por ASN: CGNAT móvil) |
| `mailbox.go` | `/nyx/mbx/{put,get}/{1,2}.0.0` | blob ≤64 KiB, ≤200 msgs / 5 MiB por destinatario, TTL 7 días, ack-para-borrar |
| `wake.go` | `/nyx/wake/{1,2}.0.0` | sin estado; ping cada 50 s |
| `board.go` | `/nyx/board/{publish,query,delete}/1.0.0` | tarjeta ≤96 KiB, ≤5000 por categoría, TTL 48 h |
| `like.go` | `/nyx/like/{put,get}/1.0.0` | cuota propia, ≤500 pendientes, TTL 30 días |
| `report.go` | `/nyx/report/1.0.0` + `banned.txt` | sobres opacos, TTL 180 días |

El nodo **no registra actividad por usuario** (solo imprime sus límites al arrancar), y
`deploy-vps.sh` deja el journal del sistema con retención de 30 días. Dos cajas en producción;
`check-nodes.sh` comprueba buzón, wake, relay, ida y vuelta y depósito ciego en cada una.
Herramientas: `cmd/nyx-report` (moderación sobre todas las cajas) y `cmd/peerid-check`
(verifica que un `node.key` respaldado deriva el PeerID correcto).

## Pruebas

- **JVM** (`./gradlew testDebugUnitTest`): 467 tests a 14 dic 2026. Cubren `ChatService`
  (entrega, ack, bloqueo, reintento, borrado), `CallService` (dos extremos en memoria),
  `LikeService`, `ReportService`, ratchet (propiedades y concurrencia), migraciones, avatar
  (incluido un golden generado con el gemelo Python) y los contenidos de la Ayuda.
- **Go**: `native-bridge/libp2p` y `infra/nyx-node` (`go test ./...`), con sondas opcionales
  contra los nodos vivos (`MBX_ADDR`, `WAKE_ADDR`) y `relay_test.go`, que falla con límites
  infinitos.
- **Instrumentados**: `:data:connectedDebugAndroidTest` es seguro. **`:app:connectedDebugAndroidTest`
  desinstala la app y borra la identidad**: solo en un emulador o tras exportar un `.nybk`.
- **En vivo**: lo que falta confirmar con dos teléfonos está en
  [PRUEBAS-PENDIENTES.md](PRUEBAS-PENDIENTES.md).

## Límites conocidos

- El nodo ve **metadatos**: IP, horario de conexión, que dos PeerID comparten rendezvous, y en
  el buzón v1 y los likes, remitente y destinatario. El buzón ciego quita el grafo social del
  disco, no de la conexión en vivo.
- Los trozos de archivo de 48 KiB siguen siendo reconocibles por tamaño (no hay tráfico de
  relleno).
- La edad es autodeclarada.
- Sin Telecom (`phoneCall`), sin adaptación de bitrate en vídeo, sin verificación en vivo de
  DCUtR en celular.
- Post-cuántico: pendiente (ver [SYNC-KRYPTA.md](SYNC-KRYPTA.md)).
