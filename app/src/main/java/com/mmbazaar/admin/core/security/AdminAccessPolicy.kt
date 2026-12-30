package com.mmbazaar.admin.core.security

import java.util.Locale

/** Strictly parses only roles present in the inspected Admin backend. */
enum class AdminRole {
    ADMIN, MANAGER, ORDER_MANAGER, PRODUCT_MANAGER;

    companion object {
        fun parse(raw: String?): AdminRole? = when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "admin" -> ADMIN
            "manager" -> MANAGER
            "order_manager" -> ORDER_MANAGER
            "product_manager" -> PRODUCT_MANAGER
            else -> null
        }
    }
}

/**
 * Explicit identity sources prevent customer-profile blocking from being treated as
 * staff activation. These are client projections, never server authorization.
 */
sealed interface AdminPrincipal {
    val userId: String

    data class AdminAccount(
        override val userId: String,
        val isBlocked: Boolean?
    ) : AdminPrincipal

    data class StaffAccount(
        override val userId: String,
        val role: AdminRole,
        val isActive: Boolean?
    ) : AdminPrincipal
}

/** Only action groups with inspected backend predicates are represented. */
enum class AdminAction {
    MANAGE_PRODUCTS,
    MANAGE_ORDERS,
    MANAGE_FINANCE,
    MANAGE_USERS,
    MANAGE_SETTINGS,
    MANAGE_STAFF,
    VIEW_ACTIVITY,
    MANAGE_SUPPLIER_ACCOUNTING,
    ACCESS_RESELLER
}

/**
 * Fail-closed client policy aligned to inspected backend role groups.
 * RLS/RPC/API authorization remains mandatory and authoritative.
 */
object AdminAccessPolicy {

    fun allows(principal: AdminPrincipal?, action: AdminAction): Boolean {
        if (principal == null || principal.userId.isBlank()) return false

        val role = when (principal) {
            is AdminPrincipal.AdminAccount -> {
                // A verified, explicitly unblocked Admin has full Admin-App navigation access.
                // Backend RLS/RPC policies remain authoritative for every data operation.
                if (principal.isBlocked != false) return false
                return action !in setOf(
                    AdminAction.MANAGE_SUPPLIER_ACCOUNTING,
                    AdminAction.ACCESS_RESELLER
                )
            }
            is AdminPrincipal.StaffAccount -> {
                // NULL is denied here, even though the legacy server helper treats it active.
                if (principal.isActive != true || principal.role == AdminRole.ADMIN) return false
                principal.role
            }
        }

        return when (action) {
            AdminAction.MANAGE_SUPPLIER_ACCOUNTING,
            AdminAction.ACCESS_RESELLER -> false

            AdminAction.MANAGE_SETTINGS,
            AdminAction.MANAGE_STAFF,
            AdminAction.VIEW_ACTIVITY -> role == AdminRole.ADMIN

            AdminAction.MANAGE_FINANCE -> role in setOf(AdminRole.ADMIN, AdminRole.MANAGER)

            AdminAction.MANAGE_PRODUCTS -> role in setOf(
                AdminRole.ADMIN, AdminRole.MANAGER, AdminRole.PRODUCT_MANAGER
            )

            AdminAction.MANAGE_ORDERS,
            AdminAction.MANAGE_USERS -> role in setOf(
                AdminRole.ADMIN, AdminRole.MANAGER, AdminRole.ORDER_MANAGER
            )
        }
    }
}
