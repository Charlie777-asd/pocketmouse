package com.example.pocketmouse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.pocketmouse.consolestudio.data.model.ConsoleConfig
import com.example.pocketmouse.consolestudio.ui.ConsoleBuilderScreen
import com.example.pocketmouse.consolestudio.ui.ConsolePlayScreen
import com.example.pocketmouse.consolestudio.ui.ConsoleStudioHomeScreen
import com.example.pocketmouse.consolestudio.ui.CreateConsoleScreen
import com.example.pocketmouse.ui.screens.AirMouseScreen
import com.example.pocketmouse.ui.screens.ConsoleScreen
import com.example.pocketmouse.ui.screens.HomeScreen
import com.example.pocketmouse.ui.screens.TouchpadScreen
import com.example.pocketmouse.ui.theme.PocketMouseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.example.pocketmouse.network.NetworkClient.initialize(applicationContext)
        setContent {
            PocketMouseTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    PocketMouseAppNavigation()
                }
            }
        }
    }
}

private val slideSpec = tween<IntOffset>(durationMillis = 280)
private val fadeSpec  = tween<Float>(durationMillis = 200)

@Composable
fun PocketMouseAppNavigation() {
    val navController = rememberNavController()

    // Shared ConsoleConfig passed from CreateConsoleScreen to ConsoleBuilderScreen
    // without serialization (in-memory only for new consoles)
    val pendingConfig = remember { androidx.compose.runtime.mutableStateOf<ConsoleConfig?>(null) }

    NavHost(
        navController    = navController,
        startDestination = "home",
        enterTransition  = {
            slideInHorizontally(animationSpec = slideSpec) { it } + fadeIn(animationSpec = fadeSpec)
        },
        exitTransition   = {
            slideOutHorizontally(animationSpec = slideSpec) { -it } + fadeOut(animationSpec = fadeSpec)
        },
        popEnterTransition  = {
            slideInHorizontally(animationSpec = slideSpec) { -it } + fadeIn(animationSpec = fadeSpec)
        },
        popExitTransition   = {
            slideOutHorizontally(animationSpec = slideSpec) { it } + fadeOut(animationSpec = fadeSpec)
        }
    ) {
        // ── Existing Screens (unchanged) ──────────────────────────────────────

        composable("home") {
            HomeScreen(
                onNavigateToTouchpad        = { navController.navigate("touchpad") },
                onNavigateToAirMouse        = { navController.navigate("air_mouse") },
                onNavigateToConsole         = { navController.navigate("console/0") },
                onNavigateToVirtualConsole  = { navController.navigate("console_studio") }
            )
        }

        composable("touchpad") {
            TouchpadScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToConsole = { startTab ->
                    navController.navigate("console/$startTab") {
                        popUpTo("touchpad") { saveState = true }
                    }
                }
            )
        }

        composable("air_mouse") {
            AirMouseScreen(
                onNavigateBack = { navController.popBackStack() },
                onNavigateToConsole = { startTab ->
                    navController.navigate("console/$startTab") {
                        popUpTo("air_mouse") { saveState = true }
                    }
                }
            )
        }

        composable("console/{startTab}") { backStackEntry ->
            val startTab = backStackEntry.arguments?.getString("startTab")?.toIntOrNull() ?: 0
            ConsoleScreen(
                startTab       = startTab,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Console Studio Routes ─────────────────────────────────────────────

        composable("console_studio") {
            ConsoleStudioHomeScreen(
                onNavigateBack  = { navController.popBackStack() },
                onCreateConsole = { navController.navigate("console_studio/create") },
                onEditConsole   = { id ->
                    pendingConfig.value = null
                    navController.navigate("console_studio/builder/$id")
                },
                onPlayConsole   = { id -> navController.navigate("console_studio/play/$id") }
            )
        }

        composable("console_studio/create") {
            CreateConsoleScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenBuilder  = { config ->
                    pendingConfig.value = config
                    navController.navigate("console_studio/builder/new")
                }
            )
        }

        composable(
            route = "console_studio/builder/{consoleId}",
            arguments = listOf(navArgument("consoleId") { type = NavType.StringType })
        ) { backStackEntry ->
            val consoleId = backStackEntry.arguments?.getString("consoleId")
            val isNew = consoleId == "new"
            ConsoleBuilderScreen(
                consoleId     = if (isNew) null else consoleId,
                initialConfig = if (isNew) pendingConfig.value else null,
                onNavigateBack = { navController.popBackStack() },
                onPlay = { id ->
                    navController.navigate("console_studio/play/$id") {
                        popUpTo("console_studio/builder/$consoleId") { inclusive = false }
                    }
                }
            )
        }

        composable(
            route = "console_studio/play/{consoleId}",
            arguments = listOf(navArgument("consoleId") { type = NavType.StringType })
        ) { backStackEntry ->
            val consoleId = backStackEntry.arguments?.getString("consoleId") ?: ""
            ConsolePlayScreen(
                consoleId      = consoleId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
