package pe.edu.unigestion.app_alumno

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pe.edu.unigestion.app_alumno.model.EstadoMatricula
import pe.edu.unigestion.app_alumno.model.Matricula
import pe.edu.unigestion.app_alumno.model.NivelInasistencia
import pe.edu.unigestion.app_alumno.model.ResumenInasistencia
import pe.edu.unigestion.app_alumno.model.TokenQr

class ReglasNegocioTest {

    @Test
    fun `semaforo inasistencia clasifica verde ambar y rojo correctamente`() {
        val verde = ResumenInasistencia(sesionesDictadas = 20, faltas = 1, faltasJustificadasAprobadas = 0)
        assertEquals(NivelInasistencia.VERDE, verde.nivel)
        assertFalse(verde.desaprobadoPorInasistencia)

        val ambar = ResumenInasistencia(sesionesDictadas = 20, faltas = 3, faltasJustificadasAprobadas = 0)
        assertEquals(15.0, ambar.porcentaje, 0.01)
        assertEquals(NivelInasistencia.AMBAR, ambar.nivel)
        assertEquals(1, ambar.faltasRestantesAntesDelLimite)

        val rojo = ResumenInasistencia(sesionesDictadas = 20, faltas = 5, faltasJustificadasAprobadas = 0)
        assertEquals(25.0, rojo.porcentaje, 0.01)
        assertEquals(NivelInasistencia.ROJO, rojo.nivel)
        assertTrue(rojo.desaprobadoPorInasistencia)
    }

    @Test
    fun `justificacion aprobada descuenta falta del porcentaje`() {
        val resumen = ResumenInasistencia(sesionesDictadas = 10, faltas = 3, faltasJustificadasAprobadas = 2)
        assertEquals(1, resumen.faltasEfectivas)
        assertEquals(10.0, resumen.porcentaje, 0.01)
        assertFalse(resumen.desaprobadoPorInasistencia)
    }

    @Test
    fun `token qr vence despues de 30 segundos`() {
        val ahora = System.currentTimeMillis()
        val vigente = TokenQr("s_qr_c1", ahora - 10_000L, "abc123")
        val vencido = TokenQr("s_qr_c1", ahora - 45_000L, "abc123")
        assertTrue(vigente.vigente(ahora))
        assertFalse(vencido.vigente(ahora))
    }

    @Test
    fun `promedio ponderado oficial C1 EP C2 EF`() {
        val mat = Matricula(
            id = "m1",
            alumnoId = "u1",
            cursoId = "c1",
            nota = null,
            estado = EstadoMatricula.MATRICULADO,
            notaC1 = 16.0,
            notaEP = 17.0,
            notaC2 = 16.0,
            notaEF = 17.0
        )
        assertEquals(16.6, mat.promedioPonderado ?: 0.0, 0.01)
    }
}
