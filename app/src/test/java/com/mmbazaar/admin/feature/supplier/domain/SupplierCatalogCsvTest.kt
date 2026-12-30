package com.mmbazaar.admin.feature.supplier.domain

import org.junit.Assert.assertTrue
import org.junit.Test

class SupplierCatalogCsvTest {
    private fun product(
        title: String = "Product, One",
        brand: String = "Brand",
        category: String = "Category",
        sizes: List<String> = listOf("S", "M"),
        colors: List<String> = listOf("Black", "Blue")
    ) = SupplierCatalogProduct(
        id = "product-1",
        supplierId = "supplier-1",
        supplierProductId = "external-1",
        title = title,
        brand = brand,
        category = category,
        purchasePrice = 10.0,
        sellingPrice = 12.5,
        deliveryCharge = 2.0,
        stock = 7,
        imageUrl = "",
        active = true,
        sizes = sizes,
        colors = colors
    )

    @Test
    fun exportQuotesFieldsAndUsesStableDecimalFormatting() {
        val csv = SupplierCatalogCsv.toCsv(listOf(product()), mapOf("supplier-1" to "Supplier, One"))

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"Supplier, One\""))
        assertTrue(csv.contains("\"Product, One\""))
        assertTrue(csv.contains("\"10.00\",\"12.50\",\"2.00\""))
        assertTrue(csv.contains("\"S|M\",\"Black|Blue\""))
    }

    @Test
    fun exportNeutralizesFormulaAfterWhitespaceControlAndBomPrefixes() {
        val csv = SupplierCatalogCsv.toCsv(
            listOf(
                product(title = " \t=HYPERLINK(\"https://example.invalid\",\"x\")"),
                product(title = "\u0001+SUM(1,1)", brand = "\uFEFF@cmd")
            ),
            mapOf("supplier-1" to "Supplier")
        )

        assertTrue(csv.contains("\"' \t=HYPERLINK("))
        assertTrue(csv.contains("\"'\u0001+SUM(1,1)\""))
        assertTrue(csv.contains("\"'\uFEFF@cmd\""))
    }

    @Test
    fun exportEscapesEmbeddedQuotes() {
        val csv = SupplierCatalogCsv.toCsv(
            listOf(product(title = "A \"quoted\" product")),
            emptyMap()
        )

        assertTrue(csv.contains("\"A \"\"quoted\"\" product\""))
    }
}
