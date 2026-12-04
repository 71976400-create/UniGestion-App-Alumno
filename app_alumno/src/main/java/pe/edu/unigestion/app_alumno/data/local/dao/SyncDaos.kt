package pe.edu.unigestion.app_alumno.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import pe.edu.unigestion.app_alumno.data.local.entities.OperacionPendienteEntity
import pe.edu.unigestion.app_alumno.data.local.entities.SyncMetadataEntity

@Dao
interface OperacionPendienteDao {
    @Query("SELECT * FROM operaciones_pendientes WHERE estado != 'SINCRONIZADO' ORDER BY fechaRegistro")
    fun pendientesFlow(): Flow<List<OperacionPendienteEntity>>

    @Query("SELECT * FROM operaciones_pendientes WHERE estado IN ('PENDIENTE', 'ENVIANDO') ORDER BY fechaRegistro")
    suspend fun ejecutables(): List<OperacionPendienteEntity>

    @Query("SELECT * FROM operaciones_pendientes WHERE uuidOperacion = :uuid LIMIT 1")
    suspend fun porUuid(uuid: String): OperacionPendienteEntity?

    @Query("SELECT COUNT(*) FROM operaciones_pendientes WHERE estado != 'SINCRONIZADO'")
    fun contarPendientesFlow(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertar(operacion: OperacionPendienteEntity): Long

    @Update
    suspend fun actualizar(operacion: OperacionPendienteEntity)

    @Delete
    suspend fun eliminar(operacion: OperacionPendienteEntity)
}

@Dao
interface SyncMetadataDao {
    @Query("SELECT * FROM sync_metadata WHERE recurso = :recurso LIMIT 1")
    suspend fun obtener(recurso: String): SyncMetadataEntity?

    @Query("SELECT * FROM sync_metadata ORDER BY recurso")
    fun listarFlow(): Flow<List<SyncMetadataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun guardar(metadata: SyncMetadataEntity)
}
