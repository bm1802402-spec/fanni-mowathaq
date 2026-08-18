package com.fannimowathaq.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.fannimowathaq.data.model.UserProfile
import com.fannimowathaq.data.model.Technician
import com.fannimowathaq.data.model.ServiceCategory
import kotlinx.coroutines.tasks.await

/**
 * Handles sign up / login / current-user state via Firebase Auth,
 * and writes/reads the matching profile document in Firestore.
 */
class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    val currentUid: String? get() = auth.currentUser?.uid

    suspend fun signUp(
        email: String,
        password: String,
        fullName: String,
        phone: String,
        isTechnician: Boolean = false,
        technicianCategory: ServiceCategory = ServiceCategory.ELECTRICITY
    ): Result<String> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: throw IllegalStateException("لم يتم إنشاء المستخدم")
            val profile = UserProfile(uid = uid, fullName = fullName, phone = phone, email = email, isTechnician = isTechnician)
            db.collection("users").document(uid).set(profile).await()
            if (isTechnician) {
                val technician = Technician(
                    uid = uid,
                    fullName = fullName,
                    category = technicianCategory.name,
                    phone = phone
                )
                db.collection("technicians").document(uid).set(technician).await()
            }
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(email: String, password: String): Result<String> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            val uid = result.user?.uid ?: throw IllegalStateException("فشل تسجيل الدخول")
            Result.success(uid)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut() = auth.signOut()

    suspend fun getProfile(uid: String): UserProfile? {
        return try {
            db.collection("users").document(uid).get().await().toObject(UserProfile::class.java)
        } catch (e: Exception) {
            null
        }
    }

    /** Registers this device's current FCM token against the logged-in user's profile. */
    suspend fun registerFcmToken() {
        val uid = currentUid ?: return
        try {
            val token = com.google.firebase.messaging.FirebaseMessaging.getInstance().token.await()
            db.collection("users").document(uid).update("fcmToken", token).await()
        } catch (e: Exception) {
            // Non-critical — the token will sync again on next app launch or via onNewToken.
        }
    }
}
