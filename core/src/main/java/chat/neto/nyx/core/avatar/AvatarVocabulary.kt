package chat.neto.nyx.core.avatar

/**
 * Vocabulario del avatar en español: la **única** forma que tiene el usuario de describir su
 * rostro.
 *
 * # El problema que resuelve
 *
 * `AttributeParser` sólo entiende inglés, y además exige **contexto**: «brown» suelto no asigna
 * nada, hace falta «brown hair» o «brown skin». Puesto delante de alguien que habla español, un
 * campo de texto libre es un juego de adivinanzas donde casi todo lo que escriba se ignora en
 * silencio — y el silencio es lo peor que puede hacer, porque no distingue «no te he entendido»
 * de «eso ya era el valor por defecto».
 *
 * Traducir el parser al español no es la salida: el trazado y el parser viven **en dos lenguajes**
 * (Kotlin y Python) y tienen que producir lo mismo, así que duplicar el vocabulario en dos
 * idiomas × dos lenguajes son cuatro sitios que se desincronizan. Aquí el idioma se resuelve
 * **en la interfaz**: el usuario elige en español y [describe] compone el texto que el parser sí
 * lee.
 *
 * Hasta el 6 oct 2026 ese texto se veía y se podía editar en un campo «Descripción del rostro».
 * Se quitó porque nadie sabía qué poner en él (aparecía en inglés) y porque no dibujaba nada que
 * las opciones no cubrieran salvo nariz, color de ropa y dos estilos de cejas, que se añadieron
 * aquí como opciones. De paso, el filtro RF-09 (`AvatarPrompt`) ya sólo ve términos de esta tabla.
 *
 * # Un grupo = un atributo
 *
 * Cada [Group] corresponde a **un solo** atributo del dibujo, y la interfaz deja elegir **una**
 * opción por grupo: tocar «Largo» después de «Corto» la sustituye. Antes las opciones se sumaban
 * al texto y se podían pedir dos peinados a la vez; cuál ganaba dependía del orden en que el
 * parser buscara, que no es algo que el usuario pueda saber. Por eso «Ojos» y «Detalles», que
 * mezclaban atributos, están partidos en grupos de uno.
 *
 * # La garantía que lo sostiene
 *
 * Cada término **tiene que producir de verdad el atributo que promete**, también **combinado**
 * con cualquier otro. Una opción que el parser ignore es peor que no ofrecerla: el usuario la
 * toca, no cambia nada y concluye que la función está rota. `AvatarVocabularyTest` recorre la
 * tabla entera contra `AttributeParser`, opción a opción y por parejas, así que una entrada mal
 * escrita rompe un test en vez de llegar al teléfono.
 */
object AvatarVocabulary {

    /** Una opción ofrecible: lo que lee el usuario y el término que entiende el parser. */
    data class Option(val label: String, val term: String)

    /**
     * Un grupo de opciones excluyentes, con el nombre del rasgo en español y [read], que lee de
     * unos atributos el valor que fija este grupo. No lo usa la interfaz: es lo que permite a los
     * tests comprobar que cada opción toca **su** atributo y no otro.
     */
    class Group(
        val title: String,
        val options: List<Option>,
        val read: (AvatarAttributes) -> String,
        /**
         * Pone en unos atributos el valor que fija este grupo. Es lo que permite que lo **no**
         * elegido se quede como en el rostro propio ([compose]). En gafas, pendientes y pecas
         * escribe el campo explícito, que manda sobre el `accessory` heredado.
         */
        val write: (AvatarAttributes, String) -> AvatarAttributes,
    )

    private fun opts(vararg pairs: Pair<String, String>) = pairs.map { Option(it.first, it.second) }

