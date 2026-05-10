package com.example.secureme.presentation.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Phone : Screen("phone")
    object Otp : Screen("otp/{verificationId}") {
        fun createRoute(verificationId: String) = "otp/$verificationId"
    }
    object Register : Screen("register")
    object CreatePin : Screen("create_pin")
    object ConfirmPin : Screen("confirm_pin/{pin}") {
        fun createRoute(pin: String) = "confirm_pin/$pin"
    }
    object Fingerprint : Screen("fingerprint?isEnrollment={isEnrollment}") {
        fun createRoute(isEnrollment: Boolean) = "fingerprint?isEnrollment=$isEnrollment"
    }
    object PinEntry : Screen("pin_entry")
    object Dashboard : Screen("dashboard")
    object Profile : Screen("profile")
}
