package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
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
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun isUserDismissal(message: String?): Boolean {
    val msg = message?.trim()?.lowercase().orEmpty()
    if (msg.isEmpty()) return true
    val nonUserErrorTokens = listOf(
        "[16]",
        "[28444]",
        "reauth",
        "developer",
        "not set up",
        "failed",
        "error",
        "network",
        "timeout",
        "no credential",
        "cannot find",
        "disabled",
        "mismatch"
    )
    if (nonUserErrorTokens.any { it in msg }) return false
    return "cancelled by the user" in msg ||
        "canceled by the user" in msg ||
        "user canceled" in msg ||
        "user cancelled" in msg
}

private fun formatAndroidAuthError(error: Throwable): String {
    if (error is FirebaseNetworkException) {
        return "Sem conexão com a internet. Verifique seu Wi-Fi ou dados móveis e tente novamente."
    }
    if (error is FirebaseAuthException) {
        return "Erro ao validar conta Google no servidor (${error.errorCode}). Tente novamente."
    }
    if (error is NoCredentialException) {
        return "Nenhuma conta Google disponível neste aparelho. Verifique se há uma conta Google ativa nas Configurações do Android."
    }
    val raw = error.localizedMessage?.trim().orEmpty()
    val lower = raw.lowercase()
    return when {
        "reauth" in lower || "[16]" in lower ->
            "O Google Play Services pediu reautenticação da conta ($raw). Tente novamente ou atualize o Google Play Services."
        "[28444]" in lower || "developer" in lower || "not set up" in lower ->
            "Assinatura do app não reconhecida no Google Sign-In ($raw). Instale a versão oficial mais recente do site."
        "network" in lower ->
            "Falha de rede ao conectar com o Google. Verifique sua conexão e tente novamente."
        raw.isNotBlank() ->
            "Não foi possível concluir o login Google: $raw"
        else ->
            "Falha na autenticação com Google. Tente novamente."
    }
}

private suspend fun signInWithGoogleCredential(cred: Credential): Result<Unit> {
    if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        return Result.failure(IllegalStateException("Tipo de credencial inesperado: ${cred.type}"))
    }
    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
    if (token.isBlank()) {
        return Result.failure(IllegalStateException("Token Google vazio retornado pelo aparelho."))
    }
    Firebase.auth.signInWithCredential(
        GoogleAuthProvider.getCredential(token, null)
    ).await()
    return Result.success(Unit)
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
            val cred = credentialManager.getCredential(activity, request).credential
            signInWithGoogleCredential(cred)
                .onSuccess { onAuthSuccess() }
                .onFailure { onUnauthenticated() }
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
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Configuração Google Sign-In ausente: default_web_client_id não encontrado.")
        return
    }
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Não foi possível localizar a Activity para o Google Sign-In.")
        return
    }

    // Primary interactive request: single-option GetSignInWithGoogleOption (strictly 1 option per request)
    val primaryOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val primaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(primaryOption)
        .build()

    // Fallback request: separate single-option GetGoogleIdOption for devices where Play Services aborts SignInWithGoogle
    val fallbackOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()
    val fallbackRequest = GetCredentialRequest.Builder()
        .addCredentialOption(fallbackOption)
        .build()

    scope.launch {
        val credential: Credential = try {
            credentialManager.getCredential(activity, primaryRequest).credential
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Primary Google Sign-In cancelled: ${e.message}", e)
            if (isUserDismissal(e.message)) {
                onAuthCancelled()
                return@launch
            }
            // Non-user Play Services cancellation (e.g., [16] reauth failure) -> try fallback request once
            try {
                credentialManager.getCredential(activity, fallbackRequest).credential
            } catch (ce: CancellationException) {
                throw ce
            } catch (fe: GetCredentialCancellationException) {
                Log.w(TAG, "Fallback Google Sign-In cancelled: ${fe.message}", fe)
                if (isUserDismissal(fe.message)) {
                    onAuthCancelled()
                } else {
                    onAuthError(formatAndroidAuthError(fe))
                }
                return@launch
            } catch (fe: Exception) {
                Log.e(TAG, "Fallback Google Sign-In failed", fe)
                onAuthError(formatAndroidAuthError(fe))
                return@launch
            }
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Primary Google Sign-In failed (${e.javaClass.simpleName}): ${e.message}", e)
            try {
                credentialManager.getCredential(activity, fallbackRequest).credential
            } catch (ce: CancellationException) {
                throw ce
            } catch (fe: GetCredentialCancellationException) {
                Log.w(TAG, "Fallback Google Sign-In cancelled: ${fe.message}", fe)
                if (isUserDismissal(fe.message)) {
                    onAuthCancelled()
                } else {
                    onAuthError(formatAndroidAuthError(fe))
                }
                return@launch
            } catch (fe: Exception) {
                Log.e(TAG, "Fallback Google Sign-In failed", fe)
                onAuthError(formatAndroidAuthError(fe))
                return@launch
            }
        } catch (e: Exception) {
            Log.e(TAG, "Google Sign-In failed unexpectedly", e)
            onAuthError(formatAndroidAuthError(e))
            return@launch
        }

        try {
            signInWithGoogleCredential(credential)
                .onSuccess { onAuthSuccess() }
                .onFailure { err ->
                    Log.e(TAG, "Firebase signInWithCredential rejected credential", err)
                    onAuthError(formatAndroidAuthError(err))
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase signInWithCredential failed", e)
            onAuthError(formatAndroidAuthError(e))
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}
