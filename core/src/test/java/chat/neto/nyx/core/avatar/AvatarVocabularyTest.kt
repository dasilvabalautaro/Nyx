package chat.neto.nyx.core.avatar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * La garantía que sostiene el editor de rostro: **todo lo que se le ofrece al usuario funciona**,
 * sola y combinada con cualquier otra cosa.
 *
 * Una opción que el parser ignore es peor que no ofrecerla — se toca, no pasa nada, y la
 * conclusión razonable es que la función está rota. Como el parser sólo entiende inglés, exige
 * contexto (`brown` suelto no vale) y lee algunos rasgos de un solo término, es fácil escribir
 * una entrada mal y no enterarse: el fallo es **silencioso**. Por eso se recorre la tabla entera.
 */
class AvatarVocabularyTest {

    private val defaults = AvatarAttributes()
    private val parse = AttributeParser::parse

    /**
     * Los términos que **coinciden con el valor de fábrica**: parsearlos no cambia nada porque el
     * atributo ya valía eso. Van declarados uno a uno para que "no cambia nada" quede distinguido
     * de "el parser no lo entendió", que es justo la confusión que este archivo existe para
     * evitar. La primera versión de esta lista estaba adivinada y le faltaban cuatro.
     */
    private val coincidenConElDefecto = setOf(
        "calm", "oval face", "light skin", "short hair", "brown hair", "brown eyes",
        "almond eyes", "sky background", "crew neck", "straight nose", "natural brows",
        "blue top",
    )

    private fun grupoDe(o: AvatarVocabulary.Option) = AvatarVocabulary.groups.first { o in it.options }

    // --- Cada opción, sola ----------------------------------------------------------------

    @Test
    fun `cada opcion fija su atributo, o coincide con el de fabrica`() {
        AvatarVocabulary.groups.forEach { g ->
            g.options.forEach { o ->
                val leido = g.read(parse(o.term))
                if (o.term in coincidenConElDefecto) {
                    assertEquals("«${o.label}» → '${o.term}' debería ser el de fábrica", g.read(defaults), leido)
                } else {
                    assertTrue(
                        "el parser ignora «${o.label}» → '${o.term}' en «${g.title}»",
                        leido != g.read(defaults),
                    )
                }
            }
        }
    }

    /** Y los excluidos lo están por la razón correcta: no son una puerta trasera para términos rotos. */
    @Test
    fun `los excluidos existen y no cambian nada`() {
        val terminos = AvatarVocabulary.allOptions.map { it.term }.toSet()
        coincidenConElDefecto.forEach { t ->
            assertTrue("'$t' está en las exclusiones pero no es una opción", t in terminos)
            assertEquals("'$t' está en las exclusiones pero sí cambia algo", defaults, parse(t))
        }
    }

    /**
     * Cada opción toca **sólo** su atributo. Si «Rizado» pusiera además gafas, los demás tests
     * pasarían; este no.
     */
    @Test
    fun `cada opcion toca solo el atributo de su grupo`() {
        AvatarVocabulary.allOptions.forEach { o ->
            val propio = grupoDe(o)
            val a = parse(o.term)
            AvatarVocabulary.groups.filter { it !== propio }.forEach { otro ->
                assertEquals(
                    "«${o.label}» ('${o.term}') cambia también «${otro.title}»",
                    otro.read(defaults),
                    otro.read(a),
                )
            }
        }
    }

    /**
     * Dentro de un grupo, cada opción da un valor distinto. Es el hueco por el que se coló
     * "Muchas pecas" → `heavy freckles`: el parser sólo entiende `many freckles` y devolvía el
     * valor de la opción de al lado, en silencio.
     */
    @Test
    fun `dentro de un grupo cada opcion da un valor distinto`() {
        AvatarVocabulary.groups.forEach { g ->
            val valores = g.options.map { g.read(parse(it.term)) }
            assertEquals("en «${g.title}» hay opciones que dibujan lo mismo: $valores", valores.size, valores.distinct().size)
        }
    }

    @Test
    fun `las etiquetas producen el rasgo que prometen`() {
        assertEquals("curly", parse("curly hair").hairStyle)
        assertEquals("pink", parse("pink hair").hairColor)
        assertEquals("deep", parse("deep skin").skinTone)
        assertEquals("short beard", parse("short beard").facialHair)
        assertEquals("goatee", parse("goatee").facialHair)
        assertEquals("round", parse("round glasses").effectiveGlasses)
        assertEquals("hoodie", parse("hoodie").clothing)
        assertEquals("mustard", parse("mustard top").clothingColor)
        assertEquals("button", parse("button nose").noseStyle)
        assertEquals("angled", parse("angled brows").browStyle)
        assertEquals("mint", parse("mint background").background)
    }

