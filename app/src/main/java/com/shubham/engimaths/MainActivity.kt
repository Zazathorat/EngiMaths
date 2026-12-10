package com.shubham.engimaths

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shubham.engimaths.data.Routes
import com.shubham.engimaths.ui.EngiTheme
import com.shubham.engimaths.ui.screens.ComingSoonScreen
import com.shubham.engimaths.ui.screens.HomeScreen
import com.shubham.engimaths.ui.screens.ModuleScreen
import com.shubham.engimaths.ui.screens.PlotterScreen
import com.shubham.engimaths.ui.screens.ProblemScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { EngiTheme { App() } }
    }
}

@Composable
fun App() {
    val nav = rememberNavController()
    val back: () -> Unit = { nav.popBackStack() }
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) { HomeScreen(onOpen = { nav.navigate(it) }) }
        composable(Routes.PLOTTER) { PlotterScreen(back) }
        composable(Routes.MODULE + "/{id}") { e ->
            ModuleScreen(e.arguments?.getString("id") ?: "", back) { pid -> nav.navigate("${Routes.PROBLEM}/$pid") }
        }
        composable(Routes.PROBLEM + "/{id}") { e -> ProblemScreen(e.arguments?.getString("id") ?: "", back) }
        composable(Routes.COMING_SOON + "/{name}") { e ->
            ComingSoonScreen(e.arguments?.getString("name") ?: "Module", back)
        }
    }
}
