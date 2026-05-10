package com.example.secureme.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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
                    navController.navigate(Screen.Phone.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                },
                onNavigateToCreatePin = {
                    navController.navigate(Screen.CreatePin.route) {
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

        composable(Screen.Phone.route) {
            PhoneScreen(
                onNavigateToOtp = { verificationId ->
                    navController.navigate(Screen.Otp.createRoute(verificationId))
                }
            )
        }

        composable(
            route = Screen.Otp.route,
            arguments = listOf(navArgument("verificationId") { type = NavType.StringType })
        ) { backStackEntry ->
            val verificationId = backStackEntry.arguments?.getString("verificationId") ?: ""
            OtpScreen(
                verificationId = verificationId,
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        popUpTo(Screen.Phone.route) { inclusive = true }
                    }
                },
                onNavigateToPinEntry = {
                    navController.navigate(Screen.PinEntry.route) {
                        popUpTo(Screen.Phone.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onNavigateToCreatePin = {
                    navController.navigate(Screen.CreatePin.route)
                }
            )
        }

        composable(Screen.CreatePin.route) {
            CreatePinScreen(
                onNavigateToConfirmPin = { pin ->
                    navController.navigate(Screen.ConfirmPin.createRoute(pin))
                }
            )
        }

        composable(
            route = Screen.ConfirmPin.route,
            arguments = listOf(navArgument("pin") { type = NavType.StringType })
        ) { backStackEntry ->
            val pin = backStackEntry.arguments?.getString("pin") ?: ""
            ConfirmPinScreen(
                originalPin = pin,
                onNavigateToFingerprint = {
                    navController.navigate(Screen.Fingerprint.createRoute(isEnrollment = true))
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
                }
            )
        }

        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onLogout = {
                    navController.navigate(Screen.Phone.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Profile.route) {
            ProfileScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
