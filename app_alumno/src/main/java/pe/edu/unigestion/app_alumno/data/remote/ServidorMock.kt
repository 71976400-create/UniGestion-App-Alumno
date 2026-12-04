package pe.edu.unigestion.app_alumno.data.remote

import pe.edu.unigestion.app_alumno.data.remote.dto.AsistenciaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.CursoDto
import pe.edu.unigestion.app_alumno.data.remote.dto.JustificacionDto
import pe.edu.unigestion.app_alumno.data.remote.dto.MatriculaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.OperacionRequestDto
import pe.edu.unigestion.app_alumno.data.remote.dto.OperacionRespuestaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.PagoPensionRequestDto
import pe.edu.unigestion.app_alumno.data.remote.dto.PagoPensionRespuestaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.PensionDto
import pe.edu.unigestion.app_alumno.data.remote.dto.QrTokenDto
import pe.edu.unigestion.app_alumno.data.remote.dto.SesionDto
import pe.edu.unigestion.app_alumno.data.remote.dto.UsuarioDto
import com.google.gson.Gson
import com.google.gson.JsonParser
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class ServidorMockInterceptor : Interceptor {

    private val gson = Gson()
    private val uuidsProcesados = mutableSetOf<String>()
    private val cursosServer = seedCursos.toMutableList()
    private val matriculasServer = seedMatriculas.toMutableList()
    private val pensionesServer = seedPensiones.toMutableList()
    private val sesionesServer = (seedSesionesCerradas + seedSesionesAbiertas).toMutableList()
    private val asistenciasServer = seedAsistencias.toMutableList()

    private fun leerCuerpo(request: Request): String {
        return try {
            val buffer = Buffer()
            request.body?.writeTo(buffer)
            buffer.readUtf8()
        } catch (e: Exception) {
            ""
        }
    }

    override fun intercept(chain: Interceptor.Chain): Response {
        val req = chain.request()
        val path = req.url.encodedPath.trimStart('/')
        val metodo = req.method

        Thread.sleep(LATENCIA_MS)

        if (!path.startsWith("api/")) {
            return responderError(chain, 404, "Recurso no encontrado: /$path")
        }

        return when {
            metodo == "POST" && path == "api/auth/login" -> manejarLogin(chain, req)
            metodo == "GET" && path == "api/cursos" -> responderOk(chain, cursosServer.toList())
            metodo == "GET" && path == "api/matriculas" -> responderOk(chain, matriculasServer.toList())
            metodo == "POST" && path == "api/matriculas" -> responderOk(
                chain,
                OperacionRespuestaDto(aceptado = true, idempotente = false, mensaje = "Matrícula registrada")
            )
            metodo == "GET" && path == "api/sesiones" -> manejarSesiones(chain, req)
            metodo == "GET" && path == "api/sesiones/qr-actual" -> manejarQrActual(chain, req)
            metodo == "GET" && path.matches(Regex("api/sesiones/[^/]+/qr")) -> {
                val id = path.split("/")[2]
                val ahora = System.currentTimeMillis()
                val firma = Integer.toHexString((id + ahora).hashCode())
                responderOk(chain, QrTokenDto(id, "$id|$ahora|$firma", ahora, ahora + 30_000L))
            }
            metodo == "GET" && (path == "api/asistencias" || path.matches(Regex("api/alumnos/[^/]+/inasistencias"))) ->
                responderOk(chain, asistenciasServer.toList())
            metodo == "POST" && path == "api/asistencias" -> responderOk(
                chain,
                OperacionRespuestaDto(aceptado = true, idempotente = false, mensaje = "Asistencia registrada")
            )
            metodo == "GET" && path == "api/justificaciones" -> responderOk(chain, seedJustificaciones)
            metodo == "POST" && path == "api/justificaciones" -> responderOk(
                chain,
                OperacionRespuestaDto(aceptado = true, idempotente = false, mensaje = "Justificación registrada")
            )
            metodo == "GET" && (path == "api/pensiones" || path == "api/pensiones/mias") ->
                responderOk(chain, pensionesServer.toList())
            metodo == "POST" && path == "api/operaciones" -> manejarOperacion(chain, req)
            metodo == "POST" && (path == "api/pensiones/pago" || path.matches(Regex("api/pensiones/[^/]+/qr"))) ->
                manejarPago(chain, req)
            else -> responderError(chain, 404, "Ruta no soportada: $metodo /$path")
        }
    }

    private fun manejarLogin(chain: Interceptor.Chain, req: Request): Response {
        val cuerpo = leerCuerpo(req)
        val json = runCatching { JsonParser.parseString(cuerpo).asJsonObject }.getOrNull()
            ?: return responderError(chain, 400, "Cuerpo de login inválido")
        val correo = json.get("correo")?.asString.orEmpty()
        val clave = json.get("clave")?.asString.orEmpty()

        val usuario = seedUsuarios.firstOrNull { it.correo == correo }
            ?: return responderError(chain, 401, "Correo no registrado")
        if (CLAVES[usuario.id] != clave) {
            return responderError(chain, 401, "Contraseña incorrecta")
        }
        return responderOk(chain, usuario)
    }

    private fun manejarSesiones(chain: Interceptor.Chain, req: Request): Response {
        val cursoIds = req.url.queryParameter("cursoIds").orEmpty()
            .split(",").filter { it.isNotBlank() }
        val resultado = sesionesServer.filter { it.cursoId in cursoIds }
        return responderOk(chain, resultado)
    }

    private fun manejarQrActual(chain: Interceptor.Chain, req: Request): Response {
        val sesionId = req.url.queryParameter("sesionId").orEmpty()
        val abierta = sesionesServer.firstOrNull { it.id == sesionId && it.fin == null }
            ?: if (sesionId.isNotBlank()) {
                val cursoId = if (sesionId.startsWith("s_qr_")) sesionId.removePrefix("s_qr_") else sesionId
                val nueva = SesionDto(sesionId, cursoId, hoyIso(), "08:00", null, CAMPUS_LAT, CAMPUS_LON)
                sesionesServer.add(nueva)
                nueva
            } else {
                return responderError(chain, 404, "La sesión no existe o ya fue cerrada por el docente")
            }

        val ahora = System.currentTimeMillis()
        val firma = Integer.toHexString((sesionId + ahora).hashCode())
        val texto = "$sesionId|$ahora|$firma"
        return responderOk(chain, QrTokenDto(sesionId, texto, ahora, ahora + 30_000L))
    }

    private fun manejarOperacion(chain: Interceptor.Chain, req: Request): Response {
        if (falloSimulado()) {
            return responderError(chain, 503, "Servidor no disponible (fallo de red simulado)")
        }
        val cuerpo = leerCuerpo(req)
        val op = runCatching { gson.fromJson(cuerpo, OperacionRequestDto::class.java) }.getOrNull()
            ?: return responderError(chain, 400, "Operación inválida")

        if (op.uuidOperacion in uuidsProcesados) {
            return responderOk(
                chain,
                OperacionRespuestaDto(aceptado = true, idempotente = true, mensaje = "Operación ya procesada anteriormente")
            )
        }
        uuidsProcesados += op.uuidOperacion

        when (op.entidad) {
            "MATRICULA" -> aplicarMatricula(op)
            "PENSION" -> aplicarPago(op)
            "ASISTENCIA" -> aplicarAsistencia(op)
        }
        return responderOk(
            chain,
            OperacionRespuestaDto(aceptado = true, idempotente = false, mensaje = "Operación registrada en el servidor")
        )
    }

    private fun manejarPago(chain: Interceptor.Chain, req: Request): Response {
        if (falloSimulado()) {
            return responderError(chain, 503, "Banco Andino no disponible (fallo de red simulado)")
        }
        val cuerpo = leerCuerpo(req)
        val pago = runCatching { gson.fromJson(cuerpo, PagoPensionRequestDto::class.java) }.getOrNull()
            ?: return responderError(chain, 400, "Solicitud de pago inválida")

        if (pago.uuidOperacion in uuidsProcesados) {
            val existente = pensionesServer.firstOrNull { it.id == pago.pensionId }
            return responderOk(
                chain,
                PagoPensionRespuestaDto(
                    aceptado = true,
                    nroOperacionBanco = existente?.nroOperacionBanco,
                    codigoRecaudacion = null,
                    mensaje = "Pago ya confirmado anteriormente (idempotente)"
                )
            )
        }
        uuidsProcesados += pago.uuidOperacion

        val pension = pensionesServer.firstOrNull { it.id == pago.pensionId }
            ?: return responderError(chain, 404, "Pensión no encontrada en el Banco Andino")

        val nroOperacion = "AND-${Random.nextInt(100000, 999999)}"
        val codigoRecaudacion = "REC-${Random.nextInt(10000, 99999)}"
        pensionesServer.remove(pension)
        pensionesServer += pension.copy(estado = "PAGADA", nroOperacionBanco = nroOperacion)

        return responderOk(
            chain,
            PagoPensionRespuestaDto(
                aceptado = true,
                nroOperacionBanco = nroOperacion,
                codigoRecaudacion = codigoRecaudacion,
                mensaje = "Pago confirmado por Banco Andino"
            )
        )
    }

    private fun aplicarMatricula(op: OperacionRequestDto) {
        val payload = runCatching { JsonParser.parseString(op.payload).asJsonObject }.getOrNull() ?: return
        val cursoId = payload.get("cursoId")?.asString ?: return
        val alumnoId = payload.get("alumnoId")?.asString ?: "u1"
        val idx = cursosServer.indexOfFirst { it.id == cursoId }
        if (idx >= 0) {
            val curso = cursosServer[idx]
            cursosServer[idx] = curso.copy(matriculados = curso.matriculados + 1)
        }
        if (matriculasServer.none { it.alumnoId == alumnoId && it.cursoId == cursoId }) {
            matriculasServer += MatriculaDto(
                id = op.idEntidadLocal.ifBlank { op.uuidOperacion },
                alumnoId = alumnoId,
                cursoId = cursoId,
                nota = null,
                estado = "MATRICULADO",
                notaC1 = null,
                notaEP = null,
                notaC2 = null,
                notaEF = null
            )
        }
        if (sesionesServer.none { it.cursoId == cursoId && it.fin == null }) {
            sesionesServer.add(
                SesionDto("s_qr_$cursoId", cursoId, hoyIso(), "08:00", null, CAMPUS_LAT, CAMPUS_LON)
            )
        }
    }

    private fun aplicarAsistencia(op: OperacionRequestDto) {
        val payload = runCatching { JsonParser.parseString(op.payload).asJsonObject }.getOrNull() ?: return
        val sesionId = payload.get("sesionId")?.asString ?: return
        val alumnoId = payload.get("alumnoId")?.asString ?: "u1"
        val estado = payload.get("estado")?.asString ?: "ASISTIO"
        val fechaHora = payload.get("fechaHora")?.asLong ?: System.currentTimeMillis()
        if (asistenciasServer.none { it.sesionId == sesionId && it.alumnoId == alumnoId }) {
            asistenciasServer.add(
                AsistenciaDto(
                    id = op.idEntidadLocal.ifBlank { op.uuidOperacion },
                    uuidOperacion = op.uuidOperacion,
                    sesionId = sesionId,
                    alumnoId = alumnoId,
                    estado = estado,
                    fechaHora = fechaHora,
                    sincronizado = true
                )
            )
        }
    }

    private fun aplicarPago(op: OperacionRequestDto) {
        val payload = runCatching { JsonParser.parseString(op.payload).asJsonObject }.getOrNull() ?: return
        val pensionId = payload.get("pensionId")?.asString ?: return
        val nroOp = payload.get("nroOperacionBanco")?.asString
        val idx = pensionesServer.indexOfFirst { it.id == pensionId }
        if (idx >= 0) {
            pensionesServer[idx] = pensionesServer[idx].copy(estado = "PAGADA", nroOperacionBanco = nroOp)
        }
    }

    private fun falloSimulado(): Boolean = tasaFalloRed > 0 && Random.nextDouble() < tasaFalloRed

    private fun responderOk(chain: Interceptor.Chain, cuerpo: Any): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(gson.toJson(cuerpo).toResponseBody(JSON))
            .build()

    private fun responderError(chain: Interceptor.Chain, codigo: Int, mensaje: String): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(codigo)
            .message(mensaje)
            .body("""{"mensaje":"$mensaje"}""".toResponseBody(JSON))
            .build()

    companion object {
        private val JSON = "application/json; charset=utf-8".toMediaType()
        private const val LATENCIA_MS = 300L

        @Volatile var tasaFalloRed: Double = 0.0

        const val CAMPUS_LAT = -12.0453
        const val CAMPUS_LON = -77.0311

        private fun hoyIso(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

        val seedUsuarios = listOf(
            UsuarioDto("u1", "Valeria Ramírez", "alumno@uni.pe", "alumno"),
            UsuarioDto("u2", "Carlos Mendoza", "docente@uni.pe", "docente"),
            UsuarioDto("u3", "Rosa Vargas", "apoderado@uni.pe", "apoderado"),
            UsuarioDto("u4", "Ana Torres", "admin@uni.pe", "administrativo")
        )

        val CLAVES = mapOf(
            "u1" to "alumno123",
            "u2" to "docente123",
            "u3" to "apoderado123",
            "u4" to "admin123"
        )

        private val NOMBRES_CURSOS = listOf(
            "Desarrollo de Aplicaciones Móviles", "Arquitectura de Software", "Base de Datos Avanzada",
            "Inteligencia Artificial", "Ciberseguridad", "Sistemas Operativos", "Redes de Computadoras",
            "Gestión de Proyectos de TI", "Contabilidad Financiera", "Marketing Digital",
            "Finanzas Corporativas", "Administración de Empresas", "Derecho Constitucional",
            "Derecho Penal", "Derecho Civil", "Anatomía Humana", "Fisiología", "Farmacología",
            "Psicología General", "Sociología", "Filosofía del Derecho", "Estructura de Datos",
            "Algoritmos y Programación", "Cálculo Multivariable", "Física General",
            "Química Orgánica", "Estadística Aplicada", "Economía General",
            "Liderazgo y Ética", "Comunicación Efectiva"
        )
        private val FACULTADES = listOf(
            "Ingeniería", "Ciencias Empresariales", "Derecho", "Salud", "Humanidades"
        )
        private val MODALIDADES = listOf("Presencial", "Virtual")

        private val DOCENTES_CATALOGO = listOf(
            "Ing. Carlos Mendoza", "Dra. Elena Soto", "Mg. Luis Paredes",
            "Dr. Roberto Huamán", "Ing. Patricia Quispe", "Mg. Jorge Salazar"
        )
        private val AULAS_CATALOGO = listOf(
            "Lab 402 - Pab. A", "Aula 305 - Pab. B", "Lab IA 201 - Pab. C",
            "Auditorio Central", "Aula 504 - Pab. A", "Aula Virtual Zoom"
        )
        private val HORARIOS_CATALOGO = listOf(
            "Lun/Mié 08:00-10:00", "Mar/Jue 10:00-12:00", "Mié/Vie 14:00-16:00",
            "Lun/Jue 16:00-18:00", "Mar/Vie 08:00-10:00", "Sáb 09:00-13:00"
        )

        val seedCursos: List<CursoDto> = NOMBRES_CURSOS.mapIndexed { i, nombre ->
            CursoDto(
                id = "c${i + 1}",
                nombre = nombre,
                facultad = FACULTADES[i % FACULTADES.size],
                ciclo = (i % 10) + 1,
                modalidad = MODALIDADES[i % MODALIDADES.size],
                cupoMaximo = 30 + (i % 10),
                matriculados = 20 + (i % 9),
                docente = DOCENTES_CATALOGO[i % DOCENTES_CATALOGO.size],
                aula = AULAS_CATALOGO[i % AULAS_CATALOGO.size],
                horario = HORARIOS_CATALOGO[i % HORARIOS_CATALOGO.size],
                creditos = if (i % 3 == 0) 4 else if (i % 3 == 1) 4 else 3
            )
        }

        val seedSesionesCerradas: List<SesionDto> = (1..5).flatMap { cursoIdx ->
            (1..8).map { n ->
                val dia = (10 + n * 2).toString().padStart(2, '0')
                SesionDto(
                    id = "s${cursoIdx}_$n",
                    cursoId = "c$cursoIdx",
                    fecha = "2026-05-$dia",
                    inicio = "08:00",
                    fin = "10:00",
                    latitud = CAMPUS_LAT,
                    longitud = CAMPUS_LON
                )
            }
        }

        val seedSesionesAbiertas: List<SesionDto> = listOf(
            SesionDto("s_qr_c1", "c1", hoyIso(), "08:00", null, CAMPUS_LAT, CAMPUS_LON),
            SesionDto("s_qr_c2", "c2", hoyIso(), "10:00", null, CAMPUS_LAT, CAMPUS_LON),
            SesionDto("s_qr_c3", "c3", hoyIso(), "14:00", null, CAMPUS_LAT, CAMPUS_LON),
            SesionDto("s_qr_c4", "c4", hoyIso(), "16:00", null, CAMPUS_LAT, CAMPUS_LON),
            SesionDto("s_qr_c5", "c5", hoyIso(), "18:00", null, CAMPUS_LAT, CAMPUS_LON)
        )

        private fun sesionDe(cursoIdx: Int, n: Int): String = "s${cursoIdx}_$n"

        val seedAsistencias: List<AsistenciaDto> = buildList {
            for (n in 1..8) {
                val estado = if (n == 2 || n == 4) "FALTA" else "ASISTIO"
                add(AsistenciaDto("a_c1_$n", "seed_a_c1_$n", sesionDe(1, n), "u1", estado, System.currentTimeMillis(), true))
            }
            for (n in 1..8) {
                val estado = if (n == 2) "FALTA" else "ASISTIO"
                add(AsistenciaDto("a_c2_$n", "seed_a_c2_$n", sesionDe(2, n), "u1", estado, System.currentTimeMillis(), true))
            }
            for (n in 1..8) {
                add(AsistenciaDto("a_c3_$n", "seed_a_c3_$n", sesionDe(3, n), "u1", "ASISTIO", System.currentTimeMillis(), true))
            }
            for (n in 1..8) {
                val estado = if (n == 5) "FALTA" else "ASISTIO"
                add(AsistenciaDto("a_c4_$n", "seed_a_c4_$n", sesionDe(4, n), "u1", estado, System.currentTimeMillis(), true))
            }
            for (n in 1..8) {
                add(AsistenciaDto("a_c5_$n", "seed_a_c5_$n", sesionDe(5, n), "u1", "ASISTIO", System.currentTimeMillis(), true))
            }
        }

        val seedJustificaciones: List<JustificacionDto> = listOf(
            JustificacionDto("j1", "a_c1_2", "Certificado médico MINSA por lesión deportiva", "content://evidencias/certificado_medico_j1.pdf", "PENDIENTE"),
            JustificacionDto("j2", "a_c1_4", "Viaje académico representando a la facultad", "content://evidencias/oficio_decanato_j2.pdf", "APROBADA")
        )

        val seedMatriculas: List<MatriculaDto> = listOf(
            MatriculaDto("m1", "u1", "c1", 16.6, "MATRICULADO", notaC1 = 16.0, notaEP = 17.0, notaC2 = 16.0, notaEF = 17.0),
            MatriculaDto("m2", "u1", "c2", 14.3, "MATRICULADO", notaC1 = 14.0, notaEP = 15.0, notaC2 = 13.0, notaEF = 14.7),
            MatriculaDto("m3", "u1", "c3", 11.4, "MATRICULADO", notaC1 = 11.0, notaEP = 12.0, notaC2 = 10.5, notaEF = 11.7),
            MatriculaDto("m4", "u1", "c4", 17.5, "MATRICULADO", notaC1 = 17.0, notaEP = 18.0, notaC2 = 17.0, notaEF = 17.7),
            MatriculaDto("m5", "u1", "c5", 15.2, "MATRICULADO", notaC1 = 15.0, notaEP = 15.0, notaC2 = 16.0, notaEF = 15.0)
        )

        val seedPensiones: List<PensionDto> = listOf(
            PensionDto("p1", "u1", "2026-01", 450.0, "2026-03-31", "PAGADA", "AND-100101"),
            PensionDto("p2", "u1", "2026-02", 450.0, "2026-04-30", "VENCIDA", null),
            PensionDto("p3", "u1", "2026-03", 450.0, "2026-05-31", "PENDIENTE", null),
            PensionDto("p4", "u1", "2026-04", 450.0, "2026-06-30", "PENDIENTE", null)
        )
    }
}
