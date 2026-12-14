# Manual de Nyx

> Estado del documento: **5 de octubre de 2026**. Nyx todavía **no está publicada en Google
> Play**; se prueba con un APK. El detalle técnico vigente está en
> [architecture.md](architecture.md), y lo que falta para publicar, en
> [PLAY-STORE.md](PLAY-STORE.md). Este manual es para quien **usa** la app.

## Índice

1. [Qué es Nyx](#1-qué-es-nyx)
2. [Empezar](#2-empezar)
3. [Conocer gente: el tablón](#3-conocer-gente-el-tablón)
4. [Conversaciones](#4-conversaciones)
5. [Llamadas de voz y vídeo](#5-llamadas-de-voz-y-vídeo)
6. [Tu seguridad: bloquear, denunciar, verificar](#6-tu-seguridad-bloquear-denunciar-verificar)
7. [Tus datos y tu teléfono](#7-tus-datos-y-tu-teléfono)
8. [Ajustes](#8-ajustes)
9. [Preguntas frecuentes](#9-preguntas-frecuentes)
10. [Nyx frente a otras apps](#10-nyx-frente-a-otras-apps)
11. [Cómo funciona por dentro (resumen)](#11-cómo-funciona-por-dentro-resumen)
12. [Glosario](#12-glosario)

---

## 1. Qué es Nyx

Nyx es una app para **conocer gente**, solo para **mayores de 18 años**, en la que las
conversaciones son **privadas de verdad**: están cifradas de extremo a extremo y nadie más que
tú y la otra persona puede leerlas, ni siquiera quien opera Nyx.

Tres ideas resumen cómo funciona:

- **No hay cuenta.** Ni teléfono, ni correo, ni contraseña. Tu identidad es una clave que se
  genera en tu móvil la primera vez que abres la app.
- **Te descubren por el tablón, si tú quieres.** Puedes publicar una tarjeta con un apodo, una
  franja de edad, tus intereses, una presentación y un rostro **dibujado** (nunca una foto).
  La tarjeta es pública mientras está publicada, como mucho 48 horas.
- **Nadie puede escribirte sin interés mutuo.** Un "Me interesa" no abre ninguna conversación.
  El chat aparece solo cuando las dos personas han mostrado interés: eso es un **match**.

Además de este manual, la app trae una **Ayuda** (icono **?** en la lista de conversaciones y
en Ajustes) con respuestas cortas que funcionan sin conexión.

---

## 2. Empezar

### 2.1 Instalar

Mientras Nyx no esté en Google Play, se instala con un archivo APK:

1. En el móvil, permite **Instalar apps desconocidas** para la app desde la que abras el APK
   (navegador, gestor de archivos…).
2. Abre el archivo (`nyx-arm64-debug.apk`) e instálalo.

Hace falta **Android 11 o superior**. Nyx se instala aparte de Krypta: las dos pueden
convivir en el mismo teléfono, pero **no se comunican entre sí**.

### 2.2 La primera vez

1. **Edad.** Lo primero que ves es la pregunta de si tienes 18 años o más. Si respondes que
   no, la app se cierra. Es una declaración tuya: Nyx no tiene cuentas ni puede comprobar
   documentos, y lo dice así.
2. **Tu identidad.** Sin que hagas nada, Nyx genera tu identidad. Su parte pública es tu
   **PeerID**, una cadena larga que empieza por `12D3KooW…`. Lo ves y lo puedes copiar en
   **Ajustes → Tu identidad**. No dice nada de ti.
3. **Permisos.** Android te los pide cuando hacen falta: avisos al arrancar, micrófono la
   primera vez que grabes o llames, cámara la primera vez que escanees un QR o actives el
   vídeo. Nyx también te pedirá que la excluyas del **ahorro de batería**, para poder
   recibir mensajes con la app cerrada (ver [§7.3](#73-recibir-con-la-app-cerrada)).

La app se conecta sola a la red de Nyx. No hay nada que configurar.

---

## 3. Conocer gente: el tablón

El tablón se abre con el icono de la **brújula** ("Descubrir") en la barra superior de la
lista de conversaciones.

### 3.1 Mirar

Verás las tarjetas que otras personas han publicado. **Mirar no publica nada**: puedes usar
el tablón solo para mirar. Si no aparece nadie, verás "Todavía no hay nadie por aquí"; si no
se pudo consultar, verás un error con **Reintentar**. Son dos cosas distintas: en la primera
basta con volver más tarde; en la segunda, con reintentar.

No verás tu propia tarjeta ni la de las personas que hayas bloqueado.

### 3.2 Tu perfil

Desde el tablón, el icono de persona abre **Mi perfil**. Lo que escribes ahí se guarda en tu
móvil al momento, pero **no se publica hasta que pulses "Publicar mi perfil"**.

| Campo | Qué es | Límite |
|---|---|---|
| **Apodo** | Como quieras que te vean. No tiene que ser tu nombre real | 20 caracteres |
| **Franja de edad** | Un rango, no tu edad exacta: basta para encontrarse y da menos datos | entre 18 y 99 |
| **Intereses** | Separados por comas: "cine, senderismo, cocinar" | 5 intereses |
| **Sobre ti** | Una presentación corta | 250 caracteres |
| **Rostro** | Un dibujo hecho por la app (ver abajo) | — |

Los contadores se ponen en rojo si te pasas, en lugar de cortar tu texto sin avisar.

**El rostro.** Nyx no admite fotos en el tablón: una foto es el dato más identificable que
existe, y el tablón es público. Por defecto tu rostro se genera a partir de tu PeerID, así
que es solo tuyo y no tienes que hacer nada. Si prefieres otro, abre **Elegir rasgos**, elige
**uno por rasgo** (peinado, color de pelo, piel, ojos, nariz, cejas, barba, gafas, ropa, fondo…)
y pulsa **Dibujar**. Tocar otro rasgo del mismo tipo lo cambia, y lo que llevas elegido aparece
arriba con una ✕ para quitarlo. Lo que no elijas se queda como en tu rostro propio: si solo
eliges unas gafas, el resto de la cara no cambia. Lo elegido se recuerda, así que al volver
puedes añadir o quitar rasgos sin empezar de cero; **El mío** vuelve al rostro propio sin
nada añadido.

> Un rostro dibujado **no sirve para saber quién es alguien**: cualquiera puede describir la
> misma cara. Para eso está la verificación de identidad ([§6.3](#63-verificar-la-identidad)).

### 3.3 Publicar y retirar

- La primera vez que publiques, Nyx te enseña los **Términos de uso del tablón**: nada de
  contenido sexual explícito, no acosar, no suplantar a nadie. Hay que aceptarlos para
  publicar.
- Lo que se publica es una **copia de cómo está tu perfil en ese momento**. Si lo editas
  después, vuelve a publicar para que se vea el cambio.
- La tarjeta **caduca sola a las 48 horas**. Para seguir en el tablón, vuelve a publicar.
- **Retirarlo del tablón** (en Mi perfil) la borra al momento.

**Lo que es público**: el apodo, la franja de edad, los intereses, la presentación, el rostro
y tu PeerID. Cualquiera que use Nyx puede verlos mientras la tarjeta esté publicada, y podría
hacerle una captura. No pongas nada que no quieras que se vea. Tus conversaciones, en cambio,
siguen siendo privadas.

### 3.4 "Me interesa" y match

El botón principal de cada tarjeta cambia según en qué punto estéis:

| Lo que pone | Qué significa |
|---|---|
| **Me interesa** | Aún no has mostrado interés. Tócalo para hacerlo |
| **Le has dicho que te interesa** | Ya lo hiciste; falta que esa persona haga lo mismo |
| **Le interesas · corresponder** | Esa persona se interesó por ti. Si tocas, hay match |
| **Match · abrir conversación** | Interés mutuo: ya podéis hablar |

Cuando el interés es mutuo, Nyx crea el contacto con el apodo de la tarjeta y te avisa,
aunque tengas la app cerrada. Desde ahí, es una conversación normal ([§4](#4-conversaciones)).

Que alguien te diga "Me interesa" **no le permite escribirte**: solo lo ves tú, y decides si
corresponder. Es la regla central contra el acoso en Nyx.

---

## 4. Conversaciones

### 4.1 Con quién puedes hablar

- Con tus **matches** (se añaden solos).
- Con alguien que **ya conoces**: pulsa **Nuevo contacto** en la lista de conversaciones,
  escribe un nombre (solo lo ves tú) y su PeerID, que te habrá pasado por otro medio.

Nyx no entrega mensajes ni llamadas de quien no es tu contacto. No se puede añadir a uno
mismo, ni a alguien que hayas bloqueado.

**El avatar de la lista** no es una foto: es la inicial del nombre que le pusiste sobre un
color y una forma que salen de su PeerID. Si un contacto conocido apareciera de pronto con
otra forma o color, su PeerID habría cambiado.

### 4.2 Mensajes

- **Texto**, con enlaces que se pueden tocar. Estados: reloj (enviando), ✓ (enviado),
  ✓✓ (entregado), ✓✓ en color (leído).
- **Fotos y archivos**: botón del clip → *Foto* o *Archivo*. Las fotos se comprimen solas.
  Los archivos llegan hasta 8 MB (si la otra persona está desconectada, el límite real ronda
  los 5 MB).
- **GIF y stickers** directamente desde las pestañas del teclado.
- **Notas de voz**: mantén pulsado el micrófono para grabar y suelta para enviar. Un toque
  corto deja la grabación fijada con **Cancelar** y **Enviar**. Menos de 1 segundo se
  descarta.
- **Mantén pulsado un mensaje** para **Responder** citándolo, **Copiar** el texto o, si lo
  recibiste, **Denunciar este mensaje**.
- Si un mensaje queda como **no enviado**, tócalo para reintentar.

Si la otra persona está desconectada, el mensaje espera cifrado en un nodo de Nyx y le llega
en cuanto se conecta, normalmente en segundos.

### 4.3 Privacidad en el chat

- Mientras tienes un chat abierto, el teléfono **no permite capturas ni grabación de
  pantalla**, y la conversación no aparece en la vista de apps recientes. Si necesitas una
  captura, usa **⋮ → Capturar pantalla**; se guarda en *Imágenes › Nyx*. Recuerda que esa
  imagen ya está fuera del cifrado.
- Las claves de cifrado **cambian con cada mensaje** con los contactos que tienen Nyx al día.
  Así, aunque alguien consiguiera tu identidad más adelante, no podría leer lo anterior.

---

## 5. Llamadas de voz y vídeo

- El botón del teléfono en la barra del chat inicia una **llamada de voz**: pantalla completa
  con avatar, nombre, cronómetro y botones para silenciar, altavoz, vídeo y colgar.
- Durante la llamada, el botón de **vídeo** enciende tu cámara. Si el vídeo falla, la voz
  sigue. Puedes **cambiar de cámara**, arrastrar tu vista previa, y un toque muestra u oculta
  los controles.
- En llamada de voz, la pantalla se apaga al acercarte el teléfono a la oreja.
- Una llamada entrante suena y vibra aunque el móvil esté en silencio, y con la pantalla
  bloqueada la ocupa entera, como la app de teléfono. Se puede contestar **sin desbloquear
  Nyx**.

---

## 6. Tu seguridad: bloquear, denunciar, verificar

### 6.1 Bloquear

Desde el chat (**⋮ → Bloquear**), manteniendo pulsada la conversación en la lista, o desde
una tarjeta del tablón (**⋮ → Bloquear**).

- Es **inmediato y silencioso**: esa persona no recibe ningún aviso.
- Dejan de llegarte sus mensajes, llamadas y "Me interesa", y su tarjeta deja de salirte en el
  tablón. Si estabas en llamada con ella, se cuelga.
- La conversación se conserva (por si quieres denunciar después).
- Revisa y deshaz bloqueos en **Ajustes → Privacidad → Perfiles bloqueados**. Ahí cada
  bloqueo aparece por su PeerID, porque puede ser de alguien que nunca fue tu contacto.

### 6.2 Denunciar

Desde el chat (**⋮ → Denunciar**), desde un mensaje recibido (mantener pulsado →
**Denunciar este mensaje**) o desde una tarjeta del tablón (**⋮ → Denunciar**).

1. Elige el motivo: acoso o amenazas, contenido sexual no solicitado, parece una persona menor
   de edad, spam o estafa, suplantación de identidad, u otro.
2. Si quieres, cuenta qué ha pasado.
3. Desde un chat, puedes marcar **Adjuntar los últimos mensajes como prueba**. Antes de
   enviar ves exactamente qué texto se adjunta. Es la única vez que algo de una conversación
   sale del cifrado, y solo si lo marcas tú. Las fotos y archivos nunca se adjuntan.
4. **Denunciar y bloquear**: la persona queda bloqueada al momento, aunque el envío falle.

La denuncia llega cifrada a quien modera Nyx, que es el único que puede leerla. **Qué puede
hacer**: retirar del tablón el perfil de esa persona e impedir que publique otro. **Qué no
puede hacer**: leer vuestras conversaciones ni borrar mensajes, porque no tiene forma de
acceder a ellos. **Se modera el tablón, no tus conversaciones**: dentro del chat, tus
herramientas son bloquear y denunciar.

Si la denuncia no se pudo enviar, la app te lo dice y te ofrece guardarla en el teléfono.

### 6.3 Verificar la identidad

Lo único que podría engañarte es que alguien te pase un PeerID falso haciéndose pasar por otra
persona. Para descartarlo:

1. En el chat, abre **Verificar identidad**.
2. Comparad el **número de seguridad** de 60 dígitos (en persona o por llamada): es el mismo
   en los dos teléfonos si nadie está en medio.
3. O, en persona, que cada uno escanee el **código QR** del otro. Si coincide, el contacto
   queda marcado con un **escudo**; si no, la app avisa.

---

## 7. Tus datos y tu teléfono

### 7.1 Dónde están tus cosas

Tus contactos, conversaciones, archivos, matches y bloqueos están **solo en tu teléfono**, en
una base de datos cifrada. Lo único que sale de él a la vista de otros es la tarjeta que
publiques. Los detalles, incluido qué ve cada nodo y cuánto lo guarda, están en la
[política de privacidad](politica-privacidad.html).

### 7.2 Borrar

- **Vaciar chat** (⋮ en el chat, o mantener pulsada la conversación): borra los mensajes y
  sus archivos de tu teléfono y conserva el contacto.
- **Eliminar contacto**: además borra el contacto. Si vuelves a añadirlo, tendréis que
  verificar la identidad de nuevo.
- Las dos acciones son definitivas: no hay papelera ni copia en ningún servidor. Solo afectan
  a tu teléfono; la otra persona conserva lo suyo.

### 7.3 Recibir con la app cerrada

Nyx mantiene un aviso permanente discreto (un servicio en primer plano) para recibir mensajes
y llamadas sin servicios de notificación de Google. Para que funcione bien:

- Acepta la **excepción de ahorro de batería** que pide la app.
- En móviles que cierran apps en segundo plano (Xiaomi, TECNO/Transsion, Huawei…), entra en
  **Ajustes → Recepción en segundo plano** y quita las restricciones del fabricante.
- Hay además un latido cada ~2 minutos que reintenta la entrega. **Pero no lo arregla todo**:
  algunos móviles (comprobado en un TECNO con HiOS) congelan la app y suprimen también ese
  latido, y ahí los mensajes no se avisan hasta que abres Nyx. No se pierden: el nodo los guarda
  hasta 7 días. Las llamadas, en cambio, no suenan: al abrir la app aparecen como perdidas, a la
  hora en que te llamaron.

**Qué enseña un aviso.** Por defecto, quién escribe y el texto del mensaje, como cualquier
mensajería. Ese texto **sale de Nyx**: se ve en la pantalla de bloqueo (según cómo tengas el
sistema) y lo pueden leer las apps con acceso a notificaciones, como la de un reloj. En
**Ajustes → Contenido de los avisos** puedes elegir:

- **Todo**: quién escribe y el mensaje.
- **Solo nombre**: quién escribe y cuántos mensajes, sin el texto.
- **Nada**: un único aviso "Nyx · Mensaje nuevo", sin decir de quién. El aviso de un match
  dice solo "Tienes una novedad".

Con el **bloqueo de la app** activado, el texto no se enseña nunca, elijas lo que elijas. Y en
la pantalla de bloqueo, cuando el sistema oculta lo sensible, ni los mensajes ni los matches
llevan nombre.

### 7.4 Copia de seguridad

Tu identidad solo existe en tu teléfono. **Si lo pierdes sin copia, pierdes tu PeerID**: tus
contactos tendrían que volver a añadirte y tus matches se perderían.

- **Ajustes → Copia de seguridad → Exportar** crea un archivo `.nybk` protegido con una
  frase-clave que eliges. Lleva tu identidad y tu lista de contactos (no las conversaciones).
- **Importar**: eliges el archivo, escribes la frase-clave y la app se cierra para aplicar la
  identidad.
- Guárdalo en un sitio seguro: quien tenga el archivo y la frase-clave puede hacerse pasar por
  ti.

Nyx no se copia en Google Drive; esta es la única copia posible.

---

## 8. Ajustes

| Sección | Para qué |
|---|---|
| **Tu identidad** | Ver, copiar y compartir tu PeerID |
| **Copia de seguridad** | Exportar e importar el `.nybk` ([§7.4](#74-copia-de-seguridad)) |
| **Red local** | Encontrar contactos en la misma WiFi como atajo. Desactivado por defecto: Nyx funciona por internet sin él |
| **Bloqueo de la app** | Pedir huella, cara o el PIN del móvil para entrar, y cuándo volver a bloquear (al instante, 1 min o 5 min). Nyx no guarda ninguna contraseña. Activarlo y desactivarlo pide autenticarse |
| **Privacidad** | Perfiles bloqueados |
| **Contenido de los avisos** | Todo, Solo nombre o Nada ([§7.3](#73-recibir-con-la-app-cerrada)) |
| **Apariencia** | Tema Sistema, Claro u Oscuro, al instante, y el fondo del chat: Liso, Puntos, Líneas, Nyx (lunas, candados y llaves muy tenues; el de por defecto) o Suave. Es una preferencia de este móvil: no se envía a nadie ni va en la copia |
| **Red** | Lista de nodos de Nyx. Viene configurada; no hace falta tocarla |
| **Recepción en segundo plano** | Probar un aviso y abrir los ajustes del sistema ([§7.3](#73-recibir-con-la-app-cerrada)) |
| **Diagnóstico** | Estado de la conexión y un registro técnico, útil para reportar problemas |

---

## 9. Preguntas frecuentes

**¿Necesito número de teléfono o correo?** No.

**¿Por qué no puedo escribirle a alguien desde el tablón?** Porque solo se puede hablar con
interés mutuo. Toca "Me interesa"; si esa persona corresponde, se abre el chat.

**¿Sabe la otra persona que la he bloqueado?** No. No recibe ningún aviso.

**¿Quién puede leer mis mensajes?** Solo tú y la otra persona. Quien opera Nyx tampoco.

**¿Qué sabe de mí el nodo?** El contenido de tus conversaciones, nada. Sí ve tu IP mientras
estás conectado, cuándo lo estás, y puede deducir qué PeerID se conocen. Y ve en claro tu
tarjeta, si la publicas. Está todo en la [política de privacidad](politica-privacidad.html).

**¿Puedo poner una foto?** No en el tablón. Dentro de una conversación sí puedes enviar fotos,
y ahí van cifradas.

**¿Qué pasa si cambio de móvil?** Con una copia `.nybk`, la importas y sigues siendo tú. Sin
ella, empiezas con una identidad nueva.

**¿Funciona con datos móviles?** Sí, igual que con WiFi.

**¿Por qué a veces un mensaje tarda un par de minutos en avisar?** Algunos fabricantes cortan
la red de las apps en segundo plano. Revisa [§7.3](#73-recibir-con-la-app-cerrada).

---

## 10. Nyx frente a otras apps

Comparación orientativa con lo habitual en las grandes apps de citas y con Signal. Las otras
apps cambian sus condiciones; esto refleja su funcionamiento general, no un análisis de cada
una.

| | **Nyx** | **App de citas habitual** | **Signal** |
|---|---|---|---|
| Registro | Ninguno: una clave en tu móvil | Teléfono, correo o cuenta de una red social | Número de teléfono |
| Perfil | Apodo, franja de edad, intereses y rostro dibujado; caduca en 48 h | Fotos reales, a menudo edad exacta y ubicación aproximada | No hay perfil público |
| Ubicación | No se usa | Suele usarse para mostrar a quién tienes cerca | No se usa |
| Mensajes | Cifrados de extremo a extremo; el operador no puede leerlos | En general guardados en los servidores de la empresa, que puede acceder a ellos | Cifrados de extremo a extremo |
| Escribir sin interés mutuo | No | Depende de la app | Cualquiera con tu número |
| Moderación | Del tablón público; en el chat, bloquear y denunciar | Puede abarcar los mensajes | No modera contenido |
| Servidores | Dos nodos propios que no guardan conversaciones | Infraestructura central de la empresa | Infraestructura central de Signal |
| Madurez | Proyecto nuevo, sin publicar y sin auditoría externa | Productos maduros con millones de usuarios | Producto maduro y auditado |

Lo que Nyx **no** ofrece (todavía): usar la misma cuenta en varios dispositivos, búsqueda por
cercanía, verificación de edad o identidad real, ni una auditoría de seguridad externa.

---

## 11. Cómo funciona por dentro (resumen)

Para el detalle completo, ver [architecture.md](architecture.md).

- **Red P2P** (libp2p). Los teléfonos se hablan directamente cuando pueden. Si no, a través de
  un **relay** que solo reenvía datos cifrados. Dos contactos se encuentran cada día en un
  punto de una tabla distribuida (DHT) que solo ellos pueden calcular.
- **Dos nodos** de Nyx (São Paulo y Nueva Jersey) hacen de punto de entrada a la red, relay,
  **buzón** para quien está desconectado, **aviso** instantáneo al móvil, tablón, bandeja de
  "Me interesa" y buzón de denuncias. Si uno cae, el otro sigue.
- **Cifrado**: clave por pareja acordada a partir de las identidades (X25519). Encima, un
  **doble ratchet** que cambia la clave a cada mensaje. Con contactos al día, el buzón guarda
  los mensajes bajo una etiqueta que no dice de quién ni para quién son.
- **En el teléfono**: base de datos cifrada (SQLCipher), identidad y claves protegidas por el
  almacén de claves de Android, y adjuntos cifrados en disco.

---

## 12. Glosario

- **PeerID**: tu identificador público en Nyx. Es tu clave pública, no contiene datos tuyos.
- **Tablón**: el lugar donde se publican las tarjetas para que otras personas te encuentren.
  Es lo único público de Nyx.
- **Match**: interés mutuo. Abre la conversación y crea el contacto.
- **Cifrado de extremo a extremo (E2EE)**: solo quien envía y quien recibe pueden leer el
  contenido.
- **Número de seguridad**: 60 dígitos que dos contactos comparan para confirmar que nadie se
  hace pasar por el otro.
- **Nodo**: servidor de Nyx que ayuda a los teléfonos a encontrarse y a entregarse mensajes,
  sin poder leerlos.
- **Buzón**: donde espera, cifrado, un mensaje para alguien que está desconectado.
- **Relay**: nodo que reenvía tráfico cifrado entre dos teléfonos que no pueden conectarse
  directamente.
- **Doble ratchet**: técnica que cambia la clave de cifrado a cada mensaje, para que una clave
  robada no abra lo ya enviado.
