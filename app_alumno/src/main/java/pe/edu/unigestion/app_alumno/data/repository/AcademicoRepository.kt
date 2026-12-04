package pe.edu.unigestion.app_alumno.data.repository

import android.content.Context
import pe.edu.unigestion.app_alumno.data.local.AppDatabase
import pe.edu.unigestion.app_alumno.data.local.entities.*
import pe.edu.unigestion.app_alumno.data.mapper.aDominio
import pe.edu.unigestion.app_alumno.data.remote.FirestoreSync
import pe.edu.unigestion.app_alumno.data.remote.RetrofitClient
import pe.edu.unigestion.app_alumno.data.remote.dto.PagoPensionRequestDto
import pe.edu.unigestion.app_alumno.model.Asistencia
import pe.edu.unigestion.app_alumno.model.Curso
import pe.edu.unigestion.app_alumno.model.EstadoJustificacion
import pe.edu.unigestion.app_alumno.model.Justificacion
import pe.edu.unigestion.app_alumno.model.Matricula
import pe.edu.unigestion.app_alumno.model.ModalidadCurso
import pe.edu.unigestion.app_alumno.model.NivelInasistencia
import pe.edu.unigestion.app_alumno.model.Pension
import pe.edu.unigestion.app_alumno.model.ResumenInasistencia
import pe.edu.unigestion.app_alumno.model.Sesion
import pe.edu.unigestion.app_alumno.model.TokenQr
import pe.edu.unigestion.app_alumno.model.Usuario
import pe.edu.unigestion.app_alumno.model.distanciaMetros
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import retrofit2.HttpException
import java.io.IOException
import java.util.UUID

// ---------------------------------------------------------------------------
// Modelos de presentación calculados por el repositorio
// ---------------------------------------------------------------------------

data class DetalleAsistencia(
    val asistencia: Asistencia,
    val sesion: Sesion?,
    val justificacion: Justificacion?
)

data class InasistenciaCurso(
    val curso: Curso,
    val resumen: ResumenInasistencia,
    val detalle: List<DetalleAsistencia>
)

data class FaltaJustificable(
    val asistencia: Asistencia,
    val sesion: Sesion?,
    val cursoNombre: String,
    val justificacionActual: Justificacion?
)

data class PagoResultado(
    val mensaje: String,
    val confirmadaPorBanco: Boolean,
    val enColaOffline: Boolean
)

data class AlertaInasistencia(
    val cursoNombre: String,
    val porcentaje: Double,
    val nivel: NivelInasistencia,
    val mensaje: String
)

/**
 * Repositorio de negocio del alumno: catálogo, matrícula, asistencia QR,
 * control de inasistencias (semáforo 10%/20%), pensiones y justificaciones.
 */
class AcademicoRepository private constructor(context: Context) {

    private val db = AppDatabase.obtener(context)
    private val api = RetrofitClient.apiService
    private val sync = SyncRepository.getInstance(context)

    // ----------------------------- Catálogo -----------------------------------

    fun cursosFlow(facultad: String?, ciclo: Int?, modalidad: String?): Flow<List<Curso>> =
        db.cursoDao().filtrarFlow(facultad, ciclo, modalidad).map { entidades ->
            entidades.map { it.aDominio() }
        }

    fun facultadesFlow(): Flow<List<String>> = db.cursoDao().facultadesFlow()

    suspend fun ciclosDisponibles(): List<Int> = db.cursoDao().ciclos()

    suspend fun cursoPorId(id: String): Curso? = db.cursoDao().porId(id)?.aDominio()

    // ----------------------------- Matrícula ----------------------------------

    fun matriculasFlow(alumnoId: String): Flow<List<Matricula>> =
        db.matriculaDao().porAlumnoFlow(alumnoId).map { entidades ->
            entidades.map { it.aDominio() }
        }

    suspend fun misCursos(alumnoId: String): List<Curso> {
        val ids = db.matriculaDao().porAlumno(alumnoId).map { it.cursoId }
        return db.cursoDao().porIds(ids).map { it.aDominio() }
    }

