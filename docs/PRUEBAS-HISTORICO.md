# Pruebas en vivo — histórico congelado (hasta el 5 oct 2026)

> **Archivo, no se actualiza.** Es el `PRUEBAS-PENDIENTES.md` tal como estaba el **5 oct 2026**,
> antes de que el pase 6.7 del plan lo vaciara y re-poblara solo con lo que falta verificar en
> Nyx. Se conserva entero porque es el registro de **qué se probó, cuándo y con qué resultado**,
> incluidas las sesiones de Krypta de julio que validaron la maquinaria que Nyx heredó.
>
> Léelo sabiendo que las secciones §1–§12 y buena parte de "Verificado en 1 móvil" son de
> **Krypta** (nombres `krypta_*`, nodos de la Mac Catalina / Cloudflare / PC Windows, APK
> `krypta-arm64-debug.apk`); las §13–§18 son de Nyx. Lo que sigue abierto se trasladó a
> [PRUEBAS-PENDIENTES.md](PRUEBAS-PENDIENTES.md).

---

# Pruebas pendientes de verificación en vivo (2 móviles)

> Registro vivo de lo que está **implementado + testeado (unit/sonda)** pero aún **no
> confirmado con dos móviles reales**. La colaboradora que presta el segundo móvil no
> siempre está disponible; aquí quedan los pasos exactos para ejecutarlos cuando se pueda.
>
> **Rutina de despliegue:** el móvil del autor (TECNO KM5s, USB) se mantiene siempre con el
> último build (`./gradlew :app:installDebug`). El APK para el segundo móvil se deja en
> `~/Desktop/krypta-arm64-debug.apk` (`./gradlew :app:assembleDebug -PslimAbi` + copia) y lo
> comparte el autor. **Ambos móviles deben tener la misma versión** para cada prueba.
>
> Última actualización: 16 jul 2026. (La videollamada §11 quedó **VERIFICADA** el 16 jul — funcionó bien.)
>
> **APK del 16 jul** (`~/Desktop/krypta-arm64-debug.apk`): todo lo del 12 jul (rediseño M3,
> 7d parcial, multi-nodo cliente, respaldo de identidad) + **bloqueo de acceso a la app**
> (Ajustes → "Bloqueo de la app": huella/cara/PIN del sistema, período de gracia
> configurable). Sin cambio de protocolo ni de DB. Nota histórica: el 12 jul de madrugada
> pudo quedarle a la colaboradora una llamada perdida accidental (prueba de proximidad,
> ~30 s, colgada).

## Cómo leer los diagnósticos en el TECNO
El limitador OEM de Transsion **silencia el logcat de la app**. Para ver el panel de
Diagnóstico in-app sin logcat:
```
adb shell uiautomator dump /sdcard/ui.xml && adb shell cat /sdcard/ui.xml | grep -o 'text="[^"]*"'
```

---

## 1. UX de notificaciones (app cerrada) — **VERIFICADO (4 jul, reporte del autor)**
El autor confirmó (4 jul, tarde) que las pruebas de **notificación funcionaron** entre los
dos móviles junto con las de imagen. Se deja la checklist por si algún matiz (deep-link,
badge, scroll) no se probó explícitamente; si todo estaba bien, mover la sección al histórico.
Cambios del 4 jul (raíz: `KryptaNotifications`, deep-link, cancelación al leer, auto-scroll).
Verificado en un solo móvil: navegación por deep-link (`am start --es krypta.open_contact`)
y config de canales (`messages_v2` importance=4/vibra=true; `service_v2` badge=false). Falta
la prueba real de recepción entre dos móviles:

1. Instalar el **mismo** APK en ambos; añadirse mutuamente como contacto.
2. Cerrar del todo (swipe en recientes) el móvil **receptor**.
3. Enviar un mensaje desde el emisor.
> **Notas (4 jul):**
> - En un móvil conectado por USB el aviso podía no aparecer (app "casi en primer plano");
>   se cambió la detección de visibilidad a un observador en el hilo principal. Probar
>   **DESCONECTADO**, app en 2.º plano, la otra persona enviando.
> - **TECNO/Transsion (HiOS) congela la app a batería** aunque esté en la whitelist de Doze.
>   Mitigación en código: **WifiLock** en el FGS (mantiene el WiFi despierto con pantalla
>   apagada). **Ajustes manuales del móvil (imprescindibles en TECNO)**, vía el botón nuevo
>   "⚙ Ajustes de recepción en 2.º plano": (1) **Inicio automático/Autostart** = ON;
>   (2) **Batería → Sin restricciones**; (3) **Apps protegidas** (Phone Master); (4) bloquear
>   la app en Recientes; (5) **WiFi → mantener activo con pantalla apagada = Siempre**.
> - Confirmado: la colaboradora (otro modelo) **sí recibe**; el fallo es específico del TECNO.
> - **Diagnóstico (4 jul)**: en el TECNO la notificación fija del servicio **sí se ve** (proceso
>   vivo) y el mensaje **aparece al instante al abrir** (se recibió en 2.º plano) → no es freeze,
>   es que el TECNO **suspende la RED** en 2.º plano; el mensaje solo se descarga al abrir y para
>   entonces el aviso se omite (UI visible). Arreglo: **HeartbeatReceiver** (AlarmManager cada
>   ~2 min, `setAndAllowWhileIdle`) que despierta la red y retira el buzón → aviso en ≤~2 min.
>   **Pendiente probar en el TECNO desconectado**: con la app en 2.º plano, que ella envíe y ver
>   si el aviso llega en ≤2 min. Si aún no, el siguiente paso es UnifiedPush (push sin Google).
> - **RESUELTO EL MISTERIO (4 jul)**: una notificación de prueba por el canal real de mensajes
>   (`mImportance=4`) **SÍ aparece en la cortina del TECNO**, pero **sin sonido ni banner** —
>   HiOS silencia las notificaciones de apps de terceros aunque la app pida prioridad alta. El
>   código y el canal funcionan; el "no llega nada" era en realidad "llega en silencio". **Fix =
>   ajuste del móvil**: Ajustes → Notificaciones → Krypta → "Mensajes" → activar Sonido + Banner/
>   Flotante + Pantalla de bloqueo (o en Phone Master → gestión de notificaciones). Se añadió un
>   botón **"🔔 Probar aviso"** en la app para que cada usuario ajuste esto hasta que suene.

4. Verificar en el receptor, uno a uno:
   - [ ] **Suena y vibra** el aviso (heads-up), no solo el conteo silencioso.
   - [ ] Tocar la notificación **abre directo esa conversación** (no la lista).
   - [ ] El chat aparece **con el scroll abajo**, mostrando el mensaje nuevo.
   - [ ] Al abrir/leer, **el conteo del icono se limpia** (probar entrando por el icono de
     la app, no solo por la notificación).
   - [ ] Enviar varios mensajes seguidos: el scroll sigue al último.

## 2. Verificación de identidad anti-MITM (número + QR) — **CAMINO POSITIVO VERIFICADO (23 ago 2026)**
Verificado en un móvil: el diálogo muestra 60 dígitos, el **QR se genera** (captura ok), el
botón "Escanear" abre la cámara (permiso + `CaptureActivity` de ZXing), "Coinciden,
verificar" marca el contacto y aparece la insignia de escudo (persiste). El parse del payload
QR está cubierto por `QrCodeTest`. **En vivo, con dos móviles (23 ago 2026, reporte del autor):
la verificación de identidad funciona** — con lo que cae el pendiente más viejo heredado de
Krypta.

1. En ambos móviles, abrir el chat del otro → botón **escudo** → "Verificar identidad".
2. **Número de seguridad**: - [x] es **idéntico** en los dos móviles.
3. **QR**: - [x] "Usar QR" en ambos; A escanea el QR de B → toast **"✓ Identidad verificada"**
   y aparece la insignia; B escanea el de A → igual. (Cada uno muestra su QR y escanea el otro.)

**Faltan los dos casos negativos, y no son un detalle**: los pasos 2-3 sólo demuestran que el
flujo dice "verificado" cuando debe. Una implementación que dijera "verificado" **siempre**
pasaría esos dos pasos igual, y sería inútil como defensa anti-MITM. Lo que prueba que sirve es
que **rechace**:

**Los dos QR ya están generados y verificados** (23 ago 2026), en el Escritorio. Se abren en la
Mac y se escanean desde el móvil; cada imagen lleva impreso debajo qué es y qué debe pasar. No
hace falta un tercer móvil — el payload del QR es texto plano, así que se puede fabricar.

