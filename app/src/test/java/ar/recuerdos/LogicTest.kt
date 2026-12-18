package ar.recuerdos

import ar.recuerdos.data.Catalog
import ar.recuerdos.data.Perfil
import ar.recuerdos.data.Registro
import ar.recuerdos.data.notaLegible
import ar.recuerdos.data.parseCopia
import ar.recuerdos.data.seleccionar
import ar.recuerdos.data.toJson
import ar.recuerdos.data.workshops
import ar.recuerdos.logic.Dir
import ar.recuerdos.logic.isSolved
import ar.recuerdos.logic.maze
import ar.recuerdos.logic.memoryDeck
import ar.recuerdos.logic.puzzleOrder
import ar.recuerdos.logic.wordBoard
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File
import kotlin.random.Random

class LogicTest {
    private val catalog by lazy { Catalog.parse(File("src/main/assets/catalogo.json").readText()) }

    @Test fun laberintoConectaTodasLasCeldas() {
        for (seed in 0..30) {
            val m = maze(7, Random(seed))
            assertEquals(7 * 7 - 1, m.passages.size) // árbol: n-1 pasajes
            val vistos = mutableSetOf(0)
            val cola = ArrayDeque(listOf(0))
            while (cola.isNotEmpty()) {
                val c = cola.removeFirst()
                for (d in Dir.entries) m.move(c, d)?.takeIf { vistos.add(it) }?.let(cola::addLast)
            }
            assertTrue(m.goal in vistos)
            assertEquals(49, vistos.size)
        }
    }

    @Test fun laberintoNoAtraviesaBordes() {
        val m = maze(4, Random(1))
        assertEquals(null, m.move(0, Dir.UP))
        assertEquals(null, m.move(0, Dir.LEFT))
        assertEquals(null, m.move(3, Dir.RIGHT))
    }

    @Test fun memotestTieneParejas() {
        for (nivel in 1..3) {
            val mazo = memoryDeck(nivel, 30, Random(nivel))
            assertEquals((2 + nivel * 2) * 2, mazo.size)
            assertTrue(mazo.groupingBy { it }.eachCount().values.all { it == 2 })
        }
        assertEquals(6, memoryDeck(3, 3).size) // nunca pide más objetos de los que hay
    }

    @Test fun rompecabezasNuncaEmpiezaResuelto() {
        for (seed in 0..200) assertFalse(isSolved(puzzleOrder(2, Random(seed))))
    }

    @Test fun sopaContieneCadaPalabraEnSuFila() {
        for (nivel in 1..3) for (seed in 0..20) {
            val b = wordBoard(nivel, Random(seed))
            assertEquals(nivel + 2, b.targets.size)
            for ((palabra, celdas) in b.targets) {
                assertEquals(palabra, celdas.sorted().map { b.letters[it] }.joinToString(""))
                assertEquals(1, celdas.map { it / b.size }.toSet().size)
                assertEquals(palabra, b.match(celdas))
            }
            assertTrue(b.letters.all { it in 'A'..'Z' })
        }
    }

    @Test fun catalogoValido() {
        assertEquals(30, catalog.objects.size)
        catalog.objects.forEach { assertTrue(File("src/main/assets/" + it.image).exists()) }
        (catalog.language + catalog.logic + catalog.stories.flatMap { it.questions }).forEach { q ->
            assertTrue("${q.text}: respuesta fuera de rango", q.answer in q.options.indices)
            assertTrue(q.level in 1..3)
        }
        assertEquals(7, workshops.size)
    }

    @Test fun seleccionPriorizaElNivel() {
        val qs = seleccionar(catalog.logic, 2, 8, Random(3))
        assertEquals(8, qs.size)
        assertTrue(qs.all { it.level == 2 })
        assertEquals(qs.size, qs.toSet().size)
    }

    @Test fun copiaIdaYVuelta() {
        val p = Perfil(nombre = "Ana", intereses = "tango", nivel = 2)
        val r = Registro(perfil = p.id, actividad = "Mandalas", estado = "Con autonomía", nota = "linda")
        val huerfano = Registro(perfil = "no-existe", actividad = "x", estado = "y")
        val json = JSONObject().put("version", 1)
            .put("perfiles", JSONArray().put(p.toJson()))
            .put("registros", JSONArray().put(r.toJson()).put(huerfano.toJson()))
        val (ps, rs) = parseCopia(json.toString())
        assertEquals(listOf(p), ps)
        assertEquals(listOf(r), rs) // el registro huérfano se descarta
    }

    @Test fun copiaInvalidaDaMensajeClaro() {
        for (texto in listOf("hola", """{"version":2,"perfiles":[],"registros":[]}""")) {
            try { parseCopia(texto); fail() } catch (e: IllegalArgumentException) { assertNotNull(e.message) }
        }
    }

    @Test fun notasDeMandalaSeMuestranLegibles() {
        assertEquals("Disfrutó mucho", notaLegible("Disfrutó mucho"))
        assertFalse(notaLegible("""MANDALA:3:{"c":1}""").contains("{"))
    }
}
