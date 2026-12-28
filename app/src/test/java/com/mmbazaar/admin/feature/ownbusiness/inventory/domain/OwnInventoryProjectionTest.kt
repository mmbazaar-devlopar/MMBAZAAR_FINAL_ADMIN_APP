package com.mmbazaar.admin.feature.ownbusiness.inventory.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.math.BigDecimal

class OwnInventoryProjectionTest {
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

    }
}