4. - [ ] (MITM negativo) `~/Desktop/nyx-caso4-suplantacion.png`. Lleva
     `nyx:verify:12D3KooWAyAVyXAdPnj4NScf2PU4iV45j1skg1B2u9gswUpfziY3` — prefijo **correcto**,
     PeerID de otro (el del nodo de São Paulo). Abrir el chat de un contacto → escudo → "Usar QR"
     → escanear esto. **Esperado**: toast `⚠ El QR NO coincide con <nombre> (posible
     suplantación)` y el contacto **NO** queda verificado.
5. - [ ] `~/Desktop/nyx-caso5-qr-ajeno.png`, que es una URL normal sin el prefijo.
     **Esperado**: toast `Ese QR no es de Nyx`.
     Un QR de **Krypta** (`krypta:verify:…`) cae aquí por el mismo motivo — comprobación gratis
     si tienes Krypta instalada.

*(Los dos textos salen de `ui/ChatScreens.kt:761` y `:764`; ambos PNG se decodificaron para
confirmar que llevan la carga útil que dicen.)*

## 3. Endurecimiento de segundo plano — **PARCIAL**
Verificado en un móvil: FGS `specialUse` (`types=0x40000000`), exención de batería en la
whitelist de deviceidle. Falta:

1. - [ ] **Reinicio del móvil**: reiniciar el receptor, **no abrir la app**, enviarle un
     mensaje desde el emisor → debe llegar (lo rearma `BootReceiver`).
2. - [ ] **Cambio de red**: con la app cerrada, pasar el receptor de WiFi a datos (o al revés)
     y enviarle un mensaje → debe llegar rápido (lo dispara `kickWan()` por el NetworkCallback).
3. - [ ] **Persistencia larga**: dejar el receptor con la app cerrada varias horas (>6 h para
     descartar el corte de FGS de Android 15) y comprobar que sigue recibiendo.

## 4. Marca de leído (READ) entre 2 móviles — **VERIFICADO (5 jul)**
Sesión real con la colaboradora: en la Room DB del autor los mensajes salientes figuran
**READ** tras abrirse el chat en el otro móvil (rastro extraído por adb el 5 jul). ✅
El punto 5 (acuse por buzón con B cerrado) no se aisló explícitamente, pero el ciclo
normal funciona. Checklist original:

Verificado en 1 móvil: el sobre (`MessageEnvelope`) viaja bien de punta a punta (texto
correcto tras enviar→buzón→recibir), los mensajes legado siguen legibles, y los estados
salen en español. Falta el ciclo real del acuse entre dos personas:

1. Ambos con el **mismo** APK, contactos añadidos.
2. A envía a B. En A el mensaje sale **"enviado"**.
3. B **abre el chat** con A.
4. - [ ] En A, ese mensaje pasa a **"leído"** (el acuse llegó directo o por buzón).
5. - [ ] Con B cerrado, A envía; luego B abre → el acuse por buzón debe llegar a A al conectar.
6. Nota: el contacto de prueba "SinVerificar" apunta al **propio** PeerID del autor (bucle a
   sí mismo); sirvió para probar el ida-y-vuelta del sobre, pero no es un caso real.

## 5. Reintento de FAILED — **VERIFICADO en 1 móvil (4 jul)**
Con la red cortada, el envío queda **"No enviado · toca para reintentar"**; al restaurar la
red y tocar la burbuja, pasa a **"enviado"**. ✅

## 6. Archivos (v1 troceados) entre 2 móviles — **VERIFICADO (5 jul), fragilidad v1 sigue**
Sesión del 5 jul: dos PDFs multi-trozo llegaron al TECNO y se abren (112 KB ≈ 3 trozos y
72 KB ≈ 2 trozos, en `files/krypta_files/`, mensajes DELIVERED en Room). El autor reporta
"archivos ✅" en ambos sentidos. **La fragilidad v1 quedó ARREGLADA el mismo 5 jul (v2)**: el 5 jul
se perdió 1 de 3 notas de voz (ver §7) por el mismo mecanismo que el .bin del 4 jul. Arreglo
en tres capas: (a) `DiskFileStore` hace **staging de trozos en disco** (sobreviven a la
muerte del proceso, reentregas idempotentes; `DiskFileStoreTest`); (b) el buzón es
**ack-tras-persistir** (el sobre solo se borra del nodo cuando el receptor lo persistió;
Go `TestMailboxRedeliverUnacked` + `ChatServiceTest`); (c) los sobres ya no pasan por un
buffer de 64 que **descartaba trozos en ráfaga** (probable causa real de la nota perdida).
Verificado en vivo en el TECNO (depósito → wake → "buzón: recogido"). **Prueba 2 móviles
pendiente**: reenviar un archivo de varios trozos matando la app receptora a mitad
(desliza en recientes al ver "1 de N") → al reabrir debe completarse solo.

<!-- Historial 4 jul: -->

Verificado en vivo: un **PDF de 84 KB (2 trozos) llegó y fue leído** por la colaboradora ✅.
Pero un **.bin de 150 KB (4 trozos) se envió (SENT en el emisor) y nunca apareció en el
receptor** — algún trozo se perdió en recepción y el reensamblado quedó incompleto. Fragilidad
conocida de v1: el receptor acumula los trozos **en memoria** (`DiskFileStore`) y el buzón
**borra los sobres ya ack'd**; si el proceso receptor muere (o pierde un trozo) a mitad de
transferencia, el archivo es irrecuperable y no hay señal de error. Candidatos de arreglo
(v2): staging de trozos en disco, y/o no ack'ar un trozo hasta persistirlo.

1. - [ ] Repetir el envío de un archivo de varios trozos (>96 KB) con el receptor **abierto**
     y comprobar que reensambla. Si vuelve a perderse, mirar el Diagnóstico del receptor.
2. - [ ] Archivo mediano (1–5 MB): comprueba que reensambla bien. >8 MB se rechaza (límite v1);
     offline (buzón) el límite práctico es ~5 MB por la cuota del buzón. Grandes = v2 (staging).
3. - [ ] Tocar la burbuja en el receptor **abre** el archivo con el visor correspondiente.

## 7. Notas de voz (v1) entre 2 móviles — **RESUELTO EL MISTERIO (6 jul)**
**Por qué el autor "no enviaba": mantenía PULSADO el micro (costumbre WhatsApp) y el
`TooltipBox` del botón se comía la pulsación larga mostrando el tooltip — nunca arrancaba
la grabación** (reproducido en vivo por adb: el toque corto grababa y enviaba perfecto —
258 KB al contacto propio — y la pulsación larga no hacía nada). **Arreglado el 6 jul**:
el micro usa `combinedClickable` (sin tooltip) y **toque corto Y pulsación mantenida
arrancan la grabación** igual (luego se toca "Enviar" en la barra). Instalado en el TECNO
y refrescado `~/Desktop/krypta-arm64-debug.apk`. Nota: sigue sin ser "suelta para enviar"
(estilo WhatsApp completo); si se quiere, es trabajo aparte.
Recepción confirmada por el autor (6 jul): las notas de Lucia llegan todas y **la
notificación suena con la app en 2.º plano y pantalla apagada** ✅. Falta solo confirmar
A→B con el autor enviando (ahora que puede) y una nota larga multi-trozo (punto 5).

<!-- Historial 5 jul: -->
**PARCIAL (5 jul)**
Sesión del 5 jul: la colaboradora envió **3 notas de voz; llegaron 2** (11:22 y 11:25,
`.m4a` presentes en disco y reproducibles); la tercera se perdió por la fragilidad v1 de
trozos (§6) sin ninguna señal de error. El **autor no pudo enviar**: en su TECNO el envío
falló **en silencio** — no quedó archivo en `krypta_files/sent/` ni mensaje propio en Room.
Reproducción por adb el mismo 5 jul: la grabadora **sí funciona** (botón 🎤 → "Grabando…",
archivo crece, Cancelar limpia), así que fue un fallo puntual (micro ocupado justo tras la
llamada cortada, u otro rechazo de MediaRecorder). **Bug UX CORREGIDO (5 jul, mismo día)**:
ahora `recorder.start()` fallido y `recorder.stop()` nulo muestran toast, y el chat también
muestra por toast los errores del ViewModel (imagen/archivo/nota que antes eran invisibles).
Y la **pérdida de trozos quedó arreglada** también el 5 jul (v2 del §6: staging en disco +
ack-tras-persistir): las notas de voz ya no deberían perderse. Instalado en el TECNO y en
`~/Desktop/krypta-arm64-debug.apk` (build de la tarde, con AAR nuevo). Reintentar el envío
A→B (pasos abajo) con el APK nuevo en ambos, incluida una tanda de 3+ notas seguidas.

