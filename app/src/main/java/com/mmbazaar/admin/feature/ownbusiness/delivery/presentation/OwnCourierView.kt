package com.mmbazaar.admin.feature.ownbusiness.delivery.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourier
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierCoverage
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierCoverageDraft
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierDraft
import java.math.BigDecimal

class OwnCourierView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun onReload()
        fun onLoadPerformance()
        fun onSaveCourier(courierId: String?, draft: OwnCourierDraft)
        fun onTransitionCourier(courierId: String, targetStatus: String, reason: String)
        fun onSaveCoverage(courierId: String, coverageId: String?, draft: OwnCourierCoverageDraft)
        fun onTransitionCoverage(courierId: String, coverageId: String, targetStatus: String, reason: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(28))
        setBackgroundColor(0xFFF6F8FC.toInt())
    }
    private val status = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val performanceRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var latestState = OwnCourierState()

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, MUTED))
        content.addView(label(context.getString(R.string.own_courier_title), 26f, INK, true), spaced())
        content.addView(label(context.getString(R.string.own_courier_intro), 13f, MUTED), spaced())
        content.addView(status, spaced())
        content.addView(button(context.getString(R.string.own_courier_refresh)) { actions.onReload() }, spaced())
        content.addView(button(context.getString(R.string.own_courier_add)) { showCourierEditor(null) }, spaced())
        content.addView(button(context.getString(R.string.own_courier_performance)) { actions.onLoadPerformance() }, spaced())
        content.addView(rows, spaced())
        content.addView(performanceRows, spaced())
        addView(content)
    }

    fun render(state: OwnCourierState) {
        latestState = state
        status.text = when {
            state.loading -> context.getString(R.string.own_courier_loading)
            state.saving -> context.getString(R.string.own_courier_saving)
            state.error != null -> context.getString(R.string.own_courier_error, state.error)
            state.notice != null -> state.notice
            state.couriers.isEmpty() -> context.getString(R.string.own_courier_empty)
            else -> context.getString(R.string.own_courier_count, state.couriers.size)
        }
        status.setTextColor(if (state.error != null) ERROR else MUTED)
        rows.removeAllViews()
        if (state.couriers.isEmpty() && !state.loading && state.error == null) {
            rows.addView(label(context.getString(R.string.own_courier_empty_detail), 13f, MUTED), spaced())
        }
        state.couriers.forEach { rows.addView(courierCard(it, state), spaced()) }
        content.getChildAt(4)?.isEnabled = !state.loading && !state.saving
        content.getChildAt(5)?.isEnabled = !state.loading && !state.saving
        content.getChildAt(6)?.isEnabled = !state.performanceLoading && !state.saving
        renderPerformance(state)
    }

    private fun renderPerformance(state: OwnCourierState) {
        performanceRows.removeAllViews()
        if (state.performanceLoading) {
            performanceRows.addView(label(context.getString(R.string.own_courier_performance_loading), 12f, MUTED), spaced())
        }
        state.performanceError?.let {
            performanceRows.addView(label(context.getString(R.string.own_courier_performance_error, it), 12f, ERROR), spaced())
        }
        val snapshot = state.performance ?: return
        performanceRows.addView(label(
            context.getString(R.string.own_courier_performance_period, snapshot.period, snapshot.generatedAt),
            12f, MUTED, true
        ), spaced())
        if (!snapshot.financeMetricsAvailable) {
            performanceRows.addView(label(context.getString(R.string.own_courier_performance_finance_hidden), 12f, MUTED), spaced())
        }
        snapshot.couriers.forEach { courier ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            card.addView(label(courier.courierName + " • " + courier.courierCode, 15f, INK, true))
            card.addView(label(context.getString(
                R.string.own_courier_performance_shipments,
                courier.shipmentCount, courier.dispatchedCount, courier.deliveredCount, courier.returnToOriginCount
            ), 12f, MUTED), spaced())
            card.addView(label(context.getString(
                R.string.own_courier_performance_delivery_success,
                courier.deliverySuccessRate?.toPlainString() ?: "—", courier.terminalCount
            ), 12f, MUTED), spaced())
            card.addView(label(context.getString(
                R.string.own_courier_performance_sla,
                courier.slaOnTimeRate?.toPlainString() ?: "—", courier.slaOnTimeCount, courier.slaEvaluableCount
            ), 12f, MUTED), spaced())
            card.addView(label(context.getString(
                R.string.own_courier_performance_average_hours,
                courier.averageDeliveryHours?.toPlainString() ?: "—"
            ), 12f, MUTED), spaced())
            card.addView(label(context.getString(
                R.string.own_courier_performance_attempts,
                courier.totalAttemptCount, courier.failedAttemptCount, courier.trackingEventCount
            ), 12f, MUTED), spaced())
            card.addView(label(context.getString(
                R.string.own_courier_performance_data_gaps,
                courier.missingSlaSnapshotCount, courier.missingDeliveryTimestampCount
            ), 12f, if (courier.missingSlaSnapshotCount + courier.missingDeliveryTimestampCount > 0) WARNING else MUTED), spaced())
            card.addView(label(context.getString(R.string.own_courier_performance_claims, courier.claimCount), 12f, MUTED), spaced())
            if (snapshot.financeMetricsAvailable) {
                card.addView(label(context.getString(
                    R.string.own_courier_performance_finance,
                    courier.codSettlementCount ?: 0,
                    courier.codFeeVariance?.toPlainString() ?: "0",
                    courier.codRemittanceVariance?.toPlainString() ?: "0",
                    courier.approvedClaimAmount?.toPlainString() ?: "0",
                    courier.recoveredClaimAmount?.toPlainString() ?: "0"
                ), 12f, MUTED), spaced())
            }
            courier.coverage.forEach { coverage ->
                card.addView(label(context.getString(
                    R.string.own_courier_performance_coverage,
                    coverage.district, coverage.area, coverage.shipmentCount, coverage.status
                ), 11f, MUTED), spaced())
            }
            performanceRows.addView(card, spaced())
        }
    }

    private fun courierCard(courier: OwnCourier, state: OwnCourierState) =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground()
            setPadding(dp(14), dp(13), dp(14), dp(13))
            addView(label(courier.name + "  •  " + courier.code, 17f, INK, true))
            addView(label(
                context.getString(if (courier.status == "active") R.string.own_courier_active else R.string.own_courier_archived),
                12f, if (courier.status == "active") SUCCESS else MUTED, true
            ), spaced())
            addView(label(
                context.getString(R.string.own_courier_contact, courier.contactName.ifBlank { "—" }, courier.contactPhone),
                12f, MUTED
            ), spaced())
            if (courier.contactEmail.isNotBlank()) addView(label(courier.contactEmail, 12f, MUTED), spaced())
            if (courier.websiteUrl.isNotBlank()) addView(label(courier.websiteUrl, 12f, MUTED), spaced())
            if (courier.operationalNotes.isNotBlank()) addView(label(courier.operationalNotes, 12f, INK), spaced())
            addView(label(context.getString(R.string.own_courier_coverage_heading), 14f, INK, true), spaced())
            if (courier.coverage.isEmpty()) {
                addView(label(context.getString(R.string.own_courier_no_coverage), 12f, MUTED), spaced())
            } else courier.coverage.forEach { addView(coverageCard(courier, it, state), spaced()) }
            if (!state.loading && !state.saving) {
                if (courier.status == "active") {
                    addView(button(context.getString(R.string.own_courier_edit)) { showCourierEditor(courier) }, spaced())
                    addView(button(context.getString(R.string.own_courier_add_coverage)) { showCoverageEditor(courier, null) }, spaced())
                    addView(button(context.getString(R.string.own_courier_archive)) {
                        showReasonDialog(context.getString(R.string.own_courier_archive)) {
                            actions.onTransitionCourier(courier.id, "archived", it)
                        }
                    }, spaced())
                } else addView(button(context.getString(R.string.own_courier_reactivate)) {
                    showReasonDialog(context.getString(R.string.own_courier_reactivate)) {
                        actions.onTransitionCourier(courier.id, "active", it)
                    }
                }, spaced())
            }
        }

    private fun coverageCard(courier: OwnCourier, coverage: OwnCourierCoverage, state: OwnCourierState) =
        LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(9), dp(10), dp(9))
            background = cardBackground()
            val coverageStatus = if (coverage.status == "active") context.getString(R.string.own_courier_active)
                else context.getString(R.string.own_courier_archived)
            addView(label(coverage.locationLabel + "  •  " + coverageStatus, 13f, INK, true))
            addView(label(context.getString(
                R.string.own_courier_rate_summary, coverage.deliveryFee.toPlainString(),
                coverage.remoteAreaSurcharge.toPlainString(), coverage.codFixedFee.toPlainString(),
                coverage.codPercentage.toPlainString(), coverage.currencyCode
            ), 12f, MUTED), spaced())
            addView(label(context.getString(
                R.string.own_courier_sla, coverage.minimumSlaDays, coverage.maximumSlaDays
            ), 12f, MUTED), spaced())
            if (!state.loading && !state.saving && courier.status == "active") {
                if (coverage.status == "active") {
                    addView(button(context.getString(R.string.own_courier_edit_coverage)) {
                        showCoverageEditor(courier, coverage)
                    }, spaced())
                    addView(button(context.getString(R.string.own_courier_archive_coverage)) {
                        showReasonDialog(context.getString(R.string.own_courier_archive_coverage)) {
                            actions.onTransitionCoverage(courier.id, coverage.id, "archived", it)
                        }
                    }, spaced())
                } else addView(button(context.getString(R.string.own_courier_reactivate_coverage)) {
                    showReasonDialog(context.getString(R.string.own_courier_reactivate_coverage)) {
                        actions.onTransitionCoverage(courier.id, coverage.id, "active", it)
                    }
                }, spaced())
            }
        }

    private fun showCourierEditor(existing: OwnCourier?) {
        if (latestState.loading || latestState.saving) return
        val form = form()
        val code = field(form, R.string.own_courier_code, existing?.code.orEmpty())
        val name = field(form, R.string.own_courier_name, existing?.name.orEmpty())
        val contact = field(form, R.string.own_courier_contact_name, existing?.contactName.orEmpty())
        val phone = field(form, R.string.own_courier_phone, existing?.contactPhone.orEmpty(), InputType.TYPE_CLASS_PHONE)
        val email = field(form, R.string.own_courier_email, existing?.contactEmail.orEmpty(), InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val website = field(form, R.string.own_courier_website, existing?.websiteUrl.orEmpty(), InputType.TYPE_TEXT_VARIATION_URI)
        val notes = field(form, R.string.own_courier_notes, existing?.operationalNotes.orEmpty(), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        val reason = field(form, R.string.own_courier_reason)
        val dialog = AlertDialog.Builder(context)
            .setTitle(if (existing == null) R.string.own_courier_create_title else R.string.own_courier_edit_title)
            .setView(ScrollView(context).apply { addView(form) })
            .setNegativeButton(R.string.own_courier_cancel, null)
            .setPositiveButton(R.string.own_courier_save, null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val draft = OwnCourierDraft(code.text.toString(), name.text.toString(), contact.text.toString(),
                    phone.text.toString(), email.text.toString(), website.text.toString(), notes.text.toString(), reason.text.toString())
                val error = when {
                    draft.code.trim().length !in 2..30 -> context.getString(R.string.own_courier_validation_code)
                    draft.name.trim().length !in 2..120 -> context.getString(R.string.own_courier_validation_name)
                    draft.contactPhone.trim().length !in 7..24 -> context.getString(R.string.own_courier_validation_phone)
                    draft.reason.trim().length !in 3..500 -> context.getString(R.string.own_courier_validation_reason)
                    else -> null
                }
                if (error != null) { reason.error = error; return@setOnClickListener }
                actions.onSaveCourier(existing?.id, draft)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun showCoverageEditor(courier: OwnCourier, existing: OwnCourierCoverage?) {
        if (latestState.loading || latestState.saving) return
        val form = form()
        val district = field(form, R.string.own_courier_district, existing?.district.orEmpty())
        val area = field(form, R.string.own_courier_area, existing?.area.orEmpty())
        val postal = field(form, R.string.own_courier_postal, existing?.postalCode.orEmpty())
        val delivery = field(form, R.string.own_courier_delivery_fee, existing?.deliveryFee?.toPlainString().orEmpty(), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val remote = field(form, R.string.own_courier_remote_surcharge, existing?.remoteAreaSurcharge?.toPlainString().orEmpty(), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val codFixed = field(form, R.string.own_courier_cod_fixed, existing?.codFixedFee?.toPlainString().orEmpty(), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val codPercent = field(form, R.string.own_courier_cod_percentage, existing?.codPercentage?.toPlainString().orEmpty(), InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val minSla = field(form, R.string.own_courier_min_sla, existing?.minimumSlaDays?.toString().orEmpty(), InputType.TYPE_CLASS_NUMBER)
        val maxSla = field(form, R.string.own_courier_max_sla, existing?.maximumSlaDays?.toString().orEmpty(), InputType.TYPE_CLASS_NUMBER)
        val currency = field(form, R.string.own_courier_currency, existing?.currencyCode ?: "BDT")
        val reason = field(form, R.string.own_courier_reason)
        val dialog = AlertDialog.Builder(context)
            .setTitle(if (existing == null) R.string.own_courier_add_coverage else R.string.own_courier_edit_coverage)
            .setView(ScrollView(context).apply { addView(form) })
            .setNegativeButton(R.string.own_courier_cancel, null)
            .setPositiveButton(R.string.own_courier_save, null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val parsed = runCatching {
                    OwnCourierCoverageDraft(district.text.toString(), area.text.toString(), postal.text.toString(),
                        BigDecimal(delivery.text.toString().trim()), BigDecimal(remote.text.toString().trim()),
                        BigDecimal(codFixed.text.toString().trim()), BigDecimal(codPercent.text.toString().trim()),
                        minSla.text.toString().trim().toInt(), maxSla.text.toString().trim().toInt(),
                        currency.text.toString(), reason.text.toString())
                }.getOrNull()
                val error = when {
                    parsed == null -> context.getString(R.string.own_courier_validation_numeric)
                    parsed.district.trim().length !in 2..100 -> context.getString(R.string.own_courier_validation_district)
                    parsed.deliveryFee < BigDecimal.ZERO || parsed.remoteAreaSurcharge < BigDecimal.ZERO ||
                        parsed.codFixedFee < BigDecimal.ZERO || parsed.codPercentage < BigDecimal.ZERO ||
                        parsed.codPercentage > BigDecimal("100") -> context.getString(R.string.own_courier_validation_fees)
                    parsed.minimumSlaDays !in 0..365 || parsed.maximumSlaDays !in parsed.minimumSlaDays..365 ->
                        context.getString(R.string.own_courier_validation_sla)
                    parsed.reason.trim().length !in 3..500 -> context.getString(R.string.own_courier_validation_reason)
                    else -> null
                }
                if (error != null) { reason.error = error; return@setOnClickListener }
                actions.onSaveCoverage(courier.id, existing?.id, parsed)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun showReasonDialog(title: String, onConfirm: (String) -> Unit) {
        val input = EditText(context).apply {
            hint = context.getString(R.string.own_courier_reason)
            minLines = 2
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        AlertDialog.Builder(context).setTitle(title).setView(input)
            .setNegativeButton(R.string.own_courier_cancel, null)
            .setPositiveButton(R.string.own_courier_confirm) { _, _ -> onConfirm(input.text.toString()) }.show()
    }

    private fun form() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
    }

    private fun field(parent: LinearLayout, title: Int, value: String = "", type: Int = InputType.TYPE_CLASS_TEXT) =
        addField(parent, context.getString(title), value, type)

    private fun addField(parent: LinearLayout, title: String, value: String, type: Int) = EditText(context).apply {
        parent.addView(label(title, 12f, MUTED, true), spaced())
        setSingleLine(type and InputType.TYPE_TEXT_FLAG_MULTI_LINE == 0)
        textSize = 14f
        inputType = type
        setText(value)
        parent.addView(this)
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }

    private fun button(value: String, action: () -> Unit) = TextView(context).apply {
        text = value
        textSize = 13f
        setTextColor(INK)
        setTypeface(typeface, Typeface.BOLD)
        setPadding(dp(12), dp(11), dp(12), dp(11))
        background = cardBackground()
        setOnClickListener { action() }
    }

    private fun cardBackground() = android.graphics.drawable.GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(12).toFloat()
        setStroke(dp(1), 0xFFE2E8F0.toInt())
    }
    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val INK = 0xFF172033.toInt()
        const val MUTED = 0xFF64748B.toInt()
        const val SUCCESS = 0xFF16835D.toInt()
        const val ERROR = 0xFFB42318.toInt()
    }
}
