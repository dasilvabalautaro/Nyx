# Sincronización con Krypta

Registro de qué se ha arreglado en **Krypta** y qué se hizo con ello aquí. Lo pide la
sección "Relación con Krypta a largo plazo" de [PLAN-NYX.md](PLAN-NYX.md): Nyx hereda ~90%
del transporte y la criptografía de Krypta (`native-bridge/libp2p/bridge.go`,
`:p2p-signaling`, `:core`, `:data`, el nodo), ese código sigue recibiendo arreglos allí, y
cada arreglo es un fallo que Nyx **también tiene**. Sin esta tabla, dentro de un año nadie
sabrá qué se revisó.

## Cómo se usa

La dirección es **de Krypta a Nyx y nunca al revés**. La config lo impone, no la disciplina:

```sh
git remote -v
# origin    git@github.com:dasilvabalautaro/Nyx.git      (fetch/push)
# upstream  git@github.com:dasilvabalautaro/Krypta.git   (fetch)
# upstream  no_push                                       (push)  → falla al resolver la URL
```

*(El `upstream` estaba en HTTPS y ni siquiera podía hacer `fetch` — el repo es privado y no
hay credenciales HTTPS en la máquina. Pasó a SSH el 21 ago 2026, que es lo que autentica.)*

Qué hay en Krypta que aquí falta:

```sh
git fetch upstream
git log --oneline upstream/main --not HEAD          # candidatos
for c in $(git log --format=%h upstream/main --not HEAD); do
  grep -q "$c" docs/SYNC-KRYPTA.md || echo "SIN DECIDIR: $c $(git log -1 --format=%s $c)"
done                                                 # lo que de verdad falta
```

El `git log` a secas **no sirve** como "no queda nada": el porte es un `git am`, o sea un
commit nuevo con otro SHA, así que el commit original de Krypta se queda en esa lista para
siempre aunque esté portado. Por eso el segundo bucle cruza cada candidato con la tabla de
abajo, donde está *todo* lo revisado — portado y "no aplica" por igual. Si imprime algo, es
que apareció algo que nadie ha mirado; si no imprime nada, la tabla está al día. Esto obliga
a **anotar en la tabla también lo que se descarta**: un commit que no esté en ella vuelve a
salir en cada repaso.

Traer un commit:

```sh
tools/port-from-krypta.sh <sha-de-krypta>
```

El script reescribe el parche con la sustitución de marca del rebrand y lo pasa por
`git am`, y deja el rastro en el propio commit (`Ported-from-Krypta: <sha>`). Si falla,
`git am --abort` y a mano — **sin `git am -3`**, que resuelve contra el blob original de
Krypta y ensucia el conflicto. Detalle completo en el plan.

**Ojo con los docs**: los de Nyx (`CLAUDE.md`, `docs/architecture.md`, `docs/PLAY-STORE.md`,
`docs/PRUEBAS-PENDIENTES.md`, `docs/politica-privacidad.html`) todavía son literalmente los
de Krypta — el rebrand documental es la tarea 6.1 del plan. Mientras siga así, sus hunks se
aplican con el parche **sin** sustituir (`git apply --include='docs/*' <parche original>`);
con "Nyx" en las líneas de contexto no encajan. Cuando se haga la 6.1, esto se invierte.

**No se portan** (se anotan como "no aplica"): commits de `infra/fdroid-repo`, de la ficha o
los docs de Play de Krypta, y cambios en `data/schemas/` (los esquemas divergen desde la v5).
Un commit que toque `native-bridge/libp2p/*.go` sí se porta, pero **exige regenerar el AAR**
después: el `.aar` no está en git.

## Tabla

