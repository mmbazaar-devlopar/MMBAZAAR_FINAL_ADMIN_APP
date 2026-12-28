package com.mmbazaar.admin.feature.ownbusiness.inventory.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigDecimal

class OwnInventoryProjectionTest {
    @Test fun purchaseIncreasesStockAndUsesVerifiedWeightedAverageCost() {
        val product = OwnInventoryProduct("p1", "Item", 10, BigDecimal("100.00"))
        val updated = OwnInventoryProjection.afterPurchase(product, 5, BigDecimal("130.00"))
        assertEquals(15, updated.stock)
        assertEquals(BigDecimal("110.00"), updated.purchaseUnitCost)
    }

    @Test fun firstPurchaseSetsUnitCostWithoutAveragingAgainstEmptyStock() {
        val product = OwnInventoryProduct("p1", "Item", 0, BigDecimal.ZERO)
        val updated = OwnInventoryProjection.afterPurchase(product, 4, BigDecimal("75.50"))
        assertEquals(4, updated.stock)
        assertEquals(BigDecimal("75.50"), updated.purchaseUnitCost)
    }

    @Test fun zeroUnitCostIsAcceptedBecauseBackendContractAllowsIt() {
        val product = OwnInventoryProduct("p1", "Item", 2, BigDecimal("20.00"))
        val updated = OwnInventoryProjection.afterPurchase(product, 2, BigDecimal.ZERO)
        assertEquals(BigDecimal("10.00"), updated.purchaseUnitCost)
    }

    @Test fun adjustmentCannotMakeStockNegative() {
        val product = OwnInventoryProduct("p1", "Item", 3, BigDecimal("20.00"))
        assertThrows(IllegalArgumentException::class.java) {
            OwnInventoryProjection.afterAdjustment(product, -4)
        }
    }

    @Test fun zeroAdjustmentIsRejected() {
        val product = OwnInventoryProduct("p1", "Item", 3, BigDecimal("20.00"))
        assertThrows(IllegalArgumentException::class.java) {
            OwnInventoryProjection.afterAdjustment(product, 0)
        }
    }

    @Test fun integerOverflowIsRejected() {
        val product = OwnInventoryProduct("p1", "Item", Int.MAX_VALUE, BigDecimal.ZERO)
        assertThrows(ArithmeticException::class.java) {
            OwnInventoryProjection.afterPurchase(product, 1, BigDecimal.ZERO)
        }
    }
}
