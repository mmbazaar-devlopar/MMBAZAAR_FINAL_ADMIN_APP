package com.mmbazaar.admin.feature.supplier.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SupplierOperationalReportCsvTest {
    private fun supplier(name: String = "Supplier One") = SupplierProfile(
        id = "supplier-1",
        name = name,
        phone = "",
        whatsapp = "",
        address = "",
        apiEndpoint = "",
        integrationKey = "manual",
        businessRulesStatus = "unconfigured",
        pricingMode = "manual",
        profitPercent = 0.0,
        deliveryCostMode = "unconfigured",
        settlementMode = "unconfigured",
        automationEnabled = false
    )

    private fun product(active: Boolean, stock: Int) = SupplierCatalogProduct(
        id = "product-1",
        supplierId = "supplier-1",
        supplierProductId = "external-1",
        title = "Product, One",
        brand = "Brand",
        category = "Category",
        purchasePrice = 10.0,
        sellingPrice = 12.0,
        deliveryCharge = 0.0,
        stock = stock,
        imageUrl = "",
        active = active,
        sizes = emptyList(),
        colors = emptyList()
    )

    private fun order(status: String) = SupplierOrderQueueItem(
        orderId = "order-1",
        supplierId = "supplier-1",
        supplierName = "Supplier One",
        supplierWhatsapp = "",
        supplierOrderId = "",
        supplierStatus = status,
        courier = "Courier, Ltd",
        trackingId = "TRACK-1",
        note = "",
        updatedAt = "",
        customerName = "Customer",
        customerPhone = "01700000000",
        customerAddress = "Address",
        orderStatus = "processing",
        orderCreatedAt = "2026-12-30",
        items = listOf(SupplierOrderLine("Product, One", 2))
    )

    @Test
    fun reportSeparatesCatalogueAndSupplierOrderOperationalCounts() {
        val csv = SupplierOperationalReportCsv.toCsv(
            suppliers = listOf(supplier()),
            products = listOf(product(active = true, stock = 0), product(active = false, stock = 9)),
            orders = listOf(order("unrecorded"), order("delivered"))
        )

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("\"SUMMARY\""))
        assertTrue(csv.contains("\"2\",\"1\",\"1\",\"2\",\"1\""))
        assertTrue(csv.contains("\"SUPPLIER\",\"Supplier One\""))
        assertTrue(csv.contains("\"PRODUCT\""))
        assertTrue(csv.contains("\"Product, One\""))
        assertTrue(csv.contains("\"Category\""))
        assertTrue(csv.contains("\"10.0\",\"12.0\",\"0.0\""))
        assertTrue(csv.contains("\"ORDER\""))
        assertTrue(csv.contains("\"Courier, Ltd\""))
        assertFalse(csv.contains("CUSTOMER"))
        assertFalse(csv.contains("Revenue"))
        assertFalse(csv.contains("Cash Received"))
        assertFalse(csv.contains("COD"))
        assertFalse(csv.contains("Commission"))
    }

    @Test
    fun unavailableOrderScopeIsNotExportedAsZeroOrders() {
        val csv = SupplierOperationalReportCsv.toCsv(
            suppliers = listOf(supplier()),
            products = emptyList(),
            orders = null
        )

        assertTrue(csv.contains("ORDER_DATA_UNAVAILABLE_OR_NOT_AUTHORIZED"))
        assertFalse(csv.contains("\"0\",\"0\",\"0\",\"0\",\"0\",\"0\""))
    }

    @Test
    fun formulaLeadingSupplierNamesAreNeutralizedAndQuoted() {
        val csv = SupplierOperationalReportCsv.toCsv(
            suppliers = listOf(supplier(" \t=HYPERLINK(\"https://example.invalid\",\"x\")")),
            products = emptyList(),
            orders = emptyList()
        )

        assertTrue(csv.contains("'\u0020\t=HYPERLINK("))
        assertTrue(csv.contains("\"\"https://example.invalid\"\""))
    }
}