package pe.edu.unigestion.app_alumno.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.UploadFile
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
import pe.edu.unigestion.app_alumno.data.repository.FaltaJustificable
import pe.edu.unigestion.app_alumno.ui.components.AttendanceTrafficLight
import pe.edu.unigestion.app_alumno.ui.components.EmptyStateView
import pe.edu.unigestion.app_alumno.ui.components.QRScannerView
import pe.edu.unigestion.app_alumno.ui.components.ShimmerLoadingList
import pe.edu.unigestion.app_alumno.ui.components.UniTopAppBar
import pe.edu.unigestion.app_alumno.ui.components.UniversityCard
import pe.edu.unigestion.app_alumno.viewmodel.AcademicoViewModel
import pe.edu.unigestion.app_alumno.viewmodel.UbicacionSimulada

@Composable
fun AsistenciasQrScreen(onVolver: () -> Unit) {
    AsistenciaScreen(onVolver = onVolver)
}

/**
 * Vista 3 (App Alumno): Asistencia QR + Control de Inasistencias + Justificación con Adjunto Real.
 * - Escáner de QR rotativo cada 30 segundos con validación GPS Haversine (<100 m).
 * - Semáforo por curso matriculado (Verde <10%, Ámbar 10%-20%, Rojo >20%).
 * - Modal para justificar faltas con selector real de fotos/documentos (GetContent) y plantillas rápidas.
 */
