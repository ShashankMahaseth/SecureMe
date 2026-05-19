package com.example.secureme.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.secureme.presentation.applock.AppLockScreen
import com.example.secureme.presentation.auth.OtpScreen
import com.example.secureme.presentation.auth.PhoneScreen
import com.example.secureme.presentation.auth.RegisterScreen
import com.example.secureme.presentation.biometric.FingerprintScreen
import com.example.secureme.presentation.dashboard.DashboardScreen
import com.example.secureme.presentation.pin.ConfirmPinScreen
import com.example.secureme.presentation.pin.CreatePinScreen
import com.example.secureme.presentation.pin.PinEntryScreen
import com.example.secureme.presentation.splash.SplashScreen
import com.example.secureme.presentation.profile.ProfileScreen

@Composable
fun NavGraph(
    navController: NavHostController = rememberNavController(),
    startDestination: String = Screen.Splash.route
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateToPhone = {
                    navController.navigate(Screen.Phone.createRoute()) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToCreatePin = {
                    navController.navigate(Screen.CreatePin.createRoute("auth_pin")) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToPinEntry = {
                    navController.navigate(Screen.PinEntry.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(
            route = Screen.Phone.route,
            arguments = listOf(
                navArgument("resetType") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val resetType = backStackEntry.arguments?.getString("resetType") ?: ""
            PhoneScreen(
                resetType = resetType,
                onNavigateToOtp = { verificationId ->
                    navController.navigate(Screen.Otp.createRoute(verificationId, resetType))
                }
            )
        }

        composable(
            route = Screen.Otp.route,
            arguments = listOf(
                navArgument("verificationId") { type = NavType.StringType },
                navArgument("resetType") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = ""
                }
            )
        ) { backStackEntry ->
            val verificationId = backStackEntry.arguments?.getString("verificationId") ?: ""
            val resetType = backStackEntry.arguments?.getString("resetType") ?: ""
            OtpScreen(
                verificationId = verificationId,
                resetType = resetType,
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        popUpTo(Screen.Phone.route) { inclusive = true }
                    }
                },
                onNavigateToPinEntry = {
                    navController.navigate(Screen.PinEntry.route) {
                        popUpTo(Screen.Phone.route) { inclusive = true }
                    }
                },
                onNavigateToCreatePin = { pinType ->
                    navController.navigate(Screen.CreatePin.createRoute(pinType)) {
                        popUpTo(Screen.Phone.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToCreatePin = {
                    navController.navigate(Screen.CreatePin.createRoute("auth_pin"))
                }
            )
        }

        composable(
            route = Screen.CreatePin.route,
            arguments = listOf(
                navArgument("pinType") {
                    type = NavType.StringType
                    defaultValue = "auth_pin"
                }
            )
        ) { backStackEntry ->
            val pinType = backStackEntry.arguments?.getString("pinType") ?: "auth_pin"
            CreatePinScreen(
                onNavigateToConfirmPin = { pin ->
                    navController.navigate(Screen.ConfirmPin.createRoute(pin, pinType))
                }
            )
        }

        composable(
            route = Screen.ConfirmPin.route,
            arguments = listOf(
                navArgument("pin") { type = NavType.StringType },
                navArgument("pinType") {
                    type = NavType.StringType
                    defaultValue = "auth_pin"
                }
            )
        ) { backStackEntry ->
            val pin = backStackEntry.arguments?.getString("pin") ?: ""
            val pinType = backStackEntry.arguments?.getString("pinType") ?: "auth_pin"
            ConfirmPinScreen(
                originalPin = pin,
                onNavigateToFingerprint = {
                    navController.navigate(Screen.Fingerprint.createRoute(isEnrollment = true))
                },
                onNavigateToAppLock = {
                    navController.navigate(Screen.AppLock.route) {
                        popUpTo(Screen.Dashboard.route)
                    }
                }
            )
        }

        composable(
            route = Screen.Fingerprint.route,
            arguments = listOf(
                navArgument("isEnrollment") { 
                    type = NavType.BoolType
                    defaultValue = false 
                }
            )
        ) { backStackEntry ->
            val isEnrollment = backStackEntry.arguments?.getBoolean("isEnrollment") ?: false
            FingerprintScreen(
                isEnrollment = isEnrollment,
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.PinEntry.route) {
            PinEntryScreen(
                onNavigateToFingerprint = {
                    navController.navigate(Screen.Fingerprint.createRoute(isEnrollment = false))
                },
                onNavigateToDashboard = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNavigateToResetPin = {
                    navController.navigate(Screen.Phone.createRoute("auth_pin"))
                }
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToChangePin = {
                    navController.navigate(Screen.Phone.createRoute("auth_pin"))
                },
                onNavigateToAppLock = {
                    navController.navigate(Screen.AppLock.route)
                }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onLogout = {
                    navController.navigate(Screen.Phone.createRoute()) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.AppLock.route) {
            AppLockScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToSetup = {
                    navController.navigate(Screen.CreatePin.createRoute("app_lock_pin"))
                },
                onNavigateToResetPin = {
                    navController.navigate(Screen.Phone.createRoute("app_lock_pin"))
                }
            )
        }
    }
}
