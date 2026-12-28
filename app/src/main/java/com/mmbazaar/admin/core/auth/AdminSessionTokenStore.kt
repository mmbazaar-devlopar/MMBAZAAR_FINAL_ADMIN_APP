package com.mmbazaar.admin.core.auth

/**
 * Sensitive session material. Keep it inside the auth/data boundary and never log it.
 * The redacted toString prevents accidental token disclosure in debug output.
 */
class AdminSessionTokens(
    val accessToken: String,
    val refreshToken: String,
    val expiresAtEpochSeconds: Long
) {
    init {
        require(accessToken.isNotBlank())
        require(refreshToken.isNotBlank())
        require(expiresAtEpochSeconds > 0)
    }

    override fun toString(): String =
        "AdminSessionTokens(accessToken=<redacted>, refreshToken=<redacted>, expiresAtEpochSeconds=$expiresAtEpochSeconds)"
}

/**
 * Storage port for an Android Keystore-backed implementation.
 *
 * replaceAtomically must persist the new access/refresh pair as one indivisible update.
 * Supabase refresh tokens may rotate and are single-use; persisting only one half can
 * strand a valid session or cause reuse detection. This interface is not persistence.
 */
interface AdminSessionTokenStore {
    suspend fun read(): AdminSessionTokens?
    suspend fun replaceAtomically(tokens: AdminSessionTokens)
    suspend fun clear()
}
