package com.mrh.tiempodam

import android.annotation.SuppressLint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mrh.tiempodam.ui.components.AddCityScreen
import com.mrh.tiempodam.ui.components.CityListWeatherScreen
import com.mrh.tiempodam.ui.components.ClimaDetailScreen
import com.mrh.tiempodam.ui.components.ConverterScreen
import com.mrh.tiempodam.viewmodel.CityListWeatherViewModel
import kotlinx.serialization.Serializable

@Serializable
object ConversorTemperaturaDestination

@Serializable
object ListadoCiudadesClimaDestination

@Serializable
object AddCityDestination

@Serializable
data class ClimaDetailDestination(
    val ciudad: String,
    val temperatura: Double
)

data class NavRoute(
    val label: String,
    val icon: ImageVector?,
    val routeObject: Any
)


@SuppressLint("RestrictedApi")
@Composable
fun AppNavigation(viewModel: CityListWeatherViewModel = viewModel()) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = navBackStackEntry?.destination?.route

    val routes = listOf(
        NavRoute("Conversor", Icons.Filled.Build, ConversorTemperaturaDestination),
        NavRoute("Ciudades", Icons.Filled.Search, ListadoCiudadesClimaDestination)
    )

    val showBottomBar = routes.any { navRoute ->
        // navRoute.route::class obtiene la KClass del objeto (ej: ConversorTemperaturaDestination::class)
        currentDestination?.hasRoute(navRoute.routeObject::class) == true
    }


    Scaffold(
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it },
                exit = slideOutVertically { it }
            ) {
                NavigationBar{
                    routes.forEach { navRoute ->
                        NavigationBarItem(
                            selected = currentDestination?.hasRoute(navRoute.routeObject::class) == true,
                            onClick = { navController.navigate(navRoute.routeObject) },
                            icon = {
                                if (navRoute.icon != null) {
                                    Icon(navRoute.icon, contentDescription = navRoute.label)
                                }
                            },
                            label = {
                                Text(text = navRoute.label)
                            }
                        )
                    }
                }
            }
        }
    ) {innerPadding ->
        NavHost(
            startDestination = ListadoCiudadesClimaDestination,
            navController = navController,
            modifier = Modifier.padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            composable<ConversorTemperaturaDestination> {
                ConverterScreen(
                    onButtonClick = {
                        navController.navigate(ListadoCiudadesClimaDestination)
                    }
                )
            }
            composable<ListadoCiudadesClimaDestination> {
                CityListWeatherScreen(onFABClick = {
                    navController.navigate(AddCityDestination)
                }, onCardClick = { ciudadSeleccionada ->
                    navController.navigate(
                        ClimaDetailDestination(
                            ciudad = ciudadSeleccionada.cityName,
                            temperatura = ciudadSeleccionada.temperature
                        )
                    )
                }, viewModel = viewModel)
            }
            composable<ClimaDetailDestination> {
                ClimaDetailScreen(
                    onBackClick = { navController.popBackStack() }
                )
            }
            composable<AddCityDestination> {
                AddCityScreen(
                    onBackClick = { navController.popBackStack() }, viewModel = viewModel
                )
            }
        }
    }
}