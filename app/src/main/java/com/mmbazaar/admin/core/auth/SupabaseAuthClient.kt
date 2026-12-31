package com.mmbazaar.admin.core.auth

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Public client configuration. The publishable/anon key is not a service-role key.
 * Values must be supplied by the app composition root; none are embedded here.
 */
data class SupabaseProjectConfig(
    val projectUrl: String,
    val publishableKey: String
) {
    init {
        require(projectUrl == projectUrl.trim()) {
            "Supabase project URL must not contain surrounding whitespace"
        }
        val parsedUrl = runCatching { java.net.URI(projectUrl) }.getOrNull()
        require(
            parsedUrl != null &&
                parsedUrl.scheme.equals("https", ignoreCase = true) &&
                !parsedUrl.host.isNullOrBlank() &&
                parsedUrl.userInfo == null &&
                parsedUrl.query == null &&
                parsedUrl.fragment == null &&
                parsedUrl.path.orEmpty() in setOf("", "/")
        ) {
            "Supabase project URL must be an HTTPS origin without credentials, path, query or fragment"
        }
        require(publishableKey.isNotBlank()) { "Supabase publishable key is required" }
    }

    internal val baseUrl: String = projectUrl.trimEnd('/')

    override fun toString(): String =
        "SupabaseProjectConfig(projectUrl=$projectUrl, publishableKey=<redacted>)"
}

/** Small transport seam for deterministic adapter tests. */
data class SupabaseHttpRequest(
    val method: String,
    val pathAndQuery: String,
    val accessToken: String? = null,
    val body: String? = null,
    val headers: Map<String, String> = emptyMap(),
    val bodyBytes: ByteArray? = null
) {
    init { require(body == null || bodyBytes == null) { "Request cannot contain both text and binary bodies" } }
    override fun toString(): String =
        "SupabaseHttpRequest(method=$method, pathAndQuery=$pathAndQuery, accessToken=<redacted>, body=<redacted>, binaryBytes=${bodyBytes?.size ?: 0}, headerNames=${headers.keys})"
}

data class SupabaseHttpResponse(val statusCode: Int, val body: String, val bodyBytes: ByteArray? = null) {
    override fun toString(): String =
        "SupabaseHttpResponse(statusCode=$statusCode, body=<redacted>)"
}

interface SupabaseHttpTransport {
    suspend fun execute(request: SupabaseHttpRequest): SupabaseHttpResponse
}

class SupabaseHttpException(
    val statusCode: Int,
    message: String = "Supabase request failed with HTTP $statusCode"
) : IOException(message)

/** HttpURLConnection adapter. All network work is dispatched off the main thread. */
class UrlConnectionSupabaseTransport(
    private val config: SupabaseProjectConfig,
    private val connectTimeoutMillis: Int = 15_000,
    private val readTimeoutMillis: Int = 15_000,
    private val connectionFactory: (URL) -> HttpURLConnection = {
        it.openConnection() as HttpURLConnection
    }
) : SupabaseHttpTransport {

    override suspend fun execute(request: SupabaseHttpRequest): SupabaseHttpResponse =
        withContext(Dispatchers.IO) {
            val connection = connectionFactory(URL(config.baseUrl + request.pathAndQuery)).apply {
                // Never forward bearer credentials or the publishable key through redirects.
                instanceFollowRedirects = false
                requestMethod = request.method
                connectTimeout = connectTimeoutMillis
                readTimeout = readTimeoutMillis
                useCaches = false
                setRequestProperty("apikey", config.publishableKey)
                setRequestProperty("Accept", "application/json")
                request.accessToken?.let {
                    setRequestProperty("Authorization", "Bearer $it")
                }
                request.headers.forEach { (name, value) -> setRequestProperty(name, value) }
                if (request.body != null || request.bodyBytes != null) {
                    doOutput = true
                    if (request.headers.keys.none { it.equals("Content-Type", ignoreCase = true) }) {
                        setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    }
                }
            }

            try {
                if (request.body != null || request.bodyBytes != null) {
                    connection.outputStream.use { output ->
                        request.bodyBytes?.let(output::write)
                            ?: output.write(request.body!!.toByteArray(StandardCharsets.UTF_8))
                    }
                }
                val status = connection.responseCode
                val stream = if (status in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }
                val responseBytes = stream?.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_RESPONSE_BYTES) {
                            throw IOException("Supabase response exceeded the size limit")
                        }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                } ?: ByteArray(0)
                SupabaseHttpResponse(
                    status,
                    String(responseBytes, StandardCharsets.UTF_8),
                    responseBytes
                )
            } finally {
                connection.disconnect()
            }
        }

    private companion object {
        const val MAX_RESPONSE_BYTES = 12_582_912
    }
}

