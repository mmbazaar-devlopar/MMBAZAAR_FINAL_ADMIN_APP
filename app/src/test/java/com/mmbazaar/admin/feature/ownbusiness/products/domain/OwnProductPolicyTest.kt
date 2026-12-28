package com.mmbazaar.admin.feature.ownbusiness.products.domain

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OwnProductPolicyTest {
    @Test
    fun normalizesTextAndOptionalReferences() {
        val result = OwnProductPolicy.normalize(
            OwnProduct(
                title = "  Cotton Shirt  ",
                sellingPrice = BigDecimal("850.00"),
                brand = "  MM  ",
                description = "  Daily wear  ",
                categoryId = "  ",
                imageUrl = " "
            )
        )

        assertEquals("Cotton Shirt", result.title)
        assertEquals("MM", result.brand)
        assertEquals("Daily wear", result.description)
        assertNull(result.categoryId)
        assertNull(result.imageUrl)
        assertEquals(BigDecimal("850.00"), result.sellingPrice)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankTitle() {
        OwnProductPolicy.normalize(
            OwnProduct(title = "  ", sellingPrice = BigDecimal.ZERO)
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeSellingPrice() {
        OwnProductPolicy.normalize(
            OwnProduct(title = "Product", sellingPrice = BigDecimal("-1"))
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativePreviousPrice() {
        OwnProductPolicy.normalize(
            OwnProduct(
                title = "Product",
                sellingPrice = BigDecimal("10"),
                previousPrice = BigDecimal("-1")
            )
        )
    }
}
