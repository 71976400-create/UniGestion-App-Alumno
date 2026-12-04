package pe.edu.unigestion.app_alumno.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class EstadoConexion {
    CONECTADO,
    SIN_CONEXION
}

/**
 * Observa la conectividad real del dispositivo y la expone como [Flow] reactivo.
 * La UI lo consume para el [ConnectivityBanner] y los repositorios para decidir
 * entre operación directa (online) o cola offline (offline-first).
 */
class ConnectivityObserver(context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    /** Estado instantáneo (polling único). */
    fun estadoActual(): EstadoConexion {
        val red = connectivityManager.activeNetwork ?: return EstadoConexion.SIN_CONEXION
        val capacidades = connectivityManager.getNetworkCapabilities(red) ?: return EstadoConexion.SIN_CONEXION
        return if (capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            EstadoConexion.CONECTADO
        } else {
            EstadoConexion.SIN_CONEXION
        }
    }

    /** Flujo reactivo ante cambios de red (gana/pierde conectividad). */
    val estado: Flow<EstadoConexion> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(EstadoConexion.CONECTADO)
            }

            override fun onLost(network: Network) {
                trySend(estadoActual())
            }

            override fun onUnavailable() {
                trySend(EstadoConexion.SIN_CONEXION)
            }
        }

        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()

        connectivityManager.registerNetworkCallback(request, callback)
        trySend(estadoActual())

        awaitClose { connectivityManager.unregisterNetworkCallback(callback) }
    }
}
