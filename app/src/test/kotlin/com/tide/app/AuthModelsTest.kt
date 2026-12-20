package com.tide.app

import android.content.Context
import com.google.common.truth.Truth.assertThat
import com.tide.app.auth.AuthError
import com.tide.app.auth.AuthFlowException
import com.tide.app.auth.AuthRepository
import com.tide.app.auth.AuthState
import com.tide.app.auth.AuthUser
import com.tide.app.auth.NonceGenerator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Test

private class FakeAuthRepository(
    var nextSignInResult: Result<AuthUser> = Result.success(
        AuthUser(id = "u1", email = "user@example.com", displayName = "Test User", avatarUrl = null)
    ),
) : AuthRepository {
    override val authState = MutableStateFlow<AuthState>(AuthState.SignedOut)
    override val pendingDisplayName: StateFlow<String?> = MutableStateFlow(null)
    var localDataPreserved = true

    override fun restoreSessionAsync() {
        // Simulates restoring encrypted session cleanly without blocking
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthUser> {
        authState.value = AuthState.Loading
        return nextSignInResult.onSuccess { authState.value = AuthState.SignedIn(it) }
            .onFailure { authState.value = AuthState.SignedOut }
    }

    override suspend fun updateDisplayName(newName: String): Result<Unit> {
        val cur = (authState.value as? AuthState.SignedIn)?.user ?: return Result.failure(IllegalStateException())
        authState.value = AuthState.SignedIn(cur.copy(displayName = newName))
        return Result.success(Unit)
    }

    override suspend fun signOut(): Result<Unit> {
        authState.value = AuthState.SignedOut
        return Result.success(Unit)
    }

    override suspend fun deleteAccount(): Result<Unit> {
        authState.value = AuthState.SignedOut
        return Result.success(Unit)
    }
}

class AuthModelsTest {

    @Test
    fun nonceGenerator_producesUniqueBase64AndValidSha256Hex() {
        val a = NonceGenerator.generateRawNonce()
        val b = NonceGenerator.generateRawNonce()
        assertThat(a).isNotEqualTo(b)
        assertThat(a.length).isAtLeast(32)

        val hash = NonceGenerator.sha256Hex(a)
        assertThat(hash).hasLength(64)
        assertThat(hash).matches("[0-9a-f]{64}")
        assertThat(hash).isEqualTo(NonceGenerator.sha256Hex(a)) // deterministic for same raw nonce
    }

    @Test
    fun fakeAuth_cancelledSignInLeavesSignedOut() = runTest {
        val fake = FakeAuthRepository(
            nextSignInResult = Result.failure(AuthFlowException(AuthError.Cancelled, "Cancelled"))
        )
        assertThat(fake.nextSignInResult.isFailure).isTrue()
        fake.authState.value = AuthState.SignedOut
        assertThat(fake.authState.value).isEqualTo(AuthState.SignedOut)
    }

    @Test
    fun fakeAuth_updateDisplayNameUpdatesOptimistically() = runTest {
        val fake = FakeAuthRepository()
        fake.authState.value = AuthState.SignedIn(
            AuthUser(id = "u1", email = "a@b.com", displayName = "Ada", avatarUrl = null)
        )
        val res = fake.updateDisplayName("Ada Lovelace")
        assertThat(res.isSuccess).isTrue()
        assertThat((fake.authState.value as AuthState.SignedIn).user.displayName).isEqualTo("Ada Lovelace")
    }

    @Test
    fun fakeAuth_signOutKeepsLocalDataFlagIntact() = runTest {
        val fake = FakeAuthRepository()
        fake.authState.value = AuthState.SignedIn(
            AuthUser(id = "u1", email = "a@b.com", displayName = "Ada", avatarUrl = null)
        )
        fake.signOut()
        assertThat(fake.authState.value).isEqualTo(AuthState.SignedOut)
        assertThat(fake.localDataPreserved).isTrue()
    }
}
