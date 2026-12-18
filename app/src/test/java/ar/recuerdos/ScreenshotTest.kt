package ar.recuerdos

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import ar.recuerdos.data.Base
import ar.recuerdos.data.Perfil
import ar.recuerdos.data.Registro
import com.github.takahirom.roborazzi.captureRoboImage
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Recorre la app real (sin emulador) y guarda capturas en app/screenshots/.
 * Ejecutar con: ./gradlew :app:recordRoborazziDebug
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h1100dp-xhdpi")
class ScreenshotTest {
    @get:Rule val compose = createEmptyComposeRule()

    private fun foto(nombre: String) = compose.onRoot().captureRoboImage("screenshots/$nombre.png")
    private fun tocar(texto: String, substring: Boolean = false): SemanticsNodeInteraction =
        compose.onNodeWithText(texto, substring = substring).performScrollTo().performClick().also { compose.waitForIdle() }

    private fun sembrar() = runBlocking {
        val dao = Base.get(ApplicationProvider.getApplicationContext()).dao()
        val elena = Perfil(id = "elena", nombre = "Elena", intereses = "Tango, jardinería, mate con amigas", apoyo = "Usa anteojos; prefiere letra grande", nivel = 2)
        dao.guardar(elena)
        dao.guardar(Perfil(nombre = "Julián", intereses = "Fútbol, trenes", nivel = 1))
        dao.guardar(Perfil(nombre = "Rosa", intereses = "Costura, radio", nivel = 3))
        dao.guardar(Registro(perfil = "elena", actividad = "La valija de los recuerdos", estado = "Realizada por participante",
            nota = "Objeto: Radio. Escuchaba radionovelas con su mamá", fecha = 1765900000000))
        dao.guardar(Registro(perfil = "elena", actividad = "Mandalas y obsequios", estado = "Con autonomía",
            nota = "Disfrutó elegir los colores y lo regaló a su nieta", fecha = 1765990000000))
    }

    @Test fun recorrido() {
        sembrar()
        ActivityScenario.launch(MainActivity::class.java).use {
            compose.waitForIdle()
            foto("01_inicio")

            tocar("Elena")
            foto("02_talleres")

            tocar("La valija de los recuerdos")
            tocar("▸ Ver guía para coordinar")
            foto("03_taller_detalle")
            tocar("Comenzar")
            foto("04_valija_objeto")
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()

            tocar("Palabras que nos unen")
            tocar("Comenzar")
            foto("05_quiz_palabras")
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()

            tocar("Desafíos para la mente")
            tocar("Comenzar")
            foto("06_desafios_menu")
            for ((juego, archivo) in listOf("Memotest" to "07_memotest", "Sopa de letras" to "08_sopa",
                "Rompecabezas" to "09_rompecabezas", "Laberinto" to "10_laberinto")) {
                tocar(juego)
                foto(archivo)
                compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()
            }
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()

            tocar("Mandalas y obsequios")
            tocar("Comenzar")
            foto("11_mandala")
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()

            // Área de coordinación: crear PIN 1234 y entrar
            tocar("Coordinación")
            foto("12_pin")
            repeat(2) {
                "1234".forEach { d -> compose.onNodeWithText(d.toString()).performClick() }
                compose.waitForIdle()
                compose.onNodeWithText(if (it == 0) "Seguir" else "Entrar").performClick()
                compose.waitForIdle()
            }
            Thread.sleep(500); compose.waitForIdle()
            foto("13_coordinacion")
            compose.onAllNodesWithText("Historial")[0].performClick(); compose.waitForIdle()
            foto("14_historial")
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()
            tocar("Letra y lectura")
            tocar("Alto contraste")
            tocar("Muy grande")
            foto("15_ajustes_contraste")
            compose.onNodeWithText("Volver").performClick(); compose.waitForIdle()
            foto("16_coordinacion_contraste")
        }
    }
}