    // --- Combinadas -----------------------------------------------------------------------

    /**
     * Cualquier pareja de opciones de grupos distintos dibuja **las dos**. Es el test que
     * encontró que «Azules» + «Rasgados» perdía la forma de los ojos: el parser lee los ojos de
     * un solo término y `describe` tiene que fundirlos.
     */
    @Test
    fun `cualquier pareja de rasgos se dibuja entera`() {
        val fallos = mutableListOf<String>()
        val grupos = AvatarVocabulary.groups
        for (i in grupos.indices) for (j in grupos.indices) {
            if (i == j) continue
            for (a in grupos[i].options) for (b in grupos[j].options) {
                val juntos = parse(AvatarVocabulary.describe(listOf(a, b)))
                if (grupos[i].read(juntos) != grupos[i].read(parse(a.term)) ||
                    grupos[j].read(juntos) != grupos[j].read(parse(b.term))
                ) {
                    fallos += "«${a.label}» + «${b.label}» → '${AvatarVocabulary.describe(listOf(a, b))}'"
                }
            }
        }
        assertTrue("combinaciones que pierden un rasgo (${fallos.size}): ${fallos.take(10)}", fallos.isEmpty())
    }

    /** Y un rostro con un rasgo de **cada** grupo, en varias combinaciones, los tiene todos. */
    @Test
    fun `un rasgo de cada grupo a la vez se dibujan todos`() {
        val grupos = AvatarVocabulary.groups
        val maxOpciones = grupos.maxOf { it.options.size }
        for (desplazamiento in 0 until maxOpciones) {
            val eleccion = grupos.map { it.options[desplazamiento % it.options.size] }
            val a = parse(AvatarVocabulary.describe(eleccion))
            grupos.zip(eleccion).forEach { (g, o) ->
                assertEquals(
                    "con todo elegido, «${g.title}» no sale «${o.label}»",
                    g.read(parse(o.term)),
                    g.read(a),
                )
            }
        }
    }

    // --- describe -------------------------------------------------------------------------

    @Test
    fun `describe une los terminos con comas`() {
        val rizado = AvatarVocabulary.Option("Rizado", "curly hair")
        val gafas = AvatarVocabulary.Option("Redondas", "round glasses")
        assertEquals("curly hair, round glasses", AvatarVocabulary.describe(listOf(rizado, gafas)))
        assertEquals("", AvatarVocabulary.describe(emptyList()))
    }

    /** Color antes que forma, se elijan en el orden que se elijan: es el orden que lee el parser. */
    @Test
    fun `describe funde los ojos con el color delante`() {
        val azules = AvatarVocabulary.Option("Azules", "blue eyes")
        val rasgados = AvatarVocabulary.Option("Rasgados", "narrow eyes")
        assertEquals("blue narrow eyes", AvatarVocabulary.describe(listOf(rasgados, azules)))
        val a = parse(AvatarVocabulary.describe(listOf(rasgados, azules)))
        assertEquals("blue", a.eyeColor)
        assertEquals("narrow", a.eyeShape)
    }

    // --- compose: lo no elegido se queda como en el rostro propio --------------------------

    /** Rostros derivados de varios PeerID: bases distintas entre sí y de los valores de fábrica. */
    private val bases = listOf(
        "12D3KooWAyAVyXAdPnj4NScf2PU4iV45j1skg1B2u9gswUpfziY3",
        "12D3KooWBCxhFMH5HjSWArXNXkhbWkD2JXkv1U1L4pVGgJWGYBpk",
        "12D3KooWprueba-uno",
        "12D3KooWprueba-dos",
    ).map { AvatarIdentity.attributesFor(it) }

    @Test
    fun `sin nada elegido el rostro es el propio`() {
        bases.forEach { assertEquals(it, AvatarVocabulary.compose(it, emptyList())) }
    }

