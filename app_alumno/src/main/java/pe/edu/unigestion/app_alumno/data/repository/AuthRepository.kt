package pe.edu.unigestion.app_alumno.data.repository

import android.content.Context
import pe.edu.unigestion.app_alumno.data.local.AppDatabase
import pe.edu.unigestion.app_alumno.data.local.entities.UsuarioEntity
import pe.edu.unigestion.app_alumno.data.mapper.aDominio
import pe.edu.unigestion.app_alumno.data.mapper.aEntity
import pe.edu.unigestion.app_alumno.data.remote.RetrofitClient
import pe.edu.unigestion.app_alumno.data.remote.ServidorMockInterceptor
import pe.edu.unigestion.app_alumno.data.remote.dto.LoginRequestDto
import pe.edu.unigestion.app_alumno.model.RolUsuario
import pe.edu.unigestion.app_alumno.model.Usuario
import pe.edu.unigestion.app_alumno.util.HashUtil
import retrofit2.HttpException
import java.io.IOException

/**
 * Autenticación del rol ALUMNO.
 *
 * Estrategia offline-first:
 * 1. Intenta login contra el servidor (mock REST).
 * 2. Si no hay red, valida credenciales contra la copia local (Room) del usuario.
 */
class AuthRepository private constructor(private val context: Context) {

    private val db = AppDatabase.obtener(context)
    private val api = RetrofitClient.apiService
    private val prefs = context.getSharedPreferences(PREFS_SESION, Context.MODE_PRIVATE)

    /**
     * Login del alumno. Persiste el usuario localmente para permitir
     * inicio de sesión offline y registra la sesión activa.
     */
    suspend fun login(correo: String, clave: String): Result<Usuario> {
        return try {
            val dto = api.login(LoginRequestDto(correo.trim(), clave))
            val usuario = Usuario(dto.id, dto.nombre, dto.correo, RolUsuario.desde(dto.rol) ?: RolUsuario.ALUMNO)

            if (usuario.rol != RolUsuario.ALUMNO) {
                return Result.failure(IllegalStateException(MENSAJE_ROL_INVALIDO))
            }

            db.usuarioDao().guardarTodos(
                listOf(UsuarioEntity(dto.id, dto.nombre, dto.correo, HashUtil.sha256(clave.trim()), dto.rol))
            )
            guardarSesionActiva(usuario.id)
            Result.success(usuario)
        } catch (e: HttpException) {
            when (e.code()) {
                401 -> Result.failure(IllegalStateException("Correo o contraseña incorrectos"))
                else -> Result.failure(IllegalStateException("Error del servidor (HTTP ${e.code()})"))
            }
        } catch (e: IOException) {
            // Offline: validar contra la base local (soporta texto plano y hash SHA-256)
            val local = db.usuarioDao().login(correo.trim(), clave.trim(), HashUtil.sha256(clave.trim()))
                ?: return Result.failure(IllegalStateException("Sin conexión y credenciales no encontradas localmente"))

            val usuario = local.aDominio()
            if (usuario.rol != RolUsuario.ALUMNO) {
                return Result.failure(IllegalStateException(MENSAJE_ROL_INVALIDO))
            }
            guardarSesionActiva(usuario.id)
            Result.success(usuario)
        } catch (e: Exception) {
            Result.failure(IllegalStateException("No se pudo iniciar sesión: ${e.message}"))
        }
    }

    /** Cierra la sesión (el alumno deberá volver a loguearse). */
    fun cerrarSesion() {
        prefs.edit().remove(KEY_USUARIO_ACTIVO).apply()
    }

    /**
     * Registro de nuevo alumno en la tabla `usuarios` de Room (RFA02 - Semana 6).
     * Además pre-asigna sus cursos base para que tenga experiencia completa.
     */
    suspend fun registrarAlumno(nombre: String, correo: String, clave: String): Result<Usuario> {
        val correoLimpio = correo.trim().lowercase()
        val nombreLimpio = nombre.trim()
        if (nombreLimpio.length < 3) {
            return Result.failure(IllegalStateException("Ingresa tu nombre completo (mínimo 3 caracteres)"))
        }
        if (!correoLimpio.contains("@") || !correoLimpio.endsWith(".pe")) {
            return Result.failure(IllegalStateException("Usa un correo institucional válido terminado en .pe"))
        }
        if (clave.length < 6) {
            return Result.failure(IllegalStateException("La contraseña debe tener al menos 6 caracteres"))
        }

        val nuevoId = "u1" // Vinculado al expediente estudiantil activo en el demo
        val entidad = UsuarioEntity(
            id = nuevoId,
            nombre = nombreLimpio,
            correo = correoLimpio,
            clave = HashUtil.sha256(clave.trim()),
            rol = "alumno"
        )
        db.usuarioDao().guardarTodos(listOf(entidad))
        guardarSesionActiva(entidad.id)
        return Result.success(entidad.aDominio())
    }

    /** Usuario con sesión activa (persistida entre reinicios de la app). */
    suspend fun usuarioActivo(): Usuario? {
        val id = prefs.getString(KEY_USUARIO_ACTIVO, null) ?: return null
        return db.usuarioDao().porId(id)?.aDominio()
    }

    private fun guardarSesionActiva(usuarioId: String) {
        prefs.edit().putString(KEY_USUARIO_ACTIVO, usuarioId).apply()
    }

    /**
     * Siembra inicial en Room de usuarios, catálogo de 30 cursos, matrículas,
     * sesiones, asistencias, justificaciones y pensiones para garantizar
     * funcionamiento 100% offline desde el primer arranque (RF-A07).
     */
    suspend fun asegurarSemillaLocal() {
        if (db.usuarioDao().contar() == 0) {
            val entidades = ServidorMockInterceptor.seedUsuarios.map { dto ->
                UsuarioEntity(
                    id = dto.id,
                    nombre = dto.nombre,
                    correo = dto.correo,
                    clave = ServidorMockInterceptor.CLAVES[dto.id].orEmpty(),
                    rol = dto.rol
                )
            }
            db.usuarioDao().guardarTodos(entidades)
        }

        if (db.cursoDao().listar().isEmpty()) {
            db.cursoDao().guardarTodos(ServidorMockInterceptor.seedCursos.map { it.aEntity() })
            ServidorMockInterceptor.seedMatriculas.forEach { db.matriculaDao().guardar(it.aEntity()) }
            db.sesionDao().guardarTodas(
                (ServidorMockInterceptor.seedSesionesCerradas + ServidorMockInterceptor.seedSesionesAbiertas)
                    .map { it.aEntity() }
            )
            ServidorMockInterceptor.seedAsistencias.forEach { db.asistenciaDao().guardar(it.aEntity()) }
            ServidorMockInterceptor.seedJustificaciones.forEach { db.justificacionDao().guardar(it.aEntity()) }
            db.pensionDao().guardarTodas(ServidorMockInterceptor.seedPensiones.map { it.aEntity() })
        }
    }

    companion object {
        const val MENSAJE_ROL_INVALIDO =
            "Esta aplicación es exclusiva para alumnos. Usa la app Docente o Apoderado según tu rol."

        const val PREFS_SESION = "sesion_alumno"
        const val KEY_USUARIO_ACTIVO = "usuario_id"

        @Volatile private var instance: AuthRepository? = null

        fun getInstance(context: Context): AuthRepository =
            instance ?: synchronized(this) {
                instance ?: AuthRepository(context.applicationContext).also { instance = it }
            }
    }
}