<!-- Historial 4 jul: -->

Verificado en 1 móvil (TECNO): botón 🎤 (sustituye a "Enviar" cuando no hay texto) → pide el
permiso de micro → barra "Grabando… m:ss" → **Cancelar** borra el archivo y vuelve al chat.
Viaja como archivo troceado (mime `audio/mp4`, AAC mono 48 kbps); el emisor **conserva copia**
(`filesDir/krypta_files/sent/`) así que su burbuja también es reproducible. Tests:
`sendFile with localPath…` en `ChatServiceTest`. Falta el ciclo real:

1. Ambos con el mismo APK (el de hoy o posterior).
2. A mantiene el chat sin texto → toca 🎤 → habla unos segundos → **Enviar**.
3. - [ ] En A la burbuja de audio aparece y **se reproduce** (play/pausa + progreso + duración).
4. - [ ] En B llega la burbuja de audio y **se reproduce**. Notificación **"🎤 Nota de voz"**
     si estaba cerrado.
5. - [ ] Nota larga (1–2 min): llega y reproduce entera (multi-trozo).

## 8. Sonda de latencia de llamadas en datos móviles (Fase 7a) — **VERIFICADO (5 jul): GATE SUPERADO**
El autor corrió "📞 Latencia" con datos móviles (5 jul, 14:37 en el Diagnóstico):
`RTT nodo: n=50/50 min=151ms p50=180ms p95=220ms max=295ms`, 0 pérdidas, Opus enc
disponible. **p95 = 220 ms ≤ 300 ms → gate de celular superado.** Falta solo repetirla en
el móvil de la colaboradora (no bloqueante).

<!-- Historial 4 jul: -->

El gate de llamadas (Opción A) está **superado en WiFi** (TECNO→nodo vía Cloudflare:
p50≈146–163 ms, p95≤173 ms, 0 pérdidas; Opus enc disponible — ver el PLAN, Fase 7a). Falta
la medición en **celular**: el 4 jul la SIM del autor estaba sin plan de datos (Tigo en
CAPTIVE_PORTAL → la operadora resetea toda conexión; no es un fallo de Krypta).

1. Con datos móviles activos, tocar **"📞 Latencia"** (pantalla de contactos).
2. - [ ] El Diagnóstico muestra `📞 RTT nodo: n=50/50 … p95=…` con p95 ≲ 300 ms.
3. - [ ] Repetir en el móvil de la colaboradora (ideal: uno en WiFi y otro en datos).

## 9. Llamada de voz entre 2 móviles (Fase 7b) — **VERIFICADO (6 jul) tras el fix del relay**
Reporte del autor (6 jul), con el nodo ya redesplegado con `WithInfiniteLimits`: **la
llamada funciona bien, sin eco, NO se corta**, y **la notificación de llamada entrante
llega con el móvil "apagado"** (app en 2.º plano / pantalla apagada) ✅. Quedan como
matices no bloqueantes: probar rechazo/perdida/busy (puntos 5-7 de la checklist) y apuntar
si la conexión sube a directa (DCUtR) o va por relay.

<!-- Historial 5 jul: -->
**PARCIAL (5 jul): funcionaba pero SE CORTABA A ~20 s**
Primera llamada real (5 jul): **conecta, sin eco, sonido claro** en ambos sentidos ✅…
pero **se corta a los ~20 segundos**. Causa raíz identificada en los rastros + código: la
llamada va por **Circuit Relay v2** y el nodo usa `libp2p.EnableRelayService()` con los
**límites por defecto de go-libp2p: 128 KiB de datos o 2 min por conexión relayada**. Al
bitrate de la llamada (Opus 24 kbps + AES-GCM por frame + framing + overhead libp2p ≈
5–6 KB/s por sentido), los 128 KiB se agotan en ~20–25 s y el relay **resetea la conexión**
→ `receiveFrame()` devuelve null → "finalizada". (Coincide el appop RECORD_AUDIO del TECNO:
uso de 21 s.) Los mensajes/archivos nunca lo pisan porque son transferencias cortas.
**Fix APLICADO (5 jul)**: `libp2p.EnableRelayService(relayv2.WithInfiniteLimits())` en
`infra/node/main.go` (este nodo ES el relay de Krypta y el tráfico es E2EE); binario nuevo
compilado en `infra/node/dist/krypta-node-catalina` (verificado `minos 10.13`). **Falta:
copiarlo a la Mac Catalina y redesplegar** (`deploy-catalina.sh`, ver README del nodo) y
**repetir la llamada** — debe durar sin corte. Aun con fix conviene vigilar si DCUtR sube la
llamada a directa (menos latencia y sin pasar por Cloudflare). Checklist completa abajo.

<!-- Historial 4 jul: -->

El MVP de llamadas está implementado y probado en JVM (`CallServiceTest`) + smoke en el
TECNO (llamar → "Llamando…" → colgar → "cancelada"). **Imprescindible: ambos móviles con el
APK de hoy o posterior** — un invite a un APK viejo se muestra allí como texto crudo.

1. A abre el chat de B → botón **📞** (junto al escudo) → concede micro si lo pide.
2. - [ ] En B **suena el timbre** y aparece la pantalla "Te está llamando" (o la notificación
     "📞 Llamada entrante" si la app estaba cerrada; tocarla abre la pantalla).
3. - [ ] B toca **Aceptar** → ambos pasan a "Conectando…" y luego al cronómetro. **Se oye la
     voz en ambos sentidos** (probar auricular y 🔊 altavoz; el mute silencia).
4. - [ ] Colgar en cualquiera termina en ambos ("finalizada") y se vuelve al chat solo.
5. - [ ] B **rechaza** una llamada → A ve "rechazada".
6. - [ ] A llama y **cuelga antes de que B conteste** → en B para el timbre y queda la fila
     "📞 Llamada perdida" (con notificación si estaba cerrado).
7. - [ ] A llama con **B sin abrir la app** ≥1 min (invite rancio vía buzón) → B no timbra
     tarde: fila de llamada perdida al conectar.
8. - [ ] Calidad: latencia percibida, eco (el AEC es del chip), cortes. Apuntar si la conexión
     fue directa (DCUtR) o relayed (Diagnóstico). Si el audio va a tirones vía relay, subir el
     colchón (~120 ms) o bajar bitrate — apuntarlo aquí.
9. - [ ] **(7d, APK 12 jul) Proximidad**: en llamada al oído (sin altavoz) la pantalla se
     apaga al acercarla y se reenciende al alejarla; la mejilla no cuelga ni silencia. Con
     🔊 altavoz o vídeo encendido NO debe apagarse.
10. - [ ] **(7d, APK 12 jul) Micro en 2.º plano**: con la llamada ACTIVA, apagar pantalla
     (proximidad) o pasar la app a 2.º plano un momento → la voz sigue fluyendo (el FGS
     declara tipo `microphone`; comprobable con
     `adb shell dumpsys activity services chat.neto.krypta | grep -i foreground`).

## 11. Videollamada (Fase 7c) entre 2 móviles — **VERIFICADO (16 jul)**
Reporte del autor (16 jul): la videollamada real entre los dos móviles **funcionó bien**
con los ajustes del 6 jul (320×240 / 12 fps / 250 kbps, descarte por grupos GOP,
`keepScreenOn`), en red **mixta** (un móvil en WiFi y el otro en datos móviles) ✅. El vídeo es un **toggle dentro de la llamada de voz**: la llamada
arranca como audio y cualquiera enciende su cámara con **🎥 Vídeo** (canales
independientes: si el vídeo falla, la voz sigue). Cubierto por `TestVideoStreamEcho` (Go)
y `CallServiceTest` (vídeo E2EE bidireccional + descarte por congestión). Si en llamadas
futuras aparecieran entrecortes: anotar si era WiFi o datos y bajar a 8 fps / 180 kbps
(la adaptación automática de bitrate es 7d).

<!-- Historial 6 jul: -->
**1.ª prueba en vivo (6 jul): entrecortes** — imagen pixelada/congelada y la VOZ también se
congelaba (el vídeo a 640×480/500kbps saturaba el túnel wss relayed que comparte con el
audio, y el descarte de frames sueltos corrompía el H.264); y **la pantalla se apagaba y la
llamada se cerraba** (el OEM suspende la red con pantalla apagada). **Ajustes aplicados el
mismo día**: vídeo a **320×240 / 12 fps / 250 kbps, keyframe cada 1 s**; descarte **por
grupos** bajo congestión (si la red no da abasto se tira todo hasta el próximo keyframe →
congela limpio y se recompone, en vez de pixelar; y la cola corta deja respirar al audio);
y **la pantalla se mantiene encendida durante la llamada** (`keepScreenOn`).

