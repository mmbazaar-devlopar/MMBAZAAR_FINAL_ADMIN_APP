package com.mmbazaar.admin.feature.ownbusiness.purchases.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigDecimal

class OwnPurchasePolicyTest {
    @Test fun normalizesVendorAndRoundsUnitCostToLedgerScale() {
        val normalized = OwnPurchasePolicy.normalize(
            OwnPurchaseRequest("p1", 2, BigDecimal("3.456"), " Vendor ", " INV-1 ", " note ")
        )
        assertEquals(BigDecimal("3.46"), normalized.unitCost)
        assertEquals("Vendor", normalized.vendorName)
        assertEquals("INV-1", normalized.invoiceRef)
        assertEquals("note", normalized.note)
    }

    @Test fun zeroUnitCostIsAcceptedByVerifiedBackendContract() {
        val normalized = OwnPurchasePolicy.normalize(
            OwnPurchaseRequest("p1", 1, BigDecimal.ZERO, "Vendor")
        )
        assertEquals(BigDecimal.ZERO.setScale(2), normalized.unitCost)
    }

    @Test fun vendorNameIsRequired() {
        assertThrows(IllegalArgumentException::class.java) {
            OwnPurchasePolicy.normalize(OwnPurchaseRequest("p1", 1, BigDecimal.ONE, " "))
        }
    }

    @Test fun negativeCostAndZeroQuantityAreRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            OwnPurchasePolicy.normalize(OwnPurchaseRequest("p1", 1, BigDecimal("-1"), "Vendor"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            OwnPurchasePolicy.normalize(OwnPurchaseRequest("p1", 0, BigDecimal.ONE, "Vendor"))
        }
    }

    @Test fun totalCostColumnOverflowIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            OwnPurchasePolicy.normalize(
                OwnPurchaseRequest("p1", Int.MAX_VALUE, BigDecimal("9999999999.99"), "Vendor")
            )
        }
    }
}
