package com.mmbazaar.admin.core.auth

import kotlinx.coroutines.runBlocking
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SupabaseAuthClientTest {

    private class FakeStore(
        var stored: AdminSessionTokens? = null
    ) : AdminSessionTokenStore {
        var clearCalls = 0
        override suspend fun read(): AdminSessionTokens? = stored
        override suspend fun replaceAtomically(tokens: AdminSessionTokens) {
            stored = tokens
        }
        override suspend fun clear() {
            clearCalls++
            stored = null
        }
    }

    private class FakeTransport(
        private val responses: ArrayDeque<SupabaseHttpResponse>
    ) : SupabaseHttpTransport {
        val requests = mutableListOf<SupabaseHttpRequest>()
        override suspend fun execute(request: SupabaseHttpRequest): SupabaseHttpResponse {
            requests += request
            check(responses.isNotEmpty()) { "Unexpected HTTP request" }
            return responses.removeFirst()
        }
    }

    private class RecordingConnection(
        url: URL,
        private val status: Int,
        private val responseText: String
    ) : HttpURLConnection(url) {
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy(): Boolean = false
        override fun getResponseCode(): Int = status
        override fun getInputStream() =
            ByteArrayInputStream(responseText.toByteArray(StandardCharsets.UTF_8))
    }

    @Test
    fun signInStoresRotatingTokenPairAndReturnsAuthUserId() = runBlocking {
        val store = FakeStore()
        val transport = FakeTransport(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(
                        200,
                        """{"access_token":"access-1","refresh_token":"refresh-1","expires_in":3600,"user":{"id":"u-1"}}"""
                    )
                )
            )
        )
        val client = SupabaseAuthClient(transport, store) { 1_000L }

        assertEquals("u-1", client.signIn(" admin@example.com ", "secret"))
        assertEquals("access-1", store.stored?.accessToken)
        assertEquals("refresh-1", store.stored?.refreshToken)
        assertEquals(4_600L, store.stored?.expiresAtEpochSeconds)
        assertEquals("/auth/v1/token?grant_type=password", transport.requests.single().pathAndQuery)
        assertFalse(transport.requests.single().toString().contains("secret"))
    }

    @Test
    fun identityQueryRequestsOnlyMinimalUserFields() = runBlocking {
        val store = FakeStore(AdminSessionTokens("access", "refresh", 5_000L))
        val transport = FakeTransport(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(
                        200,
                        """[{"id":"u-1","role":"admin","is_blocked":false}]"""
                    )
                )
            )
        )
        val client = SupabaseAuthClient(transport, store) { 1_000L }

        assertEquals(
            UserAccessProfile("u-1", "admin", false),
            client.findUserAccessProfile("u-1")
        )
        assertEquals(
            "/rest/v1/users?id=eq.u-1&select=id,role,is_blocked",
            transport.requests.single().pathAndQuery
        )
    }

    @Test
    fun expiredSessionRefreshesAndAtomicallyReplacesTokenPair() = runBlocking {
        val store = FakeStore(AdminSessionTokens("old-access", "old-refresh", 1_000L))
        val transport = FakeTransport(
            ArrayDeque(
                listOf(
                    SupabaseHttpResponse(
                        200,
                        """{"access_token":"new-access","refresh_token":"new-refresh","expires_in":3600}"""
                    ),
                    SupabaseHttpResponse(200, """{"id":"u-1"}""")
                )
            )
        )
        val client = SupabaseAuthClient(transport, store) { 1_000L }

        assertEquals("u-1", client.currentUserId())
        assertEquals("new-access", store.stored?.accessToken)
        assertEquals("new-refresh", store.stored?.refreshToken)
        assertEquals(
            listOf(
                "/auth/v1/token?grant_type=refresh_token",
                "/auth/v1/user"
            ),
            transport.requests.map { it.pathAndQuery }
        )
    }

    @Test
    fun signOutClearsLocalSessionEvenWhenRemoteLogoutFails() = runBlocking {
        val store = FakeStore(AdminSessionTokens("access", "refresh", 5_000L))
        val transport = FakeTransport(
            ArrayDeque(listOf(SupabaseHttpResponse(500, """{"message":"failure"}""")))
        )
        val client = SupabaseAuthClient(transport, store) { 1_000L }

        val failure = runCatching { client.signOut() }.exceptionOrNull()

        assertTrue(failure is SupabaseHttpException)
        assertNull(store.stored)
        assertEquals(1, store.clearCalls)
    }

    @Test
    fun authenticatedFeatureRequestUsesStoredSessionAndPreservesHeaders() = runBlocking {
        val store = FakeStore(AdminSessionTokens("access-secret", "refresh-secret", 5_000L))
        val transport = FakeTransport(
            ArrayDeque(listOf(SupabaseHttpResponse(200, """[{"id":"p-1"}]""")))
        )
        val client = SupabaseAuthClient(transport, store) { 1_000L }

        val featureRequest = AuthenticatedSupabaseRequest(
            method = "PATCH",
            pathAndQuery = "/rest/v1/own_products?id=eq.p-1",
            body = """{"is_active":false,"note":"private-body"}""",
            headers = mapOf("Prefer" to "return=representation")
        )
        val response = client.executeAuthenticated(featureRequest)

        assertFalse(featureRequest.toString().contains("private-body"))
        assertEquals(200, response.statusCode)
        assertEquals("access-secret", transport.requests.single().accessToken)
        assertEquals("return=representation", transport.requests.single().headers["Prefer"])
        assertFalse(transport.requests.single().toString().contains("access-secret"))
        assertFalse(transport.requests.single().toString().contains("refresh-secret"))
    }

    @Test
    fun authenticatedFeatureRequestCannotOverrideTransportSecurityHeaders() = runBlocking {
        val store = FakeStore(AdminSessionTokens("access", "refresh", 5_000L))
        val transport = FakeTransport(ArrayDeque(emptyList()))
        val client = SupabaseAuthClient(transport, store) { 1_000L }

        listOf(
            "Authorization" to "Bearer attacker",
            "aPiKeY" to "attacker",
            "Host" to "attacker.example",
            "Proxy-Authorization" to "Basic attacker",
            "Cookie" to "session=attacker"
        ).forEach { (header, value) ->
            val failure = runCatching {
                client.executeAuthenticated(
                    AuthenticatedSupabaseRequest(
                        method = "GET",
                        pathAndQuery = "/rest/v1/own_products",
                        headers = mapOf(header to value)
                    )
                )
            }.exceptionOrNull()
            assertTrue("$header must be reserved", failure is IllegalArgumentException)
        }
        assertTrue(transport.requests.isEmpty())
        assertEquals("access", store.stored?.accessToken)
    }

    @Test
    fun transportDisablesRedirectsForBearerRequests() = runBlocking {
        val connection = RecordingConnection(
            URL("https://project.supabase.co/rest/v1/users"),
            200,
            """[{"id":"u-1"}]"""
        )
        val transport = UrlConnectionSupabaseTransport(
            config = SupabaseProjectConfig("https://project.supabase.co", "publishable"),
            connectionFactory = { connection }
        )

        val response = transport.execute(
            SupabaseHttpRequest(
                method = "GET",
                pathAndQuery = "/rest/v1/users",
                accessToken = "access-secret"
            )
        )

        assertEquals(200, response.statusCode)
        assertFalse(connection.instanceFollowRedirects)
        assertEquals("Bearer access-secret", connection.getRequestProperty("Authorization"))
        assertEquals("publishable", connection.getRequestProperty("apikey"))
    }


    @Test
    fun signInRejectsMissingZeroAndExpiredTokenLifetimes() = runBlocking {
        val invalidPayloads = listOf(
            """{"access_token":"access","refresh_token":"refresh","user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"refresh","expires_in":0,"user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"refresh","expires_at":999,"user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"refresh","expires_in":1.5,"user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"refresh","expires_in":9223372036854775807,"user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"refresh","expires_in":9223372036854775808,"user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"refresh","expires_in":"3600","user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"refresh","expires_at":1000.5,"user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"refresh","expires_at":9223372036854775808,"user":{"id":"u-1"}}"""
        )

        invalidPayloads.forEach { body ->
            val store = FakeStore()
            val transport = FakeTransport(
                ArrayDeque(listOf(SupabaseHttpResponse(200, body)))
            )
            val client = SupabaseAuthClient(transport, store) { 1_000L }

            val failure = runCatching {
                client.signIn("admin@example.com", "secret")
            }.exceptionOrNull()

            assertTrue("Invalid token lifetime must be rejected as IllegalArgumentException for " + body + ", got " + failure?.javaClass?.name, failure is IllegalArgumentException)
            assertNull(store.stored)
        }
    }

    @Test
    fun signInRejectsBlankAccessOrRefreshTokensBeforePersistence() = runBlocking {
        val invalidPayloads = listOf(
            """{"access_token":"","refresh_token":"refresh","expires_in":3600,"user":{"id":"u-1"}}""",
            """{"access_token":"access","refresh_token":"   ","expires_in":3600,"user":{"id":"u-1"}}"""
        )

        invalidPayloads.forEach { body ->
            val store = FakeStore()
            val transport = FakeTransport(
                ArrayDeque(listOf(SupabaseHttpResponse(200, body)))
            )
            val client = SupabaseAuthClient(transport, store) { 1_000L }

            val failure = runCatching {
                client.signIn("admin@example.com", "secret")
            }.exceptionOrNull()

            assertTrue(failure is IllegalArgumentException)
            assertNull(store.stored)
        }
    }

    @Test
    fun projectConfigurationAcceptsOnlyCredentialFreeHttpsOrigins() {
        val valid = SupabaseProjectConfig("https://project.supabase.co/", "publishable")
        assertEquals("https://project.supabase.co", valid.baseUrl)

        listOf(
            "http://project.supabase.co",
            "https://user:password@project.supabase.co",
            "https://project.supabase.co/rest/v1",
            "https://project.supabase.co?redirect=https://attacker.example",
            "https://project.supabase.co#fragment",
            " https://project.supabase.co"
        ).forEach { invalidUrl ->
            val failure = runCatching {
                SupabaseProjectConfig(invalidUrl, "publishable")
            }.exceptionOrNull()
            assertTrue("$invalidUrl must be rejected", failure is IllegalArgumentException)
        }
    }

    @Test
    fun projectConfigurationRejectsCleartextUrl() {
        val failure = runCatching {
            SupabaseProjectConfig("http://example.supabase.co", "publishable")
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
    }
}
