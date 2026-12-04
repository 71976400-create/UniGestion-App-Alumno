package pe.edu.unigestion.app_alumno.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pe.edu.unigestion.app_alumno.ui.components.LogoUniGestionAlumno
import pe.edu.unigestion.app_alumno.ui.components.UniversityCard
import pe.edu.unigestion.app_alumno.viewmodel.AuthViewModel

@Composable
fun LoginScreen(onEntrar: () -> Unit) {
    val authVm: AuthViewModel = viewModel()
    val estado by authVm.estado.collectAsState()

    var modoRegistro by rememberSaveable { mutableStateOf(false) }
    var nombre by rememberSaveable { mutableStateOf("Breitner Ortiz Gil") }
    var correo by rememberSaveable { mutableStateOf("alumno@uni.pe") }
    var clave by rememberSaveable { mutableStateOf("alumno123") }
    var mostrarClave by rememberSaveable { mutableStateOf(false) }

    val correoValido = correo.contains("@") && correo.endsWith(".pe")
    val claveValida = clave.length >= 6
    val nombreValido = !modoRegistro || nombre.trim().length >= 3

    LaunchedEffect(estado.usuario) {
        if (estado.usuario != null) {
            onEntrar()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0A0F1D),
                        Color(0xFF191233),
                        Color(0xFF0A0F1D)
                    )
                )
            )
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        UniversityCard(accentColor = MaterialTheme.colorScheme.primary) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    LogoUniGestionAlumno(size = 42.dp)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "UniGestión · Estudiante",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Campus Tech · QR 30s + Geofence + Banco Andino",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Selector Iniciar Sesión / Registrar Usuario (RFA02 - Room)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val tabModifier = Modifier.weight(1f)
                    Surface(
                        color = if (!modoRegistro) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        onClick = { modoRegistro = false; authVm.consumirError() },
                        modifier = tabModifier
                    ) {
                        Text(
                            text = "Iniciar Sesión",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (!modoRegistro) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    Surface(
                        color = if (modoRegistro) MaterialTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                        onClick = { modoRegistro = true; authVm.consumirError() },
                        modifier = tabModifier
                    ) {
                        Text(
                            text = "Crear Cuenta",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (modoRegistro) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }

                if (!modoRegistro) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        AssistChip(
                            onClick = {
                                correo = "alumno@uni.pe"
                                clave = "alumno123"
                                authVm.consumirError()
                            },
                            label = { Text("Alumno Habilitado", maxLines = 1) }
                        )
                        AssistChip(
                            onClick = {
                                correo = "docente@uni.pe"
                                clave = "docente123"
                                authVm.consumirError()
                            },
                            label = { Text("Probar rechazo de Rol", maxLines = 1) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedVisibility(visible = modoRegistro) {
                    Column {
                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it; authVm.consumirError() },
                            label = { Text("Nombre completo del estudiante") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                OutlinedTextField(
                    value = correo,
                    onValueChange = { correo = it; authVm.consumirError() },
                    label = { Text("Correo institucional (@uni.pe)") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                    isError = correo.isNotEmpty() && !correoValido,
                    supportingText = {
                        if (correo.isNotEmpty() && !correoValido) {
                            Text("Usa tu correo institucional terminado en .pe")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = clave,
                    onValueChange = { clave = it; authVm.consumirError() },
                    label = { Text("Contraseña") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { mostrarClave = !mostrarClave }) {
                            Icon(
                                imageVector = if (mostrarClave) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Alternar visibilidad"
                            )
                        }
                    },
                    visualTransformation = if (mostrarClave) VisualTransformation.None else PasswordVisualTransformation(),
                    isError = clave.isNotEmpty() && !claveValida,
                    supportingText = {
                        if (clave.isNotEmpty() && !claveValida) {
                            Text("Mínimo 6 caracteres")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                AnimatedVisibility(
                    visible = estado.error != null,
                    enter = fadeIn() + expandVertically()
                ) {
                    estado.error?.let { err ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                        ) {
                            Text(
                                text = err,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (modoRegistro) {
                            authVm.registrar(nombre, correo, clave)
                        } else {
                            authVm.login(correo, clave)
                        }
                    },
                    enabled = !estado.cargando && correoValido && claveValida && nombreValido,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                ) {
                    if (estado.cargando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Procesando en Room...")
                    } else {
                        Text(
                            if (modoRegistro) "Registrar Estudiante en Room" else "Ingresar al Campus Digital",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
