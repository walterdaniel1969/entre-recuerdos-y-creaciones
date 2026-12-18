package ar.recuerdos

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ar.recuerdos.ui.components.LocalServicios
import ar.recuerdos.ui.components.Servicios
import ar.recuerdos.ui.screens.ActividadScreen
import ar.recuerdos.ui.screens.AjustesScreen
import ar.recuerdos.ui.screens.BienvenidaScreen
import ar.recuerdos.ui.screens.CoordinadorScreen
import ar.recuerdos.ui.screens.HistorialScreen
import ar.recuerdos.ui.screens.InicioScreen
import ar.recuerdos.ui.screens.PerfilScreen
import ar.recuerdos.ui.screens.PinScreen
import ar.recuerdos.ui.screens.PlanScreen
import ar.recuerdos.ui.screens.TallerScreen
import ar.recuerdos.ui.screens.TalleresScreen
import ar.recuerdos.ui.theme.RecuerdosTheme

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private lateinit var speaker: Speaker

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        speaker = Speaker(this)
        setContent {
            val ajustes by vm.ajustes.collectAsStateWithLifecycle()
            val snackbar = remember { SnackbarHostState() }
            LaunchedEffect(Unit) {
                vm.avisos.collect { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar(it) }
            }
            RecuerdosTheme(ajustes.escalaTexto, ajustes.altoContraste) {
                CompositionLocalProvider(LocalServicios provides Servicios(speaker, vm::avisar)) {
                    Navegacion(vm, snackbar)
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        speaker.stop()
    }

    override fun onDestroy() {
        speaker.shutdown()
        super.onDestroy()
    }
}

object Rutas {
    const val INICIO = "inicio"
    const val BIENVENIDA = "bienvenida"
    const val PIN = "pin"
    const val TALLERES = "talleres"
    const val TALLER = "taller/{i}"
    const val ACTIVIDAD = "actividad/{i}/{nivel}"
    const val COORDINADOR = "coordinador"
    const val PERFIL = "perfil?id={id}"
    const val HISTORIAL = "historial/{id}"
    const val PLAN = "plan"
    const val AJUSTES = "ajustes"
}

@Composable
private fun Navegacion(vm: AppViewModel, snackbar: SnackbarHostState) {
    val nav = rememberNavController()
    val coordinador by vm.coordinador.collectAsStateWithLifecycle()
    val atras: () -> Unit = { nav.popBackStack() }

    NavHost(
        nav, startDestination = remember { if (vm.store.introVista()) Rutas.INICIO else Rutas.BIENVENIDA },
        enterTransition = { fadeIn() }, exitTransition = { fadeOut() },
    ) {
        composable(Rutas.INICIO) {
            // Volver al inicio siempre cierra la sesión y el área de coordinación.
            LaunchedEffect(Unit) { vm.salir(); vm.cerrarCoordinador() }
            InicioScreen(vm, snackbar,
                onParticipar = { nav.navigate(Rutas.TALLERES) },
                onCoordinador = { nav.navigate(if (coordinador) Rutas.COORDINADOR else Rutas.PIN) },
                onAjustes = { nav.navigate(Rutas.AJUSTES) },
                onQueEs = { nav.navigate(Rutas.BIENVENIDA) },
            )
        }
        composable(Rutas.BIENVENIDA) {
            BienvenidaScreen(onTerminar = {
                vm.store.marcarIntro()
                if (!nav.popBackStack()) nav.navigate(Rutas.INICIO) { popUpTo(Rutas.BIENVENIDA) { inclusive = true } }
            })
        }
        composable(Rutas.PIN) {
            PinScreen(vm, snackbar, onBack = atras, onOk = {
                nav.navigate(Rutas.COORDINADOR) { popUpTo(Rutas.PIN) { inclusive = true } }
            })
        }
        composable(Rutas.TALLERES) {
            TalleresScreen(vm, snackbar,
                onBack = { vm.salir(); nav.popBackStack() },
                onTaller = { nav.navigate("taller/$it") },
                onAjustes = { nav.navigate(Rutas.AJUSTES) },
            )
        }
        composable(Rutas.TALLER, listOf(navArgument("i") { type = NavType.IntType })) { e ->
            TallerScreen(vm, snackbar, e.arguments!!.getInt("i"), onBack = atras,
                onComenzar = { i, nivel -> nav.navigate("actividad/$i/$nivel") })
        }
        composable(
            Rutas.ACTIVIDAD,
            listOf(navArgument("i") { type = NavType.IntType }, navArgument("nivel") { type = NavType.IntType }),
        ) { e ->
            MantenerPantallaEncendida()
            ActividadScreen(vm, snackbar, e.arguments!!.getInt("i"), e.arguments!!.getInt("nivel"),
                onBack = atras,
                onTerminar = { nav.popBackStack(Rutas.TALLERES, false) })
        }
        composable(Rutas.AJUSTES) { AjustesScreen(vm, snackbar, onBack = atras) }

        // ---------- Área del coordinador (protegida con PIN) ----------
        composable(Rutas.COORDINADOR) {
            Protegido(coordinador, nav) {
                CoordinadorScreen(vm, snackbar,
                    onBack = { vm.cerrarCoordinador(); nav.popBackStack(Rutas.INICIO, false) },
                    onPerfil = { id -> nav.navigate(if (id == null) "perfil" else "perfil?id=$id") },
                    onHistorial = { nav.navigate("historial/$it") },
                    onPlan = { nav.navigate(Rutas.PLAN) },
                    onAjustes = { nav.navigate(Rutas.AJUSTES) },
                    onActividadCon = { id -> vm.entrar(Sesion.Participante(id)); nav.navigate(Rutas.TALLERES) },
                )
            }
        }
        composable(Rutas.PERFIL, listOf(navArgument("id") { type = NavType.StringType; nullable = true })) { e ->
            Protegido(coordinador, nav) { PerfilScreen(vm, snackbar, e.arguments?.getString("id"), onBack = atras) }
        }
        composable(Rutas.HISTORIAL, listOf(navArgument("id") { type = NavType.StringType })) { e ->
            Protegido(coordinador, nav) { HistorialScreen(vm, snackbar, e.arguments!!.getString("id")!!, onBack = atras) }
        }
        composable(Rutas.PLAN) { Protegido(coordinador, nav) { PlanScreen(vm.catalog, snackbar, onBack = atras) } }
    }
}

/** Si el modo coordinador se cerró, vuelve al inicio en lugar de mostrar datos personales. */
@Composable
private fun Protegido(ok: Boolean, nav: NavHostController, content: @Composable () -> Unit) {
    if (ok) content() else LaunchedEffect(Unit) { nav.popBackStack(Rutas.INICIO, false) }
}

/** Durante una actividad la pantalla no se apaga mientras el grupo conversa. */
@Composable
private fun MantenerPantallaEncendida() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
