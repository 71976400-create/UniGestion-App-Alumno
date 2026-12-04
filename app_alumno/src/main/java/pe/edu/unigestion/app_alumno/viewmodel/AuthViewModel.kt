package pe.edu.unigestion.app_alumno.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import pe.edu.unigestion.app_alumno.data.repository.AuthRepository
import pe.edu.unigestion.app_alumno.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val cargando: Boolean = false,
    val error: String? = null,
    val usuario: Usuario? = null
)

class AuthViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = AuthRepository.getInstance(app)

    private val _estado = MutableStateFlow(AuthUiState())
    val estado: StateFlow<AuthUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            repo.asegurarSemillaLocal()
            _estado.value = _estado.value.copy(usuario = repo.usuarioActivo())
        }
    }

    fun login(correo: String, clave: String) {
        if (correo.isBlank() || clave.isBlank()) {
            _estado.value = _estado.value.copy(error = "Ingresa correo y contraseña")
            return
        }
        viewModelScope.launch {
            _estado.value = _estado.value.copy(cargando = true, error = null)
            val resultado = repo.login(correo, clave)
            _estado.value = resultado.fold(
                onSuccess = { usuario -> _estado.value.copy(cargando = false, error = null, usuario = usuario) },
                onFailure = { error -> _estado.value.copy(cargando = false, error = error.message) }
            )
        }
    }

    fun registrar(nombre: String, correo: String, clave: String) {
        viewModelScope.launch {
            _estado.value = _estado.value.copy(cargando = true, error = null)
            val resultado = repo.registrarAlumno(nombre, correo, clave)
            _estado.value = resultado.fold(
                onSuccess = { usuario -> _estado.value.copy(cargando = false, error = null, usuario = usuario) },
                onFailure = { error -> _estado.value.copy(cargando = false, error = error.message) }
            )
        }
    }

    fun cerrarSesion() {
        repo.cerrarSesion()
        _estado.value = AuthUiState()
    }

    fun consumirError() {
        _estado.value = _estado.value.copy(error = null)
    }
}
