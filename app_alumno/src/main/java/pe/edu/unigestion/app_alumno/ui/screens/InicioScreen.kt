package pe.edu.unigestion.app_alumno.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.edu.unigestion.app_alumno.model.EstadoPension
import pe.edu.unigestion.app_alumno.model.NivelInasistencia
import pe.edu.unigestion.app_alumno.ui.components.AttendanceTrafficLight
import pe.edu.unigestion.app_alumno.ui.components.ShimmerLoadingList
import pe.edu.unigestion.app_alumno.ui.components.UniTopAppBar
import pe.edu.unigestion.app_alumno.ui.components.UniversityCard
import pe.edu.unigestion.app_alumno.ui.navigation.Rutas
import pe.edu.unigestion.app_alumno.viewmodel.AcademicoViewModel
import pe.edu.unigestion.app_alumno.viewmodel.AuthViewModel

@Composable
fun AlumnoDashboardScreen(onAbrir: (String) -> Unit, onSalir: () -> Unit) {
    InicioScreen(onAbrir = onAbrir, onSalir = onSalir)
}

@Composable
fun AlumnoHomeScreen(onAbrir: (String) -> Unit, onSalir: () -> Unit) {
    InicioScreen(onAbrir = onAbrir, onSalir = onSalir)
}

/**
 * Vista 1 (App Alumno): Inicio / Resumen Académico.
 * Muestra estado de matrícula, métrica de créditos, promedio ponderado (C1, EP, C2, EF)
 * y resumen general del semáforo de asistencias de todos sus cursos inscritos.
 */
@Composable
fun InicioScreen(onAbrir: (String) -> Unit, onSalir: () -> Unit) {
    val vm: AcademicoViewModel = viewModel()
    val authVm: AuthViewModel = viewModel()

    val estadoAuth by authVm.estado.collectAsState()
    val pensiones by vm.pensiones.collectAsState()
    val matriculas by vm.matriculasAlumno.collectAsState()
    val inasistencias by vm.inasistencias.collectAsState()
    val mensajeSync by vm.mensajeSync.collectAsState()

    val vencidas = pensiones.count { it.estado == EstadoPension.VENCIDA }
    val creditosInscritos = (matriculas.size * 4).coerceAtLeast(16)
    val cursosEnVerde = inasistencias.count { it.resumen.nivel == NivelInasistencia.VERDE }
    val cursosEnAlerta = inasistencias.count { it.resumen.nivel != NivelInasistencia.VERDE }
    val nombreAlumno = estadoAuth.usuario?.nombre ?: "Valeria Ramírez"
    val promedios = matriculas.mapNotNull { it.promedioPonderado }
    val promedioSemestral = if (promedios.isEmpty()) 0.0 else promedios.average()

    LaunchedEffect(Unit) {
        vm.refrescarAlumnoActivo()
    }

    Scaffold(
        topBar = {
            UniTopAppBar(
                title = "Resumen Académico",
                subtitle = "$nombreAlumno · Ciclo 2026-2",
                onSyncNow = { vm.forzarSincronizacionManual() }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            mensajeSync?.let { msg ->
                UniversityCard(accentColor = Color(0xFF10B981)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { vm.limpiarMensajeSync() }) { Text("Cerrar") }
                    }
                }
            }

            // 1. Fila de Métricas Compactas: Estado de Matrícula y Carga Académica
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                UniversityCard(
                    modifier = Modifier.weight(1f),
                    accentColor = if (vencidas == 0) Color(0xFF10B981) else Color(0xFFF59E0B),
                    onClick = { onAbrir(Rutas.PENSIONES) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (vencidas == 0) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = if (vencidas == 0) Color(0xFF10B981) else Color(0xFFF59E0B),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "MATRÍCULA",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (vencidas == 0) "Habilitada" else "Deuda ($vencidas)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (vencidas == 0) Color(0xFF10B981) else Color(0xFFF59E0B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (vencidas == 0) "0 cuotas vencidas" else "Regularizar en Caja QR",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                UniversityCard(
                    modifier = Modifier.weight(1f),
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onAbrir(Rutas.CALIFICACIONES) }
                ) {
                    Text(
                        text = "CARGA · PROMEDIO",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${matriculas.size} Cursos · PF ${String.format("%.1f", promedioSemestral)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$creditosInscritos créditos · C1, EP, C2, EF",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // 2. Barra de Acciones Directas Desplazable (Nunca rompe texto en vertical)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onAbrir(Rutas.ASISTENCIA) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.QrCodeScanner, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Asistencia QR", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onAbrir(Rutas.CALIFICACIONES) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.Grade, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Notas (C1/EP/C2/EF)", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onAbrir(Rutas.CURSOS) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Catálogo (30)", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onAbrir(Rutas.PENSIONES) },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pagos QR", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }

            // 3. Resumen General del Semáforo de Asistencias
            UniversityCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mis Asignaturas Matriculadas (${inasistencias.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Regla RN-02: Límite máximo de 20% de inasistencias no justificadas",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { onAbrir(Rutas.ASISTENCIA) }) {
                        Text("Ver detalle →", maxLines = 1)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = Color(0xFF10B981).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "● $cursosEnVerde en Verde (<10%)",
                            color = Color(0xFF10B981),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "▲ $cursosEnAlerta en Seguimiento (≥10%)",
                            color = Color(0xFFF59E0B),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            if (inasistencias.isEmpty()) {
                ShimmerLoadingList(itemsCount = 3)
            } else {
                inasistencias.forEach { item ->
                    val r = item.resumen
                    AttendanceTrafficLight(
                        cursoNombre = "${item.curso.nombre} · ${item.curso.aula}",
                        porcentajeInasistencia = r.porcentaje,
                        sesionesDictadas = r.sesionesDictadas,
                        faltasEfectivas = r.faltasEfectivas,
                        faltasJustificadas = r.faltasJustificadasAprobadas,
                        faltasRestantes = r.faltasRestantesAntesDelLimite,
                        onClick = { onAbrir(Rutas.ASISTENCIA) }
                    )
                }
            }
        }
    }
}
