package com.mmbazaar.admin.feature.ownbusiness.purchases.data

import com.mmbazaar.admin.core.auth.AdminSessionTokenStore
import com.mmbazaar.admin.core.auth.AdminSessionTokens
import com.mmbazaar.admin.core.auth.SupabaseAuthClient
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.core.auth.SupabaseHttpRequest
import com.mmbazaar.admin.core.auth.SupabaseHttpResponse
import com.mmbazaar.admin.core.auth.SupabaseHttpTransport
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseOutcomeUnknownException
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRequest
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/** Runs the purchase writer through the real gateway, which throws on non-2xx. */
class OwnPurchaseGatewayContractTest {
    private fun failureFor(statusCode: Int): Throwable? {
        val transport = object : SupabaseHttpTransport {
            override suspend fun execute(request: SupabaseHttpRequest) =
                SupabaseHttpResponse(statusCode, "{}")
        }
        val tokens = object : AdminSessionTokenStore {
            override suspend fun read() = AdminSessionTokens("access", "refresh", Long.MAX_VALUE)
            override suspend fun replaceAtomically(tokens: AdminSessionTokens) = Unit
            override suspend fun clear() = Unit
        }
        val repository = SupabaseOwnPurchaseRepository(SupabaseAuthClient(transport, tokens))
        return runCatching {
            runBlocking {
                repository.recordPurchase(OwnPurchaseRequest("p1", 1, BigDecimal.ONE, "Vendor"))
            }
        }.exceptionOrNull()
    }

    @Test fun rejectedPurchaseIsReportedAsRejectedNotUnknown() {
        assertTrue(failureFor(400) is SupabaseHttpException)
        assertTrue(failureFor(403) is SupabaseHttpException)
    }

    @Test fun serverErrorLeavesPurchaseOutcomeUnknown() {
        assertTrue(failureFor(500) is OwnPurchaseOutcomeUnknownException)
    }
}
