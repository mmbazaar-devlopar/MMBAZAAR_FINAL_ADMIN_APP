package com.mmbazaar.admin.core.auth

import com.mmbazaar.admin.core.security.AdminPrincipal

/**
 * Minimal auth transport boundary. Implementations own token storage/refresh and must
 * never expose refresh tokens to Presentation or feature code.
 */
data class AdminSessionInfo(
    val sessionId: String,
    val issuedAtEpochSeconds: Long,
    val expiresAtEpochSeconds: Long,
    val assuranceLevel: String,
    val authenticationMethods: List<String>
)

data class AdminMfaFactor(
    val factorId: String,
    val factorType: String,
    val status: String,
    val friendlyName: String,
    val createdAt: String
)

data class AdminSecurityEvent(
    val eventId: String,
    val eventType: String,
    val sessionId: String,
    val detail: String,
    val actorId: String,
    val createdAt: String
)

data class AdminMfaStatus(
    val currentAssuranceLevel: String,
    val factors: List<AdminMfaFactor>
) {
    val verifiedFactors: List<AdminMfaFactor> get() = factors.filter { it.status == "verified" }
    val unverifiedFactors: List<AdminMfaFactor> get() = factors.filter { it.status == "unverified" }
}

interface AdminAuthGateway {
    suspend fun signIn(email: String, password: String): String
    suspend fun currentUserId(): String?
    suspend fun signOut()
    suspend fun currentSessionInfo(): AdminSessionInfo? = null
    suspend fun currentMfaStatus(): AdminMfaStatus? = null
    suspend fun recentSecurityEvents(limit: Int = 50): List<AdminSecurityEvent> = emptyList()
    suspend fun signOutOtherSessions() {
        throw UnsupportedOperationException("Other-session revocation is not supported by this auth adapter")
    }
}

/**
 * Minimal identity projection. Adapters must select only id/role/is_blocked and
 * id/role/is_active respectively; never return broad user or staff rows.
 */
interface AdminIdentityDataSource {
    suspend fun findUserAccessProfile(userId: String): UserAccessProfile?
    suspend fun findStaffAccessProfile(userId: String): StaffAccessProfile?
}

data class UserAccessProfile(
    val userId: String,
    val role: String?,
    val isBlocked: Boolean?
)

data class StaffAccessProfile(
    val userId: String,
    val role: String?,
    val isActive: Boolean?
)

sealed interface AdminIdentityResolution {
    data class Authorized(val principal: AdminPrincipal) : AdminIdentityResolution
    data class Denied(val reason: DenialReason) : AdminIdentityResolution
}

enum class DenialReason {
    INVALID_USER_ID,
    NO_ADMIN_IDENTITY,
    BLOCKED_ADMIN,
    INACTIVE_STAFF,
    UNKNOWN_ROLE,
    AMBIGUOUS_IDENTITY
}
