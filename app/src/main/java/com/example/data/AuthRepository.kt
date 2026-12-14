package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.logFirestoreError
import com.example.firebase.provideFirestore
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleSignInOutcome {
    data class Success(val user: FirebaseUser) : GoogleSignInOutcome
    data object Cancelled : GoogleSignInOutcome
    data class Error(val message: String) : GoogleSignInOutcome
}

private const val TAG = "AuthRepository"

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class AuthRepository(context: Context) {
    private val appContext = context.applicationContext
    private val auth = Firebase.auth
    private val firestore: FirebaseFirestore = provideFirestore(appContext)

    fun currentUser(): FirebaseUser? = auth.currentUser

    fun authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = com.google.firebase.auth.FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun tryAutoSignIn(context: Context): FirebaseUser? {
        if (auth.currentUser != null) return auth.currentUser
        val activity = context.findActivity() ?: return null
        val webClientId = appContext.getString(R.string.default_web_client_id)
        return try {
            val credentialManager = CredentialManager.create(activity)
            val option = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val response = credentialManager.getCredential(activity, request)
            val cred = response.credential
            if (cred is CustomCredential &&
                cred.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(cred.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                auth.signInWithCredential(firebaseCred).await().user
            } else {
                null
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            null
        } catch (e: Exception) {
            Log.d(TAG, "Silent Google auto sign-in unavailable: ${e.message}")
            null
        }
    }

    suspend fun signInWithGoogle(context: Context): GoogleSignInOutcome {
        val activity = context.findActivity()
            ?: return GoogleSignInOutcome.Error("Unable to open sign-in from the current screen.")

        val webClientId = appContext.getString(R.string.default_web_client_id)
        val credentialManager = CredentialManager.create(activity)
        val option = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()

        return try {
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential =
                    GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
                val authResult = auth.signInWithCredential(firebaseCredential).await()
                val user = authResult.user
                if (user != null) {
                    GoogleSignInOutcome.Success(user)
                } else {
                    GoogleSignInOutcome.Error("Google sign-in did not return an account.")
                }
            } else {
                GoogleSignInOutcome.Error("Unsupported credential type returned.")
            }
        } catch (e: GetCredentialCancellationException) {
            GoogleSignInOutcome.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoCredentialException) {
            GoogleSignInOutcome.Error("No Google account is configured on this device.")
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error", e)
            GoogleSignInOutcome.Error(e.errorMessage?.toString() ?: "Google sign-in failed. Please try again.")
        } catch (e: Exception) {
            Log.e(TAG, "Google sign-in failed", e)
            GoogleSignInOutcome.Error(e.localizedMessage ?: "Sign-in failed. Please try again.")
        }
    }

    suspend fun signOut(context: Context) {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            }
            auth.signOut()
        }
    }

    suspend fun getUserProfile(uid: String): Result<UserProfile?> {
        val path = "users/$uid"
        return try {
            val snap = firestore.collection("users").document(uid).get().await()
            if (!snap.exists()) {
                Result.success(null)
            } else {
                Result.success(snap.toObject(UserProfile::class.java))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(logFirestoreError(e, OperationType.GET, path), e))
        }
    }

    suspend fun createUserProfile(
        firebaseUser: FirebaseUser,
        role: UserRole,
        displayNameInput: String?
    ): Result<UserProfile> {
        val path = "users/${firebaseUser.uid}"
        val cleanName = (
            displayNameInput?.trim().orEmpty()
                .ifBlank { firebaseUser.displayName?.trim().orEmpty() }
                .ifBlank { firebaseUser.email?.substringBefore('@').orEmpty() }
                .ifBlank { "QUIZLY User" }
            ).take(100)

        val email = firebaseUser.email.orEmpty().take(254)
        val photoUrl = firebaseUser.photoURLString().take(500)
        val payload = hashMapOf<String, Any>(
            "uid" to firebaseUser.uid,
            "email" to email,
            "displayName" to cleanName,
            "photoURL" to photoUrl,
            "role" to role.wireValue,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            firestore.collection("users").document(firebaseUser.uid).set(payload).await()
            val now = Timestamp.now()
            Result.success(
                UserProfile(
                    uid = firebaseUser.uid,
                    email = email,
                    displayName = cleanName,
                    photoURL = photoUrl,
                    role = role.wireValue,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(logFirestoreError(e, OperationType.CREATE, path), e))
        }
    }

    suspend fun updateUserDisplayName(uid: String, displayName: String): Result<String> {
        val cleanName = displayName.trim().take(100)
        if (cleanName.isBlank()) {
            return Result.failure(IllegalArgumentException("Display name cannot be empty."))
        }
        val path = "users/$uid"
        return try {
            firestore.collection("users").document(uid)
                .update(
                    mapOf(
                        "displayName" to cleanName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(cleanName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(logFirestoreError(e, OperationType.UPDATE, path), e))
        }
    }
}

private fun FirebaseUser.photoURLString(): String = photoUrl?.toString().orEmpty()
