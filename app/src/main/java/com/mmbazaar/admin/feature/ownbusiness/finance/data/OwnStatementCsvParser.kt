package com.mmbazaar.admin.feature.ownbusiness.finance.data

import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementCsvRow
import java.math.BigDecimal
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.time.OffsetDateTime

data class ParsedOwnStatementCsv(
    val sourceSha256: String,
    val rows: List<OwnStatementCsvRow>
)

/**
 * Strict, dependency-free parser for the MM BAZAAR statement CSV contract.
 * Required headers: external_reference, amount. Optional: posted_at, description.
 */
object OwnStatementCsvParser {
    const val MAX_FILE_BYTES = 5 * 1024 * 1024
    const val MAX_ROWS = 5_000
    private const val MAX_COLUMNS = 20

    fun parse(bytes: ByteArray): ParsedOwnStatementCsv {
        require(bytes.isNotEmpty()) { "CSV ফাইল খালি।" }
        require(bytes.size <= MAX_FILE_BYTES) { "CSV ফাইল সর্বোচ্চ ৫ MB হতে পারবে।" }
        val text = String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF")
        val records = readRecords(text)
        require(records.isNotEmpty()) { "CSV header পাওয়া যায়নি।" }

        val headers = records.first().map { it.trim().lowercase() }
        require(headers.size <= MAX_COLUMNS) { "CSV-তে সর্বোচ্চ ২০টি column অনুমোদিত।" }
        require(headers.distinct().size == headers.size) { "CSV header duplicate আছে।" }
        val referenceIndex = headers.indexOf("external_reference")
        val amountIndex = headers.indexOf("amount")
        val postedIndex = headers.indexOf("posted_at")
        val descriptionIndex = headers.indexOf("description")
        require(referenceIndex >= 0 && amountIndex >= 0) {
            "CSV-তে external_reference ও amount header বাধ্যতামূলক।"
        }
        require(records.size - 1 in 1..MAX_ROWS) {
            "CSV-তে ১ থেকে ৫,০০০টি transaction row থাকতে হবে।"
        }

        val parsed = records.drop(1).mapIndexed { index, fields ->
            require(fields.size == headers.size) {
                "CSV row " + (index + 2) + "-এ column সংখ্যা header-এর সঙ্গে মিলছে না।"
            }
            val reference = fields[referenceIndex].trim()
            val amountText = fields[amountIndex].trim()
            val postedAt = if (postedIndex >= 0) fields[postedIndex].trim().ifBlank { null } else null
            val description = if (descriptionIndex >= 0) fields[descriptionIndex].trim() else ""
            require(reference.isNotBlank() && reference.length <= 200) {
                "CSV row " + (index + 2) + "-এ valid external_reference নেই।"
            }
            require(amountText.matches(Regex("[0-9]+(?:\\.[0-9]{1,2})?"))) {
                "CSV row " + (index + 2) + "-এ amount অবশ্যই positive decimal (সর্বোচ্চ ২ দশমিক) হতে হবে।"
            }
            val amount = BigDecimal(amountText)
            require(amount > BigDecimal.ZERO) { "CSV row " + (index + 2) + "-এ amount শূন্যের বেশি হতে হবে।" }
            require(description.length <= 2_000) { "CSV row " + (index + 2) + "-এর description ২,০০০ অক্ষরের বেশি।" }
            if (postedAt != null) {
                require(postedAt.matches(Regex("\\d{4}-\\d{2}-\\d{2}T.*"))) {
                    "CSV row " + (index + 2) + "-এর posted_at ISO-8601 timestamp হতে হবে।"
                }
                require(runCatching { OffsetDateTime.parse(postedAt) }.isSuccess) {
                    "CSV row " + (index + 2) + "-এর posted_at timestamp invalid।"
                }
            }
            val rowNumber = index + 2
            val canonical = listOf(rowNumber.toString(), reference, postedAt.orEmpty(), description, amount.toPlainString())
                .joinToString("\u001f")
            OwnStatementCsvRow(
                rowNumber = rowNumber,
                rowFingerprint = digest("MD5", canonical.toByteArray(StandardCharsets.UTF_8)),
                externalReference = reference,
                postedAt = postedAt,
                description = description,
                amount = amount
            )
        }
        return ParsedOwnStatementCsv(digest("SHA-256", bytes), parsed)
    }

    private fun readRecords(input: String): List<List<String>> {
        val records = mutableListOf<List<String>>()
        var fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var afterQuote = false
        var index = 0
        while (index < input.length) {
            val char = input[index]
            when {
                quoted && char == '"' && index + 1 < input.length && input[index + 1] == '"' -> {
                    field.append('"')
                    index++
                }
                char == '"' && !quoted && field.isEmpty() && !afterQuote -> quoted = true
                char == '"' && quoted -> {
                    quoted = false
                    afterQuote = true
                }
                char == ',' && !quoted -> {
                    fields.add(field.toString())
                    field.setLength(0)
                    afterQuote = false
                }
                (char == '\n' || char == '\r') && !quoted -> {
                    fields.add(field.toString())
                    field.setLength(0)
                    afterQuote = false
                    if (fields.any { it.isNotBlank() }) records.add(fields)
                    fields = mutableListOf()
                    if (char == '\r' && index + 1 < input.length && input[index + 1] == '\n') index++
                }
                afterQuote && char != ' ' && char != '\t' -> {
                    throw IllegalArgumentException("CSV quoted field-এর পরে unexpected character আছে।")
                }
                else -> field.append(char)
            }
            require(field.length <= 8_192) { "CSV field অত্যধিক বড়।" }
            index++
        }
        require(!quoted) { "CSV-তে unclosed quoted field আছে।" }
        fields.add(field.toString())
        if (fields.any { it.isNotBlank() }) records.add(fields)
        return records
    }

    private fun digest(algorithm: String, bytes: ByteArray): String =
        MessageDigest.getInstance(algorithm).digest(bytes).joinToString("") { "%02x".format(it) }
}
