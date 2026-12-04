package pe.edu.unigestion.app_alumno.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import pe.edu.unigestion.app_alumno.data.repository.SyncRepository
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Worker de sincronización (WorkManager).
 *
 * - Ejecuta la cola de operaciones pendientes y el pull de recursos.
 * - Programado periódicamente cada 15 minutos con requisito de red conectada
 *   y backoff exponencial para reintentos.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repo = SyncRepository.getInstance(applicationContext)

        return try {
            val resultado = repo.sincronizarTodo()
            if (resultado.isSuccess) {
                Result.success()
            } else {
                // Sin conexión o fallo transitorio: reintentar con backoff.
                Result.retry()
            }
        } catch (e: IOException) {
            Result.retry()
        } catch (e: Exception) {
            Result.failure()
        }
    }

    companion object {
        const val TRABAJO_PERIODICO = "unigestion_sync_alumno_periodico"
        const val TRABAJO_UNICO = "unigestion_sync_alumno_unico"

        /** Sincronización periódica en segundo plano (cada 15 min, solo con red). */
        fun programarPeriodico(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                TRABAJO_PERIODICO,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        /** Sincronización inmediata única (disparada al recuperar conexión o manualmente). */
        fun sincronizarAhora(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                TRABAJO_UNICO,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
