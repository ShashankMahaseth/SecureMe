package com.example.secureme.worker

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.ListenableWorker.Result
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.example.secureme.domain.model.CulpritCapture
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import java.io.File
import kotlin.coroutines.resume

class UploadWorker(
    context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    companion object {
        private const val TAG = "UploadWorker"
        private const val COLLECTION_USERS = "users"
        private const val COLLECTION_CULPRITS = "Culprits"
    }

    override suspend fun doWork(): Result {
        val filePath = inputData.getString("file_path") ?: run {
            Log.e(TAG, "No file path provided — aborting.")
            return Result.failure()
        }
        val userId = inputData.getString("user_id") ?: "unknown"
        val file = File(filePath)

        if (!file.exists()) {
            Log.e(TAG, "Evidence file missing: $filePath — aborting.")
            return Result.failure()
        }

        return try {
            val imageUrl = uploadToCloudinary(file)
            if (imageUrl != null) {
                saveCulpritToFirestore(userId, imageUrl)
                if (file.exists()) file.delete()
                Log.d(TAG, "Upload complete. Local evidence file purged.")
                Result.success()
            } else {
                Log.w(TAG, "Upload returned null URL — scheduling retry.")
                Result.retry()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unhandled exception during upload pipeline", e)
            Result.retry()
        }
    }

    // ─── Cloudinary Upload ────────────────────────────────────────────────────

    private suspend fun uploadToCloudinary(file: File): String? =
        suspendCancellableCoroutine { continuation ->
            MediaManager.get()
                .upload(file.absolutePath)
                .option("folder", "Culprits")
                .option("resource_type", "image")
                .callback(object : UploadCallback {
                    override fun onStart(requestId: String?) {
                        Log.d(TAG, "Cloudinary upload started: ${file.name}")
                    }

                    override fun onProgress(requestId: String?, bytes: Long, totalBytes: Long) {
                        // no-op: silent background upload
                    }

                    override fun onSuccess(requestId: String?, resultData: Map<*, *>) {
                        val url = resultData["secure_url"] as? String
                            ?: resultData["url"] as? String
                        Log.d(TAG, "Cloudinary upload succeeded: $url")
                        if (continuation.isActive) continuation.resume(url)
                    }

                    override fun onError(requestId: String?, error: ErrorInfo?) {
                        Log.e(TAG, "Cloudinary upload error: ${error?.description}")
                        if (continuation.isActive) continuation.resume(null)
                    }

                    override fun onReschedule(requestId: String?, error: ErrorInfo?) {
                        Log.w(TAG, "Cloudinary rescheduled: ${error?.description}")
                        if (continuation.isActive) continuation.resume(null)
                    }
                })
                .dispatch()
        }

    // ─── Firestore: users/{userId}/Culprits/{autoId} ──────────────────────────

    private suspend fun saveCulpritToFirestore(userId: String, imageUrl: String) {
        try {
            val capture = CulpritCapture(
                imageUrl = imageUrl,
                type = "WRONG_PIN_ATTEMPT",
                status = "UNREAD",
                deviceInfo = android.os.Build.MODEL
            )

            FirebaseFirestore.getInstance()
                .collection(COLLECTION_USERS)
                .document(userId)
                .collection(COLLECTION_CULPRITS)
                .add(capture)
                .await()

            Log.d(TAG, "Culprit capture saved to Firestore: users/$userId/Culprits/")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save culprit capture to Firestore", e)
            // Do not re-throw: Cloudinary upload succeeded, Firestore failure is secondary
        }
    }
}