/**
 * Concrete Auth + minimal identity adapter.
 *
 * A single mutex serializes sign-in, refresh, identity requests and sign-out so a
 * rotating refresh token cannot be consumed concurrently by multiple callers.
 * The coordinator has its own mutex for session-state serialization.
 */
class SupabaseAuthClient(
    private val transport: SupabaseHttpTransport,
    private val tokenStore: AdminSessionTokenStore,
    private val nowEpochSeconds: () -> Long = { System.currentTimeMillis() / 1_000L }
) : AdminAuthGateway, AdminIdentityDataSource, AuthenticatedSupabaseRestGateway {

    private val sessionMutex = Mutex()

    override suspend fun signIn(email: String, password: String): String =
        sessionMutex.withLock {
            require(email.isNotBlank()) { "Email is required" }
            require(password.isNotEmpty()) { "Password is required" }
            val response = transport.execute(
                SupabaseHttpRequest(
                    method = "POST",
                    pathAndQuery = "/auth/v1/token?grant_type=password",
                    body = JSONObject()
                        .put("email", email.trim())
                        .put("password", password)
                        .toString()
                )
            )
            requireSuccess(response)
            val payload = JSONObject(response.body)
            val userId = payload.optJSONObject("user")?.optString("id").orEmpty()
            check(userId.isNotBlank()) { "Supabase Auth response did not contain a user id" }
            val tokens = parseTokens(payload)
            try {
                tokenStore.replaceAtomically(tokens)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                try {
                    transport.execute(
                        SupabaseHttpRequest(
                            method = "POST",
                            pathAndQuery = "/auth/v1/logout?scope=local",
                            accessToken = tokens.accessToken
                        )
                    )
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Preserve the original persistence failure.
                }
                try {
                    tokenStore.clear()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Preserve the original persistence failure.
                }
                throw failure
            }
            userId
        }

    override suspend fun executeAuthenticated(
        request: AuthenticatedSupabaseRequest
    ): SupabaseHttpResponse = sessionMutex.withLock {
        require(request.method in setOf("GET", "POST", "PATCH")) {
            "Unsupported authenticated REST method"
        }
        require(
            request.headers.keys.none { it.lowercase() in RESERVED_FEATURE_HEADERS }
        ) {
            "Feature requests cannot override transport-owned security headers"
        }
        authenticatedRequest(
            method = request.method,
            pathAndQuery = request.pathAndQuery,
            body = request.body,
            headers = request.headers,
            bodyBytes = request.bodyBytes
        ) ?: throw IllegalStateException("No authenticated Supabase session")
    }

    override suspend fun currentUserId(): String? = sessionMutex.withLock {
        val response = authenticatedRequest("GET", "/auth/v1/user") ?: return@withLock null
        val userId = JSONObject(response.body).optString("id")
        userId.takeIf { it.isNotBlank() }
    }

    override suspend fun signOut() = sessionMutex.withLock {
        try {
            val tokens = tokenStore.read()
            if (tokens != null) {
                val response = transport.execute(
                    SupabaseHttpRequest(
                        method = "POST",
                        pathAndQuery = "/auth/v1/logout?scope=local",
                        accessToken = tokens.accessToken
                    )
                )
                if (response.statusCode !in 200..299 && response.statusCode != 401) {
                    throw SupabaseHttpException(response.statusCode)
                }
            }
        } finally {
            tokenStore.clear()
        }
    }


    override suspend fun currentSessionInfo(): AdminSessionInfo? = sessionMutex.withLock {
        val tokens = tokenStore.read() ?: return@withLock null
        val claims = runCatching { decodeAccessTokenClaims(tokens.accessToken) }
            .getOrNull() ?: return@withLock null

        val sessionId = claims.optString("session_id").trim()
        if (sessionId.isBlank()) return@withLock null
        val amr = claims.optJSONArray("amr") ?: JSONArray()
        val methods = buildList {
            for (index in 0 until amr.length()) {
                when (val value = amr.opt(index)) {
                    is String -> value.trim().takeIf { it.isNotBlank() }?.let(::add)
                    is JSONObject -> value.optString("method").trim()
                        .takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        }.distinct()
        AdminSessionInfo(
            sessionId = sessionId,
            issuedAtEpochSeconds = claims.optLong("iat", 0L).coerceAtLeast(0L),
            expiresAtEpochSeconds = claims.optLong("exp", tokens.expiresAtEpochSeconds).coerceAtLeast(0L),
            assuranceLevel = claims.optString("aal").trim(),
            authenticationMethods = methods
        )
    }


    override suspend fun currentMfaStatus(): AdminMfaStatus? = sessionMutex.withLock {
        val response = authenticatedRequest("GET", "/auth/v1/factors") ?: return@withLock null
        val payload = JSONObject(response.body)
        val all = payload.optJSONArray("all") ?: JSONArray().apply {
            listOf("totp", "phone").forEach { key ->
                val rows = payload.optJSONArray(key) ?: JSONArray()
                for (index in 0 until rows.length()) {
                    val factor = rows.optJSONObject(index)
                    if (factor != null) put(factor)
                }
            }
        }
        val factors = buildList {
            for (index in 0 until all.length()) {
                val factor = all.optJSONObject(index) ?: continue
                val id = factor.optString("id").trim()
                if (id.isBlank()) continue
                add(
                    AdminMfaFactor(
                        factorId = id,
                        factorType = factor.optString("factor_type", factor.optString("type")).trim(),
                        status = factor.optString("status").trim().lowercase(),
                        friendlyName = factor.optString("friendly_name").trim(),
                        createdAt = factor.optString("created_at").trim()
                    )
                )
            }
        }
        val claims = tokenStore.read()?.let { runCatching { decodeAccessTokenClaims(it.accessToken) }.getOrNull() }
        AdminMfaStatus(
            currentAssuranceLevel = claims?.optString("aal").orEmpty(),
            factors = factors
        )
    }

    private fun decodeAccessTokenClaims(accessToken: String): JSONObject {
        val parts = accessToken.split('.')
        require(parts.size == 3) { "Access token is not a JWT" }
        val payload = Base64.decode(
            parts[1],
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )
        return try {
            JSONObject(String(payload, StandardCharsets.UTF_8))
        } finally {
            payload.fill(0)
        }
    }

    override suspend fun signOutOtherSessions() = sessionMutex.withLock {
        val response = authenticatedRequest(
            method = "POST",
            pathAndQuery = "/auth/v1/logout?scope=others"
        ) ?: throw IllegalStateException("No authenticated session")
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode, "Other sessions could not be revoked")
        }

        val currentTokens = tokenStore.read() ?: throw IllegalStateException("Current session disappeared after revocation")
        val sessionId = decodeAccessTokenClaims(currentTokens.accessToken).optString("session_id").trim()
        require(sessionId.isNotBlank()) { "Current session ID is unavailable for security audit correlation" }
        val audit = authenticatedRequest(
            method = "POST",
            pathAndQuery = "/rest/v1/rpc/admin_record_security_event",
            body = JSONObject()
                .put("p_request_id", java.util.UUID.randomUUID().toString())
                .put("p_event_type", "other_sessions_revoked")
                .put("p_session_id", sessionId)
                .put("p_detail", "Other Supabase Auth sessions revoked; current session retained.")
                .toString()
        ) ?: throw IOException("Other sessions were revoked, but the security audit event could not be saved.")
        if (audit.statusCode !in 200..299) {
            throw IOException("Other sessions were revoked, but the security audit event could not be saved.")
        }
    }

    override suspend fun recentSecurityEvents(limit: Int): List<AdminSecurityEvent> =
        sessionMutex.withLock {
            require(limit in 1..100)
            val response = authenticatedRequest(
                method = "POST",
                pathAndQuery = "/rest/v1/rpc/admin_get_security_events",
                body = JSONObject().put("p_limit", limit).toString()
            ) ?: return@withLock emptyList()
            if (response.statusCode !in 200..299) {
                throw SupabaseHttpException(response.statusCode, "Security audit history could not be loaded")
            }
            val rows = JSONObject(response.body).optJSONArray("events") ?: JSONArray()
            buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.optJSONObject(index) ?: continue
                    val id = row.optString("event_id").trim()
                    if (id.isBlank()) continue
                    add(
                        AdminSecurityEvent(
                            eventId = id,
                            eventType = row.optString("event_type").trim(),
                            sessionId = row.optString("session_id").trim(),
                            detail = row.optString("detail").trim(),
                            actorId = row.optString("actor_id").trim(),
                            createdAt = row.optString("created_at").trim()
                        )
                    )
                }
            }
        }

    override suspend fun findUserAccessProfile(userId: String): UserAccessProfile? =
        sessionMutex.withLock {
            val encodedId = encodeQueryValue(userId)
            val response = authenticatedRequest(
                "GET",
                "/rest/v1/users?id=eq.$encodedId&select=id,role,is_blocked"
            ) ?: throw IllegalStateException("No authenticated Supabase session")
            val row = JSONArray(response.body).optJSONObject(0) ?: return@withLock null
            UserAccessProfile(
                userId = row.optString("id"),
                role = nullableString(row, "role"),
                isBlocked = nullableBoolean(row, "is_blocked")
            )
        }

    override suspend fun findStaffAccessProfile(userId: String): StaffAccessProfile? =
        sessionMutex.withLock {
            val encodedId = encodeQueryValue(userId)
            val response = authenticatedRequest(
                "GET",
                "/rest/v1/staff?id=eq.$encodedId&select=id,role,is_active"
            ) ?: throw IllegalStateException("No authenticated Supabase session")
            val row = JSONArray(response.body).optJSONObject(0) ?: return@withLock null
            StaffAccessProfile(
                userId = row.optString("id"),
                role = nullableString(row, "role"),
                isActive = nullableBoolean(row, "is_active")
            )
        }

    /** Caller holds sessionMutex for the complete request/refresh/retry sequence. */
    private suspend fun authenticatedRequest(
        method: String,
        pathAndQuery: String,
        body: String? = null,
        headers: Map<String, String> = emptyMap(),
        bodyBytes: ByteArray? = null
    ): SupabaseHttpResponse? {
        var tokens = tokenStore.read() ?: return null
        if (tokens.expiresAtEpochSeconds <= nowEpochSeconds() + REFRESH_SKEW_SECONDS) {
            tokens = refresh(tokens.refreshToken)
        }

        var response = transport.execute(
            SupabaseHttpRequest(
                method = method,
                pathAndQuery = pathAndQuery,
                accessToken = tokens.accessToken,
                body = body,
                headers = headers,
                bodyBytes = bodyBytes
            )
        )
        if (response.statusCode == 401) {
            tokens = refresh(tokens.refreshToken)
            response = transport.execute(
                SupabaseHttpRequest(
                    method = method,
                    pathAndQuery = pathAndQuery,
                    accessToken = tokens.accessToken,
                    body = body,
                    headers = headers,
                    bodyBytes = bodyBytes
                )
            )
        }
        requireSuccess(response)
        return response
    }

    /** Refresh-token rotation and encrypted pair replacement are one serialized operation. */
    private suspend fun refresh(refreshToken: String): AdminSessionTokens {
        val response = transport.execute(
            SupabaseHttpRequest(
                method = "POST",
                pathAndQuery = "/auth/v1/token?grant_type=refresh_token",
                body = JSONObject().put("refresh_token", refreshToken).toString()
            )
        )
        if (response.statusCode !in 200..299) {
            if (response.statusCode == 400 || response.statusCode == 401 ||
                response.statusCode == 403
            ) {
                tokenStore.clear()
            }
            throw SupabaseHttpException(response.statusCode)
        }
        val tokens = parseTokens(JSONObject(response.body))
        try {
            tokenStore.replaceAtomically(tokens)
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            try {
                tokenStore.clear()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // Preserve the token-persistence failure.
            }
            throw failure
        }
        return tokens
    }

    private fun parseTokens(payload: JSONObject): AdminSessionTokens {
        val access = payload.optString("access_token")
        val refresh = payload.optString("refresh_token")
        require(access.isNotBlank()) { "Supabase Auth response did not contain an access token" }
        require(refresh.isNotBlank()) { "Supabase Auth response did not contain a refresh token" }
        val now = nowEpochSeconds()
        val expiresAt = if (payload.has("expires_at") && !payload.isNull("expires_at")) {
            requiredIntegralLong(payload, "expires_at")
        } else {
            val expiresIn = requiredIntegralLong(payload, "expires_in")
            require(expiresIn > 0L) { "Supabase Auth response did not contain a positive token lifetime" }
            try {
                Math.addExact(now, expiresIn)
            } catch (failure: ArithmeticException) {
                throw IllegalArgumentException(
                    "Supabase Auth response contains an out-of-range expires_in",
                    failure
                )
            }
        }
        require(expiresAt > now) { "Supabase Auth response contains an expired session" }
        return AdminSessionTokens(access, refresh, expiresAt)
    }

    private fun requiredIntegralLong(payload: JSONObject, field: String): Long {
        require(payload.has(field) && !payload.isNull(field)) {
            "Supabase Auth response did not contain $field"
        }
        val rawValue = payload.get(field)
        require(rawValue is Number) {
            "Supabase Auth response contains an invalid $field"
        }
        val raw = rawValue.toString()
        require(raw.matches(Regex("[0-9]+"))) {
            "Supabase Auth response contains an invalid $field"
        }
        return raw.toLongOrNull()
            ?: throw IllegalArgumentException("Supabase Auth response contains an out-of-range $field")
    }

    private fun requireSuccess(response: SupabaseHttpResponse) {
        if (response.statusCode !in 200..299) {
            throw SupabaseHttpException(response.statusCode)
        }
    }

    private fun nullableString(row: JSONObject, field: String): String? =
        if (row.isNull(field)) null else row.optString(field)

    private fun nullableBoolean(row: JSONObject, field: String): Boolean? =
        if (row.isNull(field)) null else row.getBoolean(field)

    private fun encodeQueryValue(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private companion object {
        const val REFRESH_SKEW_SECONDS = 60L
        val RESERVED_FEATURE_HEADERS = setOf(
            "authorization",
            "apikey",
            "host",
            "proxy-authorization",
            "cookie"
        )
    }
}
