package ar.recuerdos.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import ar.recuerdos.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Paleta tomada del ícono original (verde #265B50, crema #F8F5ED, dorado #D9AB62)
 * y de los colores pastel del afiche del taller. Todos los pares texto/fondo
 * cumplen contraste WCAG AA (≥ 4.5:1) para lectura con baja visión.
 */
val Verde = Color(0xFF265B50)
val VerdeClaro = Color(0xFFD5EBE3)
val Dorado = Color(0xFFD9AB62)
val Crema = Color(0xFFFFFBF4)
val Tinta = Color(0xFF1E2A27)
val Terracota = Color(0xFFB4532A)

/** Par de colores (fondo pastel + acento oscuro) para cada taller, como los ejes del afiche. */
data class Tono(val fondo: Color, val acento: Color)

val tonos = listOf(
    Tono(Color(0xFFFCE4D6), Color(0xFF8A3B12)), // durazno
    Tono(Color(0xFFDCEBFA), Color(0xFF1F4E79)), // celeste
    Tono(Color(0xFFE3F1DA), Color(0xFF2F5D1E)), // verde
    Tono(Color(0xFFEDE3F6), Color(0xFF55307A)), // lila
    Tono(Color(0xFFFFF1C9), Color(0xFF6B4E00)), // amarillo
    Tono(Color(0xFFFBE0E8), Color(0xFF8A1F45)), // rosa
    Tono(Color(0xFFD9F0EE), Color(0xFF145A55)), // turquesa
)

private val claro = lightColorScheme(
    primary = Verde, onPrimary = Color.White,
    primaryContainer = VerdeClaro, onPrimaryContainer = Color(0xFF0B2E27),
    secondary = Color(0xFF7A5414), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE8C2), onSecondaryContainer = Color(0xFF3A2600),
    tertiary = Terracota, onTertiary = Color.White,
    background = Crema, onBackground = Tinta,
    surface = Crema, onSurface = Tinta,
    surfaceVariant = Color(0xFFF1ECE2), onSurfaceVariant = Color(0xFF45514D),
    surfaceContainer = Color(0xFFF6F1E8),
    surfaceContainerHigh = Color(0xFFF1ECE2),
    outline = Color(0xFF6F7B77),
    error = Color(0xFFB3261E),
)

/** Alto contraste: negro sobre blanco, acentos casi negros, bordes marcados. */
private val contraste = lightColorScheme(
    primary = Color(0xFF00332B), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFE066), onPrimaryContainer = Color.Black,
    secondary = Color.Black, onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE066), onSecondaryContainer = Color.Black,
    tertiary = Color(0xFF7A1F00), onTertiary = Color.White,
    background = Color.White, onBackground = Color.Black,
    surface = Color.White, onSurface = Color.Black,
    surfaceVariant = Color.White, onSurfaceVariant = Color.Black,
    surfaceContainer = Color.White, surfaceContainerHigh = Color.White,
    outline = Color.Black,
    error = Color(0xFF8C0000),
)

val LocalAltoContraste = staticCompositionLocalOf { false }

/** Nunito: redondeada, amable y muy legible para personas mayores. */
val Nunito = FontFamily(
    Font(R.font.nunito_regular, FontWeight.Normal),
    Font(R.font.nunito_bold, FontWeight.Bold),
    Font(R.font.nunito_bold, FontWeight.SemiBold),
    Font(R.font.nunito_extrabold, FontWeight.ExtraBold),
)

/** Caveat: letra manuscrita, como el lema del afiche. Solo para frases afectivas y cortas. */
val Manuscrita = FontFamily(Font(R.font.caveat_bold, FontWeight.Bold))

/** Estilo para frases afectivas ("Porque aprender y crear no tiene edad"). */
val EstiloManuscrito = TextStyle(fontFamily = Manuscrita, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp)

private val base = Typography().let { t ->
    Typography(
        displaySmall = t.displaySmall.copy(fontFamily = Nunito), headlineMedium = t.headlineMedium.copy(fontFamily = Nunito),
        headlineSmall = t.headlineSmall.copy(fontFamily = Nunito), titleLarge = t.titleLarge.copy(fontFamily = Nunito),
        titleMedium = t.titleMedium.copy(fontFamily = Nunito), labelLarge = t.labelLarge.copy(fontFamily = Nunito),
    )
}
private val tipografia = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 42.sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 30.sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 26.sp),
    bodyLarge = TextStyle(fontFamily = Nunito, fontSize = 19.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = Nunito, fontSize = 17.sp, lineHeight = 25.sp),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp),
)

private val formas = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
)

@Composable
fun RecuerdosTheme(escalaTexto: Float, altoContraste: Boolean, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    // La escala de la app se suma a la del sistema, así respeta ambas preferencias.
    CompositionLocalProvider(
        LocalDensity provides Density(d.density, d.fontScale * escalaTexto),
        LocalAltoContraste provides altoContraste,
    ) {
        MaterialTheme(
            colorScheme = if (altoContraste) contraste else claro,
            typography = tipografia,
            shapes = formas,
            content = content,
        )
    }
}
