package com.mrh.tiempodam.data

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.mrh.tiempodam.model.WeatherApiResponse
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType
import retrofit2.Retrofit
import retrofit2.http.GET
import retrofit2.http.Query
// 1. Interfaz del servicio
@Serializable
data class GeocodingApiResponse(
    val results: List<GeocodingResult>? = null // La lista puede ser nula si no hay resultados
)

@Serializable
data class GeocodingResult(
    val name: String,
    val latitude: Double,
    val longitude: Double
)


// --- INTERFAZ ACTUALIZADA ---
interface WeatherApiService {
    // Endpoint para el clima (ya lo tenías)
    @GET("v1/forecast?current_weather=true")
    suspend fun getWeatherData(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double
    ): WeatherApiResponse

    // --- NUEVO ENDPOINT PARA GEOCODIFICACIÓN ---
    // Usamos una URL diferente, por lo que la especificamos completa
    @GET("https://geocoding-api.open-meteo.com/v1/search")
    suspend fun searchCity(
        @Query("name") cityName: String,
        @Query("count") count: Int = 1 // Solo queremos el resultado más relevante
    ): GeocodingApiResponse
}

// 2. Objeto para crear una instancia de Retrofit
object WeatherApiClient {
    private const val BASE_URL = "https://api.open-meteo.com/"

    // Ignoramos claves desconocidas en el JSON para evitar errores
    private val json = Json { ignoreUnknownKeys = true }

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(json.asConverterFactory(contentType = MediaType.get("application/json")))
        .build()

    val service: WeatherApiService by lazy {
        retrofit.create(WeatherApiService::class.java)
    }
}