    val groups: List<Group> = listOf(
        Group(
            title = "Expresión",
            options = opts(
                "Sonriente" to "smiling",
                "Serena" to "calm",
                "Alegre" to "happy",
                "Segura" to "confident",
                "Seria" to "serious",
                "Amable" to "friendly",
            ),
            read = { it.expression },
            write = { a, v -> a.copy(expression = v) },
        ),
        Group(
            title = "Peinado",
            options = opts(
                "Corto" to "short hair",
                "Rapado" to "buzz hair",
                "Rizado" to "curly hair",
                "Ondulado" to "wavy hair",
                "Con raya" to "side-parted hair",
                "Melena corta" to "bob hair",
                "Largo" to "long hair",
                "Coleta" to "ponytail hair",
                "Moño" to "bun hair",
                "Afro" to "afro hair",
                "Rapado a los lados" to "undercut hair",
                "Sin pelo" to "bald hair",
            ),
            read = { it.hairStyle },
            write = { a, v -> a.copy(hairStyle = v) },
        ),
        Group(
            title = "Color de pelo",
            options = opts(
                "Negro" to "black hair",
                "Castaño" to "brown hair",
                "Caoba" to "auburn hair",
                "Rubio" to "blonde hair",
                "Gris" to "gray hair",
                "Pelirrojo" to "red hair",
                "Plateado" to "silver hair",
                "Azul" to "blue hair",
                "Rosa" to "pink hair",
                "Verde" to "green hair",
            ),
            read = { it.hairColor },
            write = { a, v -> a.copy(hairColor = v) },
        ),
        Group(
            title = "Tono de piel",
            options = opts(
                "Muy clara" to "porcelain skin",
                "Clara" to "light skin",
                "Beige" to "beige skin",
                "Dorada" to "golden skin",
                "Oliva" to "olive skin",
                "Morena" to "tan skin",
                "Marrón" to "brown skin",
                "Oscura" to "deep skin",
                "Muy oscura" to "ebony skin",
            ),
            read = { it.skinTone },
            write = { a, v -> a.copy(skinTone = v) },
        ),
        Group(
            title = "Color de ojos",
            options = opts(
                "Marrones" to "brown eyes",
                "Azules" to "blue eyes",
                "Verdes" to "green eyes",
                "Grises" to "gray eyes",
                "Avellana" to "hazel eyes",
                "Ámbar" to "amber eyes",
            ),
            read = { it.eyeColor },
            write = { a, v -> a.copy(eyeColor = v) },
        ),
        Group(
            title = "Forma de ojos",
            options = opts(
                "Almendrados" to "almond eyes",
                "Redondos" to "round eyes",
                "Rasgados" to "narrow eyes",
                "Grandes" to "wide eyes",
                "Caídos" to "hooded eyes",
            ),
            read = { it.eyeShape },
            write = { a, v -> a.copy(eyeShape = v) },
        ),
        Group(
            title = "Cara",
            options = opts(
                "Redonda" to "round face",
                "Ovalada" to "oval face",
                "Cuadrada" to "square face",
                "Corazón" to "heart face",
                "Alargada" to "long face",
                "Diamante" to "diamond face",
            ),
            read = { it.faceShape },
            write = { a, v -> a.copy(faceShape = v) },
        ),
        Group(
            title = "Nariz",
            options = opts(
                "Recta" to "straight nose",
                "Pequeña" to "small nose",
                "Respingona" to "button nose",
                "Ancha" to "wide nose",
                "Puntiaguda" to "pointed nose",
            ),
            read = { it.noseStyle },
            write = { a, v -> a.copy(noseStyle = v) },
        ),
        Group(
            title = "Cejas",
            options = opts(
                "Naturales" to "natural brows",
                "Gruesas" to "thick brows",
                "Finas" to "thin brows",
                "Arqueadas" to "arched brows",
                "Anguladas" to "angled brows",
            ),
            read = { it.browStyle },
            write = { a, v -> a.copy(browStyle = v) },
        ),
        Group(
            title = "Vello facial",
            options = opts(
                "Barba de días" to "stubble",
                "Bigote" to "mustache",
                "Perilla" to "goatee",
                "Barba corta" to "short beard",
                "Barba cerrada" to "full beard",
            ),
            read = { it.facialHair },
            write = { a, v -> a.copy(facialHair = v) },
        ),
        Group(
            title = "Gafas",
            options = opts(
                "Redondas" to "round glasses",
                "Cuadradas" to "square glasses",
                "Rectangulares" to "rectangular glasses",
                "De sol" to "sunglasses",
            ),
            read = { it.effectiveGlasses },
            write = { a, v -> a.copy(glasses = v) },
        ),
        Group(
            title = "Pecas",
            options = opts(
                "Pocas" to "light freckles",
                // "many", no "heavy": el parser lee `many freckles` y con cualquier otro
                // adjetivo cae en `light`, así que la opción daba **las pocas pecas** de la
                // opción de al lado. El test lo comprueba por valor, no por "cambió algo".
                "Muchas" to "many freckles",
            ),
            read = { it.effectiveFreckles },
            write = { a, v -> a.copy(freckles = v) },
        ),
        Group(
            title = "Pendientes",
            options = opts(
                "Pequeños" to "studs earrings",
                "Aros" to "hoops earrings",
            ),
            read = { it.effectiveEarrings },
            write = { a, v -> a.copy(earrings = v) },
        ),
        Group(
            title = "Ropa",
            options = opts(
                "Cuello redondo" to "crew neck",
                "Cuello de pico" to "v-neck",
                "Camisa" to "collared shirt",
                "Sudadera" to "hoodie",
                "Cuello alto" to "turtleneck",
            ),
            read = { it.clothing },
            write = { a, v -> a.copy(clothing = v) },
        ),
        Group(
            title = "Color de ropa",
            // "top" y no "shirt": "collared shirt" es una prenda del grupo de arriba, y un
            // "white shirt" junto a ella se leería como dos camisas.
            options = opts(
                "Blanca" to "white top",
                "Gris oscuro" to "charcoal top",
                "Roja" to "red top",
                "Azul" to "blue top",
                "Verde" to "green top",
                "Mostaza" to "mustard top",
                "Morada" to "purple top",
            ),
            read = { it.clothingColor },
            write = { a, v -> a.copy(clothingColor = v) },
        ),
        Group(
            title = "Fondo",
            options = opts(
                "Coral" to "coral background",
                "Menta" to "mint background",
                "Cielo" to "sky background",
                "Lavanda" to "lavender background",
                "Arena" to "sand background",
                "Pizarra" to "slate background",
                "Rosa" to "rose background",
                "Turquesa" to "teal background",
            ),
            read = { it.background },
            write = { a, v -> a.copy(background = v) },
        ),
    )

