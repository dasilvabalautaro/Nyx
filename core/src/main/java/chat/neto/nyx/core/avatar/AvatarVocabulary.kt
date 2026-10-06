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
    )

    private fun opts(vararg pairs: Pair<String, String>) = pairs.map { Option(it.first, it.second) }

    val groups: List<Group> = listOf(
        Group(
            "Expresión",
            opts(
                "Sonriente" to "smiling",
                "Serena" to "calm",
                "Alegre" to "happy",
                "Segura" to "confident",
                "Seria" to "serious",
                "Amable" to "friendly",
            ),
        ) { it.expression },
        Group(
            "Peinado",
            opts(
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
        ) { it.hairStyle },
        Group(
            "Color de pelo",
            opts(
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
        ) { it.hairColor },
        Group(
            "Tono de piel",
            opts(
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
        ) { it.skinTone },
        Group(
            "Color de ojos",
            opts(
                "Marrones" to "brown eyes",
                "Azules" to "blue eyes",
                "Verdes" to "green eyes",
                "Grises" to "gray eyes",
                "Avellana" to "hazel eyes",
                "Ámbar" to "amber eyes",
            ),
        ) { it.eyeColor },
        Group(
            "Forma de ojos",
            opts(
                "Almendrados" to "almond eyes",
                "Redondos" to "round eyes",
                "Rasgados" to "narrow eyes",
                "Grandes" to "wide eyes",
                "Caídos" to "hooded eyes",
            ),
        ) { it.eyeShape },
        Group(
            "Cara",
            opts(
                "Redonda" to "round face",
                "Ovalada" to "oval face",
                "Cuadrada" to "square face",
                "Corazón" to "heart face",
                "Alargada" to "long face",
                "Diamante" to "diamond face",
            ),
        ) { it.faceShape },
        Group(
            "Nariz",
            opts(
                "Recta" to "straight nose",
                "Pequeña" to "small nose",
                "Respingona" to "button nose",
                "Ancha" to "wide nose",
                "Puntiaguda" to "pointed nose",
            ),
        ) { it.noseStyle },
        Group(
            "Cejas",
            opts(
                "Naturales" to "natural brows",
                "Gruesas" to "thick brows",
                "Finas" to "thin brows",
                "Arqueadas" to "arched brows",
                "Anguladas" to "angled brows",
            ),
        ) { it.browStyle },
        Group(
            "Vello facial",
            opts(
                "Barba de días" to "stubble",
                "Bigote" to "mustache",
                "Perilla" to "goatee",
                "Barba corta" to "short beard",
                "Barba cerrada" to "full beard",
            ),
        ) { it.facialHair },
        Group(
            "Gafas",
            opts(
                "Redondas" to "round glasses",
                "Cuadradas" to "square glasses",
                "Rectangulares" to "rectangular glasses",
                "De sol" to "sunglasses",
            ),
        ) { it.effectiveGlasses },
        Group(
            "Pecas",
            opts(
                "Pocas" to "light freckles",
                // "many", no "heavy": el parser lee `many freckles` y con cualquier otro
                // adjetivo cae en `light`, así que la opción daba **las pocas pecas** de la
                // opción de al lado. El test lo comprueba por valor, no por "cambió algo".
                "Muchas" to "many freckles",
            ),
        ) { it.effectiveFreckles },
        Group(
            "Pendientes",
            opts(
                "Pequeños" to "studs earrings",
                "Aros" to "hoops earrings",
            ),
        ) { it.effectiveEarrings },
        Group(
            "Ropa",
            opts(
                "Cuello redondo" to "crew neck",
                "Cuello de pico" to "v-neck",
                "Camisa" to "collared shirt",
                "Sudadera" to "hoodie",
                "Cuello alto" to "turtleneck",
            ),
        ) { it.clothing },
        Group(
            "Color de ropa",
            // "top" y no "shirt": "collared shirt" es una prenda del grupo de arriba, y un
            // "white shirt" junto a ella se leería como dos camisas.
            opts(
                "Blanca" to "white top",
                "Gris oscuro" to "charcoal top",
                "Roja" to "red top",
                "Azul" to "blue top",
                "Verde" to "green top",
                "Mostaza" to "mustard top",
                "Morada" to "purple top",
            ),
        ) { it.clothingColor },
        Group(
            "Fondo",
            opts(
                "Coral" to "coral background",
                "Menta" to "mint background",
                "Cielo" to "sky background",
                "Lavanda" to "lavender background",
                "Arena" to "sand background",
                "Pizarra" to "slate background",
                "Rosa" to "rose background",
                "Turquesa" to "teal background",
            ),
        ) { it.background },
    )

    /** Todas las opciones, para los tests que las validan contra el parser. */
    val allOptions: List<Option> = groups.flatMap { it.options }

    private val EYE_COLORS = setOf("brown", "blue", "green", "gray", "hazel", "amber")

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
