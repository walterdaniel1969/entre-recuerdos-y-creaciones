package ar.recuerdos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.recuerdos.AppViewModel
import ar.recuerdos.Sesion
import ar.recuerdos.data.MANDALA_PREFIJO
import ar.recuerdos.data.Modulo
import ar.recuerdos.data.seleccionar
import ar.recuerdos.data.workshops
import ar.recuerdos.ui.components.AssetImage
import ar.recuerdos.ui.components.BotonEscuchar
import ar.recuerdos.ui.components.BotonGrande
import ar.recuerdos.ui.components.LocalServicios
import ar.recuerdos.ui.components.Pantalla
import ar.recuerdos.ui.components.Tarjeta
import ar.recuerdos.ui.components.TipoBoton
import ar.recuerdos.ui.components.Titulo
import ar.recuerdos.ui.games.MandalaGame
import ar.recuerdos.ui.games.MazeGame
import ar.recuerdos.ui.games.MemoryGame
import ar.recuerdos.ui.games.PuzzleGame
import ar.recuerdos.ui.games.Quiz
import ar.recuerdos.ui.games.WordSearch
import ar.recuerdos.ui.theme.tonos

/**
 * Pantalla de actividad. [terminar] registra la actividad y vuelve a la lista de talleres.
 */
@Composable
fun ActividadScreen(
    vm: AppViewModel,
    snackbar: SnackbarHostState,
    indice: Int,
    nivel: Int,
    onBack: () -> Unit,
    onTerminar: () -> Unit,
) {
    val w = workshops[indice]
    val c = vm.catalog
    val terminar: (String, String) -> Unit = { actividad, nota -> vm.completar(actividad, nota); onTerminar() }
    val auto by vm.ajustes.collectAsStateWithLifecycle()
    val leerAlAbrir = auto.lecturaAutomatica

    when (w.modulo) {
        Modulo.OBJETOS -> Paginado(w.name, snackbar, onBack, c.objects.size, "Objeto", leerAlAbrir,
            consigna = { i -> "${c.objects[i].name}. ${c.objects[i].prompt}" }) { i, nota, setNota ->
            val o = c.objects[i]
            Tarjeta(Modifier.fillMaxWidth(), tono = tonos[0]) {
                AssetImage(o.image, o.name, Modifier.fillMaxWidth().aspectRatio(1f).clip(MaterialTheme.shapes.medium), crop = true)
                Text(o.name, style = MaterialTheme.typography.headlineMedium)
                Text(o.prompt, style = MaterialTheme.typography.titleLarge)
            }
            NotaBox("¿Qué recuerdo te trae? (opcional)", nota, setNota)
            BotonGrande("Finalizar y guardar", { terminar(w.name, "Objeto: ${o.name}" + nota.conPrefijo()) },
                Modifier.fillMaxWidth(), Icons.Filled.Check)
        }

        Modulo.PALABRAS -> {
            val preguntas = remember(nivel) { seleccionar(c.language, nivel) }
            Pantalla(w.name, onBack, snackbar) {
                Quiz(preguntas, leerAlAbrir) { bien -> terminar(w.name, "Refranes y palabras: $bien de ${preguntas.size} a la primera") }
            }
        }

        Modulo.MANUALIDADES -> Paginado(w.name, snackbar, onBack, c.crafts.size, "Propuesta", leerAlAbrir,
            consigna = { i -> c.crafts[i].let { "${it.title}. Materiales: ${it.materials}. " + it.steps.mapIndexed { k, s -> "Paso ${k + 1}: $s" }.joinToString(". ") } },
        ) { i, nota, setNota ->
            val cr = c.crafts[i]
            Tarjeta(Modifier.fillMaxWidth(), tono = tonos[2]) {
                Text(cr.title, style = MaterialTheme.typography.headlineMedium)
                Text("Materiales: ${cr.materials}", style = MaterialTheme.typography.bodyLarge)
                cr.steps.forEachIndexed { k, s -> Paso(k + 1, s) }
            }
            val gustos = Collage()
            NotaBox("¿Qué te gustó crear? (opcional)", nota, setNota)
            BotonGrande("Finalizar y guardar", {
                terminar(w.name, "Manualidad: ${cr.title}" + (if (gustos.isNotEmpty()) " · Collage: ${gustos.joinToString()}" else "") + nota.conPrefijo())
            }, Modifier.fillMaxWidth(), Icons.Filled.Check)
        }

        Modulo.CUENTOS -> Paginado(w.name, snackbar, onBack, c.stories.size, "Cuento", leerAlAbrir,
            consigna = { i -> "${c.stories[i].title}. ${c.stories[i].body}" }) { i, nota, setNota ->
            val st = c.stories[i]
            var respondidas by remember(i) { mutableStateOf<Int?>(null) }
            Tarjeta(Modifier.fillMaxWidth(), tono = tonos[3]) {
                Text(st.title, style = MaterialTheme.typography.headlineMedium)
                Text(st.body, style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = MaterialTheme.typography.bodyLarge.fontSize * 1.1f,
                    lineHeight = MaterialTheme.typography.bodyLarge.lineHeight * 1.15f))
            }
            Titulo("Conversemos sobre el cuento")
            if (respondidas == null) {
                Quiz(st.questions, false, mostrarFinal = false) { respondidas = it }
            } else {
                Text("¡Muy bien! Respondiste las preguntas del cuento.", style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary)
                NotaBox("Imaginá un final diferente para el cuento (opcional)", nota, setNota)
                BotonGrande("Finalizar y guardar", { terminar(w.name, "Cuento: ${st.title}" + nota.conPrefijo("Final: ")) },
                    Modifier.fillMaxWidth(), Icons.Filled.Check)
            }
        }

        Modulo.LIBRO -> Paginado(w.name, snackbar, onBack, c.bio.size, "Consigna", leerAlAbrir,
            consigna = { i -> c.bio[i] }) { i, nota, setNota ->
            Tarjeta(Modifier.fillMaxWidth(), tono = tonos[4]) {
                Text("📝", style = MaterialTheme.typography.displaySmall)
                Text(c.bio[i], style = MaterialTheme.typography.headlineMedium)
                Text("Podés escribir, dictarle a quien coordina o contarlo en voz alta.", style = MaterialTheme.typography.bodyLarge)
            }
            NotaBox("Tu relato", nota, setNota, minAlto = 200)
            BotonGrande("Guardar en nuestro libro", { terminar(w.name, c.bio[i] + nota.conPrefijo()) },
                Modifier.fillMaxWidth(), Icons.Filled.Check)
        }

        Modulo.MANDALAS -> {
            val sesion by vm.sesion.collectAsStateWithLifecycle()
            val registros by vm.registros.collectAsStateWithLifecycle()
            Paginado(w.name, snackbar, onBack, c.mandalas.size, "Diseño", false,
                consigna = { "Elegí un color y tocá las partes del diseño." }) { i, _, _ ->
                val prefijo = "$MANDALA_PREFIJO$i:"
                // Retoma la última versión guardada de este diseño por la misma persona.
                val previo = (sesion as? Sesion.Participante)?.let { s ->
                    registros.firstOrNull { it.perfil == s.perfilId && it.nota.startsWith(prefijo) }?.nota?.removePrefix(prefijo)
                }.orEmpty()
                Text(c.mandalas[i].name, style = MaterialTheme.typography.headlineSmall)
                MandalaGame(c.mandalas[i], previo) { datos -> terminar(w.name, prefijo + datos) }
            }
        }

        Modulo.DESAFIOS -> Desafios(vm, snackbar, nivel, leerAlAbrir, onBack, terminar)
    }
}

