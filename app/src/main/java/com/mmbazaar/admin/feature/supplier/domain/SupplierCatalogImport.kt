package com.mmbazaar.admin.feature.supplier.domain

data class SupplierCatalogImportRow(
    val rowNumber: Int,
    val supplierProductId: String,
    val title: String,
    val brand: String,
    val category: String,
    val purchasePrice: String,
    val sellingPrice: String?,
    val stock: String,
    val imageUrl: String,
    val description: String,
    val sizes: List<String>,
    val colors: List<String>
)

data class SupplierCatalogImportBatch(
    val id: String,
    val supplierId: String,
    val sourceFileName: String,
    val status: String,
    val rowCount: Int,
    val readyCount: Int,
    val invalidCount: Int,
    val importedCount: Int,
    val duplicateCount: Int,
    val createdBy: String,
    val reviewedBy: String,
    val reviewReason: String,
    val reviewedAt: String?,
    val createdAt: String
)

data class SupplierCatalogImportRowResult(
    val id: String,
    val rowNumber: Int,
    val supplierProductId: String,
    val title: String,
    val status: String,
    val existingProductId: String?,
    val importedProductId: String?,
    val validationErrors: List<String>
)

data class SupplierCatalogImportBatchDetail(
    val batch: SupplierCatalogImportBatch,
    val rows: List<SupplierCatalogImportRowResult>
)

data class SupplierCatalogCsvParseResult(
    val rows: List<SupplierCatalogImportRow>,
    val headers: List<String>
)

/** Bounded CSV reader for the Supplier catalogue import contract. */
object SupplierCatalogImportCsv {
    private const val MAX_ROWS = 500
    private const val MAX_COLUMNS = 32
    private const val MAX_CELL_LENGTH = 4000

    fun parse(source: String): SupplierCatalogCsvParseResult {
        val records = parseRecords(source.removePrefix("\uFEFF"))
            .filterIndexed { index, row -> index == 0 || row.any { it.isNotBlank() } }
        require(records.size >= 2) { "CSV-তে header এবং অন্তত একটি product row থাকতে হবে।" }
        require(records.size - 1 <= MAX_ROWS) { "একটি import batch-এ সর্বোচ্চ ৫০০টি product row গ্রহণযোগ্য।" }
        val headers = records.first().map(::normalizeHeader)
        require(headers.size <= MAX_COLUMNS) { "CSV-তে সর্বোচ্চ ৩২টি column গ্রহণযোগ্য।" }
        val required = listOf("supplier_product_id", "title", "purchase_price", "stock")
        val missing = required.filter { it !in headers }
        require(missing.isEmpty()) { "প্রয়োজনীয় CSV column অনুপস্থিত: ${missing.joinToString()}" }
        val index = headers.withIndex().associate { it.value to it.index }
        fun value(row: List<String>, key: String): String =
            index[key]?.let { row.getOrNull(it).orEmpty().trim() }.orEmpty()
        val rows = records.drop(1).mapIndexed { offset, row ->
            require(row.size <= MAX_COLUMNS) { "CSV row ${offset + 2}-এ column limit অতিক্রম করেছে।" }
            row.forEach { require(it.length <= MAX_CELL_LENGTH) { "CSV row ${offset + 2}-এ cell length limit অতিক্রম করেছে।" } }
            SupplierCatalogImportRow(
                rowNumber = offset + 2,
                supplierProductId = value(row, "supplier_product_id"),
                title = value(row, "title"),
                brand = value(row, "brand"),
                category = value(row, "category"),
                purchasePrice = value(row, "purchase_price"),
                sellingPrice = value(row, "selling_price").ifBlank { null },
                stock = value(row, "stock"),
                imageUrl = value(row, "image_url"),
                description = value(row, "description"),
                sizes = splitOptions(value(row, "sizes")),
                colors = splitOptions(value(row, "colors"))
            )
        }
        return SupplierCatalogCsvParseResult(rows, records.first())
    }

    fun templateCsv(): String = "\uFEFF" + listOf(
        listOf("supplier_product_id", "title", "brand", "category", "purchase_price",
            "selling_price", "stock", "image_url", "description", "sizes", "colors"),
        listOf("SUP-001", "Sample product", "Brand", "Category", "100.00",
            "125.00", "10", "https://example.com/product.jpg", "Description", "S|M|L", "Black|White")
    ).joinToString("\r\n") { row -> row.joinToString(",") { csvCell(it) } } + "\r\n"

    private fun parseRecords(source: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var afterQuote = false
        var index = 0
        while (index < source.length) {
            val char = source[index]
            when {
                quoted && char == '"' && source.getOrNull(index + 1) == '"' -> {
                    cell.append('"')
                    index++
                }
                char == '"' && !quoted && cell.isEmpty() -> {
                    quoted = true
                    afterQuote = false
                }
                char == '"' && quoted -> {
                    quoted = false
                    afterQuote = true
                }
                char == ',' && !quoted -> {
                    row += cell.toString()
                    cell.setLength(0)
                    afterQuote = false
                }
                (char == '\n' || char == '\r') && !quoted -> {
                    row += cell.toString()
                    cell.setLength(0)
                    if (row.any { it.isNotBlank() }) records += row
                    row = mutableListOf()
                    afterQuote = false
                    if (char == '\r' && source.getOrNull(index + 1) == '\n') index++
                }
                afterQuote && !char.isWhitespace() -> {
                    throw IllegalArgumentException("CSV-তে closing quote-এর পরে অতিরিক্ত character আছে।")
                }
                else -> cell.append(char)
            }
            index++
        }
        require(!quoted) { "CSV-তে closing quote পাওয়া যায়নি।" }
        row += cell.toString()
        if (row.any { it.isNotBlank() }) records += row
        return records
    }

    private fun normalizeHeader(value: String): String = value.trim().lowercase()
        .replace(Regex("[^a-z0-9]+"), "_").trim('_')

    private fun splitOptions(value: String): List<String> =
        value.split('|', ';').map(String::trim).filter(String::isNotBlank).distinct().take(100)

    private fun csvCell(value: String): String =
        "\"${value.replace("\"", "\"\"")}\""
}
