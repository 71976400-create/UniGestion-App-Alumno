package pe.edu.unigestion.app_alumno.data.remote.api

import pe.edu.unigestion.app_alumno.data.remote.dto.AsistenciaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.CursoDto
import pe.edu.unigestion.app_alumno.data.remote.dto.JustificacionDto
import pe.edu.unigestion.app_alumno.data.remote.dto.LoginRequestDto
import pe.edu.unigestion.app_alumno.data.remote.dto.MatriculaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.OperacionRequestDto
import pe.edu.unigestion.app_alumno.data.remote.dto.OperacionRespuestaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.PagoPensionRequestDto
import pe.edu.unigestion.app_alumno.data.remote.dto.PagoPensionRespuestaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.PensionDto
import pe.edu.unigestion.app_alumno.data.remote.dto.QrTokenDto
import pe.edu.unigestion.app_alumno.data.remote.dto.SesionDto
import pe.edu.unigestion.app_alumno.data.remote.dto.UsuarioDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface ApiService {

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): UsuarioDto

    /** Pull de catálogo de cursos (soporta cursor incremental). */
    @GET("api/cursos")
    suspend fun cursos(@Query("cursor") cursor: String? = null): List<CursoDto>

    @GET("api/matriculas")
    suspend fun matriculas(@Query("alumnoId") alumnoId: String): List<MatriculaDto>

    @POST("api/matriculas")
    suspend fun crearMatricula(@Body request: MatriculaDto): OperacionRespuestaDto

    @GET("api/sesiones")
    suspend fun sesiones(@Query("cursoIds") cursoIds: String): List<SesionDto>

    /** Token QR vivo que el docente está proyectando para la sesión indicada (rota cada 30s). */
    @GET("api/sesiones/qr-actual")
    suspend fun qrActual(@Query("sesionId") sesionId: String): QrTokenDto

    @GET("api/sesiones/{id}/qr")
    suspend fun qrSesion(@retrofit2.http.Path("id") sesionId: String): QrTokenDto

    @GET("api/asistencias")
    suspend fun asistencias(
        @Query("alumnoId") alumnoId: String,
        @Query("cursor") cursor: String? = null
    ): List<AsistenciaDto>

    @POST("api/asistencias")
    suspend fun registrarAsistencia(@Body request: AsistenciaDto): OperacionRespuestaDto

    @GET("api/alumnos/{id}/inasistencias")
    suspend fun inasistenciasAlumno(@retrofit2.http.Path("id") alumnoId: String): List<AsistenciaDto>

    @GET("api/justificaciones")
    suspend fun justificaciones(@Query("alumnoId") alumnoId: String): List<JustificacionDto>

    @POST("api/justificaciones")
    suspend fun enviarJustificacion(@Body request: JustificacionDto): OperacionRespuestaDto

    @GET("api/pensiones")
    suspend fun pensiones(@Query("alumnoId") alumnoId: String): List<PensionDto>

    @GET("api/pensiones/mias")
    suspend fun misPensiones(@Query("alumnoId") alumnoId: String = "u1"): List<PensionDto>

    @POST("api/pensiones/{id}/qr")
    suspend fun pagarPensionQr(
        @retrofit2.http.Path("id") pensionId: String,
        @Body request: PagoPensionRequestDto
    ): PagoPensionRespuestaDto

    /** Envío de operación encolada. El servidor deduplica por uuidOperacion (idempotencia). */
    @POST("api/operaciones")
    suspend fun enviarOperacion(@Body request: OperacionRequestDto): OperacionRespuestaDto

    /** Pago de pensión vía Banco Andino (simulado). */
    @POST("api/pensiones/pago")
    suspend fun pagarPension(@Body request: PagoPensionRequestDto): PagoPensionRespuestaDto
}