    /**
     * Matrícula con validaciones de negocio:
     * 1) Bloqueo por pensiones VENCIDAS.
     * 2) Bloqueo por cupo lleno (cupoMaximo - matriculados <= 0).
     * 3) Bloqueo por matrícula duplicada.
     * Registra UUID idempotente y encola la operación si no hay conexión.
     */
    suspend fun matricular(alumnoId: String, cursoId: String): Result<Matricula> {
        val vencidas = db.pensionDao().contarVencidas(alumnoId)
        if (vencidas > 0) {
            return Result.failure(
                IllegalStateException(
                    "Matrícula bloqueada: tienes $vencidas pensión(es) vencidas. " +
                        "Regula tus pagos en la sección Pensiones."
                )
            )
        }

        if (db.matriculaDao().existe(alumnoId, cursoId)) {
            return Result.failure(IllegalStateException("Ya estás matriculado en este curso"))
        }

        val curso = db.cursoDao().porId(cursoId)
            ?: return Result.failure(IllegalStateException("Curso no encontrado"))

        if (curso.matriculados >= curso.cupoMaximo) {
            return Result.failure(
                IllegalStateException("Sin vacantes: el curso llegó a su cupo máximo (${curso.cupoMaximo})")
            )
        }

        val uuid = UUID.randomUUID().toString()
        val matricula = MatriculaEntity(
            id = uuid,
            alumnoId = alumnoId,
            cursoId = cursoId,
            nota = null,
            estado = "MATRICULADO"
        )
        db.matriculaDao().guardar(matricula)
        db.cursoDao().incrementarMatriculados(cursoId)

        // Asegurar que exista una sesión activa hoy en Room para registrar asistencia por QR
        val hoy = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val horaInicio = curso.horario.substringAfter(" ").substringBefore("-").ifBlank { "08:00" }
        val sesionAbierta = SesionEntity(
            id = "s_qr_$cursoId",
            cursoId = cursoId,
            fecha = hoy,
            inicio = horaInicio,
            fin = null,
            latitud = pe.edu.unigestion.app_alumno.data.remote.ServidorMockInterceptor.CAMPUS_LAT,
            longitud = pe.edu.unigestion.app_alumno.data.remote.ServidorMockInterceptor.CAMPUS_LON
        )
        db.sesionDao().guardar(sesionAbierta)
        if (sync.hayConexion()) {
            FirestoreSync.subirMatricula(matricula, curso.matriculados + 1, sesionAbierta)
        }

        sync.encolar(
            uuidOperacion = uuid,
            entidad = SyncRepository.ENTIDAD_MATRICULA,
            tipoOperacion = SyncRepository.TIPO_CREACION,
            idEntidadLocal = uuid,
            payload = mapOf("alumnoId" to alumnoId, "cursoId" to cursoId)
        )
        sync.intentarEnviarAhora(uuid)

        return Result.success(matricula.aDominio())
    }

    // -------------------------- Asistencia por QR -----------------------------

    /** Sesiones abiertas (en curso hoy) de los cursos matriculados. */
    suspend fun sesionesAbiertas(alumnoId: String): List<Sesion> {
        val matriculas = db.matriculaDao().porAlumno(alumnoId)
        val cursoIds = matriculas.map { it.cursoId }
        if (cursoIds.isEmpty()) return emptyList()

        val hoy = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val sesionesExistentes = db.sesionDao().porCursos(cursoIds).toMutableList()

        // Garantizar que todos los cursos matriculados tengan una sesión abierta lista para QR
        for (cId in cursoIds) {
            val tieneAbierta = sesionesExistentes.any { it.cursoId == cId && it.fin == null }
            if (!tieneAbierta) {
                val curso = db.cursoDao().porId(cId)
                val horaInicio = curso?.horario?.substringAfter(" ")?.substringBefore("-")?.ifBlank { "08:00" } ?: "08:00"
                val nueva = SesionEntity(
                    id = "s_qr_$cId",
                    cursoId = cId,
                    fecha = hoy,
                    inicio = horaInicio,
                    fin = null,
                    latitud = pe.edu.unigestion.app_alumno.data.remote.ServidorMockInterceptor.CAMPUS_LAT,
                    longitud = pe.edu.unigestion.app_alumno.data.remote.ServidorMockInterceptor.CAMPUS_LON
                )
                db.sesionDao().guardar(nueva)
                sesionesExistentes.add(nueva)
            }
        }

        return sesionesExistentes
            .filter { it.fin == null }
            .sortedBy { it.cursoId }
            .map { it.aDominio() }
    }

    /** Obtiene el QR vivo que "proyecta" el docente (requiere conexión). */
    suspend fun obtenerQrActual(sesionId: String): Result<TokenQr> = try {
        val dto = api.qrActual(sesionId)
        val token = TokenQr.parsear(dto.texto)
            ?: return Result.failure(IllegalStateException("QR ilegible"))
        Result.success(token)
    } catch (e: HttpException) {
        Result.failure(IllegalStateException(mensajeHttp(e)))
    } catch (e: IOException) {
        Result.failure(IllegalStateException("Se necesita conexión para escanear el QR del docente"))
    }

