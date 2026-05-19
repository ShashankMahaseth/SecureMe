package com.example.secureme.presentation.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Phone : Screen("phone?resetType={resetType}") {
        fun createRoute(resetType: String = "") = "phone?resetType=$resetType"
    }
    object Otp : Screen("otp/{verificationId}?resetType={resetType}") {
        fun createRoute(verificationId: String, resetType: String = "") = "otp/$verificationId?resetType=$resetType"
    }
    object Register : Screen("register")
    object CreatePin : Screen("create_pin?pinType={pinType}") {
        fun createRoute(pinType: String = "auth_pin") = "create_pin?pinType=$pinType"
    }
    object ConfirmPin : Screen("confirm_pin/{pin}?pinType={pinType}") {
        fun createRoute(pin: String, pinType: String = "auth_pin") = "confirm_pin/$pin?pinType=$pinType"
    }
    object Fingerprint : Screen("fingerprint?isEnrollment={isEnrollment}") {
        fun createRoute(isEnrollment: Boolean) = "fingerprint?isEnrollment=$isEnrollment"
    }
    object PinEntry : Screen("pin_entry")
    object Dashboard : Screen("dashboard")
    object Profile : Screen("profile")
    object AppLock : Screen("app_lock")
}
