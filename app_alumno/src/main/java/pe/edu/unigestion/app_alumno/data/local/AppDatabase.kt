package pe.edu.unigestion.app_alumno.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import pe.edu.unigestion.app_alumno.data.local.dao.*
import pe.edu.unigestion.app_alumno.data.local.entities.*
import pe.edu.unigestion.app_alumno.data.repository.AuthRepository

@Database(
    entities = [
        UsuarioEntity::class,
        CursoEntity::class,
        MatriculaEntity::class,
        SesionEntity::class,
        AsistenciaEntity::class,
        JustificacionEntity::class,
        PensionEntity::class,
        OperacionPendienteEntity::class,
        SyncMetadataEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun usuarioDao(): UsuarioDao
    abstract fun cursoDao(): CursoDao
    abstract fun matriculaDao(): MatriculaDao
    abstract fun sesionDao(): SesionDao
    abstract fun asistenciaDao(): AsistenciaDao
    abstract fun justificacionDao(): JustificacionDao
    abstract fun pensionDao(): PensionDao
    abstract fun operacionPendienteDao(): OperacionPendienteDao
    abstract fun syncMetadataDao(): SyncMetadataDao

    companion object {
        const val NOMBRE_BD = "alumno_unigestion_db"

        @Volatile private var instance: AppDatabase? = null

        fun obtener(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    NOMBRE_BD
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                AuthRepository.getInstance(context.applicationContext).asegurarSemillaLocal()
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                AuthRepository.getInstance(context.applicationContext).asegurarSemillaLocal()
                            }
                        }
                    })
                    .build()
                    .also { instance = it }
            }
    }
}