    /**
     * Marca asistencia validando:
     * 1) QR vigente (30 segundos desde su generación).
     * 2) Sesión abierta (no cerrada por el docente).
     * 3) Sin registro previo del alumno en la sesión.
     * 4) Validación GPS: distancia al aula < 100 m.
     * Sin conexión: se registra localmente con UUID y queda en la cola de sync.
     */
    suspend fun marcarAsistencia(
        alumnoId: String,
        sesionId: String,
        tokenTexto: String,
        latitud: Double,
        longitud: Double
    ): Result<Asistencia> {
        val token = TokenQr.parsear(tokenTexto)
            ?: return Result.failure(IllegalStateException("QR inválido o ilegible"))

        if (!token.vigente()) {
            return Result.failure(
                IllegalStateException("El QR caducó (vigencia de 30 segundos). Pide al docente que renueve el código")
            )
        }

        val sesion = db.sesionDao().porId(token.sesionId)
            ?: return Result.failure(IllegalStateException("El QR no corresponde a una sesión registrada"))
        if (sesion.fin != null) {
            return Result.failure(IllegalStateException("La sesión ya fue cerrada por el docente"))
        }

        if (db.asistenciaDao().porSesionYAlumno(token.sesionId, alumnoId) != null) {
            return Result.failure(IllegalStateException("Ya registraste tu asistencia en esta sesión"))
        }

        val distancia = distanciaMetros(latitud, longitud, sesion.latitud, sesion.longitud)
        if (distancia > TokenQr.METROS_MAXIMOS_AULA) {
            return Result.failure(
                IllegalStateException("Estás a ${distancia.toInt()} m del aula: acércate a menos de 100 m para registrar")
            )
        }

        val uuid = UUID.randomUUID().toString()
        val ahora = System.currentTimeMillis()
        val entidad = AsistenciaEntity(
            id = uuid,
            uuidOperacion = uuid,
            sesionId = token.sesionId,
            alumnoId = alumnoId,
            estado = "ASISTIO",
            fechaHora = ahora,
            sincronizado = false
        )
        db.asistenciaDao().guardar(entidad)
        if (sync.hayConexion()) {
            FirestoreSync.subirAsistencia(entidad)
        }

        sync.encolar(
            uuidOperacion = uuid,
            entidad = SyncRepository.ENTIDAD_ASISTENCIA,
            tipoOperacion = SyncRepository.TIPO_CREACION,
            idEntidadLocal = uuid,
            payload = mapOf(
                "sesionId" to token.sesionId,
                "alumnoId" to alumnoId,
                "estado" to "ASISTIO",
                "fechaHora" to ahora
            )
        )
        sync.intentarEnviarAhora(uuid)

        val guardada = db.asistenciaDao().porUuid(uuid) ?: entidad
        return Result.success(guardada.aDominio())
    }

    // ------------------------ Control de inasistencias -------------------------

    /** Flujo reactivo del semáforo de inasistencias por curso matriculado. */
    fun inasistenciasFlow(alumnoId: String): Flow<List<InasistenciaCurso>> = combine(
        db.matriculaDao().porAlumnoFlow(alumnoId),
        db.cursoDao().listarFlow(),
        db.sesionDao().listarFlow(),
        db.asistenciaDao().porAlumnoFlow(alumnoId),
        db.justificacionDao().porAlumnoFlow(alumnoId)
    ) { matriculas, cursos, sesiones, asistencias, justificaciones ->
        val sesionPorId = sesiones.associateBy { it.id }
        val cursoPorId = cursos.associateBy { it.id }
        val justPorAsistencia = justificaciones.associateBy { it.asistenciaId }

        matriculas.filter { it.estado == "MATRICULADO" }.map { matricula ->
            val sesionesDictadas = sesiones.filter { it.cursoId == matricula.cursoId && it.fin != null }
            val asistenciasCurso = asistencias.filter {
                sesionPorId[it.sesionId]?.cursoId == matricula.cursoId
            }
            val faltas = asistenciasCurso.count { it.estado == "FALTA" }
            val faltasJustificadas = asistenciasCurso.count {
                it.estado == "FALTA" && justPorAsistencia[it.id]?.estado == "APROBADA"
            }

            val detalle = asistenciasCurso.sortedByDescending { it.fechaHora }.map { asistencia ->
                DetalleAsistencia(
                    asistencia = asistencia.aDominio(),
                    sesion = sesionPorId[asistencia.sesionId]?.aDominio(),
                    justificacion = justPorAsistencia[asistencia.id]?.aDominio()
                )
            }

            InasistenciaCurso(
                curso = cursoPorId[matricula.cursoId]?.aDominio()
                    ?: Curso(matricula.cursoId, "Curso no sincronizado", "", 1, ModalidadCurso.PRESENCIAL, 0, 0),
                resumen = ResumenInasistencia(
                    sesionesDictadas = sesionesDictadas.size,
                    faltas = faltas,
                    faltasJustificadasAprobadas = faltasJustificadas
                ),
                detalle = detalle
            )
        }
    }

