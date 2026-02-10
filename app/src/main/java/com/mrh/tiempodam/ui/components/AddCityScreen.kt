package com.mrh.tiempodam.ui.components

import androidx.activity.result.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MediumTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrh.tiempodam.model.WeatherCity
import com.mrh.tiempodam.viewmodel.CityListWeatherViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCityScreen(
    onBackClick: () -> Unit,
    viewModel: CityListWeatherViewModel = viewModel(),
){
    val listaCiudades by viewModel.cityList.collectAsState()

    var isLoading by remember { mutableStateOf(false) } // Estado para mostrar un indicador de carga
    val scope = rememberCoroutineScope() //

    var inputCity by remember { mutableStateOf("") }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            MediumTopAppBar(
                title = { Text("Añadir ciudad") },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            TextField(
                value = inputCity,
                onValueChange = { inputCity = it},
                label = {
                    Text("Nombre de la ciudad")
                }
            )
            Button(
                onClick = {
                    if (inputCity.isNotBlank() && !isLoading) {
                        // Lanzamos una corrutina para llamar a la función suspendida
                        scope.launch {
                            isLoading = true
                            viewModel.addCity(inputCity)
                            isLoading = false
                            onBackClick() // Volvemos atrás después de que todo termine
                        }
                    }
                },
                enabled = !isLoading // Deshabilitar mientras carga
            ) {
                if (isLoading) {
                    // Opcional: Mostrar un indicador de carga
                    // CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("Añadiendo...")
                } else {
                    Text("Añadir ciudad")
                }
            }
        }
    }

}