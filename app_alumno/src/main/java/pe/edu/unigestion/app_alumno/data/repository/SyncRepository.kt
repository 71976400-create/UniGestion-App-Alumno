package pe.edu.unigestion.app_alumno.data.repository

import android.content.Context
import pe.edu.unigestion.app_alumno.data.local.AppDatabase
import pe.edu.unigestion.app_alumno.data.local.entities.OperacionPendienteEntity
import pe.edu.unigestion.app_alumno.data.local.entities.SyncMetadataEntity
import pe.edu.unigestion.app_alumno.data.mapper.aEntity
import pe.edu.unigestion.app_alumno.data.remote.RetrofitClient
import pe.edu.unigestion.app_alumno.data.remote.dto.OperacionRequestDto
import pe.edu.unigestion.app_alumno.data.remote.dto.PagoPensionRequestDto
import pe.edu.unigestion.app_alumno.util.ConnectivityObserver
import pe.edu.unigestion.app_alumno.util.EstadoConexion
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException
import java.io.IOException

data class ResumenSync(
    val operacionesEjecutadas: Int,
    val operacionesFallidas: Int,
    val recursosActualizados: Int
)

/**
 * Repositorio de sincronización offline-first del módulo alumno.
 *
 * - Encola operaciones con UUID idempotente cuando no hay conexión.
 * - Ejecuta la cola (push) y descarga recursos (pull) cuando vuelve la conexión.
 * - Los errores 4xx son permanentes (ERROR); los fallos de red/5xx reintentan con backoff.
 */
class SyncRepository private constructor(private val context: Context) {

    private val db = AppDatabase.obtener(context)
    private val api = RetrofitClient.apiService
    private val gson = RetrofitClient.gson
    private val connectivity = ConnectivityObserver(context)

    val estadoConexionFlow: Flow<EstadoConexion> get() = connectivity.estado

    // ------------------------------ Flows UI ----------------------------------

    fun operacionesPendientesFlow() = db.operacionPendienteDao().pendientesFlow()

    fun contadorPendientesFlow() = db.operacionPendienteDao().contarPendientesFlow()

    fun metadataFlow() = db.syncMetadataDao().listarFlow()

    // --------------------------- Estado conexión ------------------------------

    /** Conexión efectiva: red real Y sin modo offline simulado activado. */
    fun hayConexion(): Boolean =
        !modoOfflineSimulado && connectivity.estadoActual() == EstadoConexion.CONECTADO

    // ----------------------------- Encolar ------------------------------------

    /**
     * Registra una operación pendiente. El [uuidOperacion] es la clave de idempotencia:
     * si la operación ya estaba encolada (reintento de UI) no se duplica.
     */
    suspend fun encolar(
        uuidOperacion: String,
        entidad: String,
        tipoOperacion: String,
        idEntidadLocal: String,
        payload: Any
    ) {
        val existente = db.operacionPendienteDao().porUuid(uuidOperacion)
        if (existente != null) return

        val payloadJson = when (payload) {
            is String -> payload
            else -> gson.toJson(payload)
        }
        db.operacionPendienteDao().insertar(
            OperacionPendienteEntity(
                uuidOperacion = uuidOperacion,
                entidad = entidad,
                idEntidadLocal = idEntidadLocal,
                tipoOperacion = tipoOperacion,
                payloadJson = payloadJson,
                fechaRegistro = System.currentTimeMillis(),
                estado = OperacionPendienteEntity.ESTADO_PENDIENTE
            )
        )
    }

    /** Envío best-effort inmediato de una operación (si hay conexión). No lanza excepciones. */
    suspend fun intentarEnviarAhora(uuidOperacion: String) {
        if (!hayConexion()) return
        val op = db.operacionPendienteDao().porUuid(uuidOperacion) ?: return
        runCatching { ejecutar(op) }
    }

    // ----------------------------- Ejecución ----------------------------------