| Commit de Krypta | Fecha | Qué es | Aquí |
| --- | --- | --- | --- |
| `ec892c2` | 12 dic 2026 | Docs: la 9 (1.7.1) de Krypta aceptada en Play | **No aplica**: ficha de Krypta. |
| `73818e1` | 12 dic 2026 | versionCode 9 / 1.7.1 de Krypta | **No aplica**: versión de Krypta. |
| `a2a71fd` | 27 oct 2026 | Docs: transparencia GenAI (NLnet), postulación Restack y dossier técnico | **No aplica**: la postulación y la revisión externa son de Krypta. |
| `dc019aa` | 18 oct 2026 | versionCode 8 / 1.7 de Krypta | **No aplica**: versión de Krypta. |
| `913d8f8` | 18 oct 2026 | Una retirada del buzón a la vez (`Mutex`); archivos del buzón con la hora de depósito y llamada perdida con la del invite | **Portado** el 14 dic 2026: el código, con el parche sustituido; en el test, un import a mano y el constructor con `FakeBlocks`/`FakeLikes`. La retirada de **likes** queda dentro del mismo `Mutex`, porque va pegada a la del buzón y la piden los mismos disparadores. Docs de Nyx a mano (arquitectura, MANUAL §7.3, PRUEBAS-PENDIENTES §10.8, ayuda); especificación refrescada en `docs/krypta/`. Falta prueba en móvil. |
| `8fbc5ac` | 12 oct 2026 | Auditoría del 12 oct (O-1…O-11): ack tras persistir también por ratchet, entrega directa con acuse (`/msg/1.1.0`), acuses de lectura acotados, contenido de los avisos, latido de 45 s, base abierta en la primera consulta, chat por tramos, y `ChatService`/`ChatViewModel`/`ChatScreens` repartidos | **Portado** el 14 dic 2026, por **fusión a tres bandas** (el script no entraba: 21 ficheros rechazados). `ChatService` tomó el lado de Krypta y lo propio de Nyx se rehízo en las piezas nuevas: el bloqueo es `blocked_peers` (`Outbox.requireNotBlocked` pasa a `suspend`, `Outbox.isBlocked` para los filtros), `block`/`unblock` y la guarda de `addContact` van a `ContactService`, borrar un contacto borra su like, y `fetchLikes`, `reportExcerpt` (ahora sobre `observeRecent`) y `observeBlocked` siguen en `ChatService`. Sin `ContactRepository.setBlocked` (O-3 aquí solo cubre verificar y el anuncio). La UI se repartió **sobre el código de Nyx**, declaración a declaración, porque el `MessageBubble.kt` de este commit es la burbuja de antes de `d820f5f`, ya portada aquí: se conservan la burbuja nueva, el menú de denuncia, el tablón y la navegación propia. Nuevo aquí: el aviso de **match** respeta «Contenido de los avisos». AAR regenerado; docs de Nyx (arquitectura, manual, política, CLAUDE.md, PRUEBAS-PENDIENTES §10) a mano; la auditoría copiada a `docs/krypta/`. 463 tests JVM y Go con `-race` en verde; falta prueba en móvil. |
| `d820f5f` | 14 dic 2026 | Chat: burbuja con cola, foto/GIF dentro de la burbuja, contraste de la recibida (`ChatColors`) y cinco fondos del chat | **Portado**, a mano en parte: la burbuja aquí sigue en `ChatScreens.kt` (el reparto de `8fbc5ac`, aún sin portar entonces, la sacó a `MessageBubble.kt`), así que sus hunks se aplicaron allí —desde el porte de `8fbc5ac` vive ya en `MessageBubble.kt`—; el menú con "Denunciar este mensaje" se queda. Adaptado: los colores de `ChatColors` con el matiz rotado a la paleta índigo (mismo L* y croma, mismos contrastes); el motivo de marca del fondo "Nyx" es la luna del icono, no la burbuja con candado. Mismo fondo por defecto que Krypta. Docs de Krypta (`CLAUDE.md`, `HISTORIAL.md`) no aplican; manual, arquitectura y PRUEBAS-PENDIENTES §7.7 escritos aquí. Falta prueba en móvil. |
| `0c054eb` | 12 oct 2026 | Versión del protocolo del contacto en «Verificar identidad»; Diagnóstico de 150 líneas | **Portado** en `a1c1883`, limpio. |
| `d364c7e` | 12 oct 2026 | Docs: pruebas con dos móviles del 12 oct | **No aplica**: resultados de las pruebas de Krypta (`PRUEBAS-PENDIENTES.md`). |
| `63d0032` | 11 oct 2026 | Docs: estado de la fase 3 de la auditoría interna | **Copiado** a `docs/krypta/AUDITORIA-interna-2026-10-11.md` en el refresco de este repaso. |
| `e3e8808` | 11 oct 2026 | Rediseño del linaje: tope, relevo (solo v4) y aviso (W-4, W-6) | **Portado** en `63f0fb3`. A mano: la entrada de ayuda de W-6 (aquí cita `docs/krypta/`) y la `Pareja` de los tests (`FakeBlocks`/`FakeLikes`). Los likes no pasan por el relevo. El modelo M2b va en `docs/krypta/formal/`. |
| `a88a7f9` | 11 oct 2026 | Docs: propuesta del rediseño del linaje | **Copiado** con `docs/krypta/DISENO-ratchet.md` (§1.13, ya como implementado). |
| `ed26e11` | 11 oct 2026 | Modelos en Tamarin M1 y M2 | **Copiado** a `docs/krypta/formal/` (con M2b). Describen Krypta con sus etiquetas `krypta-…`; el protocolo es el mismo. |
| `7ea3efc` | 11 oct 2026 | Protocolo v4: raíz separada de las cadenas y época 0 atada (W-15, W-16) | **Portado** en `ad51512`, limpio. Las etiquetas nuevas salen `nyx-rtc-root4`/`nyx-rtc-chain4`, coherentes con el prefijo de aquí. |
| `4100f5f` | 11 oct 2026 | `secure_delete` en cada conexión | **Portado** en `610ed34`; las importaciones a mano. |
| `f0fa581` | 11 oct 2026 | Fase 1 de la auditoría: llamadas estrictas, huellas de la época 0 sin poda (base v10), modo de protección visible | **Portado** en `134f3c1`. A mano: el parser del sobre `C` (aquí le sigue el `L`), el test de migración (`TEST_DB`) y el constructor del test de protección. **La base de Nyx pasa a v10** con la misma `MIGRATION_9_10`; el `10.json` es el de Nyx. |
| `ef949cf` | 11 oct 2026 | Auditoría interna; W-15 y W-16 fijadas en `RatchetCompromisoTest` | **Portado** en `ea4b120` el código (test y dos comentarios de etiquetas); la auditoría, copiada a `docs/krypta/`. |
| `9017e89` | 11 oct 2026 | Docs: revisión pagada como vía, congelación, especificación en inglés | **No aplica**: el proceso de revisión de Krypta. La copia de referencia aquí es la española. |
| `e7c009f` | 11 oct 2026 | Docs: el OTF rechazó la solicitud; NLnet | **No aplica**: proceso de revisión de Krypta. |
| `d0d9b00` | 4 oct 2026 | Docs: la 1.6 de Krypta subida a Play | **No aplica**: ficha de Krypta. |
| `a638f61` | 3 oct 2026 | Docs: archivos entre dos móviles y parón nocturno | **No aplica**: pruebas de Krypta. |
| `4e1db03` | 3 oct 2026 | versionCode 7 / 1.6 de Krypta | **No aplica**: versión de Krypta. |
| `98354a6` | 22 sep 2026 | Docs: manual al día (identidad en Keystore, pendientes de Play) | **No aplica**: solo docs de Krypta (`MANUAL.md`, `CLAUDE.md`). |
| `cb1688a` | 22 sep 2026 | Docs: identificador de la solicitud al OTF | **No aplica**: solo docs de Krypta (revisión externa de Krypta). |
| `7e3c969` | 22 sep 2026 | Docs: solicitud enviada al OTF Security Lab | **No aplica**: solo docs de Krypta (revisión externa de Krypta). |
| `e66448b` | 22 sep 2026 | Docs: clave PGP en la respuesta 16 del OTF | **No aplica**: solo docs de Krypta (revisión externa de Krypta). |
| `ecedb9a` | 22 sep 2026 | Clave PGP para recibir hallazgos del OTF | **No aplica**: solo docs de Krypta y su clave pública. Si Nyx quiere un canal de avisos de seguridad, necesita su propia clave, no la de Krypta. |
| `a642758` | 21 sep 2026 | Reintentar reenvía el archivo, no su descriptor | **Portado** en `b8dd6d0`. |
| `58b2286` | 18 sep 2026 | Docs: los nodos los opera 4000MSNM S.R.L.; marco de metadatos | **No aplica**: solo docs de Krypta. Quién opera los nodos de Nyx es una decisión del autor que no se hereda. |
| `dd95f04` | 18 sep 2026 | Docs: el wake v2 da la correlación en vivo en un paso | **Pendiente — bloque «buzón ciego»** (ver abajo). |
| `04efc41` | 18 sep 2026 | Textos de usuario sobre lo que ve el nodo | **Portado en parte** en `7c2a59b`: entrada de ayuda nueva sobre metadatos (pareja por el punto de cita, conexión, IP). La frase de la etiqueta opaca no, porque aquí aún se deposita por PeerID. |
| `3acc004` | 15 sep 2026 | Docs: respuesta al criterio de protocolo maduro | **No aplica**: solo docs de Krypta (revisión externa). |
| `1980d3c` | 15 sep 2026 | Docs: referencias genéricas a la revisión independiente | **No aplica**: solo docs de Krypta (revisión externa). |
| `fadb9fc` | 15 sep 2026 | Docs: respuesta al registro de hallazgos AK-2026-001 | **No aplica**: solo docs de Krypta (revisión externa). |
| `ebf2d43` | 15 sep 2026 | Test de protocolo H-5 y fuera los bytes NUL del fuente | **Portado** en `b8dd6d0`. |
| `f8d9a75` | 15 sep 2026 | Ayuda: qué hacer si tras importar la copia no llegan mensajes (W-6) | **Portado** en `b8dd6d0` (entrada de ayuda W-6 y la hora automática al importar). |
| `f119237` | 15 sep 2026 | Docs: revisión de diseño independiente (W-6, W-14, KCI) | **Docs de Krypta**: el diseño que describen está copiado en `docs/krypta/` (sin rebrandear), que es lo que cita el código portado. |
| `fe21111` | 15 sep 2026 | Llamadas: invite repetido (H-7) y W-8 | **Portado** en `b8dd6d0`. |
| `ea088b1` | 14 sep 2026 | Docs: AAR reproducible comprobado; NDK real de binarios anteriores | **No aplica**: solo docs de Krypta; lo que importaba ya entró con `8d02875`. |
| `8d02875` | 14 sep 2026 | AAR reproducible y ligado a su commit | **Portado** en `2830bf3`, con el script. Verificado: go1.26.4, NDK 26.1, JDK 25, las cuatro ABI con páginas de 16 KB, el commit dentro y sin rutas locales. |
| `d820609` | 14 sep 2026 | Docs: release revision-externa-1 publicada | **No aplica**: solo docs de Krypta. |
| `26bd405` | 14 sep 2026 | `build-aar.sh` funciona en un clon limpio | **Portado** en `6429ab7`, solo el `mkdir -p ../libs`; el resto son docs de la revisión externa. |
| `a97cbab` | 14 sep 2026 | Revisión del protocolo: clave y nonce repetidos, mensajes perdidos, versión que bajaba | **Portado** en `b8dd6d0`. El H-6 (re-añadir no desbloquea) no aplica: aquí `addContact` rechaza un PeerID bloqueado. |
| `8c4d874` | 12 sep 2026 | Docs: comparación con Signal, SECURITY.md, rotación | **Portado solo el hunk de ayuda** en `055e757` (la copia recupera PeerID y contactos, no conversaciones). El resto no aplica. |
| `f562c33` | 12 sep 2026 | `security.txt` en los nodos y vigilancia que avisa al cambiar | **Pendiente, menor**: el `security.txt` lleva el contacto de Krypta y el resto toca `deploy-caddy.sh`, que Nyx no usa. Rehacerlo con datos de Nyx cuando haya canal de avisos. |
| `16a1c4a` | 12 sep 2026 | Depósito ciego por contacto y fuzzing del parseo | **Portado** en `b8dd6d0`: el depósito ciego ya se enciende por contacto (protocolo ≥ 2). |
| `5e11f05` | 12 sep 2026 | Una sola conexión por nodo, sin WebSocket redundantes | **Portado** en `04e20eb`; el campo `wsPruned` a mano. Aquí la WebSocket de sobra viene del ws/8081 que identify aprende, no de Caddy. |
| `cb42f47` | 12 sep 2026 | Límite de ritmo en la retirada del buzón | **Portado** en `7886db2`, solo la retirada v1 (el hunk y el test de v2 son del buzón ciego). La bandeja de likes no pasa por este límite. Desplegado el 24 sep. |
| `ecf6833` | 12 sep 2026 | Licencia MIT o Apache-2.0 y README | **No aplica**: la licencia de Nyx la decide el autor; no se hereda de Krypta. |
| `3abeada` | 11 sep 2026 | Docs: fases 1 y 2 del post-cuántico | **Pendiente — bloque «post-cuántico»** (ver abajo). |
| `7eca8df` | 11 sep 2026 | Primitiva post-cuántica (ML-KEM-768), sin protocolo | **Pendiente — bloque «post-cuántico»** (ver abajo). No cambia nada por sí sola: solo tiene sentido junto al diseño que la usa. |
| `13037ec` | 11 sep 2026 | Docs: diseño post-cuántico cerrado | **Pendiente — bloque «post-cuántico»** (ver abajo). |
| `87d6152` | 11 sep 2026 | Docs: la v3 se anuncia sola tras el salto de versión | **Docs de Krypta**: el diseño que describen está copiado en `docs/krypta/` (sin rebrandear), que es lo que cita el código portado. |
| `69dd3b3` | 11 sep 2026 | Docs: relleno por tramos | **Docs de Krypta**: el diseño que describen está copiado en `docs/krypta/` (sin rebrandear), que es lo que cita el código portado. |
| `d2523ff` | 11 sep 2026 | Rellenar el tamaño por tramos dentro del cifrado | **Portado** en `b8dd6d0`. |
| `7f2bbac` | 11 sep 2026 | Docs: ventana de deduplicación | **Docs de Krypta**: el diseño que describen está copiado en `docs/krypta/` (sin rebrandear), que es lo que cita el código portado. |
| `dd1d8e0` | 11 sep 2026 | La deduplicación se acota por tiempo | **Portado** en `b8dd6d0`. |
| `04b6e43` | 10 sep 2026 | Docs: el reengache | **Docs de Krypta**: el diseño que describen está copiado en `docs/krypta/` (sin rebrandear), que es lo que cita el código portado. |
| `3aca88a` | 10 sep 2026 | Reengachar la sesión cuando el otro perdió el estado | **Portado** en `b8dd6d0`. |
| `15eb13a` | 10 sep 2026 | Docs: la prueba de propiedades del ratchet | **Docs de Krypta**: el diseño que describen está copiado en `docs/krypta/` (sin rebrandear), que es lo que cita el código portado. |
| `6f5c624` | 10 sep 2026 | El ratchet bajo caos, con semillas fijas | **Portado** en `b8dd6d0`. |
| `d84e714` | 10 sep 2026 | Docs: plan de privacidad y confianza; mDNS al día | **No aplica**: solo docs de Krypta. |
| `cbb3f38` | 10 sep 2026 | mDNS opt-in, apagado de serie | **Portado** en `31cccf5`; tres hunks a mano por contexto. En Nyx pesa más: anunciarse decía a toda la WiFi que ese móvil lleva una app de citas. AAR regenerado. |
| `af34a42` | 10 sep 2026 | Docs: la fuga de IP, cómo se cerró | **No aplica**: solo docs de Krypta; el razonamiento va en el mensaje de `2fc8ba9`. |
| `35927e1` | 10 sep 2026 | Solo contactos y nodos pueden abrirnos conexión (fuga de IP) | **Portado** en `2fc8ba9` junto con su sonda. Adaptado al bloqueo de Nyx (`blocked_peers`); aquí pesa más porque la tarjeta del tablón hace público el PeerID. AAR regenerado. |
| `e5f84af` | 10 sep 2026 | Docs: pruebas con dos móviles del 10 sep | **No aplica**: solo docs de Krypta. |
| `f723717` | 10 sep 2026 | Sonda que reproduce la fuga de IP | **Portado** en `2fc8ba9` (con `35927e1`); el ejemplo apunta a `nyx.neto.chat`. El hunk de `.gitignore` (un PDF del autor) no aplica. |
| `6133ff0` | 10 sep 2026 | Docs: confianza operativa, nodo de Dallas, wss/443 | **No aplica**: solo docs de Krypta e infra de Krypta. |
| `68458bc` | 10 sep 2026 | VPS de Dallas + wss/443 por Caddy + ranker de marcado | **Portado solo el ranker** (`dial_ranker.go`) en `2bce58d`. Dallas, Caddy y el `DEFAULT_BOOTSTRAP` son infra de Krypta y no aplican. |
| `3f393e4` | 10 sep 2026 | El log del nodo no guarda PeerIDs; retención del journal | **Portado** en `bb63308`; aquí ya estaba el sysctl de QUIC, entra el journal. Revisados `board.go`, `like.go` y `report.go`: no imprimen nada. Desplegado el 24 sep. |
| `80af727` | 10 sep 2026 | Docs: poner al día lo que se promete | **Docs de Krypta**: el diseño que describen está copiado en `docs/krypta/` (sin rebrandear), que es lo que cita el código portado. |
| `afb576a` | 10 sep 2026 | Secreto hacia adelante con un doble ratchet por épocas | **Portado** en `b8dd6d0` (fusión a tres bandas del bloque entero). Migraciones 6→7→8→9 iguales a las de Krypta; esquemas 7 y 8 reconstruidos sobre el 6 de Nyx. Sin el KEM post-cuántico. El arreglo de la carga de SQLCipher de este commit ya había entrado antes, en `9e4add1`. |
| `2a6118e` | 9 sep 2026 | Cifrar la base de datos con SQLCipher | **Portado** en `0fdf56e`. La frase se guarda con `commit()` en vez de `apply()`. 6/6 instrumentados en el TECNO; el falso cuelgue era HiOS congelando el proceso de test (anotado en el test). **La app instalada aún no ha convertido su base.** |
| `867af62` | 9 sep 2026 | Sonda de depósito ciego en el chequeo de salud | **Portado** en `c1e3215`, sin el hunk del README. Tras el despliegue del 24 sep da «ciego ok» en las dos cajas. |
| `63222d1` | 9 sep 2026 | El cliente recibe a ciegas (fase 4) | **Portado** en `2b31389`. Adaptado: la guarda de bloqueo mira el contacto resuelto por etiqueta (un sobre ciego no trae remitente; test propio). El registro del PeerID en el wake v2 ya estaba desde `705afc9`, que lo añadió aquí por los **likes**. |
| `157bcaf` | 9 sep 2026 | El puente Go habla v2 con caída a v1 por nodo | **Portado** en `6db9efa`; `go.mod` y `mailboxFetch` a mano. AAR regenerado. |
| `b03a14a` | 9 sep 2026 | Etiquetas semanales y protocolo v2 en el nodo | **Portado** en `3a92eeb`, limpio. Dominio de etiqueta `nyx-mbx`, separado del tablón y del rendezvous. Desplegado el 24 sep. |
| `93e0046` | 9 sep 2026 | Docs: propuesta de depósito ciego | **Pendiente — bloque «buzón ciego»** (ver abajo) (diseño). |
| `020bcbb` | 8 sep 2026 | Docs de la vigilancia y agente de launchd | **No aplica tal cual**: el plist lanza `check-nodes.sh` desde el Mac del autor contra los nodos de Krypta. Si se quiere vigilar los de Nyx, es un plist nuevo apuntando a este repo. |
| `af3163f` | 8 sep 2026 | Límite de ritmo por remitente y chequeo de salud | **Portado** en `fc54c2c`. `check-nodes.sh` lee `DEFAULT_BOOTSTRAP` y saca los dos nodos de Nyx. Desplegado el 24 sep. |
| `9322a82` | 8 sep 2026 | Sacar el secreto compartido de la base (DB v6) | **Portado** en `8ed494b` con una `MIGRATION_5_6` propia (la v5 de aquí lleva `likes` y `blocked_peers`). Validada en la JVM contra `6.json` (falsificada) y en el TECNO sobre SQLite real, incluidas las tablas de Nyx. |
| `347eb97` | 8 sep 2026 | Docs: lo que protege el Keystore y lo que no | **No aplica**: solo docs de Krypta (`security-model.md`, que Nyx no tiene). |
| `62b50c4` | 8 sep 2026 | Docs: modelo de seguridad y auditoría del 7 sep | **No aplica**: solo docs de Krypta. Los hallazgos A-x de esa auditoría que tocan código son los commits de esta tabla. |
| `cda793c` | 8 sep 2026 | Test de la migración Room 4→5 de Krypta | **No aplica**: Nyx ya tenía su propio `MigrationTest` 4→5 (su v5 es otra). |
| `d4eba65` | 8 sep 2026 | Acotar la recepción de archivos y barrer el staging abandonado | **Portado** en `693df60`; un hunk a mano por contexto. |
| `3de817c` | 8 sep 2026 | Dejar de descifrar la conversación entera en cada tecla | **Portado** en `23d29e3`; la caché de `ChatViewModel` se reescribió sin las respuestas citadas. |
| `b45e123` | 8 sep 2026 | Reintentar los fallidos al reconectar; blindar el id del emisor | **Portado** en `746f24e`, adaptado a `blocked_peers`. Añade además que a un bloqueado no se le anuncia el rendezvous (test falsificado). |
| `d8ceb03` | 8 sep 2026 | Envolver la clave Ed25519 con el Android Keystore | **Portado** en `1f09467`. La copia en claro de `nyx_identity` se migra sola al primer arranque. **La app instalada aún no ha pasado por la migración.** |
| `2b9ea93` | 8 sep 2026 | Rendezvous: publicar una sola vez y ventana de solape | **Portado** en `b329490`, limpio. |
| `5e6bddd` | 8 sep 2026 | Reparto justo del buzón y topes en relay y wake | **Portado** en `04f4ffc` **sin el hunk del relay**: aquí ya había topes propios (`relay.go`). Desplegado el 24 sep. |
| `37f185d` | 3 sep 2026 | Responder citando un mensaje anterior | **Portado** en `2612bbf`, a mano. La cita solo envuelve contenido (nunca un like ni una señal: test propio). Pulsación larga: menú Responder · Copiar · Denunciar en los recibidos, píldora de iconos en los propios. Sin probar en el móvil (PRUEBAS-PENDIENTES §17). |
| `17aa61f` | 2 sep 2026 | Docs: dejar el fallo de 2.º plano en HiOS como está | **No aplica**: solo docs de Krypta (`PRUEBAS-PENDIENTES`). |
| `21fcdc5` | 2 sep 2026 | Docs: causa del fallo en 2.º plano (HiOS congela la app) | **No aplica**: solo docs de Krypta. El hallazgo sí vale aquí: el 24 sep 2026 HiOS congeló también el proceso de test de `:data`. |
| `72977de` | 2 sep 2026 | Copiar pasa a ser un botón de icono | **Portado** en `02ba6cf` (junto con `3629545` y `56974f6`). |
| `56974f6` | 2 sep 2026 | Icono y forma del menú de copiar, nota en la ayuda | **Portado** en `02ba6cf`. |
| `3629545` | 2 sep 2026 | Copiar un mensaje con pulsación larga y enlaces tocables | **Portado** en `02ba6cf`. Integrado a mano con el menú de «Denunciar»: en los recibidos, «Copiar» entra en ese menú; en los propios, el botón redondo. |
| `81711f7` | 2 sep 2026 | No cancelar el latido al morir; rearranque al quitar de recientes | **Portado** en `b99eaff`, limpio. |
| `1d8caf3` | 2 sep 2026 | Docs: auditoría previa a producción y requisitos de Play | **No aplica**: solo docs de Krypta (`PLAY-STORE.md`). |
| `03bf430` | 2 sep 2026 | R8: acotar al puente el proguard del AAR | **Portado** en `645741b`, limpio. |
| `a7ea71e` | 2 sep 2026 | WAN: un nodo colgado ya no para la entrega | **Portado** en `92f9892`; los tests nuevos se adaptaron al constructor de aquí. |
| `4a14131` | 2 sep 2026 | Vibración de llamada en Android 11 | **Portado** en `6cdfd7e`, limpio. |
| `a310ced` | 22 sep 2026 | Docs: confirmado el borrado de datos de los nodos domésticos de Krypta | **No aplica**: solo toca `CLAUDE.md` e `infra/node/README.md` de Krypta. Nyx nunca usó esos nodos (su `DEFAULT_BOOTSTRAP` son sus dos VPS propios). |
| `97f0fda` | 22 sep 2026 | Docs: los nodos domésticos de Krypta (Mac y Windows) se retiraron hacia el 8 sep | **No aplica**: mismo motivo; toca `CLAUDE.md`, `MANUAL.md`, `PLAY-STORE.md`, `architecture.md` e `infra/node/README.md` de Krypta. |
| `deb0bf8` | 6 sep 2026 | Acotar la lectura de los streams entrantes (mensaje, buzón y wake) | **Portado** en `f78e834`. El código con el script; los docs a mano: el hunk de `CLAUDE.md` y el del README del nodo no aplicaban ni sustituidos ni sin sustituir, y el cierre del bloque hablaba del VPS de Krypta — reescrito con lo de aquí. **El nodo de Nyx (`216.238.104.36`) sigue con el binario anterior**: necesita su propio `deploy-vps.sh`. AAR regenerado. Verde: `go vet`, tests del puente y del nodo. |
| `936e9ae` | 6 sep 2026 | La silueta de la burbuja (esquina, borde y sombra) escala con su altura | **Portado** en `447c88a`, **a mano**: el parche da por hecho las respuestas citadas (`37f185d`, sin portar), así que sus seis hunks salieron rechazados. El arreglo es autocontenido y entra tal cual sobre la burbuja de aquí, que conserva su menú de "Denunciar este mensaje". Compila y pasa los tests JVM; falta prueba en móvil. |
| `1ab4453` | 6 sep 2026 | Bloquear contacto (`Contact.blocked`, Room v5, UI en lista y chat) | **No aplica**: Nyx ya tiene bloqueo, y **más completo** — `BlockedPeer` en tabla propia (bloquea por PeerID, así que sobrevive a borrar el contacto y sirve para alguien del tablón con quien nunca hablaste), `BlockedPeersScreen` para desbloquear, y cuelga la llamada en curso al bloquear. Krypta lo resolvió después y con una columna en `contacts`; portarlo sería un retroceso. Además su Room v5 choca con la v5 de aquí (los esquemas divergen desde ahí, ya anotado arriba). |
| `9a4a7fa` | 21 ago 2026 | `FLAG_SECURE` solo en la pantalla de chat (antes cubría toda la app) | **Portado** en `0f8bad8`. Código con el script; docs a mano con el parche sin sustituir. Compila y pasa los tests JVM; falta prueba en móvil. |
| `feb96d0` | 21 ago 2026 | Correo de contacto de la política de privacidad de Krypta | **No aplica**: dato de la ficha/política de Krypta. Nyx pondrá el suyo en la 6.1. |
| `25ee9e8` | 21 ago 2026 | Onboarding de la lista vacía + jerarquía tipográfica en Ajustes | **Portado** en `a0a9851`, entero y con el script. Revertida la decisión de dejarlo pendiente: la mitad de Ajustes es tipografía pura y no toca el tablón, así que aplazarla solo conservaba aquí un defecto de legibilidad ya arreglado en Krypta — el commit no es atómico desde el punto de vista de Nyx. Y los tres pasos describen el único flujo de alta que Nyx tiene hoy. El estado vacío se reescribe cuando aterrice el tablón: tarea **4.8b** del plan. Compila y pasa los tests JVM; falta prueba en móvil. |
| `b83be11` | 21 ago 2026 | `.gitignore`: ignora `keys-git.md` | **No aplica**: aquí ya estaba ignorado (fue al revés — se copió de Nyx a Krypta). |

