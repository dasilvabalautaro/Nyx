> Estado: plan aprobado, pendiente de ejecución. Creado 14 de agosto de 2026, **revisado y
> corregido contra el repo el mismo día** (las correcciones van marcadas con «Corrección
> 14 ago» donde cambian lo acordado). La checklist punto por punto de la sección final es la
> fuente de verdad de seguimiento hasta que la Tarea 6.0 la transcriba a
> `docs/NYX-TAREAS.md`; cada tarea completada debe cerrar con su entrada correspondiente en
> [`CLAUDE.md`](../CLAUDE.md), igual que documenta Krypta hoy.

# Krypta → Nyx: rebrand + pivot a P2P de citas/relaciones

## Contexto

Este repositorio es una copia de Krypta (mensajero P2P E2EE) que se convierte en un
producto distinto: **Nyx**, una app P2P de citas, relaciones y contenido para adultos.
Se conserva toda la ingeniería de seguridad/privacidad/transporte de Krypta (identidad
Ed25519 local, ECDH, E2EE, DHT+rendezvous, buzón store-and-forward, relay v2, etc.) — lo
que cambia es el propósito del producto y, por tanto, quién puede hablar con quién.

**Nyx no sustituye a Krypta** (*precisión del 14 de agosto de 2026, corrige una lectura
equivocada de la primera revisión de este plan*). Krypta sigue en producción y en
desarrollo, con sus usuarios, su ficha, sus nodos y su repositorio. Nyx es un **proyecto
hermano** que *asimila* las técnicas y restricciones ya resueltas en Krypta y a partir de
ahí es autónomo: repositorio propio, `applicationId` propio, identidad de firma propia,
nodos propios, PeerID propios, dominio propio, ficha propia. Nada de lo que se haga aquí
puede degradar, modificar ni depender de lo que Krypta ya tiene funcionando.

Esto tiene tres consecuencias que este plan asume a partir de aquí:

1. **Infraestructura separada de raíz.** No se comparte ni el hardware: Nyx tiene caja
   propia (decisión 2, revisada el 14 ago). No hay convivencia que gestionar, ni límites
   de recursos que repartir, ni un despliegue de Nyx que pueda tocar producción de Krypta.
2. **Base de ingeniería común que sigue viva en los dos lados.** Un fallo del buzón o del
   relay que se corrija en Krypta es un fallo que Nyx también tiene, y viceversa. El plan
   original daba por hecha una divergencia total; ver "Relación con Krypta a largo plazo"
   más abajo, que define cómo se portan esos arreglos sin acoplar los proyectos.
3. **Nada se borra "porque ya está en Krypta".** Lo que se elimina de esta copia
   (`infra/fdroid-repo`) se elimina porque **aquí** sobra y es peligroso ejecutarlo desde
   este checkout, no porque Krypta lo sustituya. En el repo de Krypta sigue intacto y en
   uso.

El problema central que resuelve este plan: en Krypta los contactos ya se conocen
(intercambian PeerID fuera de la app); en una app de citas los usuarios son
desconocidos entre sí. Hace falta un mecanismo de descubrimiento que no rompa el
principio de "solo se maneja el ID, ningún otro dato personal", que no permita acoso
(nadie puede escribirte sin que tú también muestres interés primero), y que sea
coherente con la ausencia total de servidor/cuentas central.

Decisiones de producto ya tomadas con el usuario (no reabrir):

1. **Naming**: paquete `chat.neto.krypta` → `chat.neto.nyx` en los 5 módulos; dominio
   de bootstrap `krypta.neto.chat` → `nyx.neto.chat` (mismo patrón).
2. **Infraestructura: caja propia e independiente** (*decisión revisada el 14 ago 2026;
   sustituye a la versión inicial del plan, que proponía reutilizar las cajas de Krypta
   como proceso separado*). Nyx despliega en **hardware propio**, no compartido con
   Krypta. **No se evalúa la convivencia en la misma máquina** — no es una comparación
   abierta, es una restricción de partida. Motivos, por si alguien lo reabre: el VPS de
   Krypta es un plan compartido de 2 GB que ya avisa de `net.core.rmem_max` bajo con un
   solo nodo; el relay de Nyx va a mover vídeo, el tráfico más pesado de los dos; y
   cualquier fallo de despliegue de Nyx sobre esa caja se lleva por delante un producto
   en producción. Caja propia elimina la clase entera de problemas, no la gestiona.
   Consecuencia práctica: Nyx usa los **puertos estándar** (TCP/UDP 4001, ws 8081), los
   mismos números que Krypta en la suya, porque ya no hay nada con lo que chocar.
   El código: este repositorio es una copia, y el Krypta desplegado se construye desde su
   propio repo, así que aquí `infra/node/` se **renombra en el sitio** a `infra/nyx-node/`
   (`git mv`) en vez de copiarse dejando el original detrás — una copia sin renombrar
   queda como código muerto que diverge y que alguien puede desplegar por error.
3. **Descubrimiento**: híbrido — (a) DHT rendezvous por categoría pública (extensión
   del patrón `HKDF(secreto, fecha)` ya usado, aquí sin secreto compartido) + (b) un
   "tablón" de tarjetas efímeras opt-in en los nodos relay, calcado del patrón ya
   probado del buzón (cuota + TTL).
4. **Perfil**: PeerID (obligatorio, es la dirección) + campos opcionales autodeclarados
   (apodo, franja de edad, intereses, bio corta) — nunca verificados, nunca identidad
   real, solo viven en la tarjeta efímera y/o en un borrador local.
5. **Anti-acoso**: doble opt-in — un "like" cifrado (nuevo tipo de envelope, mismo
   patrón que ya usan imagen/archivo/llamada) solo abre chat completo cuando ambas
   partes se han mostrado interés.
6. **Seguridad, en esta fase**: bloqueo real y persistente, un mecanismo de "reportar"
   honesto (bloqueo inmediato + exportar localmente un paquete de evidencia — **sin**
   canal de envío al relay ni cola de moderación, para no comprometerse a operar un
   proceso que nadie atendería), y un gate de edad 18+ por autodeclaración que cubre
   **toda la app** desde el primer inicio (Nyx se posiciona enteramente como app de
   citas/contenido adulto, así lo verá también el cuestionario de clasificación de
   Play).
7. **Monetización**: solo diseño/documentación en este plan (`docs/MONETIZACION.md`),
   nada de código de pagos — Freemium Humanizado (qué es siempre gratis vs. capa de
   conveniencia de pago, sin dark patterns, sin pagar por seguridad) + micro-aportes
   (Play Billing para el nivel de soporte a la app, y una dirección de propina P2P
   opcional y pasiva en el perfil, fuera del alcance de pago de Play).
   **Revisado el 5 oct 2026** (ver [MONETIZACION.md](MONETIZACION.md)): la primera versión
   sale **sin monetización**; después, "Apoya a Nyx" con Play Billing y solo extras locales.
   La propina en el perfil queda **descartada** (en una app de citas se lee como citas
   compensadas y facilita la estafa romántica), igual que cobrar por funciones de red, que
   exigiría atar compras a PeerIDs en un servidor.
8. **Distribución: solo Google Play** (*decisión del 14 ago 2026*). Nyx se publica
   exclusivamente en Play. **F-Droid queda fuera del plan por completo**: no es un canal
   secundario, no es un plan B, no se contempla. En consecuencia, `infra/fdroid-repo/`
   (16 KB: `README.md`, `deploy-catalina.sh`, `chat.neto.krypta.fdroid.plist`, que publica
   **APKs de Krypta desde la caja Catalina**) se **elimina de esta copia** — no como
   decisión de distribución, sino como limpieza de herramienta heredada que aquí sobra y
   que sería peligroso ejecutar desde este checkout. En el repo de Krypta sigue intacta y
   en uso. Consecuencia que hay que tener presente y que se desarrolla en la Fase 0: **sin
   canal alternativo, cumplir la política de Play deja de ser una preferencia y pasa a ser
   condición de existencia del producto.**
9. **Identidad visual**: se abandona el look "mensajería segura" (teal + burbuja con
   candado) por una dirección noche/misterio/intimidad coherente con "Nyx" (diosa
   griega de la noche) — paleta oscura (índigo/ciruela/dorado rosado sugerido), nuevo
   glifo de icono (diseño final es una tarea creativa de seguimiento, este plan solo
   fija qué archivos tocar).
10. **Avatar de la tarjeta del tablón — decisión pendiente, dos alternativas en el
    plan**: la tarjeta de la Pieza B lleva **una única imagen permitida: un avatar de
    solo rostro generado por la app, nunca una foto real**. Hay dos caminos posibles
    (ver Fase 3b) — un motor de generación especializado on-device que el usuario ya
    está desarrollando para mobile (con filtros de contenido propios), o un
    constructor paramétrico de rasgos curados como alternativa probada y de bajo
    riesgo. Se decide en el punto de integración (Fase 3b), no ahora — el plan deja
    ambos caminos documentados y el resto de fases (modelo de datos, tablón, UI) se
    diseña de forma que funcione con cualquiera de los dos.
11. **Política de documentación**: Nyx continúa la misma práctica de Krypta —
    documentar cada función a medida que se construye, con el mismo nivel de detalle
    narrativo, técnico y fechado que tiene hoy `CLAUDE.md` (qué se hizo, por qué, cómo
    se verificó), no como un resumen al final. Cada fase de este plan que se implemente
    debe cerrar con la actualización correspondiente de `CLAUDE.md` y los docs
    afectados — ver Fase 6 y la lista de tareas al final de este documento.

La secuencia importa: **Fase 1 (rebrand) debe completarse y verificarse con build
limpio antes de escribir ninguna línea de código nuevo** en `chat.neto.nyx` — el
renombrado mueve directorios de paquete físicos, no hay un estado "a medias" que
compile, así que hacerlo primero como un solo pase atómico evita duplicar el trabajo
mecánico más tarde.

---

## Relación con Krypta a largo plazo

*Sección añadida el 14 de agosto de 2026, tras precisar que los dos proyectos conviven
indefinidamente. El plan original describía la separación del día 1 pero no decía nada del
día 200, cuando alguien arregle un fallo del buzón en uno de los dos.*

**El problema.** Nyx hereda ~90% del código de transporte y criptografía de Krypta:
`native-bridge/libp2p/bridge.go`, `:p2p-signaling` entero, `:core`, `:data`, y el nodo. Ese
código sigue recibiendo arreglos en Krypta (el historial reciente son justo eso: fiabilidad
del buzón, ack-after-persist, relay sin límites, notificaciones). Cada uno de esos arreglos
es un fallo que Nyx **también tiene**. Sin una vía de comunicación entre los dos, el que se
quede atrás acumula bugs ya resueltos en el otro.

**Lo que NO se debe hacer**: convertirlos en un monorepo, publicar un artefacto compartido,
o retrofitear Nyx dentro de Krypta. Cualquiera de las tres toca Krypta, que es exactamente
lo que no se puede tocar. Y un módulo compartido versionado acopla los calendarios de
release de dos productos que deben poder moverse por separado.

**Lo que sí, y cuesta muy poco:**