    /** Alertas automáticas al cruzar 10%, 15% y 20% de inasistencias. */
    fun generarAlertas(cursos: List<InasistenciaCurso>): List<AlertaInasistencia> =
        cursos.mapNotNull { item ->
            val r = item.resumen
            val restantes = r.faltasRestantesAntesDelLimite
            val mensaje = when {
                r.desaprobadoPorInasistencia ->
                    "DESAPROBADO por inasistencia en ${item.curso.nombre} (${formatoPorcentaje(r.porcentaje)}%)." +
                        " Comunicate con coordinación académica."
                r.porcentaje >= ResumenInasistencia.UMBRAL_ALERTA_ALTA ->
                    "Alerta (15%): ${formatoPorcentaje(r.porcentaje)}% de inasistencias en ${item.curso.nombre}. " +
                        "Te queda${if (restantes == 1) " 1 falta" else "n $restantes faltas"} antes del límite de 20%."
                r.porcentaje >= ResumenInasistencia.UMBRAL_ALERTA_BAJA ->
                    "Advertencia (10%): ${formatoPorcentaje(r.porcentaje)}% de inasistencias en ${item.curso.nombre}. " +
                        "Puedes faltar $restantes vez/veces más sin desaprobar (límite 20%)."
                else -> return@mapNotNull null
            }
            AlertaInasistencia(
                cursoNombre = item.curso.nombre,
                porcentaje = r.porcentaje,
                nivel = r.nivel,
                mensaje = mensaje
            )
        }.sortedByDescending { it.porcentaje }

    private fun formatoPorcentaje(valor: Double): String =
        if (valor == valor.toLong().toDouble()) "${valor.toLong()}" else String.format("%.1f", valor)

    // --------------------------- Justificaciones -------------------------------

    /** Faltas justificables: estado FALTA sin justificación pendiente/aprobada. */
    fun faltasJustificablesFlow(alumnoId: String): Flow<List<FaltaJustificable>> = combine(
        db.asistenciaDao().porAlumnoFlow(alumnoId),
        db.sesionDao().listarFlow(),
        db.cursoDao().listarFlow(),
        db.justificacionDao().porAlumnoFlow(alumnoId)
    ) { asistencias, sesiones, cursos, justificaciones ->
        val sesionPorId = sesiones.associateBy { it.id }
        val cursoPorId = cursos.associateBy { it.id }
        val justPorAsistencia = justificaciones.associateBy { it.asistenciaId }

        asistencias.filter { it.estado == "FALTA" }.mapNotNull { asistencia ->
            val justificacion = justPorAsistencia[asistencia.id]?.aDominio()
            if (justificacion?.estado == EstadoJustificacion.PENDIENTE ||
                justificacion?.estado == EstadoJustificacion.APROBADA
            ) {
                return@mapNotNull null
            }

            val sesion = sesionPorId[asistencia.sesionId]
            FaltaJustificable(
                asistencia = asistencia.aDominio(),
                sesion = sesion?.aDominio(),
                cursoNombre = sesion?.let { cursoPorId[it.cursoId]?.nombre } ?: "Curso",
                justificacionActual = justificacion
            )
        }
    }

    suspend fun enviarJustificacion(
        alumnoId: String,
        asistenciaId: String,
        motivo: String,
        evidenciaUrl: String
    ): Result<Justificacion> {
        val asistencia = db.asistenciaDao().porUuid(asistenciaId)
            ?: return Result.failure(IllegalStateException("La falta ya no existe"))

        if (asistencia.estado != "FALTA") {
            return Result.failure(IllegalStateException("Solo se pueden justificar faltas"))
        }

        val uuid = UUID.randomUUID().toString()
        val entidad = JustificacionEntity(
            id = uuid,
            asistenciaId = asistenciaId,
            motivo = motivo,
            evidenciaUrl = evidenciaUrl,
            estado = "PENDIENTE"
        )
        db.justificacionDao().guardar(entidad)
        if (sync.hayConexion()) {
            FirestoreSync.subirJustificacion(entidad)
        }

        sync.encolar(
            uuidOperacion = uuid,
            entidad = SyncRepository.ENTIDAD_JUSTIFICACION,
            tipoOperacion = SyncRepository.TIPO_CREACION,
            idEntidadLocal = uuid,
            payload = mapOf(
                "asistenciaId" to asistenciaId,
                "alumnoId" to alumnoId,
                "motivo" to motivo,
                "evidenciaUrl" to evidenciaUrl
            )
        )
        sync.intentarEnviarAhora(uuid)

        return Result.success(entidad.aDominio())
    }

