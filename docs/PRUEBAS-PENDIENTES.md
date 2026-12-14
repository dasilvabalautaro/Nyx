# Pruebas pendientes de verificación en vivo (Nyx)

> Lo que está **implementado y cubierto por tests** (JVM, Go o sondas) pero **todavía no se ha
> visto funcionar en teléfonos reales**. Rehecho desde cero el **5 oct 2026** (plan 6.7): todo
> lo anterior, incluidas las sesiones de Krypta de julio y el detalle de cómo se llegó a cada
> pendiente, está congelado en [PRUEBAS-HISTORICO.md](PRUEBAS-HISTORICO.md). Las referencias
> "(antes §N)" apuntan allí, igual que cualquier "PRUEBAS-PENDIENTES §N" citado en `CLAUDE.md`,
> el plan o un commit anterior a esa fecha.
>
> **Cómo se usa**: cada prueba lleva pasos y resultado esperado. Al cerrarla, se marca `[x]`
> con la fecha y se resume en [Ya verificado](#ya-verificado-en-nyx). Si algo falla, se anota
> qué pasó y qué decía el Diagnóstico, no solo "falló".

## Preparación de una sesión con dos móviles

- **El mismo build en los dos.** El del autor se actualiza con `./gradlew :app:installDebug`;
  el del segundo móvil es `~/Desktop/nyx-arm64-debug.apk` (`:app:assembleDebug -PslimAbi` y
  copiar `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`). Ambos van firmados con la
  **clave de depuración a propósito**: así se instala encima sin desinstalar, y desinstalar
  borra la identidad.
- **El móvil de Lucia sigue en el build del 2 sep** (a 5 oct 2026). Al actualizarlo verá una
  burbuja rara con el anuncio de versión `V` que el TECNO le mandó el 24 sep: no es un mensaje
  suyo. Después de actualizar, ya no vuelve a pasar.
- **Antes de instalar en un móvil con datos**, haz un `.nybk` (Ajustes → Copia de seguridad).
- **Leer el Diagnóstico en el TECNO** (el limitador de HiOS silencia el logcat de la app):
  Ajustes → Diagnóstico, o por adb:
  ```
  adb shell uiautomator dump /sdcard/ui.xml && adb shell cat /sdcard/ui.xml | grep -o 'text="[^"]*"'
  ```
- **Dentro de un chat `screencap` sale negro** (`FLAG_SECURE`): usa `uiautomator dump` o ⋮ →
  Capturar pantalla.
- Orden sugerido para una sesión: §1 → §2 → §3 → §4 → §5. Las §6–§8 se pueden hacer otro día.

---

## 1. Mensajería entre dos móviles con el doble ratchet — **PENDIENTE (2 móviles)**

*Plan 1.16 (antes §13.4–13.5) y porte del 24 sep (antes §18.1–18.3, §18.6).* Es lo que falta
para cerrar la Fase 1, y es la primera vez que el ratchet y el buzón ciego se ven entre dos
teléfonos (Krypta tampoco lo ha hecho).

1. - [ ] Tras un ciclo WAN (≤ 3 min), cada móvil tiene al otro con `peerProtocol ≥ 2`. En el
     Diagnóstico, el anuncio `V` sale **una** vez por contacto.
2. - [ ] Ida y vuelta: el emisor ve `enviado` → `entregado`, y `leído` cuando el otro abre el
     chat.
3. - [ ] **Los dos escribiendo a la vez** varios mensajes. **Esperado**: todos llegan y se leen
     en los dos lados; ninguno queda como ilegible. Es lo primero que conviene ver en vivo de
     las épocas del ratchet.
4. - [ ] **Entrega offline**: cerrar del todo la app del receptor (deslizar en recientes) y
     enviar. **Esperado**: el emisor marca `enviado` (buzón) y al receptor le suena el aviso en
     segundos sin abrir la app (wake).
5. - [ ] Mientras esté sin recoger, comprobar que el depósito es **ciego**:
     `ssh root@nyx.neto.chat 'ls /var/lib/nyx/mailbox/'` muestra directorios de 64 hex, no un
     PeerID `12D3KooW…`.
6. - [ ] El historial anterior se sigue leyendo en los dos (ningún `[cifrado]` ni "no
     compatible").
7. Si algo va mal con el ratchet: `ChatService.RATCHET_SEND = false` en un build devuelve los
   envíos a v1 sin tocar lo guardado.

## 2. Adjuntos y respuestas — **PENDIENTE (2 móviles)**

*Antes §18.4, §17.4–17.5, §6, §7 y el GIF de "Verificado en 1 móvil".* Los adjuntos ahora se
guardan cifrados en disco (`FileVault`), así que todo esto se vuelve a probar.

1. - [ ] **Foto**: llega, se ve, y la notificación dice "📷 Foto".
2. - [ ] **Nota de voz** corta (mantener pulsado y soltar): se reproduce en **los dos** lados.
3. - [ ] **Nota de voz larga** (1–2 min, varios trozos): llega entera y se reproduce.
4. - [ ] **GIF** desde el teclado: se **anima en el receptor** (no solo en la burbuja propia).
     Repetir con el receptor desconectado (por buzón).
5. - [ ] **Archivo** de varios trozos (> 100 KB) matando la app receptora a mitad (deslizar al
     ver que empieza a llegar). **Esperado**: al reabrir se completa solo. Tocar la burbuja lo
     abre con su visor.
6. - [ ] **Responder citando**: deslizar a la derecha un mensaje (o mantener pulsado →
     Responder) y enviar texto, foto y nota de voz como respuesta. **Esperado**: la cita llega
     resuelta al otro lado, y tocarla salta al original y lo resalta. Si el otro vació el chat,
     la cita dice "Mensaje no disponible".

## 3. El producto de citas de punta a punta — **PENDIENTE (2 móviles)**

*Plan 4.11.* Todo lo de abajo se probó en **un** móvil contra el nodo de producción con tarjetas
de prueba (24 ago 2026); falta con dos personas reales. Llamaremos **A** al TECNO y **B** al
otro móvil. Para que el match sea real, A y B **no** deben ser ya contactos: si lo son, borrar
el contacto antes (Eliminar contacto), o usar el tablón solo para los pasos 1–3 y 8–10.

1. - [ ] A y B publican su perfil (Mi perfil → Publicar), uno con el rostro derivado y otro con
     un rostro descrito con "Elegir rasgos". La primera publicación muestra los Términos.
2. - [ ] Cada uno ve la tarjeta del otro en el tablón, con su rostro, y **no** ve la propia.
3. - [ ] A toca **Me interesa**. **Esperado**: en A el botón pasa a "Le has dicho que te
     interesa"; en B, la tarjeta de A dice "Le interesas · corresponder". **Ninguno** tiene
     todavía un chat con el otro.
4. - [ ] Con la app de A **cerrada**, B corresponde. **Esperado**: los dos reciben "¡Nuevo
     match!" (A sin abrir la app: el like de B le despierta por el wake por PeerID), el contacto
     aparece con el **apodo de la tarjeta**, y el botón dice "Match · abrir conversación".
5. - [ ] Se escriben desde ese chat (el contacto creado por match funciona como cualquier otro).
6. - [ ] B pulsa **Retirarlo del tablón**. **Esperado**: tras refrescar, su tarjeta desaparece
     del tablón de A.
7. - [ ] **Bloquear desde el chat** (A bloquea a B). **Esperado**: B no recibe aviso; lo que B
     envíe a A no llega, sus llamadas no suenan en A y su tarjeta (si la republica) no le sale a
     A. En Ajustes → Privacidad aparece B por su PeerID; desbloquear lo devuelve todo.
8. - [ ] **Bloquear desde la tarjeta** (⋮ → Bloquear): la tarjeta desaparece al momento.
9. - [ ] **Denunciar desde el chat** con "Adjuntar los últimos mensajes" y desde la tarjeta (sin
     esa casilla). **Esperado**: los dos envíos dicen que llegaron, y el operador los ve:
     `cd infra/nyx-node && go run ./cmd/nyx-report status` (cuenta en **las dos** cajas) y
     `decrypt` muestra el fragmento solo en la del chat.
10. - [ ] **Puerta de edad** en una instalación limpia (si hay un tercer móvil o un emulador):
      aparece la primera, "Soy menor de 18 — salir" cierra la app y "atrás" no la salta.

## 4. Llamadas — **PENDIENTE (2 móviles)**

*Antes §15, §9.5–9.10, §11.7–11.8, §14.5 y §18.5.* La clave de llamada ahora se negocia dentro
del sobre `C`, y el audio se tocó a ciegas el 2 sep, así que la voz es lo primero.

1. - [ ] **Voz en los dos sentidos** (el 2 sep el TECNO no oía nada). Pase lo que pase, anotar
     las líneas del motor en el Diagnóstico del TECNO; dicen cuál era la causa:
     - `🎤 enviando audio en Opus`: la captura arrancó.
     - `🔊 recibiendo audio en Opus` + `🔊 sonando la voz del otro lado`: camino completo. Si aun
       así no se oye, es encaminamiento o volumen del OEM, no código.
     - `⚠️ audio: el otro lado nunca anunció su códec`: era la pérdida del anuncio `H`.
     - `⚠️ audio: N paquetes recibidos y ninguno decodificado`: es el decodificador del chip.
     - `⚠️ audio: no se pudo abrir la salida de voz` / `el sistema rechazó el modo llamada` / `no
       dio el foco`: política de audio de HiOS.
2. - [ ] Probar el **altavoz**; y repetir **cambiando quién llama**.
3. - [ ] B **rechaza** → A ve "rechazada". A llama y **cuelga antes** de que B conteste → en B
     para el timbre y queda "📞 Llamada perdida".
4. - [ ] **Proximidad**: al oído, sin altavoz, la pantalla se apaga y se reenciende al alejar; la
     mejilla no cuelga.
5. - [ ] **Vídeo**: cualquiera toca Vídeo; los dos se ven y la voz sigue. **Cambiar de cámara**
     (la imagen se recompone en ~1 s), y un toque oculta/muestra los controles, con la vista
     previa arrastrable.
6. - [ ] **Videollamada larga** (> 5 min) **forzando el relay** (los dos en datos móviles, o uno
     con el WiFi de otra red). Es justo lo que cortaban los topes por defecto a los ~20 s.
     **Esperado**: ni corte ni degradación. Si se corta, subir `-relaydata` en el `ExecStart`.
7. - [ ] **Bloquear durante una llamada**: la llamada se cuelga.

## 5. Avisos con la app cerrada — **PENDIENTE (2 móviles)**

*Antes §12 (auditoría del 13 ago).* Es el escenario "llegan mensajes pero no suena nada".

1. - [ ] **Proceso muerto**: en el receptor `adb shell am force-stop chat.neto.nyx`, **sin abrir
     la app**, y enviarle un mensaje. **Esperado**: suena en ≤ ~2 min (el latido).
2. - [ ] **Ráfaga** de 4–5 mensajes con la app cerrada: **un** aviso que los acumula y suena en
     cada uno.
3. - [ ] **Estando en otro chat**: con el receptor dentro de un chat distinto (o en el tablón),
     recibir del emisor. **Esperado**: suena. Dentro del chat del emisor, no.
4. - [ ] Abrir la app por el **icono**: la bandeja queda vacía de avisos de Nyx (el fijo del
     servicio sigue) y la lista conserva el badge de no leídos.
5. - [ ] **Llamada con el móvil bloqueado**: ocupa la pantalla entera con contestar/rechazar,
     timbre y vibración; contestar desde ahí sin desbloquear arranca el audio. *(Hace falta
     antes de grabar el vídeo para el formulario de pantalla completa de Play.)*
6. - [ ] **Llamada en silencio**: vibra en bucle.
7. - [ ] **Llamada con el proceso muerto** (`force-stop`): timbra en el siguiente latido, o deja
     "📞 Llamada perdida" si ya caducó la invitación. Anotar cuál de los dos.

## 6. Failover entre los dos nodos — **LÓGICA VERIFICADA EN PRODUCCIÓN (5 oct 2026); falta con un mensaje real**

**Hecho el 5 oct 2026** con el primario parado 74 s (16:14:19 → 16:15:33 UTC), sin mandar
mensajes a nadie: el único contacto del TECNO es una persona real.

- La sonda `TestMailboxRoundTripAgainstLiveNode` con **las dos líneas de `DEFAULT_BOOTSTRAP`**
  como `MBX_ADDR` pasa igual que con los dos vivos: depósito y retirada en 1,95 s, payload y
  remitente intactos. Con São Paulo apagado solo pudo hacerlo Secaucus, así que es el mismo
  código del puente que usa el móvil (`MailboxPut` pasa al siguiente, `MailboxFetch` drena
  todos) contra las cajas de producción.
- **Arranque en frío de la app en el TECNO con el primario caído**: lista "conectado", y en el
  Diagnóstico `DHT: conectado`, relay con el error de São Paulo pero `OK … 1 conn` (reserva en
  Secaucus), `wake activo`, y el rendezvous encuentra a Lucia.
- Primario rearrancado: mismo PeerID, mismos topes, y `check-nodes.sh` en verde en las dos.

Lo que queda, para la sesión con dos móviles: hacer los pasos 1–5 de abajo con mensajes de
verdad (receptor con la app cerrada), que añade lo único que la sonda no cubre: la app
eligiendo el nodo al depositar y el aviso por wake desde Secaucus.

*Plan 1.18 (antes §16).* No necesita a la colaboradora: basta un contacto cuya app esté cerrada.
Para el primario **un rato**: avisar antes si hay alguien usando Nyx.

1. - [ ] Con el primario vivo, enviar a un contacto con la app cerrada → `enviado` (buzón de
     São Paulo).
2. - [ ] Parar el primario: `ssh root@nyx.neto.chat 'systemctl stop nyx-node'`.
3. - [ ] Enviar otro → **también `enviado`** (va a Secaucus). El Diagnóstico sigue diciendo
     `DHT: conectado`.
4. - [ ] `ssh root@nyx2.neto.chat 'find /var/lib/nyx/mailbox -type f | wc -l'` ≥ 1.
5. - [ ] Abrir la app receptora: llegan **los dos** mensajes.
6. - [ ] **Rearrancar el primario**: `ssh root@nyx.neto.chat 'systemctl start nyx-node'` y
     `systemctl is-active nyx-node`. No dejarlo parado.

Aparte, con dos móviles: una llamada por el relay de Secaucus con el primario parado, para oír
los ~30 ms extra.

## 7. Un solo móvil — **PENDIENTE**

1. - [ ] **Verificación anti-MITM, casos negativos** (antes §2.4–2.5). Los PNG que se hicieron
     el 23 ago **ya no están en el Escritorio**; regenerarlos con cualquier generador de QR
     (p. ej. `brew install qrencode`):
     - `qrencode -o ~/Desktop/nyx-caso4.png 'nyx:verify:12D3KooWAyAVyXAdPnj4NScf2PU4iV45j1skg1B2u9gswUpfziY3'`
       (prefijo correcto, PeerID ajeno: el del nodo). Chat de Lucia → Verificar identidad →
       escanear. **Esperado**: `⚠ El QR NO coincide con Lucia (posible suplantación)` y no queda
       verificado.
     - `qrencode -o ~/Desktop/nyx-caso5.png 'https://example.com'`. **Esperado**: `Ese QR no es
       de Nyx`.
2. - [ ] **Segundo plano** (antes §3): reiniciar el móvil **sin abrir la app** y recibir un
     mensaje; cambiar de WiFi a datos con la app cerrada y recibir; dejarla > 6 h cerrada y
     seguir recibiendo.
3. - [ ] **Capturas**, lo que adb no ve: el gesto de captura del móvil en un chat debe mostrar
     el aviso del sistema; un grabador de pantalla graba negro; la miniatura de recientes desde
     un chat sale vacía y desde la lista sale normal; ⋮ → Capturar pantalla guarda el PNG en
     *Imágenes › Nyx*.
4. - [ ] **Vaciar un chat con adjuntos reales** y comprobar con `run-as chat.neto.nyx ls -R
     files/nyx_files` que sus ficheros desaparecen.
5. - [ ] **Punto "en línea"** sobre un avatar no circular (hexágono, pentágono) con un contacto
     conectado: debe quedar sobre la forma, no en la esquina vacía.
6. - [ ] **Lista vacía y Ajustes en claro y oscuro**: "Aún no tienes conversaciones" con la
     explicación del match y del alta por PeerID, separada del fondo; en Ajustes, el título de
     cada tarjeta legible sobre su descripción.
7. - [ ] **Burbujas y fondos del chat** (portados de Krypta el 14 dic 2026), en claro y oscuro:
     la cola sale abajo a la izquierda en las recibidas y a la derecha en las propias; una
     recibida se distingue del fondo; una foto llena su burbuja con la hora encima; la barra de
     una nota de voz propia se ve; pulsación larga en una recibida sigue ofreciendo **Denunciar
     este mensaje**. Ajustes → Apariencia → Fondo del chat: los cinco cambian el fondo al
     instante y "Nyx" sale de serie en una instalación nueva.

## 8. DCUtR directo en celular — **BLOQUEADO por hardware**

Hacen falta **2 SIMs de operadoras distintas** (CGNAT real). Con los dos en datos móviles,
mirar en el Diagnóstico si la conexión sube a directa o se queda en relay, y comparar latencia.

---

## 9. Protocolo v4 y linaje rediseñado (portados de Krypta el 12 oct 2026) — **PENDIENTE (2 móviles)**

Portados de la auditoría interna de Krypta (`docs/krypta/AUDITORIA-interna-2026-10-11.md`). El
protocolo v4 cambia las derivaciones del ratchet, el linaje tiene tope y relevo, y la base pasa a
v10. Está cubierto en la JVM, con los mismos tests que en Krypta, pero en Nyx **no ha cruzado entre
dos móviles**. En Krypta, la pareja v4↔v4 y un archivo de 4,5 MB por el buzón se comprobaron el
12 oct.

**En un móvil, ✅ 12 oct 2026**: instalado como actualización en el TECNO, la base real pasa de v9 a
v10 y la app arranca con la conversación, su vista previa y «conectado».

1. - [ ] Con los dos móviles en el build nuevo: un chat de ida y vuelta, una foto y un archivo de
     unos MB. En «Verificar identidad» tiene que aparecer «Su app anuncia el protocolo v4».
2. - [ ] Un **like** de uno a otro, que no va por el ratchet: tiene que seguir llegando igual.
3. - [ ] Reinstalar uno (con su copia de seguridad) y escribirse. La conversación tiene que seguir, y
     en el chat del otro tiene que salir «La sesión con este contacto se ha reiniciado».

## 10. Arreglos de la auditoría de Krypta del 12 oct 2026 (portados el 14 dic 2026) — **PENDIENTE**

Porte de Krypta `8fbc5ac` ([krypta/AUDITORIA-2026-10-12.md](krypta/AUDITORIA-2026-10-12.md)):
entrega directa con acuse, acuses de lectura acotados, contenido de los avisos, ventana del chat,
latido de 45 s y `ChatService` repartido. Cubierto en la JVM con los tests de Krypta adaptados al
bloqueo de Nyx (463 en verde) y con los tests Go del acuse; **sin probar en ningún móvil**.

1. - [ ] **Acuse de la entrega directa (O-7).** Con los dos en línea, mandar un texto: debe salir
     `→ enviado a …` en el emisor y `← mensaje de …` en el receptor, y **ninguna** línea
     `entrante directo sin persistir`. Cortar la red del receptor un instante mientras el otro
     escribe: lo que no llegue a guardarse tiene que acabar llegando por el buzón, sin duplicados.
2. - [ ] **Convivencia con un build anterior (O-7).** Con uno en el build del 12 oct (solo habla
     `/nyx/msg/1.0.0`) y el otro en el nuevo, escribirse en los dos sentidos: todo debe llegar.
3. - [ ] **Bloqueo por la vía directa.** Bloquear al otro y que él escriba con los dos en línea: a
     él le sale enviado, aquí no aparece nada ni suena nada (el sobre se confirma y se descarta).
4. - [ ] **Acuses de lectura (O-2).** Abrir un chat con muchos recibidos: los ✓✓ del otro pasan a
     «leído». Cerrar Nyx a la fuerza y volver a abrir el chat: **no** debe salir otro acuse.
5. - [ ] **Contenido de los avisos (O-4).** En Ajustes → Contenido de los avisos, probar *Todo*,
     *Solo nombre* y *Nada* con un mensaje real y el móvil bloqueado, y lo mismo con un **match**
     (con *Nada*: «Tienes una novedad», sin nombre). Con el bloqueo de la app y *Todo*, el texto no
     debe salir.
6. - [ ] **Ventana del chat (O-9).** En un chat de más de 100 mensajes, subir arriba: cargan los
     anteriores sin saltar. Tocar la cita de un mensaje antiguo no cargado: carga hasta él y salta.
     Denunciar desde ese chat: el fragmento que enseña el diálogo son los 20 últimos.
7. - [ ] **Arranque (O-8).** Abrir Nyx en frío varias veces y desde una notificación: abre sin pausa
     y con los datos.
8. - [ ] **Retirada en serie y horas (Krypta `913d8f8`).** Que el otro mande un archivo de varios
     MB con el receptor en segundo plano, y abrir Nyx. En el Diagnóstico, cada
     `buzón: N mensaje(s) recogido(s)` sale **una vez**, no dos con la misma N a la vez. La burbuja
     del archivo lleva la hora en que se mandó, no la de abrir la app, y una llamada que no sonó
     queda como perdida a la hora en que llamaron, en su sitio entre los mensajes.

## Ya verificado en Nyx

Por fecha, lo más reciente primero. El detalle está en
[PRUEBAS-HISTORICO.md](PRUEBAS-HISTORICO.md) y en `CLAUDE.md`.

- **5 oct 2026, failover**: primario parado 74 s; la sonda de ida y vuelta con la lista de dos
  nodos pasa por Secaucus, y la app arranca conectada (DHT, relay en Secaucus, wake). Ver §6.
- **5 oct 2026, TECNO**: sin el error `likes: … protocol not supported` en el Diagnóstico
  durante tres ciclos del bucle WAN (antes §14.6: lo causaba el nodo viejo). `FLAG_SECURE`
  acotado al chat: `screencap` sale negro dentro del chat y normal en la lista, también al
  volver del chat (el flag no se queda puesto). Puerta de edad movida antes de la llamada: la
  app arranca en la lista, conectada. Los dos nodos pasan `check-nodes.sh`.
- **24 sep 2026, TECNO sobre su base real**: migraciones v5→v9, SQLCipher (la base ya no
  empieza por `SQLite format 3`), identidad envuelta en el Keystore, mismo PeerID, segundo
  arranque correcto, historial legible; filtro de conexiones con 3 permitidos, DHT, relay,
  rendezvous y wake en verde. Responder citando: deslizar abre la barra y la pulsación larga
  saca Responder · Copiar · Denunciar (falta enviar, §2.6). Nodos redesplegados: los dos
  "buzón · wake · relay · vuelta · ciego ok".
- **2 sep 2026**: segundo nodo (Secaucus) validado con las cuatro sondas por IP y por nombre;
  el TECNO conectado a las dos cajas a la vez. Paleta e icono nuevos en claro y oscuro.
- **24 ago 2026, TECNO contra el nodo de producción** (con tarjetas de prueba): publicar,
  descubrir, los estados de la tarjeta, editor de perfil y rostro (el filtro rechaza
  "adolescente" y conserva el anterior), retirar del tablón.
- **23 ago 2026, dos móviles**: instalación del APK en el segundo, alta mutua por PeerID
  (rechaza el propio), los dos "conectado" contra `nyx.neto.chat`, y **verificación de identidad
  positiva** (número idéntico, QR mutuo, escudo en los dos).
- **23 ago 2026, TECNO**: bloquear (desde chat y lista), lista de bloqueados y volver a Ajustes;
  denunciar con la casilla que desplaza a la vista previa; puerta de edad en el primer
  arranque.
- **21 ago 2026**: nodo primario con topes del relay, tablón y likes (cadena de arranque
  exacta, mismo PeerID, sondas por nombre, p50 103 ms).
- **16 ago 2026, TECNO**: migración v4 → v5 sobre la base real.
- **14 ago 2026, TECNO**: Nyx instalada junto a Krypta; prueba contra un nodo local con los
  protocolos `/nyx/*`.
