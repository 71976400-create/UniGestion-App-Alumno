package pe.edu.unigestion.app_alumno.model

/**
 * Roles disponibles en UniGestión Perú.
 * Cada módulo (`:alumno`, `:docente`, `:apoderado`) valida el rol correspondiente en su AuthRepository.
 */
enum class RolUsuario(val valor: String) {
    ALUMNO("alumno"),
    DOCENTE("docente"),
    ADMINISTRATIVO("administrativo"),
    APODERADO("apoderado");

    companion object {
        fun desde(valor: String): RolUsuario? = entries.firstOrNull { it.valor == valor }
    }
}
