package ar.recuerdos.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ar.recuerdos.data.Design
import ar.recuerdos.data.MemoryObject
import ar.recuerdos.data.Question
import ar.recuerdos.logic.Dir
import ar.recuerdos.logic.isSolved
import ar.recuerdos.logic.maze
import ar.recuerdos.logic.mazeSize
import ar.recuerdos.logic.memoryDeck
import ar.recuerdos.logic.puzzleOrder
import ar.recuerdos.logic.puzzleSide
import ar.recuerdos.logic.wordBoard
import ar.recuerdos.ui.components.AssetImage
import ar.recuerdos.ui.components.BotonEscuchar
import ar.recuerdos.ui.components.BotonGrande
import ar.recuerdos.ui.components.Felicitacion
import ar.recuerdos.ui.components.LocalServicios
import ar.recuerdos.ui.components.TipoBoton
import ar.recuerdos.ui.components.rememberAssetImage
import ar.recuerdos.ui.theme.LocalAltoContraste
import kotlinx.coroutines.delay
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private val Acierto = Color(0xFF2E7D32)
private val AciertoFondo = Color(0xFFDDF2DC)
private val Resaltado = Color(0xFFFFE08A)

@Composable
private fun Exito(): () -> Unit {
    val h = LocalHapticFeedback.current
    return { h.performHapticFeedback(HapticFeedbackType.LongPress) }
}

@Composable
private fun Instruccion(texto: String) =
    Text(texto, style = MaterialTheme.typography.titleMedium, modifier = Modifier.fillMaxWidth())

@Composable
private fun Estado(texto: String, color: Color = MaterialTheme.colorScheme.primary) = Text(
    texto, style = MaterialTheme.typography.titleLarge, color = color,
    modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
)

// =====================================================================
// Preguntas con opciones (refranes, series lógicas, comprensión de cuentos)
// =====================================================================

/**
 * Sin penalizaciones: si la respuesta no es correcta se marca suavemente y se puede
 * volver a intentar. [onFin] recibe cuántas se respondieron bien al primer intento.
 */