Checklist original (por si algún matiz — cambio de cámara §11.7, controles/PiP §11.8,
orientación — no se probó explícitamente en la sesión del 16 jul):

1. A llama a B (voz normal); B acepta → cronómetro.
2. A toca **🎥 Vídeo** → concede el permiso de cámara si lo pide.
   - [ ] En A aparece su PiP ("Enviando tu cámara…" hasta que B encienda la suya).
   - [ ] En B aparece el vídeo de A a pantalla completa (fondo negro) con el nombre arriba.
3. B toca **🎥 Vídeo** también.
   - [ ] Ambos se ven (remoto grande + propio en PiP). Apuntar latencia percibida y fluidez.
   - [ ] La voz sigue clara mientras hay vídeo (el audio va por su propio canal).
4. A toca **🎥 Apagar**.
   - [ ] En B desaparece el vídeo de A (vuelve a "pantalla de voz" si B no envía); la
     llamada sigue.
5. Colgar en cualquiera termina limpio (sin vídeo colgado ni cámara encendida).
6. Anotar si la imagen sale girada (la rotación anunciada es la del sensor; el ajuste
   fino de orientación/espejo queda pendiente de 7d) y si hay tirones vía relay (bajar
   bitrate si hace falta).
7. - [ ] **(7d, APK 12 jul) Cambio de cámara**: con tu vídeo encendido, tocar **Cámara**
     (botón redondo) → pasa a la trasera (y de vuelta). En el receptor la imagen se
     recompone en ~1 s (nuevo SPS/PPS en banda re-crea su decoder) y la voz no se corta.
8. - [ ] **(UI-4, APK 12 jul) Controles en vídeo**: durante el vídeo, un toque en la
     pantalla oculta/muestra los controles (se auto-ocultan a los 4 s); el **PiP propio se
     arrastra** con el dedo y queda dentro de la pantalla.

## 12. Fiabilidad de avisos tras la auditoría del 13 ago — **PENDIENTE**
Los cinco fallos y sus arreglos están en CLAUDE.md (bloque "Notification reliability audit").
Lo instrumentado y la limpieza de bandeja ya se verificaron en 1 móvil (ver más abajo); esto
es lo que **solo se puede comprobar con el segundo**, y es justo el escenario del que se
quejaba el autor ("hay mensajes recibidos pero la alarma no suena").

1. - [ ] **Mensaje con el proceso muerto** (el caso que se perdía en silencio). En el móvil
     receptor: `adb shell am force-stop chat.neto.krypta` (o matarlo desde recientes con el
     limpiador del OEM). **No abrir la app.** Enviar un mensaje desde el otro móvil. Esperar
     hasta ~2 min (el latido). **Esperado**: suena y aparece la notificación **sin haber
     abierto la app**. Antes: el mensaje aparecía al abrir, sin haber sonado nunca.
2. - [ ] **Ráfaga**: enviar 4–5 mensajes seguidos con la app cerrada. **Esperado**: **un solo
     aviso** por contacto que los acumula (se despliega y se leen todos), suena en cada uno, y
     el contador del icono no se dispara de más.
3. - [ ] **Dos contactos a la vez**: recibir de A y de B con la app cerrada → dos avisos, uno
     por contacto. Abrir la app por el **icono** (no por una notificación) y quedarse en la
     lista. **Esperado**: la bandeja queda **vacía** de avisos de Krypta (el permanente
     "Conectado —" sigue) y la lista muestra el **badge de no leídos de A y de B**. Entrar en
     el chat de A → solo se limpia el badge de A.
4. - [ ] **Mensaje estando en otro chat**: con la app abierta en el chat de A, recibir de B.
     **Esperado**: suena y sale el aviso de B (antes: silencio total por tener la app abierta).
     Recibir de A estando en el chat de A → sin aviso (correcto).
5. - [ ] **Llamada con la pantalla bloqueada**: bloquear el móvil receptor y llamar.
     **Esperado**: la llamada **toma la pantalla completa** (full-screen intent) con botones
     contestar/rechazar, timbre y vibración. Probar **contestar desde la notificación** sin
     desbloquear → el audio arranca.
6. - [ ] **Llamada en modo silencio**: con el móvil en silencio, llamar. **Esperado**:
     **vibra en bucle** aunque no suene (antes solo daba un pulso al postearse el aviso).
7. - [ ] **Llamada con el proceso muerto**: `force-stop` en el receptor y llamar. **Esperado**:
     el `invite` llega por buzón en el siguiente latido y timbra. (Ojo: si tarda más que el
     `INVITE_FRESH_MS` de `CallService`, lo correcto es una fila de "📞 Llamada perdida" en vez
     de timbrar tarde — anotar cuál de los dos pasa.)

---

## 13. Nyx: primer emparejamiento entre 2 móviles (plan 1.16) — **EN CURSO (23 ago 2026)**

> **Hito**: es la primera vez que dos teléfonos reales hablan por la infraestructura propia de
> Nyx y los protocol IDs `/nyx/*`. Los pasos 1-3 y el 6 están **confirmados uno a uno por el
> autor** (23 ago 2026), no deducidos. Faltan el 4, el 5 y el 7.
Era el punto que faltaba para cerrar la Fase 1 del rebrand, y estaba parado por no tener un
APK que mandar a la persona que colabora. **Ya lo hay**: `~/Desktop/nyx-arm64-debug.apk`
— 61 MB, solo `arm64-v8a`, `chat.neto.nyx` 1.0.

**Regenerado el 2 sep 2026** (y el TECNO actualizado al mismo build, `lastUpdateTime`
02:33). Trae el **arreglo del audio mudo de la §15**, que **exige este build en los dos
móviles** — el reanuncio de códec lo emite el que habla, así que un solo móvil actualizado no
prueba nada. También la identidad visual nueva (paleta índigo, icono de luna, ayuda reescrita
para el producto), los iconos de corazón en los botones de like (4.10) y, del mismo día, el
editor de perfil: «Elegir rasgos» como desplegable que se contrae al dibujar, y el **vello
facial arreglado** — antes «perilla» dibujaba perilla *más* bigote y el bigote tapaba la nariz
(4.17). Se reconstruye con `./gradlew :app:assembleDebug -PslimAbi` y copiando
`app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`. Conviene mandar **este**, no uno viejo,
para que los dos móviles muestren lo mismo durante la sesión.

Comprobado en el APK que se manda: `chat.neto.nyx` versionCode 1 / versionName 1.0,
`targetSdk 36`, `native-code: arm64-v8a` (61 MB), y **alineación de 16 KB** correcta
(`zipalign -c -P 16`), que es el requisito de Play para `targetSdk ≥ 35`.

Firma comprobada **contra el APK instalado en el TECNO**: mismo certificado
(`4a223c54…bd40f`, `CN=Android Debug`), que es la propiedad que hace que ninguno de los dos
tenga que desinstalar — y desinstalar borra la identidad Ed25519.

Lo que este build trae y el del 21 ago no tenía, o sea lo que hay que probar además de la §13:

- **Tablón de descubrimiento** completo: publicar perfil, descubrir, "me interesa", match, y
  la conversación que se abre sola al hacer match.
- **Editor de perfil** con avatar (derivado del PeerID o descrito con "Elegir rasgos").
- **Bloquear y denunciar** desde el chat, la lista y la tarjeta del tablón.
- **Puerta de edad 18+** al primer arranque, y Términos antes de publicar la primera tarjeta.

Aviso para esa sesión: **el nodo todavía no tiene `report.go`**, así que denunciar bloquea
correctamente pero el envío falla y la app lo dice. No es un fallo de la app.

Dos cosas que hay que decirle a quien lo instale:

- Va **firmado con la clave de depuración**, la misma que la build del autor, **a propósito**.
  Con la de release el `applicationId` sería el mismo pero la firma distinta, así que Android
  obligaría a desinstalar para instalar — y desinstalar **borra la identidad Ed25519, los
  contactos y el historial** (es lo que pasó en Krypta el 13 ago). Debug en los dos lados =
  nadie tiene que desinstalar nada.
- Nyx se instala **junto a** Krypta, no la sustituye (`applicationId` distinto). Si la
  persona tiene Krypta, se queda intacta.

