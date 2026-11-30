package com.edutrack.data.datasource

import androidx.core.net.toUri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FirebaseAuthDataSource @Inject constructor(
    private val firebaseAuth: FirebaseAuth
) {
    val authState: Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose {
            firebaseAuth.removeAuthStateListener(listener)
        }
    }

    val currentFirebaseUser: FirebaseUser?
        get() = firebaseAuth.currentUser

    suspend fun signInWithEmail(email: String, password: String): FirebaseUser {
        val authResult = firebaseAuth.signInWithEmailAndPassword(email, password).await()
        return authResult.user ?: throw IllegalStateException("Inicio de sesión fallido: usuario no disponible.")
    }

    suspend fun createAccount(email: String, password: String): FirebaseUser {
        val authResult = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
        return authResult.user ?: throw IllegalStateException("Registro fallido: no se pudo obtener el usuario creado.")
    }

    suspend fun updateProfile(displayName: String?, photoUrl: String?) {
        val user = firebaseAuth.currentUser ?: return
        val profileUpdates = userProfileChangeRequest {
            if (displayName != null) this.displayName = displayName
            if (photoUrl != null) this.photoUri = photoUrl.toUri()
        }
        user.updateProfile(profileUpdates).await()
    }

    suspend fun sendPasswordResetEmail(email: String) {
        firebaseAuth.sendPasswordResetEmail(email).await()
    }

    suspend fun deleteCurrentAccount() {
        val user = firebaseAuth.currentUser
            ?: throw IllegalStateException("No hay una sesión activa para eliminar la cuenta.")
        user.delete().await()
    }

    fun signOut() {
        firebaseAuth.signOut()
    }
}
