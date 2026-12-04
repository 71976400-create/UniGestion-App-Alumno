package pe.edu.unigestion.app_alumno

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import pe.edu.unigestion.app_alumno.ui.navigation.AlumnoNav
import pe.edu.unigestion.app_alumno.ui.theme.AlumnoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AlumnoTheme {
                AlumnoNav()
            }
        }
    }
}
