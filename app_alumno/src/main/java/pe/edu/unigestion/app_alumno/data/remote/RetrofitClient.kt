package pe.edu.unigestion.app_alumno.data.remote

import pe.edu.unigestion.app_alumno.data.remote.api.ApiService
import pe.edu.unigestion.app_alumno.data.repository.SyncRepository
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

object RetrofitClient {

    /** Apunta al backend Node.js en Render conectado a Neon PostgreSQL. */
    private const val BASE_URL = "https://unigestion-api-node-neon-render.onrender.com/"

    val gson: Gson = GsonBuilder().create()

    private val mockFallback = ServidorMockInterceptor()

    private val clienteOkHttp: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                if (SyncRepository.modoOfflineSimulado) {
                    throw IOException("Modo offline simulado activo")
                }
                val req = chain.request()
                try {
                    chain.proceed(req)
                } catch (_: IOException) {
                    // Si el servidor Node.js/Neon no está levantado localmente, fallback al mock offline-safe
                    mockFallback.intercept(chain)
                }
            })
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .writeTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    val apiService: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(clienteOkHttp)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }

    fun simularFallosDeRed(tasa: Double) {
        ServidorMockInterceptor.tasaFalloRed = tasa
    }
}
