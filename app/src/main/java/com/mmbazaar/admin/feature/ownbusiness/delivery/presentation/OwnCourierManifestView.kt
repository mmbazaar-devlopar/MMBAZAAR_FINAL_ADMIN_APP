package com.mmbazaar.admin.feature.ownbusiness.delivery.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifest

class OwnCourierManifestView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun create(
            courierId: String, routeCode: String, pickupScheduledAt: String,
            notes: String, shipmentIds: List<String>, reason: String
        )
        fun confirmPickup(manifest: OwnCourierManifest, reference: String, reason: String)
    }

    private val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(20), dp(20), dp(28))
        setBackgroundColor(0xFFF6F8FC.toInt())
    }
    private val status = TextView(context)
    private val courierSpinner = Spinner(context)
    private val candidates = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val manifests = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val selectedIds = linkedSetOf<String>()
    private var latestState = OwnCourierManifestState()
    private var selectedCourierId = ""

    init {
        isFillViewport = true
        root.addView(label(context.getString(R.string.own_courier_manifest_title), 24f, INK, true))
        root.addView(label(context.getString(R.string.own_courier_manifest_intro), 13f, MUTED), spaced())
        root.addView(status, spaced())
        root.addView(button(context.getString(R.string.own_courier_manifest_refresh)) { actions.reload() }, spaced())
        root.addView(label(context.getString(R.string.own_courier_manifest_select_courier), 13f, INK, true), spaced())
        root.addView(courierSpinner, spaced())
        root.addView(label(context.getString(R.string.own_courier_manifest_candidates), 15f, INK, true), spaced())
        root.addView(candidates, spaced())
        root.addView(button(context.getString(R.string.own_courier_manifest_create)) { showCreateDialog() }, spaced())
        root.addView(label(context.getString(R.string.own_courier_manifest_history), 17f, INK, true), spaced())
        root.addView(manifests, spaced())
        addView(root)
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                selectedCourierId = ""
                selectedIds.clear()
                renderCandidates()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedCourierId = latestState.candidates.map { it.courierId }.distinct().getOrNull(position).orEmpty()
                selectedIds.clear()
                renderCandidates()
            }
        }
    }

    fun render(state: OwnCourierManifestState) {
        latestState = state
        status.text = when {
            state.loading -> context.getString(R.string.own_courier_manifest_loading)
            state.saving -> context.getString(R.string.own_courier_manifest_saving)
            state.error != null -> context.getString(R.string.own_courier_manifest_error, state.error)
            state.notice != null -> state.notice
            else -> context.getString(R.string.own_courier_manifest_candidate_count, state.candidates.size)
        }
        status.setTextColor(if (state.error != null) ERROR else MUTED)
        val courierOptions = state.candidates.map { it.courierId to (it.courierName + " • " + it.courierCode) }.distinctBy { it.first }
        val preferred = courierOptions.indexOfFirst { it.first == selectedCourierId }
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item, courierOptions.map { it.second }
        )
        if (preferred >= 0) courierSpinner.setSelection(preferred)
        else {
            selectedCourierId = courierOptions.firstOrNull()?.first.orEmpty()
            if (courierOptions.isNotEmpty()) courierSpinner.setSelection(0)
        }
        renderCandidates()
        renderManifests()
        root.getChildAt(3)?.isEnabled = !state.loading && !state.saving
        root.getChildAt(8)?.isEnabled = !state.loading && !state.saving && selectedIds.isNotEmpty()
    }

    private fun renderCandidates() {
        candidates.removeAllViews()
        val rows = latestState.candidates.filter { it.courierId == selectedCourierId }
        if (rows.isEmpty()) {
            candidates.addView(label(context.getString(R.string.own_courier_manifest_no_candidates), 12f, MUTED))
            return
        }
        rows.forEach { candidate ->
            val check = CheckBox(context).apply {
                text = candidate.orderId + " • " +
                    listOf(candidate.deliveryDistrict, candidate.deliveryArea, candidate.deliveryPostalCode)
                        .filter(String::isNotBlank).joinToString(" / ") +
                    " • " + candidate.trackingReference +
                    " • " + candidate.quotedDeliveryTotal + " " + candidate.currencyCode
                isChecked = selectedIds.contains(candidate.shipmentId)
                isEnabled = !latestState.loading && !latestState.saving
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selectedIds.add(candidate.shipmentId) else selectedIds.remove(candidate.shipmentId)
                    root.getChildAt(8)?.isEnabled = !latestState.loading && !latestState.saving && selectedIds.isNotEmpty()
                }
            }
            candidates.addView(check, spaced())
        }
    }

    private fun renderManifests() {
        manifests.removeAllViews()
        if (latestState.manifests.isEmpty()) {
            manifests.addView(label(context.getString(R.string.own_courier_manifest_empty), 12f, MUTED))
            return
        }
        latestState.manifests.forEach { manifest ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                background = cardBackground()
                setPadding(dp(14), dp(12), dp(14), dp(12))
            }
            card.addView(label(manifest.code + " • " + manifest.courierName, 15f, INK, true))
            card.addView(label(
                context.getString(R.string.own_courier_manifest_route_status,
                    manifest.routeCode, manifest.pickupScheduledAt, manifest.status),
                12f, MUTED
            ), spaced())
            card.addView(label(
                context.getString(
                    R.string.own_courier_manifest_item_count,
                    manifest.items.size + manifest.packageReattempts.size
                ), 12f, MUTED
            ), spaced())
            if (manifest.historyTruncated) {
                card.addView(label(
                    context.getString(
                        R.string.own_courier_manifest_history_truncated,
                        manifest.packageReattempts.size,
                        manifest.packageReattemptTotalCount
                    ), 11f, MUTED
                ), spaced())
            }
            manifest.items.forEach { item ->
                val packageCount = runCatching { org.json.JSONArray(item.packagesSnapshot).length() }.getOrDefault(0)
                card.addView(label(
                    item.orderId + " • " + item.trackingReference + " • " + item.destinationSnapshot +
                        " • " + context.getString(R.string.own_courier_manifest_package_count, packageCount),
                    11f, MUTED
                ), spaced())
            }
            manifest.packageReattempts.forEach { reattempt ->
                val packageCount = runCatching {
                    org.json.JSONArray(reattempt.packageContentsSnapshot).length()
                }.getOrDefault(0)
                card.addView(label(
                    context.getString(
                        R.string.own_courier_manifest_reattempt_item,
                        reattempt.orderId, reattempt.packageNumber, reattempt.reattemptNumber,
                        reattempt.trackingReference, reattempt.status, packageCount
                    ) + " • " + reattempt.destinationSnapshot,
                    11f, MUTED
                ), spaced())
            }
            if (manifest.status == "closed") {
                card.addView(label(
                    context.getString(R.string.own_courier_manifest_pickup_confirmed,
                        manifest.pickupConfirmationReference, manifest.pickupConfirmedAt),
                    12f, SUCCESS
                ), spaced())
            } else {
                card.addView(button(context.getString(R.string.own_courier_manifest_confirm_pickup)) {
                    showPickupDialog(manifest)
                }.apply { isEnabled = !latestState.loading && !latestState.saving }, spaced())
            }
            manifests.addView(card, spaced())
        }
    }

    private fun showCreateDialog() {
        if (latestState.loading || latestState.saving || selectedIds.isEmpty() || selectedCourierId.isBlank()) return
        val panel = form()
        val route = field(panel, R.string.own_courier_manifest_route)
        val pickup = field(panel, R.string.own_courier_manifest_pickup_time_hint)
        val notes = field(panel, R.string.own_courier_manifest_notes)
        val reason = field(panel, R.string.own_courier_manifest_reason)
        AlertDialog.Builder(context).setTitle(R.string.own_courier_manifest_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.own_courier_manifest_cancel, null)
            .setPositiveButton(R.string.own_courier_manifest_create) { _, _ ->
                val routeValue = route.text.toString().trim()
                val pickupValue = pickup.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (routeValue.isBlank() || pickupValue.isBlank() || reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_courier_manifest_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.create(
                    selectedCourierId, routeValue, pickupValue, notes.text.toString(),
                    selectedIds.toList(), reasonValue
                )
            }.show()
    }

    private fun showPickupDialog(manifest: OwnCourierManifest) {
        val panel = form()
        val reference = field(panel, R.string.own_courier_manifest_pickup_reference)
        val reason = field(panel, R.string.own_courier_manifest_reason)
        AlertDialog.Builder(context).setTitle(R.string.own_courier_manifest_confirm_pickup)
            .setView(panel).setNegativeButton(R.string.own_courier_manifest_cancel, null)
            .setPositiveButton(R.string.own_courier_manifest_confirm) { _, _ ->
                val referenceValue = reference.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (referenceValue.isBlank() || reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_courier_manifest_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.confirmPickup(manifest, referenceValue, reasonValue)
            }.show()
    }

    private fun form() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(8), dp(18), dp(4))
    }
    private fun field(parent: LinearLayout, title: Int) = EditText(context).apply {
        hint = context.getString(title)
        parent.addView(this, spaced())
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
