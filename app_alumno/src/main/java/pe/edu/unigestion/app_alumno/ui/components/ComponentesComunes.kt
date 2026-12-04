package pe.edu.unigestion.app_alumno.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pe.edu.unigestion.app_alumno.data.repository.SyncRepository
import pe.edu.unigestion.app_alumno.ui.theme.AlumnoThemeState

/**
 * Callback provisto por el contenedor de navegación para abrir el Drawer Derecho desde cualquier pantalla.
 */
val LocalOpenEndDrawer = compositionLocalOf<(() -> Unit)?> { null }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UniTopAppBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    onSyncNow: (() -> Unit)? = null,
    onOpenDrawer: (() -> Unit)? = null
) {
    val openDrawer = onOpenDrawer ?: LocalOpenEndDrawer.current
    val online = !SyncRepository.modoOfflineSimulado
    val statusColor = if (online) Color(0xFF10B981) else Color(0xFFF59E0B)

    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        ),
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                }
            }
        },
        title = {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        },
        actions = {
            // Indicador discreto tipo píldora online/offline
            Surface(
                color = statusColor.copy(alpha = 0.14f),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        SyncRepository.modoOfflineSimulado = !SyncRepository.modoOfflineSimulado
                        onSyncNow?.invoke()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (online) "Online" else "Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (onSyncNow != null) {
                IconButton(onClick = onSyncNow) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = "Sincronizar",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Botón de alternancia de tema claro/oscuro
            IconButton(onClick = { AlumnoThemeState.toggle() }) {
                Icon(
                    imageVector = if (AlumnoThemeState.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                    contentDescription = "Alternar tema claro/oscuro",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Botón de menú hamburguesa en el extremo DERECHO para abrir el End Navigation Drawer
            if (openDrawer != null) {
                IconButton(onClick = openDrawer) {
                    Icon(
                        imageVector = Icons.Outlined.Menu,
                        contentDescription = "Abrir menú lateral derecho",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    )
}

@Composable
fun ConnectivityBanner(
    conectado: Boolean,
    pendientesCount: Int,
    modoOfflineSimulado: Boolean,
    onToggleModoOffline: () -> Unit,
    onForzarSync: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = if (conectado) Color(0xFF0A2E22) else Color(0xFF332110),
        animationSpec = tween(350),
        label = "ColorConnectivityBanner"
    )
    val accentColor by animateColorAsState(
        targetValue = if (conectado) Color(0xFF10B981) else Color(0xFFF59E0B),
        animationSpec = tween(350),
        label = "AccentConnectivityBanner"
    )

    Surface(
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 0.5.dp, color = accentColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 5.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = if (conectado) Icons.Default.CloudDone else Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (conectado) {
                        if (pendientesCount == 0) "Conectado y sincronizado con Room"
                        else "Conectado · $pendientesCount operación(es) en cola"
                    } else {
                        "Modo sin conexión · $pendientesCount guardada(s) en Room"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF1F5F9)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = onToggleModoOffline,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        if (modoOfflineSimulado) "Conectar" else "Modo Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor
                    )
                }
                if (pendientesCount > 0 && conectado) {
                    TextButton(
                        onClick = onForzarSync,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Sync", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun UniversityCard(
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    val borderStroke = BorderStroke(
        width = 1.dp,
        color = (accentColor ?: MaterialTheme.colorScheme.outlineVariant).copy(alpha = 0.38f)
    )
    val cardModifier = modifier
        .fillMaxWidth()
        .shadow(
            elevation = 4.dp,
            shape = shape,
            ambientColor = accentColor ?: MaterialTheme.colorScheme.primary,
            spotColor = accentColor ?: MaterialTheme.colorScheme.primary
        )
        .then(if (onClick != null) Modifier.clip(shape).clickable { onClick() } else Modifier)

    Surface(
        modifier = cardModifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        border = borderStroke,
        tonalElevation = 2.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (accentColor != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(accentColor, accentColor.copy(alpha = 0.12f))
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
fun ShimmerLoadingList(itemsCount: Int = 3, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ShimmerBrush")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ShimmerTranslate"
    )

    val shimmerColors = listOf(
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    )

    val brush = Brush.linearGradient(
        colors = shimmerColors,
        start = Offset.Zero,
        end = Offset(x = translateAnim, y = translateAnim)
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        repeat(itemsCount) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(brush))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.fillMaxWidth(0.65f).height(15.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                        Box(modifier = Modifier.fillMaxWidth(0.88f).height(11.dp).clip(RoundedCornerShape(6.dp)).background(brush))
                    }
                }
            }
        }
    }
}

@Composable
fun ShimmerSkeletonList(itemsCount: Int = 3) {
    ShimmerLoadingList(itemsCount = itemsCount)
}

@Composable
fun AttendanceTrafficLight(
    cursoNombre: String,
    porcentajeInasistencia: Double,
    sesionesDictadas: Int,
    faltasEfectivas: Int,
    faltasJustificadas: Int,
    faltasRestantes: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val semaforoColor = when {
        porcentajeInasistencia > 20.0 -> Color(0xFFEF4444)
        porcentajeInasistencia >= 10.0 -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }

    val estadoChip = when {
        porcentajeInasistencia > 20.0 -> "Desaprobado por inasistencia (>20%)"
        porcentajeInasistencia >= 10.0 -> "Te quedan $faltasRestantes falta(s) antes del 20%"
        else -> "Asistencia regular (<10%)"
    }

    val progresoAnimado by animateFloatAsState(
        targetValue = (porcentajeInasistencia.toFloat() / 25f).coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "ProgresoSemaforo"
    )

    UniversityCard(
        modifier = modifier,
        accentColor = semaforoColor,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(52.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = semaforoColor.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = semaforoColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progresoAnimado,
                        useCenter = false,
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Text(
                    text = "${String.format("%.0f", porcentajeInasistencia)}%",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = semaforoColor
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = cursoNombre,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "$faltasEfectivas falta(s) en $sesionesDictadas sesiones · $faltasJustificadas justificada(s)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { progresoAnimado },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = semaforoColor,
                    trackColor = semaforoColor.copy(alpha = 0.15f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (porcentajeInasistencia >= 10.0) Icons.Default.Warning else Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = semaforoColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = estadoChip,
                        style = MaterialTheme.typography.labelSmall,
                        color = semaforoColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
fun MLRiskCard(
    alumnoNombre: String,
    cursoNombre: String,
    probabilidad: Double,
    pctInasistencias: Double,
    notaParcial: Double,
    entregasIncompletas: Int,
    pensionVencida: Boolean,
    onProgramarTutoria: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pct = (probabilidad * 100.0).coerceIn(0.0, 100.0)
    val severidad = when {
        pct >= 60.0 -> "ALTO (>60%)"
        pct >= 30.0 -> "MEDIO (30-60%)"
        else -> "BAJO (<30%)"
    }
    val colorRiesgo = when {
        pct >= 60.0 -> Color(0xFFEF4444)
        pct >= 30.0 -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }

    UniversityCard(modifier = modifier, accentColor = colorRiesgo) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(alumnoNombre, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(cursoNombre, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Surface(color = colorRiesgo.copy(alpha = 0.16f), shape = RoundedCornerShape(999.dp)) {
                Text(
                    text = "$severidad · ${String.format("%.1f", pct)}%",
                    color = colorRiesgo,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = onProgramarTutoria,
            colors = ButtonDefaults.buttonColors(containerColor = colorRiesgo),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Programar Tutoría / Acción de Apoyo", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CountdownTimerQR(
    contenidoQr: String,
    segundosRestantes: Int,
    subtitulo: String? = null,
    modifier: Modifier = Modifier
) {
    val progreso by animateFloatAsState(
        targetValue = (segundosRestantes / 30f).coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = "CountdownProgress"
    )
    val colorBarra = when {
        segundosRestantes > 10 -> Color(0xFF10B981)
        segundosRestantes > 5 -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    UniversityCard(modifier = modifier, accentColor = MaterialTheme.colorScheme.primary) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Código QR Firmado (30s)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = colorBarra.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = "${segundosRestantes}s restantes",
                        color = colorBarra,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progreso },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = colorBarra,
                trackColor = colorBarra.copy(alpha = 0.15f)
            )

            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(172.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.5.dp, colorBarra.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val grid = 15
                    val cellW = size.width / grid
                    val cellH = size.height / grid
                    val seed = contenidoQr.hashCode()
                    for (r in 0 until grid) {
                        for (c in 0 until grid) {
                            val isCorner = (r < 4 && c < 4) || (r < 4 && c >= grid - 4) || (r >= grid - 4 && c < 4)
                            val bit = ((seed shr ((r * grid + c) % 28)) and 1) == 1 || isCorner
                            if (bit) {
                                drawRect(
                                    color = Color(0xFF0A0F1D),
                                    topLeft = Offset(c * cellW, r * cellH),
                                    size = Size(cellW * 0.9f, cellH * 0.9f)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = contenidoQr,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            if (subtitulo != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun PensionCreditCard(
    periodo: String,
    monto: Double,
    vencimiento: String,
    estado: String,
    codigoRecaudacion: String = "2026-104512",
    nroOperacionBanco: String? = null,
    onPagarClick: (() -> Unit)? = null
) {
    val pagada = estado.equals("PAGADA", ignoreCase = true)
    val vencida = estado.equals("VENCIDA", ignoreCase = true)
    val badgeColor = when {
        pagada -> Color(0xFF10B981)
        vencida -> Color(0xFFEF4444)
        else -> Color(0xFFF59E0B)
    }

    UniversityCard(accentColor = badgeColor) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "RECAUDACIÓN · BANCO ANDINO",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Cuota $periodo",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                color = badgeColor.copy(alpha = 0.16f),
                shape = RoundedCornerShape(999.dp)
            ) {
                Text(
                    text = estado.uppercase(),
                    color = badgeColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    "Código Recaudación: $codigoRecaudacion",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Vence: $vencimiento" + (nroOperacionBanco?.let { " · Op: $it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "S/ ${String.format("%.2f", monto)}",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold
            )
        }

        if (!pagada && onPagarClick != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onPagarClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Generar Cobro QR · Banco Andino", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun QRDisplayView(
    contenidoQr: String,
    segundosRestantes: Int? = null,
    subtitulo: String? = null,
    modifier: Modifier = Modifier
) {
    CountdownTimerQR(
        contenidoQr = contenidoQr,
        segundosRestantes = segundosRestantes ?: 30,
        subtitulo = subtitulo,
        modifier = modifier
    )
}

@Composable
fun QRScannerView(
    tokenDetectado: String?,
    segundosRestantes: Int,
    onEscanearClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AnimatedVisibility(
            visible = tokenDetectado != null,
            enter = fadeIn() + expandVertically()
        ) {
            if (tokenDetectado != null) {
                CountdownTimerQR(
                    contenidoQr = tokenDetectado,
                    segundosRestantes = segundosRestantes,
                    subtitulo = "✓ Token QR firmado capturado (<100 m del aula)"
                )
            }
        }

        if (tokenDetectado == null) {
            UniversityCard(accentColor = MaterialTheme.colorScheme.primary) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Lector Óptico QR + Geofence (< 100 m)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Escanea el código proyectado por el docente para registrar asistencia.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onEscanearClick,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Escanear QR de Sesión", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun ItemCard(
    titulo: String,
    subtitulo: String,
    etiqueta: String? = null,
    colorEtiqueta: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    contenidoExtra: (@Composable ColumnScope.() -> Unit)? = null
) {
    UniversityCard(
        accentColor = if (etiqueta != null) colorEtiqueta else null,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                titulo,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (etiqueta != null) {
                Surface(
                    color = colorEtiqueta.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = etiqueta,
                        color = colorEtiqueta,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            subtitulo,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (contenidoExtra != null) {
            Spacer(modifier = Modifier.height(10.dp))
            contenidoExtra()
        }
    }
}

@Composable
fun EmptyStateView(mensaje: String, subtitulo: String? = null) {
    UniversityCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Inbox,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(mensaje, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (subtitulo != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    subtitulo,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
