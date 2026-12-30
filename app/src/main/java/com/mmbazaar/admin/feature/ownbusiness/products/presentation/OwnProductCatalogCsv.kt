package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory

/** CSV export for the already-loaded, filtered Own catalogue projection only. */
internal object OwnProductCatalogCsv {
    private val ignoredFormulaPrefix = setOf(' ', '\t', '\r', '\n', '\u0000', '\uFEFF')
    private val formulaTriggers = setOf('=', '+', '-', '@')

    fun export(
        products: List<OwnProduct>,
        categories: List<OwnProductCategory>
    ): String = buildString {
        appendLine("product_id,title,category,brand,selling_price,previous_price,is_active,image_url")
        products.forEach { product ->
            val category = categories.firstOrNull { it.id == product.categoryId }?.name.orEmpty()
            appendLine(
                listOf(
                    cell(product.id),
                    cell(product.title),
                    cell(category),
                    cell(product.brand),
                    cell(product.sellingPrice.toPlainString(), protectFormula = false),
                    cell(product.previousPrice?.toPlainString().orEmpty(), protectFormula = false),
                    cell(product.isActive.toString(), protectFormula = false),
                    cell(product.imageUrl.orEmpty())
                ).joinToString(",")
            )
        }
    }

    internal fun cell(value: String, protectFormula: Boolean = true): String {
        val firstMeaningful = value.firstOrNull { it !in ignoredFormulaPrefix }
        val safeValue = if (firstMeaningful != null && firstMeaningful in formulaTriggers) "'$value" else value
        return "\"" + safeValue.replace("\"", "\"\"") + "\""
    }
}