1. - [x] Instalar en el segundo móvil ("Instalar apps desconocidas" para el gestor de
     archivos / navegador que use). Abrir → conceder notificaciones y la exención de batería.
2. - [x] En **Ajustes** de cada móvil, copiar el PeerID propio y añadirlo como contacto en el
     otro (nombre + PeerID). **Esperado**: la app rechaza pegarse el PeerID *propio* con un
     mensaje claro (guarda de `addContact`, 23 jul).
3. - [x] Comprobar que ambos marcan **"WAN (DHT): conectado"** contra `nyx.neto.chat`. Es la
     primera vez que dos teléfonos reales usan el nodo propio de Nyx y los protocol IDs
     `/nyx/*`.
4. - [ ] Mensaje de ida y vuelta → `SENT` → `DELIVERED` → `READ` al abrir el chat.
5. - [ ] **Entrega offline**: cerrar la app del receptor (deslizar de recientes), enviar,
     **esperado**: el emisor marca `SENT` (vía buzón) y al receptor le entra la notificación
     en segundos (wake) sin abrir la app.
6. - [x] **Verificación de identidad: HECHA y correcta (23 ago 2026).** Número idéntico en los
     dos y QR mutuo → escudo en ambos. Cierra el camino positivo de la §2, el pendiente más
     viejo del proyecto; allí quedan los dos casos **negativos**, que son los que prueban que
     además sabe rechazar.
7. - [ ] Llamada de voz y vídeo (cubre de paso el punto siguiente).

---

## 14. Topes finitos del relay (plan 1.12c) — **DESPLEGADO; falta la prueba con 2 móviles**
El código y los tests estaban cerrados (`infra/nyx-node/relay.go` + `relay_test.go`, incluido
`TestRelayLimitsAppliedLive`, que corta de verdad un circuito real al pasarse del tope). Lo que
faltaba era **la caja**, y ya está: **desplegado el 21 ago 2026**. Un solo despliegue cerró
1.12c y 3.14, porque el mismo binario lleva topes, tablón y likes.

> **Nuevo pendiente (23 ago 2026)**: `report.go` (denuncias + expulsión del tablón) aterrizó
> después de este despliegue, así que **la caja vuelve a estar por detrás del repositorio**.
> Hace falta otro `deploy-vps.sh` cuando la mitad de cliente esté lista; el arranque debe
> imprimir entonces una línea `Denuncias: … · Expulsados: …`. Mientras tanto no rompe nada: la
> app todavía no denuncia.

1. - [x] Redesplegado con `bash infra/nyx-node/deploy-vps.sh root@nyx.neto.chat`. El binario
     instalado da el SHA-256 esperado (`41d56903…`) y `/tmp` quedó limpio.
2. - [x] Arrancó con los topes, con la cadena **exacta** que se esperaba:
     `Relay v2 topes: 1024 MiB/dirección/circuito, 6h0m0s máx., 512 reservas (32 por IP, 512
     por ASN), 8 circuitos por peer`.
3. - [x] PeerID intacto: sigue siendo
     `12D3KooWAyAVyXAdPnj4NScf2PU4iV45j1skg1B2u9gswUpfziY3`. El `node.key` no se tocó (mismo
     SHA-256 antes y después, y coincide con el respaldo de `~/keys/nyx-node/node.key`).
4. - [x] Las cuatro sondas pasan **por nombre** (`/dns4/nyx.neto.chat/…`, que es la forma que
     llevan los móviles): buzón responde, wake responde, round-trip completo, y latencia
     **n=50/50, min=99 ms, p50=103 ms, p95=112 ms, max=131 ms** — algo mejor que la referencia
     del 14 ago (p50 ≈ 105 / p95 ≤ 125). Cero avisos en el journal desde el reinicio, incluido
     el de buffers QUIC: el sysctl aguanta.
5. - [ ] **La prueba que de verdad importa, y la única que sigue pendiente**: una
     **videollamada larga** (>5 min) entre los dos móviles, forzando el relay. Es el escenario
     que los topes por defecto rompían a los ~20 s. **Esperado**: ni corte ni degradación. Si
     se corta, el tope se sube con `-relaydata` en el `ExecStart` sin recompilar nada.
     Aprovecha la misma sesión de la §13, que ya necesita el segundo móvil.
6. - [x] Tablón y likes arrancados: `Tablón: /var/lib/nyx/board (TTL 48h0m0s, tarjeta ≤96 KiB,
     ≤5000 por categoría) · Likes: /var/lib/nyx/likes (cuota propia, ≤500 pendientes)`, y los
     dos directorios creados con permisos `0700` del usuario `nyx`.
   - [ ] Falta la mitad que se ve **en el móvil**: que desaparezca del diagnóstico el error
     recurrente `likes: … protocol not supported`. Mientras el nodo corría el binario viejo,
     `fetchLikes()` fallaba en cada ciclo del `wanLoop` (sin afectar a la mensajería, va en su
     propio `runCatching`); ahora el nodo responde, así que debería dejar de aparecer.

---

## 15. Audio mudo en un sentido en la llamada (2 sep 2026) — **CORREGIDO A CIEGAS, FALTA REPETIR**
**Reporte del autor (2 sep 2026)**: llamada de prueba entre los dos móviles; en el **TECNO no
se oía nada**, mientras que **en el otro lado se oía bien**. O sea: la captura, el cifrado, el
stream y el decodificador del otro extremo funcionaban; lo que falló fue la **reproducción en
el TECNO**. Descartado en el propio aparato antes de tocar código: el volumen de llamada estaba
en **14/15** (`dumpsys audio`, `STREAM_VOICE_CALL`) y el decodificador Opus existe
(`c2.android.opus.decoder`). No hubo rastro en logcat porque el limitador de Transsion silencia
el del proceso y, sobre todo, porque **el motor de audio no informaba de nada**: sus dos hilos
iban envueltos en `runCatching {}` sin `onFailure`, así que un decodificador que no arranca se
veía exactamente igual que una llamada normal, solo que sin voz.

Se corrigieron cuatro cosas plausibles a la vez (ninguna verificada todavía como *la* causa):
el anuncio de códec `'H'` viajaba **una sola vez** por llamada y perderlo dejaba ese sentido
mudo *entera* — ahora se **reanuncia cada ~2 s**; `onRemoteFrame` **descartaba** los frames que
llegaban antes de `start()` y `CallService` arrancaba el motor **después** del bombeo RX —
ahora se encolan y el motor arranca antes; no se pedía **foco de audio**; y el manos libres iba
por `isSpeakerphoneOn`, deprecada y no-op en varios OEM — ahora `setCommunicationDevice` en
API 31+. Además el motor **traza al panel de Diagnóstico**, que es lo que convierte la próxima
prueba en un diagnóstico en vez de otra conjetura.

**Los dos móviles deben llevar el build nuevo**: el reanuncio del `'H'` lo emite el que habla,
no el que escucha.

1. - [ ] Llamada de voz entre los dos móviles. **Esperado**: se oye en ambos sentidos.
2. - [ ] Pase lo que pase, abrir **Ajustes → Diagnóstico** en el TECNO y anotar las líneas del
     motor. Es lo que dice cuál de las cuatro hipótesis era:
     - `🎤 enviando audio en Opus` — la captura arrancó.
     - `🔊 recibiendo audio en Opus` + `🔊 sonando la voz del otro lado` — camino completo, y
       si aun así no se oye el problema es de **encaminamiento/volumen**, no de código.
     - `⚠️ audio: el otro lado nunca anunció su códec` — era la pérdida del `'H'`.
     - `⚠️ audio: N paquetes recibidos y ninguno decodificado` — es el **decodificador** del
       chip, y toca probar forzando AMR-WB.
     - `⚠️ audio: no se pudo abrir la salida de voz` / `el sistema rechazó el modo llamada` /
       `no dio el foco` — es la **política de audio del OEM** (HiOS).
3. - [ ] Probar el botón de **altavoz** durante la llamada: si con altavoz sí se oye y por el
     auricular no, el fallo es de encaminamiento del OEM y no del códec.
4. - [ ] Repetir invirtiendo quién llama: la ventana que se cerró en `startMedia` afectaba
     sobre todo al **que llama**, así que conviene cubrir los dos papeles.

---

## 16. Failover entre los dos nodos de Nyx (plan 1.18) — **PENDIENTE (basta 1 móvil + la Mac)**

