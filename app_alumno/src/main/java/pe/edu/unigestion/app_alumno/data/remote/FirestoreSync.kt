package pe.edu.unigestion.app_alumno.data.remote

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import pe.edu.unigestion.app_alumno.data.local.AppDatabase
import pe.edu.unigestion.app_alumno.data.local.entities.*

/**
 * Sincronizador en tiempo real con Cloud Firestore (unigestion-peru-a2c3c).
 * Mantiene Room como única fuente de verdad para la UI (Offline-First) y propaga
 * los cambios entre app_alumno, app_docente_admin y app_apoderado al instante.
 */
object FirestoreSync {

    private val fs by lazy { Firebase.firestore }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var escuchando = false

    fun iniciarEscuchaTiempoReal(context: Context) {
        if (escuchando) return
        escuchando = true
        val db = AppDatabase.obtener(context)

        fs.collection("cursos").addSnapshotListener { snap, _ ->
            val docs = snap?.documents ?: return@addSnapshotListener
            scope.launch {
                val lista = docs.mapNotNull { d ->
                    val id = d.getString("id") ?: d.id
                    val nombre = d.getString("nombre") ?: return@mapNotNull null
                    CursoEntity(
                        id = id,
                        nombre = nombre,
                        facultad = d.getString("facultad") ?: "Ingeniería",
                        ciclo = (d.getLong("ciclo") ?: 1L).toInt(),
                        modalidad = d.getString("modalidad") ?: "Presencial",
                        cupoMaximo = (d.getLong("cupoMaximo") ?: 30L).toInt(),
                        matriculados = (d.getLong("matriculados") ?: 0L).toInt(),
                        docente = d.getString("docente") ?: "Ing. Carlos Mendoza",
                        aula = d.getString("aula") ?: "Lab 402",
                        horario = d.getString("horario") ?: "Lun/Mié 08:00-10:00",
                        creditos = (d.getLong("creditos") ?: 4L).toInt()
                    )
                }
                if (lista.isNotEmpty()) db.cursoDao().guardarTodos(lista)
            }
        }

        fs.collection("matriculas").addSnapshotListener { snap, _ ->
            val docs = snap?.documents ?: return@addSnapshotListener
            scope.launch {
                docs.forEach { d ->
                    val id = d.getString("id") ?: d.id
                    val alumnoId = d.getString("alumnoId") ?: return@forEach
                    val cursoId = d.getString("cursoId") ?: return@forEach
                    db.matriculaDao().guardar(
                        MatriculaEntity(
                            id = id,
                            alumnoId = alumnoId,
                            cursoId = cursoId,
                            nota = d.getDouble("nota"),
                            estado = d.getString("estado") ?: "MATRICULADO",
                            notaC1 = d.getDouble("notaC1"),
                            notaEP = d.getDouble("notaEP"),
                            notaC2 = d.getDouble("notaC2"),
                            notaEF = d.getDouble("notaEF")
                        )
                    )
                }
            }
        }

        fs.collection("sesiones").addSnapshotListener { snap, _ ->
            val docs = snap?.documents ?: return@addSnapshotListener
            scope.launch {
                val lista = docs.mapNotNull { d ->
                    val id = d.getString("id") ?: d.id
                    val cursoId = d.getString("cursoId") ?: return@mapNotNull null
                    SesionEntity(
                        id = id,
                        cursoId = cursoId,
                        fecha = d.getString("fecha") ?: "",
                        inicio = d.getString("inicio") ?: "08:00",
                        fin = d.getString("fin"),
                        latitud = d.getDouble("latitud") ?: -12.0453,
                        longitud = d.getDouble("longitud") ?: -77.0311
                    )
                }
                if (lista.isNotEmpty()) db.sesionDao().guardarTodas(lista)
            }
        }

        fs.collection("asistencias").addSnapshotListener { snap, _ ->
            val docs = snap?.documents ?: return@addSnapshotListener
            scope.launch {
                docs.forEach { d ->
                    val id = d.getString("id") ?: d.id
                    val uuid = d.getString("uuidOperacion") ?: id
                    val sesionId = d.getString("sesionId") ?: return@forEach
                    val alumnoId = d.getString("alumnoId") ?: return@forEach
                    db.asistenciaDao().guardar(
                        AsistenciaEntity(
                            id = id,
                            uuidOperacion = uuid,
                            sesionId = sesionId,
                            alumnoId = alumnoId,
                            estado = d.getString("estado") ?: "ASISTIO",
                            fechaHora = d.getLong("fechaHora") ?: System.currentTimeMillis(),
                            sincronizado = d.getBoolean("sincronizado") ?: true
                        )
                    )
                }
            }
        }

        fs.collection("justificaciones").addSnapshotListener { snap, _ ->
            val docs = snap?.documents ?: return@addSnapshotListener
            scope.launch {
                docs.forEach { d ->
                    val id = d.getString("id") ?: d.id
                    val asistenciaId = d.getString("asistenciaId") ?: return@forEach
                    db.justificacionDao().guardar(
                        JustificacionEntity(
                            id = id,
                            asistenciaId = asistenciaId,
                            motivo = d.getString("motivo") ?: "",
                            evidenciaUrl = d.getString("evidenciaUrl") ?: "",
                            estado = d.getString("estado") ?: "PENDIENTE"
                        )
                    )
                }
            }
        }

        fs.collection("pensiones").addSnapshotListener { snap, _ ->
            val docs = snap?.documents ?: return@addSnapshotListener
            scope.launch {
                val lista = docs.mapNotNull { d ->
                    val id = d.getString("id") ?: d.id
                    val alumnoId = d.getString("alumnoId") ?: return@mapNotNull null
                    PensionEntity(
                        id = id,
                        alumnoId = alumnoId,
                        periodo = d.getString("periodo") ?: "",
                        monto = d.getDouble("monto") ?: 450.0,
                        vencimiento = d.getString("vencimiento") ?: "",
                        estado = d.getString("estado") ?: "PENDIENTE",
                        nroOperacionBanco = d.getString("nroOperacionBanco")
                    )
                }
                if (lista.isNotEmpty()) db.pensionDao().guardarTodas(lista)
            }
        }
    }

