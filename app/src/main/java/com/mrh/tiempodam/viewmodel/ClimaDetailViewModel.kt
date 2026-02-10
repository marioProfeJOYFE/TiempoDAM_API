package com.mrh.tiempodam.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.navigation.toRoute
import com.mrh.tiempodam.ClimaDetailDestination
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class ClimaDetailViewModel(
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    // 1. Recogemos los argumentos de forma segura usando toRoute
    private val routeArgs = savedStateHandle.toRoute<ClimaDetailDestination>()

    // 2. Exponemos el estado (puedes usar los datos recibidos para inicializar el estado)
    private val _cityName = MutableStateFlow(routeArgs.ciudad)
    val cityName = _cityName.asStateFlow()

    private val _temperature = MutableStateFlow(routeArgs.temperatura)
    val temperature = _temperature.asStateFlow()

    // Aquí podrías añadir lógica adicional, como llamar a una API usando el nombre de la ciudad

}