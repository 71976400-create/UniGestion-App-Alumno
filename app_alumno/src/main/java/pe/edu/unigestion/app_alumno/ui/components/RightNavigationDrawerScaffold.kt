package pe.edu.unigestion.app_alumno.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

data class DrawerNavigationItem(
    val route: String,
    val label: String,
    val subtitle: String,
    val icon: ImageVector,
    val category: String
)

/**
 * RightNavigationDrawerScaffold (`EndNavigationDrawer`):
 * Componente reutilizable de navegación lateral derecha con `LayoutDirection.Rtl`,
 * bordes interiores redondeados (`topStart = 24.dp, bottomStart = 24.dp`),
 * cabecera de sesión y categorías funcionales.
 */
@Composable
fun RightNavigationDrawerScaffold(
    currentRoute: String,
    userName: String,
    userRoleLabel: String,
    online: Boolean,
    gesturesEnabled: Boolean = true,
    items: List<DrawerNavigationItem>,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    content: @Composable () -> Unit
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val openEndDrawer: () -> Unit = { scope.launch { drawerState.open() } }

    CompositionLocalProvider(
        LocalOpenEndDrawer provides if (gesturesEnabled) openEndDrawer else null
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = gesturesEnabled,
                drawerContent = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        ModalDrawerSheet(
                            drawerShape = RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp),
                            drawerContainerColor = MaterialTheme.colorScheme.surface,
                            drawerTonalElevation = 4.dp,
                            modifier = Modifier.width(315.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                        border = BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        Brush.linearGradient(
                                                            listOf(
                                                                MaterialTheme.colorScheme.primary,
                                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                                            )
                                                        )
                                                    )
                                                    .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = userName.split(" ").take(2).joinToString("") { it.take(1).uppercase() },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                Text(userRoleLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                                    val dotColor = if (online) Color(0xFF10B981) else Color(0xFFF59E0B)
                                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                                                    Text(
                                                        text = if (online) "Sesión Activa · Online" else "Sesión Activa · Offline",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = dotColor
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    val grouped = items.groupBy { it.category }
                                    grouped.entries.forEachIndexed { idx, (category, catItems) ->
                                        if (idx > 0) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                            )
                                        }
                                        Text(
                                            text = category,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 2.dp)
                                        )
                                        catItems.forEach { item ->
                                            val selected = currentRoute == item.route
                                            NavigationDrawerItem(
                                                selected = selected,
                                                onClick = {
                                                    scope.launch { drawerState.close() }
                                                    onNavigate(item.route)
                                                },
                                                icon = { Icon(item.icon, contentDescription = item.label) },
                                                label = {
                                                    Column {
                                                        Text(
                                                            text = item.label,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                        Text(
                                                            text = item.subtitle,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.padding(vertical = 1.dp)
                                            )
                                        }
                                    }
                                }

                                Column {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(bottom = 12.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            onLogout()
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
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
                },
                content = {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        content()
                    }
                }
            )
        }
    }
}
