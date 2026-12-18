package ar.recuerdos.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.recuerdos.AppViewModel
import ar.recuerdos.Sesion
import ar.recuerdos.data.PinResultado
import ar.recuerdos.ui.components.AssetImage
import ar.recuerdos.ui.components.BotonEscuchar
import ar.recuerdos.ui.components.BotonGrande
import ar.recuerdos.ui.components.Pantalla
import ar.recuerdos.ui.components.Tarjeta
import ar.recuerdos.ui.components.TipoBoton
import ar.recuerdos.ui.components.Titulo
import ar.recuerdos.ui.theme.tonos
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InicioScreen(
    vm: AppViewModel,
    snackbar: SnackbarHostState,
    onParticipar: () -> Unit,
    onCoordinador: () -> Unit,
    onAjustes: () -> Unit,
    onQueEs: () -> Unit,
) {
    val perfiles by vm.perfiles.collectAsStateWithLifecycle()
    Pantalla("Entre recuerdos y creaciones", onBack = null, snackbar = snackbar) {
        Encabezado(onQueEs)
        BotonEscuchar(
            "Bienvenidos a Entre recuerdos y creaciones. Tocá tu nombre para empezar, o elegí participar como invitado.",
            Modifier.fillMaxWidth(), etiqueta = "Escuchar bienvenida",
        )
        Titulo("¿Quién participa hoy?")
        if (perfiles.isEmpty()) {
            Text(
                "Todavía no hay participantes cargados. El coordinador puede crearlos desde su área. " +
                    "Mientras tanto, podés participar como invitado.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 2,
            ) {
                perfiles.forEachIndexed { i, p ->
                    Tarjeta(
                        modifier = Modifier.weight(1f),
                        tono = tonos[i % tonos.size],
                        onClick = { vm.entrar(Sesion.Participante(p.id)); onParticipar() },
                    ) {
                        Avatar(p.nombre, tonos[i % tonos.size].acento)
                        Text(p.nombre, style = MaterialTheme.typography.titleLarge, maxLines = 2)
                    }
                }
                if (perfiles.size % 2 == 1) Spacer(Modifier.weight(1f))
            }
        }
        BotonGrande(
            "Participar como invitado", { vm.entrar(Sesion.Invitado); onParticipar() },
            Modifier.fillMaxWidth(), icono = Icons.Filled.Person, tipo = TipoBoton.Secundario,
        )
        Spacer(Modifier.size(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BotonGrande("Letra y lectura", onAjustes, Modifier.weight(1f), icono = Icons.Filled.TextFields, tipo = TipoBoton.Borde)
            BotonGrande("Coordinación", onCoordinador, Modifier.weight(1f), icono = Icons.Filled.Lock, tipo = TipoBoton.Borde)
        }
    }
}

@Composable
fun Avatar(nombre: String, color: androidx.compose.ui.graphics.Color, tam: Int = 56) {
    Surface(shape = CircleShape, color = color, modifier = Modifier.size(tam.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                nombre.trim().take(1).uppercase().ifEmpty { "?" },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

// ---------------- PIN ----------------

@Composable
fun PinScreen(vm: AppViewModel, snackbar: SnackbarHostState, onBack: () -> Unit, onOk: () -> Unit) {
    val crear = remember { !vm.hasPin() }
    var pin by remember { mutableStateOf("") }
    var primero by remember { mutableStateOf<String?>(null) } // al crear: PIN ya ingresado, falta confirmar
    var mensaje by remember { mutableStateOf("") }
    var bloqueo by remember { mutableIntStateOf(0) }
    var ocupado by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(bloqueo) {
        if (bloqueo > 0) { delay(1000); bloqueo -= 1; if (bloqueo == 0) mensaje = "Podés intentar nuevamente." }
    }

    val instruccion = when {
        bloqueo > 0 -> "Demasiados intentos. Esperá $bloqueo segundos."
        crear && primero == null -> "Creá un PIN de coordinación de 4 a 8 números."
        crear -> "Repetí el PIN para confirmarlo."
        else -> "Ingresá el PIN de coordinación."
    }

    fun aceptar() {
        if (pin.length < 4 || ocupado) return
        if (crear) {
            if (primero == null) { primero = pin; pin = ""; mensaje = ""; return }
            if (primero != pin) { mensaje = "Los PIN no coinciden. Empecemos de nuevo."; primero = null; pin = ""; return }
            ocupado = true
            scope.launch { vm.crearPin(pin); ocupado = false; onOk() }
        } else {
            ocupado = true
            scope.launch {
                when (val r = vm.verificarPin(pin)) {
                    PinResultado.Correcto -> onOk()
                    is PinResultado.Incorrecto -> mensaje = "PIN incorrecto. Quedan ${r.restantes} intentos."
                    is PinResultado.Bloqueado -> { bloqueo = r.segundos; mensaje = "" }
                }
                pin = ""; ocupado = false
            }
        }
    }

    Pantalla(if (crear) "Crear PIN" else "Área de coordinación", onBack, snackbar) {
        Text(instruccion, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite })
        // Puntos que muestran cuántos dígitos se ingresaron, sin revelar el PIN.
        Row(
            Modifier.fillMaxWidth().semantics { contentDescription = "${pin.length} dígitos ingresados" },
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(maxOf(4, pin.length)) { i ->
                Surface(
                    shape = CircleShape,
                    color = if (i < pin.length) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
                    modifier = Modifier.padding(6.dp).size(22.dp),
                ) {}
            }
        }
        if (mensaje.isNotEmpty()) {
            Text(mensaje, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Assertive })
        }
        val habilitado = bloqueo == 0 && !ocupado
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "OK")).forEach { fila ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    fila.forEach { tecla ->
                        val mod = Modifier.weight(1f).heightIn(min = 72.dp)
                        when (tecla) {
                            "⌫" -> BotonGrande("Borrar", { pin = pin.dropLast(1) }, mod,
                                icono = Icons.AutoMirrored.Filled.Backspace, tipo = TipoBoton.Borde, enabled = habilitado && pin.isNotEmpty())
                            "OK" -> BotonGrande(if (crear && primero == null) "Seguir" else "Entrar", ::aceptar, mod,
                                enabled = habilitado && pin.length >= 4)
                            else -> BotonGrande(tecla, { if (pin.length < 8) pin += tecla }, mod,
                                tipo = TipoBoton.Secundario, enabled = habilitado)
                        }
                    }
                }
            }
        }
        if (crear) {
            Text(
                "El PIN limita el acceso desde la app; no cifra la base de datos. Guardalo en un lugar seguro.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---------------- Ajustes ----------------

@Composable
fun AjustesScreen(vm: AppViewModel, snackbar: SnackbarHostState, onBack: () -> Unit) {
    val a by vm.ajustes.collectAsStateWithLifecycle()
    Pantalla("Letra y lectura", onBack, snackbar) {
        Titulo("Tamaño de la letra")
        listOf(1.0f to "Normal", 1.15f to "Grande", 1.3f to "Muy grande", 1.5f to "Enorme").forEach { (escala, nombre) ->
            val sel = kotlin.math.abs(a.escalaTexto - escala) < 0.01f
            Surface(
                onClick = { vm.ajustar(a.copy(escalaTexto = escala)) },
                shape = MaterialTheme.shapes.medium,
                color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)
                    .semantics { contentDescription = "Letra $nombre" + if (sel) ", elegida" else "" },
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Aa", fontWeight = FontWeight.Bold,
                        fontSize = MaterialTheme.typography.bodyLarge.fontSize * (escala / a.escalaTexto))
                    Spacer(Modifier.width(16.dp))
                    Text(nombre + if (sel) "  ✓" else "", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Spacer(Modifier.size(4.dp))
        Titulo("Visión y sonido")
        Interruptor("Alto contraste", "Negro sobre blanco y bordes marcados.", a.altoContraste) {
            vm.ajustar(a.copy(altoContraste = it))
        }
        Interruptor("Leer consignas automáticamente", "Al abrir cada ejercicio se lee en voz alta.", a.lecturaAutomatica) {
            vm.ajustar(a.copy(lecturaAutomatica = it))
        }
        BotonEscuchar("Así suena la lectura en voz alta. Si no la escuchás, revisá el volumen.", Modifier.fillMaxWidth(), "Probar la voz")
    }
}

@Composable
fun Interruptor(titulo: String, detalle: String, valor: Boolean, onChange: (Boolean) -> Unit) {
    Tarjeta(Modifier.fillMaxWidth().toggleable(valor, role = Role.Switch, onValueChange = onChange)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(titulo, style = MaterialTheme.typography.titleMedium)
                Text(detalle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = valor, onCheckedChange = null)
        }
    }
}

/** Afiche del taller ampliable. */
@Composable
fun Afiche(modifier: Modifier = Modifier) =
    AssetImage("cartel.webp", "Afiche del taller con objetivos, ejes y plan mensual", modifier.fillMaxWidth().aspectRatio(1024f / 1536f))