    /** Cada grupo escribe lo que luego lee, y no toca ningún otro grupo. */
    @Test
    fun `cada grupo escribe y lee su atributo sin tocar los demas`() {
        bases.forEach { base ->
            AvatarVocabulary.groups.forEach { g ->
                g.options.forEach { o ->
                    val v = g.read(parse(o.term))
                    val escrito = g.write(base, v)
                    assertEquals("«${g.title}» no lee lo que escribe ($v)", v, g.read(escrito))
                    AvatarVocabulary.groups.filter { it !== g }.forEach { otro ->
                        assertEquals("escribir «${g.title}» cambia «${otro.title}»", otro.read(base), otro.read(escrito))
                    }
                }
            }
        }
    }

    /**
     * El caso por el que existe [AvatarVocabulary.compose]: elegir sólo «Gafas» no puede cambiar
     * el pelo. Antes el dibujo partía de los valores de fábrica y sí lo cambiaba.
     */
    @Test
    fun `elegir una opcion cambia solo su grupo y el resto queda como el propio`() {
        bases.forEach { base ->
            AvatarVocabulary.groups.forEach { g ->
                g.options.forEach { o ->
                    val r = AvatarVocabulary.compose(base, listOf(o))
                    assertEquals("«${o.label}» no se aplica", g.read(parse(o.term)), g.read(r))
                    AvatarVocabulary.groups.filter { it !== g }.forEach { otro ->
                        assertEquals(
                            "elegir «${o.label}» cambia «${otro.title}» del rostro propio",
                            otro.read(base),
                            otro.read(r),
                        )
                    }
                }
            }
        }
    }

    @Test
    fun `sobre el rostro propio cualquier pareja se aplica entera`() {
        val base = bases.first()
        val grupos = AvatarVocabulary.groups
        val fallos = mutableListOf<String>()
        for (i in grupos.indices) for (j in grupos.indices) {
            if (i == j) continue
            for (a in grupos[i].options) for (b in grupos[j].options) {
                val r = AvatarVocabulary.compose(base, listOf(a, b))
                if (grupos[i].read(r) != grupos[i].read(parse(a.term)) ||
                    grupos[j].read(r) != grupos[j].read(parse(b.term))
                ) fallos += "«${a.label}» + «${b.label}»"
            }
        }
        assertTrue("parejas que pierden un rasgo sobre el rostro propio: ${fallos.take(10)}", fallos.isEmpty())
    }

    // --- Forma de la tabla ----------------------------------------------------------------

    /**
     * Títulos únicos (la interfaz guarda la elección por grupo con el título como clave), ningún
     * grupo vacío y ninguna etiqueta repetida dentro de un grupo.
     */
    @Test
    fun `los grupos estan bien formados`() {
        val titulos = AvatarVocabulary.groups.map { it.title }
        assertEquals("títulos de grupo repetidos", titulos.size, titulos.distinct().size)
        AvatarVocabulary.groups.forEach { g ->
            assertTrue("grupo vacío: ${g.title}", g.options.isNotEmpty())
            assertEquals("etiquetas repetidas en ${g.title}", g.options.size, g.options.map { it.label }.distinct().size)
        }
    }

    /**
     * Lo elegido se guarda como términos y se recupera con [AvatarVocabulary.optionFor], así que
     * un término no puede repetirse en dos grupos: al volver a la pantalla se marcaría el grupo
     * equivocado.
     */
    @Test
    fun `los terminos son unicos y se recuperan con su grupo`() {
        val terminos = AvatarVocabulary.allOptions.map { it.term }
        assertEquals("términos repetidos en la tabla", terminos.size, terminos.distinct().size)
        AvatarVocabulary.groups.forEach { g ->
            g.options.forEach { o ->
                assertEquals(o, AvatarVocabulary.optionFor(o.term))
                assertEquals(g.title, AvatarVocabulary.groupOf(o)?.title)
            }
        }
        assertEquals(null, AvatarVocabulary.optionFor("un término que ya no existe"))
    }

    /** Lo que se compone tiene que pasar el filtro de sólo adultos: si no, «Dibujar» fallaría. */
    @Test
    fun `todo lo que se puede elegir pasa el filtro RF-09`() {
        val todo = AvatarVocabulary.describe(AvatarVocabulary.groups.map { it.options.last() })
        assertTrue(AvatarPrompt.validate(todo) is AvatarPrompt.Result.Valid)
        AvatarVocabulary.allOptions.forEach { o ->
            assertTrue("«${o.label}» no pasa RF-09", AvatarPrompt.validate(o.term) is AvatarPrompt.Result.Valid)
        }
    }
}
