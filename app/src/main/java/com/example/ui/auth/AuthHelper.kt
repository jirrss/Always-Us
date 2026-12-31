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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private const val AUTO_SIGN_IN_TIMEOUT_MS = 4_000L
private const val FIREBASE_SIGN_IN_TIMEOUT_MS = 10_000L

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun isConfigErrorMessage(raw: String?): Boolean {
    if (raw.isNullOrBlank()) return false
    val normalized = raw.lowercase()
    return normalized.contains("28444") ||
        normalized.contains("developer console") ||
        normalized.contains("developer_error") ||
        normalized.contains("sha-1") ||
        normalized.contains("sha1") ||
        normalized.contains("misconfigured") ||
        normalized.contains("invalid client") ||
        normalized.contains("not authorized") ||
        normalized.contains("status code: 10") ||
        normalized.contains("code 10") ||
        normalized.contains("reauth")
}

private fun formatCredentialError(raw: String?, fallback: String): String {
    if (isConfigErrorMessage(raw)) {
        val detail = raw?.trim().orEmpty()
        return "Error de configuración de Google Sign-In ($detail). Verifica que el SHA-1 del certificado con el que se firmó esta app esté registrado en Firebase."
    }
    val lower = raw?.lowercase().orEmpty()
    if (lower.contains("network") || lower.contains("connection") || lower.contains("timeout") || lower.contains("unreachable")) {
        return "No hay conexión estable con Google. Revisa tu internet e inténtalo de nuevo."
    }
    return raw?.takeIf { it.isNotBlank() } ?: fallback
}

private fun formatFirebaseAuthError(e: FirebaseAuthException): String {
    return when (e.errorCode) {
        "ERROR_NETWORK_REQUEST_FAILED" ->
            "Error de red al conectar con el servidor. Revisa tu conexión e inténtalo de nuevo."
        "ERROR_OPERATION_NOT_ALLOWED" ->
            "El inicio de sesión con Google no está habilitado en Firebase (${e.errorCode})."
        "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_CUSTOM_TOKEN" ->
            "La credencial de Google no es válida o expiró (${e.errorCode}). Intenta de nuevo."
        "ERROR_USER_DISABLED" ->
            "Esta cuenta de Google está deshabilitada para la app."
        else ->
            "No se pudo completar el inicio de sesión (${e.errorCode}): ${e.localizedMessage ?: "error desconocido"}."
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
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
            val response = withTimeoutOrNull(AUTO_SIGN_IN_TIMEOUT_MS) {
                credentialManager.getCredential(activity, request)
            }
            if (response == null) {
                Log.w("Auth", "Silent auto sign-in timed out")
                onUnauthenticated()
                return@launch
            }
            val cred = response.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                val authResult = withTimeoutOrNull(FIREBASE_SIGN_IN_TIMEOUT_MS) {
                    Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                }
                if (authResult != null) {
                    onAuthSuccess()
                } else {
                    Log.w("Auth", "Firebase credential sign-in timed out during auto sign-in")
                    onUnauthenticated()
                }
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

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("No se pudo iniciar sesión sin una actividad activa.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Falta configuración de Google Sign-In (default_web_client_id).")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Tipo de credencial inesperado. Intenta de nuevo.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            if (isConfigErrorMessage(e.message)) {
                onAuthError(formatCredentialError(e.message, "Error de configuración de Google Sign-In."))
            } else {
                onAuthCancelled()
            }
        } catch (e: NoCredentialException) {
            Log.w("Auth", "No Google credential available: ${e.message}", e)
            onAuthError("No se encontró una cuenta de Google disponible en este dispositivo. Agrega o activa una cuenta de Google e inténtalo de nuevo.")
        } catch (e: GetCredentialException) {
            Log.e("Auth", "Google Sign-In credential error (${e.type}): ${e.message}", e)
            onAuthError(formatCredentialError(e.message, "No se pudo abrir el inicio de sesión de Google (${e.type})."))
        } catch (e: FirebaseAuthException) {
            Log.e("Auth", "Firebase Auth error (${e.errorCode}): ${e.message}", e)
            onAuthError(formatFirebaseAuthError(e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(formatCredentialError(e.localizedMessage, "No se pudo iniciar sesión. Inténtalo de nuevo."))
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
