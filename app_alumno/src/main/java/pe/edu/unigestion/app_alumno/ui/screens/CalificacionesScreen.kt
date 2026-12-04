package pe.edu.unigestion.app_alumno.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Room
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.edu.unigestion.app_alumno.ui.components.EmptyStateView
import pe.edu.unigestion.app_alumno.ui.components.UniTopAppBar
import pe.edu.unigestion.app_alumno.ui.components.UniversityCard
import pe.edu.unigestion.app_alumno.viewmodel.AcademicoViewModel

/**
 * Vista 5 (App Alumno): Calificaciones, Promedio Ponderado (C1, EP, C2, EF) y Calendario Académico.
 * Muestra las 4 evaluaciones oficiales por curso:
 * - Consolidado 1 (C1 - 20%)
 * - Examen Parcial (EP - 25%)
 * - Consolidado 2 (C2 - 20%)
 * - Examen Final (EF - 35%)
 * Y el Promedio Final ponderado (PF) junto con docente, salón y horario.
 */
@Composable
fun CalificacionesScreen(onVolver: () -> Unit) {
    val vm: AcademicoViewModel = viewModel()
    val matriculas by vm.matriculasAlumno.collectAsState()
    val inasistencias by vm.inasistencias.collectAsState()
    val cursosTodos by vm.cursosFiltrados.collectAsState()

    val cursoPorId = remember(inasistencias, cursosTodos) {
        val map = cursosTodos.associateBy { it.id }.toMutableMap()
        inasistencias.forEach { map[it.curso.id] = it.curso }
        map
    }
    val inasistenciasPorCurso = remember(inasistencias) {
        inasistencias.associateBy { it.curso.id }
    }

    val notasValidas = matriculas.mapNotNull { it.promedioPonderado }
    val promedioGeneral = if (notasValidas.isEmpty()) 0.0 else notasValidas.average()
    val creditosTotales = matriculas.sumOf { cursoPorId[it.cursoId]?.creditos ?: 4 }

    var mostrarCalendario by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            UniTopAppBar(
                title = "Notas (C1, EP, C2, EF) y Promedio",
                subtitle = "${matriculas.size} cursos inscritos · $creditosTotales créditos",
                onBack = onVolver,
                onSyncNow = { vm.forzarSincronizacionManual() }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Resumen de Promedio Ponderado Semestral
            item {
                val colorProm = if (promedioGeneral >= 10.5) Color(0xFF10B981) else Color(0xFFEF4444)
                UniversityCard(accentColor = colorProm) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PROMEDIO PONDERADO SEMESTRAL",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Fórmula: 20% C1 + 25% EP + 20% C2 + 35% EF",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${matriculas.size} asignaturas activas · Escala vigesimal (0 a 20)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            color = colorProm.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = String.format("%.2f", promedioGeneral),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = colorProm
                                )
                                Text(
                                    text = if (promedioGeneral >= 10.5) "INVICTO" else "EN RIESGO",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = colorProm
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { mostrarCalendario = !mostrarCalendario },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (mostrarCalendario) "Ocultar Calendario de Evaluaciones 2026-2"
                            else "Ver Calendario Académico de Evaluaciones (C1, EP, C2, EF)"
                        )
                    }
                }
            }

            // 2. Calendario Académico desplegable (Semana 5/8 Extra)
            if (mostrarCalendario) {
                item {
                    UniversityCard(accentColor = MaterialTheme.colorScheme.primary) {
                        Text(
                            text = "Calendario Académico Oficial · Ciclo 2026-2",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val hitos = listOf(
                            Triple("Matrícula Regular y Asignación de Aulas", "Semana 1", "COMPLETADO"),
                            Triple("Consolidado 1 (C1 · Peso 20%)", "Semana 4", "CALIFICADO"),
                            Triple("Examen Parcial (EP · Peso 25%)", "Semana 8", "CALIFICADO"),
                            Triple("Consolidado 2 (C2 · Peso 20%)", "Semana 12", "EN CURSO"),
                            Triple("Examen Final (EF · Peso 35%)", "Semana 16", "PROGRAMADO")
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            hitos.forEach { (evento, semana, estado) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(evento, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                        Text(semana, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(
                                        text = estado,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Lista de Cursos con sus 4 Notas (C1, EP, C2, EF) y Promedio Final
            if (matriculas.isEmpty()) {
                item {
                    EmptyStateView(
                        mensaje = "Sin cursos matriculados",
                        subtitulo = "Inscríbete en asignaturas desde el Catálogo de Cursos."
                    )
                }
            } else {
                items(matriculas, key = { it.id }) { m ->
                    val curso = cursoPorId[m.cursoId]
                    val inasistenciaInfo = inasistenciasPorCurso[m.cursoId]
                    val nombreCurso = curso?.nombre ?: "Asignatura ${m.cursoId.uppercase()}"
                    val docente = curso?.docente ?: "Ing. Carlos Mendoza"
                    val aula = curso?.aula ?: "Lab 402 - Pab. A"
                    val horario = curso?.horario ?: "Lun/Mié 08:00-10:00"
                    val creditos = curso?.creditos ?: 4

                    val pf = m.promedioPonderado ?: 0.0
                    val aprobado = pf >= 10.5
                    val colorNota = if (aprobado) Color(0xFF10B981) else Color(0xFFEF4444)

                    UniversityCard(accentColor = colorNota) {
                        // Cabecera del curso
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${m.cursoId.uppercase()} · $nombreCurso",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.Person,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$docente · $creditos créditos",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Outlined.Room,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "$aula · ",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Icon(
                                        Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        modifier = Modifier.size(13.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = horario,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = colorNota.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "PF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorNota
                                    )
                                    Text(
                                        text = if (m.promedioPonderado != null) String.format("%.1f", pf) else "--",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = colorNota
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Grilla limpia de 4 evaluaciones: C1 (20%), EP (25%), C2 (20%), EF (35%)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NotaComponenteBox(
                                etiqueta = "C1 (20%)",
                                valor = m.notaC1,
                                modifier = Modifier.weight(1f)
                            )
                            NotaComponenteBox(
                                etiqueta = "EP (25%)",
                                valor = m.notaEP,
                                modifier = Modifier.weight(1f)
                            )
                            NotaComponenteBox(
                                etiqueta = "C2 (20%)",
                                valor = m.notaC2,
                                modifier = Modifier.weight(1f)
                            )
                            NotaComponenteBox(
                                etiqueta = "EF (35%)",
                                valor = m.notaEF,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Pie de tarjeta: estado de aprobación e inasistencias del curso
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val pctInasist = inasistenciaInfo?.resumen?.porcentaje ?: 0.0
                            Text(
                                text = "Inasistencia: ${String.format("%.1f", pctInasist)}% (Máx. 20%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (m.promedioPonderado == null) "EN EVALUACIÓN"
                                else if (aprobado) "✓ APROBADO"
                                else "⚠ REQUIERE RECUPERACIÓN",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colorNota
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotaComponenteBox(
    etiqueta: String,
    valor: Double?,
    modifier: Modifier = Modifier
) {
    val aprobado = (valor ?: 0.0) >= 10.5
    val colorValor = when {
        valor == null -> MaterialTheme.colorScheme.onSurfaceVariant
        aprobado -> Color(0xFF10B981)
        else -> Color(0xFFEF4444)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
            .border(
                width = 1.dp,
                color = colorValor.copy(alpha = 0.3f),
                shape = RoundedCornerShape(10.dp)
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = etiqueta,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = valor?.let { String.format("%.1f", it) } ?: "--",
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            color = colorValor,
            textAlign = TextAlign.Center
        )
    }
}