    private suspend fun ejecutar(op: OperacionPendienteEntity): Result<Unit> {
        if (!hayConexion()) return Result.failure(IOException("Sin conexión"))

        db.operacionPendienteDao().actualizar(op.copy(estado = OperacionPendienteEntity.ESTADO_ENVIANDO))

        return try {
            if (op.entidad == ENTIDAD_PENSION && op.tipoOperacion == TIPO_PAGO) {
                ejecutarPagoBanco(op)
            } else {
                val respuesta = api.enviarOperacion(
                    OperacionRequestDto(
                        uuidOperacion = op.uuidOperacion,
                        entidad = op.entidad,
                        tipoOperacion = op.tipoOperacion,
                        idEntidadLocal = op.idEntidadLocal,
                        payload = op.payloadJson
                    )
                )
                if (respuesta.aceptado) {
                    aplicarEfectosLocales(op)
                    completar(op)
                    Result.success(Unit)
                } else {
                    reintentar(op, respuesta.mensaje)
                }
            }
        } catch (e: HttpException) {
            when (e.code()) {
                in 400..499 -> marcarError(op, "Error permanente HTTP ${e.code()}: solicitud rechazada")
                else -> reintentar(op, "Error HTTP ${e.code()}")
            }
        } catch (e: IOException) {
            reintentar(op, e.message ?: "Fallo de red")
        } catch (e: Exception) {
            marcarError(op, e.message ?: "Error inesperado")
        }
    }

    /** El pago de pensión requiere confirmación del Banco Andino antes de marcar PAGADA local. */
    private suspend fun ejecutarPagoBanco(op: OperacionPendienteEntity): Result<Unit> {
        val payload = runCatching { JsonParser.parseString(op.payloadJson).asJsonObject }
            .getOrElse { return marcarError(op, "Payload de pago inválido") }

        val respuesta = api.pagarPension(
            PagoPensionRequestDto(
                uuidOperacion = op.uuidOperacion,
                pensionId = payload.get("pensionId")?.asString.orEmpty(),
                alumnoId = payload.get("alumnoId")?.asString.orEmpty(),
                periodo = payload.get("periodo")?.asString.orEmpty(),
                monto = payload.get("monto")?.asDouble ?: 0.0
            )
        )
        return if (respuesta.aceptado) {
            db.pensionDao().actualizarEstado(
                id = payload.get("pensionId").asString,
                estado = "PAGADA",
                nroOperacion = respuesta.nroOperacionBanco
            )
            completar(op)
            Result.success(Unit)
        } else {
            reintentar(op, respuesta.mensaje)
        }
    }

    private suspend fun aplicarEfectosLocales(op: OperacionPendienteEntity) {
        when (op.entidad) {
            ENTIDAD_ASISTENCIA -> db.asistenciaDao().marcarSincronizado(op.uuidOperacion)
            // MATRICULA y JUSTIFICACION ya quedaron aplicadas localmente al crearlas.
        }
    }

    private suspend fun completar(op: OperacionPendienteEntity) {
        db.operacionPendienteDao().actualizar(
            op.copy(estado = OperacionPendienteEntity.ESTADO_SINCRONIZADO, mensajeError = null)
        )
    }

    private suspend fun reintentar(op: OperacionPendienteEntity, mensaje: String): Result<Unit> {
        val intentos = op.intentos + 1
        val nuevoEstado = if (intentos >= MAX_INTENTOS) {
            OperacionPendienteEntity.ESTADO_ERROR
        } else {
            OperacionPendienteEntity.ESTADO_PENDIENTE
        }
        db.operacionPendienteDao().actualizar(
            op.copy(estado = nuevoEstado, intentos = intentos, mensajeError = mensaje)
        )
        return Result.failure(IOException(mensaje))
    }

    private suspend fun marcarError(op: OperacionPendienteEntity, mensaje: String): Result<Unit> {
        db.operacionPendienteDao().actualizar(
            op.copy(estado = OperacionPendienteEntity.ESTADO_ERROR, mensajeError = mensaje)
        )
        return Result.failure(IllegalStateException(mensaje))
    }

    // ------------------------- Sincronización total ----------------------------

    /**
     * Push de operaciones pendientes + Pull de todos los recursos del alumno activo.
     * Actualiza [SyncMetadataEntity] por recurso.
     */
    suspend fun sincronizarTodo(): Result<ResumenSync> {
        if (!hayConexion()) {
            return Result.failure(IOException("Sin conexión a internet"))
        }

        // 1) PUSH: cola de operaciones pendientes
        var ejecutadas = 0
        var fallidas = 0
        val ejecutables = db.operacionPendienteDao().ejecutables()
        for (op in ejecutables) {
            if (ejecutar(op).isSuccess) ejecutadas++ else fallidas++
        }

        // 2) PULL: recursos remotos -> Room
        val alumnoId = alumnoActivoId()
            ?: return Result.success(ResumenSync(ejecutadas, fallidas, 0))
        val recursos = pullRecursos(alumnoId)

        return Result.success(ResumenSync(ejecutadas, fallidas, recursos))
    }

