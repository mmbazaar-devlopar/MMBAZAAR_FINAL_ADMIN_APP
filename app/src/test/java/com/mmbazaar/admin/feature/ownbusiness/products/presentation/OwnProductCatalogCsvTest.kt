package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OwnProductCatalogCsvTest {
    private val categories = listOf(OwnProductCategory("cat-1", "Clothing"))

    @Test
    fun exportsOnlyProvidedProductsWithStableColumnsAndDecimalFormatting() {
        val csv = OwnProductCatalogCsv.export(
            listOf(
                OwnProduct(
                    id = "own-1",
                    title = "Blue Shirt",
                    sellingPrice = BigDecimal("250.50"),
                    previousPrice = BigDecimal("300.00"),
                    brand = "MM",
                    categoryId = "cat-1",
                    imageUrl = "https://shop.example/image.webp"
                )
            ),
            categories
        )

        assertEquals(
            "product_id,title,category,brand,selling_price,previous_price,is_active,image_url\n" +
                "\"own-1\",\"Blue Shirt\",\"Clothing\",\"MM\",\"250.50\",\"300.00\",\"true\",\"https://shop.example/image.webp\"\n",
            csv
        )
    }

    @Test
    fun quotesEmbeddedCommasAndQuotes() {
        val csv = OwnProductCatalogCsv.export(
            listOf(
                OwnProduct(
                    id = "p-1",
                    title = "Shirt, \"Premium\"",
                    sellingPrice = BigDecimal("10"),
                    brand = "A, B"
                )
            ),
            emptyList()
        )

        assertTrue(csv.contains("\"Shirt, \"\"Premium\"\"\""))
        assertTrue(csv.contains("\"A, B\""))
    }

    @Test
    fun neutralizesFormulaPrefixesAfterWhitespaceControlsAndBom() {
        listOf("=1+1", " +1", "\t@SUM(A1)", "\r-1", "\n=2", "\u0000+3", "\uFEFF=4").forEach {
            assertTrue(OwnProductCatalogCsv.cell(it).startsWith("\"'$it\""))
        }
    }

    @Test
    fun preservesTrustedNumericValuesAndOptionalFields() {
        assertEquals("\"-12.50\"", OwnProductCatalogCsv.cell("-12.50", protectFormula = false))
        val csv = OwnProductCatalogCsv.export(
            listOf(OwnProduct("p-2", "Item", BigDecimal("0"), previousPrice = null, imageUrl = null)),
            emptyList()
        )
        assertTrue(csv.contains("\"p-2\",\"Item\",\"\",\"\",\"0\",\"\",\"true\",\"\""))
    }

    @Test
    fun emptyExportContainsHeaderOnly() {
        assertEquals(
            "product_id,title,category,brand,selling_price,previous_price,is_active,image_url\n",
            OwnProductCatalogCsv.export(emptyList(), emptyList())
        )
    }
}