    suspend fun subirMatricula(matricula: MatriculaEntity, nuevoMatriculados: Int, sesion: SesionEntity) {
        runCatching {
            fs.collection("matriculas").document(matricula.id).set(
                hashMapOf(
                    "id" to matricula.id,
                    "alumnoId" to matricula.alumnoId,
                    "cursoId" to matricula.cursoId,
                    "nota" to matricula.nota,
                    "estado" to matricula.estado,
                    "alumnoNombre" to "Mateo Quispe Vargas",
                    "notaC1" to matricula.notaC1,
                    "notaEP" to matricula.notaEP,
                    "notaC2" to matricula.notaC2,
                    "notaEF" to matricula.notaEF
                )
            ).await()
            fs.collection("cursos").document(matricula.cursoId)
                .update("matriculados", nuevoMatriculados).await()
            fs.collection("sesiones").document(sesion.id).set(
                hashMapOf(
                    "id" to sesion.id,
                    "cursoId" to sesion.cursoId,
                    "fecha" to sesion.fecha,
                    "inicio" to sesion.inicio,
                    "fin" to sesion.fin,
                    "latitud" to sesion.latitud,
                    "longitud" to sesion.longitud
                )
            ).await()
        }
    }

    suspend fun subirAsistencia(asistencia: AsistenciaEntity) {
        runCatching {
            fs.collection("asistencias").document(asistencia.uuidOperacion).set(
                hashMapOf(
                    "id" to asistencia.id,
                    "uuidOperacion" to asistencia.uuidOperacion,
                    "sesionId" to asistencia.sesionId,
                    "alumnoId" to asistencia.alumnoId,
                    "estado" to asistencia.estado,
                    "fechaHora" to asistencia.fechaHora,
                    "sincronizado" to true
                )
            ).await()
        }
    }

    suspend fun subirJustificacion(just: JustificacionEntity) {
        runCatching {
            fs.collection("justificaciones").document(just.id).set(
                hashMapOf(
                    "id" to just.id,
                    "asistenciaId" to just.asistenciaId,
                    "motivo" to just.motivo,
                    "evidenciaUrl" to just.evidenciaUrl,
                    "estado" to just.estado
                )
            ).await()
        }
    }

    suspend fun subirPagoPension(pensionId: String, nroOperacionBanco: String?) {
        runCatching {
            fs.collection("pensiones").document(pensionId).update(
                mapOf(
                    "estado" to "PAGADA",
                    "nroOperacionBanco" to nroOperacionBanco
                )
            ).await()
        }
    }
}