@Composable
fun Quiz(items: List<Question>, leerAlAbrir: Boolean, mostrarFinal: Boolean = true, onFin: (Int) -> Unit) {
    var i by remember(items) { mutableIntStateOf(0) }
    var bienPrimera by remember(items) { mutableIntStateOf(0) }
    val descartadas = remember(i) { mutableStateListOf<Int>() }
    var correcta by remember(i) { mutableStateOf(false) }
    val exito = Exito()
    val s = LocalServicios.current

    if (i >= items.size) {
        if (mostrarFinal) Felicitacion("¡Terminaste! Resolviste ${items.size} ejercicios.", { onFin(bienPrimera) })
        else LaunchedEffect(Unit) { onFin(bienPrimera) }
        return
    }
    val q = items[i]
    val lectura = q.text + ". Opciones: " + q.options.joinToString(". ")
    LaunchedEffect(i) { if (leerAlAbrir) s.speaker.speak(lectura) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Ejercicio ${i + 1} de ${items.size}", style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        LinearProgressIndicator(
            progress = { i / items.size.toFloat() },
            modifier = Modifier.fillMaxWidth().heightIn(min = 10.dp).clip(CircleShape),
        )
        Text(q.text, style = MaterialTheme.typography.headlineSmall)
        BotonEscuchar(lectura, Modifier.fillMaxWidth(), "Escuchar consigna")
        q.options.forEachIndexed { k, opcion ->
            val esCorrecta = correcta && k == q.answer
            val descartada = k in descartadas
            val fondo by animateColorAsState(
                when {
                    esCorrecta -> AciertoFondo
                    descartada -> MaterialTheme.colorScheme.surfaceVariant
                    else -> MaterialTheme.colorScheme.surface
                }, label = "fondo",
            )
            Surface(
                onClick = {
                    if (k == q.answer) {
                        if (descartadas.isEmpty()) bienPrimera++
                        correcta = true
                        exito()
                    } else descartadas += k
                },
                enabled = !correcta && !descartada,
                shape = MaterialTheme.shapes.medium,
                color = fondo,
                border = BorderStroke(if (esCorrecta) 3.dp else 1.5.dp, if (esCorrecta) Acierto else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).semantics {
                    stateDescription = when { esCorrecta -> "correcta"; descartada -> "no es esta"; else -> "" }
                },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        opcion, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                        color = if (descartada) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (descartada) TextDecoration.LineThrough else null,
                    )
                    if (esCorrecta) Icon(Icons.Filled.Check, null, tint = Acierto, modifier = Modifier.size(32.dp))
                }
            }
        }
        when {
            correcta -> {
                Estado("¡Muy bien!", Acierto)
                BotonGrande(if (i == items.lastIndex) "Terminar" else "Siguiente", { i++ }, Modifier.fillMaxWidth(),
                    Icons.AutoMirrored.Filled.ArrowForward)
            }
            descartadas.isNotEmpty() -> Estado("Probá otra opción, sin apuro.", MaterialTheme.colorScheme.secondary)
        }
        if (!correcta) {
            TextButton({ i++ }, Modifier.heightIn(min = 48.dp)) {
                Text("Pasar este ejercicio", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

// =====================================================================
// Memotest con fotos de objetos (refuerza la reminiscencia)
// =====================================================================

@Composable
fun MemoryGame(nivel: Int, objetos: List<MemoryObject>, onFin: (String) -> Unit) {
    var ronda by remember { mutableIntStateOf(0) }
    val mazo = remember(ronda) { memoryDeck(nivel, objetos.size) }
    val encontradas = remember(ronda) { mutableStateListOf<Int>() }
    val abiertas = remember(ronda) { mutableStateListOf<Int>() } // posiciones dadas vuelta (máx. 2)
    var intentos by remember(ronda) { mutableIntStateOf(0) }
    val exito = Exito()
    val parejas = mazo.size / 2

    LaunchedEffect(abiertas.size, ronda) {
        if (abiertas.size == 2) {
            intentos++
            val (a, b) = abiertas[0] to abiertas[1]
            if (mazo[a] == mazo[b]) {
                encontradas += mazo[a]; abiertas.clear(); exito()
            } else {
                delay(1400) // tiempo suficiente para mirar ambas tarjetas
                abiertas.clear()
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Instruccion("Tocá dos tarjetas para encontrar las parejas. Sin tiempo límite.")
        Estado("Parejas: ${encontradas.size} de $parejas")
        val columnas = 4
        mazo.chunked(columnas).forEachIndexed { fila, tarjetas ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tarjetas.forEachIndexed { col, obj ->
                    val pos = fila * columnas + col
                    val visible = obj in encontradas || pos in abiertas
                    val giro by animateFloatAsState(if (visible) 1f else 0f, tween(250), label = "giro")
                    val o = objetos[obj]
                    Surface(
                        onClick = { if (!visible && abiertas.size < 2) abiertas += pos },
                        enabled = !visible && abiertas.size < 2,
                        shape = MaterialTheme.shapes.small,
                        color = if (giro > 0.5f) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primary,
                        border = BorderStroke(if (obj in encontradas) 4.dp else 1.dp, if (obj in encontradas) Acierto else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).aspectRatio(0.8f)
                            .graphicsLayer { scaleX = abs(giro * 2 - 1).coerceAtLeast(0.05f) }
                            .semantics { contentDescription = if (visible) o.name else "Tarjeta ${pos + 1}, boca abajo" },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (giro > 0.5f) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    AssetImage(o.image, null, Modifier.fillMaxWidth().aspectRatio(1f), crop = true)
                                    Text(o.name, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                        maxLines = 2, textAlign = TextAlign.Center, modifier = Modifier.padding(2.dp))
                                }
                            } else {
                                Text("?", style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onPrimary)
                            }
                        }
                    }
                }
                repeat(columnas - tarjetas.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (encontradas.size == parejas) {
            Felicitacion("¡Encontraste todas las parejas!", { onFin("$parejas parejas en $intentos intentos") })
        } else {
            BotonGrande("Empezar de nuevo", { ronda++ }, Modifier.fillMaxWidth(), Icons.Filled.Refresh, TipoBoton.Borde)
        }
    }
}

// =====================================================================
// Sopa de letras: se marca sola al completar la palabra
// =====================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordSearch(nivel: Int, onFin: (String) -> Unit) {
    var ronda by remember { mutableIntStateOf(0) }
    val tablero = remember(ronda) { wordBoard(nivel) }
    val seleccion = remember(ronda) { mutableStateListOf<Int>() }
    val halladas = remember(ronda) { mutableStateListOf<String>() }
    var pista by remember(ronda) { mutableStateOf<Int?>(null) }
    var aviso by remember(ronda) { mutableStateOf("") }
    val exito = Exito()
    val celdasHalladas = halladas.flatMap { tablero.targets.getValue(it) }.toSet()

    LaunchedEffect(pista) { if (pista != null) { delay(2500); pista = null } }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Instruccion("Buscá las palabras de izquierda a derecha. Tocá sus letras: se marcan solas al completarlas.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tablero.targets.keys.forEach { p ->
                val ok = p in halladas
                Surface(shape = RoundedCornerShape(50), color = if (ok) AciertoFondo else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (ok) Acierto else MaterialTheme.colorScheme.outline)) {
                    Text((if (ok) "✓ " else "") + p, Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (ok) TextDecoration.LineThrough else null)
                }
            }
        }
        val contraste = LocalAltoContraste.current
        Column(Modifier.fillMaxWidth().border(2.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small).padding(4.dp)) {
            for (fila in 0 until tablero.size) {
                Row {
                    for (col in 0 until tablero.size) {
                        val idx = fila * tablero.size + col
                        val sel = idx in seleccion
                        val hallada = idx in celdasHalladas
                        val esPista = idx == pista
                        Box(
                            Modifier.weight(1f).aspectRatio(1f).padding(2.dp).clip(RoundedCornerShape(8.dp))
                                .background(
                                    when {
                                        hallada -> if (contraste) Color(0xFFB9F6CA) else AciertoFondo
                                        sel || esPista -> Resaltado
                                        else -> MaterialTheme.colorScheme.surface
                                    }
                                )
                                .border(if (sel || esPista) 2.dp else 0.dp, if (sel || esPista) Color(0xFF8A6100) else Color.Transparent, RoundedCornerShape(8.dp))
                                .clickable(enabled = !hallada) {
                                    if (sel) seleccion.remove(idx) else seleccion += idx
                                    aviso = ""
                                    tablero.match(seleccion.toSet())?.takeIf { it !in halladas }?.let { palabra ->
                                        halladas += palabra; seleccion.clear(); exito()
                                        aviso = "¡Encontraste $palabra!"
                                    }
                                    if (seleccion.size > 9) { seleccion.clear(); aviso = "Empecemos de nuevo esa palabra." }
                                }
                                .semantics {
                                    contentDescription = "Letra ${tablero.letters[idx]}, fila ${fila + 1}, columna ${col + 1}"
                                    selected = sel
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(tablero.letters[idx].toString(), fontWeight = FontWeight.Bold,
                                fontSize = (if (tablero.size <= 7) 24 else if (tablero.size == 8) 21 else 19).sp,
                                color = if (hallada) Acierto else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
        if (aviso.isNotEmpty()) Estado(aviso, if (aviso.startsWith("¡")) Acierto else MaterialTheme.colorScheme.secondary)
        if (halladas.size == tablero.targets.size) {
            Felicitacion("¡Encontraste todas las palabras!", { onFin("${halladas.size} palabras") })
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BotonGrande("Pista", {
                    val falta = tablero.targets.entries.first { it.key !in halladas }
                    pista = falta.value.min()
                    seleccion.clear()
                    aviso = "La palabra ${falta.key} empieza en la letra resaltada."
                }, Modifier.weight(1f), Icons.Filled.Lightbulb, TipoBoton.Secundario)
                BotonGrande("Borrar selección", { seleccion.clear(); aviso = "" }, Modifier.weight(1f), tipo = TipoBoton.Borde,
                    enabled = seleccion.isNotEmpty())
            }
            BotonGrande("Nueva sopa", { ronda++ }, Modifier.fillMaxWidth(), Icons.Filled.Refresh, TipoBoton.Borde)
        }
    }
}

// =====================================================================
// Rompecabezas con fotos: tocar dos piezas para intercambiarlas
// =====================================================================

@Composable
fun PuzzleGame(nivel: Int, objetos: List<MemoryObject>, onFin: (String) -> Unit) {
    var ronda by remember { mutableIntStateOf(0) }
    val lado = puzzleSide(nivel)
    val objeto = remember(ronda) { objetos.random() }
    val orden = remember(ronda) { mutableStateListOf<Int>().apply { addAll(puzzleOrder(lado)) } }
    var elegida by remember(ronda) { mutableStateOf<Int?>(null) }
    var movimientos by remember(ronda) { mutableIntStateOf(0) }
    val img = rememberAssetImage(objeto.image)
    val resuelto = isSolved(orden)
    val exito = Exito()
    LaunchedEffect(resuelto) { if (resuelto) exito() }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Instruccion("Tocá una pieza y después otra para cambiarlas de lugar.")
        Row(verticalAlignment = Alignment.CenterVertically) {
            AssetImage(objeto.image, "Imagen de referencia: ${objeto.name}",
                Modifier.size(96.dp).clip(MaterialTheme.shapes.small), crop = true)
            Spacer(Modifier.size(12.dp))
            Column {
                Text("Así queda:", style = MaterialTheme.typography.bodyMedium)
                Text(objeto.name, style = MaterialTheme.typography.titleLarge)
                val ok = orden.withIndex().count { it.index == it.value }
                Text("Piezas en su lugar: $ok de ${orden.size}", style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            }
        }
        Column(Modifier.fillMaxWidth().aspectRatio(1f).border(2.dp, MaterialTheme.colorScheme.outline)) {
            for (fila in 0 until lado) {
                Row(Modifier.weight(1f)) {
                    for (col in 0 until lado) {
                        val pos = fila * lado + col
                        val pieza = orden[pos]
                        val sel = elegida == pos
                        Canvas(
                            Modifier.weight(1f).fillMaxSize().padding(if (resuelto) 0.dp else 1.5.dp)
                                .border(if (sel) 5.dp else 0.dp, if (sel) Resaltado else Color.Transparent)
                                .clickable(enabled = !resuelto) {
                                    val e = elegida
                                    if (e == null) elegida = pos
                                    else {
                                        if (e != pos) { orden[e] = orden[pos].also { orden[pos] = orden[e] }; movimientos++ }
                                        elegida = null
                                    }
                                }
                                .semantics {
                                    role = Role.Button; selected = sel
                                    contentDescription = "Lugar ${pos + 1}, pieza ${pieza + 1}" + if (pieza == pos) ", bien ubicada" else ""
                                },
                        ) {
                            img?.let {
                                val w = it.width / lado
                                val h = it.height / lado
                                drawImage(it, srcOffset = IntOffset((pieza % lado) * w, (pieza / lado) * h), srcSize = IntSize(w, h),
                                    dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                            }
                            if (sel) drawRect(Resaltado.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }
        if (resuelto) Felicitacion("¡Rompecabezas completo!", { onFin("${objeto.name}, ${lado}×$lado") })
        else BotonGrande("Otra imagen", { ronda++ }, Modifier.fillMaxWidth(), Icons.Filled.Refresh, TipoBoton.Borde)
    }
}

// =====================================================================
// Laberinto: deslizar el dedo o usar las flechas grandes
// =====================================================================

@Composable
fun MazeGame(nivel: Int, onFin: (String) -> Unit) {
    var ronda by remember { mutableIntStateOf(0) }
    val lab = remember(ronda) { maze(mazeSize(nivel)) }
    var pos by remember(ronda) { mutableIntStateOf(0) }
    var aviso by remember(ronda) { mutableStateOf("") }
    val camino = remember(ronda) { mutableStateListOf(0) }
    val exito = Exito()
    val h = LocalHapticFeedback.current
    val llego = pos == lab.goal
    val pared = MaterialTheme.colorScheme.onSurface
    val rastro = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    val ficha = MaterialTheme.colorScheme.primary

    fun mover(d: Dir) {
        if (llego) return
        val n = lab.move(pos, d)
        if (n == null) {
            aviso = "Hay una pared hacia ${d.label}."
            h.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            pos = n; aviso = ""
            if (camino.size >= 2 && camino[camino.size - 2] == n) camino.removeAt(camino.lastIndex) else camino += n
            if (n == lab.goal) exito()
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Instruccion("Llevá la ficha verde hasta la estrella. Deslizá el dedo sobre el laberinto o usá las flechas.")
        Canvas(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .pointerInput(ronda) {
                    var acumulado = Offset.Zero
                    detectDragGestures(onDragStart = { acumulado = Offset.Zero }) { cambio, delta ->
                        cambio.consume()
                        acumulado += delta
                        val umbral = size.width / lab.size * 0.6f
                        if (abs(acumulado.x) > umbral || abs(acumulado.y) > umbral) {
                            mover(if (abs(acumulado.x) > abs(acumulado.y)) (if (acumulado.x > 0) Dir.RIGHT else Dir.LEFT)
                                  else (if (acumulado.y > 0) Dir.DOWN else Dir.UP))
                            acumulado = Offset.Zero
                        }
                    }
                }
                .semantics {
                    contentDescription = "Laberinto. Ficha en fila ${pos / lab.size + 1}, columna ${pos % lab.size + 1}. " +
                        "La estrella está abajo a la derecha."
                },
        ) {
            val c = size.width / lab.size
            val grosor = (c * 0.09f).coerceAtLeast(4f)
            camino.forEach { p -> drawRect(rastro, Offset((p % lab.size) * c, (p / lab.size) * c), Size(c, c)) }
            // Estrella de llegada
            val g = Offset((lab.size - 0.5f) * c, (lab.size - 0.5f) * c)
            drawPath(estrella(g, c * 0.36f, c * 0.16f), Color(0xFFD9AB62))
            // Ficha
            drawCircle(ficha, c * 0.32f, Offset((pos % lab.size + 0.5f) * c, (pos / lab.size + 0.5f) * c))
            // Paredes
            for (cel in 0 until lab.size * lab.size) {
                val r = cel / lab.size; val col = cel % lab.size
                val x = col * c; val y = r * c
                if (col == lab.size - 1 || !lab.canMove(cel, cel + 1)) drawLine(pared, Offset(x + c, y), Offset(x + c, y + c), grosor, StrokeCap.Round)
                if (r == lab.size - 1 || !lab.canMove(cel, cel + lab.size)) drawLine(pared, Offset(x, y + c), Offset(x + c, y + c), grosor, StrokeCap.Round)
                if (col == 0) drawLine(pared, Offset(x, y), Offset(x, y + c), grosor, StrokeCap.Round)
                if (r == 0) drawLine(pared, Offset(x, y), Offset(x + c, y), grosor, StrokeCap.Round)
            }
        }
        if (aviso.isNotEmpty()) Estado(aviso, MaterialTheme.colorScheme.secondary)
        if (llego) {
            Felicitacion("¡Llegaste a la estrella!", { onFin("laberinto ${lab.size}×${lab.size}") })
        } else {
            // Cruceta de flechas grande
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val m = Modifier.size(width = 110.dp, height = 72.dp)
                BotonGrande("Arriba", { mover(Dir.UP) }, m, Icons.Filled.ArrowUpward, TipoBoton.Secundario)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonGrande("Izq.", { mover(Dir.LEFT) }, m, Icons.AutoMirrored.Filled.ArrowBack, TipoBoton.Secundario)
                    BotonGrande("Der.", { mover(Dir.RIGHT) }, m, Icons.AutoMirrored.Filled.ArrowForward, TipoBoton.Secundario)
                }
                BotonGrande("Abajo", { mover(Dir.DOWN) }, m, Icons.Filled.ArrowDownward, TipoBoton.Secundario)
            }
            BotonGrande("Nuevo laberinto", { ronda++ }, Modifier.fillMaxWidth(), Icons.Filled.Refresh, TipoBoton.Borde)
        }
    }
}

private fun estrella(c: Offset, rExt: Float, rInt: Float) = Path().apply {
    for (k in 0 until 10) {
        val r = if (k % 2 == 0) rExt else rInt
        val a = -PI / 2 + k * PI / 5
        val p = Offset(c.x + (r * cos(a)).toFloat(), c.y + (r * sin(a)).toFloat())
        if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

// =====================================================================
// Mandalas para colorear
// =====================================================================

val coloresMandala = listOf(
    "Naranja" to Color(0xFFE6A64D), "Rosa" to Color(0xFFDB7390), "Violeta" to Color(0xFF8A80C9),
    "Verde" to Color(0xFF6EAF9C), "Azul" to Color(0xFF5B8DD6), "Amarillo" to Color(0xFFF2D45C),
    "Rojo" to Color(0xFFD9534F), "Blanco" to Color(0xFFFFFFFF),
)

/** Cada parte del mandala: clave estable (para guardar), centro, radio y descripción. */
private data class Parte(val clave: String, val cx: Float, val cy: Float, val r: Float, val nombre: String)

private fun partes(d: Design, lado: Float): List<Parte> {
    val c = lado / 2
    val anillos = d.rings + 1
    val lista = mutableListOf(Parte("c", c, c, lado * 0.1f, "Centro"))
    for (a in 0 until anillos) {
        val dist = lado * (0.14f + (a + 1) * 0.30f / anillos)
        val desfase = if (a % 2 == 1) PI / d.petals else 0.0
        val r = minOf(dist * sin(PI / d.petals).toFloat() * 0.92f, lado * 0.15f / anillos)
        for (p in 0 until d.petals) {
            val ang = desfase + 2 * PI * p / d.petals - PI / 2
            lista += Parte("${a * 100 + p}", c + dist * cos(ang).toFloat(), c + dist * sin(ang).toFloat(), r,
                "Anillo ${a + 1}, pétalo ${p + 1}")
        }
    }
    return lista
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MandalaGame(diseno: Design, previo: String, onGuardar: (String) -> Unit) {
    val pintado = remember(diseno, previo) {
        mutableStateMapOf<String, Int>().apply {
            runCatching {
                val j = JSONObject(previo)
                j.keys().forEach { k -> j.getInt(k).takeIf { it in coloresMandala.indices }?.let { put(k, it) } }
            }
        }
    }
    var color by remember { mutableIntStateOf(0) }
    val linea = MaterialTheme.colorScheme.onSurface
    val vacio = MaterialTheme.colorScheme.surface

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Instruccion("Elegí un color y tocá las partes del diseño. No hay respuesta correcta.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            coloresMandala.forEachIndexed { i, (nombre, c) ->
                val sel = i == color
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(c)
                        .border(if (sel) 5.dp else 1.5.dp, if (sel) linea else Color(0xFF888888), CircleShape)
                        .clickable { color = i }
                        .semantics { contentDescription = nombre; selected = sel; role = Role.RadioButton },
                    contentAlignment = Alignment.Center,
                ) { if (sel) Icon(Icons.Filled.Check, null, tint = if (nombre == "Blanco" || nombre == "Amarillo") Color.Black else Color.White) }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) {
            val lado = constraints.maxWidth.toFloat()
            val lista = remember(diseno, lado) { partes(diseno, lado) }
            Canvas(
                Modifier.fillMaxSize()
                    .pointerInput(lista, color) {
                        detectTapGestures { t ->
                            // La parte más cercana al toque: área táctil generosa aunque el dibujo sea fino.
                            lista.minByOrNull { hypot(it.cx - t.x, it.cy - t.y) }
                                ?.takeIf { hypot(it.cx - t.x, it.cy - t.y) < it.r * 1.6f }
                                ?.let { pintado[it.clave] = color }
                        }
                    }
                    .semantics { contentDescription = "Mandala ${diseno.name}, ${pintado.size} de ${lista.size} partes pintadas" },
            ) {
                drawCircle(linea, lado * 0.47f, style = Stroke(3f))
                lista.forEach { p ->
                    val c = pintado[p.clave]?.let { coloresMandala[it].second } ?: vacio
                    drawCircle(c, p.r, Offset(p.cx, p.cy))
                    drawCircle(linea, p.r, Offset(p.cx, p.cy), style = Stroke(3f))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonGrande("Limpiar", { pintado.clear() }, Modifier.weight(1f), Icons.Filled.Refresh, TipoBoton.Borde,
                enabled = pintado.isNotEmpty())
            BotonGrande("Guardar", { onGuardar(JSONObject(pintado.toMap() as Map<*, *>).toString()) }, Modifier.weight(1f),
                Icons.Filled.Check, enabled = pintado.isNotEmpty())
        }
        Text("Idea: imprimilo o copialo en una cartulina para regalarlo como tarjeta o señalador.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

