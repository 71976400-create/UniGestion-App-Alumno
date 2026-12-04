package pe.edu.unigestion.app_alumno.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object AlumnoThemeState {
    var isDark by mutableStateOf(false)
    fun toggle() {
        isDark = !isDark
    }
}

private val EsquemaOscuro = darkColorScheme(
    primary = VioletaUniversitario,
    onPrimary = Color.White,
    primaryContainer = ContenedorVioletaOscuro,
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = AcentoVerde,
    onSecondary = Color(0xFF042F1E),
    secondaryContainer = Color(0xFF064E3B),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = AcentoAmbar,
    onTertiary = Color(0xFF281802),
    error = AcentoRojo,
    errorContainer = Color(0xFF451218),
    onErrorContainer = Color(0xFFFEE2E2),
    background = FondoOscuro,
    surface = SuperficieOscura,
    surfaceVariant = SuperficieElevadaOscura,
    onBackground = TintaClara,
    onSurface = TintaClara,
    onSurfaceVariant = TintaSecundariaClara,
    outline = BordeOscuro,
    outlineVariant = BordeOscuro
)

private val EsquemaClaro = lightColorScheme(
    primary = PrimarioClaro,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = AcentoVerde,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = AcentoAmbar,
    error = AcentoRojo,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D),
    background = FondoClaro,
    surface = SuperficieClara,
    surfaceVariant = Color(0xFFF1F5F9),
    onBackground = TintaOscura,
    onSurface = TintaOscura,
    onSurfaceVariant = TintaSecundariaOscura,
    outline = BordeClaro,
    outlineVariant = BordeClaro
)

@Composable
fun AlumnoTheme(
    darkTheme: Boolean = AlumnoThemeState.isDark,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) EsquemaOscuro else EsquemaClaro
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = Shapes,
        content = content
    )
}
