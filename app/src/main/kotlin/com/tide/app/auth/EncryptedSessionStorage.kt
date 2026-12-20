package com.tide.app.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android Keystore-backed AES-256-GCM encrypted SessionManager for supabase-kt.
 * Never writes plain-text tokens to SharedPreferences or logs.
 */
class EncryptedSessionStorage(context: Context) : SessionManager {

    private val alias = "tide_supabase_session_key_v1"
    private val sessionFile = File(context.noBackupFilesDir, "tide_auth_session.enc")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        ks.getKey(alias, null)?.let { return it as SecretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    override suspend fun saveSession(session: UserSession) {
        withContext(Dispatchers.IO) {
            runCatching {
                val plaintext = json.encodeToString(UserSession.serializer(), session).toByteArray(Charsets.UTF_8)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
                val iv = cipher.iv
                val ciphertext = cipher.doFinal(plaintext)
                sessionFile.outputStream().use { out ->
                    out.write(iv.size)
                    out.write(iv)
                    out.write(ciphertext)
                }
            }
        }
    }

    override suspend fun loadSession(): UserSession? = withContext(Dispatchers.IO) {
        if (!sessionFile.exists()) return@withContext null
        runCatching {
            val bytes = sessionFile.readBytes()
            if (bytes.size < 2) return@runCatching null
            val ivLen = bytes[0].toInt() and 0xFF
            if (ivLen !in 12..16 || bytes.size <= 1 + ivLen) return@runCatching null
            val iv = bytes.copyOfRange(1, 1 + ivLen)
            val ciphertext = bytes.copyOfRange(1 + ivLen, bytes.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            val plaintext = cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
            json.decodeFromString(UserSession.serializer(), plaintext)
        }.getOrNull()
    }

    override suspend fun deleteSession() {
        withContext(Dispatchers.IO) {
            runCatching {
                if (sessionFile.exists()) sessionFile.delete()
            }
        }
    }
}