    // ------------------------------ Pensiones ----------------------------------

    fun pensionesFlow(alumnoId: String): Flow<List<Pension>> =
        db.pensionDao().porAlumnoFlow(alumnoId).map { entidades ->
            entidades.map { it.aDominio() }
        }

    /**
     * Pago de pensión vía Banco Andino (simulado).
     * La pensión pasa a PAGADA SOLO con la confirmación del banco/servidor.
     * Sin conexión: el pago queda encolado con UUID y se confirmará al sincronizar.
     */
    suspend fun pagarPension(pensionId: String): Result<PagoResultado> {
        val pension = db.pensionDao().porId(pensionId)
            ?: return Result.failure(IllegalStateException("Pensión no encontrada"))

        if (pension.estado == "PAGADA") {
            return Result.success(PagoResultado("La pensión ya está pagada", confirmadaPorBanco = true, enColaOffline = false))
        }

        val uuid = UUID.randomUUID().toString()

        if (!sync.hayConexion()) {
            sync.encolar(
                uuidOperacion = uuid,
                entidad = SyncRepository.ENTIDAD_PENSION,
                tipoOperacion = SyncRepository.TIPO_PAGO,
                idEntidadLocal = pensionId,
                payload = mapOf(
                    "pensionId" to pensionId,
                    "alumnoId" to pension.alumnoId,
                    "periodo" to pension.periodo,
                    "monto" to pension.monto
                )
            )
            return Result.success(
                PagoResultado(
                    "Sin conexión: pago encolado. La pensión pasará a PAGADA cuando el Banco Andino confirme.",
                    confirmadaPorBanco = false,
                    enColaOffline = true
                )
            )
        }

        return try {
            val respuesta = api.pagarPension(
                PagoPensionRequestDto(
                    uuidOperacion = uuid,
                    pensionId = pensionId,
                    alumnoId = pension.alumnoId,
                    periodo = pension.periodo,
                    monto = pension.monto
                )
            )
            if (respuesta.aceptado) {
                // Confirmación del banco recibida: recién ahora se marca PAGADA.
                db.pensionDao().actualizarEstado(pensionId, "PAGADA", respuesta.nroOperacionBanco)
                FirestoreSync.subirPagoPension(pensionId, respuesta.nroOperacionBanco)

                sync.encolar(
                    uuidOperacion = uuid,
                    entidad = SyncRepository.ENTIDAD_PENSION,
                    tipoOperacion = SyncRepository.TIPO_PAGO,
                    idEntidadLocal = pensionId,
                    payload = mapOf(
                        "pensionId" to pensionId,
                        "alumnoId" to pension.alumnoId,
                        "periodo" to pension.periodo,
                        "monto" to pension.monto,
                        "nroOperacionBanco" to respuesta.nroOperacionBanco
                    )
                )
                sync.intentarEnviarAhora(uuid)

                Result.success(
                    PagoResultado(
                        "Pago confirmado por Banco Andino. Operación N° ${respuesta.nroOperacionBanco}",
                        confirmadaPorBanco = true,
                        enColaOffline = false
                    )
                )
            } else {
                Result.failure(IllegalStateException(respuesta.mensaje))
            }
        } catch (e: HttpException) {
            Result.failure(IllegalStateException(mensajeHttp(e)))
        } catch (e: IOException) {
            Result.failure(IllegalStateException("El Banco Andino no respondió. Intenta de nuevo."))
        }
    }

    // ------------------------------- Utils --------------------------------------

    private fun mensajeHttp(e: HttpException): String =
        "Error del servidor (HTTP ${e.code()})"

    companion object {
        @Volatile private var instance: AcademicoRepository? = null

        fun getInstance(context: Context): AcademicoRepository =
            instance ?: synchronized(this) {
                instance ?: AcademicoRepository(context.applicationContext).also { instance = it }
            }
    }
}
