package com.mmbazaar.admin.core.auth

import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.core.security.AdminRole
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine
import kotlin.coroutines.cancellation.CancellationException

class AdminAuthenticationDomainTest {

    private class FakeIdentitySource(
        var user: UserAccessProfile? = null,
        var staff: StaffAccessProfile? = null
    ) : AdminIdentityDataSource {
        override suspend fun findUserAccessProfile(userId: String) = user
        override suspend fun findStaffAccessProfile(userId: String) = staff
    }

    private class FakeAuthGateway(
        var signedInUserId: String? = "u-1",
        var currentUser: String? = signedInUserId
    ) : AdminAuthGateway {
        var signOutCalls = 0
        var signInCalls = 0
        var failSignIn = false
        var failRestore = false

        override suspend fun signIn(email: String, password: String): String {
            signInCalls++
            check(email == email.trim())
            if (failSignIn) error("transport failure")
            currentUser = signedInUserId
            return signedInUserId ?: error("missing auth user")
        }

        override suspend fun currentUserId(): String? {
            if (failRestore) error("temporary network failure")
            return currentUser
        }

        override suspend fun signOut() {
            signOutCalls++
            currentUser = null
        }
    }

    @Test fun resolvesUnblockedAdminIdentity() = runSuspend {
        val source = FakeIdentitySource(
            user = UserAccessProfile("u-1", "admin", false)
        )
        val result = AdminIdentityResolver(source).resolve("u-1")
        assertTrue(result is AdminIdentityResolution.Authorized)
        assertTrue((result as AdminIdentityResolution.Authorized).principal is AdminPrincipal.AdminAccount)
    }

    @Test fun blockedOrUnknownAdminStatusIsDenied() = runSuspend {
        for (blocked in listOf(true, null)) {
            val source = FakeIdentitySource(
                user = UserAccessProfile("u-1", "admin", blocked)
            )
            val result = AdminIdentityResolver(source).resolve("u-1")
            assertEquals(
                AdminIdentityResolution.Denied(DenialReason.BLOCKED_ADMIN),
                result
            )
        }
    }

    @Test fun roleActionMatrixMatchesVerifiedBackendRoleGroups() {
        val admin = AdminPrincipal.AdminAccount("admin-1", isBlocked = false)
        val manager = AdminPrincipal.StaffAccount("manager-1", AdminRole.MANAGER, isActive = true)
        val orderManager = AdminPrincipal.StaffAccount(
            "orders-1", AdminRole.ORDER_MANAGER, isActive = true
        )
        val productManager = AdminPrincipal.StaffAccount(
            "products-1", AdminRole.PRODUCT_MANAGER, isActive = true
        )
        val allActions = AdminAction.values().toList()

        allActions.forEach { action ->
            val expectedAdmin = action !in setOf(
                AdminAction.MANAGE_SUPPLIER_ACCOUNTING,
                AdminAction.ACCESS_RESELLER
            )
            assertEquals("admin/$action", expectedAdmin, AdminAccessPolicy.allows(admin, action))
            assertEquals(
                "manager/$action",
                action in setOf(
                    AdminAction.MANAGE_PRODUCTS,
                    AdminAction.MANAGE_ORDERS,
                    AdminAction.MANAGE_USERS,
                    AdminAction.MANAGE_FINANCE
                ),
                AdminAccessPolicy.allows(manager, action)
            )
            assertEquals(
                "order_manager/$action",
                action in setOf(AdminAction.MANAGE_ORDERS, AdminAction.MANAGE_USERS),
                AdminAccessPolicy.allows(orderManager, action)
            )
            assertEquals(
                "product_manager/$action",
                action == AdminAction.MANAGE_PRODUCTS,
                AdminAccessPolicy.allows(productManager, action)
            )
        }
    }

    @Test fun blockedInactiveBlankAndMissingPrincipalsFailClosedForEveryAction() {
        val deniedPrincipals = listOf(
            AdminPrincipal.AdminAccount("blocked", isBlocked = true),
            AdminPrincipal.AdminAccount("unknown-block-state", isBlocked = null),
            AdminPrincipal.StaffAccount("inactive", AdminRole.MANAGER, isActive = false),
            AdminPrincipal.StaffAccount("unknown-active-state", AdminRole.MANAGER, isActive = null),
            AdminPrincipal.StaffAccount("", AdminRole.MANAGER, isActive = true)
        )
        AdminAction.values().forEach { action ->
            assertFalse(AdminAccessPolicy.allows(null, action))
            deniedPrincipals.forEach { principal ->
                assertFalse("${principal.userId}/$action", AdminAccessPolicy.allows(principal, action))
            }
        }
    }

