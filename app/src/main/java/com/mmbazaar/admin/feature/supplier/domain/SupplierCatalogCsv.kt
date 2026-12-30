package com.mmbazaar.admin.feature.supplier.domain

import java.util.Locale

/** CSV export for the Supplier-owned catalogue. Every cell is quoted and formula-safe. */
object SupplierCatalogCsv {
    fun toCsv(
        products: List<SupplierCatalogProduct>,
        supplierNames: Map<String, String>
    ): String {
        val rows = buildList {
            add(listOf(
                "Product ID", "Supplier", "Supplier Product ID", "Title", "Brand", "Category",
                "Purchase Price", "Selling Price", "Supplier Delivery Charge", "Stock",
                "Active", "Sizes", "Colors"
            ))
            products.forEach { product ->
                add(listOf(
                    product.id,
                    supplierNames[product.supplierId].orEmpty(),
                    product.supplierProductId,
                    product.title,
                    product.brand,
                    product.category,
                    String.format(Locale.US, "%.2f", product.purchasePrice),
                    String.format(Locale.US, "%.2f", product.sellingPrice),
                    String.format(Locale.US, "%.2f", product.deliveryCharge),
                    product.stock.toString(),
                    product.active.toString(),
                    product.sizes.joinToString("|"),
                    product.colors.joinToString("|")
                ))
            }
        }
        return "\uFEFF" + rows.joinToString("\r\n") { row ->
            row.joinToString(",") { csvCell(it) }
        } + "\r\n"
    }

    private fun csvCell(value: String): String {
        val firstMeaningful = value.firstOrNull {
            !it.isWhitespace() && !it.isISOControl() && it != '\uFEFF'
        }
        val safe = if (firstMeaningful != null && firstMeaningful in FORMULA_PREFIXES) "'$value" else value
        return "\"${safe.replace("\"", "\"\"")}\""
    }

    private val FORMULA_PREFIXES = setOf('=', '+', '-', '@')
}
