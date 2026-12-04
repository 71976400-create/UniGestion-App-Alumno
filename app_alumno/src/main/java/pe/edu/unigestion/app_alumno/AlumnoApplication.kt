package pe.edu.unigestion.app_alumno

import android.app.Application
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import pe.edu.unigestion.app_alumno.data.remote.FirestoreSync
import pe.edu.unigestion.app_alumno.data.repository.AuthRepository
import pe.edu.unigestion.app_alumno.data.repository.SyncRepository
import pe.edu.unigestion.app_alumno.worker.SyncWorker

class AlumnoApplication : Application() {
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        FirestoreSync.iniciarEscuchaTiempoReal(this)
        appScope.launch {
            AuthRepository.getInstance(this@AlumnoApplication).asegurarSemillaLocal()
            SyncRepository.getInstance(this@AlumnoApplication).sincronizarTodo()
        }
        SyncWorker.programarPeriodico(this)
    }
}
