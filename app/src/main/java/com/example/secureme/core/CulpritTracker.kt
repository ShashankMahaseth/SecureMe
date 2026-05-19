package com.example.secureme.core

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.util.Size
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.work.*
import com.example.secureme.worker.UploadWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CulpritTracker @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var cameraProvider: ProcessCameraProvider? = null

    /**
     * Professional Background Capture:
     * 1. Resolution 480p (Cyber Security Standard - efficient storage & bandwidth)
     * 2. Single shot capture using front-facing camera
     * 3. Immediate resource release post-capture
     * 4. Offline persistence with background upload scheduling via WorkManager
     */
    fun captureCulprit(lifecycleOwner: LifecycleOwner, userId: String) {
        if (ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) 
            != PackageManager.PERMISSION_GRANTED) {
            Log.e("CulpritTracker", "Camera access denied. Security protocol compromised.")
            return
        }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()

                // Constraint: 480p resolution (Tactical identification standard)
                val resolutionSelector = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(640, 480),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setResolutionSelector(resolutionSelector)
                    .build()

                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

                cameraProvider?.unbindAll()
                cameraProvider?.bindToLifecycle(lifecycleOwner, cameraSelector, imageCapture)

                // Brief delay for sensor stabilization
                android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                    takePhoto(imageCapture, userId)
                }, 700)

            } catch (exc: Exception) {
                Log.e("CulpritTracker", "Security sensor initialization failed", exc)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun takePhoto(imageCapture: ImageCapture, userId: String) {
        val pendingDir = File(context.filesDir, "pending_culprits").apply { if (!exists()) mkdirs() }
        val photoFile = File(pendingDir, "culprit_${System.currentTimeMillis()}.jpg")

        val outputOptions = ImageCapture.OutputFileOptions.Builder(photoFile).build()

        imageCapture.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onError(exc: ImageCaptureException) {
                    Log.e("CulpritTracker", "Capture failed: ${exc.message}")
                    releaseCamera()
                }

                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    Log.d("CulpritTracker", "Evidence stored: ${photoFile.absolutePath}")
                    releaseCamera() // Requirement: Close camera immediately
                    scheduleUpload(photoFile, userId)
                }
            }
        )
    }

    private fun releaseCamera() {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            try {
                cameraProvider?.unbindAll()
                cameraProvider = null
            } catch (e: Exception) {
                Log.e("CulpritTracker", "Error releasing camera resources", e)
            }
        }
    }

    private fun scheduleUpload(file: File, userId: String) {
        val uploadData = workDataOf(
            "file_path" to file.absolutePath,
            "user_id" to userId
        )

        // Constraint: Automatically upload when network is available
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val uploadWorkRequest = OneTimeWorkRequestBuilder<UploadWorker>()
            .setConstraints(constraints)
            .setInputData(uploadData)
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                10_000L, // 10 seconds minimum backoff
                TimeUnit.MILLISECONDS
            )
            .addTag("culprit_upload")
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            "upload_${file.name}",
            ExistingWorkPolicy.REPLACE,
            uploadWorkRequest
        )
    }
}
