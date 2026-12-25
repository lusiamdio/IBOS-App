package com.example.util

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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val AUTH_TAG = "Auth"

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private suspend fun awaitFirebaseTask(
    task: com.google.android.gms.tasks.Task<AuthResult>
): AuthResult = suspendCancellableCoroutine { cont ->
    task.addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }.addOnFailureListener { error ->
        if (cont.isActive) cont.resumeWithException(error)
    }.addOnCanceledListener {
        cont.cancel()
    }
}

private suspend fun signInWithGoogleToken(idToken: String): FirebaseUser {
    val firebaseCredential = GoogleAuthProvider.getCredential(idToken, null)
    val authResult = awaitFirebaseTask(Firebase.auth.signInWithCredential(firebaseCredential))
    return authResult.user
        ?: throw IllegalStateException("Google authentication succeeded without a user profile.")
}

private fun resolveWebClientId(context: Context): String? {
    val clientId = runCatching { context.getString(R.string.default_web_client_id) }.getOrNull()
    return clientId?.takeIf { it.isNotBlank() && !it.startsWith("REPLACE_") }
}

/**
 * Interactive Google Sign-In flow via Jetpack Credential Manager + Firebase Auth.
 * Uses GetSignInWithGoogleOption as the sole option in the GetCredentialRequest.
 */
fun onGoogleSignInClicked(
    context: Context,
    coroutineScope: CoroutineScope,
    onLoadingChange: (Boolean) -> Unit,
    onSuccess: (FirebaseUser) -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity()
    if (activity == null) {
        onError("Unable to open Google Sign-In from this screen context.")
        return
    }

    val webClientId = resolveWebClientId(context)
    if (webClientId == null) {
        onError("Google Sign-In is not configured for this build.")
        return
    }

    val credentialManager = CredentialManager.create(context)
    val googleOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleOption)
        .build()

    onLoadingChange(true)
    coroutineScope.launch {
        try {
            val result = credentialManager.getCredential(
                context = activity,
                request = request
            )
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val user = signInWithGoogleToken(googleIdTokenCredential.idToken)
                onLoadingChange(false)
                onSuccess(user)
            } else {
                onLoadingChange(false)
                onError("Unexpected credential type returned by Google Sign-In.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In cancelled by user", e)
            onLoadingChange(false)
        } catch (e: NoCredentialException) {
            Log.w(AUTH_TAG, "No Google accounts available on device", e)
            onLoadingChange(false)
            onError("No Google account found on this device. Add one in Settings and try again.")
        } catch (e: GetCredentialException) {
            Log.e(AUTH_TAG, "Credential Manager error during Google Sign-In", e)
            onLoadingChange(false)
            onError(e.localizedMessage ?: "Google Sign-In could not be completed.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Firebase Google Sign-In failed", e)
            onLoadingChange(false)
            val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Google Sign-In failed. Ensure Google provider is enabled in Firebase Console."
            onError(msg)
        }
    }
}

/**
 * Silent Google auto sign-in using previously authorized accounts only.
 * Uses GetGoogleIdOption as the sole option in the GetCredentialRequest.
 */
suspend fun attemptSilentGoogleSignIn(context: Context): FirebaseUser? {
    val activity = context.findActivity() ?: return null
    val webClientId = resolveWebClientId(context) ?: return null
    val credentialManager = CredentialManager.create(context)
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(webClientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    return try {
        val result = credentialManager.getCredential(
            context = activity,
            request = request
        )
        val credential = result.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val tokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
            signInWithGoogleToken(tokenCredential.idToken)
        } else {
            null
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(AUTH_TAG, "Silent Google Sign-In cancelled", e)
        null
    } catch (e: GetCredentialException) {
        Log.w(AUTH_TAG, "No authorized Google credential for silent sign-in", e)
        null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "Silent Google Sign-In unavailable", e)
        null
    }
}

/**
 * Clears both Credential Manager state and Firebase Auth session inside NonCancellable
 * before invoking the local repository sign-out callback.
 */
fun signOutGoogleAndLocal(
    context: Context,
    coroutineScope: CoroutineScope,
    onAfterRemoteSignOut: () -> Unit
) {
    coroutineScope.launch {
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Could not clear Credential Manager state", e)
            }
            try {
                Firebase.auth.signOut()
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Could not sign out of Firebase Auth", e)
            }
        }
        onAfterRemoteSignOut()
    }
}

private suspend fun awaitVoidTask(
    task: com.google.android.gms.tasks.Task<Void>
): Unit = suspendCancellableCoroutine { cont ->
    task.addOnSuccessListener {
        if (cont.isActive) cont.resume(Unit)
    }.addOnFailureListener { error ->
        if (cont.isActive) cont.resumeWithException(error)
    }.addOnCanceledListener {
        cont.cancel()
    }
}

/**
 * Deletes the signed-in Firebase Auth account (if present) and clears Credential Manager state.
 * Returns null error on success, or a user-friendly error message if re-authentication is needed.
 */
fun deleteFirebaseAccountAndClearCredentials(
    context: Context,
    coroutineScope: CoroutineScope,
    onComplete: (errorMessage: String?) -> Unit
) {
    coroutineScope.launch {
        var errorMessage: String? = null
        withContext(NonCancellable) {
            val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (currentUser != null) {
                try {
                    awaitVoidTask(currentUser.delete())
                } catch (e: FirebaseAuthRecentLoginRequiredException) {
                    Log.w(AUTH_TAG, "Recent login required to delete Firebase account", e)
                    errorMessage = "Please sign out and sign in with Google again before deleting your account."
                } catch (e: Exception) {
                    Log.w(AUTH_TAG, "Could not delete Firebase Auth account", e)
                }
            }
            if (errorMessage == null) {
                try {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(AUTH_TAG, "Could not clear Credential Manager state", e)
                }
                try {
                    Firebase.auth.signOut()
                } catch (e: Exception) {
                    Log.w(AUTH_TAG, "Could not sign out of Firebase Auth", e)
                }
            }
        }
        onComplete(errorMessage)
    }
}
