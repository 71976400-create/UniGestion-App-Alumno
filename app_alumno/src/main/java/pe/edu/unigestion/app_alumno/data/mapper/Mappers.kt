package pe.edu.unigestion.app_alumno.data.mapper

import pe.edu.unigestion.app_alumno.data.local.entities.AsistenciaEntity
import pe.edu.unigestion.app_alumno.data.local.entities.CursoEntity
import pe.edu.unigestion.app_alumno.data.local.entities.JustificacionEntity
import pe.edu.unigestion.app_alumno.data.local.entities.MatriculaEntity
import pe.edu.unigestion.app_alumno.data.local.entities.PensionEntity
import pe.edu.unigestion.app_alumno.data.local.entities.SesionEntity
import pe.edu.unigestion.app_alumno.data.local.entities.UsuarioEntity
import pe.edu.unigestion.app_alumno.data.remote.dto.AsistenciaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.CursoDto
import pe.edu.unigestion.app_alumno.data.remote.dto.JustificacionDto
import pe.edu.unigestion.app_alumno.data.remote.dto.MatriculaDto
import pe.edu.unigestion.app_alumno.data.remote.dto.PensionDto
import pe.edu.unigestion.app_alumno.data.remote.dto.SesionDto
import pe.edu.unigestion.app_alumno.model.Asistencia
import pe.edu.unigestion.app_alumno.model.Curso
import pe.edu.unigestion.app_alumno.model.EstadoAsistencia
import pe.edu.unigestion.app_alumno.model.EstadoJustificacion
import pe.edu.unigestion.app_alumno.model.EstadoMatricula
import pe.edu.unigestion.app_alumno.model.EstadoPension
import pe.edu.unigestion.app_alumno.model.Justificacion
import pe.edu.unigestion.app_alumno.model.Matricula
import pe.edu.unigestion.app_alumno.model.ModalidadCurso
import pe.edu.unigestion.app_alumno.model.Pension
import pe.edu.unigestion.app_alumno.model.RolUsuario
import pe.edu.unigestion.app_alumno.model.Sesion
import pe.edu.unigestion.app_alumno.model.Usuario

// ---------------------------------------------------------------------------
// DTO (remoto) -> Entity (Room)
// ---------------------------------------------------------------------------

fun CursoDto.aEntity() = CursoEntity(
    id = id,
    nombre = nombre,
    facultad = facultad,
    ciclo = ciclo,
    modalidad = modalidad,
    cupoMaximo = cupoMaximo,
    matriculados = matriculados,
    docente = docente,
    aula = aula,
    horario = horario,
    creditos = creditos
)

fun MatriculaDto.aEntity() = MatriculaEntity(
    id = id,
    alumnoId = alumnoId,
    cursoId = cursoId,
    nota = nota,
    estado = estado,
    notaC1 = notaC1,
    notaEP = notaEP,
    notaC2 = notaC2,
    notaEF = notaEF
)

fun SesionDto.aEntity() = SesionEntity(id, cursoId, fecha, inicio, fin, latitud, longitud)

fun AsistenciaDto.aEntity() = AsistenciaEntity(id, uuidOperacion, sesionId, alumnoId, estado, fechaHora, sincronizado)

fun JustificacionDto.aEntity() = JustificacionEntity(id, asistenciaId, motivo, evidenciaUrl, estado)

fun PensionDto.aEntity() = PensionEntity(id, alumnoId, periodo, monto, vencimiento, estado, nroOperacionBanco)

// ---------------------------------------------------------------------------
// Entity (Room) -> Dominio
// ---------------------------------------------------------------------------

fun UsuarioEntity.aDominio() = Usuario(
    id = id,
    nombre = nombre,
    correo = correo,
    rol = RolUsuario.desde(rol) ?: RolUsuario.ALUMNO
)

fun CursoEntity.aDominio() = Curso(
    id = id,
    nombre = nombre,
    facultad = facultad,
    ciclo = ciclo,
    modalidad = ModalidadCurso.desde(modalidad),
    cupoMaximo = cupoMaximo,
    matriculados = matriculados,
    docente = docente,
    aula = aula,
    horario = horario,
    creditos = creditos
)

fun MatriculaEntity.aDominio() = Matricula(
    id = id,
    alumnoId = alumnoId,
    cursoId = cursoId,
    nota = nota,
    estado = EstadoMatricula.desde(estado),
    notaC1 = notaC1,
    notaEP = notaEP,
    notaC2 = notaC2,
    notaEF = notaEF
)

fun SesionEntity.aDominio() = Sesion(
    id = id,
    cursoId = cursoId,
    fecha = fecha,
    inicio = inicio,
    fin = fin,
    latitud = latitud,
    longitud = longitud
)

fun AsistenciaEntity.aDominio() = Asistencia(
    id = id,
    uuidOperacion = uuidOperacion,
    sesionId = sesionId,
    alumnoId = alumnoId,
    estado = EstadoAsistencia.desde(estado),
    fechaHora = fechaHora,
    sincronizado = sincronizado
)

fun JustificacionEntity.aDominio() = Justificacion(
    id = id,
    asistenciaId = asistenciaId,
    motivo = motivo,
    evidenciaUrl = evidenciaUrl,
    estado = EstadoJustificacion.desde(estado)
)

fun PensionEntity.aDominio() = Pension(
    id = id,
    alumnoId = alumnoId,
    periodo = periodo,
    monto = monto,
    vencimiento = vencimiento,
    estado = EstadoPension.desde(estado),
    nroOperacionBanco = nroOperacionBanco
)
