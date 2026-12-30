package com.mmbazaar.admin.core.auth

import com.mmbazaar.admin.core.security.AdminPrincipal
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException

sealed interface AdminSessionState {
    data object SignedOut : AdminSessionState
    data object Resolving : AdminSessionState
    data class Authenticated(val principal: AdminPrincipal) : AdminSessionState
    data class AccessDenied(val reason: DenialReason) : AdminSessionState
    data object Failed : AdminSessionState
}

/**
 * Serializes sign-in, restore and sign-out so stale concurrent operations cannot
 * overwrite a newer session state. Credentials and tokens remain adapter-owned.
 */
class AdminSessionCoordinator(
    private val authGateway: AdminAuthGateway,
    private val identityResolver: AdminIdentityResolver
) {
    private val operationMutex = Mutex()

    @Volatile
    var state: AdminSessionState = AdminSessionState.SignedOut
        private set

    suspend fun signIn(email: String, password: String): AdminSessionState =
        operationMutex.withLock {
            state = AdminSessionState.Resolving
            var authenticated = false
            try {
                val userId = authGateway.signIn(email.trim(), password)
                authenticated = true
                applyIdentityResult(identityResolver.resolve(userId))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (authenticated) clearRejectedSession()
                state = AdminSessionState.Failed
                state
            }
        }

    suspend fun restoreSession(): AdminSessionState = operationMutex.withLock {
        state = AdminSessionState.Resolving
        try {
            val userId = authGateway.currentUserId()
            if (userId.isNullOrBlank()) {
                state = AdminSessionState.SignedOut
                return@withLock state
            }
            applyIdentityResult(identityResolver.resolve(userId))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A transient network/identity lookup failure is not proof that the
            // stored session is invalid. Keep it for an explicit retry; only a
            // confirmed identity denial or invalid refresh token clears it.
            state = AdminSessionState.Failed
            state
        }
    }

    suspend fun signOut(): AdminSessionState = operationMutex.withLock {
        state = AdminSessionState.Resolving
        try {
            authGateway.signOut()
            state = AdminSessionState.SignedOut
            state
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            state = AdminSessionState.Failed
            state
        }
    }


    suspend fun currentSessionInfo(): AdminSessionInfo? = operationMutex.withLock {
        authGateway.currentSessionInfo()
    }

    suspend fun currentMfaStatus(): AdminMfaStatus? = operationMutex.withLock {
        authGateway.currentMfaStatus()
    }

    suspend fun recentSecurityEvents(limit: Int = 50): List<AdminSecurityEvent> = operationMutex.withLock {
        authGateway.recentSecurityEvents(limit)
    }

    /** Revoke every other Supabase Auth session while preserving this device's session. */
    suspend fun signOutOtherSessions(): Boolean = operationMutex.withLock {
        if (state !is AdminSessionState.Authenticated) return@withLock false
        authGateway.signOutOtherSessions()
        true
    }

    private suspend fun clearRejectedSession() {
        try {
            authGateway.signOut()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Keep the access-denied state even if remote cleanup cannot be confirmed.
        }
    }

    private suspend fun applyIdentityResult(
        result: AdminIdentityResolution
    ): AdminSessionState = when (result) {
        is AdminIdentityResolution.Authorized -> {
            state = AdminSessionState.Authenticated(result.principal)
            state
        }
        is AdminIdentityResolution.Denied -> {
            clearRejectedSession()
            state = AdminSessionState.AccessDenied(result.reason)
            state
        }
    }
}
