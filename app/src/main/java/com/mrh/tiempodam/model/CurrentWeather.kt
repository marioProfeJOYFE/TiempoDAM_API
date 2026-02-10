package com.mrh.tiempodam.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CurrentWeather(
    val temperature: Double,
    @SerialName("weathercode")
    val weatherCode: Int
)