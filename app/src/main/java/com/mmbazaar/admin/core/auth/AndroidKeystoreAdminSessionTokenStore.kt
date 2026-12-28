package com.mmbazaar.admin.core.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Android Keystore-backed implementation of the auth-owned session token store.
 *
 * The complete access/refresh pair is encoded and encrypted as one payload, then
 * committed under one preference key. A failed commit is reported to the caller.
 * Callers must invoke this adapter from an IO dispatcher because SharedPreferences
 * commit() is intentionally synchronous to detect persistence failure.
 */
class AndroidKeystoreAdminSessionTokenStore(
    context: Context
) : AdminSessionTokenStore {

    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE
    )

    override suspend fun read(): AdminSessionTokens? = withContext(Dispatchers.IO) {
        val encoded = preferences.getString(ENCRYPTED_SESSION_KEY, null) ?: return@withContext null
        val encrypted = try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (failure: IllegalArgumentException) {
            throw IllegalStateException("Stored admin session is malformed", failure)
        }

        require(encrypted.size > GCM_IV_LENGTH_BYTES) {
            "Stored admin session is incomplete"
        }
        val iv = encrypted.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val ciphertext = encrypted.copyOfRange(GCM_IV_LENGTH_BYTES, encrypted.size)
        val plaintext = try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (failure: Exception) {
            throw IllegalStateException("Unable to decrypt stored admin session", failure)
        }

        return try {
            decodeTokens(plaintext)
        } finally {
            plaintext.fill(0)
            encrypted.fill(0)
            ciphertext.fill(0)
            iv.fill(0)
        }
    }

    override suspend fun replaceAtomically(tokens: AdminSessionTokens) = withContext(Dispatchers.IO) {
        val plaintext = encodeTokens(tokens)
        val encrypted = try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val ciphertext = cipher.doFinal(plaintext)
            cipher.iv + ciphertext
        } finally {
            plaintext.fill(0)
        }

        try {
            val encoded = Base64.encodeToString(encrypted, Base64.NO_WRAP)
            check(preferences.edit().putString(ENCRYPTED_SESSION_KEY, encoded).commit()) {
                "Unable to persist admin session"
            }
        } finally {
            encrypted.fill(0)
        }
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        check(preferences.edit().remove(ENCRYPTED_SESSION_KEY).commit()) {
            "Unable to clear stored admin session"
        }
    }

    private fun getOrCreateKey(): SecretKey = synchronized(KEYSTORE_LOCK) {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(KEY_SIZE_BITS)
                .build()
        )
        generator.generateKey()
    }

    private fun encodeTokens(tokens: AdminSessionTokens): ByteArray {
        val output = ByteArrayOutputStream()
        DataOutputStream(output).use { data ->
            data.writeInt(FORMAT_VERSION)
            data.writeUTF(tokens.accessToken)
            data.writeUTF(tokens.refreshToken)
            data.writeLong(tokens.expiresAtEpochSeconds)
        }
        return output.toByteArray()
    }

    private fun decodeTokens(payload: ByteArray): AdminSessionTokens {
        try {
            DataInputStream(ByteArrayInputStream(payload)).use { data ->
                check(data.readInt() == FORMAT_VERSION) { "Unsupported admin session format" }
                val accessToken = data.readUTF()
                val refreshToken = data.readUTF()
                val expiresAt = data.readLong()
                check(data.available() == 0) { "Unexpected data in stored admin session" }
                return AdminSessionTokens(accessToken, refreshToken, expiresAt)
            }
        } catch (failure: Exception) {
            throw IllegalStateException("Stored admin session is invalid", failure)
        }
    }

    private companion object {
        val KEYSTORE_LOCK = Any()
        const val PREFERENCES_NAME = "admin_auth_secure_session"
        const val ENCRYPTED_SESSION_KEY = "encrypted_session_v1"
        const val KEY_ALIAS = "com.mmbazaar.admin.auth.session.aes.v1"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val FORMAT_VERSION = 1
        const val KEY_SIZE_BITS = 256
        const val GCM_TAG_LENGTH_BITS = 128
        const val GCM_IV_LENGTH_BYTES = 12
    }
}
