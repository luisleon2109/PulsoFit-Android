package com.pulsofit.app

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pulsofit.app.data.Ajustes
import com.pulsofit.app.ui.home.HomeScreen
import com.pulsofit.app.ui.library.LibraryScreen
import com.pulsofit.app.ui.plans.EditorScreen
import com.pulsofit.app.ui.plans.PlansScreen
import com.pulsofit.app.ui.player.PlayerScreen
import com.pulsofit.app.ui.progress.ProgressScreen
import com.pulsofit.app.ui.settings.SettingsScreen
import com.pulsofit.app.ui.theme.PulsoFitTheme
import kotlinx.coroutines.flow.Flow

private data class Destino(val ruta: String, val titulo: String, val icono: ImageVector)

private val DESTINOS = listOf(
    Destino("inicio", "Inicio", Icons.Filled.Home),
    Destino("planes", "Planes", Icons.Filled.FitnessCenter),
    Destino("biblioteca", "Ejercicios", Icons.Filled.GridView),
    Destino("progreso", "Progreso", Icons.AutoMirrored.Filled.ShowChart),
    Destino("ajustes", "Ajustes", Icons.Filled.Settings)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val ajustes: Flow<Ajustes> = (application as PulsoFitApp).repo.prefs.ajustes
        setContent {
            val a by ajustes.collectAsStateWithLifecycle(initialValue = Ajustes())
            val oscuro = a.temaOscuro
            enableEdgeToEdge(
                statusBarStyle = if (oscuro) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                navigationBarStyle = if (oscuro) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
            )
            PulsoFitTheme(oscuro) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    PulsoFitNav()
                }
            }
        }
    }
}

@Composable
private fun PulsoFitNav() {
    val nav = rememberNavController()
    val entrada by nav.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route
    val mostrarBarra = DESTINOS.any { it.ruta == rutaActual }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (mostrarBarra) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                    DESTINOS.forEach { d ->
                        NavigationBarItem(
                            selected = rutaActual == d.ruta,
                            onClick = {
                                nav.navigate(d.ruta) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(d.icono, contentDescription = d.titulo) },
                            label = { Text(d.titulo) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }
    ) { pad ->
        Box(Modifier.padding(pad).fillMaxSize()) {
            NavHost(navController = nav, startDestination = "inicio") {
                composable("inicio") {
                    HomeScreen(onComenzar = { id -> nav.navigate("player/$id") })
                }
                composable("biblioteca") {
                    LibraryScreen(onIniciar = { ej -> nav.navigate("player/0?ej=$ej") })
                }
                composable("planes") {
                    PlansScreen(
                        onComenzar = { id -> nav.navigate("player/$id") },
                        onEditar = { id -> nav.navigate("editor/$id") },
                        onCrear = { nav.navigate("editor/0") }
                    )
                }
                composable("progreso") { ProgressScreen() }
                composable("ajustes") { SettingsScreen() }
                composable(
                    "player/{id}?ej={ej}",
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType },
                        navArgument("ej") { type = NavType.StringType; defaultValue = "" }
                    )
                ) { e ->
                    PlayerScreen(
                        rutinaId = e.arguments?.getLong("id") ?: 0L,
                        ejercicioId = e.arguments?.getString("ej").orEmpty(),
                        onSalir = { nav.popBackStack() }
                    )
                }
                composable(
                    "editor/{id}",
                    arguments = listOf(navArgument("id") { type = NavType.LongType })
                ) { e ->
                    EditorScreen(
                        rutinaId = e.arguments?.getLong("id") ?: 0L,
                        onVolver = { nav.popBackStack() }
                    )
                }
            }
        }
    }
}
