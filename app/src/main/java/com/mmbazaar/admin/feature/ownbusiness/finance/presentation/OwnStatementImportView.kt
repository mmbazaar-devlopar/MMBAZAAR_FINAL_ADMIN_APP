package com.mmbazaar.admin.feature.ownbusiness.finance.presentation

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementImport
import java.text.NumberFormat
import java.util.Locale

/** Full-page Own Finance statement import and review surface. */
class OwnStatementImportView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun back()
        fun pickFile()
        fun importFile(bytes: ByteArray, fileName: String, channel: String, provider: String, accountReference: String)
        fun loadImport(importId: String)
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(20), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = text("", 13f, MUTED)
    private val fileLabel = text("কোনো CSV ফাইল নির্বাচন করা হয়নি।", 13f, MUTED)
    private val provider = input("Bank / Wallet / Courier provider")
    private val account = input("Account / merchant reference (ঐচ্ছিক)")
    private val channel = Spinner(context).apply {
        adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("Bank", "Mobile wallet", "COD courier")
        )
    }
    private val importId = input("Existing import ID দিয়ে history খুলুন")
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var selectedBytes: ByteArray? = null
    private var selectedFileName: String = ""

    init {
        isFillViewport = true
        body.addView(button("← Finance-এ ফিরে যান") { actions.back() }, spaced())
        body.addView(text("OWN BUSINESS / FINANCE", 11f, MUTED, true), spaced())
        body.addView(text("Statement Import & Reconciliation", 24f, INK, true), spaced())
        body.addView(text(
            "CSV statement import কেবল immutable source ও review candidate তৈরি করে। কোনো collection স্বয়ংক্রিয়ভাবে settled হয় না।",
            13f, MUTED
        ), spaced())
        body.addView(status, spaced())
        body.addView(text("Settlement channel", 14f, INK, true), spaced())
        body.addView(channel, spaced())
        body.addView(provider, spaced())
        body.addView(account, spaced())
        body.addView(button("CSV ফাইল নির্বাচন করুন") { actions.pickFile() }, spaced())
        body.addView(fileLabel, spaced())
        body.addView(button("Statement import করুন") {
            val bytes = selectedBytes ?: return@button
            val providerValue = provider.text.toString().trim()
            if (providerValue.isBlank()) {
                provider.error = "Provider লিখুন।"
                return@button
            }
            actions.importFile(
                bytes,
                selectedFileName,
                when (channel.selectedItemPosition) {
                    1 -> "mobile_wallet"
                    2 -> "cod_courier"
                    else -> "bank"
                },
                providerValue,
                account.text.toString().trim()
            )
        }, spaced())
        body.addView(text("আগের import history", 18f, INK, true), spaced())
        body.addView(importId, spaced())
        body.addView(button("Import ID খুলুন") {
            val id = importId.text.toString().trim()
            if (id.isBlank()) importId.error = "Import ID লিখুন।" else actions.loadImport(id)
        }, spaced())
        body.addView(rows, spaced())
        addView(body)
    }

    fun setSelectedFile(bytes: ByteArray, fileName: String) {
        selectedBytes = bytes
        selectedFileName = fileName
        fileLabel.text = "$fileName • ${bytes.size} bytes • CSV"
        status.text = "ফাইল নির্বাচন করা হয়েছে। Import করার আগে channel ও provider নিশ্চিত করুন।"
    }

    fun render(state: OwnFinanceState) {
        status.text = when {
            state.statementImportLoading -> "Statement import / history লোড হচ্ছে…"
            state.statementImportError != null -> state.statementImportError
            state.statementImportNotice != null -> state.statementImportNotice
            state.statementImport != null -> "Import ${state.statementImport.importId} • ${state.statementImport.importedRowCount}টি row"
            else -> "প্রথমে normalized CSV নির্বাচন করুন।"
        }
        status.setTextColor(if (state.statementImportError != null) DANGER else MUTED)
        renderImport(state.statementImport)
    }

    private fun renderImport(imported: OwnStatementImport?) {
        rows.removeAllViews()
        if (imported == null) return
        val money = NumberFormat.getCurrencyInstance(Locale("bn", "BD"))
        val matched = imported.rows.count { it.matchStatus == "matched_candidate" }
        val ambiguous = imported.rows.count { it.matchStatus == "ambiguous" }
        val variance = imported.rows.count { it.matchStatus == "amount_variance" }
        val unmatched = imported.rows.count { it.matchStatus == "unmatched" }
        rows.addView(text(
            "Provider: ${imported.provider}\nAccount: ${imported.accountReference.ifBlank { "—" }}\nFile: ${imported.sourceFileName}\nSHA-256: ${imported.sourceSha256}\nRows: ${imported.importedRowCount}\nCandidates: $matched • Ambiguous: $ambiguous • Variance: $variance • Unmatched: $unmatched",
            12f, INK
        ).apply {
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), AdminDesignTokens.light.border)
            }
        }, spaced())
        imported.rows.forEach { row ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(13), dp(11), dp(13), dp(11))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(12).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(text(
                "Row ${row.rowNumber} • ${money.format(row.amount)} • ${statusLabel(row.matchStatus)}",
                14f, INK, true
            ))
            card.addView(text("Reference: ${row.externalReference}", 12f, MUTED))
            if (row.postedAt.isNotBlank()) card.addView(text("Posted: ${row.postedAt}", 11f, MUTED))
            if (row.description.isNotBlank()) card.addView(text(row.description, 11f, MUTED))
            if (row.candidateCollectionId != null) {
                card.addView(text(
                    "Candidate collection: ${row.candidateCollectionId}\nRemaining: ${row.candidateRemainingAmount?.let { money.format(it) } ?: "—"}",
                    11f, AdminDesignTokens.Status.warning
                ))
            }
            if (row.matchNote.isNotBlank()) card.addView(text(row.matchNote, 11f, MUTED))
            rows.addView(card, spaced())
        }
        rows.addView(text(
            "পরবর্তী ধাপ: finance operator বিদ্যমান settlement form-এ actual received amount, fee ও selected collection allocation নিশ্চিত করবেন। এই screen কোনো allocation বা payment posting করে না।",
            12f, AdminDesignTokens.Status.warning
        ), spaced())
    }

    private fun statusLabel(value: String): String = when (value) {
        "matched_candidate" -> "Review candidate"
        "ambiguous" -> "Ambiguous"
        "amount_variance" -> "Amount variance"
        else -> "Unmatched"
    }

    private fun input(hintText: String) = EditText(context).apply {
        hint = hintText
        setSingleLine(true)
        textSize = 14f
    }

    private fun button(value: String, action: () -> Unit) = Button(context).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