Todo lo anterior a `dfc84fb` (main de Krypta el 21 ago 2026) está en el historial común: el
`git log upstream/main --not HEAD` sale vacío, así que no hay deuda acumulada de antes.

**Último repaso: 14 dic 2026.** El tip de Krypta en `main` es `d820f5f`. Decidió los 7 commits
desde `0c054eb`: **3 portados** (`d820f5f`, la burbuja y los fondos; `8fbc5ac`, la auditoría de
arquitectura y código del 12 oct, por fusión a tres bandas; `913d8f8`, la retirada del buzón en
serie) y 4 de versiones y postulaciones de Krypta anotados como «no aplica». **AAR regenerado**;
el nodo no cambia. El bucle de "Cómo se usa" no imprime nada.

**Repaso anterior: 12 oct 2026.** El tip de Krypta en `main` es `0c054eb`. Decidió los 15 commits
desde `a310ced`: **6 portados** (lo que salió de la auditoría interna del 11 oct: fase 1, protocolo
v4, rediseño del linaje y la versión del contacto en «Verificar identidad»), los documentos de
diseño, la especificación, la auditoría y los modelos formales **copiados** a `docs/krypta/`, y el
resto anotado como «no aplica». Con esto la base de Nyx pasa a **v10**. Sin cambios en el nodo ni
en el AAR. El bucle de "Cómo se usa" no imprime nada.

