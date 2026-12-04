package pe.edu.unigestion.app_alumno.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.edu.unigestion.app_alumno.ui.components.ItemCard
import pe.edu.unigestion.app_alumno.ui.components.UniTopAppBar
import pe.edu.unigestion.app_alumno.viewmodel.AcademicoViewModel
import pe.edu.unigestion.app_alumno.viewmodel.AuthViewModel

@Composable
fun PerfilScreen(onVolver: () -> Unit) {
    val authVm: AuthViewModel = viewModel()
    val acadVm: AcademicoViewModel = viewModel()
    val estadoAuth by authVm.estado.collectAsState()
    val pendientes by acadVm.pendientesSync.collectAsState()

    Scaffold(
        topBar = {
            UniTopAppBar(
                title = "Perfil del Estudiante & Sync",
                subtitle = "Persistencia en tabla `usuarios` y `operaciones_pendientes`",
                onBack = onVolver,
                onSyncNow = { acadVm.forzarSincronizacionManual() }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ItemCard(
                titulo = estadoAuth.usuario?.nombre ?: "Valeria Ramírez",
                subtitulo = "Correo: ${estadoAuth.usuario?.correo ?: "alumno@uni.pe"}\n" +
                    "Rol validado: ${estadoAuth.usuario?.rol?.valor ?: "alumno"}\n" +
                    "Código de Recaudación Banco Andino: 2026104512",
                etiqueta = "ACTIVO"
            )

            ItemCard(
                titulo = "Cola Offline-First (WorkManager + Room)",
                subtitulo = "Operaciones encoladas con UUID idempotente pendientes de confirmación: $pendientes",
                etiqueta = "$pendientes pendientes"
            ) {
                Button(
                    onClick = { acadVm.forzarSincronizacionManual() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Forzar Sincronización Manual (WorkManager)")
                }
            }
        }
    }
}