/** Tipos de desafío disponibles en "Desafíos para la mente". */
private enum class Desafio(val titulo: String, val emoji: String, val descripcion: String) {
    SERIES("Series y lógica", "🔢", "¿Qué sigue? Números y patrones."),
    MEMOTEST("Memotest", "🃏", "Encontrá las parejas de objetos."),
    SOPA("Sopa de letras", "🔤", "Buscá palabras escondidas."),
    ROMPECABEZAS("Rompecabezas", "🧩", "Ordená las piezas de una foto."),
    LABERINTO("Laberinto", "🌀", "Llevá la ficha hasta la estrella."),
}

@Composable
private fun Desafios(
    vm: AppViewModel,
    snackbar: SnackbarHostState,
    nivel: Int,
    leerAlAbrir: Boolean,
    onBack: () -> Unit,
    terminar: (String, String) -> Unit,
) {
    var elegido by rememberSaveable { mutableStateOf<Desafio?>(null) }
    val nombre = workshops.first { it.modulo == Modulo.DESAFIOS }.name
    val d = elegido
    if (d == null) {
        Pantalla(nombre, onBack, snackbar) {
            Text("Elegí un desafío. No hay apuro ni puntaje.", style = MaterialTheme.typography.titleMedium)
            Desafio.entries.forEachIndexed { i, x ->
                Tarjeta(Modifier.fillMaxWidth(), tono = tonos[i % tonos.size], onClick = { elegido = x }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(x.emoji, style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(x.titulo, style = MaterialTheme.typography.titleLarge)
                            Text(x.descripcion, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }
        return
    }
    val volver = { elegido = null }
    val fin: (String) -> Unit = { detalle -> terminar(nombre, "${d.titulo}: $detalle") }
    // Los tableros no se desplazan: así los toques y gestos no se confunden con el scroll.
    Pantalla(d.titulo, volver, snackbar, scroll = d == Desafio.SERIES) {
        when (d) {
            Desafio.SERIES -> {
                val preguntas = remember(nivel) { seleccionar(vm.catalog.logic, nivel) }
                Quiz(preguntas, leerAlAbrir) { bien -> fin("$bien de ${preguntas.size} a la primera") }
            }
            Desafio.MEMOTEST -> MemoryGame(nivel, vm.catalog.objects, fin)
            Desafio.SOPA -> WordSearch(nivel, fin)
            Desafio.ROMPECABEZAS -> PuzzleGame(nivel, vm.catalog.objects, fin)
            Desafio.LABERINTO -> MazeGame(nivel, fin)
        }
    }
}

/**
 * Actividad con varias propuestas para recorrer (objetos, cuentos, consignas…).
 * Muestra "N de M", lectura en voz alta, y botones Anterior / Otra.
 */
@Composable
private fun Paginado(
    titulo: String,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    total: Int,
    unidad: String,
    leerAlAbrir: Boolean,
    consigna: (Int) -> String,
    content: @Composable (indice: Int, nota: String, setNota: (String) -> Unit) -> Unit,
) {
    // Arranca en una propuesta al azar para que cada encuentro sea distinto.
    var i by rememberSaveable { mutableIntStateOf((0 until total).random()) }
    var nota by rememberSaveable(i) { mutableStateOf("") }
    val s = LocalServicios.current
    LaunchedEffect(i) { if (leerAlAbrir) s.speaker.speak(consigna(i)) }

    Pantalla(titulo, onBack, snackbar) {
        Text("$unidad ${i + 1} de $total", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        BotonEscuchar(consigna(i), Modifier.fillMaxWidth())
        content(i, nota) { nota = it }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonGrande("Anterior", { i = (i - 1 + total) % total }, Modifier.weight(1f),
                Icons.AutoMirrored.Filled.ArrowBack, TipoBoton.Borde)
            BotonGrande("Otra", { i = (i + 1) % total }, Modifier.weight(1f),
                Icons.AutoMirrored.Filled.ArrowForward, TipoBoton.Borde)
        }
    }
}

@Composable
private fun Paso(n: Int, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp)) {
            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                Text("$n", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimary)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge)
    }
}

/** Collage de gustos: elección múltiple con chips grandes. Devuelve lo elegido. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Collage(): List<String> {
    val opciones = listOf("🌻 Flores", "🎵 Música", "📚 Lectura", "🧉 Mate", "🌳 Naturaleza", "🎨 Arte", "☕ Café", "🐦 Animales")
    var elegidos by rememberSaveable { mutableStateOf(listOf<String>()) }
    Titulo("Collage de gustos")
    Text("Tocá lo que te gusta para armar tu collage.", style = MaterialTheme.typography.bodyLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        opciones.forEach { o ->
            val sel = o in elegidos
            FilterChip(sel, { elegidos = if (sel) elegidos - o else elegidos + o },
                label = { Text(o, style = MaterialTheme.typography.titleMedium) },
                modifier = Modifier.heightIn(min = 56.dp))
        }
    }
    return elegidos
}

@Composable
fun NotaBox(etiqueta: String, valor: String, onChange: (String) -> Unit, minAlto: Int = 120) {
    OutlinedTextField(
        valor, { onChange(it.take(2000)) }, Modifier.fillMaxWidth().heightIn(min = minAlto.dp),
        label = { Text(etiqueta) },
        textStyle = MaterialTheme.typography.bodyLarge,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
    )
}

private fun String.conPrefijo(prefijo: String = "") = if (isBlank()) "" else ". $prefijo${trim()}"