**Repaso anterior: 24 sep 2026.** El tip de Krypta en `main` era `a310ced`. Este repaso decidió 79
commits (los 11 que quedaban del 21 ago al 3 sep y los 68 del 8 al 22 sep): **26 portados** —dos
solo en parte, `68458bc` y `8c4d874`— en 23 commits de aquí, y el resto anotados como «no
aplica» o dentro de uno de los bloques pendientes. El de **respuestas citadas** (`37f185d`) se portó el
mismo día en `2612bbf`. El **doble ratchet** se portó entero el 24 sep en `b8dd6d0` (fusión a tres bandas; ver el
mensaje del commit y `docs/krypta/`), y con él el envío ciego por contacto. Queda solo el bloque
**post-cuántico**. Del **buzón ciego** entró todo lo que no depende del ratchet (`3a92eeb`, `6db9efa`,
`2b31389`, `c1e3215`, más `705afc9`, propio: el wake v2 también avisa por PeerID, o un like no
despertaría al móvil): Nyx ya **recibe** a ciegas; el envío ciego va con el ratchet. El bucle de "Cómo se usa" no
imprime nada.

**Desplegado en las dos cajas el 24 sep 2026** (`nyx` y `nyx2`, con `deploy-vps.sh`, mismo
`node.key` y mismo PeerID en las dos): todo lo del nodo que se portó hasta aquí, incluidos el
protocolo v2 del buzón y del wake. `check-nodes.sh` da en las dos «buzón ok · wake ok · relay
ok · vuelta ok · ciego ok». La app del TECNO ya pasó las tres migraciones locales el mismo día
(PRUEBAS-PENDIENTES §17).

### Bloques pendientes

| Bloque | Commits | Por qué no entra con el script |
| --- | --- | --- |
| **Post-cuántico** | `13037ec`, `7eca8df`, `3abeada` | Solo la primitiva (ML-KEM-768) y el diseño: en Krypta todavía **no la usa ningún protocolo** (espera revisión externa). Portarla ahora sería añadir código muerto; entra cuando Krypta la cablee. |
