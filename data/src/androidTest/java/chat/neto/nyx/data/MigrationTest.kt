package chat.neto.nyx.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Migración de verdad, sobre SQLite real: crea una base en v4 con datos dentro, la migra y
 * comprueba que los datos siguen ahí y que las tablas nuevas funcionan.
 *
 * Complementa a `MigrationSqlTest` (JVM), que compara el SQL con el esquema exportado sin
 * ejecutarlo. Este ejecuta; aquel corre en cada `testDebugUnitTest` sin dispositivo.
 *
 * **No es destructivo para la app del autor.** El aviso de `CLAUDE.md` sobre tests
 * instrumentados se refiere a `:app:connectedDebugAndroidTest`, que desinstala
 * `chat.neto.nyx` y con ello borra la identidad Ed25519. Este vive en `:data`, se instala
 * como `chat.neto.nyx.data.test` y solo se desinstala a sí mismo:
 *
 *     ./gradlew :data:connectedDebugAndroidTest
 */
@RunWith(AndroidJUnit4::class)
class MigrationTest {

    private companion object {
        const val TEST_DB = "migration-test.db"
    }

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        NyxDatabase::class.java,
    )

    /**
     * El escenario que motiva escribir esta migración: un móvil de desarrollo con la base en
     * v4 (builds de la Fase 1) que instala la primera build con v5. Sus contactos y mensajes
     * tienen que sobrevivir — si no, habría que desinstalar, y desinstalar borra la identidad.
     */
    @Test
    fun migrate4To5_conservaContactosYMensajes() {
        helper.createDatabase(TEST_DB, 4).use { db ->
            db.execSQL(
                "INSERT INTO contacts (id, displayName, peerId, publicKey, sharedSecret, verified) " +
                    "VALUES ('12D3KooWpeer', 'Jimena', '12D3KooWpeer', X'01', X'02', 1)",
            )
            // `ciphertext`, no `content`: los mensajes se guardan cifrados en reposo.
            db.execSQL(
                "INSERT INTO messages (id, conversationId, senderId, ciphertext, timestamp, status) " +
                    "VALUES ('m1', '12D3KooWpeer', 'yo', X'deadbeef', 1000, 'SENT')",
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 5, true, MIGRATION_4_5)

        db.query("SELECT displayName, verified FROM contacts WHERE id = '12D3KooWpeer'").use { c ->
            assertTrue("se perdió el contacto al migrar", c.moveToFirst())
            assertEquals("Jimena", c.getString(0))
            assertEquals(1, c.getInt(1))
        }
        db.query("SELECT hex(ciphertext) FROM messages WHERE id = 'm1'").use { c ->
            assertTrue("se perdió el mensaje al migrar", c.moveToFirst())
            assertEquals("DEADBEEF", c.getString(0))
        }
    }

    /** Las tablas nuevas existen y aceptan escritura tras migrar (no solo tras crear en v5). */
    @Test
    fun migrate4To5_dejaLasTablasNuevasUsables() {
        helper.createDatabase(TEST_DB, 4).close()
        val db = helper.runMigrationsAndValidate(TEST_DB, 5, true, MIGRATION_4_5)

        db.execSQL(
            "INSERT INTO likes (peerId, sentAt, receivedAt, matchedAt, source) " +
                "VALUES ('p1', 10, 20, 20, 'BOARD')",
        )
        db.execSQL("INSERT INTO blocked_peers (peerId, blockedAt, reason) VALUES ('p2', 30, NULL)")

        db.query("SELECT matchedAt FROM likes WHERE peerId = 'p1'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(20, c.getLong(0))
        }
        db.query("SELECT COUNT(*) FROM blocked_peers WHERE peerId = 'p2'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
    }

    /**
     * v5→v6 recrea `contacts` sin `sharedSecret`: los contactos (con su verificación) y los
     * mensajes tienen que sobrevivir, la columna tiene que desaparecer, y las tablas propias de
     * Nyx (`likes`, `blocked_peers`) no se tocan. Esto último es lo que Krypta no podía probar
     * por nosotros: su v5→v6 no las tiene.
     */
    @Test
    fun migrate5To6_quitaElSecretoYConservaLoDemas() {
        helper.createDatabase(TEST_DB, 5).use { db ->
            db.execSQL(
                "INSERT INTO contacts (id, displayName, peerId, publicKey, sharedSecret, verified) " +
                    "VALUES ('12D3KooWpeer', 'Jimena', '12D3KooWpeer', X'01', X'02', 1)",
            )
            db.execSQL(
                "INSERT INTO messages (id, conversationId, senderId, ciphertext, timestamp, status) " +
                    "VALUES ('m1', '12D3KooWpeer', 'yo', X'deadbeef', 1000, 'SENT')",
            )
            db.execSQL(
                "INSERT INTO likes (peerId, sentAt, receivedAt, matchedAt, source) " +
                    "VALUES ('12D3KooWpeer', 10, 20, 20, 'BOARD')",
            )
            db.execSQL("INSERT INTO blocked_peers (peerId, blockedAt, reason) VALUES ('p2', 30, NULL)")
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 6, true, MIGRATION_5_6)

        db.query("SELECT displayName, verified FROM contacts WHERE id = '12D3KooWpeer'").use { c ->
            assertTrue("se perdió el contacto al migrar", c.moveToFirst())
            assertEquals("Jimena", c.getString(0))
            assertEquals(1, c.getInt(1))
        }
        db.query("PRAGMA table_info(contacts)").use { c ->
            val cols = buildList { while (c.moveToNext()) add(c.getString(1)) }
            assertTrue("sharedSecret sigue en contacts: $cols", "sharedSecret" !in cols)
        }
        db.query("SELECT hex(ciphertext) FROM messages WHERE id = 'm1'").use { c ->
            assertTrue("se perdió el mensaje al migrar", c.moveToFirst())
            assertEquals("DEADBEEF", c.getString(0))
        }
        db.query("SELECT matchedAt FROM likes WHERE peerId = '12D3KooWpeer'").use { c ->
            assertTrue("se perdió el match al migrar", c.moveToFirst())
            assertEquals(20, c.getLong(0))
        }
        db.query("SELECT COUNT(*) FROM blocked_peers WHERE peerId = 'p2'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("se perdió el bloqueo al migrar", 1, c.getInt(0))
        }
    }

    /**
     * v6→v7 añade las tablas del ratchet. Es aditiva, así que lo que hay que comprobar es
     * justo eso: que **no toca nada** de lo del usuario y que las tablas quedan usables (una
     * sesión y una huella se escriben y se leen). `runMigrationsAndValidate` ya compara el
     * esquema resultante con el exportado, que es donde se cazan las diferencias de SQL.
     */
    @Test
    fun migracion6a7AnadeElRatchetSinTocarLosDatos() {
        helper.createDatabase(TEST_DB, 6).use { db ->
            db.execSQL(
                "INSERT INTO contacts (id, displayName, peerId, publicKey, verified) " +
                    "VALUES ('12D3KooWX', 'Ana', '12D3KooWX', X'00', 1)",
            )
            db.execSQL(
                "INSERT INTO messages (id, conversationId, senderId, ciphertext, timestamp, status) " +
                    "VALUES ('m1', '12D3KooWX', 'self', X'0A0B', 123, 'SENT')",
            )
            // Propio de Nyx: las tablas del tablón tampoco se tocan.
            db.execSQL(
                "INSERT INTO likes (peerId, sentAt, receivedAt, matchedAt, source) " +
                    "VALUES ('12D3KooWX', 10, 20, 20, 'BOARD')",
            )
            db.execSQL("INSERT INTO blocked_peers (peerId, blockedAt, reason) VALUES ('p2', 30, NULL)")
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 7, true, MIGRATION_6_7)

        db.query("SELECT displayName FROM contacts WHERE id = '12D3KooWX'").use { c ->
            assertTrue("el contacto sigue ahí", c.moveToFirst())
            assertEquals("Ana", c.getString(0))
        }
        db.query("SELECT COUNT(*) FROM messages").use { c ->
            c.moveToFirst()
            assertEquals("los mensajes no se tocan", 1, c.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM likes").use { c ->
            c.moveToFirst()
            assertEquals("el match no se toca", 1, c.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM blocked_peers").use { c ->
            c.moveToFirst()
            assertEquals("el bloqueo no se toca", 1, c.getInt(0))
        }

        db.execSQL(
            "INSERT INTO ratchet_sessions (conversationId, state, updatedAt) " +
                "VALUES ('12D3KooWX', X'0102', 1)",
        )
        db.execSQL(
            "INSERT INTO ratchet_seen (conversationId, digest, seenAt) " +
                "VALUES ('12D3KooWX', 'abcd', 1)",
        )
        db.query("SELECT COUNT(*) FROM ratchet_sessions").use { c ->
            c.moveToFirst()
            assertEquals(1, c.getInt(0))
        }
        db.query("SELECT COUNT(*) FROM ratchet_seen WHERE digest = 'abcd'").use { c ->
            c.moveToFirst()
            assertEquals(1, c.getInt(0))
        }
    }

    /**
     * v7→v8: el historial deja de guardarse cifrado con la clave estática. Lo que hay que
     * comprobar es que **el dato no se mueve**: `ciphertext` pasa a llamarse `payload` con los
     * mismos bytes, y las filas viejas quedan marcadas `encrypted = 1` para que se sigan
     * leyendo (y se conviertan luego en segundo plano). El historial no tiene copia de
     * seguridad de ninguna clase, así que esta es la migración que menos margen tiene.
     */
    @Test
    fun migracion7a8RenombraSinPerderElContenido() {
        helper.createDatabase(TEST_DB, 7).use { db ->
            db.execSQL(
                "INSERT INTO messages (id, conversationId, senderId, ciphertext, timestamp, status) " +
                    "VALUES ('m1', '12D3KooWX', 'self', X'DEADBEEF', 123, 'SENT')",
            )
            db.execSQL(
                "INSERT INTO messages (id, conversationId, senderId, ciphertext, timestamp, status) " +
                    "VALUES ('m2', '12D3KooWX', '12D3KooWX', X'C0FFEE', 124, 'DELIVERED')",
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 8, true, MIGRATION_7_8)

        db.query("SELECT id, payload, encrypted, status FROM messages ORDER BY timestamp").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("m1", c.getString(0))
            assertEquals(
                "los bytes tienen que ser exactamente los mismos",
                listOf(0xDE, 0xAD, 0xBE, 0xEF).map { it.toByte() },
                c.getBlob(1).toList(),
            )
            assertEquals("una fila vieja sigue siendo ciphertext", 1, c.getInt(2))
            assertEquals("SENT", c.getString(3))
            assertTrue(c.moveToNext())
            assertEquals("m2", c.getString(0))
            assertEquals(1, c.getInt(2))
        }
    }

    /**
     * v8→v9 añade el anuncio de capacidad por contacto. Aditiva: lo que hay que ver es que los
     * contactos siguen ahí y que las dos columnas arrancan en 0 = «no se sabe / nunca».
     */
    @Test
    fun migracion8a9AnadeLasVersionesDeProtocolo() {
        helper.createDatabase(TEST_DB, 8).use { db ->
            db.execSQL(
                "INSERT INTO contacts (id, displayName, peerId, publicKey, verified) " +
                    "VALUES ('12D3KooWX', 'Ana', '12D3KooWX', X'00', 1)",
            )
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 9, true, MIGRATION_8_9)

        db.query("SELECT displayName, verified, peerProtocol, announcedProtocol FROM contacts").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Ana", c.getString(0))
            assertEquals("la verificación no se toca", 1, c.getInt(1))
            assertEquals("un contacto de antes no ha anunciado nada", 0, c.getInt(2))
            assertEquals("ni le hemos anunciado nada", 0, c.getInt(3))
        }
    }


    // Nota sobre lo que NO se puede probar aquí: no hay test de la cadena v2→v5. `createDatabase`
    // necesita el esquema exportado de la versión de partida, y `exportSchema` se activó en su
    // día ya en la v4, así que el histórico commiteado empieza en `4.json` — no existen 2.json ni
    // 3.json contra los que construir la base antigua. MIGRATION_2_3 y MIGRATION_3_4 se quedan
    // sin cobertura por ese motivo, no por olvido; a partir de la v4 (esta migración incluida)
    // sí la hay, y la habrá para todas las siguientes.

    /**
     * v9→v10 añade `pinned` a las huellas del ratchet. Aditiva: las que ya había siguen ahí y
     * arrancan en 0, o sea que siguen la poda de siempre.
     */
    @Test
    fun migracion9a10MarcaLasHuellasDeLaEpocaCero() {
        helper.createDatabase(TEST_DB, 9).use { db ->
            db.execSQL("INSERT INTO ratchet_seen (conversationId, digest, seenAt) VALUES ('c', 'd1', 5)")
        }

        val db = helper.runMigrationsAndValidate(TEST_DB, 10, true, MIGRATION_9_10)

        db.query("SELECT digest, seenAt, pinned FROM ratchet_seen").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("d1", c.getString(0))
            assertEquals(5, c.getLong(1))
            assertEquals("una huella de antes no se sabe de qué época era", 0, c.getInt(2))
        }
    }
}
