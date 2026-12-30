package com.mmbazaar.admin.core.auth

/**
 * Authenticated PostgREST boundary for feature data adapters.
 *
 * The implementation owns token lookup, refresh, retry and serialization. Feature
 * code receives neither access nor refresh tokens and must not create another client.
 */
data class AuthenticatedSupabaseRequest(
    val method: String,
    val pathAndQuery: String,
    val body: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val bodyBytes: ByteArray? = null
) {
    init { require(body == null || bodyBytes == null) { "Request cannot contain both text and binary bodies" } }
 {
    override fun toString(): String =
        "AuthenticatedSupabaseRequest(method=$method, pathAndQuery=$pathAndQuery, body=<redacted>, binaryBytes=${bodyBytes?.size ?: 0}, headerNames=${headers.keys})"
}

interface AuthenticatedSupabaseRestGateway {
    suspend fun executeAuthenticated(
        request: AuthenticatedSupabaseRequest
    ): SupabaseHttpResponse
}
