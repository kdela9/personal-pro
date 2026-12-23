package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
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
import com.google.firebase.auth.OAuthProvider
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
import java.security.MessageDigest

private const val TAG = "Auth"
private const val EXPECTED_FIREBASE_SHA1 = "8A:D2:D8:E6:7C:08:64:83:4A:FD:BD:26:A9:14:AC:A3:E5:68:8A:BB"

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

@Suppress("DEPRECATION")
private fun getAppSigningSha1(context: Context): String? {
    return try {
        val pm = context.packageManager
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
            info.signingInfo?.apkContentsSigners ?: info.signingInfo?.signingCertificateHistory
        } else {
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { "%02X".format(it) }
    } catch (_: Exception) {
        null
    }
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
        "user cancelled" in msg ||
        "web context already presented" in msg
}

private fun isWebUserCancellation(error: Throwable): Boolean {
    val msg = error.localizedMessage?.lowercase().orEmpty()
    return "canceled by the user" in msg ||
        "cancelled by the user" in msg ||
        "web operation was canceled" in msg ||
        "web operation was cancelled" in msg
}

private fun formatAndroidAuthError(context: Context, error: Throwable, primaryError: Throwable? = null): String {
    if (error is FirebaseNetworkException || primaryError is FirebaseNetworkException) {
        return "Sem conexão com a internet. Verifique seu Wi-Fi ou dados móveis e tente novamente."
    }
    if (error is FirebaseAuthException) {
        val detail = error.localizedMessage?.take(140).orEmpty()
        return "Erro ao validar conta Google (${error.errorCode}): $detail"
    }
    val runtimeSha1 = getAppSigningSha1(context)
    val shaMismatchNote = if (!runtimeSha1.isNullOrBlank() && !runtimeSha1.equals(EXPECTED_FIREBASE_SHA1, ignoreCase = true)) {
        " [SHA-1 do APK diferente: $runtimeSha1]"
    } else {
        ""
    }
    val primaryRaw = primaryError?.localizedMessage?.trim().orEmpty()
    val raw = error.localizedMessage?.trim().orEmpty()
    val combined = listOf(primaryRaw, raw).filter { it.isNotBlank() }.distinct().joinToString(" | ")
    val lower = combined.lowercase()
    return when {
        "reauth" in lower || "[16]" in lower ->
            "O Google Play Services recusou o login ($combined).$shaMismatchNote Tente novamente pelo botão do navegador abaixo."
        "[28444]" in lower || "developer" in lower || "not set up" in lower ->
            "Assinatura do app não reconhecida no Google Sign-In ($combined).$shaMismatchNote"
        "network" in lower ->
            "Falha de rede ao conectar com o Google. Verifique sua conexão e tente novamente."
        error is NoCredentialException || primaryError is NoCredentialException ->
            "Nenhuma conta Google retornada pelo Play Services ($combined).$shaMismatchNote Toque em \"Entrar com Google pelo Navegador\" abaixo."
        combined.isNotBlank() ->
            "Não foi possível concluir o login Google: $combined$shaMismatchNote"
        else ->
            "Falha na autenticação com Google.$shaMismatchNote Tente novamente."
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

private suspend fun launchGoogleBrowserOAuth(activity: Activity): Result<Unit> {
    val pending = Firebase.auth.pendingAuthResult
    if (pending != null) {
        pending.await()
        if (Firebase.auth.currentUser != null) {
            return Result.success(Unit)
        }
    }
    val provider = OAuthProvider.newBuilder("google.com")
        .setScopes(listOf("email", "profile"))
        .addCustomParameter("prompt", "select_account")
        .build()
    Firebase.auth.startActivityForSignInWithProvider(activity, provider).await()
    return if (Firebase.auth.currentUser != null) {
        Result.success(Unit)
    } else {
        Result.failure(IllegalStateException("Sessão Google não confirmada após retorno do navegador."))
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
    scope.launch {
        try {
            // Complete any pending browser OAuth redirect if Android recreated the Activity during sign-in
            val pending = Firebase.auth.pendingAuthResult
            if (pending != null) {
                pending.await()
                if (Firebase.auth.currentUser != null) {
                    onAuthSuccess()
                    return@launch
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Pending OAuth result ignored: ${e.message}")
        }

        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return@launch
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()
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

fun onGoogleBrowserSignInClicked(
    context: Context,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity()
    if (activity == null) {
        onAuthError("Não foi possível localizar a Activity para abrir o login Google.")
        return
    }
    scope.launch {
        try {
            launchGoogleBrowserOAuth(activity)
                .onSuccess { onAuthSuccess() }
                .onFailure { err -> onAuthError(formatAndroidAuthError(context, err)) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isWebUserCancellation(e)) {
                Log.w(TAG, "Google Browser OAuth cancelled by user: ${e.message}")
                onAuthCancelled()
            } else {
                Log.e(TAG, "Google Browser OAuth failed", e)
                onAuthError(formatAndroidAuthError(context, e))
            }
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

    // Secondary Credential Manager request: separate single-option GetGoogleIdOption
    val secondaryOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .build()
    val secondaryRequest = GetCredentialRequest.Builder()
        .addCredentialOption(secondaryOption)
        .build()

    scope.launch {
        var primaryFailure: Throwable? = null
        val credential: Credential? = try {
            credentialManager.getCredential(activity, primaryRequest).credential
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Primary Google Sign-In cancelled: ${e.message}", e)
            if (isUserDismissal(e.message)) {
                onAuthCancelled()
                return@launch
            }
            primaryFailure = e
            try {
                credentialManager.getCredential(activity, secondaryRequest).credential
            } catch (ce: CancellationException) {
                throw ce
            } catch (se: GetCredentialCancellationException) {
                Log.w(TAG, "Secondary Google Sign-In cancelled: ${se.message}", se)
                if (isUserDismissal(se.message)) {
                    onAuthCancelled()
                    return@launch
                }
                null
            } catch (se: Exception) {
                Log.w(TAG, "Secondary Google Sign-In failed: ${se.message}", se)
                null
            }
        } catch (e: GetCredentialException) {
            Log.w(TAG, "Primary Google Sign-In failed (${e.javaClass.simpleName}): ${e.message}", e)
            primaryFailure = e
            try {
                credentialManager.getCredential(activity, secondaryRequest).credential
            } catch (ce: CancellationException) {
                throw ce
            } catch (se: GetCredentialCancellationException) {
                Log.w(TAG, "Secondary Google Sign-In cancelled: ${se.message}", se)
                if (isUserDismissal(se.message)) {
                    onAuthCancelled()
                    return@launch
                }
                null
            } catch (se: Exception) {
                Log.w(TAG, "Secondary Google Sign-In failed: ${se.message}", se)
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Primary Google Sign-In failed unexpectedly", e)
            primaryFailure = e
            null
        }

        if (credential != null) {
            try {
                signInWithGoogleCredential(credential)
                    .onSuccess { onAuthSuccess() }
                    .onFailure { err ->
                        Log.e(TAG, "Firebase signInWithCredential rejected credential", err)
                        onAuthError(formatAndroidAuthError(context, err, primaryFailure))
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Firebase signInWithCredential failed", e)
                onAuthError(formatAndroidAuthError(context, e, primaryFailure))
            }
            return@launch
        }

        // Seamless automatic fallback: when Play Services Credential Manager fails (e.g. NoCredentialException,
        // [16] Account reauth failed, or no Google account configured in Android Settings), launch Firebase's
        // official Google OAuth flow via Custom Tabs so the user can sign in with any Google account directly.
        try {
            Log.i(TAG, "Credential Manager unavailable (${primaryFailure?.message}); launching Firebase Google OAuth fallback.")
            launchGoogleBrowserOAuth(activity)
                .onSuccess { onAuthSuccess() }
                .onFailure { err ->
                    onAuthError(formatAndroidAuthError(context, err, primaryFailure))
                }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (isWebUserCancellation(e)) {
                Log.w(TAG, "Google Browser OAuth fallback cancelled by user: ${e.message}")
                onAuthCancelled()
            } else {
                Log.e(TAG, "Google Browser OAuth fallback failed", e)
                onAuthError(formatAndroidAuthError(context, e, primaryFailure))
            }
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
