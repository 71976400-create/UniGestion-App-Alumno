package pe.edu.unigestion.app_alumno.data.local.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Operación encolada offline. Cada operación lleva un [uuidOperacion] único
 * que el servidor usa como clave de idempotencia para evitar duplicados
 * cuando la operación se reenvía tras varios reintentos.
 *
 * Estados obligatorios: PENDIENTE, ENVIANDO, SINCRONIZADO, ERROR.
 */
@Entity(
    tableName = "operaciones_pendientes",
    indices = [Index(value = ["uuidOperacion"], unique = true)]
)
data class OperacionPendienteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val uuidOperacion: String,
    val entidad: String,
    val idEntidadLocal: String,
    val tipoOperacion: String,
    @ColumnInfo(name = "payloadJson") val payloadJson: String,
    val fechaRegistro: Long,
    val estado: String,
    val intentos: Int = 0,
    val mensajeError: String? = null
) {
    /** Alias de compatibilidad. */
    val payload: String get() = payloadJson

    companion object {
        const val ESTADO_PENDIENTE = "PENDIENTE"
        const val ESTADO_ENVIANDO = "ENVIANDO"
        const val ESTADO_SINCRONIZADO = "SINCRONIZADO"
        const val ESTADO_ERROR = "ERROR"

        // Alias de retrocompatibilidad
        const val ESTADO_REINTENTO = ESTADO_PENDIENTE
        const val ESTADO_COMPLETADA = ESTADO_SINCRONIZADO
    }
}

/** Metadatos de sincronización por recurso (pull incremental con cursor remoto). */
@Entity(tableName = "sync_metadata")
data class SyncMetadataEntity(
    @PrimaryKey val recurso: String,
    val ultimaSincronizacionExitosa: Long,
    val cursorRemoto: String?
)
