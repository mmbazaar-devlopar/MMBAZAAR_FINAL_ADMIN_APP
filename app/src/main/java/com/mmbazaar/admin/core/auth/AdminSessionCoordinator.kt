package com.mmbazaar.admin.core.auth

import com.mmbazaar.admin.core.security.AdminPrincipal
import kotlin.coroutines.cancellation.CancellationException

sealed interface AdminSessionState {
    data object SignedOut : AdminSessionState
    data object Resolving : AdminSessionState
    data class Authenticated(val principal: AdminPrincipal) : AdminSessionState
    data class AccessDenied(val reason: DenialReason) : AdminSessionState
    data object Failed : AdminSessionState
}

/**
 * Coordinates sign-in, restored-session identity checks and sign-out.
 * It stores no credentials/tokens and exposes no workspace until identity resolution
 * succeeds. A concrete Supabase adapter is intentionally separate from this domain.
 */
class AdminSessionCoordinator(
    private val authGateway: AdminAuthGateway,
    private val identityResolver: AdminIdentityResolver
) {
    @Volatile
    var state: AdminSessionState = AdminSessionState.SignedOut
        private set

    suspend fun signIn(email: String, password: String): AdminSessionState {
        state = AdminSessionState.Resolving
        var authenticated = false
        return try {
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

    suspend fun restoreSession(): AdminSessionState {
        state = AdminSessionState.Resolving
        return try {
            val userId = authGateway.currentUserId()
            if (userId.isNullOrBlank()) {
                state = AdminSessionState.SignedOut
                return state
            }
            applyIdentityResult(identityResolver.resolve(userId))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            clearRejectedSession()
            state = AdminSessionState.Failed
            state
        }
    }

    suspend fun signOut(): AdminSessionState {
        state = AdminSessionState.Resolving
        return try {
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
