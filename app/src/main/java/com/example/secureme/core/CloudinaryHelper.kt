package com.example.secureme.core

import android.content.Context
import android.net.Uri
import android.util.Log
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object CloudinaryHelper {
    private const val TAG = "CloudinaryHelper"

    suspend fun uploadProfileImage(context: Context, uri: Uri): Result<String> {
        return suspendCancellableCoroutine { continuation ->
            try {
                // Ensure MediaManager is initialized. SecureMeApp should have initialized it.
                // We attempt to get the instance.
                val mediaManager = try {
                    MediaManager.get()
                } catch (e: IllegalStateException) {
                    // Fallback configuration if not initialized (though it should be)
                    val config = mapOf(
                        "cloud_name" to "dvjkuux6l",
                        "api_key" to "741479492118566",
                        "api_secret" to "TcyK28tr24bP_lTKXdwdIn0yG-Q"
                    )
                    MediaManager.init(context.applicationContext, config)
                    MediaManager.get()
                }

                mediaManager.upload(uri)
                    .option("folder", "home/profile")
                    .option("resource_type", "image")
                    .callback(object : UploadCallback {
                        override fun onStart(requestId: String) {
                            Log.d(TAG, "Profile photo upload started: $requestId")
                        }

                        override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                            Log.d(TAG, "Profile photo upload progress: $bytes / $totalBytes")
                        }

                        override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                            val secureUrl = resultData["secure_url"] as? String
                                ?: resultData["url"] as? String
                            Log.d(TAG, "Profile photo upload success: $secureUrl")
                            if (secureUrl != null) {
                                if (continuation.isActive) {
                                    continuation.resume(Result.success(secureUrl))
                                }
                            } else {
                                if (continuation.isActive) {
                                    continuation.resume(Result.failure(Exception("Cloudinary upload succeeded but secureUrl was null")))
                                }
                            }
                        }

                        override fun onError(requestId: String, error: ErrorInfo) {
                            Log.e(TAG, "Profile photo upload error $requestId: ${error.description}")
                            if (continuation.isActive) {
                                continuation.resume(Result.failure(Exception("Cloudinary upload failed: ${error.description}")))
                            }
                        }

                        override fun onReschedule(requestId: String, error: ErrorInfo) {
                            Log.d(TAG, "Profile photo upload rescheduled $requestId: ${error.description}")
                        }
                    })
                    .dispatch(context)
            } catch (e: Exception) {
                Log.e(TAG, "Exception during Cloudinary profile upload: ${e.message}", e)
                if (continuation.isActive) {
                    continuation.resume(Result.failure(e))
                }
            }
        }
    }
}
