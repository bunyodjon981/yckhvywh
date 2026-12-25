package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.model.ControlMode
import com.example.ui.MainViewModel
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PermissionsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.MyApplicationTheme

private object Routes {
    const val HOME = "home"
    const val PERMISSIONS = "permissions/{mode}"
    const val GUIDE = "guide/{mode}"
    const val SETTINGS = "settings"

    fun permissions(mode: ControlMode) = "permissions/${mode.id}"
    fun guide(mode: ControlMode) = "guide/${mode.id}"
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val vm: MainViewModel = viewModel()
                val navController = rememberNavController()
                val telemetry by vm.telemetry.collectAsState()
                val permissions by vm.permissions.collectAsState()
                val settings by vm.settings.collectAsState()

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            telemetry = telemetry,
                            permissions = permissions,
                            onSelectMode = { mode ->
                                vm.refreshPermissions(this@MainActivity)
                                navController.navigate(Routes.permissions(mode))
                            },
                            onStopActive = { vm.stopTracking(this@MainActivity) },
                            onCalibrate = { vm.calibrateCenter(this@MainActivity) },
                            onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                            onOpenPermissions = {
                                vm.refreshPermissions(this@MainActivity)
                                navController.navigate(Routes.permissions(telemetry.activeMode))
                            },
                        )
                    }

                    composable(
                        route = Routes.PERMISSIONS,
                        arguments = listOf(navArgument("mode") { type = NavType.StringType }),
                    ) { entry ->
                        val mode = ControlMode.fromId(entry.arguments?.getString("mode"))
                        PermissionsScreen(
                            mode = mode,
                            permissions = permissions,
                            onRefreshPermissions = { vm.refreshPermissions(this@MainActivity) },
                            onBack = { navController.popBackStack() },
                            onNext = {
                                navController.navigate(Routes.guide(mode))
                            },
                        )
                    }

                    composable(
                        route = Routes.GUIDE,
                        arguments = listOf(navArgument("mode") { type = NavType.StringType }),
                    ) { entry ->
                        val mode = ControlMode.fromId(entry.arguments?.getString("mode"))
                        GuideScreen(
                            mode = mode,
                            permissions = permissions,
                            settings = settings,
                            onUpdateSettings = vm::updateSettings,
                            onBack = { navController.popBackStack() },
                            onGoToPermissions = {
                                navController.popBackStack(Routes.permissions(mode), inclusive = false)
                            },
                            onReadyLaunch = {
                                val started = vm.startTracking(this@MainActivity, mode)
                                if (started && settings.autoMinimizeOnReady) {
                                    // Automatically exit/minimize app to Home screen with 4x6 preview active!
                                    val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                                        addCategory(Intent.CATEGORY_HOME)
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                                    }
                                    startActivity(homeIntent)
                                    moveTaskToBack(true)
                                }
                                started
                            },
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            settings = settings,
                            onUpdateSettings = vm::updateSettings,
                            onResetDefaults = vm::resetSettings,
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}
