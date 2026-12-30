package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

/**
 * CSV cell encoding for spreadsheet consumers.
 *
 * Quoting protects CSV structure; the apostrophe prefix separately prevents
 * spreadsheet applications from evaluating untrusted text as a formula.
 */
internal object OwnOrdersCsv {
    fun cell(value: String, protectFormula: Boolean = true): String {
        val safeValue = if (protectFormula && startsWithFormulaTrigger(value)) {
            "'$value"
        } else {
            value
        }
        return "\"${safeValue.replace("\"", "\"\"")}\""
    }

    private fun startsWithFormulaTrigger(value: String): Boolean {
        val firstMeaningful = value.firstOrNull { character ->
            character !in IGNORED_PREFIX_CHARACTERS
        } ?: return false
        return firstMeaningful in FORMULA_TRIGGER_CHARACTERS
    }

    private val IGNORED_PREFIX_CHARACTERS = setOf(' ', '\t', '\r', '\n', '\u0000', '\uFEFF')
    private val FORMULA_TRIGGER_CHARACTERS = setOf('=', '+', '-', '@')
}
