package pe.edu.unigestion.app_alumno.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unigestion.app_alumno.data.remote.ServidorMockInterceptor
import pe.edu.unigestion.app_alumno.data.repository.AcademicoRepository
import pe.edu.unigestion.app_alumno.data.repository.AlertaInasistencia
import pe.edu.unigestion.app_alumno.data.repository.AuthRepository
import pe.edu.unigestion.app_alumno.data.repository.FaltaJustificable
import pe.edu.unigestion.app_alumno.data.repository.InasistenciaCurso
import pe.edu.unigestion.app_alumno.data.repository.PagoResultado
import pe.edu.unigestion.app_alumno.data.repository.SyncRepository
import pe.edu.unigestion.app_alumno.util.EstadoConexion
import pe.edu.unigestion.app_alumno.worker.SyncWorker
import pe.edu.unigestion.app_alumno.model.Curso
import pe.edu.unigestion.app_alumno.model.Matricula
import pe.edu.unigestion.app_alumno.model.Pension
import pe.edu.unigestion.app_alumno.model.Sesion
import pe.edu.unigestion.app_alumno.model.TokenQr
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoMatriculaUI(
    val procesando: Boolean = false,
    val exito: Boolean? = null,
    val mensaje: String? = null
)

data class EstadoQr(
    val token: TokenQr? = null,
    val segundosRestantes: Int = 0,
    val cargando: Boolean = false,
    val error: String? = null
)

data class EstadoMarcaje(
    val cargando: Boolean = false,
    val exito: Boolean = false,
    val enCola: Boolean = false,
    val mensaje: String? = null
)

data class EstadoPagoUI(
    val pensionSeleccionada: Pension? = null,
    val procesando: Boolean = false,
    val resultado: PagoResultado? = null,
    val error: String? = null
)

data class EstadoJustificacionUI(
    val enviando: Boolean = false,
    val exito: Boolean? = null,
    val mensaje: String? = null
)

