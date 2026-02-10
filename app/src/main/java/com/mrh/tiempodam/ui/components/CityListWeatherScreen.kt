package com.mrh.tiempodam.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mrh.tiempodam.model.WeatherCity
import com.mrh.tiempodam.viewmodel.CityListWeatherViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityListWeatherScreen(
    //SI YA EXISTE, LO RECUPERA, SI NO LO CREA
    viewModel: CityListWeatherViewModel = viewModel(),
    onFABClick: () -> Unit,
    onCardClick: (WeatherCity) -> Unit
) {
    val listaCiudades by viewModel.cityList.collectAsState()
    val searchText by viewModel.searchText.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()


    Scaffold(
        modifier = Modifier.fillMaxSize(),
        // 1. MOVEMOS LA SEARCHBAR AL TOPBAR
        topBar = {
            // Usamos un Box para centrar la barra y darle un poco de margen superior/inferior si no está expandida
            Box(
                modifier = Modifier
                    .fillMaxWidth(), // Margen visual arriba y abajo de la barra
                contentAlignment = Alignment.TopCenter
            ) {
                SearchBar(
                    inputField = {
                        SearchBarDefaults.InputField(
                            query = searchText,
                            onQueryChange = viewModel::onSearchTextChange,
                            onSearch = { viewModel.onToggleSearch() },
                            expanded = isSearching,
                            onExpandedChange = { viewModel.onToggleSearch() },
                            placeholder = { Text("Buscar ciudad...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchText.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.onSearchTextChange("") }) {
                                        Icon(Icons.Default.Close, contentDescription = null)
                                    }
                                }
                            }
                        )
                    },
                    expanded = isSearching,
                    onExpandedChange = { viewModel.onToggleSearch() },
                    // Ajustamos el modificador para que no toque los bordes si no está expandida
                    modifier = Modifier
                        .fillMaxWidth(if (isSearching) 1f else 0.9f) // 90% ancho si no busca, 100% si busca
                ) {
                    // CONTENIDO DENTRO DE LA BARRA AL EXPANDIRSE (Sugerencias)
                    LazyColumn {
                        items(items = listaCiudades) { ciudad ->
                            CityListCard(
                                ciudad = ciudad,
                                onCardClick = {
                                    onCardClick(ciudad)
                                    viewModel.onToggleSearch() // Cerrar búsqueda al navegar,
                                },
                                onDelete = { viewModel.deleteCity(ciudad) }
                            )
                        }
                    }
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onFABClick,
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
            }
        }
    ) { innerPadding ->

        if (isLoading) {
            Column(
                modifier = Modifier
                    .padding(innerPadding) // IMPORTANTE: Respetar el espacio de la topBar
                    .padding(horizontal = 20.dp)
            ) {
                Text(text = "Cargando...")
            }
        } else {

            // 2. EL CUERPO (BODY) AHORA ES MÁS LIMPIO
            // Ya no necesitamos la SearchBar aquí, solo la lista principal

            // Si estamos buscando (active), la SearchBar suele tapar el contenido,
            // pero mostramos esto solo si NO estamos buscando activamente para evitar solapamientos visuales raros
            if (!isSearching) {
                Column(
                    modifier = Modifier
                        .padding(innerPadding) // IMPORTANTE: Respetar el espacio de la topBar
                        .padding(horizontal = 20.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(items = listaCiudades) { ciudad ->
                                CityListCard(
                                    ciudad = ciudad,
                                    isLast = ciudad == listaCiudades.last(),
                                    onCardClick = { onCardClick(ciudad) },
                                    onDelete = { viewModel.deleteCity(ciudad) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CityListCard(ciudad: WeatherCity, isLast: Boolean = false, onCardClick: () -> Unit, onDelete: () -> Unit) {
    // 1. Necesitamos un CoroutineScope para el LaunchedEffect
    val scope = rememberCoroutineScope()

    // 2. Creamos el estado del SwipeToDismissBox
    val dismissState = rememberSwipeToDismissBoxState(
        // En confirmValueChange, solo confirmamos la acción, no la ejecutamos.
        confirmValueChange = { dismissValue ->
            if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
                // Confirmamos que el gesto es válido para borrar.
                // La acción de borrado real la haremos en el LaunchedEffect.
                true
            } else {
                false
            }
        },
        // Positional threshold: el usuario debe deslizar al menos el 50% para que se active
        positionalThreshold = { it * 0.5f }
    )

    // 3. LaunchedEffect para reaccionar al estado final del gesto
    // Se ejecuta cuando `dismissState.currentValue` cambia.
    LaunchedEffect(dismissState.currentValue) {
        // Si el estado actual es el de borrado (EndToStart)...
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart) {
            // ...entonces ejecutamos la acción de borrado.
            onDelete()
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth()
    ) {
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) {
                    onDelete()
                    true
                } else {
                    false
                }
            }
        )
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = false, // Solo deslizar de derecha a izquierda
            backgroundContent = {
                // El fondo que aparece al deslizar
                val color = when (dismissState.dismissDirection) {
                    SwipeToDismissBoxValue.EndToStart -> Color.Red.copy(alpha = 0.8f)
                    else -> Color.Transparent
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(color)
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    // Añadimos un icono para que sea más intuitivo
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Borrar ciudad",
                        tint = Color.White
                    )
                }
            }
        )  {
            Card(
                onClick = onCardClick,
                modifier = Modifier.fillMaxSize(),
                colors = CardDefaults.cardColors(
                    containerColor = Color.Transparent
                ),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Text(text = ciudad.cityName)
                    Text(text = ciudad.temperature.toString())
                }

            }
        }
    }
    if (!isLast)
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )
}

