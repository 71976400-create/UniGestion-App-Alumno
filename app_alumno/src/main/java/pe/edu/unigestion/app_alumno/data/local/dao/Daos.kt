package pe.edu.unigestion.app_alumno.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import pe.edu.unigestion.app_alumno.data.local.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {
    @Query("SELECT * FROM usuarios WHERE correo = :correo AND (clave = :clave OR clave = :claveHash) LIMIT 1")
    suspend fun login(correo: String, clave: String, claveHash: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE correo = :correo AND clave = :clave LIMIT 1")
    suspend fun login(correo: String, clave: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE correo = :correo LIMIT 1")
    suspend fun porCorreo(correo: String): UsuarioEntity?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun porId(id: String): UsuarioEntity?

    @Query("SELECT COUNT(*) FROM usuarios")
    suspend fun contar(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(usuarios: List<UsuarioEntity>)
}

@Dao
interface CursoDao {
    @Query("SELECT * FROM cursos ORDER BY nombre")
    fun listarFlow(): Flow<List<CursoEntity>>

    @Query("SELECT * FROM cursos ORDER BY nombre")
    suspend fun listar(): List<CursoEntity>

    @Query("SELECT * FROM cursos WHERE id = :id LIMIT 1")
    suspend fun porId(id: String): CursoEntity?

    @Query("SELECT * FROM cursos WHERE id IN (:ids)")
    fun porIdsFlow(ids: List<String>): Flow<List<CursoEntity>>

    @Query("SELECT * FROM cursos WHERE id IN (:ids)")
    suspend fun porIds(ids: List<String>): List<CursoEntity>

    @Query(
        """
        SELECT * FROM cursos
        WHERE (:facultad IS NULL OR facultad = :facultad)
          AND (:ciclo IS NULL OR ciclo = :ciclo)
          AND (:modalidad IS NULL OR modalidad = :modalidad)
        ORDER BY nombre
        """
    )
    fun filtrarFlow(facultad: String?, ciclo: Int?, modalidad: String?): Flow<List<CursoEntity>>

    @Query("SELECT DISTINCT facultad FROM cursos ORDER BY facultad")
    fun facultadesFlow(): Flow<List<String>>

    @Query("SELECT DISTINCT ciclo FROM cursos ORDER BY ciclo")
    suspend fun ciclos(): List<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(curso: CursoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodos(cursos: List<CursoEntity>)

    @Query("UPDATE cursos SET matriculados = matriculados + 1 WHERE id = :cursoId")
    suspend fun incrementarMatriculados(cursoId: String)

    @Query("UPDATE cursos SET matriculados = :matriculados WHERE id = :cursoId")
    suspend fun actualizarMatriculados(cursoId: String, matriculados: Int)

    @Transaction
    @Query("SELECT * FROM cursos WHERE id = :cursoId LIMIT 1")
    fun porIdConSesionesFlow(cursoId: String): Flow<CursoConSesiones?>
}

@Dao
interface MatriculaDao {
    @Query("SELECT * FROM matriculas WHERE alumnoId = :alumnoId")
    fun porAlumnoFlow(alumnoId: String): Flow<List<MatriculaEntity>>

    @Transaction
    @Query("SELECT * FROM matriculas WHERE alumnoId = :alumnoId")
    fun porAlumnoConCursoFlow(alumnoId: String): Flow<List<MatriculaConCurso>>

    @Query("SELECT * FROM matriculas WHERE alumnoId = :alumnoId")
    suspend fun porAlumno(alumnoId: String): List<MatriculaEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM matriculas WHERE alumnoId = :alumnoId AND cursoId = :cursoId)")
    suspend fun existe(alumnoId: String, cursoId: String): Boolean

    @Query("SELECT COUNT(*) FROM matriculas WHERE cursoId = :cursoId")
    suspend fun contarPorCurso(cursoId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(matricula: MatriculaEntity)
}

@Dao
interface SesionDao {
    @Query("SELECT * FROM sesiones")
    fun listarFlow(): Flow<List<SesionEntity>>

    @Query("SELECT * FROM sesiones")
    suspend fun listar(): List<SesionEntity>

    @Query("SELECT * FROM sesiones WHERE cursoId IN (:cursoIds) ORDER BY fecha DESC, inicio DESC")
    fun porCursosFlow(cursoIds: List<String>): Flow<List<SesionEntity>>

    @Query("SELECT * FROM sesiones WHERE cursoId IN (:cursoIds) ORDER BY fecha DESC, inicio DESC")
    suspend fun porCursos(cursoIds: List<String>): List<SesionEntity>

    @Query("SELECT * FROM sesiones WHERE id = :id LIMIT 1")
    suspend fun porId(id: String): SesionEntity?

    @Query("SELECT * FROM sesiones WHERE id = :id LIMIT 1")
    fun porIdFlow(id: String): Flow<SesionEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(sesion: SesionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodas(sesiones: List<SesionEntity>)
}

@Dao
interface AsistenciaDao {
    @Query("SELECT * FROM asistencias WHERE alumnoId = :alumnoId ORDER BY fechaHora DESC")
    fun porAlumnoFlow(alumnoId: String): Flow<List<AsistenciaEntity>>

    @Query("SELECT * FROM asistencias WHERE sesionId = :sesionId AND alumnoId = :alumnoId LIMIT 1")
    suspend fun porSesionYAlumno(sesionId: String, alumnoId: String): AsistenciaEntity?

    @Query("SELECT * FROM asistencias WHERE uuidOperacion = :uuid LIMIT 1")
    suspend fun porUuid(uuid: String): AsistenciaEntity?

    @Query("SELECT * FROM asistencias WHERE sincronizado = 0")
    suspend fun noSincronizadas(): List<AsistenciaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(asistencia: AsistenciaEntity)

    @Query("UPDATE asistencias SET sincronizado = 1 WHERE uuidOperacion = :uuid")
    suspend fun marcarSincronizado(uuid: String)
}

@Dao
interface JustificacionDao {
    @Query(
        """
        SELECT j.* FROM justificaciones j
        INNER JOIN asistencias a ON a.id = j.asistenciaId
        WHERE a.alumnoId = :alumnoId
        ORDER BY j.rowid DESC
        """
    )
    fun porAlumnoFlow(alumnoId: String): Flow<List<JustificacionEntity>>

    @Query("SELECT COUNT(*) FROM justificaciones j INNER JOIN asistencias a ON a.id = j.asistenciaId WHERE a.alumnoId = :alumnoId AND j.estado = 'APROBADA' AND a.estado = 'FALTA'")
    suspend fun justificadasAprobadas(alumnoId: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(justificacion: JustificacionEntity)

    @Query("UPDATE justificaciones SET estado = :estado WHERE id = :id")
    suspend fun actualizarEstado(id: String, estado: String)
}

@Dao
interface PensionDao {
    @Query("SELECT * FROM pensiones WHERE alumnoId = :alumnoId ORDER BY periodo")
    fun porAlumnoFlow(alumnoId: String): Flow<List<PensionEntity>>

    @Query("SELECT * FROM pensiones WHERE id = :id LIMIT 1")
    suspend fun porId(id: String): PensionEntity?

    @Query("SELECT COUNT(*) FROM pensiones WHERE alumnoId = :alumnoId AND estado = 'VENCIDA'")
    suspend fun contarVencidas(alumnoId: String): Int

    @Query("UPDATE pensiones SET estado = :estado, nroOperacionBanco = :nroOperacion WHERE id = :id")
    suspend fun actualizarEstado(id: String, estado: String, nroOperacion: String?)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(pension: PensionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardarTodas(pensiones: List<PensionEntity>)
}
