package pe.edu.unigestion.app_alumno.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.edu.unigestion.app_alumno.ui.components.CountdownTimerQR
import pe.edu.unigestion.app_alumno.ui.components.PensionCreditCard
import pe.edu.unigestion.app_alumno.ui.components.ShimmerLoadingList
import pe.edu.unigestion.app_alumno.ui.components.UniTopAppBar
import pe.edu.unigestion.app_alumno.ui.components.UniversityCard
import pe.edu.unigestion.app_alumno.viewmodel.AcademicoViewModel

/**
 * Vista 4 (App Alumno): Pensiones y Pagos (Banco Andino).
 * Tarjetas de cuotas pendientes/pagadas con código de recaudación y modal QR conciliable con Banco Andino.
 */
@Composable
fun PensionesScreen(onVolver: () -> Unit) {
    val vm: AcademicoViewModel = viewModel()
    val pensiones by vm.pensiones.collectAsState()
    val estadoPago by vm.estadoPago.collectAsState()

    // Modal limpio de Pasarela QR hacia Banco Andino
    estadoPago.pensionSeleccionada?.let { sel ->
        AlertDialog(
            onDismissRequest = { vm.cerrarPago() },
            title = {
                Text("Cobro QR · Núcleo Banco Andino", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Periodo ${sel.periodo} · Monto: S/ ${String.format("%.2f", sel.monto)}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Privacidad RN-05: Banco Andino recibe únicamente el código de recaudación (2026-104512) y el importe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CountdownTimerQR(
                        contenidoQr = "BANCO_ANDINO|REC-${sel.id}|${sel.monto}",
                        segundosRestantes = 30,
                        subtitulo = "Código de recaudación: 2026-104512"
                    )
                    estadoPago.resultado?.let { res ->
                        Text(res.mensaje, style = MaterialTheme.typography.bodySmall, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
                    }
                    estadoPago.error?.let { err ->
                        Text(err, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { vm.confirmarPago() },
                    enabled = !estadoPago.procesando,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        if (estadoPago.procesando) "Confirmando..." else "Confirmar Pago en Banco Andino",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.cerrarPago() }) {
                    Text("Cerrar")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            UniTopAppBar(
                title = "Pensiones · Banco Andino",
                subtitle = "Código de recaudación: 2026-104512 · Conciliación en línea",
                onBack = onVolver,
                onSyncNow = { vm.forzarSincronizacionManual() }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                UniversityCard {
                    Text(
                        text = "Estado de Cuenta Estudiantil",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Una cuota pasa a estado PAGADA únicamente tras la confirmación del núcleo financiero de Banco Andino (RN-04 / RN-05).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (pensiones.isEmpty()) {
                item { ShimmerLoadingList(itemsCount = 3) }
            } else {
                items(pensiones, key = { it.id }) { p ->
                    PensionCreditCard(
                        periodo = p.periodo,
                        monto = p.monto,
                        vencimiento = p.vencimiento,
                        estado = p.estado.valor,
                        codigoRecaudacion = "2026-104512",
                        nroOperacionBanco = p.nroOperacionBanco,
                        onPagarClick = { vm.abrirPago(p) }
                    )
                }
            }
        }
    }
}
