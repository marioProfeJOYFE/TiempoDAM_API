package com.mrh.tiempodam.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrh.tiempodam.data.WeatherApiClient // Asegúrate de importar tu ApiClient
import com.mrh.tiempodam.model.WeatherCity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CityListWeatherViewModel : ViewModel() {

    // 1. Lista de ciudades con sus coordenadas. Puedes añadir más.
    // En su lugar, empezamos con una lista de nombres.
    private val initialCities = listOf("Madrid", "Barcelona", "Alicante", "Sevilla", "Valencia")

    private val _cityList = MutableStateFlow<List<WeatherCity>>(emptyList())

    // 3. Estado del texto de búsqueda
    private val _searchText = MutableStateFlow("")
    val searchText = _searchText.asStateFlow()

    // 4. Estado de si la barra está activa o no (expandida)
    private val _isSearching = MutableStateFlow(false)
    val isSearching = _isSearching.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()


    // 5. Lógica REACTIVA: Combina la lista (ahora actualizada desde la API) con el texto de búsqueda.
    // Esta parte sigue funcionando igual que antes.
    val cityList = _searchText.combine(_cityList) { text, cities ->
        if (text.isBlank()) {
            cities
        } else {
            cities.filter { city ->
                // Filtramos por nombre (ignorando mayúsculas/minúsculas)
                city.cityName.contains(text, ignoreCase = true)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _cityList.value // El valor inicial será una lista vacía
    )


    // Constructor: Se ejecuta cuando se crea el ViewModel
    init {
        // Al iniciarse, lanzamos la carga de datos del clima
        fetchWeatherForInitialCities()
    }

    // --- Lógica de Red ---

    // Cambiamos el nombre para más claridad
    private fun fetchWeatherForInitialCities() {
        viewModelScope.launch {
            // Usamos la nueva función `addCity` para cargar las ciudades iniciales
            initialCities.forEach { cityName ->
                addCity(cityName) // Esto ahora llama a la API
            }
            // Una vez cargadas, desactivamos el indicador de carga
            _isLoading.value = false
        }
    }

    // --- Métodos para que la UI actualice el estado ---

    fun onSearchTextChange(text: String) {
        _searchText.value = text
    }



    fun onToggleSearch() {
        _isSearching.value = !_isSearching.value
        if (!_isSearching.value) {
            onSearchTextChange("") // Limpiar texto al cerrar
        }
    }

    /**
     * Función pública y asíncrona para añadir una nueva ciudad.
     * Busca las coordenadas, luego el clima y finalmente la añade a la lista.
     * Es una 'suspend fun' porque realiza operaciones de red.
     */
    suspend fun addCity(cityName: String) {
        // Es buena práctica ejecutar la red en el hilo de IO
        withContext(Dispatchers.IO) {
            try {
                // 1. Obtener coordenadas de la ciudad
                val geoResponse = WeatherApiClient.service.searchCity(cityName)
                val cityInfo = geoResponse.results?.firstOrNull()

                if (cityInfo != null) {
                    // 2. Si tenemos coordenadas, obtener el clima
                    val weatherResponse = WeatherApiClient.service.getWeatherData(
                        lat = cityInfo.latitude,
                        lon = cityInfo.longitude
                    )

                    // 3. Crear el objeto WeatherCity y añadirlo a la lista
                    val newCity = WeatherCity(
                        cityName = cityInfo.name, // Usamos el nombre devuelto por la API (puede ser más preciso)
                        temperature = weatherResponse.currentWeather.temperature
                    )

                    // Actualizamos el StateFlow de forma segura
                    _cityList.value += newCity

                } else {
                    // Manejar el caso en que la ciudad no se encuentra
                    println("Ciudad no encontrada: $cityName")
                    // Aquí podrías emitir un evento a la UI para mostrar un Toast o Snackbar
                }

            } catch (e: Exception) {
                println("Error al añadir la ciudad $cityName: ${e.message}")
            }
        }
    }

    fun deleteCity(city: WeatherCity) {
        val currentList = _cityList.value.toMutableList()
        currentList.remove(city)
        _cityList.value = currentList
    }
}