    private suspend fun pullRecursos(alumnoId: String): Int {
        var actualizados = 0

        // Cursos (catálogo completo)
        runCatching { api.cursos(null) }.onSuccess { dtos ->
            db.cursoDao().guardarTodos(dtos.map { it.aEntity() })
            registrarSincronizacion(RECURSO_CURSOS)
            actualizados++
        }

        // Matrículas del alumno
        runCatching { api.matriculas(alumnoId) }.onSuccess { dtos ->
            dtos.forEach { db.matriculaDao().guardar(it.aEntity()) }
            registrarSincronizacion(RECURSO_MATRICULAS)
            actualizados++
        }

        // Sesiones de los cursos matriculados
        val cursoIds = db.matriculaDao().porAlumno(alumnoId).map { it.cursoId }
        if (cursoIds.isNotEmpty()) {
            runCatching { api.sesiones(cursoIds.joinToString(",")) }.onSuccess { dtos ->
                db.sesionDao().guardarTodas(dtos.map { it.aEntity() })
                registrarSincronizacion(RECURSO_SESIONES)
                actualizados++
            }
        }

        // Asistencias del alumno (merge por REPLACE: uuid idempotente evita duplicados)
        runCatching { api.asistencias(alumnoId) }.onSuccess { dtos ->
            dtos.forEach { db.asistenciaDao().guardar(it.aEntity()) }
            registrarSincronizacion(RECURSO_ASISTENCIAS)
            actualizados++
        }

        // Justificaciones
        runCatching { api.justificaciones(alumnoId) }.onSuccess { dtos ->
            dtos.forEach { db.justificacionDao().guardar(it.aEntity()) }
            registrarSincronizacion(RECURSO_JUSTIFICACIONES)
            actualizados++
        }

        // Pensiones (el servidor ya aplicó los pagos confirmados por el banco)
        runCatching { api.pensiones(alumnoId) }.onSuccess { dtos ->
            dtos.forEach { db.pensionDao().guardar(it.aEntity()) }
            registrarSincronizacion(RECURSO_PENSIONES)
            actualizados++
        }

        return actualizados
    }

    private suspend fun registrarSincronizacion(recurso: String) {
        db.syncMetadataDao().guardar(
            SyncMetadataEntity(
                recurso = recurso,
                ultimaSincronizacionExitosa = System.currentTimeMillis(),
                cursorRemoto = "v1"
            )
        )
    }

    private fun alumnoActivoId(): String? =
        context.getSharedPreferences(PREFS_SESION, Context.MODE_PRIVATE)
            .getString(KEY_USUARIO_ACTIVO, null)

    companion object {
        const val ENTIDAD_ASISTENCIA = "ASISTENCIA"
        const val ENTIDAD_MATRICULA = "MATRICULA"
        const val ENTIDAD_JUSTIFICACION = "JUSTIFICACION"
        const val ENTIDAD_PENSION = "PENSION"
        const val TIPO_CREACION = "CREACION"
        const val TIPO_PAGO = "PAGO"

        const val RECURSO_CURSOS = "cursos"
        const val RECURSO_MATRICULAS = "matriculas"
        const val RECURSO_SESIONES = "sesiones"
        const val RECURSO_ASISTENCIAS = "asistencias"
        const val RECURSO_JUSTIFICACIONES = "justificaciones"
        const val RECURSO_PENSIONES = "pensiones"

        const val PREFS_SESION = "sesion_alumno"
        const val KEY_USUARIO_ACTIVO = "usuario_id"

        const val MAX_INTENTOS = 5

        /** Toggle de demo: fuerza "sin internet" aunque el dispositivo tenga red. */
        @Volatile var modoOfflineSimulado = false

        @Volatile private var instance: SyncRepository? = null

        fun getInstance(context: Context): SyncRepository =
            instance ?: synchronized(this) {
                instance ?: SyncRepository(context.applicationContext).also { instance = it }
            }
    }
}