El segundo nodo está desplegado y validado desde el 2 sep 2026 (`nyx-node-secaucus`,
InterServer NJ, `nyx2.neto.chat`, PeerID `12D3KooWBCxhFMH5HjSWArXNXkhbWkD2JXkv1U1L4pVGgJWGYBpk`),
es la segunda línea de `DEFAULT_BOOTSTRAP` y el TECNO mantiene conexión **con las dos cajas a
la vez** — comprobado con `ss` en ambas. Lo que **no** está probado es lo único que justifica el
gasto: que apagar una caja no corte la entrega.

Esta prueba **no necesita la colaboradora**: vale un contacto de prueba y apagar un nodo.

1. - [ ] Con el primario **vivo**, enviar un mensaje a un contacto con su app cerrada. Debe
     quedar `SENT` (depósito en el buzón de São Paulo, que es el primero de la lista).
2. - [ ] Parar el primario: `ssh root@nyx.neto.chat 'systemctl stop nyx-node'`.
3. - [ ] Enviar otro mensaje. Debe quedar **igualmente `SENT`**: `MailboxPut` recorre la lista y
     lo deposita en Secaucus. En el diagnóstico de la app, `DHT: conectado` debe **seguir**
     apareciendo — `StartDHT` da por buena la conexión con ≥1 bootstrap vivo, y este es
     justamente el fallo que en Krypta ponía "sin conexión" con la entrega funcionando.
4. - [ ] Abrir la app receptora: los **dos** mensajes deben llegar. `MailboxFetch` drena todos
     los nodos, así que uno viene de São Paulo y el otro de Secaucus.
5. - [ ] Comprobar dónde cayó cada uno, antes de que se retiren:
     `ssh root@nyx2.neto.chat 'find /var/lib/nyx/mailbox -type f | wc -l'`.
6. - [ ] Rearrancar el primario: `ssh root@nyx.neto.chat 'systemctl start nyx-node'` y confirmar
     con `systemctl is-active nyx-node`. **No dejarlo parado**: es el nodo más cercano y el que
     atiende en marcha normal.

Comprobación aparte, y esta sí es de dos móviles: una **llamada forzada por el relay de
Secaucus** (con el primario parado), para ver cuánto se nota de verdad esos ~30 ms extra. La
latencia medida dice que poco, pero medir el RTT no es lo mismo que oírlo.

---

## 17. Build del 24 sep: sincronización con Krypta — **1 MÓVIL VERIFICADO; falta con 2**

El build que sale de la sincronización con Krypta del 24 sep 2026 (ver `docs/SYNC-KRYPTA.md`)
hace **tres migraciones locales en el primer arranque**: la identidad pasa a ir envuelta en el
Keystore, la base sube a v6 (sin `sharedSecret`) y se cifra con SQLCipher. Todas están probadas
en el TECNO con los tests de `:data`, pero **ninguna sobre la base real** de la app.

1. - [x] **Antes de instalar**, copia de seguridad. En vez del `.nybk` se hizo una copia **en
     crudo** con `run-as` (base + WAL + prefs + avatar), que además lleva los mensajes: con
     ella se puede devolver el móvil exactamente al estado anterior.
2. - [x] Instalar y abrir. Debe arrancar con el **mismo PeerID**, los contactos y los matches
     intactos y las vistas previas de la lista **descifrando** (eso prueba que el secreto
     compartido se deriva bien ahora que no está en la base).
3. - [x] Comprobar que la base ya no es legible: `run-as chat.neto.nyx head -c 16
     databases/nyx.db` no debe empezar por `SQLite format 3`.
4. - [~] **Responder citando** (nuevo): deslizar a la derecha un mensaje, y pulsación larga →
     Responder en uno recibido (el menú debe traer Responder · Copiar · Denunciar) y en uno
     propio (píldora con responder y copiar). Enviar texto, foto y nota de voz como respuesta;
     tocar la cita debe saltar al original y resaltarlo.
   **Verificado en el TECNO el 24 sep 2026**, sobre su base real (v5, 1 contacto verificado,
   25 mensajes): tras instalar encima, `nyx.db` empieza por bytes al azar y la identidad solo
   queda como `ed25519_wrapped`; **mismo PeerID** (`12D3KooWL8tmg33x…JDcu`) antes y después;
   el **segundo arranque** —el que tumbaba la app antes de `9e4add1`— arranca; Lucia sigue
   ahí, verificada, y todo el historial visible se descifra (ningún `[cifrado]`).
   Diagnóstico: filtro de conexiones con 3 permitidos (Lucia + los dos nodos), DHT
   conectado, relay OK, Lucia encontrada por rendezvous y wake activo. De la cita solo se
   comprobó la parte que no envía nada: deslizar abre la barra con ✕, y la pulsación larga
   sobre un recibido saca Responder · Copiar · Denunciar. **Falta** enviar una respuesta
   (texto, foto, nota de voz) y tocar la cita.
5. - [ ] Con los dos móviles en este build: la cita debe llegar al otro lado resuelta contra
     su propia base, y «Mensaje no disponible» si el otro vació el chat.

---

## 18. Doble ratchet y depósito ciego entre dos móviles (porte del 24 sep) — **PENDIENTE (2 móviles)**

El build con el doble ratchet (porte de Krypta, ver `docs/SYNC-KRYPTA.md` y `docs/krypta/`)
cifra con claves que cambian con cada mensaje a quien haya **anunciado** protocolo ≥ 2 con el
sobre `V`, y deposita **a ciegas** en el buzón a ese mismo contacto. Con cualquier otro sigue en
v1. Krypta tiene esta misma prueba pendiente (su §16): nadie la ha hecho con dos móviles.

**Aviso antes de instalar en uno solo**: al arrancar, el build nuevo manda el sobre `V` a cada
contacto. Un cliente con el manejo de «sobre desconocido» (desde el porte de las respuestas
citadas, 24 sep) lo ignora; **el build del 2 sep no**: lo pintaría como un mensaje de texto
basura. Por eso conviene actualizar **los dos móviles a la vez**, o aceptar esa burbuja rara en
el que vaya por detrás.

**TECNO actualizado el 24 sep 2026 a las 11:50** (copia en crudo previa de la base v6, prefs
y ficheros): las migraciones 6→7→8→9 corrieron sobre la base real sin tumbar la app, el segundo
arranque va bien, Lucia sigue ahí y todo el historial visible se lee (ningún `[cifrado]` ni
«no compatible»); red en verde (filtro 3 permitidos, DHT, relay, Lucia encontrada, wake). El
anuncio `V` a Lucia salió en el primer arranque (en el segundo ya no queda nada pendiente), así
que **si su móvil sigue con el build del 2 sep verá una burbuja rara**: es ese anuncio, no un
mensaje suyo. Falta instalarle el APK del escritorio y seguir desde el punto 1.

1. - [ ] Los dos móviles con este build. Tras un ciclo WAN (≤ 3 min), cada uno debe tener al otro
     con `peerProtocol ≥ 2` (se ve en que los mensajes siguientes ya no llevan la cabecera v1;
     en el diagnóstico, el anuncio sale una vez por contacto).
2. - [ ] Mensajes en los dos sentidos, **también a la vez** (los dos escribiendo): las épocas
     están pensadas para que no se bifurquen, y es lo primero que conviene ver en vivo.
3. - [ ] Con uno de los dos cerrado: el mensaje debe depositarse **a ciegas** (en el nodo,
     `ls /var/lib/nyx/mailbox/` muestra un directorio de 64 hex, no un PeerID) y llegar al abrir.
4. - [ ] Foto, nota de voz y GIF: los adjuntos se guardan cifrados (`FileVault`), así que la nota
     debe reproducirse y el GIF animarse desde memoria.
5. - [ ] Una llamada: la clave se negocia ahora dentro del sobre `C`; debe conectar y oírse igual.
6. - [ ] Historial anterior intacto (las filas de antes se convierten en segundo plano).
7. - [ ] **Si algo va mal**: `ChatService.RATCHET_SEND = false` en un build devuelve los envíos a
     v1 sin tocar lo guardado (el interruptor de emergencia de Krypta).

---

## 10. DCUtR directo en celular (gate de NAT) — **BLOQUEADO por hardware**
Requiere **2 SIMs de operadoras distintas** (CGNAT real). Medir si la conexión sube a
directa (DCUtR) o se queda en relay.

1. - [ ] Con ambos móviles en datos móviles (operadoras distintas), enviar mensajes y revisar
     el diagnóstico: ¿aparece conexión directa o todo va por relay/buzón?
2. - [ ] Medir latencia directa vs. relay.

---

