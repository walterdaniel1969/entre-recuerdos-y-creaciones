package ar.recuerdos.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import ar.recuerdos.data.propuestaDelDia
import ar.recuerdos.ui.components.AssetImage
import ar.recuerdos.ui.theme.EstiloManuscrito
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ar.recuerdos.AppViewModel
import ar.recuerdos.Sesion
import ar.recuerdos.data.Modulo
import ar.recuerdos.data.workshops
import ar.recuerdos.ui.components.BotonEscuchar
import ar.recuerdos.ui.components.BotonGrande
import ar.recuerdos.ui.components.Pantalla
import ar.recuerdos.ui.components.SelectorNivel
import ar.recuerdos.ui.components.Tarjeta
import ar.recuerdos.ui.components.Titulo
import ar.recuerdos.ui.theme.LocalAltoContraste
import ar.recuerdos.ui.theme.tonos

@Composable
fun TalleresScreen(
    vm: AppViewModel,
    snackbar: SnackbarHostState,
    onBack: () -> Unit,
    onTaller: (Int) -> Unit,
    onAjustes: () -> Unit,
) {
    val sesion by vm.sesion.collectAsStateWithLifecycle()
    val perfiles by vm.perfiles.collectAsStateWithLifecycle()
    val nombre = (sesion as? Sesion.Participante)?.let { s -> perfiles.firstOrNull { it.id == s.perfilId }?.nombre }
    val saludo = if (nombre != null) "Hola, $nombre" else "Hola"

    val registros by vm.registros.collectAsStateWithLifecycle()
    val hechas = (sesion as? Sesion.Participante)?.let { s -> registros.count { it.perfil == s.perfilId } } ?: 0
    val hoy = remember { propuestaDelDia(java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_YEAR)) }
    val iHoy = workshops.indexOf(hoy)

    Pantalla(
        saludo, onBack = onBack, snackbar = snackbar,
        acciones = {
            TextButton(onAjustes, Modifier.semantics { contentDescription = "Letra y lectura" }) {
                androidx.compose.material3.Icon(Icons.Filled.TextFields, null)
            }
        },
    ) {
        // Mensaje afectivo: reconoce la participación sin medir ni comparar.
        Text(
            when {
                hechas >= 10 -> "¡Ya compartiste $hechas actividades! Cada encuentro suma."
                hechas > 0 -> "¡Qué lindo verte de nuevo!"
                else -> "¡Qué alegría que estés acá!"
            },
            style = EstiloManuscrito, color = MaterialTheme.colorScheme.primary,
        )
        if (sesion == Sesion.Invitado) {
            Text("Como invitado, las actividades no se guardan en el historial.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        // Propuesta del día: una invitación concreta, para no empezar ante una lista.
        Tarjeta(Modifier.fillMaxWidth(), tono = tonos[iHoy % tonos.size], onClick = { onTaller(iHoy) }) {
            Text("✨ Propuesta de hoy", style = MaterialTheme.typography.titleMedium)
            AssetImage(hoy.imagen, null, Modifier.fillMaxWidth().height(170.dp).clip(MaterialTheme.shapes.medium), crop = true)
            Text(hoy.name, style = MaterialTheme.typography.headlineSmall)
            Text(hoy.porque, style = MaterialTheme.typography.bodyLarge)
            BotonGrande("Empezar", { onTaller(iHoy) }, Modifier.fillMaxWidth(), Icons.Filled.PlayArrow)
        }

        Titulo("Todos los talleres")
        BotonEscuchar(
            "$saludo. Estos son los talleres: " + workshops.joinToString(". ") { it.name } + ". Tocá el que más te guste.",
            Modifier.fillMaxWidth(), etiqueta = "Escuchar los talleres",
        )
        workshops.forEachIndexed { i, w ->
            if (i == iHoy) return@forEachIndexed
            val tono = tonos[i % tonos.size]
            Tarjeta(Modifier.fillMaxWidth(), tono = tono, onClick = { onTaller(i) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AssetImage(w.imagen, null, Modifier.size(92.dp).clip(MaterialTheme.shapes.medium), crop = true)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(w.name, style = MaterialTheme.typography.titleLarge,
                            color = if (LocalAltoContraste.current) MaterialTheme.colorScheme.onSurface else tono.acento)
                        Text(w.ejercita.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun TallerScreen(
    vm: AppViewModel,
    snackbar: SnackbarHostState,
    indice: Int,
    onBack: () -> Unit,
    onComenzar: (Int, Int) -> Unit,
) {
    val w = workshops[indice]
    val sesion by vm.sesion.collectAsStateWithLifecycle()
    val perfiles by vm.perfiles.collectAsStateWithLifecycle()
    val sugerido = (sesion as? Sesion.Participante)?.let { s -> perfiles.firstOrNull { it.id == s.perfilId }?.nivel } ?: 1
    var nivel by rememberSaveable(sugerido) { mutableIntStateOf(sugerido) }
    var verGuia by rememberSaveable { mutableStateOf(false) }
    val usaNivel = w.modulo in setOf(Modulo.PALABRAS, Modulo.DESAFIOS)

    Pantalla(w.name, onBack, snackbar) {
        AssetImage(w.imagen, null, Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.large), crop = true)
        Text(w.porque, style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            w.ejercita.forEach { e ->
                Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text("✓ $e", Modifier.padding(horizontal = 14.dp, vertical = 8.dp), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        Tarjeta(Modifier.fillMaxWidth(), tono = tonos[indice % tonos.size]) {
            Text(w.goal, style = MaterialTheme.typography.titleMedium)
            Text("Duración sugerida: ${w.duration} minutos", style = MaterialTheme.typography.bodyLarge)
            Text("Materiales: ${w.materials}", style = MaterialTheme.typography.bodyLarge)
        }
        BotonEscuchar("${w.name}. ${w.porque} Ejercitamos: ${w.ejercita.joinToString(" y ")}. Duración: ${w.duration} minutos.", Modifier.fillMaxWidth(), "Escuchar presentación")
        if (usaNivel) SelectorNivel(nivel) { nivel = it }
        BotonGrande("Comenzar", { onComenzar(indice, nivel) }, Modifier.fillMaxWidth(), icono = Icons.Filled.PlayArrow)

        HorizontalDivider()
        // La guía es para quien coordina: plegada para no distraer a los participantes.
        TextButton({ verGuia = !verGuia }) {
            Text(if (verGuia) "▾ Ocultar guía para coordinar" else "▸ Ver guía para coordinar",
                style = MaterialTheme.typography.titleMedium)
        }
        if (verGuia) {
            Text(w.guide, style = MaterialTheme.typography.bodyLarge)
            Text(ESTRATEGIAS, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

const val ESTRATEGIAS = "Estrategias: dar opciones, hablar despacio, ofrecer pistas, aceptar pausas, no exigir recuerdos " +
    "ni comparar rendimientos. Usar alias y pedir permiso antes de compartir creaciones."

@Composable
fun PlanScreen(catalog: ar.recuerdos.data.Catalog, snackbar: SnackbarHostState, onBack: () -> Unit) {
    Pantalla("Plan del taller", onBack, snackbar) {
        Tarjeta(Modifier.fillMaxWidth(), tono = tonos[1]) {
            Titulo("Organización")
            Text(
                "Dos encuentros por semana; un tercero opcional. Jornada sugerida: bienvenida 15 min, " +
                    "activación 20, taller 40, descanso 15, producción 20 y cierre 10. Ajustá los tiempos al grupo.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Titulo("Talleres")
            workshops.forEach { w ->
                Text("${w.emoji} ${w.name} · ${w.duration} min — ${w.goal}", style = MaterialTheme.typography.bodyLarge)
            }
        }
        Tarjeta(Modifier.fillMaxWidth(), tono = tonos[2]) {
            Titulo("Buenas prácticas")
            Text(ESTRATEGIAS, style = MaterialTheme.typography.bodyLarge)
            Text("Registro recreativo, no diagnóstico.", style = MaterialTheme.typography.bodyMedium)
        }
        Titulo("Afiche del taller")
        Afiche()
        Text(
            "Fuentes de consulta: National Institute on Aging (nia.nih.gov/health/brain-health) e INAPAM (gob.mx/inapam).",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // Las licencias CC BY / CC BY-SA exigen nombrar al autor de cada foto.
        val creditos = catalog.objects.filter { it.credito.isNotBlank() }
        if (creditos.isNotEmpty()) {
            Titulo("Créditos de las fotos")
            Text("Fotos de Wikimedia Commons, usadas según su licencia libre:",
                style = MaterialTheme.typography.bodyMedium)
            creditos.forEach {
                Text("• ${it.name}: ${it.credito}", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
