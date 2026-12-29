package com.mmbazaar.admin.shell

import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.core.security.AdminRole
import org.junit.Assert.assertEquals
import org.junit.Test

class BusinessPageTest {
    private fun staff(role: AdminRole) = AdminPrincipal.StaffAccount("u1", role, isActive = true)

    @Test fun eachRoleSeesOnlyItsPages() {
        val catalogue = listOf(BusinessPage.PRODUCTS, BusinessPage.INVENTORY, BusinessPage.PURCHASES)
        assertEquals(
            BusinessPage.entries.toList(),
            BusinessPage.visibleTo(AdminPrincipal.AdminAccount("a1", isBlocked = false))
        )
        assertEquals(catalogue, BusinessPage.visibleTo(staff(AdminRole.PRODUCT_MANAGER)))
        assertEquals(listOf(BusinessPage.ORDERS), BusinessPage.visibleTo(staff(AdminRole.ORDER_MANAGER)))
    }

    @Test fun blockedAdminSeesNoPages() {
        assertEquals(
            emptyList<BusinessPage>(),
            BusinessPage.visibleTo(AdminPrincipal.AdminAccount("a1", isBlocked = true))
        )
    }
}