## Verificado en 1 móvil (no requiere el segundo)
- **Avisos, auditoría del 13 ago**: `KryptaNotificationsTest` (instrumentado, 4/4 en el
  TECNO/Android 15) cubre la acumulación por contacto (MessagingStyle), que cancelar un
  contacto no toca al otro, que `cancelAllMessages` barre el canal **sin** tirar el permanente
  del servicio, y que el sistema **acepta** la notificación de llamada con `CallStyle` +
  full-screen intent (es donde el sistema rechaza en caliente, no en el build).
  `USE_FULL_SCREEN_INTENT` sale `granted=true` en `dumpsys package`. En vivo: tres "Probar
  aviso" seguidos dan **una** notificación de conversación acumulada; ir a inicio y volver a
  abrir la app deja la bandeja limpia de mensajes con el "Conectado —" del servicio intacto
  (comprobado con `dumpsys notification` y captura del panel).
- **Bloqueo de capturas (13 ago)**: con `FLAG_SECURE`, `adb shell screencap` de la app sale
  **totalmente en negro** (solo se ven las barras del sistema, que no son de Krypta), y
  ⋮ → "Capturar pantalla" dentro del chat genera un PNG correcto con toda la UI en
  `Pictures/Krypta` (el menú desplegable no aparece: se esperan dos fotogramas). Queda por
  comprobar a mano en el móvil, sin adb: el gesto nativo de captura (debe salir el aviso del
  sistema), un grabador de pantalla (debe grabar negro) y la miniatura de recientes (vacía).
  **Acotado al chat (21 ago)**: el flag ya no se pone en `MainActivity`, sino al entrar en la
  pantalla de chat y se quita al salir. Pendiente de comprobar en el móvil: (a) `adb shell
  screencap` **con un chat abierto** sale negro; (b) el mismo comando en la **lista de chats,
  ajustes y ayuda** sale con la UI normal; (c) entrar y salir del chat varias veces mantiene
  ese comportamiento (el flag se pone/quita, no se queda pegado); (d) al ir a "recientes"
  desde un chat la miniatura sale vacía, y desde la lista sale normal; (e) ⋮ → "Capturar
  pantalla" sigue guardando el PNG correcto.
- **Retoques de UI portados de Krypta (21 ago) — PENDIENTE de mirar en el móvil**: es un
  cambio solo visual, así que la única prueba posible es verlo. En la **lista vacía** (hace
  falta un móvil sin contactos, o borrarlos): título "Aún no tienes contactos" y los tres
  pasos numerados, con el fondo del Scaffold en `surfaceContainerLow` separándose de las
  filas. En **Ajustes**: en cada tarjeta el título debe leerse claramente por encima de su
  descripción — título 2sp más grande y en negrita, descripción en cursiva. Comprobar en
  **claro y oscuro**, que es donde estos tonos de `surfaceContainer*` se han torcido antes.
- **Contenido del teclado (13 ago)**: en el TECNO, con un contacto de usar y tirar, las
  pestañas **GIF y stickers** de Gboard ya abren (antes: "la app no admite insertar aquí"); un
  sticker con fondo transparente se pinta **sobre el teal de la burbuja**, no sobre un cuadro
  negro (arreglo de `WEBP_LOSSY` en `ImageCodec`). Un **GIF de Tenor se envía troceado**
  (diagnóstico: "→ archivo enviado … (2 trozos)") y la burbuja **se anima**: dos capturas con
  un segundo de diferencia muestran fotogramas distintos. La vista previa de la lista dice
  "🎞 GIF". Las dos entradas nuevas de la ayuda (el aviso fijo del servicio y el contenido del
  teclado) se leen en pantalla.
  - [ ] **Pendiente con 2 móviles**: que el GIF llegue **animado al receptor** (aquí solo se
    comprobó la burbuja propia, que usa la copia local; la del receptor la reensambla
    `DiskFileStore`). Probar también con el receptor **desconectado** (entrega por buzón: 4 MB
    es el tope precisamente para caber en su cupo de 5 MiB).
- **Preparación para Play (23 jul)**: AAR regenerado con alineación de **16 KB**
  (`-extldflags=-Wl,-z,max-page-size=16384`; las 4 ABIs a `0x4000`, `zipalign -c -P 16` OK) y
  **copia automática de Google desactivada** (`allowBackup="false"`; `dumpsys package` ya no
  lista `ALLOW_BACKUP`). Con el AAR nuevo instalado en el TECNO: la app arranca, el estado es
  **"conectado"** (DHT), los contactos siguen y las vistas previas descifran. AAB de release
  firmado regenerado (~82 MB) y verificado por dentro. Checklist completo del lanzamiento en
  [PLAY-STORE.md](PLAY-STORE.md).
- **No puedes añadirte a ti mismo (23 jul)**: `ChatService.addContact` rechaza el PeerID
  propio (`require` → `IllegalArgumentException`) y `ChatViewModel` muestra el motivo exacto;
  además, si el PeerID ya estaba guardado con otro nombre, avisa del renombrado en vez de
  heredar el chat anterior en silencio. Verificado en el TECNO por adb: Nuevo contacto →
  nombre "PruebaAutoAlta" + PeerID propio → **"Ese es tu propio PeerID: pide a tu contacto
  el suyo"** en rojo bajo la barra y **no** se crea el contacto. Unit test
  `addContact rejects your own peerId`. Nota: esto retira el truco de auto-envío que se usaba
  para probar el buzón en un solo móvil (ya cubierto por tests de Go y `ChatServiceTest`).
- **Vaciar chat / eliminar contacto (17 jul)**: pulsación larga en la lista → diálogo
  "Vaciar chat / Eliminar contacto", y menú **⋮** en la barra del chat con las mismas
  acciones; ambas piden confirmación destructiva. Verificado por adb en el TECNO con un
  contacto desechable ("BorrarTest", PeerID del nodo Windows): long-press → vaciar →
  confirmación; abrir su chat → ⋮ → eliminar → vuelve a la lista y la fila desaparece;
  Lucia y SinVerificar intactos. Todo local (sin protocolo); unit tests en
  `ChatServiceTest` + `DiskFileStoreTest`. **Falta un matiz en vivo**: vaciar un chat que
  tenga **archivos/notas de voz reales** y comprobar con `run-as` que los ficheros de
  `files/krypta_files/` (ensamblados y copias en `sent/`) desaparecen del disco — la
  verificación en vivo se hizo sobre un chat sin adjuntos (el borrado de ficheros está
  cubierto por `DiskFileStoreTest`, pero no se observó aún en el móvil).
- **Selector de tema (16 jul)**: Ajustes → tarjeta "Apariencia" con 3 botones
  (Sistema/Claro/Oscuro; por defecto Sistema). `ThemePreference` (pref en `krypta_settings`)
  + `resolveDark` (puro, `ThemePreferenceTest`). Verificado en el TECNO: pulsar "Claro" pasa
  toda la app a tema claro **en caliente** (sin reiniciar) y marca la opción; "Sistema"
  vuelve a seguir el modo del móvil.
- **Ayuda in-app (16 jul)**: icono **?** en la barra superior de conversaciones y de Ajustes
  → pantalla "Ayuda" con un FAQ corto en tarjetas desplegables agrupadas por categoría
  (`ui/HelpScreen.kt` + `ui/HelpContent.kt`). Ayuda contextual: icono **ⓘ** en las tarjetas
  "Tu identidad" y "Recepción en segundo plano" de Ajustes → diálogo breve. Verificado en el
  TECNO (tema oscuro): abrir la Ayuda, desplegar una pregunta (chevron rota, respuesta
  aparece), y el diálogo "Tu PeerID" con botón "Entendido". Datos del FAQ cubiertos por
  `HelpContentTest`. Onboarding de primera vez: pendiente (fase posterior, acordado).
- **Formas de avatar por PeerID (16 jul)**: en la lista de conversaciones el avatar de cada
  contacto ya no es solo un círculo — la **forma** (círculo, squircle, hexágono, pentágono,
  octágono) se deriva del PeerID igual que el color (`ui/theme/AvatarShape.kt`). Verificado
  en el TECNO: Lucia → pentágono redondeado, SinVerificar → squircle, ambos con la inicial
  bien centrada. **Falta comprobar con un contacto EN LÍNEA** que el punto verde de "en
  línea" (reubicado a (0.70, 0.84) del recuadro) quede sobre el cuerpo de una forma no
  circular (hexágono/pentágono) y no flotando en la esquina vacía — no había ningún contacto
  conectado durante la verificación.
