package pe.edu.unigestion.app_alumno.data.remote.dto

import com.google.gson.annotations.SerializedName

// ------------------------------- QR docente ----------------------------------

/** QR "proyectado" por el docente; rota cada 30 segundos (vigencia del lado servidor). */
data class QrTokenDto(
    val sesionId: String,
    val texto: String,
    val generadoEn: Long,
    val vigenteHasta: Long
)

// ------------------------------- Auth --------------------------------------

data class LoginRequestDto(
    val correo: String,
    val clave: String
)

data class UsuarioDto(
    val id: String,
    val nombre: String,
    val correo: String,
    val rol: String
)

// ----------------------------- Catálogo ------------------------------------

data class CursoDto(
    val id: String,
    val nombre: String,
    val facultad: String,
    val ciclo: Int,
    val modalidad: String,
    val cupoMaximo: Int,
    val matriculados: Int,
    val docente: String = "Ing. Carlos Mendoza",
    val aula: String = "Lab 402 - Pab. A",
    val horario: String = "Lun/Mié 08:00-10:00",
    val creditos: Int = 4
)

data class MatriculaDto(
    val id: String,
    val alumnoId: String,
    val cursoId: String,
    val nota: Double?,
    val estado: String,
    val notaC1: Double? = null,
    val notaEP: Double? = null,
    val notaC2: Double? = null,
    val notaEF: Double? = null
)

data class SesionDto(
    val id: String,
    val cursoId: String,
    val fecha: String,
    val inicio: String,
    val fin: String?,
    val latitud: Double,
    val longitud: Double
)

data class AsistenciaDto(
    val id: String,
    @SerializedName("uuidOperacion") val uuidOperacion: String,
    val sesionId: String,
    val alumnoId: String,
    val estado: String,
    val fechaHora: Long,
    val sincronizado: Boolean = true
)

data class JustificacionDto(
    val id: String,
    val asistenciaId: String,
    val motivo: String,
    val evidenciaUrl: String,
    val estado: String
)

data class PensionDto(
    val id: String,
    val alumnoId: String,
    val periodo: String,
    val monto: Double,
    val vencimiento: String,
    val estado: String,
    val nroOperacionBanco: String?
)

// --------------------- Operaciones pendientes (idempotentes) ----------------

data class OperacionRequestDto(
    val uuidOperacion: String,
    val entidad: String,
    val tipoOperacion: String,
    val idEntidadLocal: String,
    val payload: String
)

data class OperacionRespuestaDto(
    val aceptado: Boolean,
    val idempotente: Boolean,
    val mensaje: String
)

// ------------------------------- Pensiones ----------------------------------

data class PagoPensionRequestDto(
    val uuidOperacion: String,
    val pensionId: String,
    val alumnoId: String,
    val periodo: String,
    val monto: Double
)

/** Confirmación simulada del Banco Andino: solo con esta respuesta la pensión pasa a PAGADA. */
data class PagoPensionRespuestaDto(
    val aceptado: Boolean,
    val nroOperacionBanco: String?,
    val codigoRecaudacion: String?,
    val mensaje: String
)
