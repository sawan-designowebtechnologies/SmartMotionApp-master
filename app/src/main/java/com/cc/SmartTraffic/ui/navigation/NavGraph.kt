package com.cc.SmartTraffic.ui.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.cc.SmartTraffic.data.model.LocationCoordinates
import com.cc.SmartTraffic.data.model.VehicleType
import com.cc.SmartTraffic.ui.screens.DashboardScreen
import com.cc.SmartTraffic.ui.screens.LoginScreen
import com.cc.SmartTraffic.ui.screens.MapScreen
import com.cc.SmartTraffic.ui.screens.RegistrationScreen
import com.cc.SmartTraffic.ui.screens.RoleSelectionScreen
import com.cc.SmartTraffic.ui.screens.SplashScreen
import com.cc.SmartTraffic.ui.screens.VehicleTrackingScreen
import com.cc.SmartTraffic.ui.viewmodel.AuthViewModel
import com.cc.SmartTraffic.ui.viewmodel.VehicleViewModel

/**
 * Navigation routes
 */
sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object RoleSelection : Screen("role_selection")
    object Registration : Screen("registration")
    object Map : Screen("map")
    object VehicleTracking :
        Screen("vehicle_tracking/{vehicleId}/{vehicleType}/{startLat}/{startLon}/{destLat}/{destLon}") {
        fun createRoute(
            vehicleId: String,
            vehicleType: String,
            startLat: Double,
            startLon: Double,
            destLat: Double,
            destLon: Double
        ) = "vehicle_tracking/$vehicleId/$vehicleType/$startLat/$startLon/$destLat/$destLon"
    }
    object Login : Screen("login")
    object Dashboard : Screen("dashboard")
    object VehicleDetail : Screen("vehicle_detail/{vehicleId}") {
        fun createRoute(vehicleId: String) = "vehicle_detail/$vehicleId"
    }
}

/**
 * Navigation graph
 */
@Composable
fun NavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Splash.route
) {
    val authViewModel: AuthViewModel = hiltViewModel()
    val vehicleViewModel: VehicleViewModel = hiltViewModel()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToRoleSelection = {
                    navController.navigate(Screen.RoleSelection.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.RoleSelection.route) {
            RoleSelectionScreen(
                onEmergencyDriverSelected = {
                    navController.navigate(Screen.Registration.route)
                },
                onTrafficOfficialSelected = {
                    navController.navigate(Screen.Login.route)
                }
            )
        }

        composable(Screen.Registration.route) {
            RegistrationScreen(
                viewModel = vehicleViewModel,
                onNavigateToMap = {
                    navController.navigate(Screen.Map.route)
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Map.route) {
            MapScreen(
                viewModel = vehicleViewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onRouteSaved = { vehicleId, vehicleType, startLocation, destination ->
                    val route = Screen.VehicleTracking.createRoute(
                        vehicleId = vehicleId,
                        vehicleType = vehicleType.name,
                        startLat = startLocation.latitude,
                        startLon = startLocation.longitude,
                        destLat = destination.latitude,
                        destLon = destination.longitude
                    )
                    navController.navigate(route) {
                        popUpTo(Screen.RoleSelection.route) { inclusive = false }
                    }
                }
            )
        }

        composable(
            route = Screen.VehicleTracking.route,
            arguments = listOf(
                navArgument("vehicleId") { type = NavType.StringType },
                navArgument("vehicleType") { type = NavType.StringType },
                navArgument("startLat") { type = NavType.StringType },
                navArgument("startLon") { type = NavType.StringType },
                navArgument("destLat") { type = NavType.StringType },
                navArgument("destLon") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val vehicleId = backStackEntry.arguments?.getString("vehicleId") ?: ""
            val vehicleTypeStr = backStackEntry.arguments?.getString("vehicleType") ?: "AMBULANCE"
            val vehicleType = VehicleType.valueOf(vehicleTypeStr)
            val startLat = backStackEntry.arguments?.getString("startLat")?.toDoubleOrNull() ?: 0.0
            val startLon = backStackEntry.arguments?.getString("startLon")?.toDoubleOrNull() ?: 0.0
            val destLat = backStackEntry.arguments?.getString("destLat")?.toDoubleOrNull() ?: 0.0
            val destLon = backStackEntry.arguments?.getString("destLon")?.toDoubleOrNull() ?: 0.0

            VehicleTrackingScreen(
                vehicleId = vehicleId,
                vehicleType = vehicleType,
                startLocation = LocationCoordinates(startLat, startLon),
                destination = LocationCoordinates(destLat, destLon),
                onNavigateToHome = {
                    navController.navigate(Screen.RoleSelection.route) {
                        popUpTo(Screen.RoleSelection.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) {
            LoginScreen(
                viewModel = authViewModel,
                onLoginSuccess = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                vehicleViewModel = vehicleViewModel,
                authViewModel = authViewModel,
                onLogout = {
                    navController.navigate(Screen.RoleSelection.route) {
                        popUpTo(Screen.Dashboard.route) { inclusive = true }
                    }
                }
            )
        }
    }
}
