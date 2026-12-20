package com.tide.app.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.tide.app.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.SignOutScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.providers.Google
import io.github.jan.supabase.auth.providers.builtin.IDToken
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Isolated optional authentication boundary.
 * A Google-free flavor can swap this with a no-op local implementation.
 * Never logs tokens or email addresses.
 */
interface AuthRepository {
    val authState: StateFlow<AuthState>
    val pendingDisplayName: StateFlow<String?>

    fun restoreSessionAsync()
    suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser>
    suspend fun updateDisplayName(newName: String): Result<Unit>
    suspend fun signOut(): Result<Unit>
    suspend fun deleteAccount(): Result<Unit>
}

@Singleton
class SupabaseAuthRepository @Inject constructor(
    private val supabase: SupabaseClient,
    @ApplicationContext private val appContext: Context,
) : AuthRepository {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _pendingDisplayName = MutableStateFlow<String?>(null)
    override val pendingDisplayName: StateFlow<String?> = _pendingDisplayName.asStateFlow()

    private var restored = false

    init {
        scope.launch {
            supabase.auth.sessionStatus.collect { status ->
                when (status) {
                    is SessionStatus.Authenticated -> {
                        val user = mapCurrentUser()
                        if (user != null) {
                            _authState.value = AuthState.SignedIn(user)
                            flushPendingProfileUpdate()
                            refreshProfileFromServer(user.id)
                        }
                    }
                    is SessionStatus.NotAuthenticated -> _authState.value = AuthState.SignedOut
                    is SessionStatus.Initializing -> Unit
                    is SessionStatus.RefreshFailure -> {
                        // Offline-first: keep cached user visible while supabase-kt retries in the background.
                        if (_authState.value !is AuthState.SignedIn) {
                            mapCurrentUser()?.let { _authState.value = AuthState.SignedIn(it) }
                        }
                    }
                }
            }
        }
    }

    override fun restoreSessionAsync() {
        if (restored) return
        restored = true
        scope.launch {
            runCatching { supabase.auth.loadFromStorage(autoRefresh = true) }
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> {
        _authState.value = AuthState.Loading
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val rawNonce = NonceGenerator.generateRawNonce()
            val hashedNonce = NonceGenerator.sha256Hex(rawNonce)

            // Try authorized accounts first; on NoCredentialException retry with false
            val credentialResponse = try {
                requestGoogleCredential(credentialManager, activityContext, hashedNonce, filterAuthorized = true)
            } catch (_: NoCredentialException) {
                requestGoogleCredential(credentialManager, activityContext, hashedNonce, filterAuthorized = false)
            }

            val credential = credentialResponse.credential
            if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                _authState.value = AuthState.SignedOut
                return Result.failure(IllegalStateException("Unexpected credential type received."))
            }

            val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken

            // Pass the RAW nonce to Supabase (Google received the SHA-256 hash)
            supabase.auth.signInWith(IDToken) {
                idToken = googleIdToken
                provider = Google
                nonce = rawNonce
            }

            val user = mapCurrentUser()
                ?: throw IllegalStateException("Sign-in succeeded but user profile is unavailable.")
            _authState.value = AuthState.SignedIn(user)
            Result.success(user)
        } catch (_: GetCredentialCancellationException) {
            _authState.value = AuthState.SignedOut
            Result.failure(AuthFlowException(AuthError.Cancelled, "Sign-in cancelled."))
        } catch (_: NoCredentialException) {
            _authState.value = AuthState.SignedOut
            Result.failure(AuthFlowException(AuthError.NoGoogleAccount, "No Google account found on this device. If you just added one, verify this app's SHA-1 in Google Cloud Console."))
        } catch (_: GetCredentialProviderConfigurationException) {
            _authState.value = AuthState.SignedOut
            Result.failure(AuthFlowException(AuthError.Message("Google Sign-In is unavailable on this device (Play Services missing or misconfigured)."), "Google Sign-In is unavailable on this device (Play Services missing or misconfigured)."))
        } catch (_: GetCredentialUnsupportedException) {
            _authState.value = AuthState.SignedOut
            Result.failure(AuthFlowException(AuthError.Message("Google Sign-In is not supported on this device."), "Google Sign-In is not supported on this device."))
        } catch (_: TimeoutCancellationException) {
            _authState.value = AuthState.SignedOut
            Result.failure(AuthFlowException(AuthError.Timeout, "Sign-in timed out. Please try again."))
        } catch (_: IOException) {
            _authState.value = AuthState.SignedOut
            Result.failure(AuthFlowException(AuthError.NoNetwork, "No internet connection. Try again when online."))
        } catch (e: AuthRestException) {
            _authState.value = AuthState.SignedOut
            val msg = mapAuthRestError(e)
            Result.failure(AuthFlowException(AuthError.Message(msg), msg))
        } catch (_: GetCredentialException) {
            _authState.value = AuthState.SignedOut
            Result.failure(AuthFlowException(AuthError.Message("Could not complete Google sign-in. Check your OAuth client ID and SHA-1 fingerprint."), "Could not complete Google sign-in. Check your OAuth client ID and SHA-1 fingerprint."))
        } catch (e: Exception) {
            _authState.value = AuthState.SignedOut
            if (e.cause is IOException) {
                Result.failure(AuthFlowException(AuthError.NoNetwork, "No internet connection. Try again when online."))
            } else {
                Result.failure(AuthFlowException(AuthError.Message("Sign-in failed. Please try again."), "Sign-in failed. Please try again."))
            }
        }
    }

    private fun mapAuthRestError(e: AuthRestException): String {
        val raw = listOfNotNull(e.errorCode?.name, e.message).joinToString(" ").lowercase()
        return when {
            raw.contains("nonce") ->
                "Sign-in verification failed (nonce mismatch). Keep 'Skip nonce checks' off in Supabase and retry."
            raw.contains("provider is not enabled") || raw.contains("provider_disabled") || raw.contains("unsupported provider") ->
                "Google sign-in is not enabled in Supabase yet."
            raw.contains("audience") || raw.contains("client_id") || raw.contains("bad id token") ->
                "Google OAuth client ID mismatch between the app and Supabase."
            else -> "Sign-in failed. Please try again."
        }
    }

    private suspend fun requestGoogleCredential(
        credentialManager: CredentialManager,
        context: Context,
        hashedNonce: String,
        filterAuthorized: Boolean,
    ) = withTimeout(30_000L) {
        val option = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(filterAuthorized)
            .setServerClientId(BuildConfig.GOOGLE_WEB_CLIENT_ID)
            .setNonce(hashedNonce)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        credentialManager.getCredential(context, request)
    }

    override suspend fun updateDisplayName(newName: String): Result<Unit> {
        val trimmed = newName.trim()
        val current = (_authState.value as? AuthState.SignedIn)?.user
            ?: return Result.failure(IllegalStateException("Not signed in."))

        // Apply optimistically locally (offline-safe)
        _authState.value = AuthState.SignedIn(current.copy(displayName = trimmed))
        _pendingDisplayName.value = trimmed

        return withContext(Dispatchers.IO) {
            runCatching {
                supabase.from("profiles").update(ProfileUpdatePayload(trimmed)) {
                    filter { eq("id", current.id) }
                }
                _pendingDisplayName.value = null
            }
        }
    }

    private suspend fun flushPendingProfileUpdate() {
        val pending = _pendingDisplayName.value ?: return
        val currentId = supabase.auth.currentUserOrNull()?.id ?: return
        runCatching {
            supabase.from("profiles").update(ProfileUpdatePayload(pending)) {
                filter { eq("id", currentId) }
            }
            _pendingDisplayName.value = null
        }
    }

    private suspend fun refreshProfileFromServer(userId: String) {
        runCatching {
            val row = supabase.from("profiles")
                .select { filter { eq("id", userId) } }
                .decodeSingleOrNull<ProfileRow>()
            if (row != null) {
                val current = (_authState.value as? AuthState.SignedIn)?.user ?: return
                _authState.value = AuthState.SignedIn(
                    current.copy(
                        displayName = row.displayName?.takeIf { it.isNotBlank() } ?: current.displayName,
                        avatarUrl = row.avatarUrl ?: current.avatarUrl,
                    )
                )
            }
        }
    }

    /**
     * Signs out cleanly, clears encrypted session & Credential Manager state,
     * and preserves ALL local Room data untouched.
     */
    override suspend fun signOut(): Result<Unit> = runCatching {
        runCatching { supabase.auth.signOut(SignOutScope.LOCAL) }
            .onFailure { runCatching { supabase.auth.clearSession() } }
        runCatching { CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest()) }
        _pendingDisplayName.value = null
        _authState.value = AuthState.SignedOut
    }

    /**
     * Calls the server-side Supabase Edge Function `delete-account` which verifies the JWT
     * and deletes cloud profile rows + auth user with the server-side service role key.
     * ALL local Room data on this device stays untouched.
     */
    override suspend fun deleteAccount(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val accessToken = supabase.auth.currentAccessTokenOrNull()
                ?: throw IllegalStateException("Please sign in again before deleting your account.")
            val client = HttpClient(OkHttp)
            try {
                val response = client.post("${BuildConfig.SUPABASE_URL.trimEnd('/')}/functions/v1/delete-account") {
                    header(HttpHeaders.Authorization, "Bearer $accessToken")
                    header("apikey", BuildConfig.SUPABASE_PUBLISHABLE_KEY)
                }
                if (!response.status.isSuccess()) {
                    throw IllegalStateException("Could not delete cloud account (HTTP ${response.status.value}).")
                }
            } finally {
                client.close()
            }
            runCatching { supabase.auth.clearSession() }
            runCatching { CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest()) }
            _pendingDisplayName.value = null
            _authState.value = AuthState.SignedOut
            Unit
        }
    }

    private fun mapCurrentUser(): AuthUser? {
        val info = supabase.auth.currentUserOrNull() ?: return null
        val meta = info.userMetadata
        val name = meta?.get("full_name")?.jsonPrimitive?.contentOrNull
            ?: meta?.get("name")?.jsonPrimitive?.contentOrNull
            ?: info.email?.substringBefore("@")
            ?: "TIDE User"
        val avatar = meta?.get("avatar_url")?.jsonPrimitive?.contentOrNull
            ?: meta?.get("picture")?.jsonPrimitive?.contentOrNull
        return AuthUser(
            id = info.id,
            email = info.email ?: "",
            displayName = name,
            avatarUrl = avatar,
            provider = "Google",
        )
    }
}

class AuthFlowException(val error: AuthError, message: String) : Exception(message)
