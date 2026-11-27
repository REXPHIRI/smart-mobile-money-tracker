package com.example.moneytracker.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    val currentUser: FirebaseUser? get() = auth.currentUser

    suspend fun signUp(email: String, username: String, password: String): Result<Unit> =
        runCatching {
            val cleanEmail = email.trim()
            val uname = username.trim().lowercase()
            val usernameRef = db.collection("usernames").document(uname)

            if (usernameRef.get().await().exists()) {
                throw IllegalStateException("That username is already taken")
            }

            val user = auth.createUserWithEmailAndPassword(cleanEmail, password)
                .await().user ?: throw IllegalStateException("Sign up failed")

            try {
                db.runBatch { batch ->
                    batch.set(
                        db.collection("users").document(user.uid),
                        mapOf("uid" to user.uid, "email" to cleanEmail, "username" to uname)
                    )
                    batch.set(usernameRef, mapOf("uid" to user.uid, "email" to cleanEmail))
                }.await()
            } catch (e: Exception) {
                user.delete().await()
                throw IllegalStateException("Username is already taken or save failed")
            }
        }

    suspend fun login(identifier: String, password: String): Result<Unit> = runCatching {
        val id = identifier.trim()
        val email = if ("@" in id) id else {
            db.collection("usernames").document(id.lowercase()).get().await()
                .getString("email")
                ?: throw IllegalArgumentException("Invalid username or password")
        }
        auth.signInWithEmailAndPassword(email, password).await()
        Unit
    }

    fun logout() = auth.signOut()
}