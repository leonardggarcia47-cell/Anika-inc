package com.example.wallet

import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

object GoogleAuthManager {

    private const val TAG = "GoogleAuthManager"

    fun authStateFlow(auth: FirebaseAuth = Firebase.auth): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun attemptSilentSignIn(
        activityContext: Context,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<FirebaseUser?> {
        if (auth.currentUser != null) return Result.success(auth.currentUser)
        return try {
            val webClientId = activityContext.getString(R.string.default_web_client_id)
            val option = GetGoogleIdOption.Builder()
                .setServerClientId(webClientId)
                .setFilterByAuthorizedAccounts(true)
                .setAutoSelectEnabled(true)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build()
            val credentialManager = CredentialManager.create(activityContext)
            val response = credentialManager.getCredential(
                context = activityContext,
                request = request,
            )
            signInWithCredentialResponse(response, auth).map { it }
        } catch (_: NoCredentialException) {
            Result.success(null)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Silent sign-in canceled by user", e)
            Result.success(null)
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Silent Credential Manager check skipped: ${e.message}")
            Result.success(null)
        } catch (e: Exception) {
            Log.w(TAG, "Silent sign-in unavailable", e)
            Result.success(null)
        }
    }

    suspend fun signInInteractive(
        activityContext: Context,
        auth: FirebaseAuth = Firebase.auth,
    ): Result<FirebaseUser> {
        return try {
            val webClientId = activityContext.getString(R.string.default_web_client_id)
            val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInWithGoogleOption)
                .build()
            val credentialManager = CredentialManager.create(activityContext)
            val response = credentialManager.getCredential(
                context = activityContext,
                request = request,
            )
            signInWithCredentialResponse(response, auth)
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Interactive Google Sign-In canceled by user", e)
            Result.failure(IllegalStateException("Google Sign-In canceled."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialException) {
            Log.e(TAG, "Credential Manager error during Google Sign-In", e)
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Google Sign-In failed on this device.",
                    e,
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error during Google Sign-In", e)
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Google Sign-In failed.", e)
            )
        }
    }

    suspend fun signOut(
        context: Context,
        auth: FirebaseAuth = Firebase.auth,
    ) {
        withContext(NonCancellable) {
            auth.signOut()
            runCatching {
                CredentialManager.create(context)
                    .clearCredentialState(ClearCredentialStateRequest())
            }.onFailure { err ->
                Log.w(TAG, "ClearCredentialState ignored: ${err.message}")
            }
        }
    }

    suspend fun fetchIdToken(auth: FirebaseAuth?): String {
        val user = auth?.currentUser ?: return ""
        return runCatching { user.getIdToken(false).await().token.orEmpty() }
            .getOrDefault("")
    }

    private suspend fun signInWithCredentialResponse(
        response: GetCredentialResponse,
        auth: FirebaseAuth,
    ): Result<FirebaseUser> {
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val firebaseCredential = GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
            val authResult = auth.signInWithCredential(firebaseCredential).await()
            val user = authResult.user
                ?: return Result.failure(IllegalStateException("Firebase Auth returned null user."))
            return Result.success(user)
        }
        return Result.failure(IllegalStateException("Unsupported credential type returned by Google Identity."))
    }
}
