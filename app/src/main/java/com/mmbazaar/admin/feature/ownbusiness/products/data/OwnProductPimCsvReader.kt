package com.mmbazaar.admin.feature.ownbusiness.products.data

import java.nio.charset.StandardCharsets

/** Strict bounded CSV reader for Own PIM attribute imports. */
class OwnProductPimCsvReader {
    data class ParsedCsv(
        val headers: List<String>,
        val rows: List<Map<String, String>>
    )

    fun read(bytes: ByteArray): ParsedCsv {
        require(bytes.isNotEmpty()) { "CSV file খালি।" }
        require(bytes.size <= MAX_BYTES) { "CSV file ৫ MB-এর বেশি হতে পারবে না।" }
        var source = String(bytes, StandardCharsets.UTF_8)
        if (source.startsWith("\uFEFF")) source = source.drop(1)
        val records = parseRecords(source)
        require(records.isNotEmpty()) { "CSV header পাওয়া যায়নি।" }
        val headers = records.first().map(String::trim)
        require(headers.size in 2..MAX_COLUMNS) { "CSV-তে ২–১০০টি column থাকতে হবে।" }
        require(headers.all(String::isNotBlank)) { "CSV header ফাঁকা রাখা যাবে না।" }
        require(headers.distinct().size == headers.size) { "CSV header duplicate পাওয়া গেছে।" }
        require(headers.first().equals("product_id", ignoreCase = true)) {
            "প্রথম column-এর নাম product_id হতে হবে।"
        }
        val rows = records.drop(1).filter { row -> row.any(String::isNotBlank) }
        require(rows.isNotEmpty()) { "CSV-তে data row নেই।" }
        require(rows.size <= MAX_ROWS) { "এক batch-এ সর্বোচ্চ ১০০টি product row import করা যাবে।" }
        return ParsedCsv(
            headers = headers.mapIndexed { index, header ->
                if (index == 0) "product_id" else header
            },
            rows = rows.mapIndexed { index, cells ->
                require(cells.size == headers.size) {
                    "CSV row ${index + 2}-এ column count header-এর সঙ্গে মেলেনি।"
                }
                headers.mapIndexed { column, header -> header to cells[column].trim() }.toMap()
            }
        )
    }

    private fun parseRecords(source: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var index = 0
        while (index < source.length) {
            val char = source[index]
            when {
                quoted && char == '"' && index + 1 < source.length && source[index + 1] == '"' -> {
                    cell.append('"')
                    index++
                }
                char == '"' -> quoted = !quoted
                char == ',' && !quoted -> {
                    row.add(cell.toString())
                    cell.setLength(0)
                }
                (char == '\n' || char == '\r') && !quoted -> {
                    row.add(cell.toString())
                    cell.setLength(0)
                    records.add(row)
                    row = mutableListOf()
                    if (char == '\r' && index + 1 < source.length && source[index + 1] == '\n') index++
                }
                else -> cell.append(char)
            }
            require(cell.length <= MAX_CELL_CHARS) { "CSV cell ১০,০০০ অক্ষরের বেশি হতে পারবে না।" }
            index++
        }
        require(!quoted) { "CSV-তে unclosed quoted field পাওয়া গেছে।" }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            records.add(row)
        }
        return records
    }

    private companion object {
        const val MAX_BYTES = 5 * 1024 * 1024
        const val MAX_ROWS = 1000
        const val MAX_COLUMNS = 100
        const val MAX_CELL_CHARS = 10_000
    }
}
