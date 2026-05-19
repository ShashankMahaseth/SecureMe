package com.example.secureme.data.repository

import com.example.secureme.domain.model.LoginActivity
import com.example.secureme.domain.model.User
import com.example.secureme.domain.repository.UserRepository
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Date
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : UserRepository {

    override suspend fun saveUser(user: User): Result<Unit> = try {
        firestore.collection("users")
            .document(user.uid)
            .set(user)
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun getUser(uid: String): Result<User?> = try {
        val document = firestore.collection("users")
            .document(uid)
            .get()
            .await()
        val user = document.toObject(User::class.java)
        Result.success(user)
    } catch (e: Exception) {
        Result.failure(e)
    }
    override suspend fun updatePin(uid: String, encryptedPin: String, pinIv: String): Result<Unit> = try {
        firestore.collection("users")
            .document(uid)
            .update(
                mapOf(
                    "encryptedPin" to encryptedPin,
                    "pinIv" to pinIv
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateAppLockPin(uid: String, encryptedPin: String, pinIv: String): Result<Unit> = try {
        firestore.collection("users")
            .document(uid)
            .update(
                mapOf(
                    "encryptedAppLockPin" to encryptedPin,
                    "appLockPinIv" to pinIv
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateDeviceIp(uid: String, ip: String): Result<Unit> = try {
        firestore.collection("users")
            .document(uid)
            .update(
                mapOf(
                    "deviceIp" to ip,
                    "lastLogin" to FieldValue.serverTimestamp(),
                    "loginCount" to FieldValue.increment(1)
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun recordLoginActivity(uid: String, activity: LoginActivity): Result<Unit> = try {
        firestore.collection("users")
            .document(uid)
            .collection("login_activities")
            .add(activity)
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun getRecentActivities(uid: String, limit: Long): Result<List<LoginActivity>> = try {
        val querySnapshot = firestore.collection("users")
            .document(uid)
            .collection("login_activities")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .limit(limit)
            .get()
            .await()
        val activities = querySnapshot.toObjects(LoginActivity::class.java)
        Result.success(activities)
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun updateProfileImage(uid: String, imageUrl: String): Result<Unit> = try {
        firestore.collection("users")
            .document(uid)
            .update("profileImg", imageUrl)
            .await()
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
