package ar.recuerdos.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ar.recuerdos.ui.components.AssetImage
import ar.recuerdos.ui.components.BotonEscuchar
import ar.recuerdos.ui.components.BotonGrande
import ar.recuerdos.ui.components.Tarjeta
import ar.recuerdos.ui.theme.EstiloManuscrito
import ar.recuerdos.ui.theme.LocalAltoContraste
import ar.recuerdos.ui.theme.tonos
import kotlinx.coroutines.launch

const val LEMA = "Porque aprender y crear no tiene edad"

/** Fondo cálido en degradé (plano en alto contraste). */
@Composable
fun Modifier.fondoCalido(): Modifier =
    if (LocalAltoContraste.current) background(MaterialTheme.colorScheme.background)
    else background(Brush.verticalGradient(listOf(tonos[4].fondo, MaterialTheme.colorScheme.background, tonos[0].fondo)))

private data class Pagina(val lectura: String, val contenido: @Composable () -> Unit)

/**
 * Se muestra la primera vez (y desde "¿Qué es esta app?"): cuenta para quién es,
 * qué le pasa a esa persona y qué encuentra acá, antes de pedirle que haga nada.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BienvenidaScreen(onTerminar: () -> Unit) {
    val paginas = listOf(
        Pagina(
            "$LEMA. Entre recuerdos y creaciones es un taller para personas mayores: " +
                "un espacio para compartir, aprender, crear y disfrutar.",
        ) {
            AssetImage("ui/abuelos.webp", "Ilustración de una pareja de abuelos sonriendo",
                Modifier.fillMaxWidth().height(240.dp))
            Text(LEMA, style = EstiloManuscrito.copy(fontSize = EstiloManuscrito.fontSize * 1.25f),
                color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text("Entre recuerdos y creaciones", style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text("Un taller para personas mayores: un espacio para compartir, aprender, crear y disfrutar.",
                style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        },
        Pagina(
            "A veces los días se vuelven todos iguales, la memoria se siente más frágil, o falta con quién conversar. " +
                "Acá encontrás tres cosas: una mente activa, recuerdos que se comparten, y el gusto de crear.",
        ) {
            Text("¿Para qué sirve?", style = MaterialTheme.typography.headlineMedium)
            Text(
                "A veces los días se vuelven todos iguales, la memoria se siente más frágil o falta con quién conversar.",
                style = MaterialTheme.typography.titleMedium,
            )
            Text("Acá encontrás:", style = MaterialTheme.typography.bodyLarge)
            Beneficio("ui/eje1.webp", tonos[1], "Una mente activa",
                "Juegos de memoria, palabras y lógica, a tu ritmo y sin puntajes.")
            Beneficio("objects/19.jpg", tonos[0], "Recuerdos que se comparten",
                "Objetos, fotos y relatos que abren la conversación y acercan al grupo.")
            Beneficio("ui/eje3.webp", tonos[5], "El gusto de crear",
                "Manualidades, mandalas y un libro propio para sentirse protagonista.")
        },
        Pagina(
            "¿Cómo se usa? Cada participante toca su nombre y elige un taller. Quien coordina crea los perfiles, " +
                "guía los encuentros y anota cómo le fue a cada persona. Sin apuro, sin puntajes, sin comparaciones.",
        ) {
            Text("¿Cómo se usa?", style = MaterialTheme.typography.headlineMedium)
            Tarjeta(Modifier.fillMaxWidth(), tono = tonos[2]) {
                Text("👵👴  Participantes", style = MaterialTheme.typography.titleLarge)
                Text("Tocan su nombre, eligen un taller y disfrutan. Pueden escuchar cada consigna en voz alta.",
                    style = MaterialTheme.typography.bodyLarge)
            }
            Tarjeta(Modifier.fillMaxWidth(), tono = tonos[3]) {
                Text("🧑‍🏫  Coordinación", style = MaterialTheme.typography.titleLarge)
                Text("Crea los perfiles, guía los encuentros y registra cómo participó cada persona.",
                    style = MaterialTheme.typography.bodyLarge)
            }
            Text("Sin apuro, sin puntajes, sin comparaciones.", style = EstiloManuscrito,
                color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        },
    )
    val pager = rememberPagerState { paginas.size }
    val scope = rememberCoroutineScope()
    val ultima = pager.currentPage == paginas.lastIndex

    Box(Modifier.fillMaxSize().fondoCalido().statusBarsPadding().navigationBarsPadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                if (!ultima) TextButton(onTerminar) { Text("Saltar", style = MaterialTheme.typography.titleMedium) }
                else Spacer(Modifier.height(48.dp))
            }
            HorizontalPager(pager, Modifier.weight(1f)) { i ->
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { paginas[i].contenido() }
            }
            Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    Modifier.fillMaxWidth().semantics { contentDescription = "Página ${pager.currentPage + 1} de ${paginas.size}" },
                    horizontalArrangement = Arrangement.Center,
                ) {
                    repeat(paginas.size) { k ->
                        Box(Modifier.padding(5.dp).size(if (k == pager.currentPage) 14.dp else 10.dp).clip(CircleShape)
                            .background(if (k == pager.currentPage) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline))
                    }
                }
                BotonEscuchar(paginas[pager.currentPage].lectura, Modifier.fillMaxWidth())
                BotonGrande(
                    if (ultima) "¡Empecemos!" else "Siguiente",
                    { if (ultima) onTerminar() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    Modifier.fillMaxWidth(),
                    if (ultima) Icons.Filled.Favorite else Icons.AutoMirrored.Filled.ArrowForward,
                )
            }
        }
    }
}

@Composable
private fun Beneficio(imagen: String, tono: ar.recuerdos.ui.theme.Tono, titulo: String, texto: String) {
    Tarjeta(Modifier.fillMaxWidth(), tono = tono) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AssetImage(imagen, null, Modifier.size(72.dp).clip(MaterialTheme.shapes.medium), crop = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleLarge)
                Text(texto, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

/** Encabezado con identidad: ilustración, nombre, lema y propósito en una línea. */
@Composable
fun Encabezado(onQueEs: (() -> Unit)?) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (LocalAltoContraste.current) MaterialTheme.colorScheme.surface else tonos[4].fondo,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AssetImage("ui/abuelos.webp", null, Modifier.size(width = 120.dp, height = 96.dp))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Entre recuerdos y creaciones", style = MaterialTheme.typography.headlineSmall)
                    Text(LEMA, style = EstiloManuscrito.copy(fontSize = EstiloManuscrito.fontSize * 0.85f),
                        color = MaterialTheme.colorScheme.primary)
                }
            }
            Text("Talleres para mantener la mente activa, compartir recuerdos y crear con otros.",
                style = MaterialTheme.typography.bodyLarge)
            if (onQueEs != null) {
                TextButton(onQueEs, Modifier.padding(0.dp)) {
                    Text("¿Qué es esta app?", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
