package com.mmbazaar.admin.feature.resellerbusiness.settlement.presentation

import android.content.Context
import android.graphics.Color
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.resellerbusiness.settlement.domain.ResellerSettlementOverview
import java.math.BigDecimal
import java.text.DecimalFormat

class ResellerSettlementView(
    context: Context,
    private val reload: () -> Unit
) : ScrollView(context) {
    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val status = TextView(context).apply { textSize = 13f }
    private val money = DecimalFormat("#,##0.00")

    init {
        setFillViewport(true)
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার সেটেলমেন্ট লেজার"
            textSize = 21f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        body.addView(TextView(context).apply {
            text = "শুধু Finance অনুমোদিত read-only snapshot। এই স্ক্রিন payable confirm, payout create বা টাকা transfer করে না।"
            textSize = 13f
            setTextColor(AdminDesignTokens.light.textSecondary)
            setPadding(0, dp(6), 0, dp(10))
        })
        body.addView(status)
        body.addView(Button(context).apply {
            text = "রিফ্রেশ"; isAllCaps = false
            setOnClickListener { reload() }
        })
    }

    fun render(state: ResellerSettlementState) {
        status.text = when {
            state.loading -> "সেটেলমেন্ট তথ্য লোড হচ্ছে…"
            state.error != null -> state.error
            else -> state.message.orEmpty()
        }
        val overview = state.overview ?: return
        while (body.childCount > 4) body.removeViewAt(3)
        body.addView(metric("Confirmed payable", overview.confirmedPayableTotal))
        body.addView(metric("Outstanding confirmed payable", overview.outstandingConfirmedPayableTotal))
        body.addView(metric("Recorded payout", overview.payoutRecordedTotal))
        body.addView(TextView(context).apply {
            text = "রিসেলারভিত্তিক হিসাব"
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(AdminDesignTokens.light.textPrimary)
            setPadding(0, dp(16), 0, dp(8))
        })
        if (overview.resellers.isEmpty()) {
            body.addView(TextView(context).apply {
                text = "এখনও কোনো payable বা payout record নেই।"
                setTextColor(AdminDesignTokens.light.textSecondary)
            })
        }
        overview.resellers.forEach { row ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(Color.WHITE)
            }
            card.addView(TextView(context).apply {
                text = row.businessName + (if (row.phone.isBlank()) "" else " · " + row.phone)
                textSize = 15f
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setTextColor(AdminDesignTokens.light.textPrimary)
            })
            card.addView(TextView(context).apply {
                text = "Confirmed payable: ৳${money.format(row.confirmedPayableTotal)}" +
                    "\nAllocated to payable: ৳${money.format(row.allocatedToConfirmedPayables)}" +
                    "\nOutstanding: ৳${money.format(row.outstandingConfirmedPayable)}" +
                    "\nRecorded payout: ৳${money.format(row.payoutRecordedTotal)}" +
                    "\nPayout not allocated: ৳${money.format(row.payoutUnallocatedTotal)}" +
                    "\nUnconfirmed margin snapshot (not payable): ৳${money.format(row.unconfirmedMarginSnapshotTotal)}" +
                    (if (row.overallocatedConfirmedPayable > BigDecimal.ZERO)
                        "\nAllocation exceeds payable: ৳${money.format(row.overallocatedConfirmedPayable)}"
                    else "")
                textSize = 13f
                setTextColor(AdminDesignTokens.light.textSecondary)
                setPadding(0, dp(6), 0, 0)
            })
            body.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
        body.addView(TextView(context).apply {
            text = "Payable records: ${overview.payableRecordCount}" +
                (if (overview.payablesTruncated) " · সর্বশেষ ৫০০টি দেখানো হয়েছে" else "") +
                "\nPayout records: ${overview.payoutRecordCount}" +
                (if (overview.payoutsTruncated) " · সর্বশেষ ৫০০টি দেখানো হয়েছে" else "") +
                "\nGenerated: ${overview.generatedAt}"
            textSize = 12f
            setTextColor(AdminDesignTokens.light.textSecondary)
            setPadding(0, dp(12), 0, 0)
        })

        body.addView(TextView(context).apply {
            text = "সাম্প্রতিক payable records"
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(AdminDesignTokens.light.textPrimary)
            setPadding(0, dp(16), 0, dp(8))
        })
        overview.payables.take(40).forEach { payable ->
            body.addView(TextView(context).apply {
                text = "Order ${payable.orderId} · ${if (payable.payableConfirmed) "CONFIRMED" else "UNCONFIRMED"}" +
                    "\nSnapshot: ৳${money.format(payable.marginSnapshotAmount)} · Allocated: ৳${money.format(payable.allocatedAmount)}" +
                    "\nRemaining: ৳${money.format(payable.remainingAmount)}" +
                    (if (payable.note.isBlank()) "" else "\nNote: ${payable.note}") +
                    "\nRecord: ${payable.id}"
                textSize = 12f
                setTextColor(AdminDesignTokens.light.textSecondary)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setBackgroundColor(Color.WHITE)
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
        }
        body.addView(TextView(context).apply {
            text = "সাম্প্রতিক payout records"
            textSize = 17f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            setTextColor(AdminDesignTokens.light.textPrimary)
            setPadding(0, dp(16), 0, dp(8))
        })
        overview.payouts.take(40).forEach { payout ->
            body.addView(TextView(context).apply {
                text = "৳${money.format(payout.amount)} · ${payout.method.ifBlank { "Method not specified" }}" +
                    "\nReference: ${payout.transactionReference.ifBlank { "Not provided" }}" +
                    "\nAllocated: ৳${money.format(payout.allocatedAmount)} · Unallocated: ৳${money.format(payout.unallocatedAmount)}" +
                    "\nPaid at: ${payout.paidAt}" +
                    (if (payout.note.isBlank()) "" else "\nNote: ${payout.note}") +
                    "\nPayout ID: ${payout.id}"
                textSize = 12f
                setTextColor(AdminDesignTokens.light.textSecondary)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                setBackgroundColor(Color.WHITE)
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(5) })
        }

        if (overview.payables.any { !it.payableConfirmed }) {
            body.addView(TextView(context).apply {
                text = "Pending policy/owner confirmation: unconfirmed margin snapshots are excluded from outstanding payable totals."
                textSize = 12f
                setTextColor(AdminDesignTokens.light.textSecondary)
                setPadding(0, dp(8), 0, 0)
            })
        }
    }

    private fun metric(title: String, value: BigDecimal) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(12), dp(10), dp(12), dp(10))
        setBackgroundColor(Color.WHITE)
        addView(TextView(context).apply {
            text = title; textSize = 12f
            setTextColor(AdminDesignTokens.light.textSecondary)
        })
        addView(TextView(context).apply {
            text = "৳" + money.format(value); textSize = 19f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
    }.also { it.layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) } }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
