package pe.edu.unigestion.app_alumno.model

import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.sqrt
import kotlin.math.atan2

// ---------------------------------------------------------------------------
// Enums de dominio
// ---------------------------------------------------------------------------

enum class ModalidadCurso(val valor: String) {
    PRESENCIAL("Presencial"),
    VIRTUAL("Virtual"),
    HIBRIDO("Híbrido");

    companion object {
        fun desde(valor: String): ModalidadCurso = entries.firstOrNull { it.valor == valor } ?: PRESENCIAL
    }
}

enum class EstadoMatricula(val valor: String) {
    MATRICULADO("MATRICULADO"),
    RETIRADO("RETIRADO");

    companion object {
        fun desde(valor: String): EstadoMatricula = entries.firstOrNull { it.valor == valor } ?: MATRICULADO
    }
}

enum class EstadoAsistencia(val valor: String) {
    ASISTIO("ASISTIO"),
    FALTA("FALTA"),
    TARDANZA("TARDANZA"),
    JUSTIFICADA("JUSTIFICADA");

    companion object {
        fun desde(valor: String): EstadoAsistencia = entries.firstOrNull { it.valor == valor } ?: FALTA
    }
}

enum class EstadoJustificacion(val valor: String) {
    PENDIENTE("PENDIENTE"),
    APROBADA("APROBADA"),
    RECHAZADA("RECHAZADA");

    companion object {
        fun desde(valor: String): EstadoJustificacion =
            entries.firstOrNull { it.valor == valor } ?: PENDIENTE
    }
}

enum class EstadoPension(val valor: String) {
    PENDIENTE("PENDIENTE"),
    VENCIDA("VENCIDA"),
    PAGADA("PAGADA");

    companion object {
        fun desde(valor: String): EstadoPension = entries.firstOrNull { it.valor == valor } ?: PENDIENTE
    }
}

// ---------------------------------------------------------------------------
// Modelos de dominio
// ---------------------------------------------------------------------------

data class Usuario(
    val id: String,
    val nombre: String,
    val correo: String,
    val rol: RolUsuario
)

data class Curso(
    val id: String,
    val nombre: String,
    val facultad: String,
    val ciclo: Int,
    val modalidad: ModalidadCurso,
    val cupoMaximo: Int,
    val matriculados: Int,
    val docente: String = "Ing. Carlos Mendoza",
    val aula: String = "Lab 402 - Pab. A",
    val horario: String = "Lun/Mié 08:00-10:00",
    val creditos: Int = 4
) {
    val vacantesDisponibles: Int get() = (cupoMaximo - matriculados).coerceAtLeast(0)
    val tieneVacantes: Boolean get() = vacantesDisponibles > 0
}

data class Matricula(
    val id: String,
    val alumnoId: String,
    val cursoId: String,
    val nota: Double?,
    val estado: EstadoMatricula,
    val notaC1: Double? = null,
    val notaEP: Double? = null,
    val notaC2: Double? = null,
    val notaEF: Double? = null
) {
    /** Promedio Final ponderado oficial: 20% C1 + 25% EP + 20% C2 + 35% EF */
    val promedioPonderado: Double?
        get() {
            if (notaC1 == null && notaEP == null && notaC2 == null && notaEF == null) return nota
            val c1 = notaC1 ?: 0.0
            val ep = notaEP ?: 0.0
            val c2 = notaC2 ?: 0.0
            val ef = notaEF ?: 0.0
            return 0.20 * c1 + 0.25 * ep + 0.20 * c2 + 0.35 * ef
        }
}

data class Sesion(
    val id: String,
    val cursoId: String,
    val fecha: String,
    val inicio: String,
    val fin: String?,
    val latitud: Double,
    val longitud: Double
)

data class Asistencia(
    val id: String,
    val uuidOperacion: String,
    val sesionId: String,
    val alumnoId: String,
    val estado: EstadoAsistencia,
    val fechaHora: Long,
    val sincronizado: Boolean
)

data class Justificacion(
    val id: String,
    val asistenciaId: String,
    val motivo: String,
    val evidenciaUrl: String,
    val estado: EstadoJustificacion
)

data class Pension(
    val id: String,
    val alumnoId: String,
    val periodo: String,
    val monto: Double,
    val vencimiento: String,
    val estado: EstadoPension,
    val nroOperacionBanco: String?
)

// ---------------------------------------------------------------------------
// Semáforo de inasistencias (regla: Verde <10%, Ámbar 10%–20%, Rojo >20%)
// ---------------------------------------------------------------------------

enum class NivelInasistencia { VERDE, AMBAR, ROJO }

data class ResumenInasistencia(
    val sesionesDictadas: Int,
    val faltas: Int,
    val faltasJustificadasAprobadas: Int = 0
) {
    /** Faltas que cuentan para el cálculo (las justificaciones APROBADAS se descuentan). */
    val faltasEfectivas: Int get() = (faltas - faltasJustificadasAprobadas).coerceAtLeast(0)

    /** % de inasistencias = faltas / sesiones dictadas. */
    val porcentaje: Double
        get() = if (sesionesDictadas <= 0) 0.0 else faltasEfectivas * 100.0 / sesionesDictadas

    val nivel: NivelInasistencia
        get() = when {
            porcentaje > UMBRAL_DESAPROBACION -> NivelInasistencia.ROJO
            porcentaje >= UMBRAL_ALERTA_BAJA -> NivelInasistencia.AMBAR
            else -> NivelInasistencia.VERDE
        }

    val desaprobadoPorInasistencia: Boolean get() = porcentaje > UMBRAL_DESAPROBACION

    /** Máximo de faltas que se puede acumular sin superar el 20%. */
    val faltasPermitidas: Int get() = floor(sesionesDictadas * UMBRAL_DESAPROBACION / 100.0).toInt()

    /** Faltas restantes antes de caer en "Desaprobado por inasistencia". */
    val faltasRestantesAntesDelLimite: Int
        get() = (faltasPermitidas - faltasEfectivas).coerceAtLeast(0)

    companion object {
        const val UMBRAL_ALERTA_BAJA = 10.0   // Verde -> Ámbar
        const val UMBRAL_ALERTA_ALTA = 15.0  // Alerta fuerte al apoderado
        const val UMBRAL_DESAPROBACION = 20.0
    }
}

// ---------------------------------------------------------------------------
// Token QR de asistencia (rotación cada 30 segundos)
// Formato: "SESION_ID|TIMESTAMP_MILLIS|FIRMA"
// ---------------------------------------------------------------------------

data class TokenQr(
    val sesionId: String,
    val generadoEnMillis: Long,
    val firma: String
) {
    fun aTexto(): String = "$sesionId|$generadoEnMillis|$firma"

    /** El QR es válido mientras no hayan pasado más de 30 segundos desde su generación. */
    fun vigente(ahoraMillis: Long = System.currentTimeMillis()): Boolean =
        ahoraMillis - generadoEnMillis in 0..VALIDEZ_MILLIS

    companion object {
        const val VALIDEZ_MILLIS = 30_000L
        const val METROS_MAXIMOS_AULA = 100.0

        fun parsear(texto: String): TokenQr? = runCatching {
            val partes = texto.trim().split("|")
            require(partes.size == 3) { "Formato de QR inválido" }
            TokenQr(partes[0], partes[1].toLong(), partes[2])
        }.getOrNull()
    }
}

// ---------------------------------------------------------------------------
// Utilidad geográfica: distancia Haversine en metros (validación GPS < 100m)
// ---------------------------------------------------------------------------

fun distanciaMetros(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val radioTierraM = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLon / 2) * sin(dLon / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return radioTierraM * c
}