- **Bloqueo de la app (16 jul)**: Ajustes → "Bloqueo de la app" → interruptor "Pedir
  desbloqueo para entrar" (huella/cara/PIN del sistema, BiometricPrompt; Krypta no guarda
  secretos) + selector "Al instante / 1 min / 5 min". Verificado por adb en el TECNO: el
  interruptor abre el diálogo nativo (huella + "Usar patrón"), cancelar no lo activa; con
  la pref forzada, el arranque en frío cae en "Krypta está bloqueada" (sin filtrar
  contenido), el prompt salta solo, cancelar mantiene el bloqueo y "Desbloquear" lo
  relanza. **Ciclo con dedo real VERIFICADO por el autor (16 jul)**: activar autenticando,
  bloquear/desbloquear con huella — "marchó bien" (probado con gracia de 1 min); después
  lo dejó desactivado por preferencia personal, la función queda opcional y operativa.
  (Matiz no aislado explícitamente: atender una llamada entrante con la app bloqueada —
  el gate va tras la rama de CallScreen, cubierto por diseño.)
- **Rediseño de UI Material 3 (12 jul)**: tema verde-teal claro/oscuro, icono de launcher
  nuevo, lista de conversaciones (avatar, vista previa descifrada, hora, badge de no leídos
  que se limpia al abrir el chat), pantalla de Ajustes con los controles técnicos, chat con
  burbujas asimétricas. Verificado en el TECNO en ambos temas; **sin cambio de protocolo ni
  de esquema de DB** (mezclar versiones no rompe nada, pero conviene actualizar ambos).
  El APK del 12 jul está en `~/Desktop/krypta-arm64-debug.apk`.
- **UI-3 del chat (12 jul)**: separadores por día ("Hoy"/"Ayer"/"lunes 6 de julio"),
  agrupación de burbujas consecutivas, hora + checks dentro de cada burbuja, hoja inferior
  de adjuntos (Foto/Archivo), y nota de voz **mantener-y-soltar** (mantener graba, soltar
  envía, <1 s se descarta; toque corto = grabación fijada con Cancelar/Enviar). Verificado
  en vivo en el TECNO, incluida una nota enviada por mantener-y-soltar al contacto propio.
  De paso se cazó y arregló un bug del gesto: si la fila de entrada se sustituía durante la
  grabación mantenida, el gesto se cancelaba y "soltar" no enviaba.
- **7d proximidad (12 jul)**: en llamada de voz (sin altavoz/vídeo) se adquiere el
  `PROXIMITY_SCREEN_OFF_WAKE_LOCK` y se libera al colgar — verificado por `dumpsys power`
  (ACQ al llamar, REL al colgar). Falta la prueba física (oreja → pantalla se apaga, se
  reenciende al alejar) en la llamada real de dos móviles (§9.9).
- **Multi-nodo, lado cliente (12 jul)**: el campo de bootstrap acepta varios nodos (uno
  por línea); el bridge deposita en el primero vivo y retira/escucha de todos. Verificada
  la **regresión con un solo nodo** (conecta y envía igual que antes); el **failover real**
  se probará con el segundo nodo. **(16 jul) El segundo nodo está DESPLEGADO**: el PC
  Windows del autor, expuesto como `krypta2.neto.chat` (runbook en la sección "Segundo nodo
  en Windows" de [infra/node/README.md](../infra/node/README.md)). PeerID
  `12D3KooWNGNzFsntPcabJ3DxmYKuXzSD6skeTaeepsnbntc6JTEm`; verificado desde la Mac (conexión
  libp2p completa por wss + sondas de buzón y wake OK). `DEFAULT_BOOTSTRAP` ya trae ambos
  nodos; en el TECNO se borró la pref antigua de un solo nodo para que caiga al default
  (conectado ✓). **Queda la prueba de failover con 2 móviles** (Fase C del runbook): ambos
  con el APK del 16 jul (si el 2.º móvil guardó bootstrap manual alguna vez, pegar las dos
  líneas), apagar el nodo de la Mac (`launchctl unload …chat.neto.krypta.node.plist`),
  enviar con el receptor cerrado → debe salir SENT (buzón del nodo Windows) y notificar al
  abrir; recargar el nodo de la Mac al acabar.
  **(23 jul) El intento de prueba con una segunda persona ("Jimena") NO llegó a ejecutarse**:
  el PeerID dado de alta era el **del propio TECNO**, no el de ella. Como `Contact.id` **es**
  el PeerID, el alta hizo `upsert` sobre el contacto de auto-envío que ya existía de las
  pruebas de buzón — heredó su chat (mensajes del 4–12 jul, incluido "prueba-multinodo") y
  parecía un contacto real, pero los mensajes iban al propio móvil. Diagnosticado sacando
  `databases/krypta.db` por `run-as` y derivando el PeerID propio de `krypta_identity.xml`
  (coincidían). **Arreglado el mismo día** (ver la entrada del guardarraíl más abajo). Para
  rehacer la prueba: eliminar ese contacto (long-press → Eliminar contacto), pedirle a ella
  su PeerID **desde su pantalla de Ajustes** y volver a darla de alta; la verificación de
  identidad hay que repetirla (el escudo actual no vale, se comparó contra uno mismo).
- **Respaldo de identidad (12 jul)**: ciclo completo en el TECNO — Ajustes → "⬆ Exportar
  copia" (frase-clave + SAF a Descargas, archivo `.krbk` de ~289 B) → "⬇ Importar copia"
  (mismo archivo + frase-clave) → diálogo "Identidad restaurada" con el PeerID → "Cerrar
  Krypta" → al reabrir, **mismo PeerID**, contactos intactos y vistas previas descifrando
  (secretos re-derivados OK). La restauración **en un móvil distinto** (el caso real) se
  probará cuando toque migrar/preparar un segundo dispositivo; los mensajes antiguos no
  viajan en la copia (solo identidad + contactos), y una frase-clave errónea se rechaza
  (cubierto por `IdentityBackupTest`).
- **QR de verificación** (4 jul): el QR se genera y renderiza; el botón "Escanear" pide
  permiso de cámara y abre la `CaptureActivity` de ZXing. Falta el escaneo real entre 2
  móviles (§2).
- **Migraciones Room** (4 jul): un contacto (con su flag `verified`) **sobrevive al salto
  v3→v4** instalando encima sin desinstalar — ya no se pierden datos al actualizar. Nota: al
  cambiar el id de un canal de notificación (no la DB) los datos igual se conservan; lo que
  antes borraba era `fallbackToDestructiveMigration`, ya retirado.
- **Banner "identidad sin verificar"** (4 jul): aparece en el chat de un contacto no
  verificado y desaparece al verificar (Camarada verificado no lo muestra). Clicable → abre
  el diálogo de verificación.
- **Intervalo WAN adaptativo (batería)** (4 jul): con la app conectada al nodo real, el
  diagnóstico muestra "wake activo: bucle relajado (180s)"; sin wake vuelve a 30 s. Falta
  medir el ahorro real de batería en una sesión larga (no bloqueante).

## Ya verificado en vivo con 2 móviles (histórico)
- **Videollamada (7c)** (16 jul): llamada de voz + 🎥 vídeo entre los dos móviles, todo
  funcionó bien con los ajustes del 6 jul (320×240/12fps/250kbps, descarte GOP,
  `keepScreenOn`), en red **mixta** (WiFi ↔ datos móviles). ✅ (§11)
- **Sesión completa 5 jul**: mensajes ✅ (con READ, §4), imágenes ✅, archivos multi-trozo ✅
  (§6), notas de voz 2/3 (§7), primera llamada de voz real: clara y sin eco pero corte a
  ~20 s (§9, causa y fix identificados), latencia en datos móviles p95=220 ms (§8). ✅
- **Imágenes (v1 en línea) + notificación** (4 jul): foto elegida → comprimida → enviada →
  **la colaboradora la recibe** y la notificación funciona. ✅ (antiguo §6)
- **Archivo PDF troceado (2 trozos, 84 KB)** (4 jul): llegó y fue **leído**. El caso
  multi-trozo perdido (.bin de 150 KB) sigue abierto en §6.
- **Mensajería WAN por Circuit Relay v2 tras NAT** (26 jun–1 jul): mensaje `SENT` por relay.
- **Buzón store-and-forward (entrega offline)** (3 jul): receptor cerrado → `SENT` vía buzón
  → al abrir, el mensaje llega y descifra.
- **Wake (aviso instantáneo)** (3 jul): depósito → retirada en ~3 s; con la app cerrada, la
  notificación (versión previa) llegó. *La nueva UX de notificación (§1) reemplaza esa parte
  y vuelve a estar pendiente.*
