# Salida a Google Play — estado y pendientes (Nyx)

Reescrito el **5 oct 2026** para Nyx (plan 6.4). La versión anterior era la auditoría de
Krypta del 23 jul 2026; lo técnico que sigue valiendo (16 KB, R8, símbolos, sin backup) se
ha conservado con los nombres de Nyx. Lo que decide si Nyx entra en Play ya no es técnico:
es la política de contenido. El porqué de cada requisito de esa parte está en
[NYX-POLITICA-CONTENIDO.md](NYX-POLITICA-CONTENIDO.md); aquí solo se lleva la cuenta.

Marca las casillas según se cierren, con la fecha de verificación.

## Registro de versiones generadas

**Anota aquí cada AAB que se genere y marca cuál se subió.** Play rechaza un `versionCode`
repetido, y git dice qué se compiló pero no qué llegó a la tienda. Los huecos en la
numeración están permitidos (solo tiene que crecer). Nyx es una ficha nueva
(`chat.neto.nyx`), así que empieza de cero: los números de Krypta no cuentan.

| versionCode | versionName | Fecha | Estado |
|-------------|-------------|-------|--------|
| 1           | 1.0         | —     | en `app/build.gradle.kts`; aún no se ha generado ningún AAB para Play |

## Listo

### Técnico
- [x] **Keystore propio de Nyx** (14 ago 2026): `~/keys/keys_apk/nyx.jks` vía
      `keystore.properties` (git-ignored). **Nunca el de Krypta**: compartirlo ataría los dos
      productos a una misma clave de Play App Signing. Verificado que `:app:assembleRelease
      -PslimAbi` firma con `CN=Arturo Silva` (SHA-256 `f83a8f2b…19d1`).
- [x] **R8 activo** con las reglas que preservan el puente gomobile (`go.**`,
      `chat.neto.nyx.bridge.**`, `go.Seq$Proxy`) en [app/proguard-rules.pro](../app/proguard-rules.pro).
- [x] **Símbolos nativos para Play**: `ndk { debugSymbolLevel = "FULL" }`.
- [x] **targetSdk 36**.
- [x] **Páginas de 16 KB**: `build-aar.sh` enlaza con `-z,max-page-size=16384`; las 4 ABIs
      de `libgojni.so` en `0x4000`, comprobado de nuevo al regenerar el AAR (16 ago, 24 sep).
      **Hay que volver a comprobarlo cada vez que se regenere el AAR.**
- [x] **Sin copia automática de Google**: `allowBackup="false"` y exclusiones en los dos XML.
      La única copia es el `.nybk` cifrado con la contraseña del usuario.
- [x] **FGS `specialUse`, lado app**: `foregroundServiceType="specialUse|microphone"` con su
      `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`. Falta el formulario de Console (abajo).
- [x] **Datos locales cifrados** (24 sep 2026): base SQLCipher, identidad envuelta con el
      Keystore, adjuntos cifrados en reposo.

### Lo que exige la política de contenido generado por usuarios (UGC)
- [x] **Bloquear** (plan 4.1–4.3, 23 ago 2026): desde el chat, la lista de conversaciones y la
      tarjeta del tablón. Corta mensajes, llamadas y "me interesa", y oculta la tarjeta.
      Lista de bloqueados con desbloqueo en *Ajustes › Privacidad*.
- [x] **Denunciar desde cada pieza de contenido** (4.4/4.4b/4.8): tarjeta del tablón, ⋮ del
      chat y pulsación larga en un mensaje recibido. Llega al operador cifrada a su clave.
- [x] **El operador puede actuar** (3.13): `nyx-report` descifra en la máquina del operador y
      `ban` expulsa del tablón **en los dos nodos**. Procedimiento en
      [MODERACION.md](../infra/nyx-node/MODERACION.md).
- [x] **Términos aceptados antes de publicar** (4.5b): `TermsScreen` bloquea la primera
      publicación, con versión (`TERMS_VERSION`) para obligar a aceptar de nuevo si cambian.
- [x] **Puerta de edad 18+** (4.5): primera pantalla de la app, por encima de todo lo demás;
      al rechazarla se cierra la app.
- [x] **Nadie escribe sin interés mutuo** (`Like.canMessage`): un "me interesa" recibido no
      abre el chat. Es el argumento anti-acoso más fuerte y conviene decirlo en la ficha.
- [x] **El tablón no admite fotos**: solo avatares dibujados por la app, filtrados (RF-09) para
      que no se pueda pedir un menor. Reduce la superficie de moderación a texto y dibujo.
- [x] **Política de privacidad redactada para Nyx** (6.3, 5 oct 2026):
      [politica-privacidad.html](politica-privacidad.html). Cuenta el tablón público, los
      "me interesa", las denuncias, la edad 18+, qué ve cada nodo y dónde están los nodos.
      Falta publicarla (abajo).

## Bloqueantes antes de enviar a revisión

