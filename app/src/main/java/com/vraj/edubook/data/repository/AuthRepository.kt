package com.vraj.edubook.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import com.vraj.edubook.data.local.SessionManager
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val session: SessionManager
) {
    suspend fun login(email: String, password: String): Result<Unit> = runCatching {
        val result = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Authentication failed")

        val doc = firestore.collection("users").document(user.uid).get().await()
        val name = doc.getString("fullName") ?: user.displayName ?: ""

        session.saveSession(uid = user.uid, name = name, email = user.email ?: email.trim())
    }

    suspend fun register(name: String, email: String, password: String): Result<Unit> = runCatching {
        val result = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Registration failed")

        firestore.collection("users").document(user.uid).set(
            mapOf(
                "fullName"  to name.trim(),
                "email"     to email.trim(),
                "createdAt" to Timestamp.now()
            )
        ).await()

        session.saveSession(uid = user.uid, name = name.trim(), email = email.trim())
    }

    suspend fun forgotPassword(email: String): Result<String> = runCatching {
        firebaseAuth.sendPasswordResetEmail(email.trim()).await()
        "A password reset link has been sent to ${email.trim()}."
    }

    suspend fun logout() {
        firebaseAuth.signOut()
        session.clearSession()
    }

    /**
     * Called once on every cold start (from EduBookApplication).
     *
     * Firebase Auth persists the auth token locally and restores it synchronously, so
     * [FirebaseAuth.currentUser] is non-null immediately if the user has ever logged in
     * and has not explicitly signed out.
     *
     * This guard handles the edge case where DataStore was cleared (e.g. device backup
     * restore, storage migration) while Firebase still considers the user authenticated.
     * In that case we rebuild the DataStore session from Firestore so [isLoggedIn] stays
     * consistent with Firebase's state of the world.
     */
    suspend fun restoreSessionIfNeeded() {
        val firebaseUser = firebaseAuth.currentUser ?: return   // not signed in — nothing to do
        val storedUid = session.getUserUid().firstOrNull()
        if (storedUid?.isNotBlank() == true) return            // DataStore already has the session

        // DataStore is missing but Firebase still considers the user authenticated — rebuild it.
        val name = runCatching {
            firestore.collection("users").document(firebaseUser.uid).get().await()
                .getString("fullName") ?: firebaseUser.displayName ?: ""
        }.getOrDefault(firebaseUser.displayName ?: "")

        session.saveSession(
            uid   = firebaseUser.uid,
            name  = name,
            email = firebaseUser.email ?: ""
        )
    }

    /** Returns true when the current user's Firestore document has isAdmin == true. */
    suspend fun isAdmin(): Boolean {
        val uid = firebaseAuth.currentUser?.uid ?: return false
        return runCatching {
            firestore.collection("users").document(uid).get().await()
                .getBoolean("isAdmin") == true
        }.getOrDefault(false)
    }
}
