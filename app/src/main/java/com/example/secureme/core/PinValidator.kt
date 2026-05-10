package com.example.secureme.core

object PinValidator {
    fun isWeak(pin: String): Boolean {
        if (pin.length < 4) return true
        
        // Check for sequential digits (e.g., 1234, 4321)
        val sequential = "01234567890123456789"
        val reversedSequential = sequential.reversed()
        if (sequential.contains(pin) || reversedSequential.contains(pin)) return true
        
        // Check for repeated digits (e.g., 1111)
        if (pin.all { it == pin[0] }) return true
        
        return false
    }
}