### Documentos públicos
- [ ] **Publicar la política de privacidad en una URL propia** (plan 6.9). Play exige URL, no
      un archivo del repo. **Ojo**: `nyx.neto.chat` es el registro `A` del nodo primario en
      nube gris, y no sirve HTTP. Hace falta otro nombre (p. ej. `privacidad.nyx.neto.chat`,
      o una ruta en otra web) y **no tocar** el registro del nodo.
- [ ] **Términos de uso + Normas de comunidad públicos** (plan 0.4), en URL propia. Contenido
      mínimo en la §6 de NYX-POLITICA-CONTENIDO: solo mayores de 18, **prohibición explícita
      de CSAE**, qué es objetable en el tablón, que las conversaciones son E2EE y el operador
      no las lee, cómo denunciar, plazos de actuación. Lo exigen dos políticas a la vez (UGC y
      Child Safety Standards). La `TermsScreen` de la app tiene que enlazar a esta versión.
- [x] **Dirección de contacto** (5 oct 2026): `info@4000msnm.com`, ya en la §16 de la política.

### Seguridad infantil (obligatoria para apps de citas, haya o no menores)
- [ ] **Punto de contacto de seguridad infantil** (plan 0.5): correo real y atendido, y quien
      responde por el procedimiento. Va en las Normas públicas y en Console.
- [ ] **Procedimiento escrito de actuación ante CSAM**, incluido el reporte a NCMEC de un caso
      confirmado. MODERACION.md cubre expulsar y conservar la denuncia; falta el paso de
      reportar. Sin esto, la declaración de Console sería falsa.
- [ ] **Formulario Child Safety Standards en Play Console** (plan 0.6).

