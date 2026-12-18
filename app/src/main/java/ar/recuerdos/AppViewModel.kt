package ar.recuerdos

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import ar.recuerdos.data.Ajustes
import ar.recuerdos.data.Catalog
import ar.recuerdos.data.Estados
import ar.recuerdos.data.Perfil
import ar.recuerdos.data.PinResultado
import ar.recuerdos.data.Registro
import ar.recuerdos.data.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Quién está usando la app en este momento. */
sealed interface Sesion {
    data object Nadie : Sesion
    data object Invitado : Sesion
    data class Participante(val perfilId: String) : Sesion
}

/**
 * Estado de la app separado de la UI: sobrevive a rotaciones y deja
 * las pantallas como funciones simples de "datos → dibujo".
 */
class AppViewModel(app: Application) : AndroidViewModel(app) {
    val store = Store(app)
    val catalog: Catalog = Catalog.parse(app.assets.open("catalogo.json").bufferedReader().use { it.readText() })

    val perfiles: StateFlow<List<Perfil>> = store.dao.perfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val registros: StateFlow<List<Registro>> = store.dao.registros()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val ajustes: StateFlow<Ajustes> = store.ajustes

    private val _sesion = MutableStateFlow<Sesion>(Sesion.Nadie)
    val sesion = _sesion.asStateFlow()

    /** El modo coordinador se desbloquea con PIN y se cierra al salir del panel. */
    private val _coordinador = MutableStateFlow(false)
    val coordinador = _coordinador.asStateFlow()

    private val _avisos = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val avisos: SharedFlow<String> = _avisos

    fun avisar(texto: String) { _avisos.tryEmit(texto) }

    fun entrar(sesion: Sesion) { _sesion.value = sesion }
    fun salir() { _sesion.value = Sesion.Nadie }
    fun cerrarCoordinador() { _coordinador.value = false }

    fun ajustar(a: Ajustes) = store.actualizar(a)

    // ---------- PIN ----------

    fun hasPin() = store.hasPin()

    suspend fun crearPin(pin: String) {
        withContext(Dispatchers.Default) { store.createPin(pin) }
        _coordinador.value = true
    }

    suspend fun verificarPin(pin: String): PinResultado {
        val r = withContext(Dispatchers.Default) { store.checkPin(pin) } // PBKDF2 es lento: fuera del hilo de UI
        if (r == PinResultado.Correcto) _coordinador.value = true
        return r
    }

    // ---------- Datos ----------

    fun guardarPerfil(p: Perfil) = viewModelScope.launch {
        runCatching { store.dao.guardar(p) }
            .onSuccess { avisar("Perfil de ${p.nombre} guardado") }
            .onFailure { avisar("No se pudo guardar: ${it.message}") }
    }

    fun borrarPerfil(p: Perfil) = viewModelScope.launch {
        store.dao.borrar(p) // los registros se borran en cascada
        if ((_sesion.value as? Sesion.Participante)?.perfilId == p.id) _sesion.value = Sesion.Nadie
        avisar("Perfil eliminado")
    }

    fun borrarRegistro(r: Registro) = viewModelScope.launch {
        store.dao.borrar(r)
        avisar("Registro eliminado")
    }

    fun observar(perfilId: String, actividad: String, estado: String, nota: String) = viewModelScope.launch {
        store.dao.guardar(Registro(perfil = perfilId, actividad = actividad, estado = estado, nota = nota.trim()))
        avisar("Observación guardada")
    }

    /** Registra una actividad terminada por la persona que está usando la app. */
    fun completar(actividad: String, nota: String = "") = viewModelScope.launch {
        when (val s = _sesion.value) {
            is Sesion.Participante -> runCatching {
                store.dao.guardar(Registro(perfil = s.perfilId, actividad = actividad, estado = Estados.PARTICIPANTE, nota = nota.trim()))
            }.onSuccess { avisar("¡Actividad guardada!") }
                .onFailure { avisar("No se pudo guardar: ${it.message}") }
            else -> avisar("¡Actividad terminada! (como invitado no se guarda)")
        }
    }

    fun exportarCopia(uri: Uri) = viewModelScope.launch {
        runCatching { store.backup(uri) }
            .onSuccess { avisar("Copia guardada") }
            .onFailure { avisar("Error al guardar la copia: ${it.message}") }
    }

    fun restaurarCopia(uri: Uri) = viewModelScope.launch {
        runCatching { store.restore(uri) }
            .onSuccess { (p, r) -> _sesion.value = Sesion.Nadie; avisar("Copia restaurada: $p perfiles y $r registros") }
            .onFailure { avisar("Copia inválida: ${it.message}") }
    }

    fun exportarPdf(uri: Uri, p: Perfil) = viewModelScope.launch {
        runCatching { store.pdf(uri, p, store.dao.allRecords()) }
            .onSuccess { avisar("Informe PDF guardado") }
            .onFailure { avisar("Error al exportar: ${it.message}") }
    }
}
