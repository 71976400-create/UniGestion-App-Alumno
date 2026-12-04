package pe.edu.unigestion.app_alumno.ui.navigation

sealed class ScreenRoute(val route: String, val title: String) {
    data object Splash : ScreenRoute(Rutas.SPLASH, "Splash")
    data object Login : ScreenRoute(Rutas.LOGIN, "Iniciar Sesión")
    data object Dashboard : ScreenRoute(Rutas.INICIO, "Inicio y Resumen Académico")
    data object Cursos : ScreenRoute(Rutas.CURSOS, "Catálogo y Matrícula")
    data object Asistencia : ScreenRoute(Rutas.ASISTENCIA, "Control de Asistencia")
    data object Pensiones : ScreenRoute(Rutas.PENSIONES, "Pensiones y Pagos")
    data object Calificaciones : ScreenRoute(Rutas.CALIFICACIONES, "Avance y Calificaciones")
    data object Perfil : ScreenRoute(Rutas.PERFIL, "Perfil y Cola Offline")
}

object Rutas {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val INICIO = "inicio"
    const val CURSOS = "cursos"
    const val ASISTENCIA = "asistencia"
    const val PENSIONES = "pensiones"
    const val CALIFICACIONES = "calificaciones"
    const val PERFIL = "perfil"
}