### Formularios de Play Console
- [ ] **Seguridad de los datos.** **Ya no vale el "no recopilamos nada" de Krypta**: el tablón
      envía datos a servidores del desarrollador. Borrador, a revisar contra las definiciones
      de Play en el momento de rellenarlo:
      - *Recopilados y compartidos con otros usuarios, opcional*: apodo y presentación
        (información personal / otra información), intereses, avatar dibujado (contenido
        generado por el usuario), identificador de la app (PeerID → "ID de dispositivo u
        otros ID"). Finalidad: funcionalidad de la app. Se pueden borrar: sí, retirando la
        tarjeta; caducan a las 48 h.
      - *Recopilados, opcional*: denuncias (otros mensajes en la app), que el operador sí
        puede leer. Finalidad: seguridad y cumplimiento.
      - *No recopilados*: mensajes, fotos, audio y vídeo de las conversaciones (E2EE, el
        desarrollador no puede acceder; Play lo excluye de "recopilado").
      - Cifrado en tránsito: sí (libp2p Noise/TLS en todas las conexiones). Sin terceros,
        sin anuncios, sin analítica.
      Tiene que coincidir con la política de privacidad; si cambia una, se cambia la otra.
- [ ] **Clasificación de contenido** (cuestionario IARC) como app social/de citas con
      interacción entre usuarios. **Público objetivo: solo 18+.** Declarar la puerta de edad
      como lo que es, **autodeclaración**, en vez de dejar que lo pregunte el revisor.
- [ ] **Cumplimiento de exportación de cifrado** (la pregunta por usar E2EE).
- [ ] **Formulario del FGS `specialUse`** (*Contenido de la app*). Lo revisa una persona.
      Texto base, del manifiesto: *"Conexión P2P persistente (libp2p) para recibir mensajes
      E2EE sin servidores de push de terceros"*, más el motivo de que ningún otro tipo encaje
      (no hay push de terceros; `dataSync` lo mata Android 15 a las 6 h). Plan B por si lo
      deniegan: entrega solo con la alarma de latido (≤ ~2 min).
- [ ] **Declarar `USE_FULL_SCREEN_INTENT`**. Uso: **Sí**; función principal: **llamadas**.
      Descripción lista para pegar:

      > Nyx es una app para conocer gente con mensajería y llamadas de voz y vídeo cifradas de
      > extremo a extremo.
      >
      > El permiso se usa en un único punto: mostrar la pantalla de llamada entrante cuando el
      > teléfono está bloqueado o con la pantalla apagada. La notificación es de categoría
      > CATEGORY_CALL, usa Notification.CallStyle.forIncomingCall e incluye las acciones de
      > contestar y rechazar, igual que la app de teléfono del sistema.
      >
      > Nyx no utiliza servicios de notificaciones push de terceros: mantiene su propia
      > conexión cifrada para recibir las llamadas. Sin el intent de pantalla completa, una
      > llamada entrante con el móvil bloqueado solo dejaría un aviso discreto en la bandeja y
      > el usuario perdería la llamada.
      >
      > No se usa para ningún otro fin: no hay anuncios, ni promociones, ni avisos que no sean
      > una llamada entrante en curso.

      Verificable en el código: un solo `setFullScreenIntent` (`NyxNotifications`), disparado
      solo con la llamada en `RINGING`. Si se añade otro uso, hay que rehacer la declaración.
      Para un posible vídeo de demostración (móvil bloqueado → entra la llamada), el escenario
      **sigue sin probarse en vivo** (PRUEBAS-PENDIENTES §5.5): probarlo antes de grabar.
      Plan B: quitar el permiso; la llamada sigue sonando y vibrando, pero sin ocupar la pantalla.
- [ ] **Justificar `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`** (entrega en segundo plano sin push
      de terceros).
- [ ] **Prueba cerrada previa**: con una cuenta de desarrollador personal posterior a nov 2023,
      Play pide 12 testers durante 14 días antes de abrir producción. Son dos semanas de
      calendario: conviene arrancarla en cuanto haya un AAB. Si Nyx se sube desde la misma
      cuenta que Krypta, el requisito se aplica igual a la ficha nueva.

### Ficha de la tienda
- [ ] **Sin léxico adulto**, ni en la ficha ni en la app (NYX-POLITICA-CONTENIDO §4): nada de
      "adultos", "sin censura", "picante" ni sinónimos como reclamo; nada que sugiera
      encuentros a cambio de algo. Lo que sí: sin identidad real, perfil pseudónimo opcional,
      **nadie puede escribirte sin interés mutuo**, bloquear y denunciar integrados, cifrado
      de extremo a extremo, llamadas de voz y vídeo (el revisor del permiso de pantalla
      completa comprueba que las llamadas existen).
- [ ] **Decir con precisión qué se modera**: el tablón sí; las conversaciones, no, porque el
      operador no puede leerlas. Las herramientas del usuario dentro del chat son bloquear y
      denunciar.
- [ ] **Assets**: icono 512 (de la luna creciente de la fase 5), gráfico destacado 1024×500,
      capturas y descripciones. Las capturas del tablón no deben mostrar nada que no pasaría
      la propia moderación. **El chat no se puede capturar con el gesto del móvil**
      (`FLAG_SECURE`): usa ⋮ → *Capturar pantalla*, que guarda en *Imágenes › Nyx*. Las demás
      pantallas se capturan normalmente.
- [x] **Monetización revisada contra UGC** (5 oct 2026, [MONETIZACION.md](MONETIZACION.md)):
      la primera versión sale **sin monetización**, así que no hay perfil de pagos, ni Billing,
      ni nada que declarar en la seguridad de los datos. La propina `tipAddress` queda
      descartada (riesgo de citas compensadas) y cerrada en el código el 6 oct 2026 (plan 4.18).

## No bloquea Play, pero sí abrir al público

- [x] **Dos nodos en proveedores y continentes distintos** (2 sep 2026): Vultr São Paulo y
      InterServer Secaucus. `check-nodes.sh` pasa las cinco sondas en los dos (5 oct 2026).
- [x] **Topes finitos del relay** (desplegados el 21 ago 2026).
- [x] **`node.key` de los dos nodos respaldados y verificados** (derivan su PeerID real).
- [ ] **Alerta de tráfico de salida en Vultr** (plan 1.19): relayv2 no tiene tope agregado.
- [x] **Respaldo de la clave privada del operador fuera de la máquina** (6 oct 2026, hecho por
      el autor). Si se pierde, no se puede leer ninguna denuncia pasada y cambiarla exige otra
      versión en Play (la parte pública va compilada en el APK).
- [x] **Aviso de denuncias instalado** (6 oct 2026): LaunchAgent `chat.neto.nyx.denuncias`,
      cada 6 h y al iniciar sesión, preguntando a las dos cajas; registro en
      `~/Library/Logs/nyx-denuncias.log`.
- [x] **Vigilancia de los nodos** (6 oct 2026): LaunchAgent `chat.neto.nyx.nodos`, cada
      30 min, que confirma cada fallo desde la otra caja antes de avisar, para no confundir un
      nodo caído con una ruta rota (el caso de São Paulo ese mismo día; ver OPERACION.md).
- [ ] **Textos en `strings.xml`**: la UI está escrita directamente en Kotlin y solo en
      español. No bloquea publicar en Latinoamérica; bloquea traducir.
- [ ] **No ampliar a EE. UU. desde Console sin más**: allí las leyes de verificación de edad
      piden la Play Age Signals API (NYX-POLITICA-CONTENIDO §5). Es trabajo de código.

## Pruebas en vivo que no publicaría sin cerrar

Ver [PRUEBAS-PENDIENTES.md](PRUEBAS-PENDIENTES.md). Casi todas piden el segundo móvil:

- [ ] §1 (plan 1.16): mensajería entre dos móviles con el doble ratchet y el buzón ciego.
- [ ] §3 (plan 4.11): el producto de punta a punta (publicar, descubrir, "me interesa" en un
      sentido sin chat, match con chat, bloquear, denunciar, puerta de edad).
- [ ] §4: llamadas, empezando por el audio en los dos sentidos.
- [ ] §5: aviso de mensaje con la app cerrada y llamada entrante con el móvil bloqueado.
- [ ] §6: failover entre nodos (basta un móvil y la Mac; hay que parar el primario un rato).
- [ ] §7.1: los casos negativos de la verificación anti-MITM (el positivo ya pasó el 23 ago).
