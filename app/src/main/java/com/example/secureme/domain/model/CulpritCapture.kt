package com.example.secureme.domain.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Represents a single culprit capture event stored in Firestore under:
 * users/{userId}/Culprits/{autoId}
 */
data class CulpritCapture(
    val imageUrl: String = "",
    val type: String = "WRONG_PIN_ATTEMPT",
    val status: String = "UNREAD",
    val deviceInfo: String = android.os.Build.MODEL,
    @ServerTimestamp
    val capturedAt: Date? = null
)
