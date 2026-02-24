# Guía paso a paso para que entiendas perfectamente cómo integrar **Retrofit2** con **Jetpack Compose** y **Kotlinx Serialization**.

### Paso 1: Configurar Permisos y Dependencias

Antes de escribir código, nuestra aplicación necesita permiso para acceder a Internet y las herramientas (librerías) adecuadas.

1. **Permiso de Internet:**
Abre tu archivo `app/src/main/AndroidManifest.xml`. Justo antes de abrir la etiqueta `<application>`, debes añadir el siguiente permiso para que tu app tenga autorización para conectarse a la red:
```xml
<uses-permission android:name="android.permission.INTERNET" />

```


2. **Plugins de Gradle:**
Vamos a usar *Kotlinx Serialization* para convertir los JSON de Internet a objetos de Kotlin. En el archivo `app/build.gradle.kts`, añade el plugin de serialización en el bloque de plugins:
```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    kotlin("plugin.serialization") 
}

```


*(Asegúrate de que en el archivo `build.gradle.kts` raíz del proyecto también lo tienes referenciado).*
3. **Añadir librerías:**
En ese mismo archivo `app/build.gradle.kts`, dirígete al bloque de `dependencies` y añade Retrofit y los convertidores:
```kotlin
// Retrofit para realizar las peticiones
implementation("com.squareup.retrofit2:retrofit:2.11.0")
// Convertidor para transformar JSON en objetos usando Kotlinx
implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:1.0.0")
// Kotlinx Serialization base
implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.6.3")

```



### Paso 2: Crear los Modelos de Datos (Data Classes)

Cuando haces una petición a una API (como Open-Meteo en tu proyecto), te devuelve texto en formato JSON. Necesitamos "moldes" en Kotlin para guardar esos datos. Aquí usamos la anotación `@Serializable`.

Revisa el archivo `WeatherApiResponse.kt`. Así es como se crea un modelo:

```kotlin
@Serializable
data class WeatherApiResponse(
    val latitude: Double,
    val longitude: Double,
    @SerialName("current_weather")
    val currentWeather: CurrentWeather
)

```

* **Tip para novatos:** Fíjate en `@SerialName("current_weather")`. Se utiliza cuando la variable en la API tiene un nombre feo o con guiones bajos (`current_weather`), pero tú quieres usar la convención de Kotlin en tu código (`currentWeather`).

### Paso 3: Definir las rutas en una Interfaz

Retrofit necesita saber a qué direcciones web vamos a hacer las peticiones. Esto se define en una interfaz de Kotlin (mira `WeatherApi.kt`):

```kotlin
interface WeatherApiService {
    @GET("v1/forecast?current_weather=true")
    suspend fun getWeatherData(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double
    ): WeatherApiResponse
}

```

* **`@GET`**: Indica la ruta final de la API.
* **`@Query`**: Sustituye dinámicamente variables en la URL (ej. `?latitude=...&longitude=...`).
* **`suspend fun`**: **Importantísimo**. Las peticiones de red toman tiempo. Si no fueran `suspend`, congelarían la pantalla de tu teléfono mientras esperan la respuesta.

### Paso 4: Construir el Cliente de Retrofit

Para no crear una nueva conexión a cada rato, construimos el cliente de Retrofit una sola vez usando un `object` (un Singleton en Kotlin). En el mismo `WeatherApi.kt`:

```kotlin
object WeatherApiClient {
    private const val BASE_URL = "https://api.open-meteo.com/"

    // Configuramos el JSON para que ignore datos de la API que no necesitamos
    private val json = Json { ignoreUnknownKeys = true }

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .addConverterFactory(json.asConverterFactory(MediaType.get("application/json")))
        .build()

    // Variable "lazy" que solo se inicializará cuando la necesitemos por primera vez
    val service: WeatherApiService by lazy {
        retrofit.create(WeatherApiService::class.java)
    }
}

```

### Paso 5: Llamar a la API desde el ViewModel

En Jetpack Compose, la interfaz gráfica no debería pedir datos a Internet directamente. Para eso está el `ViewModel` (`CityListWeatherViewModel.kt`).

Debemos usar Corrutinas para movernos a un hilo de fondo (`Dispatchers.IO`) que está optimizado para operaciones de red:

```kotlin
suspend fun addCity(cityName: String) {
    // Nos movemos al hilo de Red (Input/Output)
    withContext(Dispatchers.IO) {
        try {
            // Llamamos al servicio que configuramos en el Paso 4
            val geoResponse = WeatherApiClient.service.searchCity(cityName)
            
            // ... Aquí dentro actualizarías tus listas de ciudades con el resultado
            
        } catch (e: Exception) {
            println("Ocurrió un error: ${e.message}")
        }
    }
}

```

### Paso 6: Conectar con la UI en Jetpack Compose

Por último, para llamar a esa función del ViewModel cuando el usuario toca un botón, vamos a nuestro archivo de UI Compose (como se ve en `AddCityScreen.kt`).

Dado que el botón no es asíncrono pero nuestra función `addCity` es `suspend`, necesitamos crear un "Scope de corrutina":

```kotlin
val scope = rememberCoroutineScope() // Creamos el scope

Button(
    onClick = {
        // Lanzamos la corrutina al hacer click
        scope.launch {
            isLoading = true
            viewModel.addCity(inputCity) // Llamada a internet
            isLoading = false
            onBackClick() // Navegamos atrás tras acabar
        }
    }
) {
    Text("Añadir ciudad")
}

```
