package pe.edu.unigestion.app_alumno.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import pe.edu.unigestion.app_alumno.data.repository.SyncRepository
import pe.edu.unigestion.app_alumno.ui.components.LocalOpenEndDrawer
import pe.edu.unigestion.app_alumno.ui.screens.*
import pe.edu.unigestion.app_alumno.viewmodel.AuthViewModel

private data class DrawerDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val category: String
)

@Composable
fun AlumnoNav() {
    val navController = rememberNavController()
    val authVm: AuthViewModel = viewModel()
    val estadoAuth by authVm.estado.collectAsState()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Rutas.SPLASH
    val drawerEnabled = currentRoute != Rutas.SPLASH && currentRoute != Rutas.LOGIN

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val destinations = remember {
        listOf(
            DrawerDestination(Rutas.INICIO, "Inicio · Resumen Académico", Icons.Outlined.Home, "ACADÉMICO"),
            DrawerDestination(Rutas.CURSOS, "Catálogo y Matrícula", Icons.Outlined.MenuBook, "ACADÉMICO"),
            DrawerDestination(Rutas.ASISTENCIA, "Control de Asistencia y QR", Icons.Outlined.QrCodeScanner, "ACADÉMICO"),
            DrawerDestination(Rutas.CALIFICACIONES, "Mis Calificaciones (0–20)", Icons.Outlined.Grade, "ACADÉMICO"),
            DrawerDestination(Rutas.PENSIONES, "Pensiones · Banco Andino", Icons.Outlined.AccountBalanceWallet, "FINANZAS Y CUENTA"),
            DrawerDestination(Rutas.PERFIL, "Perfil y Cola Offline", Icons.Outlined.PersonOutline, "FINANZAS Y CUENTA")
        )
    }

    val openDrawerCallback: () -> Unit = {
        if (drawerEnabled) {
            scope.launch { drawerState.open() }
        }
    }

    val navContent: @Composable () -> Unit = {
        CompositionLocalProvider(LocalOpenEndDrawer provides openDrawerCallback) {
            NavHost(navController = navController, startDestination = Rutas.SPLASH) {
                composable(Rutas.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(Rutas.LOGIN) {
                                popUpTo(Rutas.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Rutas.LOGIN) {
                    LoginScreen(
                        onEntrar = {
                            navController.navigate(Rutas.INICIO) {
                                popUpTo(Rutas.LOGIN) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Rutas.INICIO) {
                    InicioScreen(
                        onAbrir = { route ->
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        },
                        onSalir = {
                            authVm.cerrarSesion()
                            navController.navigate(Rutas.LOGIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Rutas.CURSOS) { CursosScreen(onVolver = { navController.popBackStack() }) }
                composable(Rutas.ASISTENCIA) { AsistenciaScreen(onVolver = { navController.popBackStack() }) }
                composable(Rutas.PENSIONES) { PensionesScreen(onVolver = { navController.popBackStack() }) }
                composable(Rutas.CALIFICACIONES) { CalificacionesScreen(onVolver = { navController.popBackStack() }) }
                composable(Rutas.PERFIL) { PerfilScreen(onVolver = { navController.popBackStack() }) }
            }
        }
    }

    if (!drawerEnabled) {
        navContent()
    } else {
        // NAVEGACIÓN LATERAL DERECHA (END NAVIGATION DRAWER) via LayoutDirection.Rtl
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = true,
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ModalDrawerSheet(
                            drawerShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.width(305.dp)
                        ) {
                            val nombre = estadoAuth.usuario?.nombre ?: "Valeria Ramírez"
                            val correo = estadoAuth.usuario?.correo ?: "alumno@uni.pe"
                            val online = !SyncRepository.modoOfflineSimulado
                            val dotColor = if (online) Color(0xFF10B981) else Color(0xFFF59E0B)

                            // Cabecera compacta minimalista
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 22.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                                            .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = nombre.take(2).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = nombre,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = correo,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = "ROL: ALUMNO",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Surface(
                                        color = dotColor.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (online) "● Sesión Online" else "○ Sesión Offline",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dotColor,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            // Destinos agrupados por categorías lógicas
                            val grouped = destinations.groupBy { it.category }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                grouped.entries.forEachIndexed { idx, (categoria, items) ->
                                    if (idx > 0) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                        )
                                    }
                                    Text(
                                        text = categoria,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                    items.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationDrawerItem(
                                            label = {
                                                Text(
                                                    text = dest.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                )
                                            },
                                            icon = {
                                                Icon(
                                                    imageVector = dest.icon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            selected = selected,
                                            onClick = {
                                                scope.launch { drawerState.close() }
                                                if (currentRoute != dest.route) {
                                                    navController.navigate(dest.route) {
                                                        launchSingleTop = true
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            colors = NavigationDrawerItemDefaults.colors(
                                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                                selectedTextColor = MaterialTheme.colorScheme.primary
                                            )
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                            // Botón de cierre de sesión al fondo del drawer
                            Box(modifier = Modifier.padding(16.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch { drawerState.close() }
                                        authVm.cerrarSesion()
                                        navController.navigate(Rutas.LOGIN) {
                                            popUpTo(0) { inclusive = true }
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cerrar Sesión", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    navContent()
                }
            }
        }
    }
}