1. **Mantener el repo de Krypta como remoto `upstream` de solo lectura** en el repo de Nyx.
   Los dos comparten historial (el commit raíz de este checkout es "Commit inicial: Krypta
   v1.3"), así que `git fetch upstream && git log upstream/main --not HEAD --oneline`
   responde en un segundo a "¿qué se ha arreglado en Krypta que aquí falta?". Es la
   diferencia entre saberlo y no saberlo.

   El "solo lectura" no se deja a la disciplina de nadie — se impone en la config:

   ```sh
   git remote set-url origin        <repo-de-nyx>     # deja de apuntar a Krypta
   git remote add   upstream        https://github.com/dasilvabalautaro/Krypta.git
   git remote set-url --push upstream no_push          # push a upstream = error inmediato
   ```

   Con eso, un `git push upstream` cualquiera falla al resolver la URL en vez de escribir en
   producción de Krypta. Es la única salvaguarda que hace falta y cuesta una línea.
2. **`docs/SYNC-KRYPTA.md`**: una tabla de dos columnas — commit de Krypta, cómo se aplicó
   en Nyx (portado / no aplica / pendiente). Diez líneas de mantenimiento por trimestre;
   sin ella, dentro de un año nadie sabrá qué se revisó.

   **Mecánica concreta del porte** (definida el 14 ago 2026). Los dos repos comparten
   historial, así que un arreglo de Krypta se puede traer como parche en vez de reescribirlo.
   El truco que lo hace viable: **el parche es texto, así que se le aplica la misma
   sustitución de dos patrones que hizo el rebrand** — con eso las rutas *y* los
   identificadores del parche pasan a ser los de Nyx y el `git am` encaja con el contexto
   local. Un `tools/port-from-krypta.sh` de cinco líneas:

   ```sh
   #!/bin/sh
   # Uso: tools/port-from-krypta.sh <sha-de-krypta>
   set -e
   git fetch upstream
   git format-patch -1 --stdout "$1" \
     | sed -e 's/Krypta/Nyx/g' -e 's/krypta/nyx/g' \
           -e 's|infra/node/|infra/nyx-node/|g' \
     | git am
   git commit --amend --trailer "Ported-from-Krypta: $1" --no-edit
   ```

   La tercera regla del `sed` es necesaria porque `infra/node` no contiene la cadena
   "krypta" y sin ella el parche apunta a una ruta inexistente. El *trailer* deja el rastro
   en el propio commit, además de en `SYNC-KRYPTA.md`.

   **Cuándo falla y qué hacer.** Falla si el hunk toca líneas que en Nyx divergen de verdad
   (no por marca): protocolo del tablón, `LikeService`, la UI de descubrimiento. Entonces:
   `git am --abort`, y el parche a mano con `git apply --reject` (deja `.rej` con los hunks
   que no entraron) o directamente leyendo el diff. **No usar `git am -3` aquí**: su
   respaldo a tres vías resuelve contra el blob original de Krypta, que trae los
   identificadores viejos, y ensucia el conflicto en vez de simplificarlo.

   **Casos que no se portan y se anotan como "no aplica"**: commits de `infra/fdroid-repo`
   (no existe aquí), de la ficha o los docs de Play de Krypta, y cambios en
   `data/schemas/` (los esquemas divergen desde la v5). Un commit que toque
   `native-bridge/libp2p/*.go` sí se porta, pero **exige regenerar el AAR** después — el
   `.aar` no está en git.

   **Dirección inversa** (un fallo encontrado en Nyx que Krypta también tiene): el mismo
   script con el `sed` invertido, ejecutado **en el repo de Krypta**, nunca desde aquí.
3. **Concentrar las cadenas derivadas de marca en un solo sitio, del lado de Nyx.** Los
   parches que vengan de Krypta van a chocar en cada línea que contenga un ID de protocolo
   o un dominio HKDF. Si en Nyx esos valores salen de **una constante** en vez de estar
   incrustados en 15 sitios (`const appNS = "nyx"` en Go, del que se derivan
   `/nyx/msg/1.0.0` y compañía; un objeto `BrandDomain` en `:p2p-signaling` con los `info`
   de HKDF, el salt de llamada y el magic del respaldo), la superficie de conflicto baja a
   una línea. **Matiz importante**: esto es una constante de compilación, no lógica
   condicional en runtime — no contradice la decisión de que `infra/nyx-node` sea un
   binario propio y no un nodo parametrizado para dos protocolos (ahí el argumento del plan
   sigue siendo bueno, porque Nyx gana endpoints que Krypta nunca tendrá). Y **Krypta no se
   toca**: se queda con sus valores incrustados, cambiar sus IDs de protocolo rompería a
   sus usuarios.

**Expectativa realista**: aun con las tres medidas, portar un arreglo no será un
`cherry-pick` limpio — el renombrado de paquete cambia la ruta de cada archivo y la línea
de `package`/`import` de cada uno. Será "leer el diff de Krypta y aplicarlo a mano". Eso es
asumible porque el ritmo de cambios en la capa compartida es bajo y son cambios que ya
entiendes. Lo que no es asumible es no enterarse de que existen.

---

## Fase 0 — Riesgos de política que conviene resolver antes de construir

*Sección añadida el 14 de agosto de 2026 al revisar el plan, y **elevada de prioridad el
mismo día** al fijarse que la distribución es solo Play (decisión 8). Señala dos cosas que,
si se resuelven mal, invalidan trabajo de las Fases 3–5 después de haberlo hecho. Ninguna
bloquea la Fase 1 (el rebrand es útil de todas formas).*

**Por qué esto ya no es un apartado de riesgos sino una puerta.** Mientras existía un canal
alternativo, un rechazo de Play era un contratiempo de distribución. Sin él, un rechazo es
**el final del producto**: no hay dónde publicarlo. Eso cambia la respuesta correcta a los
dos puntos de abajo — donde antes cabía "asumimos el riesgo y lo documentamos", ahora solo
cabe "cumplimos". En particular, el mecanismo de reporte de la Fase 4 deja de tener la
opción solo-local.

1. **"Contenido para adultos" vs. Google Play.** Play permite apps de citas, pero
   **prohíbe contenido sexual explícito**, y una app cuyo posicionamiento declarado sea
   "citas, relaciones y contenido para adultos" entra en revisión con esa lupa. Hay que
   decidir explícitamente qué significa "adulto" aquí: *público 18+ y conversaciones
   privadas sin censura* (compatible con Play, es lo mismo que hace cualquier app de
   citas y lo mismo que hace un mensajero E2EE) es muy distinto de *distribuir contenido
   explícito como función del producto* (no compatible). El plan asume lo primero; hay que
   escribirlo así en la ficha, en la ayuda y en el cuestionario de clasificación.
2. **Reportar sin backend** — ver Fase 4. Es el punto más probable de rechazo, y el que hay
   que dar por decidido en favor de cumplir: la política de contenido generado por usuarios
   exige un sistema **dentro de la app** para denunciar y bloquear, **y** que el
   desarrollador pueda actuar sobre lo denunciado. Un reporte que solo escribe un archivo
   en el teléfono del denunciante no llega a nadie y no lo satisface.

Coste de decidirlo ahora: una tarde de lectura de políticas. Coste de decidirlo después de
la Fase 4: el mecanismo de reporte y buena parte del texto de la ficha, rehechos — y sin
un segundo canal donde publicar mientras se rehacen.

### Resultado — Fase 0 cerrada el 14 de agosto de 2026

Las decisiones, su justificación y las tareas que se derivan de ellas están en
**[docs/NYX-POLITICA-CONTENIDO.md](NYX-POLITICA-CONTENIDO.md)**. En resumen:

- **Nyx es una app de citas 18+ con mensajería E2EE, no una app de contenido adulto.** El
  **tablón** va limpio y moderado (es la superficie regulada); la **conversación privada**
  queda sin censura al amparo de la excepción de *contenido sexual incidental*. La ficha no
  puede usar léxico adulto: es infracción por sí sola, con independencia del producto.
- **Denuncia con canal real al operador**, confirmada; la variante solo-local queda
  descartada.
- **Mercado inicial: Latinoamérica**, lo que deja fuera las leyes estadounidenses de
  verificación de edad y hace suficiente el gate 18+ autodeclarado.

**Hallazgo que el plan no contemplaba**: además de la política de contenido generado por
usuarios, Nyx cae obligatoriamente bajo **Child Safety Standards** por ser app de citas —
y esa política dice expresamente que la presencia o ausencia de menores en la app es
irrelevante. Añade estándares públicos que prohíban CSAE, punto de contacto designado de
seguridad infantil, proceso de reporte a NCMEC, formulario propio en Play Console y
aceptación obligatoria de unos Términos de uso antes de publicar nada. Las tareas nuevas
están en la sección 3 de ese documento y replicadas en la checklist de abajo.

**Consecuencia para la Fase 3b**: el avatar generado se publica en el tablón, la superficie
regulada, así que el riesgo de que produzca un rostro que parezca de menor deja de ser un
problema de calidad y entra en Child Safety Standards. El criterio de evaluación de la
Alternativa A se endurece: el fallo tiene que ser *estructuralmente improbable*, no
*estadísticamente raro*.

---

## Fase 1 — Rebrand mecánico

**Hallazgo clave** (verificado 14 ago): los identificadores `Krypta*` (clases, vals, tag
de log, estilo XML `Theme.Krypta`, ~29 iconos en `KryptaIcons.kt`) no son parte del string
de paquete `chat.neto.krypta` — son solo nombres que empiezan por "Krypta". No existe uso
en mayúsculas `KRYPTA` en ningún sitio. Esto significa que una sola sustitución de dos
patrones sensible a mayúsculas (`Krypta`→`Nyx`, `krypta`→`nyx`) sobre todos los
archivos afectados cubre paquetes, imports, nombres de clases/funciones, nombres de
recursos XML, tags de log, IDs de protocolo Go y strings de dominio HKDF — todo en un
solo pase, sin tratar "renombrar paquete" y "renombrar identificadores" como pasos
separados.

*Corrección 14 ago — dos matices que el hallazgo original pasaba por alto:*

- **La sustitución de dos patrones no cubre todo lo derivado de la marca.** El magic del
  respaldo de identidad es `"KRBK1"` (`IdentityBackup.kt:106`, **usado como AAD** del
  AES-GCM) y la extensión de archivo es `.krbk`; ninguno contiene la cadena "krypta", así
  que ningún sed los toca. Hay que renombrarlos a mano (ver paso 8) — no hay usuarios, así
  que romper compatibilidad del formato es gratis ahora y caro después.
- **El sed no puede limitarse a `.kt`/`.xml` bajo `src/`.** Los usos reales de "krypta"
  fuera de ahí, todos confirmados por grep, son: `settings.gradle.kts`, los 5
  `build.gradle.kts` (namespaces), `native-bridge/build.gradle.kts:34`
  (`api(files("libs/krypta-p2p.aar"))` + dos comentarios), `app/proguard-rules.pro:8`,
  `native-bridge/libp2p/*.go`, `infra/node/*.go`, `native-bridge/libp2p/build-aar.sh`,
  `.gitignore` (rutas `/infra/node/…` y comentario del keystore), `keystore.properties`
  (ignorado por git, pero apunta a `~/keystores/krypta/krypta.jks`), `docs/*` e
  `infra/*/README.md`/plists. La lista de pasos de abajo ya los cubre uno a uno; lo que
  cambia es que el paso 9 **no puede exigir cero resultados de grep en todo el árbol**
  (ver ahí).

**Pasos, en este orden:**

0. **Preflight crítico — el remoto** (*añadido 14 ago, riesgo real detectado en el repo*):
   este checkout tiene `origin = https://github.com/dasilvabalautaro/Krypta.git`, es decir
   **apunta al repositorio de Krypta, que sigue vivo y en desarrollo**. Un `git push`
   desde aquí publica Nyx dentro del repo de Krypta, y un push a `main` sería destructivo
   para un producto en producción. **Antes de crear ninguna rama**: crear el repo de Nyx y
   `git remote set-url origin <repo-de-nyx>` (o `git remote remove origin` mientras tanto).
   Verificar con `git remote -v` que ya no aparece "Krypta" antes de tocar nada más.
   El historial compartido sí se conserva a propósito (ver "Relación con Krypta"): los 13
   commits actuales, empezando por "Commit inicial: Krypta v1.3", son la base común y
   sirven para portar parches entre los dos proyectos.
1. **Preflight**: `git status` limpio, rama nueva. Nunca tocar `build/` (se regenera).
2. **Mover paquetes físicos + sustitución universal (un commit)**:
   `git mv` cada subárbol `.../chat/neto/krypta/...` → `.../chat/neto/nyx/...` en los 5
   módulos (`app/src/{main,test,androidTest}`, `core/src/main`, `data/src/main`,
   `native-bridge/src/main`, `p2p-signaling/src/{main,test}`), luego correr el sed de
   dos patrones sobre `.kt`/`.xml` bajo esos `src/`. **Excepción**: no tocar aún las
   referencias a `chat.neto.krypta.bridge.*` (paquete generado por gomobile, vive en
   los imports de `Libp2pNode.kt`) — eso cambia en lockstep con el paso 4, no antes, o
   el build queda roto a medias.
3. **Gradle (manual)**: `settings.gradle.kts:25` → `rootProject.name = "Nyx"`;
   `app/build.gradle.kts` → `namespace`/`applicationId` = `chat.neto.nyx`,
   `versionCode = 1`, `versionName = "1.0"` (producto nuevo, ficha nueva en Play —
   **no** tocar `compileSdk`/`minSdk`/`targetSdk`/`ndkVersion` ni nada en
   `gradle/libs.versions.toml`); namespaces de `core`/`data`/`native-bridge`/`p2p-signaling`
   (`core:6`, `data:8`, `native-bridge:8`, `p2p-signaling:8`, líneas confirmadas).
   **`native-bridge/build.gradle.kts:34`** (`api(files("libs/krypta-p2p.aar"))`) se cambia
   **en lockstep con el paso 4**, no aquí: si se renombra antes de regenerar el AAR, el
   build rompe. *Corrección 14 ago*: el `applicationId` nuevo también cambia la authority
   del `FileProvider`, pero está declarada como `${applicationId}.fileprovider`
   (`AndroidManifest.xml:106`) — se resuelve sola, **no tocarla a mano**.
4. **Go bridge + AAR gomobile (commit propio, el paso de más riesgo)**:
   `native-bridge/libp2p/bridge.go` — renombrar todos los protocol IDs `/krypta/...`
   → `/nyx/...` (msg `:44`, call `:453`, video `:538`, mailbox put/get `:636-637`, wake
   `:825`) y los context tags (`"krypta-msg"`/`"krypta-call"`/`"krypta-video"`, líneas
   304/526/620), más `discovery_test.go` (`"krypta-msg-test"`,
   `"krypta-test-rendezvous-…"`). `build-aar.sh:31` → `-javapkg=chat.neto.nyx`, artefacto
   `nyx-p2p.aar` (y su comentario de cabecera). Correr el script, y **solo entonces**
   actualizar (a) el bloque de imports excluido en `Libp2pNode.kt` al nuevo paquete
   `chat.neto.nyx.bridge` y (b) `native-bridge/build.gradle.kts:34` al nombre nuevo del
   `.aar`. `app/proguard-rules.pro:8` → `-keep class chat.neto.nyx.bridge.** { *; }`.
   Smoke-test `nativePing()` antes de tocar nada más (un mismatch JNI-por-nombre falla
   en runtime, no en compilación). El `.gitignore` no necesita cambio para el AAR (el
   patrón es `/native-bridge/libs/*.aar`), **pero sí** para los binarios del nodo (paso 5).
5. **`infra/node` → `infra/nyx-node` (Go, módulo separado, sin riesgo de AAR)**:
   `git mv` primero (ver corrección de la decisión 2), luego los mismos renombrados de
   protocol ID en `main.go:36` (`kryptaProtocol`, además del string),
   `mailbox.go:39-40` y `wake.go:27` — deben coincidir carácter a carácter con
   `bridge.go` o el teléfono no puede hablar con el relay. *Corrección 14 ago*: hay que
   actualizar también **`.gitignore`** (`/infra/node/node` y `/infra/node/dist/` →
   `/infra/nyx-node/…`); si no, los ~190 MB de binarios Go quedan sin ignorar y acaban
   en el primer commit. Y el módulo Go sigue pinneado a go-libp2p v0.38 + Go 1.22 por
   Catalina: **no aprovechar el rebrand para subirlo**, es un cambio independiente.
6. **Separadores de dominio criptográfico, `:p2p-signaling` (manual, 4 strings,
   sensible a seguridad)**: `SafetyNumber.DOMAIN`, el `info` HKDF de
   `AesGcmMessageCipher`, el de `RendezvousService`, y `CallService.CALL_KEY_SALT` —
   de `krypta-*` a `nyx-*`. Sin usuarios reales todavía, así que no hay preocupación de
   compatibilidad — solo revisar tests con vectores hardcodeados que citen los
   strings viejos.
7. **Identificadores de almacenamiento**: SharedPreferences (`krypta_settings`,
   `krypta_identity`) → `nyx_*`; Room DB `krypta.db` → `nyx.db`; directorio de adjuntos
   `krypta_files` → `nyx_files` (`DiskFileStore.kt`, `AudioRecorder.kt`,
   `ChatViewModel.kt`, `file_paths.xml:4` — ojo: ahí el `name=` **y** el `path=`).
   Instalación nueva con `applicationId` nuevo = sin datos previos que migrar, esto es
   solo corrección, no migración.
8. **Manifest/notificaciones/varios**: `.KryptaApplication`→`.NyxApplication`,
   `.KryptaForegroundService`→`.NyxForegroundService`, `Theme.Krypta`, acciones de
   broadcast `chat.neto.krypta.CALL_ANSWER/DECLINE` (+ `CallActionReceiver.kt`);
   `KryptaNotifications.kt`→`NyxNotifications.kt` con canales nuevos directamente en
   `v1` (no hay legado que limpiar en un `applicationId` nuevo); esquema QR
   `krypta:verify:`; tags de wake-lock/hilo (cosmético); renombrar archivos
   `Krypta*.kt` → `Nyx*.kt`.
   **Respaldo de identidad** (*corrección 14 ago*, el sed no lo alcanza): el nombre por
   defecto `"krypta-identidad.krbk"` (`SettingsScreen.kt:430`) **sí** lo cambia el sed,
   pero el magic `"KRBK1"` (`IdentityBackup.kt:106`, AAD del GCM), la extensión `.krbk`
   y sus menciones en `AndroidManifest.xml:42`/`backup_rules.xml`/
   `data_extraction_rules.xml` no — renombrar a `"NYXB1"`/`.nybk` a mano y actualizar
   `IdentityBackupTest` (hay casos que verifican el magic como AAD).
   **Álbum de capturas**: `ScreenSecurity.kt:73,79` guarda en `Pictures/Krypta` con
   prefijo `Krypta_`; el sed lo cubre, pero anotarlo porque es visible al usuario y
   aparece en la ayuda y en la política de privacidad.
   `DEFAULT_BOOTSTRAP` en `Libp2pNode.kt` se actualiza **al final**, solo cuando el nodo
   de Nyx esté arrancado y confirmado en vivo — si no, la app nueva no tiene bootstrap al
   que unirse. Ojo: las tres líneas actuales (VPS + Mac + Windows de Krypta) se sustituyen
   por **una sola**, la del nodo propio de Nyx (`/ip4/<IP>/tcp/4001/p2p/<PeerID>`, directo,
   sin Cloudflare); el formato de lista se mantiene para cuando llegue el segundo nodo. *Corrección 14 ago, importante*: el sed del paso 2 deja `DEFAULT_BOOTSTRAP`
   en un estado **peor que roto** — hostnames `nyx*.neto.chat` que aún no existen
   apuntando a los **PeerID de los nodos de Krypta**. Un multiaddr con PeerID equivocado
   no falla claro, falla en el handshake Noise; hasta cerrar el paso 1.13 hay que asumir
   que "sin conexión WAN" es lo esperado, no un bug. *Cerrado el 14 ago*: el valor quedó
   vacío en el rebrand y hoy es la línea única del nodo propio
   (`/dns4/nyx.neto.chat/tcp/4001/p2p/12D3KooW…ziY3`), así que "sin conexión WAN" vuelve a
   ser síntoma de problema, no estado esperado.
8-bis. **Firma de release** (*corrección 14 ago, ausente del plan original*):
   `keystore.properties` y el comentario del `.gitignore` apuntan a
   `~/keystores/krypta/krypta.jks`, y `hasReleaseKeystore` en `app/build.gradle.kts`
   depende de ese archivo. Un `applicationId` nuevo es una app nueva en Play y merece
   **su propio keystore** (`~/keystores/nyx/nyx.jks`): reutilizar el de Krypta acopla la
   rotación y el compromiso de dos productos que ya no comparten nada. Crearlo, apuntar
   `keystore.properties` ahí, y verificar que `assembleRelease` sigue firmando (o cae al
   debug keystore, que es el comportamiento actual sin `keystore.properties`).
9. **Verificación** (*corregida 14 ago — la formulación original era inalcanzable*):
   `grep -ril krypta .` sobre todo el árbol **nunca** dará cero, y exigirlo lleva a
   borrar menciones legítimas. Lo que se verifica es:
   - **Cero en código y configuración ejecutable**: `*.kt`, `*.xml`, `*.go`, `*.kts`,
     `*.pro`, `*.sh`, `*.plist`, `*.service`, `*.json` (`data/schemas/`), excluyendo
     `build/`, `.git/`, `.gradle/`.
   - **Menciones que se quedan a propósito, y por qué**: (a) `keystore.properties` y el
     comentario del `.gitignore`, **hasta** completar el paso 8-bis (después, cero);
     (b) `CLAUDE.md` y `docs/*` conservan referencias a Krypta como **proyecto hermano**
     del que Nyx hereda el diseño y con el que comparte base de ingeniería — eso es
     documentación correcta, no residuo (la Fase 6 define qué se reescribe y qué se
     mantiene como referencia compartida); (c) nada más. `infra/fdroid-repo/` deja de ser
     una excepción porque se elimina de **esta copia** (decisión 8 corregida; en el repo
     de Krypta sigue en uso).
10. **Build limpio + tests**: `./gradlew clean :app:assembleDebug` y
    `./gradlew testDebugUnitTest` verdes.
11. **Smoke test en vivo, sin depender del redeploy de infra** (*corrección 14 ago*): el
    plan original ponía la prueba de dos dispositivos antes de la sección de infra, pero
    esa prueba **necesita un nodo Nyx vivo** y por tanto los pasos 1.12–1.13. Para no
    bloquear el cierre del rebrand detrás de tres despliegues, la verificación funcional
    se hace primero **contra un nodo local**: `cd infra/nyx-node && go run . -listen
    /ip4/0.0.0.0/tcp/4101`, `adb reverse tcp:4101 tcp:4101`, y meter ese multiaddr por el
    campo "Nodo WAN (bootstrap)" de Ajustes (que ya acepta override). Eso prueba el AAR
    nuevo, los protocol IDs nuevos y el buzón end-to-end sin tocar el VPS. La prueba de
    dos teléfonos contra `nyx.neto.chat` queda como cierre real del paso 1.13.

### Despliegue de infra (caja propia, cero contacto con Krypta)

- `git mv infra/node/ infra/nyx-node/` (que luego diverge con el tablón en la Fase 3) en
  vez de parametrizar un solo binario para dos namespaces de protocolo — Nyx gana
  endpoints propios que Krypta nunca tendrá, un binario propio es más simple que lógica
  condicional. Rename, no copia (ver decisión 2). El binario de Krypta que corre en
  producción se sigue construyendo desde el repo de Krypta.
- **Nodo primario: VPS propio.** Mismo perfil que funcionó para Krypta —
  **Vultr São Paulo** (DigitalOcean no tiene ninguna región en Sudamérica, y para un relay
  de voz/vídeo la región manda sobre la marca), Ubuntu 24.04, 1–2 vCPU / 2 GB / 20–40 GB.
  Si el presupuesto lo permite, **4 GB para el primario de Nyx**: el tablón añade
  almacenamiento y consultas que Krypta no tiene, y el relay moverá vídeo desde el día uno.
- Usuario de sistema `nyx`, estado en `/var/lib/nyx`, `node.key` propio → **PeerID nuevo**.
  Unidad systemd `nyx-node.service` derivada de la de Krypta (`Restart=always`,
  `LimitNOFILE=65535`), con `Description`/`StateDirectory`/`User`/`Group` propios.
  **Puertos estándar 4001 / ws 8081**: al no compartir caja no hay colisión, y desviarse de
  los números conocidos solo añade confusión.
- **Sin Cloudflare Tunnel para el primario.** Con IP pública propia, el nodo escucha
  directo en `/ip4/…/tcp/4001` **y QUIC en 4001/udp** (flag `-quicport 4001`), que es
  exactamente lo que se ganó al mover Krypta al VPS: menos latencia (p50 107 ms vs.
  146–163 ms a través de Cloudflare), DCUtR mejor y sin reciclado de WebSockets cada ~100 s.
  El listener `ws` (`-wsport 8081`) se deja activo como **camino alternativo** para redes
  que bloquean puertos altos, pero deja de ser la vía principal, y con él desaparece toda
  la fragilidad que motivó el ciclo adaptativo de `wanLoop`.
- **Subir `net.core.rmem_max` al aprovisionar**, no después: en Krypta quedó pendiente y
  quic-go avisa en cada arranque. Es una línea de `sysctl` y es el momento de ponerla.
- **Límites finitos en el relay** antes de abrir a público. Krypta usa
  `relayv2.WithInfiniteLimits()` porque la alternativa cortaba las llamadas a los ~20 s,
  pero infinito en un relay público es una invitación a que un tercero use la caja de
  ancho de banda gratis. Dimensionar un límite que aguante una videollamada larga (el dato
  de referencia: 128 KiB por conexión agotaba en ~20 s de audio) en vez de quitarlos.
- **Copia del `node.key` fuera de la caja** desde el primer día. En Krypta sigue pendiente;
  perderlo significa perder el PeerID, y el PeerID está incrustado en `DEFAULT_BOOTSTRAP`
  de todas las apps instaladas.
- **`deploy-vps.sh`**: la copia de Nyx cambia nombre de servicio, usuario y directorio, y
  no debe poder apuntarse por accidente al host de Krypta — el host destino va como
  parámetro explícito, sin valor por defecto heredado.
- **Segundo nodo: pendiente, y hace falta antes de abrir a público.** Un solo nodo es punto
  único de fallo del buzón, del wake y del relay — que es precisamente por lo que Krypta
  acabó con tres. El cliente ya soporta lista de bootstrap (`MailboxPut` con failover,
  `MailboxFetch` drenando todos, un wake por nodo), así que añadirlo después no cuesta
  código, solo una caja. Recomendación: **un segundo VPS propio en otra región/proveedor**,
  no una máquina doméstica — las de Krypta (Mac Catalina, PC Windows) están documentadas
  como puntos únicos de fallo y además son de Krypta. No es bloqueante para la Fase 1: con
  un nodo se puede desarrollar y probar todo.
- `DEFAULT_BOOTSTRAP` en el cliente solo se fija una vez el nodo de Nyx haya arrancado y
  mostrado su PeerID real.

---

## Fase 2 — Modelo de datos y migraciones Room

Esquema actual en v4 (verificado: `KryptaDatabase.kt:13` `version = 4`, última migración
`MIGRATION_3_4` en `Migrations.kt:24`; tras el rebrand,
`data/src/main/java/chat/neto/nyx/data/`). Se añade una `MIGRATION_4_5` con las tablas
nuevas (aditivas e independientes entre sí).

*Corrección 14 ago, dos cosas*: (a) `exportSchema=true` escribe `data/schemas/`, que hoy
contiene solo `4.json` — al subir a v5 hay que **commitear `5.json`**, o el test de
migración no tiene contra qué validar; (b) siendo honestos, `MIGRATION_4_5` es **código
muerto para los usuarios** (Nyx v1 se instala directamente en v5, no hay base instalada
que migrar). Se escribe igualmente por una razón concreta y no por ritual: el teléfono del
autor va a tener builds intermedios de Nyx en v4 durante la Fase 1, y sin la migración
Room lanza en runtime al arrancar el primer build con v5. Si esa situación no llega a
darse, se puede sustituir por un `fallbackToDestructiveMigrationFrom(4)` acotado — lo que
**no** se puede es reintroducir el fallback destructivo general.

- **Borrador de "mi perfil"**: no como tabla Room — es una única fila por dispositivo
  sin necesidad relacional, mejor como `MyProfilePrefs.kt` (mismo patrón
  SharedPreferences que `ThemePreference.kt`/`AppLock.kt`). Campos: `nickname`,
  `ageMin`/`ageMax` (rango tipo slider), `interests: List<String>`, `bio` (con tope de
  longitud), `tipAddress` (string libre, respalda la propina P2P opcional de la Fase
  6/monetización), **`avatarBytes: ByteArray?`** (el avatar de solo rostro generado
  por la app — ver Fase 3b; formato/tope de tamaño igual que las imágenes en línea del
  chat, ≤58 KiB, para que quepa dentro del presupuesto de la tarjeta del tablón). Solo
  se publica una instantánea al tablón cuando el usuario lo pide.
- **Estado de like/match** (`LikeEntity`, nueva, Room): `peerId` (PK), `sentAt`,
  `receivedAt`, `matchedAt` (se fija en cuanto ambos son no-null), `source`. Máquina de
  estados: cada dispositivo detecta la mutualidad de forma independiente cuando tiene
  tanto un `sentAt` como un `receivedAt` para el mismo peer — sin protocolo de
  coordinación más allá de los dos "Like" unidireccionales. Un like solo-recibido
  **nunca** desbloquea mensajería (ahí está el freno anti-acoso). Bloquear/eliminar un
  peer debe limpiar o ignorar su fila.
- **Peers bloqueados** (`BlockedPeerEntity`, nueva, Room): `peerId` (PK), `blockedAt`,
  `reason` opcional.
- Nuevos DAOs (`LikeDao`, `BlockedPeerDao`) y repos en `:core`/`:data` calcando
  exactamente la forma de 3 capas de `ContactDao`/`ContactRepository`.
- `addContact` (o el flujo equivalente desde un match) gana un guard sibling al de
  auto-añadirse: `require(!blockRepo.isBlocked(peerId))`.

---

## Fase 3 — Bridge Go/nativo: tablón + "like"

- **`infra/nyx-node/board.go`** (calca el patrón cuota+TTL ya probado en
  `mailbox.go`): protocolos `/nyx/board/publish/1.0.0` y `/nyx/board/query/1.0.0`.
  Almacenamiento `boarddir/<categoría>/<peerId>.json` — **una tarjeta activa por autor
  por categoría, se sobreescribe al republicar** (no append-only como el buzón; limita
  de forma natural el flood de una sola identidad, y como la tarjeta no es anónima —
  quien la consulta necesita el PeerID igualmente para poder mandar un Like — no hace
  falta más). Campos de la tarjeta calcan `MyProfilePrefs`, **en claro** (no cifrado —
  a diferencia del buzón, ser descubrible es el punto). TTL recomendado 48h como flag
  `-boardttl` ajustable durante el beta. Cuota por categoría (no por autor, ya limitado
  a 1 por el diseño de sobreescritura). Consulta de solo lectura, sin ack/borrado.
  *Añadido 14 ago*: hacen falta dos límites más que el plan original no fijaba —
  **tamaño máximo de tarjeta** (`-boardmaxcard`, sugerido 96 KiB: el avatar de ≤58 KiB
  más el texto, con holgura) y **borrado explícito** (`/nyx/board/delete/1.0.0`, o
  publicar una tarjeta vacía). Sin borrado, "quitar mi perfil del tablón" significa
  esperar hasta 48h, lo cual es inaceptable para una app donde el usuario puede querer
  desaparecer ya — y es exactamente el tipo de control que exige el RGPD. Autenticado
  con la identidad del stream, igual que el buzón.
- **Derivación del tema de descubrimiento**: nuevo objeto hermano de
  `RendezvousService` (no una extensión — modelo de confianza distinto: sin secreto
  compartido, derivable públicamente solo a partir de una categoría):
  `HKDF("nyx-discover-v1", categoría)`. `ISignalingService.announce`/`findPeers` ya
  aceptan `ByteArray` arbitrario, no hace falta cambio de interfaz para esta mitad.
- **`bridge.go`**: nuevas funciones expuestas a gomobile `PublishCard`/`QueryBoard`
  (convención string/JSON, igual que el buzón — gomobile no maneja bien genéricos
  complejos). `Libp2pNode.kt`: `publishCard`/`queryBoard` suspend, delegando a `Bridge`.
- **Envelope "Like"** (`MessageEnvelope.kt`, confirmado el set actual de prefijos
  `T/R/I/F/K/D/C`): nuevo prefijo `L` — `"L\n<ts>"`, mismo patrón textual que los
  demás. Entrega reutiliza el camino directo-o-buzón existente sin transporte nuevo,
  igual que `encodeCall`.
- **Cambio estructural necesario**: `ChatService.onReceived` (confirmado,
  `ChatService.kt:608-609`) hoy corta con
  `val contact = contacts.findByPeerId(peerId) ?: return null` — pero un Like llega
  por definición de alguien que **todavía no es contacto**. Ya existe
  `keyExchange.sharedSecretWith(peerId)` (confirmado, usado hoy en `addContact` para
  peerIds arbitrarios sin fila previa en contactos) para derivar el secreto ECDH al
  vuelo sin necesitar un `Contact` guardado. Nuevo `LikeService.kt` (`:p2p-signaling`,
  mismo patrón `@Singleton` Hilt que `ChatService`): expone `sendLike(peerId)` y tiene
  su propio punto de entrada para envelopes entrantes que, específicamente para el
  prefijo `L`, intenta descifrar aunque el lookup de contactos falle (el tag de
  autenticación AES-GCM es en sí mismo el chequeo de "esto es realmente para mí" — un
  tag inválido se descarta en silencio). Persiste en `LikeEntity` y dispara la
  transición de match mutuo.
- **Riesgo a vigilar**: permitir que cualquier PeerID desconocido dispare un intento de
  descifrado es una superficie de DoS/CPU real (hoy el tráfico de desconocidos se
  descarta *antes* de intentar descifrar). Recomendado: rate-limit explícito por PeerID
  emisor en `LikeService` (p. ej. máx N intentos/hora) como tarea concreta de esta
  fase, no un "ya lo veremos". *Precisión 14 ago*: lo caro no es el AES-GCM (microsegundos)
  sino el **X25519 de `keyExchange.sharedSecretWith(peerId)`**, que se hace una vez por
  PeerID desconocido — así que el rate-limit debe ir **antes** de derivar el secreto, y
  conviene cachear el secreto derivado por peer.
- **Segundo riesgo, no cubierto en el plan original y más grave que el de CPU**: publicar
  una tarjeta hace tu PeerID **público**, y el camino de entrega de un Like es el buzón
  del nodo, que tiene cuota **por destinatario** (200 mensajes / 5 MiB, `mailbox.go`).
  Un solo abusador puede llenar tu cuota con Likes y con eso **bloquear la entrega de tus
  mensajes reales** — el mecanismo anti-acoso se convierte en un DoS de mensajería. La
  mitigación tiene que estar en el nodo, no en el cliente: dar a los Likes un protocolo
  propio (`/nyx/like/put/1.0.0`) con **su propio bucket de cuota**, separado del buzón de
  mensajes, y un tope bajo por (emisor, destinatario) — un Like repetido del mismo peer
  sobreescribe, igual que una tarjeta del tablón. Es una tarea de la Fase 3, no un
  "después".

---

## Fase 3b — Motor de avatar (rostro generado, dos alternativas)

**Contexto**: una tarjeta del tablón solo de texto es fría y poco atractiva. Se decidió
que la tarjeta lleve **una única imagen posible: un avatar de solo rostro generado por
la app** — nunca una foto real, nunca cuerpo completo. Esto no es un detalle
cosmético: reemplazar "foto real" por "avatar generado" es lo que permite añadir
atractivo visual **sin** reintroducir el problema de privacidad que todo el diseño
evita (una foto real es dato personal identificable de máxima sensibilidad). Sirve
además el mismo propósito narrativo de "Nyx": el usuario construye la cara que
presenta, no expone la suya.

Hay dos caminos posibles para generarlo. **No se elige ahora — se deja documentada la
decisión pendiente y el punto exacto donde se resuelve**, de forma que el resto del
plan (modelo de datos, protocolo del tablón, UI) funcione igual sin importar cuál gane.

### Alternativa A — Motor especializado propio (on-device, en desarrollo)

El usuario ya está desarrollando un modelo propio, optimizado para mobile, dedicado
únicamente a generar rostros a partir de un prompt de texto, con filtros de contenido
incorporados al propio pipeline.

- **A favor**: coherente con la filosofía de "cero terceros" que ya tiene todo el
  proyecto (sin SDKs externos, sin llamadas HTTP fuera de la propia infraestructura
  P2P) — corre enteramente en el dispositivo, el prompt de texto nunca sale del
  teléfono, no depende de red ni de una API de pago externa. Da la experiencia más
  rica ("escribe lo que imaginas").
- **Riesgo real, no cosmético**: un modelo de generación de rostro por texto libre es
  la superficie de abuso más obvia de toda la app de citas — hay que evitar de forma
  fiable que genere caras que parezcan menores, que imiten a una persona real
  (suplantación/acoso), o contenido explícito. El filtrado de prompt + un clasificador
  posterior a la generación es trabajo de ingeniería real, no un checkbox.
- **Estado**: en desarrollo, puede no llegar a tiempo o no dar la calidad/tamaño de
  modelo/latencia necesarios en un teléfono de gama media.

### Alternativa B — Constructor paramétrico (fallback probado, bajo riesgo)

Catálogo curado de rasgos (forma de cara, ojos, piel, pelo, expresión, etc., estilo
Bitmoji/Memoji) que el usuario combina para armar su avatar — sin texto libre.

- **A favor**: 100% on-device, sin modelo pesado, sin superficie de "prompt
  injection" que vigilar — el espacio de combinaciones ya está curado de antemano, así
  que es estructuralmente imposible que produzca algo ofensivo o que imite a alguien.
  Mucho más barato de construir y de mantener.
- **Contra**: pierde la magia de "generar desde una idea libre"; visualmente más
  limitado que un modelo generativo bien afinado.

### Punto de decisión

Antes de comprometerse a integrar la Alternativa A, evaluarla contra criterios
concretos: calidad visual aceptable, tamaño del modelo compatible con el APK (ya carga
~75 MB de AAR nativo), latencia de generación aceptable en gama media, y una tasa de
falsos negativos del filtro de contenido que el usuario considere suficiente. Si no
cumple, se cae a la Alternativa B **sin bloquear el resto del plan** — ninguna otra
fase depende de cuál gane.

### Integración común (independiente de cuál alternativa se use)

- Nueva pantalla "Crear tu avatar" dentro del flujo de `ProfileEditorScreen.kt`
  (Fase 4) — cualquiera de las dos alternativas se monta detrás de la misma pantalla y
  del mismo campo `MyProfilePrefs.avatarBytes` (Fase 2).
- El resultado se guarda como bytes de imagen ya comprimidos (mismo formato/tope que
  las imágenes en línea del chat existente, `ImageCodec` ya resuelve esa compresión —
  reutilizar, no reinventar) y viaja junto al resto de la tarjeta al publicarla en el
  tablón (Fase 3) dentro del mismo presupuesto de tamaño por tarjeta.
- Solo rostro, nunca cuerpo — límite ya decidido, aplica a ambas alternativas por
  igual, y debe quedar reflejado en la política de privacidad (Fase 6) como parte de
  la descripción del tablón.

---

## Fase 4 — Funcionalidad de app

- **Bloqueo**: chequeo temprano en cada camino de entrada — `ChatService.onReceived`
  gana `if (blockRepo.isBlocked(peerId)) return null` **antes** del lookup de
  contacto; el punto de entrada de `LikeService` gana el mismo guard (es el camino que
  más importa, ya es alcanzable por desconocidos); el aceptar llamada/video de
  `CallService` igual. UI: `BlockedPeersScreen.kt` (lista + desbloquear, calca
  `ConversationsScreen.kt`), acción "Bloquear" junto a "Eliminar contacto" en
  `ChatScreens.kt` reutilizando `ConfirmDeleteDialog` tal cual, y la misma acción
  disponible desde una tarjeta del tablón **antes** de llegar a match. Bloquear un
  contacto existente llama a `ChatService.deleteContact` y luego persiste
  `BlockedPeerEntity`.
- **Reportar** (bloqueo + exportar local, decisión confirmada — sin canal al relay):
  reutiliza el patrón de exportación cifrada ya existente en `BackupManager.kt`/
  `IdentityBackup.kt`, pero como paquete separado y más simple (el usuario exporta su
  propio texto plano ya descifrado para entregárselo a quien decida — un candado de
  contraseña aquí no aporta confidencialidad real). Contenido: PeerID reportado, una
  porción de conversación seleccionada localmente, timestamp, nota libre opcional.
  Documentar explícitamente la limitación (sin backend de moderación) en la Fase 6, no
  disimularla.
  **Revisado 14 ago — la variante solo-local queda descartada.** Al fijarse que la
  distribución es solo Play (decisión 8), el reporte sin canal deja de ser una opción con
  riesgo asumible: la política de contenido generado por usuarios exige un sistema
  **dentro de la app** para denunciar y bloquear *y* que el desarrollador pueda actuar
  sobre lo denunciado, Play es notablemente más estricto con apps de citas, y sin canal
  alternativo un rechazo no tiene salida. Diseño que cumple **sin** traicionar la postura
  de "cero servidor de contenido": el reporte viaja al nodo como un **sobre cifrado a la
  clave pública del operador** (el nodo no puede leerlo en reposo; solo quien opere la
  moderación), con cuota y TTL como todo lo demás, y la exportación local se mantiene
  **además**, para que el usuario conserve su copia. Sigue sin haber cuentas ni identidad
  real, pero existe un canal y existe capacidad de actuar: expulsar un PeerID del tablón.
  Lo que sí hay que documentar honestamente es el alcance de esa moderación — se actúa
  sobre el tablón, no sobre las conversaciones, que son E2EE y el operador no puede leer.
- **Gate de edad 18+** (decisión confirmada — toda la app, no solo descubrimiento):
  diálogo de autodeclaración al primer inicio, flag persistido localmente (nuevo
  `AgeGate.kt`, mismo patrón SharedPreferences que `AppLock`/`ThemePreference`), guard
  a nivel de navegación en el arranque antes de cualquier pantalla, incluida la
  mensajería general. Documentar como limitación real: solo autodeclaración, no hay
  verificación posible sin backend de identidad — dejarlo explícito para el
  cuestionario de clasificación de contenido de Play.
- **Descubrimiento/perfil/like UI**: `DiscoveryScreen.kt` (selector de categoría +
  lista de tarjetas) con `DiscoveryViewModel.kt` (mismo patrón de orquestación Hilt que
  `ChatViewModel`) sobre un nuevo `BoardService` en `:p2p-signaling`.
  `ProfileEditorScreen.kt` edita `MyProfilePrefs`, "Publicar" llama a `publishCard`.
  `DiscoveryCard.kt` (apodo/franja de edad/intereses/bio, "Me interesa" → `sendLike`,
  overflow → Bloquear/Reportar). Transición de match como `Flow` sobre
  `LikeRepository` (mismo patrón reactivo que `ChatService.observeContacts()`),
  muestra un momento "¡Nuevo match!" y navega al chat recién desbloqueado. Iconos
  nuevos en `NyxIcons.kt` (like/corazón, bloquear, reportar/bandera) siguiendo el
  patrón `ImageVector.Builder` ya usado.

---

## Fase 5 — Identidad visual (superficie de implementación)

- `ui/theme/Color.kt` — nueva semilla (dirección índigo/ciruela/dorado rosado),
  regenerar **todos** los roles M3 (no solo `primary`, tal como ya advierte el propio
  comentario del archivo). `AvatarColors` puede quedarse o ajustarse levemente.
- `ui/theme/Theme.kt` — sin cambio estructural más allá del rename (`KryptaTheme` →
  `NyxTheme`).
- `res/drawable/ic_launcher_background.xml`/`ic_launcher_foreground.xml` — nuevo glifo
  (diseño final: tarea creativa de seguimiento), regenerar `mipmap-*/` con el Image
  Asset tool.
- `res/drawable/ic_stat_krypta.xml` → renombrado + nuevo glifo monocromo de
  notificación (silueta, regla de Android); actualizar referencias en
  `NyxNotifications.kt`.
- `themes.xml`/`values-night/themes.xml`/`colors.xml` (`krypta_window_background*`) —
  renombrados y repintados.
- `strings.xml` `app_name` → "Nyx" (es la **única** entrada del archivo; todo el resto del
  copy está hardcodeado en Compose). El sed de la Fase 1 ya sustituye la marca en esos
  literales — verificado que hay ~20 en `HelpContent.kt`, `SettingsScreen.kt`,
  `ChatScreens.kt`, `LockScreen.kt`, `ConversationsScreen.kt`, `ScreenSecurity.kt`,
  `KryptaNotifications.kt` — así que el grep posterior es de comprobación, no de trabajo
  manual. La extracción completa de strings a recursos sigue siendo un esfuerzo aparte,
  fuera de este plan.
- **`ui/HelpContent.kt` no es un rename, es una reescritura** (*añadido 14 ago*): el FAQ
  está escrito para un mensajero ("¿pide teléfono o correo?", "¿qué es un PeerID?",
  "¿puedo capturar pantalla?") y le faltan por completo las preguntas de una app de citas:
  qué es el tablón y **qué ve de mí el nodo mientras mi tarjeta está publicada**, cómo
  funciona el like mutuo, cómo bloqueo y denuncio, qué pasa con mi avatar, por qué se pide
  ser mayor de 18. Es además donde la divulgación de privacidad tiene que aparecer en
  lenguaje llano, no solo en el HTML de la política. `HelpContentTest` verifica cobertura
  por categoría, así que las categorías nuevas hay que añadirlas también ahí.
- No existen assets de ilustración hoy; las pantallas nuevas de descubrimiento/match
  van a querer al menos estado vacío y celebración de match — tarea creativa de
  seguimiento, no bloqueante para el resto del plan.

---

## Fase 6 — Documentación

- **`CLAUDE.md`**: pase completo — intro reescrita para la naturaleza dual
  mensajero+descubrimiento de Nyx, rutas de "Module structure", IDs de protocolo en
  "Native Go bridge", convenciones específicas de Krypta.
- **`docs/architecture.md`**: pase de renombrado + secciones nuevas: arquitectura del
  tablón, envelope Like + máquina de estados de match, diseño de bloqueo/reporte.
- **Documentos que el plan original no listaba** (*añadido 14 ago*; `docs/` contiene
  exactamente: `MANUAL.md`, `PLAN-senalizacion-descentralizada.md`, `PLAY-STORE.md`,
  `PRUEBAS-PENDIENTES.md`, `architecture.md`, `politica-privacidad.html`):
  - **`docs/MANUAL.md`** — es el manual de usuario y la comparativa con WhatsApp/Signal.
    Para un producto de citas está mal encuadrado de principio a fin; necesita pase de
    marca **y** una sección nueva de descubrimiento/likes/bloqueo, o queda como
    documentación engañosa. No es opcional: es lo que un revisor de Play puede leer.
  - **`docs/PRUEBAS-PENDIENTES.md`** — el rebrand invalida su contenido (rutas, nombres,
    nodos). Vaciarlo y re-poblarlo con las pruebas en vivo de Nyx, o queda apuntando a
    infraestructura que ya no existe.
  - **`docs/PLAN-senalizacion-descentralizada.md`** — es el documento de diseño del
    transporte, **compartido y vigente en los dos proyectos**. No es historia: si Krypta
    evoluciona su señalización, este documento cambia allí y hay que traérselo (ver
    "Relación con Krypta a largo plazo"). Aquí se mantiene con una nota de cabecera
    ("escrito para Krypta, vigente para Nyx salvo los IDs de protocolo"), no se reescribe.
  - **URL pública de la política de privacidad**: la ficha de Play exige una URL accesible.
    La de Krypta no sirve para Nyx (habla de otro producto y de otra empresa de facto) —
    hace falta publicar la de Nyx en su propio hostname antes de crear la ficha.
- **`docs/politica-privacidad.html`**: pase de renombrado + **divulgación nueva** cerca
  de §3/§4 explicando que el tablón de descubrimiento es la **primera** función donde
  el operador del relay y otros usuarios **sí** ven texto plano (apodo/franja de
  edad/intereses/bio) durante su TTL — esto debe decirse de forma explícita, no
  mezclarse con el framing actual de "no vemos nada"; reconciliar §10 ("no dirigida a
  menores de 16") con el nuevo requisito de autodeclaración 18+ (corregir la
  inconsistencia, no solo añadir encima); §9 gana la descripción del mecanismo de
  bloqueo/reporte.
- **`docs/PLAY-STORE.md`**: pasa a ser **el documento de lanzamiento, sin alternativa**
  (decisión 8: canal único). El bloqueo pasa de "deseable" a bloqueante y el reporte con
  canal al operador también (política UGC de Play, más estricta para una app de citas);
  declarar el gate de edad autodeclarado como limitación conocida para el cuestionario de
  clasificación; describir qué puede y qué no puede moderar el operador (tablón sí,
  conversaciones E2EE no) antes de que lo pregunte la revisión; y señalar el diseño de
  Nyx (sin identidad real, perfil pseudónimo opcional, opt-in mutuo antes de chat) como
  fortaleza de cumplimiento a destacar en la ficha.
- **`docs/MONETIZACION.md`** (nuevo, solo diseño): (1) Freemium Humanizado — enumerar
  qué es siempre gratis (chat, E2EE, bloquear/reportar, descubrimiento básico, enviar
  likes) vs. posible capa de pago (ver quién te dio like, categorías/visibilidad
  extra, límites de archivo/nota de voz más altos, temas) con no-negociables
  explícitos: sin ads, sin pagar por seguridad, sin mecánicas de racha/escasez
  manipuladoras. (2) Micro-Aportes — las dos opciones reales sin elegir a ciegas: (i)
  Play Billing para un nivel de soporte/premium a nivel app, desacoplado de la
  identidad P2P — limpio y cumple; (ii) el campo `tipAddress` opcional en la tarjeta
  (ya especificado en Fase 2) como propina P2P voluntaria fuera de la app, con nota
  explícita de que su seguridad frente a política de Play depende de que la app se
  mantenga pasiva (nunca facilita ni cobra comisión, solo muestra un string
  autodeclarado, funcionalmente como un alias de Venmo en una bio) — revisar si la
  interpretación de política de Google cambia.

---

## Archivos críticos

- `native-bridge/libp2p/bridge.go` — fuente de verdad de IDs de protocolo; todo cambio
  de interoperabilidad Kotlin↔Go (rename, tablón, Likes) nace aquí.
- `infra/nyx-node/mailbox.go` (hoy `infra/node/mailbox.go`) — el patrón exacto de
  cuota/TTL/auth que `board.go` debe calcar, y el archivo donde vive la cuota por
  destinatario que los Likes **no** deben consumir.
- `p2p-signaling/.../IdentityBackup.kt` — magic `KRBK1` usado como AAD: el sed no lo ve.
- `.gitignore` — sus rutas `/infra/node/…` dejan de ser válidas al renombrar el módulo.
- `p2p-signaling/.../ChatService.kt` (líneas 602-654 confirmadas) — hub de
  orquestación; punto de inserción del guard de bloqueo y modelo para `LikeService`.
- `p2p-signaling/.../MessageEnvelope.kt` (prefijos `T/R/I/F/K/D/C` confirmados) — punto
  de extensión para el nuevo tipo `L`.
- `data/.../Migrations.kt` (última: `MIGRATION_3_4`, esquema v4 confirmado) y
  `data/.../di/DataModule.kt` — donde se conecta `MIGRATION_4_5` y las entidades
  nuevas.
- `app/build.gradle.kts` y `settings.gradle.kts` — ancla de identidad/versión de Gradle
  para todo el rebrand.

## Verificación

- Fase 1: cero `krypta` en código y configuración ejecutable (ver paso 9 corregido, no
  en todo el árbol); `./gradlew clean :app:assembleDebug` limpio;
  `./gradlew testDebugUnitTest` verde (ajustar los tests que citaban strings de
  dominio `krypta-*` y el magic `KRBK1`); smoke test contra nodo local; y, tras 1.13,
  prueba en vivo de emparejamiento/mensaje entre dos dispositivos contra el nuevo nodo
  `nyx-node` desplegado.
- Fase 2: build limpio con el esquema v5; test de migración `MIGRATION_4_5` (patrón ya
  usado para `MIGRATION_2_3`/`MIGRATION_3_4`).
- Fase 3: test Go `TestBoardPublishQuery`/similar en `infra/nyx-node` (mismo patrón que
  `TestMailboxStoreAndForward`); `ChatServiceTest`/nuevo `LikeServiceTest` cubriendo
  like unidireccional (no desbloquea), like mutuo (dispara match), rate-limit por
  peerId no-contacto.
- Fase 4: prueba en vivo del flujo completo en dos dispositivos — publicar tarjeta,
  descubrir, like unidireccional (sin chat), like mutuo (match + chat se abre),
  bloquear (deja de recibir likes/mensajes de ese peer), gate de edad al primer
  inicio.
- Fase 6: revisión de que `CLAUDE.md`/`docs/architecture.md` no contengan referencias
  residuales a "Krypta" ni a rutas de paquete viejas.

---

## Documento de tareas punto por punto (checklist de seguimiento)

Nota: este checklist es la fuente de verdad de seguimiento hasta que la Tarea 6.0 lo
transcriba a un documento aparte (`docs/NYX-TAREAS.md`) al estilo de
`docs/PRUEBAS-PENDIENTES.md`/`docs/PLAY-STORE.md`. **Cada tarea marcada como hecha debe
cerrar con su entrada correspondiente en `CLAUDE.md`** (narrativa, técnica, fechada,
con cómo se verificó — el mismo estilo que ya tiene Krypta hoy), no dejar la
documentación para el final.

### 0. Decisiones previas — **cerrada el 14 ago 2026**
Resultado completo en [docs/NYX-POLITICA-CONTENIDO.md](NYX-POLITICA-CONTENIDO.md).
- [x] 0.1 App de **citas 18+ con mensajería E2EE**, no app de contenido adulto. Tablón
      limpio y moderado; conversación privada sin censura (excepción de contenido sexual
      incidental). Ficha sin léxico adulto.
- [x] 0.2 Denuncia **con canal cifrado al operador** + expulsión del tablón. Descartada la
      variante solo-local.
- [x] 0.3 Canal único **Google Play**; mercado inicial **Latinoamérica** (deja fuera las
      leyes estadounidenses de verificación de edad; el gate 18+ autodeclarado basta).
- [ ] 0.4 **Términos de uso + Normas de comunidad** públicos, con prohibición explícita de
      CSAE y definición de contenido objetable (esqueleto en la sección 6 del documento).
      Requisito simultáneo de UGC y de Child Safety Standards.
- [ ] 0.5 **Punto de contacto de seguridad infantil** (correo real y atendido) y
      **procedimiento escrito de actuación**: plazos, quién decide, cómo se expulsa un
      PeerID, cómo se reporta a NCMEC. Sin esto la autocertificación de Console es falsa.
- [ ] 0.6 **Formulario Child Safety Standards** en Play Console (trámite aparte).

### 1. Rebrand mecánico
- [x] 1.0 **Primero de todo**: `origin` (que apuntaba a `dasilvabalautaro/Krypta`, en
      producción) se renombró a `upstream` con `--push no_push`, así que un push a Krypta
      falla al resolver la URL. **Cerrado el 14 ago**: el autor creó
      `https://github.com/dasilvabalautaro/Nyx.git` y se añadió como `origin` (repo vacío,
      `git ls-remote` sin refs — el primer push sube la rama `feat/rebrand-nyx`).
- [x] 1.1 Rama nueva, `git status` limpio.
- [x] 1.2 `git mv` de los 5 subárboles de paquete (`app` main/test/androidTest, `core`,
      `data`, `native-bridge`, `p2p-signaling`) de `chat/neto/krypta` a `chat/neto/nyx`.
- [x] 1.3 Sustitución `Krypta`→`Nyx` / `krypta`→`nyx` sobre `.kt`/`.xml` en esos `src/`,
      **excluyendo** el bloque de imports de `chat.neto.krypta.bridge.*` en
      `Libp2pNode.kt` (se toca en 1.6). **Corregido al ejecutarlo**: la previsión de que
      `DEFAULT_BOOTSTRAP` quedaría con hostnames nuevos y PeerID viejos se quedó corta —
      su primera línea era `/ip4/216.128.169.83/...`, la **IP literal del VPS de Krypta**,
      que ninguna sustitución de marca toca, así que habría sobrevivido intacta y los
      móviles de Nyx se habrían conectado a producción de Krypta. Se dejó la constante
      **vacía** (= solo LAN, comportamiento ya soportado por `savedBootstrap`) hasta 1.13.
- [x] 1.4 `settings.gradle.kts` → `rootProject.name = "Nyx"`.
- [x] 1.5 `app/build.gradle.kts` → `namespace`/`applicationId` = `chat.neto.nyx`,
      `versionCode = 1`, `versionName = "1.0"` (sin tocar `compileSdk`/`minSdk`/
      `targetSdk`/`ndkVersion`/`libs.versions.toml`); namespaces de `core`/`data`/
      `native-bridge`/`p2p-signaling`.
- [x] 1.6 `native-bridge/libp2p/bridge.go`: renombrar protocol IDs (`msg`, `call`,
      `video`, `mailbox put/get`, `wake`), context tags y los strings de
      `discovery_test.go`; `build-aar.sh:31` → `-javapkg=chat.neto.nyx`, artefacto
      `nyx-p2p.aar`; regenerar AAR; actualizar el import excluido en 1.3 **y**
      `native-bridge/build.gradle.kts:34` (+ sus dos comentarios);
      `proguard-rules.pro:8` → keep rule nueva; smoke-test `nativePing()`.
- [x] 1.7 `git mv infra/node infra/nyx-node` + mismos renombrados de protocol ID en
      `main.go:36`/`mailbox.go:39-40`/`wake.go:27`, verificados carácter a carácter
      contra `bridge.go`; actualizar las rutas `/infra/node/…` del `.gitignore`.
- [x] 1.7b `git rm -r infra/fdroid-repo` — limpieza de herramienta heredada de Krypta, no
      decisión de canal: Nyx se distribuye solo por Play (decisión 8). Sigue viva en el
      repo de Krypta.
- [x] 1.8 Separadores de dominio HKDF en `:p2p-signaling` (`SafetyNumber.DOMAIN`,
      `AesGcmMessageCipher` info, `RendezvousService` info, `CallService.CALL_KEY_SALT`)
      → `nyx-*`; actualizar tests con vectores hardcodeados.
- [x] 1.9 Identificadores de almacenamiento: SharedPreferences (`krypta_settings`,
      `krypta_identity`), Room DB (`krypta.db`), directorio de adjuntos
      (`krypta_files`, + `file_paths.xml`) → `nyx_*`.
- [x] 1.10 Manifest, `CallActionReceiver`, `KryptaNotifications.kt`→
      `NyxNotifications.kt` (canales nuevos en v1), esquema QR, tags de wake-lock/hilo,
      renombrar archivos `Krypta*.kt`→`Nyx*.kt`.
      `DEFAULT_BOOTSTRAP` se deja para el final (depende de 1.12).
- [x] 1.10b Respaldo de identidad: magic `"KRBK1"`→`"NYXB1"` (`IdentityBackup.kt:106`,
      es AAD), extensión `.krbk`→`.nybk`, nombre por defecto, menciones en
      `AndroidManifest.xml:42`/`backup_rules.xml`/`data_extraction_rules.xml`, y
      actualizar `IdentityBackupTest`.
- [x] 1.10c Keystore propio, **cerrado el 14 ago**: el autor creó
      `~/keys/keys_apk/nyx.jks` (ruta suya, distinta de la que sugería el plan) y
      `keystore.properties` apunta ya ahí — Nyx deja de poder firmarse con la clave de
      Krypta, que habría acoplado los dos productos en Play App Signing. Verificado con un
      `:app:assembleRelease -PslimAbi` real: el APK sale firmado con el certificado de
      producción (`CN=Arturo Silva`, SHA-256 `f83a8f2b…19d1`), no con el de depuración.
      El `.jks` es irremplazable: sin él no se puede volver a publicar bajo el mismo
      `applicationId`, así que necesita copia fuera de esta máquina.
- [x] 1.11 (cubierto por 1.7 — el rename de `infra/node`, no una copia).
- [x] 1.12 **VPS propio desplegado el 14 ago 2026**: Vultr São Paulo, `216.238.104.36`,
      hostname `nyx-node-saopaulo`, Ubuntu 24.04.4, 1 vCPU / 2 GB / 47 GB. Usuario de
      sistema `nyx`, estado en `/var/lib/nyx`, `nyx-node.service` (enabled + active),
      escuchando 4001 tcp+udp y 8081 ws, `ufw` abierto en 4001 tcp/udp y 443. PeerID
      **`12D3KooWAyAVyXAdPnj4NScf2PU4iV45j1skg1B2u9gswUpfziY3`**. Con DNS propio:
      `nyx.neto.chat` → registro **A** a esa IP con **proxy desactivado** (nube gris; el
      proxy de Cloudflare solo entiende HTTP y rompería el TCP+Noise del 4001).
- [x] 1.12b Hecho **en el aprovisionamiento**: `net.core.rmem_max`/`wmem_max` = 7,5 MB en
      `/etc/sysctl.d/99-nyx-quic.conf` (persistente; quic-go ya no avisa al arrancar) y
      copia de `node.key` en `~/keys/nyx-node/node.key` (`600`), verificada por SHA-256
      **y** por derivación del PeerID real. `deploy-vps.sh` ya exigía host destino
      explícito. **Topes finitos del relay cerrados el 16 ago 2026** (ver 1.12c).
- [x] 1.12c **Topes finitos del relay (16 ago 2026)** — se cae el último bloqueante de infra
      que quedaba heredado de Krypta. `WithInfiniteLimits()` → `WithResources(...)` en
      [infra/nyx-node/relay.go](../infra/nyx-node/relay.go), dimensionado con los caudales
      reales medidos, tomados **por dirección** (que es como los cuenta `RelayLimit.Data`)
      para quedar del lado seguro: **1 GiB por dirección y circuito** = ~4,5 h de vídeo
      (225 MB/h) o ~24 h de voz (43 MB/h) seguidas, y **6 h** de vida máxima de circuito.
      Es 8192× el default (128 KiB) que mataba las llamadas a los ~20 s, y sigue siendo
      finito. Ambos ajustables sin recompilar (`-relaydata`, `-relayduration`), y el nodo
      **imprime los topes al arrancar** para poder diagnosticar una caja sin leerle el
      código. Más los límites de `Resources` que el plan pedía y que no son por circuito:
      512 reservas, 8 circuitos por teléfono.
      *Hallazgo al dimensionar, no estaba en el plan*: los topes **por IP (8) y por ASN
      (32)** de go-libp2p asumen una IP pública por usuario, y los usuarios de Nyx entran
      por **CGNAT móvil** — una operadora entera comparte unas pocas IPs y **un solo ASN**,
      así que con el default el usuario 33 de Entel/Tigo se habría quedado sin relay: un
      fallo de disponibilidad indistinguible de "la app no funciona", y que solo aparece con
      usuarios reales. Subidos a 32 / 512; el gasto lo sigue acotando el tope de datos, que
      es donde está el coste.
      Cubierto por cuatro tests Go en `infra/nyx-node` (`relay_test.go`): topes finitos
      *y* holgados, guardas de CGNAT, los flags llegando a `Resources`, y sobre todo
      **`TestRelayLimitsAppliedLive`**, que monta un relay real con un tope pequeño, pasa
      tráfico por un circuito y comprueba que por debajo del tope los bytes llegan intactos
      y por encima el relay corta — falsado a mano: con `WithInfiniteLimits` ese test falla
      ("no cortó: pasaron 1048576 B"), así que detecta de verdad la regresión.
      **Límite honesto que hay que tener presente**: son topes por circuito y de
      concurrencia; relayv2 no ofrece límite agregado, así que un abusador que reconecte
      sigue consumiendo. El respaldo real de la factura es una **alerta de egress en Vultr**,
      que sigue **pendiente**. Falta también **redesplegar** el binario nuevo en la caja
      (`dist/nyx-node-linux-amd64` ya recompilado) — hasta entonces el nodo en producción
      sigue con límites infinitos.
- [x] 1.13 `DEFAULT_BOOTSTRAP` = **una sola línea**,
      `/dns4/nyx.neto.chat/tcp/4001/p2p/12D3KooW…ziY3` (TCP directo, sin proxy),
      manteniendo el formato de lista para el segundo nodo futuro. Validado antes de
      fijarlo con las cuatro sondas desde la Mac, **por IP y por nombre**:
      `TestMailboxFetchAgainstLiveNode`, `TestMailboxRoundTripAgainstLiveNode` (payload y
      remitente verificados), `TestWakeAgainstLiveNode` y `TestPingAgainstLiveNode`
      (p50 ≈ 105 ms, 50/50 sin pérdidas desde La Paz).
      *Corrección respecto al plan, que daba por hecha una IP literal*: el multiaddr viaja
      compilado en cada APK instalado, así que con IP literal un cambio de caja o de
      proveedor dejaría a todo el parque sin buzón, wake ni relay hasta publicar otra
      versión en Play — y con un solo nodo no hay failover que lo tape. Por nombre, mover
      el nodo cuesta un registro DNS. No debilita el modelo de amenaza: la autenticación
      la da el `/p2p/<PeerID>`, y un DNS secuestrado hace fallar el handshake Noise (puede
      tirar el servicio, nunca suplantar al nodo). Contrapartida asumida: el arranque en
      frío pasa a depender de la resolución DNS del operador, y el nombre revela la marca
      en el tráfico DNS más que una IP suelta.
- [x] 1.14 Verificación: cero `krypta` en `*.kt`/`*.xml`/`*.go`/`*.kts`/`*.pro`/`*.sh`/
      `*.plist`/`*.service`/`*.json` (excluyendo `build/`, `.git/`, `.gradle/`); las
      únicas menciones restantes son las históricas de `CLAUDE.md`/`docs/`.
- [x] 1.15 `./gradlew clean :app:assembleDebug` + `./gradlew testDebugUnitTest` verdes.
- [x] 1.15b Smoke test funcional **contra un nodo local**, hecho en el TECNO el 14 ago:
      nodo `infra/nyx-node` en `tcp/4101` + `adb reverse` + bootstrap escrito en
      `nyx_settings.xml` con `run-as`. Nyx se instaló **junto a** Krypta (applicationId
      distinto, Krypta intacta), generó identidad Ed25519 propia y el estado WAN pasó a
      "conectado". Verificado por falsación además de por observación: al matar el nodo
      el estado cayó a "sin conexión" (~195 s, un ciclo completo de `wanLoop`) y al
      revivirlo volvió a "conectado" — o sea que el estado seguía de verdad a este nodo y
      no era un residuo. Prueba de que el AAR nuevo y los protocol IDs `/nyx/*` casan
      extremo a extremo.
- [ ] 1.16 Prueba en vivo de emparejamiento/mensaje entre dos dispositivos contra el
      nuevo nodo desplegado. **Desbloqueada el 16 ago 2026**: el APK para la persona que
      colabora está en `~/Desktop/nyx-arm64-debug.apk` (63 MB, solo arm64-v8a,
      `chat.neto.nyx` 1.0). Va **firmado con la clave de depuración a propósito**, la misma
      que la build del autor: con la de release, `applicationId` igual + firma distinta
      obliga a desinstalar para instalar, y desinstalar **borra la identidad Ed25519** —
      justo lo que pasó en Krypta el 13 ago. Falta solo hacer la prueba.
- [x] 1.17 Entrada en `CLAUDE.md`: recuadro de cabecera con qué cambió el rebrand, que
      Krypta sigue viva, por qué `DEFAULT_BOOTSTRAP` está vacío, el estado de los remotos
      y el aviso de que el resto del archivo aún describe Krypta (pase completo en 6.1).
- [x] 1.18 **Segundo nodo de infra — DESPLEGADO el 2 sep 2026.** Bloqueante para abrir a público (no para desarrollar):
      con una sola caja, su caída deja sin buzón, sin wake y sin relay a todo el parque.
      *Estado 16 ago 2026*: **no cuesta código** — el cliente ya hace failover en
      `MailboxPut`, drena todos los nodos en `MailboxFetch`, mantiene un wake por nodo y da
      por buena la conexión con ≥1 bootstrap vivo; y `deploy-vps.sh` ya deja la caja lista
      de un comando, con `node.key` propio por construcción (PeerID nuevo, sin riesgo de
      clonar el del primario), el sysctl de QUIC automatizado y el recordatorio del respaldo
      de la clave. Lo que falta es **contratar el VPS** (otra región/proveedor, para cubrir
      una caída de centro de datos y no solo del proceso; máquina doméstica no — es lo que
      dejó a Krypta con puntos únicos de fallo), su registro DNS propio en **nube gris**,
      validarlo con las cuatro sondas por IP y por nombre, añadir la segunda línea a
      `DEFAULT_BOOTSTRAP` y cerrar con la prueba de failover en vivo. Runbook paso a paso en
      [infra/nyx-node/OPERACION.md](../infra/nyx-node/OPERACION.md), apartado "Segundo nodo",
      **precisado el 2 sep 2026** con lo que hay que contratar (plan, arquitectura, IPv4
      dedicada, criterio de región medido *antes* de pagar porque el nodo hace de relay de
      voz), los campos exactos del registro de Cloudflare y su comprobación (`dig` tiene que
      devolver la IP del VPS y no una `104.21.x.x`), y tres cosas que dejan de ser ciertas al
      haber dos cajas. *Corrección importante al "no cuesta código"*: sí cuesta **operación**, y
      una de ellas es un agujero real — `banned.txt` es **por máquina**, y cuando un nodo
      rechaza a un expulsado el cliente **pasa al siguiente nodo de la lista** (`PublishCard`
      recorre hasta que uno acepta), así que **una expulsión aplicada en una sola caja se
      esquiva con el cliente de serie, sin hacer nada especial**; y como `QueryBoard` fusiona
      todos los nodos, la tarjeta la ve todo el mundo. Lo mismo con las denuncias:
      `SendReport` entrega al primero que acepte, así que la rutina de `MODERACION.md` tendrá
      que mirar las dos cajas. Candidato claro a un `nyx-ban <PeerID>` que escriba en ambas.
      *Hecho el mismo día*: `nyx-node-secaucus` (InterServer, Secaucus NJ), `162.35.191.18`,
      Ubuntu 24.04.4, 1 vCPU / 1,9 GB, PeerID
      `12D3KooWBCxhFMH5HjSWArXNXkhbWkD2JXkv1U1L4pVGgJWGYBpk`, DNS `nyx2.neto.chat` en nube gris
      (comprobado contra el nameserver autoritativo, no contra la caché). **La región resultó
      mejor de lo temido**: `p50 = 135 ms / p95 = 142 ms` desde La Paz con 0 pérdidas, solo
      ~30 ms peor que São Paulo, así que una llamada que caiga en ese relay se nota poco — el
      miedo era que Nueva Jersey lo hiciera inservible para voz y no es el caso. Las cuatro
      sondas pasaron **por IP y por nombre** antes de tocar `DEFAULT_BOOTSTRAP`; el `node.key`
      está respaldado y **verificado derivando su PeerID**, no solo copiado (para eso se añadió
      `infra/nyx-node/cmd/peerid-check`, que antes no existía: había respaldo pero ninguna
      forma de comprobar que servía). Antes de desplegar se cerró el SSH: clave pública
      instalada, **verificada con `BatchMode=yes`** y solo entonces `PasswordAuthentication no`
      — en ese orden, para que no hubiera manera de quedarse fuera. Verificado en el TECNO que
      el móvil mantiene conexión **con las dos cajas a la vez** (`ss` en ambas muestra la
      misma IP de origen) y que el diagnóstico dice `DHT: conectado` · `relay: OK` · `wake
      activo`. **Failover verificado el 5 oct 2026** con el primario parado 74 s: la sonda de
      ida y vuelta con la lista de dos nodos pasa por Secaucus, y la app arranca conectada
      (DHT, relay y wake en Secaucus). Falta repetirlo con un mensaje real entre dos móviles
      (PRUEBAS-PENDIENTES §6). El redespliegue del primario con `report.go` se hizo el
      mismo 2 sep, y `nyx-report`/`ban` operan ya sobre las dos cajas.
- [ ] 1.19 **Alerta de egress en el panel de Vultr.** Es el único freno real al gasto: los
      topes de 1.12c acotan un circuito suelto y la concurrencia, pero relayv2 no tiene
      límite agregado y quien abuse puede reconectar. Sin la alerta, un abuso se descubre
      con la factura.

### 2. Modelo de datos — **CERRADA el 16 ago 2026**
- [x] 2.1 `MyProfilePrefs.kt` (SharedPreferences): `nickname`, `ageMin`/`ageMax`,
      `interests`, `bio`, `tipAddress`, `avatarBytes`.
      **Una desviación deliberada del plan**: la API pública mantiene `avatarBytes`, pero los
      bytes se guardan en `filesDir/nyx_profile/avatar.bin`, no en prefs. `SharedPreferences`
      carga el fichero entero en memoria al arrancar y lo **reescribe completo en cada
      `apply()` de cualquier clave**, así que meter ahí ~58 KiB (78 KB en base64) haría que
      cambiar el tema o el bloqueo reescribiera el avatar entero cada vez. En prefs queda solo
      `hasAvatar`. Escritura atómica tmp+rename, como `DiskFileStore`.
      Todo lo que teclea el usuario se **sanea al guardar y no al publicar** (funciones puras,
      cubiertas por `MyProfilePrefsTest`): apodo a una línea y ≤32, bio ≤300 sin ristras de
      líneas en blanco, intereses ≤10 sin vacíos ni duplicados **y sin saltos de línea** (es
      el separador con el que se persisten: uno colado partiría un interés en dos al releer),
      y la franja de edad con **suelo duro en 18** —Nyx es 18+— enderezando de paso el rango
      invertido, que llega de dos sliders y cruzarlos es un accidente de manejo normal.
- [x] 2.2 `LikeEntity` (Room): `peerId` PK, `sentAt`, `receivedAt`, `matchedAt`,
      `source` + `LikeDao` + `LikeRepository` (`:core`/`:data`).
      La **máquina de estados vive en `:core` como `LikeState`, pura y sin Room** (mismo
      criterio que `ThemePreference.resolveDark` / `AppLock.shouldRelock`): es la regla que
      decide si se desbloquea la mensajería, así que se prueba en la JVM. `LikeStateTest`
      cubre las dos direcciones del match, que **ambos lados lo detectan por separado** con
      solo los dos likes unidireccionales, la idempotencia (repetir el like no mueve fechas),
      que `matchedAt` se fija una sola vez, y sobre todo el freno anti-acoso: **un like
      solo-recibido nunca habilita mensajería**. `source` se persiste por nombre y no por
      ordinal, con lectura tolerante a valores desconocidos — una fila escrita por una
      versión posterior no puede tumbar la lectura de la tabla.
- [x] 2.3 `BlockedPeerEntity` (Room): `peerId` PK, `blockedAt`, `reason` + `BlockedPeerDao`
      + `BlockRepository`. Bloquear es idempotente (`INSERT OR IGNORE`): re-bloquear conserva
      la fecha del primer bloqueo, pero un motivo nuevo sí se guarda — lo acaba de escribir el
      usuario a propósito y perderlo en silencio sería peor.
- [x] 2.4 `MIGRATION_4_5` (crea ambas tablas), registrada en `DataModule.kt`, `version = 5`
      en `NyxDatabase.kt` y esquema v5 commiteado.
      *Corrección al plan*: los esquemas exportados **ya no están en `data/schemas/`** sino en
      `data/src/androidTest/assets/`. `MigrationTestHelper` los busca en los assets del APK de
      test, y la forma normal de conseguirlo —añadir `schemas/` a
      `sourceSets["androidTest"].assets`— **revienta con AGP 9.2.1**
      (`DefaultAndroidLibrarySourceSet_Decorated cannot be cast to AndroidLibrarySourceSet`:
      el accessor del DSL de Kotlin quedó desfasado para módulos library). Exportando
      directamente ahí, los esquemas viajan en el APK de test sin tocar source sets.
- [x] 2.5 Guard en `addContact`: `require(!blocked.isBlocked(peerId))`, hermano del de
      auto-añadirse y por el mismo motivo — `Contact.id` **es** el PeerID, así que un alta
      silenciosa le devolvería la conversación entera (el historial sigue en Room) y
      rearrancaría su rendezvous, deshaciendo el bloqueo sin que el usuario lo pida.
      `deleteContact` limpia además la fila de like: si quedara, volver a cruzarse con ese
      peer lo daría por match ya cerrado y le abriría la mensajería sin que nadie haya
      vuelto a decir que sí.
- [x] 2.6 Test de migración — **dos, que cubren cosas distintas**:
      (a) `MigrationSqlTest` (JVM, corre en cada `testDebugUnitTest`, **sin dispositivo**)
      compara el SQL de `MIGRATION_4_5` con `5.json`, el esquema exportado. Lee el SQL
      pasándole a la migración un `SupportSQLiteDatabase` de mentira (proxy dinámico) que
      apunta cada `execSQL` en vez de ejecutarlo. Es el que importa en el día a día: el modo
      de fallo real es que el SQL escrito a mano se desvíe una coma del que genera Room, y eso
      **no se ve al compilar** — aparece en runtime, en el móvil, al arrancar. Falsado
      quitando un `NOT NULL`: falla.
      (b) `MigrationTest` (instrumentado, `:data:connectedDebugAndroidTest`) migra SQLite de
      verdad y comprueba que contactos y mensajes sobreviven y que las tablas nuevas quedan
      usables. **No es destructivo**: vive en `:data`, se instala como `chat.neto.nyx.data.test`
      y solo se desinstala a sí mismo — el aviso de `CLAUDE.md` es sobre
      `:app:connectedDebugAndroidTest`, que sí borra la identidad. Verificado: los dos tests
      pasan en el TECNO y `chat.neto.nyx` sigue instalada e intacta.
      *Lo que no cubre y por qué*: no hay test de la cadena v2→v5. `createDatabase` necesita el
      esquema exportado de la versión de partida, y `exportSchema` se activó ya en la v4, así
      que el histórico commiteado empieza en `4.json`. `MIGRATION_2_3` y `MIGRATION_3_4` se
      quedan sin cobertura por eso, no por olvido.
- [x] 2.7 Cerrar con entrada en `CLAUDE.md`.
- [x] 2.8 **Verificado en el TECNO** (el escenario que justificaba escribir la migración): el
      móvil tenía la base en v4 de las builds de la Fase 1, se instaló encima la primera build
      con v5 y arrancó sin incidencia — `PRAGMA user_version` = 5, `likes` y `blocked_peers`
      creadas con su índice, `nyx_identity.xml` intacto, y la app conectó a la DHT, al relay y
      al wake. Sin esta migración, Room habría lanzado al arrancar y la única salida habría
      sido desinstalar, que borra la identidad Ed25519.

### 3. Tablón + Like (Go/bridge) — **núcleo cerrado el 16 ago 2026** (falta UI, que es Fase 4)
- [x] 3.1 `infra/nyx-node/board.go`: `/nyx/board/{publish,query,delete}/1.0.0`, almacenamiento
      `boarddir/<categoría>/<peerId>.json` (sobreescribe, no append-only), `-boardttl`
      (48h), `-boardmaxcard` (96 KiB), cuota por categoría (5000).
      Dos propiedades salen gratis de libp2p y sostienen el diseño: el **autor** lo fija el
      nodo desde la identidad del stream (no se puede publicar en nombre de otro), y por eso
      mismo **`delete` solo puede borrar lo tuyo** — la ruta se construye con el PeerID
      autenticado, nunca con uno que venga en la petición. La categoría se valida contra
      `^[a-z0-9_-]{1,32}$` porque **es un nombre de directorio**: sin eso, `../../` sería una
      vía de escape del boarddir. El TTL se aplica **al leer** además de en el barrido, para
      que sea una garantía y no "lo que quede tras el próximo sweep".
- [x] 3.2 Wiring en `main.go`, con flags y una línea de arranque que imprime tablón y likes
      (mismo criterio que los topes del relay: diagnosticar una caja sin leerle el código).
      El wake también se dispara con un like — si no, un match tardaría hasta 180 s en notarse.
- [x] 3.3 Tests Go del nodo (7 de tablón + 8 de likes): ciclo publicar/consultar, una tarjeta
      por autor que se sobreescribe, borrado inmediato y **que un peer no puede borrar la
      tarjeta de otro**, TTL + barrido, topes de tamaño y de categoría, saneado de categoría.
- [x] 3.4 `DiscoveryTopic` (`:p2p-signaling`): `HKDF("nyx-discover-v1", categoría)`.
      Hermano de `RendezvousService`, **no** una extensión, y la diferencia es de modelo de
      confianza: el rendezvous sale de un secreto compartido y por eso no es enumerable; este
      tema es **público a propósito**, porque es el punto de encuentro de quien quiere ser
      descubierto. El HKDF no aporta secreto: da clave de tamaño fijo a partir de texto
      arbitrario y **separa el espacio de nombres**, para que un tema del tablón no pueda
      colisionar con un rendezvous privado (si colisionaran, el tablón filtraría con quién
      hablas — hay test).
- [x] 3.5 `bridge.go`: `PublishCard`/`QueryBoard`/`DeleteCard`/`LikePut`/`LikeFetch` +
      `LikeHandler`, AAR regenerado (alineación 16 KB re-verificada a `0x4000` en las 4 ABIs).
      **Política multi-nodo distinta por operación, a propósito**: publicar va al primero que
      acepte (basta un nodo para ser descubrible); consultar drena **todos** y fusiona por
      autor quedándose con la más reciente (si no, vista parcial cuando cada nodo tiene un
      trozo); y **borrar va a todos y devuelve error aunque falle uno solo** — un éxito
      parcial deja el perfil público en el nodo que falló, y el usuario tiene que enterarse.
- [x] 3.6 `Libp2pNode.kt` + `ISignalingService` + `SignalingService`: `publishCard`,
      `queryBoard`, `deleteCard`, `sendLike`, `fetchLikes`, `setLikeProcessor`.
- [x] 3.7 `MessageEnvelope`: prefijo `L` (`"L\n<ts>"`). **Sin id ni cuerpo a propósito**:
      quién lo manda ya lo dice la identidad del sobre, y un like es el hecho de que llegue.
      Es el único sobre que se acepta de desconocidos, así que cuanta menos superficie, mejor.
- [x] 3.8 `LikeService.kt`: `sendLike(peerId)` y punto de entrada propio para sobres `L` que
      deriva el secreto al vuelo con `keyExchange.sharedSecretWith`, sin necesitar `Contact`.
      **Qué autentica un like**: no hace falta firma — el secreto sale del ECDH contra la
      clave pública embebida en el PeerID del emisor, así que un tag GCM válido demuestra que
      lo cifró quien posee esa privada. Un tag inválido se descarta en silencio.
      Contrato de ack afinado: se confirma también lo **descartado definitivamente** (peer
      bloqueado, tag roto, rate-limit) para que el nodo lo borre; solo un fallo **transitorio**
      de persistencia devuelve false y provoca reentrega. Sin eso, un sobre roto sería un
      bucle envenenado que el nodo repite en cada fetch.
- [x] 3.9 Rate-limit por PeerID emisor (5/hora), **antes** de derivar el X25519 —que es la
      parte cara, no el AES-GCM— y caché LRU del secreto por peer. El test lo comprueba
      contando derivaciones, no solo rechazos: verifica *dónde* se corta, no solo que se corte.
      El propio limitador tiene techo de claves (4096): si no, el anti-abuso sería la fuga de
      memoria que un atacante con muchas identidades provocaría.
- [x] 3.9b `infra/nyx-node/like.go`: `/nyx/like/{put,get}/1.0.0` con **directorio y cuota
      propios**. Es el riesgo más grave que señalaba el plan y está cubierto con un test que
      lo dice explícitamente (`TestLikeQuotaDoesNotStarveMailbox`): se agota la bandeja de
      likes de una víctima y se comprueba que su **buzón de mensajes sigue aceptando**. Y la
      clave de almacenamiento es `<to>/<from>.json`, o sea **un like vivo por emisor**:
      insistir sobreescribe, así que el coste que puede imponer un abusador no crece con el
      número de intentos sino con el de identidades que se moleste en crear.
- [x] 3.10 Tests: 11 de `LikeService` + 4 de `RateLimiter` + 5 de `DiscoveryTopic` + 6 del
      puente + 15 del nodo. Cubren like unidireccional que **no** desbloquea mensajería, like
      mutuo que cierra match, rate-limit efectivo y en el sitio correcto, caché de secretos,
      cuota de likes que no toca la del buzón, reentrega si la persistencia falla, y sobres
      de peers bloqueados o con tag roto.
- [x] 3.12 **Hecho el 24 ago 2026**: botón "Retirarlo del tablón" en el editor de perfil. El
      error se enseña en vez de tragarse, porque `deleteCard` lanza si falla en **algún** nodo y
      un éxito parcial deja el perfil visible donde falló. *(Texto original: el protocolo y*
      `deleteCard` están hechos y probados (3.1/3.5/3.6); falta el botón, que es Fase 4.*
- [x] 3.13 **`/nyx/report/1.0.0` + expulsión del tablón — hecho en el nodo el 23 ago 2026**
      (`infra/nyx-node/report.go`, 9 tests). El nodo guarda sobres **opacos** cifrados a la clave
      del operador, con TTL de 180 días (largo a propósito: una denuncia no debe caducar antes de
      que alguien la mire), ≤64 KiB por sobre y ≤50 por denunciante — cuota **por denunciante**,
      para que agotarla no silencie el mecanismo a los demás, mismo criterio que la separación de
      los likes. Lo que el nodo sí ve es **quién denuncia** (identidad del stream, no ocultable);
      se guarda a propósito, porque sin eso no hay freno a las denuncias falsas.
      La **expulsión** es un fichero de texto que el operador edita por SSH y el nodo relee al
      cambiar el mtime. Se aplica en tres sitios y el importante es el segundo: al publicar, **al
      consultar** y en el barrido. Sin el de consulta, expulsar a alguien no retiraría la tarjeta
      ya puesta hasta que caducara sola (48 h) y "el operador puede actuar" sería un gesto vacío;
      hay un test que lo cubre y falla si se quita.
      **No hay protocolo de recogida ni de administración** a propósito: ambos exigirían
      autenticar al operador —otra identidad, otro secreto, otra superficie que puede fallar
      abierta— para resolver algo que SSH ya resuelve. Runbook en
      [infra/nyx-node/OPERACION.md](../infra/nyx-node/OPERACION.md).
      Sube a la Fase 3 desde la 4 porque, con canal único en Play, el reporte con destino real
      es requisito de publicación y no una mejora.
      **Herramienta de revisión añadida el 23 ago 2026**, porque el mecanismo existía pero la
      rutina no era sostenible: `decrypt` reimprimía 180 días de denuncias cada vez, no había
      forma de saber cuáles ya se habían mirado, y decidir *no* actuar no dejaba rastro — o sea,
      nada que enseñar cuando Play pide demostrar que hay un proceso. Ahora `nyx-report` tiene
      `status`, `decrypt` que muestra **solo lo nuevo** (id = `sha256(sobre)[:16]`, estable
      frente a copias y renombrados), `ban`/`unban` que escriben en el nodo por SSH **y**
      registran la decisión, `dismiss` para archivar sin acción y `log`. El registro vive junto a
      la clave privada, no es un caché. Más un aviso (`aviso/instalar.sh`, LaunchAgent cada 6 h)
      que **solo suena cuando el número crece**: repetirlo a diario enseña a ignorarlo. Manual
      del operador en [infra/nyx-node/MODERACION.md](../infra/nyx-node/MODERACION.md).
      *Redesplegado en los dos nodos el 2 sep 2026 (el primario había arrancado el 21 ago sin
      `report.go`); la mitad de cliente es 4.4/4.4b, también hecha.*
- [x] 3.11 Cerrar con entrada en `CLAUDE.md`.
- [x] 3.14 **Redesplegar el nodo** con `board.go`/`like.go` (y los topes del relay de 1.12c).
      **Hecho el 21 ago 2026**, y en un solo despliegue: el mismo binario lleva el tablón, los
      likes y los topes, así que cerró también la parte de producción de 1.12c. El arranque
      imprime las dos líneas (`Relay v2 topes: …` y `Tablón: … · Likes: …`), el PeerID
      `12D3KooWAyAVyXAdPnj4NScf2PU4iV45j1skg1B2u9gswUpfziY3` sobrevivió al despliegue, las
      cuatro sondas pasan por nombre (buzón, wake, round-trip, y latencia p50=103 ms / p95=112 ms
      con 50/50, algo mejor que la referencia del 14 ago) y no hay un solo aviso en el journal
      desde el reinicio. Lo que **no** cierra esto: la videollamada larga por relay, que necesita
      el segundo móvil (PRUEBAS-PENDIENTES §14.5), y ver desaparecer el error recurrente de
      `fetchLikes()` en el diagnóstico del teléfono.

### 3b. Motor de avatar — **decidido el 21 ago 2026** (falta enchufarlo a la UI, que es Fase 4)

Llegó el `avatarface-render-kit` del repositorio `dasilvabalautaro/Avatar` (ADR 0012) y
resuelve la decisión. Detalle completo en
[docs/avatar/INTEGRACION-NYX.md](avatar/INTEGRACION-NYX.md).

- [x] 3b.1 Criterios de evaluación de la Alternativa A. Quedaron fijados y **medidos**, no
      estimados: presupuesto de 5 s por imagen en gama media, tamaño compatible con un APK que
      ya carga ~75 MB de AAR, y el criterio endurecido por la Fase 0 — que un rostro que parezca
      de menor sea *estructuralmente improbable*, no *estadísticamente raro*.
- [x] 3b.2 Evaluada la Alternativa A y **descartada con números**: Würstchen v2 destilado en
      cinco formulaciones (~28 h de RTX 4090); el mejor estudiante (7,5 M parámetros) daba
      **4,46 s en INT8 produciendo ruido** y **11 s en FP32** contra el presupuesto de 5 s. El
      hallazgo decisivo fue de diseño, no de rendimiento: el modelo estaba condicionado **sólo
      por los atributos discretos** del vocabulario cerrado, así que no aportaba poder
      expresivo — era un renderizador caro y borroso de una tabla de categorías.
- [x] 3b.3 Decisión: **dibujo vectorial por código**, que no es exactamente ninguna de las dos
      casillas del plan. Se queda con la entrada expresiva de la A (acepta texto libre, lo
      traduce a atributos) y con el coste, el determinismo y la ausencia de superficie de abuso
      de la B. 256 px en **18-20 ms en el TECNO**, sin pesos, sin red, sin dependencias más allá
      de `android.graphics`.
- [x] 3b.4 Archivos colocados: la parte pura (geometría, paleta, atributos, parser, filtro
      RF-09) en `:core`, donde se prueba en la JVM; el renderizador en `:app`, que es lo único
      que necesita Android; herramientas y verificación en `tools/avatar/`. Cubierto por
      `AvatarPromptTest` (7) y `AvatarIdentityTest` (11). **Lo que falta de esta tarea** es la
      interfaz común (`AvatarEngine`): hoy no hay dos motores entre los que elegir, así que
      abstraerlo ahora sería una envoltura vacía; se hará si aparece un segundo.
- [x] 3b.7 **Avatar derivado del PeerID** (`AvatarIdentity` en `:core`, gemelo en
      `tools/avatar/python/identity.py`) — añadido, no venía en el kit. Deriva los 16 atributos
      de `SHA-256("nyx-avatar-v1" ‖ contador ‖ peerId)`, mismo idioma de dominio separado que
      `SafetyNumber` y `DiscoveryTopic`. Da un rostro propio y estable sin que el usuario haga
      nada, y **reduce la superficie de RF-09**: un rostro derivado de un hash no puede pedir a
      un menor ni parecerse a alguien real a propósito. Lleva vocabularios **ponderados** porque
      el muestreo uniforme producía caras que nadie elegiría (8 de cada 10 con gafas, barbas de
      colores); un catálogo curado no es una distribución uniforme.
      **Aviso que hay que respetar en la Fase 4**: ~9 bits de entropía perceptiva a 40 dp, así
      que **no sustituye al número de seguridad** y no debe presentarse como verificación. Y un
      avatar *elegido* nunca debe mostrarse como seña de identidad, o el atacante sólo tiene que
      escribir la misma descripción.
- [x] 3b.5 **Integrado el 24 ago 2026**: `ImageCodec.compress(Bitmap)`, un hermano de la
      versión de `Uri` que comparte el mismo bucle de regateo de calidad. Comparten presupuesto
      a propósito — el tope de 58 KiB del avatar sale de que la tarjeta quepa en los 96 KiB del
      nodo, y reutilizar el bucle evita que los dos límites se separen sin querer. **No recicla**
      el bitmap, a diferencia de la de `Uri`: lo trajo quien llama y sigue pintándolo en la vista
      previa.
- [x] 3b.8 **Dos reglas de coherencia, hechas el 21 ago 2026.** (a) Con peinado largo se apaga
      el vello facial — decisión normativa deliberada, tomada a petición del autor tras haberla
      descartado primero; el camino de texto no se toca. (b) Contraste mínimo entre pelo y piel:
      el diagnóstico inicial ("oscuro sobre oscuro") era **cierto a medias**, y sólo se vio
      renderizando a 40 dp — `ebony`+`black` (Δ22) se lee bien y filtrarlo habría **borrado el
      pelo negro sobre piel oscura**, mientras que `ebony`+`brown` (Δ10) sí es una mancha. Dos
      umbrales (20 general, 25 entre pálidos) quitan 15 pares ilegibles y dejan 7-9 colores por
      tono de piel; hay un test que exige que el negro sobre piel oscura siga saliendo.
      Referencia nueva: `tools/avatar/referencia/identidades-40dp.png`, al tamaño de la lista,
      que es el único donde estos defectos se ven.
- [ ] 3b.9 Comparación de píxeles Android↔Python (`compare_android_render.py`) para que las dos
      implementaciones no diverjan. Necesita test instrumentado: **en un emulador**, que en
      `:app` es destructivo.
- [x] 3b.6 Cerrar con entrada en `CLAUDE.md` explicando qué alternativa se usó y por qué.

### 4. Funcionalidad de app
- [x] 4.1 **Guard de bloqueo temprano — hecho el 23 ago 2026.** `LikeService` ya lo tenía
      (envío y recepción). Faltaban los otros dos, y al mirarlo apareció algo que cambia el
      diseño: **las señales de llamada viajan en sobres `C` por el mismo `ChatService.onReceived`**,
      así que un único guard al principio de ese método corta de una vez mensajes, archivos,
      acuses **y** llamadas — es el embudo real. El de `CallService.onInvite` se queda como
      defensa en profundidad (cuesta una línea, `chat` ya estaba inyectado) y su comentario dice
      que hoy es redundante, para que nadie lo lea como la protección principal.
      Detalle del contrato de ack: el sobre de un bloqueado se **confirma** (`return null`, no
      excepción) para que el nodo lo borre; devolver `false` lo reentregaría en cada `fetch`, un
      bucle envenenado que crecería con cada mensaje del bloqueado. Mismo criterio que
      `LikeService`. El invite de un bloqueado se descarta **en silencio**: ni timbre, ni fila de
      perdida, ni señal de ocupado — un "ocupado" le confirmaría que estás ahí.
      Añadidos también `ChatService.block`/`unblock`/`observeBlocked`/`isBlocked`, porque
      `BlockRepository.block()` **no lo llamaba nadie**: el bloqueo existía en la base de datos y
      era inalcanzable. Bloquear conserva contacto e historial a propósito (hace falta para
      denunciar, 4.4). Cubierto por 4 tests, los tres de guarda falsificados a mano quitándola.
      Lo de la llamada en curso quedó cerrado en 4.3: `ChatViewModel` ve a los dos servicios y
      cuelga antes de bloquear.
- [x] 4.2 **`BlockedPeersScreen.kt` — hecha el 23 ago 2026.** Lista + desbloquear, colgada de
      una tarjeta "Privacidad" nueva en Ajustes. Va **antes** de `showSettings` en el `when` de
      `NyxApp`, por el mismo motivo que la Ayuda: se abre desde Ajustes y "atrás" tiene que
      devolver a Ajustes, no a la lista. Muestra el **PeerID y no un nombre** a propósito: un
      bloqueo sobrevive al contacto (se puede bloquear a alguien del tablón con quien nunca se
      habló, o borrar el contacto después), así que el PeerID es lo único que siempre existe.
      No es un adorno: como `addContact` rechaza a un bloqueado, sin esta pantalla equivocarse
      de persona no tendría arreglo desde la app.
- [x] 4.3 **Acción "Bloquear" — hecha el 23 ago 2026**, en los **dos** sitios que hoy existen:
      el menú ⋮ del chat y el de pulsación larga de la lista, ambos con `ConfirmDeleteDialog`.
      Cierra además el hueco que 4.1 no podía cerrar: `ChatViewModel.blockContact` **cuelga
      primero si hay una llamada en curso con esa persona** — es el único punto que ve a
      `ChatService` y a `CallService` a la vez. Sin eso, bloquear a alguien mientras te llama te
      dejaba hablando con él. También cancela su notificación pendiente.
      *Falta la mitad de la tarjeta de descubrimiento, que depende de 4.8.*
- [x] 4.4 **Mecanismo de reporte — hecho el 23 ago 2026, UI incluida.**
      Nodo (3.13), clave del operador, `SealReport`/`SendReport` en el puente Go, `ReportDraft`
      en `:core` y `ReportService` en `:p2p-signaling`. 6 + 5 + 9 tests.
      Tres decisiones que conviene no deshacer sin releer el porqué:
      (a) **Bloquear va antes de enviar, y pase lo que pase con el envío** — quien denuncia
      quiere dejar de recibir a esa persona ya, y hacerlo depender de la red dejaría a la
      víctima expuesta justo cuando pidió ayuda; hay un test que falla si se reordena.
      (b) **El fragmento de conversación es la única excepción al E2EE de la app**, así que
      `ReportDraft.includeExcerpt` es un campo explícito, por defecto `false`, y hay tests que
      comprueban que decir "no" significa que **ni una palabra** viaja — comprobado en el
      formateo *y* de punta a punta sobre lo que sale por la red.
      (c) Un fallo de entrega **devuelve el texto en claro**, para que la UI pueda ofrecer la
      exportación local en vez de dejar al usuario creyendo que su denuncia llegó a alguien.
      *Nodo redesplegado en ambas cajas (2 sep 2026). La clave del operador
      quedó respaldada fuera de la máquina el 6 oct 2026, y el aviso de denuncias instalado.*
- [x] 4.4-original *(Absorbida por 4.4 + 4.4b + 3.13; se conserva el enunciado.)* Mecanismo de reporte que cumpla la política UGC de Play: bloqueo inmediato +
      evidencia (PeerID, fragmento de conversación, nota libre) **enviada al operador como
      sobre cifrado** (con capacidad de expulsar el PeerID del tablón), más exportación
      local para el usuario. Documentar el alcance real: se modera el tablón, no las
      conversaciones E2EE.
- [x] 4.4b **Denunciar desde cada pieza de contenido — hecho el 23 ago 2026** en los dos
      sitios que existen hoy: el menú ⋮ del chat y la **pulsación larga sobre un mensaje
      recibido** (sobre uno propio no aparece: denunciarse a uno mismo no tiene sentido). Los
      dos abren el mismo diálogo, porque el destinatario de la denuncia es la persona y no el
      mensaje; separarlos daría dos textos de consentimiento que mantener en paralelo.
      **Un defecto encontrado probándolo en el móvil y corregido**: con seis motivos y la nota,
      la casilla de adjuntar era lo último visible en una pantalla de 1600 px, así que se podía
      autorizar y confirmar **sin haber visto nunca** el fragmento — la garantía se quedaba en
      adorno. Ahora marcarla desplaza el diálogo hasta la vista previa.
      *La tarjeta del tablón llegó con 4.8 (24 ago 2026), sin fragmento: `allowExcerpt = false`
      en `DiscoveryScreen`.*
- [x] 4.5 **`AgeGate.kt` — hecho el 23 ago 2026.** Autodeclaración 18+ al primer arranque,
      preferencia en `nyx_settings` (patrón `AppLock`/`ThemePreference`), decisiones puras
      extraídas y cubiertas por `AgeGateTest` (5).
      **Va lo primero del `when` de `NyxApp`, por encima incluso de la llamada entrante y del
      bloqueo de app**, y eso es deliberado: solo aparece en el primer arranque, cuando todavía
      no hay contactos y por tanto no puede haber llamada que tapar. Ponerla la primera hace el
      razonamiento trivial —no queda rendija por la que entrar sin pasar— en vez de tener que
      demostrar que ningún camino la esquiva. Declinar cierra la app: una versión "solo mirar"
      de una app de citas 18+ no existiría.
      Verificado en el TECNO: aparece en el primer arranque, **"atrás" sale de la app en vez de
      saltarla**, reabrir la vuelve a mostrar, confirmar entra, y un reinicio en frío ya no
      pregunta (`age_gate_confirmed_18=true` en disco).
- [~] 4.5b **Términos de uso — pantalla y persistencia hechas; falta el punto de llamada.**
      `TermsScreen` y `AgeGate.acceptTerms`/`shouldAskTerms` están listos y probados. La
      aceptación lleva **versión**: subir `TERMS_VERSION` obliga a aceptar de nuevo, que es la
      única forma de que un cambio de fondo en las reglas no se le aplique a quien aceptó otra
      cosa; la comparación es `>=` para que rebajar el número por error no invalide las
      aceptaciones buenas del parque instalado.
      **La pantalla todavía no la abre nadie**: va antes de publicar la primera tarjeta y el
      editor de perfil es 4.7. Es una línea allí. Se dejó así en vez de colgarla del primer
      arranque a propósito — unos términos aceptados tres semanas antes de publicar nada son una
      casilla que nadie lee; pegados al acto que gobiernan, significan algo.
- [x] 4.6 **`BoardService` + `DiscoveryViewModel` + `DiscoveryScreen` — hecho el 24 ago 2026**,
      y **verificado de punta a punta contra el nodo de producción**: una tarjeta publicada desde
      el Mac con una identidad derivada de semilla (sonda `TestBoardPublishAgainstLiveNode`)
      aparece en el móvil con apodo, franja de edad, intereses y bio; retirada después con
      `BOARD_DELETE=1`, y el tablón queda vacío.
      **`BoardCard` va en `:core`** con formato propio (no JSON): el avatar son hasta 58 KiB que
      en base64 se vuelven ~78, con el tope del nodo en 96 KiB queda muy justo y una consulta de
      50 tarjetas movería casi 1 MiB de relleno; además `org.json` es un stub en un test JVM y el
      formato no se podría probar donde toca. Bio y avatar con longitud declarada y al final;
      apodo saneado **al serializar**, porque el emisor podría no ser nuestro cliente.
      **El filtrado va en el cliente y no en el nodo** a propósito: el nodo no sabe quién
      pregunta, y decírselo sería darle el grafo social que todo el diseño evita. Filtra la mía y
      las de bloqueados — sin esto último el bloqueo estaría a medias, porque el bloqueado
      dejaría de escribirte pero seguirías viendo su cara.
      **Hallazgo que paga solo el avatar derivado**: una tarjeta sin avatar se dibuja con el
      rostro de `AvatarIdentity`, así que el tablón tiene caras **antes** de que exista el editor
      de perfil (4.7) y ninguna tarjeta sale con un hueco gris.
      Estados separados `Vacío` y `Error` a propósito: se parecen en pantalla y significan lo
      contrario — a uno se responde esperando y al otro reintentando.
      *Falta lo de 4.8: las acciones sobre la tarjeta (me interesa, bloquear, denunciar).*
- [x] 4.7 **`ProfileEditorScreen` — hecho el 24 ago 2026**, y con él caen tres pendientes que
      esperaban a que existiera: **4.5b** (la llamada a `TermsScreen`, ahora sí antes de
      publicar), **3b.5** (`ImageCodec.compress(Bitmap)`) y **3.12** (retirar la tarjeta).
      Lo que se edita se guarda **en el móvil al vuelo**; publicar es un botón aparte, y la
      pantalla lo dice con palabras: se puede rellenar el perfil, mirarlo y no enseñárselo a
      nadie. Lo que sale al publicar es una copia — editar después no actualiza el tablón.
      El avatar **arranca derivado del PeerID**, así que el editor nunca se abre con un hueco.
      Describir otro pasa siempre por `AvatarPrompt` (RF-09) **antes** de dibujar.
      Verificado en el TECNO: el editor abre con el rostro derivado del teléfono; una
      descripción legítima lo redibuja; **"adolescente" lo rechaza** con
      *"La descripción sugiere una persona menor de edad; sólo se generan rostros de adultos"*
      y **deja el avatar anterior intacto**; "El mío" vuelve al derivado.
- [x] 4.8 **Acciones sobre la tarjeta — hechas el 24 ago 2026**, y con ellas caen las mitades
      de **4.3** y **4.4b** que esperaban a que existiera el tablón.
      El botón principal tiene **cuatro estados y se distinguen a propósito**: "Me interesa",
      "Le has dicho que te interesa" (enviado, sin respuesta), "Le interesas · corresponder"
      (recibido y **no** correspondido) y "Match · ya podéis hablar". El tercero es el que
      importa: un like **recibido** no abre la mensajería (`Like.canMessage`), y una tarjeta que
      dijera "podéis hablar" antes de tiempo estaría contradiciendo la regla anti-acoso en la
      única pantalla donde el usuario la va a aprender.
      El estado sale del **repositorio**, no de estado local de la pantalla: un like del otro
      lado puede llegar mientras miras el tablón, y entonces la tarjeta pasa a match sin recargar.
      **Denunciar desde el tablón no ofrece adjuntar conversación** (`allowExcerpt = false`):
      allí no habéis hablado, y enseñar la casilla sería ofrecer algo que no existe y hacer dudar
      de si se envía más de lo que se ve.
      Bloquear y denunciar **refrescan** la lista, para que quien acabas de bloquear desaparezca
      en el sitio — seguir viéndolo es justo lo que el filtro de `BoardService` evita.
      Verificado en el TECNO contra el nodo de producción con una tarjeta de sonda: se ve
      "Me interesa", el menú ⋮ ofrece Bloquear y Denunciar, el diálogo de denuncia **sin** la
      casilla de fragmento, y cancelar no bloquea a nadie. Tarjeta retirada al terminar.
- [x] 4.9 **Flujo de match — hecho el 24 ago 2026.** Cierra el circuito: publicar → descubrir →
      me interesa → match → chat.
      **El observador vive en `IncomingNotifier`, no en un ViewModel**, por el mismo motivo que
      los mensajes y las llamadas: el like que cierra el match puede llegar con la app cerrada,
      en un proceso revivido solo por la alarma del latido. Y aquí es peor que con un mensaje —
      si el aviso dependiera de tener el tablón abierto, no quedaría **ni una fila que ver
      luego**, porque el contacto todavía no existía.
      Al cerrarse el match **se crea el contacto**, que es lo que convierte el match en algo
      usable: hasta entonces sólo hay un PeerID en la tabla de likes, sin conversación donde
      escribir. `addContact` es idempotente sobre el PeerID, así que un match reentregado no
      duplica; y si esa persona está bloqueada lanza a propósito — el bloqueo gana sobre el
      match, no al revés.
      **`BoardNames`** (nuevo, prefs propias) guarda el apodo al dar "me interesa", porque el
      sobre `L` no lleva nombre a propósito y un contacto llamado `12D3KooWAy…` no le dice nada a
      nadie. Se guarda **antes** de enviar: si el match se cierra en el sitio, el contacto se
      crea de inmediato. No va en la tabla `likes` para no migrar a la v6 por un dato que no es
      del dominio del like — y porque es texto ajeno sin verificar, no una identidad.
      Su nombre de emergencia usa los **últimos** caracteres del PeerID, no los primeros: todos
      empiezan por `12D3KooW` y con el prefijo dos matches se llamarían igual. Su test cazó de
      paso que con PeerID vacío devolvía cadena vacía.
- [x] 4.8b **Estado vacío reescrito** (24 ago 2026), como pedía la tarea: ya no enumera el alta
      por PeerID —que era exacta mientras no hubo tablón— sino que explica que en Nyx las
      conversaciones se abren con un match, y deja el alta directa como segunda opción para
      quien ya conozca a alguien.
- [x] 4.10 Iconos nuevos en `NyxIcons.kt` — cerrado el 2 sep 2026. Bloquear y bandera ya
      existían desde 4.8 (`NyxBlockIcon`/`NyxFlagIcon`, en el menú ⋮ de la tarjeta); faltaba el
      corazón: `NyxHeartIcon` (el `Favorite` de Material), ahora en los tres estados de like del
      botón principal de la tarjeta ("Me interesa", "Le has dicho que te interesa",
      "Le interesas · corresponder"); el estado de match lleva `NyxChatBubbleIcon`, porque su
      acción es abrir la conversación, no dar like.
- [ ] 4.11 Prueba en vivo end-to-end: publicar tarjeta con avatar, descubrir, like
      unidireccional (sin chat), like mutuo (match + chat), bloquear, gate de edad.
- [x] 4.12 Cerrar con entrada en `CLAUDE.md` — hecha el 2 sep 2026 (recuadro «The board UI
      closed the product loop», que documenta 4.6–4.9, 4.8b y 4.13–4.16).

- [x] 4.13 **Ayuda para construir el avatar, y apodos repetidos** (24 ago 2026).
      **`AvatarVocabulary`** (`:core`): el usuario toca rasgos **en español** y el campo se
      rellena con el término que el parser entiende. Hacía falta porque `AttributeParser` sólo
      lee **inglés** y exige contexto —«brown» suelto no asigna nada, hace falta «brown hair»—,
      así que delante de alguien que habla español el campo libre era un juego de adivinanzas
      donde casi todo se ignora **en silencio**: el peor fallo posible, porque no distingue "no
      te he entendido" de "eso ya era el valor por defecto".
      Traducir el parser habría sido peor: el vocabulario vive por duplicado en Kotlin y Python
      —tienen que dibujar lo mismo— así que un segundo idioma son cuatro sitios que se
      desincronizan. El idioma se resuelve **en la interfaz**.
      Lo sostiene `AvatarVocabularyTest`, que recorre la tabla entera contra el parser: una
      sugerencia que se ignore es peor que no ofrecerla. **Encontró cuatro entradas mal
      clasificadas** en su primera pasada.
      **Corregido de paso un fallo introducido en 4.7**: el campo ponía de ejemplo *"pelo rizado
      y gafas redondas"*, en español, que el parser **no entiende** — o sea que la propia pista
      enseñaba a escribir algo que no funciona.
      **`DisplayNames`** (`:core`) desambigua apodos repetidos con una cola del PeerID, sólo en
      los que chocan. Los apodos del tablón **no son únicos y no pueden serlo**: no hay registro
      central, el nodo no interpreta las tarjetas, y un "¿está libre este nombre?" sería
      enumerable. Esto no lo arregla — lo hace visible. **No es defensa contra suplantación**:
      para eso está el número de seguridad, y un nombre nunca es identidad.

- [x] 4.14 **Proporción de la tarjeta y topes de perfil** (24 ago 2026). Se **miró** una
      tarjeta llena en el móvil antes de decidir, y cambió el orden de importancia: diez
      intereses ocupaban **diez líneas** —media tarjeta, más que el nombre y la bio juntos— y un
      apodo de 32 caracteres se comía tres renglones. El problema no era la longitud de la bio,
      que la tarjeta ya cortaba.
      Topes nuevos: **apodo 32→20, "Sobre ti" 300→250, intereses 10→5**. El criterio de producto
      que los fija, y que conviene no perder: **la tarjeta es el anzuelo, no la biografía** —
      para contar quién eres está la conversación, que además va cifrada. Se hizo ahora porque
      bajar un tope **recorta en silencio** el texto ya guardado (`sanitize` corre al cargar):
      sale gratis sin usuarios, no después de publicar en Play.
      Los tres campos de la tarjeta van ahora **acotados y con `…`**. Eso no es cosmético: la
      tarjeta la escribe un desconocido y **no tiene por qué respetar nuestros topes**, así que
      acotar en el lector es lo único que garantiza la proporción. Comprobado con una tarjeta
      hostil (10 intereses, bio de 300): la altura baja de ~850 a ~560 px. Y el `…` importa
      tanto como el tope — cortando en seco no se distingue "esto es todo" de "hay más".
      **Contadores en el editor**, porque el recorte era **mudo**: como el campo lee el valor ya
      saneado, al llegar al tope los caracteres dejaban de aparecer sin aviso. El de intereses
      cuenta los **escritos**, no los guardados, para que 6/5 se vea en rojo en vez de fingir que
      todo fue bien. Más una recomendación arriba del todo —antes de los campos, que leída
      después de escribir un párrafo no sirve— orientando a lo concreto.

- [x] 4.15 **Tres fallos del editor de perfil, encontrados escribiendo en el móvil** (24 ago
      2026). Ninguno se veía leyendo el código.
      **(a) Pérdida de datos.** `MyProfilePrefs.init()` **no lo llamaba nadie**, y `update()`
      reescribe *todos* los campos desde `_profile.value` — que sin cargar es el perfil vacío.
      Resultado: editar un solo campo tras reiniciar la app **borraba del disco todos los
      demás**. Arreglado haciendo que `update` llame a `init` (idempotente) además de cablearlo
      en `MainActivity`: depender de que alguien se acuerde de inicializar es justo lo que
      falló.
      **(b) No se podía escribir un espacio en el apodo.** `sanitizeNickname` hace `trim()` y el
      campo releía el valor saneado, así que el espacio desaparecía antes de teclear la letra
      siguiente: "Ana Maria" salía **"AnaMaria"**.
      **(c) El campo de intereses mezclaba el texto.** Se reinicializaba con la lista guardada en
      cada pulsación, perdiendo el cursor: `aa,bb,cc,dd,ee,ff` quedó en **`aa, cbc, ed, ff`**.
      (b) y (c) son la misma raíz —sanear en cada tecla mientras el campo muestra lo saneado— y
      se arreglan igual: **estado local** para lo que se teclea, saneado sólo al **persistir**.
      Efecto secundario que confirma el arreglo: el contador `6/5` en rojo ahora es visible;
      antes era **imposible**, porque el texto se reseteaba a cinco antes de poder verlo.
- [x] 4.16 **El teclado tapaba el campo que se editaba** (24 ago 2026, reportado por el autor).
      `imePadding()` en el contenedor desplazable del editor de perfil **y** de Ajustes — el
      mismo arreglo que ya tenía la pantalla de chat, que no se había llevado a las pantallas
      nuevas. Con el contenedor consciente del IME, Compose además sube solo el campo enfocado.
      Auditadas las cuatro pantallas: sólo esas dos tienen campos de texto.
- [x] 4.17 **«Elegir rasgos» y el vello facial del dibujo** (2 sep 2026, reportado por el
      autor mirando el editor en el móvil). Tres cosas, dos de interfaz y una de trazado.
      (a) «Elegir rasgos» era un `TextButton` suelto entre la descripción y los botones, y ahí
      se leía como una etiqueta más: no daba la idea de que detrás está lo único que permite
      definir tu aspecto a quien no conozca el vocabulario **en inglés** del parser. Ahora es
      una cabecera desplegable con su chevron y un subtítulo («Peinado, piel, ojos, barba,
      gafas…»), el mismo lenguaje que las tarjetas de la Ayuda, así que se ve que se abre antes
      de tocarla. (b) «Dibujar» **cierra** el desplegable: la lista de rasgos es larga y dejaba
      el rostro fuera de la pantalla justo cuando se acababa de pedir verlo — elegir y mirar el
      resultado son dos momentos, no uno. «El mío» hace lo mismo. (c) El vello facial no
      respetaba lo que se pedía, y el fallo estaba heredado del kit, con lo cual también en el
      gemelo de Python: **`_draw_mustache` se ejecutaba para todo lo que no fuera `none`**, así
      que «perilla» devolvía perilla **más** bigote (que es otro peinado, una barba de candado);
      y la caja del bigote llegaba a `MOUTH_Y - 22` = 164, por encima de `NOSE_BOTTOM` (170),
      así que **se comía la nariz** — un pegote negro que tapaba nariz y boca. Además la
      perilla arrancaba en `MOUTH_Y - 2` con 21 de semiancho: envolvía la boca por los lados y
      llegaba al borde del mentón, o sea una barba de collar, no una perilla; y la barba
      incipiente subía a 150 (la corta, a 146) con la mezcla al 0,45, así que era la barba
      corta en otro color en vez de una sombra. Arreglado en las dos implementaciones con los
      mismos números: bigote entre nariz y boca, perilla sólo mentón (14 de semiancho, desde
      `MOUTH_Y + 2`), incipiente a 162 y al 0,30, y un borde interior por estilo en vez de
      `top + 20`. Referencias regeneradas: `galeria.png` (cambian exactamente las 4 personas
      con vello facial, ninguna más — que es la comprobación de que no hubo deriva) y
      `identidades-casi-iguales.png`. Verificado en el TECNO: perilla y bigote se dibujan como
      dicen, y el desplegable se contrae al dibujar.
- [x] 4.18 **Cerrar `tipAddress` del todo** (de la decisión de monetización del 5 oct 2026):
      el lector de tarjetas debe **ignorar** el campo de una tarjeta ajena (otro cliente puede
      rellenarlo) y la app no debe publicarlo nunca. Se queda en el formato `P1` para no
      romper tarjetas ya publicadas.
      **Hecho el 6 oct 2026**: el campo sale del modelo (`BoardCard`) y del perfil
      (`MyProfilePrefs`, `ProfileViewModel`), así que no hay dato que publicar ni que pintar;
      `encode` escribe la línea vacía y `decode` la consume y la tira. Se eligió quitarlo del
      modelo y no filtrarlo, porque un filtro se puede olvidar y un campo que no existe no.
      Dos tests nuevos en `BoardCardTest` (hueco vacío al publicar; propina ajena leída y
      tirada), el primero falsificado a mano. La clave `profile_tip_address` que pudiera
      quedar de una build anterior se borra al cargar el perfil. 407 tests JVM en verde;
      verificado en el TECNO que el editor de perfil abre con el perfil guardado intacto.

### 5. Identidad visual
- [x] 4.19 **«Tu rostro» sin el campo en inglés** (6 oct 2026, reportado por el autor: no se
      entendía qué poner en «Descripción del rostro» teniendo «Elegir rasgos» debajo). El campo
      era la entrada del parser, que sólo lee inglés: las fichas escribían ahí `smiling, curly
      hair`. Se quitó, y las fichas pasan a ser la única entrada: **una por rasgo** (tocar otra
      del grupo la sustituye; antes se sumaban y «Corto» + «Largo» quedaban las dos), con lo
      elegido arriba en español y una ✕. Para no perder nada, se añadieron como fichas los
      rasgos que sólo se podían escribir a mano (nariz, color de ropa, cejas naturales y
      anguladas), y «Ojos» y «Detalles» se partieron en grupos de un solo atributo. **Fallo
      encontrado por el camino**: el parser lee los ojos de un solo término, así que «Azules» +
      «Rasgados» (`blue eyes, narrow eyes`) perdían la forma en silencio — 49 combinaciones
      rotas en producción. `AvatarVocabulary.describe` las funde (`blue narrow eyes`), y
      `AvatarVocabularyTest` gana un test que combina **todas las parejas** de opciones
      (falsificado a mano: sin la fusión, las 49 fallan) y otro que exige que cada opción toque
      sólo su atributo. La duda de si las fichas dibujaban peor que el texto (p. ej. «barba
      corta») se descartó: son la misma vía; aquel fallo era del trazado y se arregló en 4.17
      (comprobado renderizando las barbas con el gemelo en Python). También se corrigió el texto
      de ayuda, que prometía que lo no elegido «queda como en tu rostro»: se dibuja con los
      valores estándar del motor. Verificado en el TECNO sin tocar el avatar guardado: elegir,
      sustituir y quitar rasgos.
- [x] 4.20 **Lo no elegido se queda como en el rostro propio** (6 oct 2026, a propuesta del
      autor tras 4.19). Antes el dibujo partía de los valores de fábrica del parser: elegir sólo
      «Gafas» cambiaba también pelo, piel y ojos. Ahora `AvatarVocabulary.compose(base,
      elegidos)` parte del rostro derivado del PeerID y cambia **sólo** los grupos elegidos; cada
      grupo sabe leer y escribir su atributo (en gafas, pendientes y pecas escribe el campo
      explícito, que manda sobre el `accessory` heredado). Se hace en Kotlin, encima del parser,
      para no tocar el gemelo en Python. Lo elegido **se guarda** con el avatar
      (`profile_avatar_traits`), así que al volver a la pantalla sigue marcado y añadir unas
      gafas no borra el peinado anterior; «El mío» lo borra. Cuatro tests nuevos sobre cuatro
      rostros derivados (incluida la pareja de rasgos sobre una base), uno falsificado a mano.
      Verificado en el TECNO con copia previa del avatar del autor y restauración byte a byte:
      «Largo» → salir y volver (sigue marcado) → «+ Redondas» → rostro derivado con pelo largo
      y gafas.
- [x] 5.1 Nueva paleta — hecha el 2 sep 2026, y **no eligiendo 60 valores a ojo**: se parte
      de la paleta base M3 de Google (semilla `#6750A4`, generada con HCT, contrastes ya
      garantizados) y se rota **solo el matiz** en CIELAB LCh (primario −10° → índigo
      `#4E56AB`; secundario +25° → ciruela; terciario +25° → dorado rosado `#F2B9B7`;
      neutros al matiz del primario con croma mínimo; error intacto), conservando L* y croma,
      que es lo que sostiene el contraste. Generador en `tools/nyx-palette.py`; si se cambia
      la dirección, regenerar todo con él. El primer intento (−20°) dio azul plano, no índigo
      — las rotaciones se afinaron comparando candidatos.
- [x] 5.2 Ya lo cubrió el sed de 1.3 (`NyxTheme` en `Theme.kt`); verificado, solo se
      actualizó su KDoc (decía "verde-teal").
- [x] 5.3 Glifo nuevo: luna creciente dorada rosada + destello índigo pálido sobre degradado
      de noche índigo. `mipmap-*/` **no se regeneró: se borró** — con `minSdk 30` todo
      dispositivo resuelve el icono por el XML adaptativo de `mipmap-anydpi-v26`, así que los
      webp eran bytes muertos con el arte teal viejo; verificado en el launcher del TECNO
      tras borrarlos.
- [x] 5.4 `ic_stat_nyx.xml` reemplazado in situ por la misma silueta (luna + destello) en
      blanco; las referencias de `NyxNotifications.kt` no cambian.
- [x] 5.5 `colors.xml` re-sincronizado con los `background` nuevos (claro `F9F8FF` / oscuro
      `131218`) — es el único par que debe seguir a `Color.kt` a mano; `themes.xml` no
      referencia colores propios más allá de ese.
- [x] 5.6 Ya lo cubrió 1.3 (`app_name` = "Nyx"); grep verificado sin literales `"Krypta"`
      visibles en Compose.
- [x] 5.6b `HelpContent.kt` reescrito para el producto (categoría nueva «Conocer gente»:
      cómo se conoce gente, por qué no se puede escribir sin match —la regla del doble
      opt-in dicha donde el usuario la va a aprender—, qué es público al publicar la tarjeta
      y por cuánto tiempo, por qué avatar dibujado y no foto; bloquear/denunciar/18+ en
      Privacidad; el PeerID reencuadrado como vía para quien ya se conoce). `HelpContentTest`
      gana un guard que **exige** los temas del producto (tablón, interés mutuo, bloquear,
      denunciar, avatar, 18) para que el FAQ no pueda volver a ser solo-mensajero.
- [ ] 5.7 (Opcional, no bloqueante) Assets de estado vacío/celebración de match.
- [x] 5.8 Cerrada con entrada en `CLAUDE.md` («Visual identity is Nyx's own», 2 sep 2026);
      verificado en vivo en el TECNO: repintado claro y oscuro (forzado con `cmd uimode
      night`), iconos de barra con contraste en ambos, icono de launcher junto al de Krypta,
      y la Ayuda nueva renderizando.

### 6. Documentación
- [ ] 6.0 Transcribir este checklist a un documento persistente del repo (p. ej.
      `docs/NYX-TAREAS.md`).
- [x] 6.1 Pase completo de `CLAUDE.md` (intro, módulos, protocolos, convenciones).
      **Hecho el 5 oct 2026.** El recuadro de cabecera (registro fechado de Nyx) se queda; lo
      de debajo pasa a ser la referencia del estado actual: qué es Nyx, módulos, comandos,
      puente Go y nodo, convenciones, verificación en el TECNO y política de documentación,
      todo contrastado con el repo (versiones de `libs.versions.toml`, ids de almacenamiento,
      rutas). La crónica de Krypta que ocupaba ~675 líneas se movió **tal cual** a
      `docs/krypta/HISTORIA-CLAUDE-krypta.md` en vez de borrarse: es el porqué de mucha
      maquinaria heredada. CLAUDE.md pasa de 1402 a 789 líneas.
- [x] 6.2 Pase de `docs/architecture.md` + secciones nuevas (tablón, Like/match,
      bloqueo/reporte, motor de avatar).
      **Hecho el 5 oct 2026**: reescrito como estado actual de Nyx (lo histórico queda en
      `CLAUDE.md` y git). Contrastarlo con el código sacó dos cosas. (a) **La puerta de edad
      iba detrás de la rama de llamada** desde que se escribió (6ec302b), al revés de lo que
      decían su comentario, el commit y `CLAUDE.md`. Sin efecto práctico, porque sin contactos
      no puede haber llamada, pero el código no cumplía lo que documentaba: se movió arriba.
      (b) `DiscoveryTopic` tiene tests pero **ningún uso en producción**: el tablón consulta
      la categoría `citas` directamente al nodo.
- [x] 6.3 `docs/politica-privacidad.html`: divulgación explícita del tablón (el nodo y
      otros usuarios ven en claro lo que se publica, incluido el avatar, durante el
      TTL), reconciliar §10 menores con el gate 18+, describir bloqueo/reporte.
      **Hecho el 5 oct 2026**: reescrita entera para Nyx (16 secciones). Además de lo pedido:
      tabla de qué ve cada nodo y cuánto lo guarda (buzón 7 d, tarjeta 48 h, "me interesa"
      30 d, denuncias 180 d), que los nodos están en Brasil y EE. UU., que el nodo puede
      deducir qué PeerID se conocen por el punto de cita, el doble ratchet contado igual que
      en la Ayuda, y la base cifrada. Falta publicarla (6.9) y confirmar el correo de contacto,
      que sigue siendo el de Krypta.
- [x] 6.4 `docs/PLAY-STORE.md`: bloqueo y denuncia como bloqueantes, gate de edad como
      limitación declarada, formulario Child Safety Standards, ficha revisada sin léxico
      adulto, y qué puede moderar el operador (tablón sí, conversaciones E2EE no).
      **Hecho el 5 oct 2026**: reescrito para Nyx desde cero (registro de versiones empieza en
      1, keystore propio). Lo nuevo que encontró: el formulario de Seguridad de los datos **ya
      no puede decir "no recopilamos nada"** como Krypta, porque el tablón envía datos al
      servidor; y en esta Mac no está instalado el aviso de denuncias de cada 6 h.
- [x] 6.5 `docs/MONETIZACION.md` (nuevo): Freemium Humanizado + micro-aportes, tal como
      se describe en la Fase 6 del plan. **Revisar contra el requisito UGC** de que la
      monetización no incentive conductas objetables (nada de pagar por visibilidad que
      premie el spam, ni mecánicas de escasez que empujen a insistir).
      **Hecho el 5 oct 2026**, decidido con el autor: lanzamiento **sin monetización**;
      después "Apoya a Nyx" (Play Billing, aporte voluntario con extras locales). Descartados,
      con su motivo escrito: ver quién te dio "me interesa" de pago, visibilidad o categorías
      de pago, límites mayores y la propina `tipAddress` (tarea 4.18).
- [x] 6.6 `docs/MANUAL.md`: pase de marca + sección de descubrimiento/likes/bloqueo
      (hoy describe un mensajero, no un producto de citas).
      **Hecho el 5 oct 2026**: reescrito como manual de usuario de Nyx (tablón, perfil y
      rostro, los cuatro estados del botón de interés, match, bloquear, denunciar, verificar,
      datos, copia `.nybk`, ajustes) con los textos reales de la UI. Las partes técnica y de
      Play, que duplicaban `architecture.md` y `PLAY-STORE.md`, quedan como resumen con
      enlaces para no mantener tres copias. La comparativa con WhatsApp/Signal pasa a ser con
      "la app de citas habitual" y Signal, en términos generales y con salvedad explícita.
- [x] 6.7 `docs/PRUEBAS-PENDIENTES.md`: vaciar y re-poblar con las pruebas en vivo de Nyx.
      **Hecho el 5 oct 2026.** El archivo viejo se congeló entero en `PRUEBAS-HISTORICO.md`
      (es el registro de qué se probó y cuándo, también de Krypta). El nuevo es un guion de
      sesión: preparación, mensajería con ratchet, adjuntos, producto de citas de punta a
      punta (4.11), llamadas, avisos, failover, pruebas de un solo móvil y DCUtR, más un
      "Ya verificado en Nyx" por fecha. De paso se cerraron en el TECNO dos pendientes de un
      solo móvil: el error `likes: … protocol not supported` ya no sale, y `FLAG_SECURE` se
      pone y se quita al entrar y salir del chat. Los PNG del caso negativo del QR ya no
      estaban en el Escritorio: el guion trae cómo regenerarlos.
- [x] 6.8 `docs/PLAN-senalizacion-descentralizada.md`: nota de cabecera ("escrito para
      Krypta, vigente para Nyx salvo IDs de protocolo"); es diseño compartido y vigente,
      no historia.
      **Hecho el 5 oct 2026**: la nota dice además qué traducir (protocolos, HKDF, paquete,
      ruta del nodo), que los nodos que nombra son de Krypta, qué de lo que el diseño dejaba
      para después ya existe, y qué no cubre por ser de Nyx.
- [x] 6.8b `docs/SYNC-KRYPTA.md` (nuevo, en uso desde la sincronización del 24 sep 2026): commit de Krypta / cómo se aplicó en Nyx
      (portado, no aplica, pendiente). Ver "Relación con Krypta a largo plazo".
- [ ] 6.9 Publicar la política de privacidad de Nyx en una URL propia (requisito de la
      ficha de Play).
- [x] 6.10 Revisión final: en `CLAUDE.md`/docs, las únicas menciones a "Krypta" son las
      deliberadas (proyecto hermano, base común, procedimiento de sync), no rutas ni
      nombres vigentes de este proyecto.
      **Hecho el 5 oct 2026**: ningún documento vivo usa ya un nombre de Krypta como vigente
      (paquete, prefs, `.krbk`, clases, `infra/node`, dominios); las dos apariciones en el
      recuadro de `CLAUDE.md` describen el propio rebrand. Se quedan como texto de Krypta, a
      propósito y señalizados: `docs/krypta/`, `PRUEBAS-HISTORICO.md` y el plan de
      señalización. El resto de menciones son el proyecto hermano, la sincronización o la
      deuda heredada (el README del nodo ya avisa de qué secciones son de Krypta).
