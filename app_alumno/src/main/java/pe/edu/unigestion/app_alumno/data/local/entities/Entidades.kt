package pe.edu.unigestion.app_alumno.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "usuarios")
data class UsuarioEntity(
    @PrimaryKey val id: String,
    val nombre: String,
    val correo: String,
    val clave: String,
    val rol: String
)

@Entity(tableName = "cursos")
data class CursoEntity(
    @PrimaryKey val id: String,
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

@Entity(tableName = "matriculas", indices = [Index("alumnoId"), Index("cursoId")])
data class MatriculaEntity(
    @PrimaryKey val id: String,
    val alumnoId: String,
    val cursoId: String,
    val nota: Double?,
    val estado: String,
    val notaC1: Double? = null,
    val notaEP: Double? = null,
    val notaC2: Double? = null,
    val notaEF: Double? = null
)

@Entity(tableName = "sesiones", indices = [Index("cursoId")])
data class SesionEntity(
    @PrimaryKey val id: String,
    val cursoId: String,
    val fecha: String,
    val inicio: String,
    val fin: String?,
    val latitud: Double,
    val longitud: Double
)

@Entity(
    tableName = "asistencias",
    indices = [
        Index(value = ["uuidOperacion"], unique = true),
        Index("sesionId"),
        Index("alumnoId")
    ]
)
data class AsistenciaEntity(
    @PrimaryKey val id: String,
    val uuidOperacion: String,
    val sesionId: String,
    val alumnoId: String,
    val estado: String,
    val fechaHora: Long,
    val sincronizado: Boolean
)

@Entity(tableName = "justificaciones", indices = [Index("asistenciaId")])
data class JustificacionEntity(
    @PrimaryKey val id: String,
    val asistenciaId: String,
    val motivo: String,
    val evidenciaUrl: String,
    val estado: String
)

@Entity(tableName = "pensiones", indices = [Index("alumnoId")])
data class PensionEntity(
    @PrimaryKey val id: String,
    val alumnoId: String,
    val periodo: String,
    val monto: Double,
    val vencimiento: String,
    val estado: String,
    val nroOperacionBanco: String?
)

/**
 * POJO Relacional Room: Matrícula vinculada con los datos completos del Curso (@Relation 1:1).
 */
data class MatriculaConCurso(
    @androidx.room.Embedded val matricula: MatriculaEntity,
    @androidx.room.Relation(
        parentColumn = "cursoId",
        entityColumn = "id"
    )
    val curso: CursoEntity
)

/**
 * POJO Relacional Room: Curso con su lista de sesiones de clase programadas (@Relation 1:N).
 */
data class CursoConSesiones(
    @androidx.room.Embedded val curso: CursoEntity,
    @androidx.room.Relation(
        parentColumn = "id",
        entityColumn = "cursoId"
    )
    val sesiones: List<SesionEntity>
)
