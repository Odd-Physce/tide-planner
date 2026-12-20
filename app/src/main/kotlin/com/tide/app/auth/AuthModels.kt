package com.tide.app.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

data class AuthUser(
    val id: String,
    val email: String,
    val displayName: String,
    val avatarUrl: String?,
    val provider: String = "Google",
)

sealed interface AuthState {
    data object SignedOut : AuthState
    data object Loading : AuthState
    data class SignedIn(val user: AuthUser) : AuthState
}

sealed interface AuthError {
    data object Cancelled : AuthError
    data object NoNetwork : AuthError
    data object NoGoogleAccount : AuthError
    data object Timeout : AuthError
    data class Message(val text: String) : AuthError
}

@Serializable
data class ProfileRow(
    val id: String,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
)

@Serializable
data class ProfileUpdatePayload(
    @SerialName("display_name") val displayName: String,
)

/**
 * Generates a cryptographically strong random raw nonce and its lowercase hex SHA-256 hash.
 * Google receives the SHA-256 hash; Supabase receives the RAW nonce.
 */
object NonceGenerator {
    private val secureRandom = SecureRandom()

    fun generateRawNonce(byteLength: Int = 32): String {
        val bytes = ByteArray(byteLength)
        secureRandom.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    fun sha256Hex(rawNonce: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(rawNonce.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
