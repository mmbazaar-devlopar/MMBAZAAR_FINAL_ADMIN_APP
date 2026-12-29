package com.mmbazaar.admin.core.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminAccessPolicyTest {

    private fun staff(role: AdminRole, active: Boolean? = true) =
        AdminPrincipal.StaffAccount("staff-1", role, active)

    @Test fun unknownRolesAreRejected() {
        assertTrue(AdminRole.parse("manager") == AdminRole.MANAGER)
        assertTrue(AdminRole.parse("ORDER_MANAGER") == AdminRole.ORDER_MANAGER)
        assertTrue(AdminRole.parse("admin ") == AdminRole.ADMIN)
        assertTrue(AdminRole.parse("owner") == null)
        assertTrue(AdminRole.parse(null) == null)
    }

    @Test fun managerMatchesVerifiedBackendPredicateGroups() {
        assertTrue(AdminAccessPolicy.allows(staff(AdminRole.MANAGER), AdminAction.MANAGE_PRODUCTS))
        assertTrue(AdminAccessPolicy.allows(staff(AdminRole.MANAGER), AdminAction.MANAGE_ORDERS))
        assertTrue(AdminAccessPolicy.allows(staff(AdminRole.MANAGER), AdminAction.MANAGE_USERS))
        assertTrue(AdminAccessPolicy.allows(staff(AdminRole.MANAGER), AdminAction.MANAGE_FINANCE))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.MANAGER), AdminAction.MANAGE_STAFF))
    }

    @Test fun orderManagerCannotManageProducts() {
        assertTrue(AdminAccessPolicy.allows(staff(AdminRole.ORDER_MANAGER), AdminAction.MANAGE_ORDERS))
        assertTrue(AdminAccessPolicy.allows(staff(AdminRole.ORDER_MANAGER), AdminAction.MANAGE_USERS))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.ORDER_MANAGER), AdminAction.MANAGE_PRODUCTS))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.ORDER_MANAGER), AdminAction.MANAGE_FINANCE))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.ORDER_MANAGER), AdminAction.MANAGE_SETTINGS))
    }

    @Test fun productManagerCannotManageOrdersOrUsers() {
        assertTrue(AdminAccessPolicy.allows(staff(AdminRole.PRODUCT_MANAGER), AdminAction.MANAGE_PRODUCTS))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.PRODUCT_MANAGER), AdminAction.MANAGE_ORDERS))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.PRODUCT_MANAGER), AdminAction.MANAGE_FINANCE))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.PRODUCT_MANAGER), AdminAction.MANAGE_USERS))
    }

    @Test fun adminOnlyActionsRequireAdminIdentity() {
        val admin = AdminPrincipal.AdminAccount("admin-1", isBlocked = false)
        assertTrue(AdminAccessPolicy.allows(admin, AdminAction.MANAGE_STAFF))
        assertTrue(AdminAccessPolicy.allows(admin, AdminAction.MANAGE_SETTINGS))
        assertTrue(AdminAccessPolicy.allows(admin, AdminAction.VIEW_ACTIVITY))
        assertTrue(AdminAccessPolicy.allows(admin, AdminAction.MANAGE_FINANCE))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.MANAGER), AdminAction.VIEW_ACTIVITY))
    }

    @Test fun blockedOrUnknownAdminStateFailsClosed() {
        assertFalse(AdminAccessPolicy.allows(
            AdminPrincipal.AdminAccount("admin-1", isBlocked = true),
            AdminAction.MANAGE_PRODUCTS
        ))
        assertFalse(AdminAccessPolicy.allows(
            AdminPrincipal.AdminAccount("admin-1", isBlocked = null),
            AdminAction.MANAGE_PRODUCTS
        ))
    }

    @Test fun inactiveOrUnknownStaffStateFailsClosed() {
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.MANAGER, false), AdminAction.MANAGE_ORDERS))
        assertFalse(AdminAccessPolicy.allows(staff(AdminRole.MANAGER, null), AdminAction.MANAGE_ORDERS))
    }

    @Test fun customerBlockStateIsNotPartOfStaffIdentity() {
        assertTrue(AdminAccessPolicy.allows(staff(AdminRole.MANAGER), AdminAction.MANAGE_ORDERS))
    }

    @Test fun privilegedUnverifiedAreasRemainDenied() {
        val admin = AdminPrincipal.AdminAccount("admin-1", isBlocked = false)
        assertFalse(AdminAccessPolicy.allows(admin, AdminAction.MANAGE_SUPPLIER_ACCOUNTING))
        assertFalse(AdminAccessPolicy.allows(admin, AdminAction.ACCESS_RESELLER))
    }

    @Test fun blankIdentityFailsClosed() {
        assertFalse(AdminAccessPolicy.allows(
            AdminPrincipal.AdminAccount(" ", isBlocked = false),
            AdminAction.MANAGE_PRODUCTS
        ))
    }
}
