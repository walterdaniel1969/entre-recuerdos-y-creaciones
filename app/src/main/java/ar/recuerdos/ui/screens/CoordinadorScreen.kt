package ar.recuerdos.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.recuerdos.AppViewModel
import ar.recuerdos.data.Estados
import ar.recuerdos.data.Perfil
import ar.recuerdos.data.Registro
import ar.recuerdos.data.nombreNivel
import ar.recuerdos.data.notaLegible
import ar.recuerdos.data.resumenEstados
import ar.recuerdos.data.workshops
import ar.recuerdos.ui.components.BotonGrande
import ar.recuerdos.ui.components.Confirmar
import ar.recuerdos.ui.components.Pantalla
import ar.recuerdos.ui.components.SelectorNivel
import ar.recuerdos.ui.components.Tarjeta
import ar.recuerdos.ui.components.TipoBoton
import ar.recuerdos.ui.components.Titulo
import ar.recuerdos.ui.theme.tonos
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CoordinadorScreen(
    vm: AppViewModel,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onPerfil: (String?) -> Unit,
    onHistorial: (String) -> Unit,
    onPlan: () -> Unit,
    onAjustes: () -> Unit,
    onActividadCon: (String) -> Unit,
) {
    val perfiles by vm.perfiles.collectAsStateWithLifecycle()
    val registros by vm.registros.collectAsStateWithLifecycle()
    var restaurar by remember { mutableStateOf<android.net.Uri?>(null) }

    val exportar = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        uri?.let(vm::exportarCopia)
    }
    val abrir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restaurar = uri }

    Pantalla("Área de coordinación", onBack, snackbar) {
        Text("Al volver se cierra el área de coordinación.", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Titulo("Participantes (${perfiles.size})", Modifier.weight(1f))
        }
        BotonGrande("Agregar participante", { onPerfil(null) }, Modifier.fillMaxWidth(), icono = Icons.Filled.PersonAdd)
        perfiles.forEachIndexed { i, p ->
            val cantidad = registros.count { it.perfil == p.id }
            val ultima = registros.filter { it.perfil == p.id }.maxOfOrNull { it.fecha }
            Tarjeta(Modifier.fillMaxWidth(), tono = tonos[i % tonos.size]) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(p.nombre, tonos[i % tonos.size].acento, 48)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.nombre, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Nivel ${nombreNivel(p.nivel).lowercase()} · $cantidad registros" +
                                (ultima?.let { " · último: " + SimpleDateFormat("d/M", Locale("es", "AR")).format(Date(it)) } ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BotonGrande("Historial", { onHistorial(p.id) }, Modifier.weight(1f), Icons.Filled.History, TipoBoton.Secundario)
                    BotonGrande("Editar", { onPerfil(p.id) }, Modifier.weight(1f), Icons.Filled.Edit, TipoBoton.Borde)
                }
                BotonGrande("Hacer actividades con ${p.nombre}", { onActividadCon(p.id) }, Modifier.fillMaxWidth(),
                    Icons.Filled.PlayArrow, TipoBoton.Borde)
            }
        }

        HorizontalDivider()
        Titulo("Recursos")
        BotonGrande("Plan y afiche del taller", onPlan, Modifier.fillMaxWidth(), Icons.AutoMirrored.Filled.MenuBook, TipoBoton.Secundario)
        BotonGrande("Letra y lectura", onAjustes, Modifier.fillMaxWidth(), Icons.Filled.TextFields, TipoBoton.Secundario)

        HorizontalDivider()
        Titulo("Copias de seguridad")
        Text(
            "La copia es un archivo JSON con datos personales sin cifrar. Guardala en el dispositivo o en un pendrive, " +
                "no la compartas por mensajería.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BotonGrande("Exportar", {
                exportar.launch("EntreRecuerdos-copia-" + SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date()) + ".json")
            }, Modifier.weight(1f), Icons.Filled.Save, TipoBoton.Borde)
            BotonGrande("Restaurar", { abrir.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
                Modifier.weight(1f), Icons.Filled.Restore, TipoBoton.Borde)
        }
    }

    restaurar?.let { uri ->
        Confirmar(
            "¿Reemplazar los datos?",
            "La copia sustituirá todos los perfiles e historial actuales. El PIN no cambia.",
            "Restaurar",
            onConfirm = { vm.restaurarCopia(uri) },
            onDismiss = { restaurar = null },
        )
    }
}

// ---------------- Editor de perfil ----------------

