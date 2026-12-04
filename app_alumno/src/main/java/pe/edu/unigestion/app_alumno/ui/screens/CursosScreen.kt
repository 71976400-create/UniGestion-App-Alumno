package pe.edu.unigestion.app_alumno.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Room
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.edu.unigestion.app_alumno.ui.components.EmptyStateView
import pe.edu.unigestion.app_alumno.ui.components.UniTopAppBar
import pe.edu.unigestion.app_alumno.ui.components.UniversityCard
import pe.edu.unigestion.app_alumno.viewmodel.AcademicoViewModel

/**
 * Vista 2 (App Alumno): Catálogo y Matrícula (30 asignaturas).
 * Incluye buscador reactivo superior, chips de filtro rápido (Facultad, Ciclo, Modalidad),
 * información de Docente, Salón/Aula, Horario, Créditos y vacantes en tiempo real.
 */
@Composable
fun CursosScreen(onVolver: () -> Unit) {
    val vm: AcademicoViewModel = viewModel()
    val cursos by vm.cursosFiltrados.collectAsState()
    val facultades by vm.facultades.collectAsState()
    val filtroFac by vm.filtroFacultad.collectAsState()
    val filtroCiclo by vm.filtroCiclo.collectAsState()
    val filtroMod by vm.filtroModalidad.collectAsState()
    val soloVacantes by vm.soloConVacantes.collectAsState()
    val estadoMat by vm.estadoMatricula.collectAsState()
    val matriculas by vm.matriculasAlumno.collectAsState()

    var queryBusqueda by rememberSaveable { mutableStateOf("") }
    val inscritosIds = remember(matriculas) { matriculas.map { it.cursoId }.toSet() }

    val cursosConBusqueda = remember(cursos, queryBusqueda) {
        if (queryBusqueda.isBlank()) cursos
        else {
            val q = queryBusqueda.trim().lowercase()
            cursos.filter {
                it.nombre.lowercase().contains(q) ||
                    it.id.lowercase().contains(q) ||
                    it.facultad.lowercase().contains(q) ||
                    it.docente.lowercase().contains(q) ||
                    it.aula.lowercase().contains(q)
            }
        }
    }

    Scaffold(
        topBar = {
            UniTopAppBar(
                title = "Catálogo y Matrícula (${cursosConBusqueda.size})",
                subtitle = "${matriculas.size} cursos inscritos · RN-04 Deuda Cero",
                onBack = onVolver,
                onSyncNow = { vm.forzarSincronizacionManual() }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Buscador Reactivo Superior
            OutlinedTextField(
                value = queryBusqueda,
                onValueChange = { queryBusqueda = it },
                placeholder = { Text("Buscar por curso, docente, salón o facultad...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (queryBusqueda.isNotEmpty()) {
                        IconButton(onClick = { queryBusqueda = "" }) {
                            Icon(Icons.Outlined.Clear, contentDescription = "Limpiar búsqueda")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // 2. Chips de Filtro Rápido (Facultad)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filtroFac == null,
                    onClick = { vm.alternarFacultad(null) },
                    label = { Text("Todas las Facultades", maxLines = 1) }
                )
                facultades.forEach { fac ->
                    FilterChip(
                        selected = filtroFac == fac,
                        onClick = { vm.alternarFacultad(fac) },
                        label = { Text(fac, maxLines = 1) }
                    )
                }
            }

            // 3. Chips de Filtro Rápido (Modalidad, Vacantes y Ciclo)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = soloVacantes,
                    onClick = { vm.alternarSoloConVacantes() },
                    label = { Text("Solo con vacantes", maxLines = 1) }
                )
                listOf("Presencial", "Virtual").forEach { mod ->
                    FilterChip(
                        selected = filtroMod == mod,
                        onClick = { vm.alternarModalidad(mod) },
                        label = { Text(mod, maxLines = 1) }
                    )
                }
                (1..10).forEach { c ->
                    FilterChip(
                        selected = filtroCiclo == c,
                        onClick = { vm.alternarCiclo(c) },
                        label = { Text("Ciclo $c", maxLines = 1) }
                    )
                }
            }

            estadoMat.mensaje?.let { msg ->
                val esExito = estadoMat.exito == true
                UniversityCard(accentColor = if (esExito) Color(0xFF10B981) else Color(0xFFEF4444)) {
                    Text(
                        text = msg,
                        color = if (esExito) Color(0xFF10B981) else Color(0xFFEF4444),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (cursosConBusqueda.isEmpty()) {
                EmptyStateView(
                    mensaje = "Sin resultados para tu búsqueda",
                    subtitulo = "Prueba modificando el texto o limpiando los filtros rápidos."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(cursosConBusqueda, key = { it.id }) { curso ->
                        val yaInscrito = curso.id in inscritosIds
                        val colorVacante = if (curso.tieneVacantes) Color(0xFF10B981) else Color(0xFFEF4444)

                        UniversityCard(accentColor = if (yaInscrito) Color(0xFF8B5CF6) else colorVacante) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${curso.id.uppercase()} · ${curso.nombre}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${curso.facultad} · Ciclo ${curso.ciclo} · ${curso.creditos} créditos · ${curso.modalidad.valor}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    color = colorVacante.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Text(
                                        text = "${curso.vacantesDisponibles} vacantes",
                                        color = colorVacante,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Información de Docente, Salón y Horario
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = curso.docente,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Outlined.Room,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${curso.aula}  ·  ",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = curso.horario,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Ocupación: ${curso.matriculados}/${curso.cupoMaximo} inscritos",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = { vm.matricular(curso.id) },
                                    enabled = !yaInscrito && curso.tieneVacantes && !estadoMat.procesando,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        when {
                                            yaInscrito -> "✓ Matriculado"
                                            !curso.tieneVacantes -> "Sin Cupo"
                                            else -> "Matricularme"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