    /** Todas las opciones, para los tests que las validan contra el parser. */
    val allOptions: List<Option> = groups.flatMap { it.options }

    /** El grupo de una opción de esta tabla, o `null` si no es de aquí. */
    fun groupOf(option: Option): Group? = groups.firstOrNull { option in it.options }

    /**
     * La opción cuyo término es [term], o `null`. Sirve para recuperar lo guardado: si una
     * versión futura quita una opción, el término viejo se ignora en vez de romper el perfil.
     * Los términos son únicos en toda la tabla (hay un test que lo exige).
     */
    fun optionFor(term: String): Option? = allOptions.firstOrNull { it.term == term }

    private val EYE_COLORS = setOf("brown", "blue", "green", "gray", "hazel", "amber")

    /**
     * El rostro que resulta de partir de [base] —el derivado del PeerID— y cambiar **sólo** los
     * grupos con algo elegido. Lo no elegido se queda como estaba: cambiar las gafas no toca el
     * pelo.
     *
     * Hasta el 6 oct 2026 el dibujo salía de `AttributeParser.parse(describe(...))` a secas, que
     * parte de los valores de fábrica: elegir sólo «Gafas» te cambiaba también el pelo, la piel y
     * los ojos por los estándar. Se hace aquí y no en el parser porque el parser tiene un gemelo
     * en Python que tiene que dibujar igual; esto es una capa encima, sólo de Nyx.
     *
     * El texto sigue pasando por el parser —y antes por el filtro RF-09, en quien llame— para
     * saber qué valor pide cada opción; de ahí se toma únicamente lo de los grupos elegidos.
     */
    fun compose(base: AvatarAttributes, selected: Collection<Option>): AvatarAttributes {
        if (selected.isEmpty()) return base
        val pedido = AttributeParser.parse(describe(selected))
        return groups.fold(base) { acc, g ->
            if (g.options.any { it in selected }) g.write(acc, g.read(pedido)) else acc
        }
    }

    /**
     * Compone, a partir de las opciones elegidas, el texto que lee el parser.
     *
     * Casi todo es unir términos con comas, salvo los **ojos**: el parser los lee de **un solo**
     * término (`<color> <forma> eyes`), así que «Azules» + «Rasgados» escritos por separado
     * (`blue eyes, narrow eyes`) daban ojos azules **de forma almendrada**: la forma se perdía en
     * silencio. Aquí se funden en `blue narrow eyes`. Lo cubre el test que combina las opciones
     * por parejas, que es el que encontró el fallo.
     */
    fun describe(selected: Collection<Option>): String {
        val (ojos, resto) = selected.map { it.term }.partition { it.endsWith(" eyes") }
        val ojosJuntos = if (ojos.size <= 1) {
            ojos
        } else {
            val palabras = ojos.map { it.removeSuffix(" eyes") }
                .sortedBy { if (it in EYE_COLORS) 0 else 1 } // color antes que forma
            listOf(palabras.joinToString(" ") + " eyes")
        }
        return (resto + ojosJuntos).joinToString(", ")
    }
}