@Composable
fun PerfilScreen(vm: AppViewModel, snackbar: SnackbarHostState, id: String?, onBack: () -> Unit) {
    val perfiles by vm.perfiles.collectAsStateWithLifecycle()
    val existente = perfiles.firstOrNull { it.id == id }
    // Recién cuando llega el perfil desde la base se inicializa el formulario.
    if (id != null && existente == null) return
    var nombre by rememberSaveable { mutableStateOf(existente?.nombre.orEmpty()) }
    var intereses by rememberSaveable { mutableStateOf(existente?.intereses.orEmpty()) }
    var apoyo by rememberSaveable { mutableStateOf(existente?.apoyo.orEmpty()) }
    var nivel by rememberSaveable { mutableIntStateOf(existente?.nivel ?: 1) }
    var borrar by remember { mutableStateOf(false) }
    val nombreValido = nombre.isNotBlank()

    Pantalla(if (existente == null) "Nuevo participante" else "Editar perfil", onBack, snackbar) {
        OutlinedTextField(
            nombre, { nombre = it.take(60) }, Modifier.fillMaxWidth(),
            label = { Text("Nombre o alias") }, singleLine = true,
            supportingText = { Text("Podés usar un alias para cuidar la privacidad.") },
            isError = !nombreValido && nombre.isNotEmpty(),
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
        )
        OutlinedTextField(
            intereses, { intereses = it.take(400) }, Modifier.fillMaxWidth().heightIn(min = 100.dp),
            label = { Text("Intereses y preferencias") }, textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = { Text("Ej.: tango, jardinería, fútbol") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        OutlinedTextField(
            apoyo, { apoyo = it.take(400) }, Modifier.fillMaxWidth().heightIn(min = 100.dp),
            label = { Text("Adaptaciones y objetivos") }, textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = { Text("Ej.: usa anteojos, prefiere letra grande") },
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        SelectorNivel(nivel) { nivel = it }
        Text("El nivel se usa como sugerencia al iniciar cada actividad; siempre se puede cambiar.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        BotonGrande("Guardar perfil", {
            val p = existente?.copy(nombre = nombre.trim(), intereses = intereses.trim(), apoyo = apoyo.trim(), nivel = nivel)
                ?: Perfil(nombre = nombre.trim(), intereses = intereses.trim(), apoyo = apoyo.trim(), nivel = nivel)
            vm.guardarPerfil(p)
            onBack()
        }, Modifier.fillMaxWidth(), Icons.Filled.Save, enabled = nombreValido)
        if (existente != null) {
            BotonGrande("Eliminar perfil e historial", { borrar = true }, Modifier.fillMaxWidth(), Icons.Filled.Delete, TipoBoton.Borde)
        }
    }
    if (borrar && existente != null) {
        Confirmar(
            "¿Eliminar a ${existente.nombre}?", "Se borrarán también todos sus registros. No se puede deshacer.", "Eliminar",
            onConfirm = { vm.borrarPerfil(existente); onBack() }, onDismiss = { borrar = false },
        )
    }
}

// ---------------- Historial y observaciones ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HistorialScreen(vm: AppViewModel, snackbar: SnackbarHostState, id: String, onBack: () -> Unit) {
    val perfiles by vm.perfiles.collectAsStateWithLifecycle()
    val todos by vm.registros.collectAsStateWithLifecycle()
    val p = perfiles.firstOrNull { it.id == id } ?: return
    val registros = todos.filter { it.perfil == id }
    var actividad by rememberSaveable { mutableStateOf(workshops.first().name) }
    var estado by rememberSaveable { mutableStateOf(Estados.AUTONOMIA) }
    var nota by rememberSaveable { mutableStateOf("") }
    var aBorrar by remember { mutableStateOf<Registro?>(null) }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        uri?.let { vm.exportarPdf(it, p) }
    }
    val formato = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    Pantalla("Historial de ${p.nombre}", onBack, snackbar) {
        Tarjeta(Modifier.fillMaxWidth(), tono = tonos[1]) {
            if (p.intereses.isNotBlank()) Text("Intereses: ${p.intereses}", style = MaterialTheme.typography.bodyLarge)
            if (p.apoyo.isNotBlank()) Text("Adaptaciones: ${p.apoyo}", style = MaterialTheme.typography.bodyLarge)
            Text("${registros.size} registros" + resumenEstados(registros).joinToString("") { "\n• ${it.first}: ${it.second}" },
                style = MaterialTheme.typography.bodyLarge)
        }
        BotonGrande("Exportar informe PDF", {
            pdf.launch("Informe-${p.nombre.replace(Regex("[^\\p{L}\\p{N}]+"), "-")}.pdf")
        }, Modifier.fillMaxWidth(), Icons.Filled.PictureAsPdf, TipoBoton.Secundario)

        HorizontalDivider()
        Titulo("Registrar observación")
        Text("Taller", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            workshops.forEach { w ->
                FilterChip(actividad == w.name, { actividad = w.name }, label = { Text(w.emoji + " " + w.name) },
                    modifier = Modifier.heightIn(min = 48.dp))
            }
        }
        Text("Cómo participó", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Estados.observables.forEach { e ->
                FilterChip(estado == e, { estado = e }, label = { Text(e) }, modifier = Modifier.heightIn(min = 48.dp))
            }
        }
        OutlinedTextField(
            nota, { nota = it.take(1000) }, Modifier.fillMaxWidth().heightIn(min = 110.dp),
            label = { Text("Nota (opcional)") },
            placeholder = { Text("Participación, atención, comunicación, disfrute") },
            textStyle = MaterialTheme.typography.bodyLarge,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        BotonGrande("Guardar observación", { vm.observar(id, actividad, estado, nota); nota = "" },
            Modifier.fillMaxWidth(), Icons.Filled.Save)

        HorizontalDivider()
        Titulo("Registros")
        if (registros.isEmpty()) {
            Text("Todavía no hay actividades registradas.", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        registros.forEach { r ->
            Tarjeta(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(formato.format(Date(r.fecha)), style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(r.actividad, style = MaterialTheme.typography.titleMedium)
                        Text(r.estado, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary)
                        // En la v2.0 esta condición estaba invertida y ocultaba las notas escritas.
                        val legible = notaLegible(r.nota)
                        if (legible.isNotBlank()) Text(legible, style = MaterialTheme.typography.bodyLarge)
                    }
                    IconButton({ aBorrar = r }) { Icon(Icons.Filled.Delete, "Eliminar registro") }
                }
            }
        }
    }
    aBorrar?.let { r ->
        Confirmar("¿Eliminar registro?", "${r.actividad}\n${formato.format(Date(r.fecha))}", "Eliminar",
            onConfirm = { vm.borrarRegistro(r) }, onDismiss = { aBorrar = null })
    }
}
