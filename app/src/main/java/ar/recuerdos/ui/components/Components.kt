package ar.recuerdos.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ar.recuerdos.Speaker
import ar.recuerdos.ui.theme.LocalAltoContraste
import ar.recuerdos.ui.theme.Tono

/** Servicios compartidos por todas las pantallas. */
class Servicios(
    val speaker: Speaker,
    val avisar: (String) -> Unit,
)

val LocalServicios = staticCompositionLocalOf<Servicios> { error("Servicios no provistos") }

/**
 * Estructura común de pantalla: barra superior con "Volver" bien visible,
 * contenido desplazable con ancho máximo (se ve bien en tablets) y avisos abajo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Pantalla(
    titulo: String,
    onBack: (() -> Unit)?,
    snackbar: SnackbarHostState,
    acciones: @Composable () -> Unit = {},
    scroll: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        titulo, maxLines = 2, style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                },
                navigationIcon = {
                    if (onBack != null) {
                        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 56.dp)) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Volver", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
                actions = { acciones() },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { pad ->
        Box(Modifier.fillMaxSize().padding(pad).imePadding(), contentAlignment = Alignment.TopCenter) {
            val mod = Modifier.widthIn(max = 720.dp).fillMaxWidth()
            Column(
                modifier = (if (scroll) mod.verticalScroll(rememberScrollState()) else mod)
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = {
                    content()
                    Spacer(Modifier.size(24.dp))
                },
            )
        }
    }
}

/** Botón principal: alto mínimo de 64 dp (muy por encima de los 48 dp recomendados). */
@Composable
fun BotonGrande(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icono: ImageVector? = null,
    tipo: TipoBoton = TipoBoton.Principal,
    enabled: Boolean = true,
) {
    val m = modifier.heightIn(min = 64.dp)
    val pad = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
    val contenido: @Composable () -> Unit = {
        if (icono != null) {
            Icon(icono, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.size(10.dp))
        }
        Text(texto, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
    when (tipo) {
        TipoBoton.Principal -> Button(onClick, m, enabled = enabled, contentPadding = pad) { contenido() }
        TipoBoton.Secundario -> FilledTonalButton(onClick, m, enabled = enabled, contentPadding = pad) { contenido() }
        TipoBoton.Borde -> OutlinedButton(
            onClick, m, enabled = enabled, contentPadding = pad,
            border = BorderStroke(if (LocalAltoContraste.current) 3.dp else 1.5.dp, MaterialTheme.colorScheme.outline),
        ) { contenido() }
        TipoBoton.Peligro -> Button(
            onClick, m, enabled = enabled, contentPadding = pad,
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) { contenido() }
    }
}

enum class TipoBoton { Principal, Secundario, Borde, Peligro }

/** Lee el texto en voz alta; mientras habla, el mismo botón sirve para detener. */
@Composable
fun BotonEscuchar(texto: String, modifier: Modifier = Modifier, etiqueta: String = "Escuchar") {
    val s = LocalServicios.current
    val hablando by s.speaker.hablando.collectAsState()
    BotonGrande(
        texto = if (hablando) "Detener lectura" else etiqueta,
        icono = if (hablando) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
        tipo = TipoBoton.Secundario,
        modifier = modifier,
        onClick = {
            if (hablando) s.speaker.stop() else s.speaker.speak(texto)?.let(s.avisar)
        },
    )
}

@Composable
fun Tarjeta(
    modifier: Modifier = Modifier,
    tono: Tono? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val contraste = LocalAltoContraste.current
    val colores = CardDefaults.cardColors(
        containerColor = if (contraste) Color.White else tono?.fondo ?: MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (contraste) Color.Black else MaterialTheme.colorScheme.onSurface,
    )
    val borde = if (contraste) BorderStroke(3.dp, Color.Black) else null
    val interior: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
    if (onClick != null) Card(onClick, modifier, colors = colores, border = borde, content = interior)
    else Card(modifier, colors = colores, border = borde, content = interior)
}

@Composable
fun Titulo(texto: String, modifier: Modifier = Modifier) =
    Text(texto, style = MaterialTheme.typography.headlineSmall, modifier = modifier.semantics { heading() })

/** Selector de dificultad con tres opciones grandes y accesibles como grupo de radio. */
@Composable
fun SelectorNivel(nivel: Int, onChange: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Dificultad", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Inicial", "Intermedia", "Avanzada").forEachIndexed { i, nombre ->
                val sel = nivel == i + 1
                Surface(
                    modifier = Modifier.weight(1f).heightIn(min = 64.dp)
                        .selectable(selected = sel, role = Role.RadioButton) { onChange(i + 1) },
                    shape = MaterialTheme.shapes.medium,
                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(if (sel) 0.dp else 1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Column(
                        Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text("●".repeat(i + 1), style = MaterialTheme.typography.labelLarge)
                        Text(nombre, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

@Composable
fun Confirmar(
    titulo: String,
    texto: String,
    confirmar: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(titulo, style = MaterialTheme.typography.headlineSmall) },
    text = { Text(texto, style = MaterialTheme.typography.bodyLarge) },
    confirmButton = {
        BotonGrande(confirmar, { onConfirm(); onDismiss() }, tipo = TipoBoton.Peligro)
    },
    dismissButton = { BotonGrande("Cancelar", onDismiss, tipo = TipoBoton.Borde) },
)

private val FRASES = listOf(
    "Cada encuentro suma.", "¡Qué lindo lo que hiciste!", "Aprender y crear no tiene edad.",
    "Gracias por compartir.", "A tu ritmo, siempre se puede.",
)

/** Mensaje de logro: positivo, sin puntajes ni comparaciones. */
@Composable
fun Felicitacion(mensaje: String, onGuardar: () -> Unit, textoBoton: String = "Guardar y terminar") {
    val aparicion = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(visibleState = aparicion, enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy))) {
        Tarjeta(tono = Tono(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(36.dp))
                    }
                }
                Spacer(Modifier.size(16.dp))
                Text(mensaje, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            }
            val frase = remember { FRASES.random() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(frase, style = ar.recuerdos.ui.theme.EstiloManuscrito, color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f))
                AssetImage("ui/flores.webp", null, Modifier.size(64.dp))
            }
            BotonGrande(textoBoton, onGuardar, Modifier.fillMaxWidth())
        }
    }
}

/** Imagen de los assets, decodificada una sola vez y reducida a un tamaño razonable. */
@Composable
fun rememberAssetImage(path: String, maxLado: Int = 1024): ImageBitmap? {
    val context = LocalContext.current
    return remember(path) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxLado) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            context.assets.open(path).use { BitmapFactory.decodeStream(it, null, opts) }?.asImageBitmap()
        }.getOrNull()
    }
}

@Composable
fun AssetImage(path: String, descripcion: String?, modifier: Modifier = Modifier, crop: Boolean = false) {
    val img = rememberAssetImage(path)
    if (img != null) {
        Image(img, descripcion, modifier, contentScale = if (crop) ContentScale.Crop else ContentScale.Fit)
    }
}
