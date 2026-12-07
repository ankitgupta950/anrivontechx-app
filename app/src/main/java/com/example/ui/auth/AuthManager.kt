package com.example.ui.auth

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
import com.example.data.FirebaseConfigStatus
import com.example.data.FirebaseService
import com.example.data.OtpSessionPreferences
import com.example.data.OtpVerifyResponse
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Explicit UI state for the Firebase Google Sign-In screen.
 */
sealed interface GoogleAuthUiState {
    data object CheckingSession : GoogleAuthUiState
    data object Idle : GoogleAuthUiState
    data object Loading : GoogleAuthUiState
    data object Cancelled : GoogleAuthUiState
    data class Error(val message: String) : GoogleAuthUiState
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Translates Credential Manager and Firebase Auth exceptions into clear, actionable messages.
 */
fun mapGoogleAuthError(error: Throwable): String = when (error) {
    is NoCredentialException ->
        "No Google account is available on this device. Add a Google account in Android Settings and try again."
    is GoogleIdTokenParsingException ->
        "Received an invalid Google ID token. Please try signing in again."
    is FirebaseNetworkException ->
        "Network connection unavailable. Check your internet connection and retry."
    is FirebaseAuthException ->
        error.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Firebase Authentication failed (${error.errorCode}). Please try again."
    is GetCredentialException ->
        error.errorMessage?.toString()?.takeIf { it.isNotBlank() }
            ?: error.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Unable to retrieve Google credentials. Please try again."
    else ->
        error.localizedMessage?.takeIf { it.isNotBlank() }
            ?: "Google Sign-In failed. Please try again."
}

/**
 * 1. Silent Auto-Sign-In on startup using strictly one credential option (`GetGoogleIdOption`).
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    val initStatus = FirebaseService.initialize(context)
    if (initStatus !is FirebaseConfigStatus.Ready) {
        onUnauthenticated()
        return
    }
    if (FirebaseService.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    if (clientId.isBlank()) {
        onUnauthenticated()
        return
    }

    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val activity = context.findActivity() ?: run {
                onUnauthenticated()
                return@launch
            }
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                FirebaseService.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                OtpSessionPreferences.saveGoogleSession(context)
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

/**
 * 2. Interactive Google Sign-In using strictly one credential option (`GetSignInWithGoogleOption`).
 * Keeps Android API 36 Credential Manager bottom sheet responsive and logs cancellations separately.
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val initStatus = FirebaseService.initialize(context)
    if (initStatus is FirebaseConfigStatus.Error) {
        onAuthError(initStatus.message)
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id).trim()
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found.")
        return
    }
    if (clientId.isBlank()) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id is empty.")
        return
    }

    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val activity = context.findActivity()
                ?: throw IllegalStateException("Unable to locate foreground Activity for Google Sign-In.")
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                FirebaseService.auth.signInWithCredential(
                    GoogleAuthProvider.getCredential(token, null)
                ).await()
                OtpSessionPreferences.saveGoogleSession(context)
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type received from Credential Manager.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(mapGoogleAuthError(e))
        }
    }
}

/**
 * 3. Production Indian (+91) Mobile Number OTP Session Sign-In using a real server-minted
 * RS256 Firebase Auth Custom Token (`signInWithCustomToken`).
 * Maintains a persistent Firebase Auth session across app restarts and integrates seamlessly
 * with Cloud Firestore Security Rules (`request.auth.uid`, `phone_verified`, `phone_number`).
 */
fun signInWithMobileOtpCustomToken(
    context: Context,
    verifyResult: OtpVerifyResponse,
    optionalFullName: String,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
) {
    val initStatus = FirebaseService.initialize(context)
    if (initStatus is FirebaseConfigStatus.Error) {
        onAuthError(initStatus.message)
        return
    }
    if (verifyResult.customToken.isBlank()) {
        onAuthError("Missing Firebase session token from OTP verification server.")
        return
    }

    scope.launch {
        try {
            OtpSessionPreferences.saveMobileOtpSession(
                context = context,
                verifiedPhoneE164 = verifyResult.phoneNumber,
                optionalDisplayName = optionalFullName,
            )
            FirebaseService.auth.signInWithCustomToken(verifyResult.customToken).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Mobile OTP Firebase Custom Token sign-in failed", e)
            OtpSessionPreferences.clearSession(context)
            onAuthError(mapGoogleAuthError(e))
        }
    }
}

/**
 * 4. Crash-safe Sign-Out flow: clears Credential Manager state and non-secret OTP session metadata
 * BEFORE signing out of Firebase Auth, inside `NonCancellable` so UI unmount does not abort cleanup.
 */
fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    context: Context? = null,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                if (context != null) {
                    OtpSessionPreferences.clearSession(context)
                }
                if (FirebaseService.isReady) {
                    FirebaseService.auth.signOut()
                }
                onSignOutComplete()
            }
        }
    }
}
