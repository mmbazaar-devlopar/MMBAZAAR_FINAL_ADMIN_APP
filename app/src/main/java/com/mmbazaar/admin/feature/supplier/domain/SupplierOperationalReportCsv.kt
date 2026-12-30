package com.mmbazaar.admin.feature.supplier.domain

/**
 * Operational Supplier report. It deliberately contains no revenue, COD, commission,
 * cash, receivable, delivery-payer or SLA metric because those are not inferred here.
 *
 * A null orders list means the current principal has no order-report scope or the
 * order source was unavailable; it is not equivalent to zero orders.
 */
object SupplierOperationalReportCsv {
    fun toCsv(
        suppliers: List<SupplierProfile>,
        products: List<SupplierCatalogProduct>,
        orders: List<SupplierOrderQueueItem>?
    ): String {
        val supplierNames = suppliers.associate { it.id to it.name }
        val productBySupplier = products.groupBy { it.supplierId }
        val orderBySupplier = orders?.groupBy { it.supplierId }
        val rows = mutableListOf<List<String>>()
        rows += listOf(
            "Record Type", "Supplier", "Supplier ID", "Reference ID", "Status",
            "Product Count", "Active Products", "Active Out Of Stock",
            "Supplier Orders", "Unrecorded Tracking", "Not Ordered",
            "Processing", "Shipped", "Delivered", "Item Quantity", "Courier", "Tracking ID",
            "Product", "Brand", "Category", "Stock", "Purchase Price (BDT)", "Customer Price (BDT)", "Delivery Charge (BDT)"
        )
        rows += listOf(
            "SUMMARY", "", "", "", "Catalogue",
            products.size.toString(),
            products.count { it.active }.toString(),
            products.count { it.active && it.stock <= 0 }.toString(),
            orders?.size?.toString().orEmpty(),
            orders?.count { it.supplierStatus == "unrecorded" }?.toString().orEmpty(),
            orders?.count { it.supplierStatus == "not_ordered" }?.toString().orEmpty(),
            orders?.count { it.supplierStatus == "processing" }?.toString().orEmpty(),
            orders?.count { it.supplierStatus == "shipped" }?.toString().orEmpty(),
            orders?.count { it.supplierStatus == "delivered" }?.toString().orEmpty(),
            orders?.sumOf { it.itemQuantity }?.toString().orEmpty(),
            "", "", "", "", "", "", "", "", ""
        )

        suppliers.sortedBy { it.name.lowercase() }.forEach { supplier ->
            val supplierProducts = productBySupplier[supplier.id].orEmpty()
            val supplierOrders = orderBySupplier?.get(supplier.id)
            rows += listOf(
                "SUPPLIER",
                supplier.name,
                supplier.id,
                "",
                if (orders == null) "ORDER_DATA_UNAVAILABLE_OR_NOT_AUTHORIZED" else "AVAILABLE",
                supplierProducts.size.toString(),
                supplierProducts.count { it.active }.toString(),
                supplierProducts.count { it.active && it.stock <= 0 }.toString(),
                supplierOrders?.size?.toString() ?: if (orders == null) "" else "0",
                supplierOrders?.count { it.supplierStatus == "unrecorded" }?.toString() ?: if (orders == null) "" else "0",
                supplierOrders?.count { it.supplierStatus == "not_ordered" }?.toString() ?: if (orders == null) "" else "0",
                supplierOrders?.count { it.supplierStatus == "processing" }?.toString() ?: if (orders == null) "" else "0",
                supplierOrders?.count { it.supplierStatus == "shipped" }?.toString() ?: if (orders == null) "" else "0",
                supplierOrders?.count { it.supplierStatus == "delivered" }?.toString() ?: if (orders == null) "" else "0",
                supplierOrders?.sumOf { it.itemQuantity }?.toString() ?: if (orders == null) "" else "0",
                "", "", "", "", "", "", "", "", ""
            )
        }

        products.forEach { product ->
            rows += listOf(
                "PRODUCT",
                supplierNames[product.supplierId] ?: product.supplierId,
                product.supplierId,
                product.supplierProductId.ifBlank { product.id },
                if (product.active) "ACTIVE" else "INACTIVE",
                "1", "", if (product.active && product.stock <= 0) "1" else "0",
                "", "", "", "", "", "", "", "", "",
                product.title, product.brand, product.category, product.stock.toString(),
                product.purchasePrice.toString(), product.sellingPrice.toString(), product.deliveryCharge.toString()
            )
        }

        orders.orEmpty().forEach { order ->
            rows += listOf(
                "ORDER",
                order.supplierName,
                order.supplierId,
                order.orderId,
                order.supplierStatus,
                "", "", "", "1",
                if (order.supplierStatus == "unrecorded") "1" else "0",
                if (order.supplierStatus == "not_ordered") "1" else "0",
                if (order.supplierStatus == "processing") "1" else "0",
                if (order.supplierStatus == "shipped") "1" else "0",
                if (order.supplierStatus == "delivered") "1" else "0",
                order.itemQuantity.toString(),
                order.courier,
                order.trackingId,
                "", "", "", "", "", "", ""
            )
        }

        return "\uFEFF" + rows.joinToString("\r\n") { row ->
            row.joinToString(",") { value -> csvCell(value) }
        } + "\r\n"
    }

    private fun csvCell(value: String): String {
        val firstMeaningful = value.firstOrNull {
            !it.isWhitespace() && !it.isISOControl() && it != '\uFEFF'
        }
        val safe = if (firstMeaningful != null && firstMeaningful in FORMULA_PREFIXES) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@')
}