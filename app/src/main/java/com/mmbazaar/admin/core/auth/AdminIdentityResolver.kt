package com.mmbazaar.admin.core.auth

import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.core.security.AdminRole

/**
 * Resolves one canonical Admin or Staff identity from minimal backend projections.
 * Customer-profile blocking is deliberately not part of Staff authorization.
 */
class AdminIdentityResolver(
    private val dataSource: AdminIdentityDataSource
) {
    suspend fun resolve(userId: String): AdminIdentityResolution {
        if (userId.isBlank()) {
            return AdminIdentityResolution.Denied(DenialReason.INVALID_USER_ID)
        }

        val user = dataSource.findUserAccessProfile(userId)
        val staff = dataSource.findStaffAccessProfile(userId)

        if (user?.userId != null && user.userId != userId) {
            return AdminIdentityResolution.Denied(DenialReason.INVALID_USER_ID)
        }
        if (staff?.userId != null && staff.userId != userId) {
            return AdminIdentityResolution.Denied(DenialReason.INVALID_USER_ID)
        }

        val isAdminProfile = user?.role.equals("admin", ignoreCase = true)
        if (isAdminProfile && staff != null) {
            return AdminIdentityResolution.Denied(DenialReason.AMBIGUOUS_IDENTITY)
        }

        if (isAdminProfile) {
            if (user?.isBlocked != false) {
                return AdminIdentityResolution.Denied(DenialReason.BLOCKED_ADMIN)
            }
            return AdminIdentityResolution.Authorized(
                AdminPrincipal.AdminAccount(userId = userId, isBlocked = false)
            )
        }

        if (staff != null) {
            val role = AdminRole.parse(staff.role)
                ?: return AdminIdentityResolution.Denied(DenialReason.UNKNOWN_ROLE)
            if (role == AdminRole.ADMIN) {
                return AdminIdentityResolution.Denied(DenialReason.UNKNOWN_ROLE)
            }
            if (staff.isActive != true) {
                return AdminIdentityResolution.Denied(DenialReason.INACTIVE_STAFF)
            }
            return AdminIdentityResolution.Authorized(
                AdminPrincipal.StaffAccount(
                    userId = userId,
                    role = role,
                    isActive = true
                )
            )
        }

        return AdminIdentityResolution.Denied(DenialReason.NO_ADMIN_IDENTITY)
    }
}