@Composable
fun AsistenciaScreen(onVolver: () -> Unit) {
    val vm: AcademicoViewModel = viewModel()
    val sesiones by vm.sesionesAbiertas.collectAsState()
    val estadoQr by vm.estadoQr.collectAsState()
    val marcaje by vm.estadoMarcaje.collectAsState()
    val inasistencias by vm.inasistencias.collectAsState()
    val faltasJustificables by vm.faltasJustificables.collectAsState()
    val estadoJust by vm.estadoJustificacion.collectAsState()
    val cursosTodos by vm.cursosFiltrados.collectAsState()

    val cursoPorId = remember(cursosTodos, inasistencias) {
        val map = cursosTodos.associateBy { it.id }.toMutableMap()
        inasistencias.forEach { map[it.curso.id] = it.curso }
        map
    }

    var sesionSeleccionadaId by rememberSaveable { mutableStateOf<String?>(null) }
    var ubicacion by rememberSaveable { mutableStateOf(UbicacionSimulada.EN_AULA) }

    // Estado del modal de justificación
    var faltaModal by remember { mutableStateOf<FaltaJustificable?>(null) }
    var motivoJustificacion by rememberSaveable { mutableStateOf("") }
    var archivoEvidencia by rememberSaveable { mutableStateOf("content://evidencias/certificado_medico_minsa.pdf") }

    // Selector real de archivos / fotos del dispositivo Android
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            archivoEvidencia = uri.toString()
        }
    }

    LaunchedEffect(Unit) {
        vm.cargarSesionesAbiertas()
    }

    LaunchedEffect(sesiones) {
        if (sesionSeleccionadaId == null || sesiones.none { it.id == sesionSeleccionadaId }) {
            sesionSeleccionadaId = sesiones.firstOrNull()?.id
        }
    }

    // Modal limpio de Justificación de Inasistencia con Adjunto de Foto / Documento
    faltaModal?.let { falta ->
        AlertDialog(
            onDismissRequest = {
                faltaModal = null
                vm.limpiarEstadoJustificacion()
            },
            title = {
                Text(
                    text = "Justificar Inasistencia",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${falta.cursoNombre} · Fecha: ${falta.sesion?.fecha ?: "Sesión registrada"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = motivoJustificacion,
                        onValueChange = { motivoJustificacion = it },
                        label = { Text("Sustento detallado de la inasistencia") },
                        placeholder = { Text("Ej. Atención médica de urgencia / comisión académica...") },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = "Adjuntar Foto o Documento Sustentatorio (PDF / JPG):",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )

                    // Botones para abrir el selector nativo de galería o documentos
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { filePickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Subir Foto", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = { filePickerLauncher.launch("*/*") },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Subir PDF/Doc", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Plantillas rápidas de respaldo para pruebas en emulador
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Certificado Médico PDF" to "content://evidencias/certificado_medico_minsa.pdf",
                            "Receta Clínica JPG" to "content://evidencias/receta_clinica_firmada.jpg",
                            "Oficio Decanato PDF" to "content://evidencias/oficio_representacion.pdf"
                        ).forEach { (etiqueta, ruta) ->
                            FilterChip(
                                selected = archivoEvidencia == ruta,
                                onClick = { archivoEvidencia = ruta },
                                label = { Text(etiqueta, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                            )
                        }
                    }

                    // Vista previa del archivo adjunto
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (archivoEvidencia.endsWith(".pdf")) Icons.Outlined.PictureAsPdf else Icons.Outlined.AttachFile,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Archivo adjunto listo para envío:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = archivoEvidencia.substringAfterLast('/'),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    estadoJust.mensaje?.let { msg ->
                        Text(
                            text = msg,
                            color = if (estadoJust.exito == true) Color(0xFF10B981) else MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        vm.enviarJustificacion(
                            asistenciaId = falta.asistencia.id,
                            motivo = motivoJustificacion,
                            evidenciaUrl = archivoEvidencia
                        )
                    },
                    enabled = !estadoJust.enviando && motivoJustificacion.isNotBlank(),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (estadoJust.enviando) "Enviando..." else "Enviar con Evidencia")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        faltaModal = null
                        vm.limpiarEstadoJustificacion()
                    }
                ) {
                    Text("Cerrar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            UniTopAppBar(
                title = "Asistencia QR y Semáforo",
                subtitle = "RN-01 (QR 30s + GPS <100m) · RN-02 (Límite 20%)",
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Lector QR Rotativo 30s + Validación GPS
            item {
                UniversityCard(accentColor = MaterialTheme.colorScheme.primary) {
                    Text(
                        text = "1. Registro de Asistencia por QR Rotativo (30 s)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Selecciona la sesión de clase activa (de tus cursos matriculados) y tu ubicación GPS:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // Selector horizontal desplazable de sesiones abiertas (evita texto vertical)
                    if (sesiones.isEmpty()) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No tienes asignaturas matriculadas con sesiones abiertas. Matricúlate desde la pestaña Cursos para habilitar el marcaje.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            sesiones.forEach { s ->
                                val nombreCurso = cursoPorId[s.cursoId]?.nombre ?: "Curso ${s.cursoId.uppercase()}"
                                val aulaCurso = cursoPorId[s.cursoId]?.aula ?: "Aula"
                                FilterChip(
                                    selected = sesionSeleccionadaId == s.id,
                                    onClick = {
                                        sesionSeleccionadaId = s.id
                                        vm.limpiarQr()
                                    },
                                    label = {
                                        Text(
                                            "${s.cursoId.uppercase()} · $nombreCurso ($aulaCurso · ${s.inicio})",
                                            maxLines = 1
                                        )
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    // Selector horizontal desplazable de Geocerca Haversine
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        UbicacionSimulada.entries.forEach { u ->
                            FilterChip(
                                selected = ubicacion == u,
                                onClick = { ubicacion = u },
                                label = { Text(u.etiqueta, style = MaterialTheme.typography.labelSmall, maxLines = 1) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    QRScannerView(
                        tokenDetectado = estadoQr.token?.aTexto(),
                        segundosRestantes = estadoQr.segundosRestantes,
                        onEscanearClick = {
                            sesionSeleccionadaId?.let { vm.escanearQr(it) }
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { sesionSeleccionadaId?.let { vm.escanearQrVencido(it) } },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Simular QR >30s", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { sesionSeleccionadaId?.let { vm.marcarAsistencia(it, ubicacion) } },
                            enabled = estadoQr.token != null && !marcaje.cargando,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Confirmar Asistencia", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    marcaje.mensaje?.let { msg ->
                        Spacer(modifier = Modifier.height(8.dp))
                        val colorMsg = if (marcaje.exito) Color(0xFF10B981) else Color(0xFFEF4444)
                        Text(
                            text = msg,
                            color = colorMsg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 2. Semáforo de Inasistencias por Curso
            item {
                Text(
                    text = "2. Semáforo de Inasistencias por Asignatura (${inasistencias.size} cursos)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (inasistencias.isEmpty()) {
                item { ShimmerLoadingList(itemsCount = 3) }
            } else {
                items(inasistencias, key = { it.curso.id }) { item ->
                    val r = item.resumen
                    AttendanceTrafficLight(
                        cursoNombre = "${item.curso.nombre} (${item.curso.aula})",
                        porcentajeInasistencia = r.porcentaje,
                        sesionesDictadas = r.sesionesDictadas,
                        faltasEfectivas = r.faltasEfectivas,
                        faltasJustificadas = r.faltasJustificadasAprobadas,
                        faltasRestantes = r.faltasRestantesAntesDelLimite
                    )
                }
            }

            // 3. Faltas Registradas y Solicitud de Justificación con Adjunto
            item {
                Text(
                    text = "3. Solicitud de Justificación Documentada",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (faltasJustificables.isEmpty()) {
                item {
                    EmptyStateView(
                        mensaje = "No tienes inasistencias pendientes por justificar",
                        subtitulo = "Todas tus faltas están justificadas o tus cursos están al día."
                    )
                }
            } else {
                items(faltasJustificables, key = { it.asistencia.id }) { f ->
                    UniversityCard(accentColor = Color(0xFFF59E0B)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = f.cursoNombre,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Sesión: ${f.sesion?.fecha ?: "Registrada"} · Horario ${f.sesion?.inicio ?: "08:00"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            FilledTonalButton(
                                onClick = {
                                    motivoJustificacion = ""
                                    faltaModal = f
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Outlined.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Justificar", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}
