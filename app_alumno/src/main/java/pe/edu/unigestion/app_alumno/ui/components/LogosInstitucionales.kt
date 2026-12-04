package pe.edu.unigestion.app_alumno.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * LogoUniGestionAlumno:
 * Birrete moderno estilizado entrelazado con ondas de pulso tecnológico (Violeta Eléctrico #8B5CF6).
 */
@Composable
fun LogoUniGestionAlumno(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    primaryColor: Color = Color(0xFF8B5CF6),
    accentColor: Color = Color(0xFFB197FC)
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Ondas de pulso tecnológico inferiores (señal QR / Geofence)
        val waveStroke = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
        drawArc(
            color = accentColor.copy(alpha = 0.45f),
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            style = waveStroke
        )
        drawArc(
            color = primaryColor,
            startAngle = 40f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = Offset(w * 0.14f, h * 0.14f),
            size = androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.72f),
            style = waveStroke
        )

        // Rombo superior del birrete universitario
        val capPath = Path().apply {
            moveTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.86f, h * 0.36f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.14f, h * 0.36f)
            close()
        }
        drawPath(path = capPath, color = primaryColor)
        drawPath(
            path = capPath,
            color = accentColor,
            style = Stroke(width = w * 0.04f, join = StrokeJoin.Round)
        )

        // Base del birrete
        val basePath = Path().apply {
            moveTo(w * 0.28f, h * 0.46f)
            lineTo(w * 0.28f, h * 0.64f)
            quadraticTo(w * 0.50f, h * 0.75f, w * 0.72f, h * 0.64f)
            lineTo(w * 0.72f, h * 0.46f)
        }
        drawPath(
            path = basePath,
            color = accentColor,
            style = Stroke(width = w * 0.05f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Borla lateral con nodo de pulso
        drawLine(
            color = Color(0xFF10B981),
            start = Offset(w * 0.82f, h * 0.38f),
            end = Offset(w * 0.82f, h * 0.64f),
            strokeWidth = w * 0.045f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFF10B981),
            radius = w * 0.055f,
            center = Offset(w * 0.82f, h * 0.67f)
        )
    }
}