    @Test fun staffIdentityDoesNotDependOnCustomerProfileBlockFlag() = runSuspend {
        val source = FakeIdentitySource(
            user = UserAccessProfile("u-1", "customer", true),
            staff = StaffAccessProfile("u-1", "manager", true)
        )
        val result = AdminIdentityResolver(source).resolve("u-1")
        assertTrue(result is AdminIdentityResolution.Authorized)
        val principal = (result as AdminIdentityResolution.Authorized).principal
        assertTrue(principal is AdminPrincipal.StaffAccount)
        assertTrue(AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS))
    }

    @Test fun inactiveAndUnknownStaffStatusAreDenied() = runSuspend {
        for (active in listOf(false, null)) {
            val source = FakeIdentitySource(
                staff = StaffAccessProfile("u-1", "manager", active)
            )
            assertEquals(
                AdminIdentityResolution.Denied(DenialReason.INACTIVE_STAFF),
                AdminIdentityResolver(source).resolve("u-1")
            )
        }
    }

    @Test fun unknownStaffRoleIsDenied() = runSuspend {
        val source = FakeIdentitySource(
            staff = StaffAccessProfile("u-1", "super_admin", true)
        )
        assertEquals(
            AdminIdentityResolution.Denied(DenialReason.UNKNOWN_ROLE),
            AdminIdentityResolver(source).resolve("u-1")
        )
    }

    @Test fun simultaneousAdminAndStaffIdentityIsDeniedAsAmbiguous() = runSuspend {
        val source = FakeIdentitySource(
            user = UserAccessProfile("u-1", "admin", false),
            staff = StaffAccessProfile("u-1", "manager", true)
        )
        assertEquals(
            AdminIdentityResolution.Denied(DenialReason.AMBIGUOUS_IDENTITY),
            AdminIdentityResolver(source).resolve("u-1")
        )
    }

    @Test fun profileWithoutAdminOrStaffIdentityIsDenied() = runSuspend {
        val source = FakeIdentitySource(
            user = UserAccessProfile("u-1", "customer", false)
        )
        assertEquals(
            AdminIdentityResolution.Denied(DenialReason.NO_ADMIN_IDENTITY),
            AdminIdentityResolver(source).resolve("u-1")
        )
    }

    @Test fun invalidUserIdIsDeniedBeforeLookup() = runSuspend {
        val source = FakeIdentitySource()
        assertEquals(
            AdminIdentityResolution.Denied(DenialReason.INVALID_USER_ID),
            AdminIdentityResolver(source).resolve(" ")
        )
    }

    @Test fun signInPublishesSessionOnlyAfterIdentityIsAuthorized() = runSuspend {
        val auth = FakeAuthGateway()
        val source = FakeIdentitySource(
            staff = StaffAccessProfile("u-1", "order_manager", true)
        )
        val coordinator = AdminSessionCoordinator(auth, AdminIdentityResolver(source))
        val result = coordinator.signIn("  staff@example.com  ", "password")
        assertTrue(result is AdminSessionState.Authenticated)
        assertEquals(result, coordinator.state)
        assertEquals(0, auth.signOutCalls)
    }

    @Test fun deniedSignInImmediatelySignsOut() = runSuspend {
        val auth = FakeAuthGateway()
        val source = FakeIdentitySource(
            user = UserAccessProfile("u-1", "customer", false)
        )
        val coordinator = AdminSessionCoordinator(auth, AdminIdentityResolver(source))
        val result = coordinator.signIn("customer@example.com", "password")
        assertEquals(
            AdminSessionState.AccessDenied(DenialReason.NO_ADMIN_IDENTITY),
            result
        )
        assertEquals(1, auth.signOutCalls)
    }

    @Test fun restoredSessionWithoutAuthUserIsSignedOut() = runSuspend {
        val auth = FakeAuthGateway(currentUser = null)
        val coordinator = AdminSessionCoordinator(auth, AdminIdentityResolver(FakeIdentitySource()))
        assertEquals(AdminSessionState.SignedOut, coordinator.restoreSession())
        assertEquals(0, auth.signOutCalls)
    }

    @Test fun failedSignInDoesNotExposeAuthenticatedState() = runSuspend {
        val auth = FakeAuthGateway().apply { failSignIn = true }
        val coordinator = AdminSessionCoordinator(auth, AdminIdentityResolver(FakeIdentitySource()))
        assertEquals(AdminSessionState.Failed, coordinator.signIn("a@b.com", "password"))
        assertFalse(coordinator.state is AdminSessionState.Authenticated)
    }

    @Test fun transientRestoreFailurePreservesSessionForRetry() = runSuspend {
        val auth = FakeAuthGateway().apply { failRestore = true }
        val coordinator = AdminSessionCoordinator(auth, AdminIdentityResolver(FakeIdentitySource()))

        assertEquals(AdminSessionState.Failed, coordinator.restoreSession())
        assertEquals(0, auth.signOutCalls)
        assertEquals(AdminSessionState.Failed, coordinator.state)
    }

    @Test fun cancellationDuringRejectedSessionCleanupIsNotSwallowed() {
        val auth = object : AdminAuthGateway {
            override suspend fun signIn(email: String, password: String): String = "u-1"
            override suspend fun currentUserId(): String? = "u-1"
            override suspend fun signOut() {
                throw CancellationException("cleanup cancelled")
            }
        }
        val coordinator = AdminSessionCoordinator(
            auth,
            AdminIdentityResolver(FakeIdentitySource())
        )
        val failure = runCatching {
            runSuspend { coordinator.signIn("customer@example.com", "password") }
        }.exceptionOrNull()

        assertTrue(failure is CancellationException)
        assertFalse(coordinator.state is AdminSessionState.Authenticated)
    }

    @Test fun cancelledIdentityResolutionIsPropagatedWithoutGrantingAccess() {
        val auth = FakeAuthGateway()
        val source = object : AdminIdentityDataSource {
            override suspend fun findUserAccessProfile(userId: String): UserAccessProfile? {
                throw CancellationException("test cancellation")
            }
            override suspend fun findStaffAccessProfile(userId: String): StaffAccessProfile? = null
        }
        val coordinator = AdminSessionCoordinator(auth, AdminIdentityResolver(source))
        val failure = runCatching {
            runSuspend { coordinator.signIn("staff@example.com", "password") }
        }.exceptionOrNull()

        assertTrue(failure is CancellationException)
        assertFalse(coordinator.state is AdminSessionState.Authenticated)
        assertEquals(0, auth.signOutCalls)
    }

    @Test fun sessionTokensRedactSecretsFromStringRepresentation() {
        val tokens = AdminSessionTokens("access-secret", "refresh-secret", 1_800_000_000)
        val rendered = tokens.toString()
        assertFalse(rendered.contains("access-secret"))
        assertFalse(rendered.contains("refresh-secret"))
        assertTrue(rendered.contains("<redacted>"))
    }


    @Test fun concurrentSessionOperationsAreSerialized() = runBlocking {
        val signInEntered = CompletableDeferred<Unit>()
        val releaseSignIn = CompletableDeferred<Unit>()
        var signOutCalls = 0
        val auth = object : AdminAuthGateway {
            override suspend fun signIn(email: String, password: String): String {
                signInEntered.complete(Unit)
                releaseSignIn.await()
                return "u-1"
            }
            override suspend fun currentUserId(): String? = "u-1"
            override suspend fun signOut() {
                signOutCalls++
            }
        }
        val resolver = AdminIdentityResolver(
            FakeIdentitySource(staff = StaffAccessProfile("u-1", "manager", true))
        )
        val coordinator = AdminSessionCoordinator(auth, resolver)

        val signIn = async { coordinator.signIn("staff@example.com", "password") }
        signInEntered.await()
        val signOut = async { coordinator.signOut() }
        yield()
        assertEquals(0, signOutCalls)

        releaseSignIn.complete(Unit)
        assertTrue(signIn.await() is AdminSessionState.Authenticated)
        assertEquals(AdminSessionState.SignedOut, signOut.await())
        assertEquals(1, signOutCalls)
        assertEquals(AdminSessionState.SignedOut, coordinator.state)
    }

    private fun <T> runSuspend(block: suspend () -> T): T {
        var outcome: Result<T>? = null
        block.startCoroutine(object : Continuation<T> {
            override val context = EmptyCoroutineContext
            override fun resumeWith(result: Result<T>) {
                outcome = result
            }
        })
        return requireNotNull(outcome).getOrThrow()
    }
}