enum class UbicacionSimulada(val etiqueta: String, val latitud: Double, val longitud: Double) {
    EN_AULA(
        "En el aula (~0 m)",
        ServidorMockInterceptor.CAMPUS_LAT,
        ServidorMockInterceptor.CAMPUS_LON
    ),
    PASILLO(
        "Pasillo (~45 m)",
        ServidorMockInterceptor.CAMPUS_LAT + 0.0004,
        ServidorMockInterceptor.CAMPUS_LON
    ),
    FUERA_DEL_CAMPUS(
        "Fuera del campus (~390 m)",
        ServidorMockInterceptor.CAMPUS_LAT + 0.0035,
        ServidorMockInterceptor.CAMPUS_LON
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class AcademicoViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AcademicoRepository.getInstance(app)
    private val authRepo = AuthRepository.getInstance(app)
    private val syncRepo = SyncRepository.getInstance(app)

    private val _alumnoId = MutableStateFlow<String?>(null)
    val alumnoId: StateFlow<String?> = _alumnoId.asStateFlow()

    private val _modoOffline = MutableStateFlow(SyncRepository.modoOfflineSimulado)
    val modoOffline: StateFlow<Boolean> = _modoOffline.asStateFlow()

    val estadoConexion: StateFlow<EstadoConexion> = syncRepo.estadoConexionFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), EstadoConexion.CONECTADO)

    val pendientesSync: StateFlow<Int> = syncRepo.contadorPendientesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _mensajeSync = MutableStateFlow<String?>(null)
    val mensajeSync: StateFlow<String?> = _mensajeSync.asStateFlow()

    val matriculasAlumno: StateFlow<List<Matricula>> = _alumnoId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.matriculasFlow(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            authRepo.asegurarSemillaLocal()
            val activo = authRepo.usuarioActivo()?.id ?: "u1"
            _alumnoId.value = activo
            syncRepo.sincronizarTodo()
            cargarSesionesAbiertas()
        }

        viewModelScope.launch {
            matriculasAlumno.collect {
                cargarSesionesAbiertas()
            }
        }
    }

    fun refrescarAlumnoActivo() {
        viewModelScope.launch {
            _alumnoId.value = authRepo.usuarioActivo()?.id ?: "u1"
            cargarSesionesAbiertas()
        }
    }

    fun alternarModoOffline() {
        SyncRepository.modoOfflineSimulado = !SyncRepository.modoOfflineSimulado
        _modoOffline.value = SyncRepository.modoOfflineSimulado
    }

    fun forzarSincronizacionManual() {
        viewModelScope.launch {
            SyncWorker.sincronizarAhora(getApplication())
            val res = syncRepo.sincronizarTodo()
            _mensajeSync.value = res.fold(
                onSuccess = { "Sync completada: ${it.operacionesEjecutadas} enviadas, ${it.recursosActualizados} recursos actualizados" },
                onFailure = { "Error de sincronización: ${it.message}" }
            )
            cargarSesionesAbiertas()
        }
    }

    fun limpiarMensajeSync() {
        _mensajeSync.value = null
    }

    // ----------------------------- Catálogo -----------------------------------

    val filtroFacultad = MutableStateFlow<String?>(null)
    val filtroCiclo = MutableStateFlow<Int?>(null)
    val filtroModalidad = MutableStateFlow<String?>(null)
    val soloConVacantes = MutableStateFlow(false)

    private val cursosTodos: StateFlow<List<Curso>> = repo.cursosFlow(null, null, null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val cursosFiltrados: StateFlow<List<Curso>> = combine(
        cursosTodos,
        filtroFacultad,
        filtroCiclo,
        filtroModalidad,
        soloConVacantes
    ) { lista, facultad, ciclo, modalidad, soloVacantes ->
        lista.filter { curso ->
            (facultad == null || curso.facultad == facultad) &&
                (ciclo == null || curso.ciclo == ciclo) &&
                (modalidad == null || curso.modalidad.valor == modalidad) &&
                (!soloVacantes || curso.tieneVacantes)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val facultades: StateFlow<List<String>> = repo.facultadesFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun alternarFacultad(valor: String?) {
        filtroFacultad.value = if (filtroFacultad.value == valor) null else valor
    }

    fun alternarCiclo(valor: Int?) {
        filtroCiclo.value = if (filtroCiclo.value == valor) null else valor
    }

    fun alternarModalidad(valor: String?) {
        filtroModalidad.value = if (filtroModalidad.value == valor) null else valor
    }

    fun alternarSoloConVacantes() {
        soloConVacantes.value = !soloConVacantes.value
    }

    suspend fun cursoPorId(id: String): Curso? = repo.cursoPorId(id)

    // ----------------------------- Matrícula ----------------------------------

    private val _estadoMatricula = MutableStateFlow(EstadoMatriculaUI())
    val estadoMatricula: StateFlow<EstadoMatriculaUI> = _estadoMatricula.asStateFlow()

    fun matricular(cursoId: String) {
        viewModelScope.launch {
            val alumno = _alumnoId.value ?: run {
                _estadoMatricula.value = EstadoMatriculaUI(exito = false, mensaje = "Sesión no activa")
                return@launch
            }
            _estadoMatricula.value = EstadoMatriculaUI(procesando = true)
            val resultado = repo.matricular(alumno, cursoId)
            _estadoMatricula.value = resultado.fold(
                onSuccess = { matricula ->
                    cargarSesionesAbiertas()
                    EstadoMatriculaUI(
                        exito = true,
                        mensaje = "Matrícula registrada correctamente (ID ${matricula.id.take(8)}…)"
                    )
                },
                onFailure = { error -> EstadoMatriculaUI(exito = false, mensaje = error.message) }
            )
        }
    }

    // --------------------------- Asistencia QR --------------------------------

    private val _sesionesAbiertas = MutableStateFlow<List<Sesion>>(emptyList())
    val sesionesAbiertas: StateFlow<List<Sesion>> = _sesionesAbiertas.asStateFlow()

    private val _estadoQr = MutableStateFlow(EstadoQr())
    val estadoQr: StateFlow<EstadoQr> = _estadoQr.asStateFlow()

    private val _estadoMarcaje = MutableStateFlow(EstadoMarcaje())
    val estadoMarcaje: StateFlow<EstadoMarcaje> = _estadoMarcaje.asStateFlow()

    private var ticker: Job? = null

    fun cargarSesionesAbiertas() {
        viewModelScope.launch {
            _alumnoId.value?.let { _sesionesAbiertas.value = repo.sesionesAbiertas(it) }
        }
    }

    /** Simula el escaneo del QR que proyecta el docente (token renovado cada 30s). */
    fun escanearQr(sesionId: String) {
        viewModelScope.launch {
            _estadoQr.value = EstadoQr(cargando = true)
            repo.obtenerQrActual(sesionId).fold(
                onSuccess = { token ->
                    ticker?.cancel()
                    val restantes = ((token.generadoEnMillis + TokenQr.VALIDEZ_MILLIS - System.currentTimeMillis()) / 1000)
                        .toInt().coerceAtLeast(0)
                    _estadoQr.value = EstadoQr(token = token, segundosRestantes = restantes)
                    iniciarTicker()
                },
                onFailure = { error -> _estadoQr.value = EstadoQr(error = error.message) }
            )
        }
    }

    /** Simula un código QR capturado hace 45 segundos (> 30s) para validar rechazo RN-01. */
    fun escanearQrVencido(sesionId: String) {
        viewModelScope.launch {
            ticker?.cancel()
            repo.obtenerQrActual(sesionId).fold(
                onSuccess = { token ->
                    val vencido = token.copy(generadoEnMillis = System.currentTimeMillis() - 45_000L)
                    _estadoQr.value = EstadoQr(token = vencido, segundosRestantes = 0)
                },
                onFailure = { error -> _estadoQr.value = EstadoQr(error = error.message) }
            )
        }
    }

    private fun iniciarTicker() {
        ticker = viewModelScope.launch {
            while (_estadoQr.value.segundosRestantes > 0) {
                delay(1_000)
                _estadoQr.update {
                    it.copy(segundosRestantes = (it.segundosRestantes - 1).coerceAtLeast(0))
                }
            }
        }
    }

    fun limpiarQr() {
        ticker?.cancel()
        _estadoQr.value = EstadoQr()
    }

    fun marcarAsistencia(sesionId: String, ubicacion: UbicacionSimulada) {
        viewModelScope.launch {
            val alumno = _alumnoId.value ?: return@launch
            val token = _estadoQr.value.token?.aTexto()
                ?: run {
                    _estadoMarcaje.value = EstadoMarcaje(exito = false, mensaje = "Primero escanea el QR del docente")
                    return@launch
                }

            _estadoMarcaje.value = EstadoMarcaje(cargando = true)
            val resultado = repo.marcarAsistencia(
                alumnoId = alumno,
                sesionId = sesionId,
                tokenTexto = token,
                latitud = ubicacion.latitud,
                longitud = ubicacion.longitud
            )
            _estadoMarcaje.value = resultado.fold(
                onSuccess = { asistencia ->
                    if (asistencia.sincronizado) {
                        EstadoMarcaje(exito = true, mensaje = "Asistencia registrada y sincronizada ✓")
                    } else {
                        EstadoMarcaje(
                            exito = true,
                            enCola = true,
                            mensaje = "Asistencia guardada sin conexión (UUID ${asistencia.uuidOperacion.take(8)}…). " +
                                "Se sincronizará automáticamente."
                        )
                    }
                },
                onFailure = { error ->
                    EstadoMarcaje(exito = false, mensaje = error.message ?: "No se pudo registrar la asistencia")
                }
            )
            limpiarQr()
            cargarSesionesAbiertas()
        }
    }

    // ------------------------- Inasistencias (semáforo) ------------------------

    val inasistencias: StateFlow<List<InasistenciaCurso>> = _alumnoId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.inasistenciasFlow(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val alertas: StateFlow<List<AlertaInasistencia>> = inasistencias
        .map { repo.generarAlertas(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ------------------------------- Pensiones --------------------------------

    val pensiones: StateFlow<List<Pension>> = _alumnoId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.pensionesFlow(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _estadoPago = MutableStateFlow(EstadoPagoUI())
    val estadoPago: StateFlow<EstadoPagoUI> = _estadoPago.asStateFlow()

    fun abrirPago(pension: Pension) {
        _estadoPago.value = EstadoPagoUI(pensionSeleccionada = pension)
    }

    fun cerrarPago() {
        _estadoPago.value = EstadoPagoUI()
    }

    fun confirmarPago() {
        val pension = _estadoPago.value.pensionSeleccionada ?: return
        viewModelScope.launch {
            _estadoPago.update { it.copy(procesando = true, error = null) }
            val resultado = repo.pagarPension(pension.id)
            _estadoPago.update { anterior ->
                resultado.fold(
                    onSuccess = { anterior.copy(procesando = false, resultado = it, error = null) },
                    onFailure = { anterior.copy(procesando = false, error = it.message) }
                )
            }
        }
    }

    // ---------------------------- Justificaciones ------------------------------

    val faltasJustificables: StateFlow<List<FaltaJustificable>> = _alumnoId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repo.faltasJustificablesFlow(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _estadoJustificacion = MutableStateFlow(EstadoJustificacionUI())
    val estadoJustificacion: StateFlow<EstadoJustificacionUI> = _estadoJustificacion.asStateFlow()

    fun enviarJustificacion(asistenciaId: String, motivo: String, evidenciaUrl: String) {
        if (motivo.isBlank()) {
            _estadoJustificacion.value = EstadoJustificacionUI(exito = false, mensaje = "Describe el motivo de la justificación")
            return
        }
        viewModelScope.launch {
            val alumno = _alumnoId.value ?: return@launch
            _estadoJustificacion.value = EstadoJustificacionUI(enviando = true)
            val resultado = repo.enviarJustificacion(alumno, asistenciaId, motivo.trim(), evidenciaUrl)
            _estadoJustificacion.value = resultado.fold(
                onSuccess = {
                    EstadoJustificacionUI(
                        exito = true,
                        mensaje = "Justificación enviada. Queda en estado PENDIENTE hasta la revisión del docente."
                    )
                },
                onFailure = { error -> EstadoJustificacionUI(exito = false, mensaje = error.message) }
            )
        }
    }

    fun limpiarEstadoJustificacion() {
        _estadoJustificacion.value = EstadoJustificacionUI()
    }
}
