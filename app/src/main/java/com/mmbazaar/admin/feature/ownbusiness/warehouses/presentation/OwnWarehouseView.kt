package com.mmbazaar.admin.feature.ownbusiness.warehouses.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import com.mmbazaar.admin.R
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouse
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDraft

class OwnWarehouseView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {

    interface Actions {
        fun onReload()
        fun onManageLocations(warehouseId: String)
        fun onLoadHistory(warehouseId: String)
        fun onSave(warehouseId: String?, draft: OwnWarehouseDraft)
        fun onTransition(warehouseId: String, targetStatus: String, reason: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(28))
        setBackgroundColor(0xFFF6F8FC.toInt())
    }
    private val status = TextView(context)
    private val coverage = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var latestState = OwnWarehouseState()
    private var pendingHistoryDialogWarehouseId: String? = null

    init {
        isFillViewport = true
        content.addView(label(context.getString(R.string.own_warehouse_brand), 12f, MUTED))
        content.addView(label(context.getString(R.string.own_warehouse_title), 26f, INK, true), spaced())
        content.addView(label(context.getString(R.string.own_warehouse_intro), 13f, MUTED), spaced())
        content.addView(status, spaced())
        content.addView(coverage, spaced())
        content.addView(button(context.getString(R.string.own_warehouse_refresh)) { actions.onReload() }, spaced())
        content.addView(button(context.getString(R.string.own_warehouse_add)) { showEditor(null) }, spaced())
        content.addView(rows, spaced())
        addView(content)
    }

    fun render(state: OwnWarehouseState) {
        latestState = state
        status.text = when {
            state.loading -> context.getString(R.string.own_warehouse_loading)
            state.saving -> context.getString(R.string.own_warehouse_saving)
            state.historyLoading -> context.getString(R.string.own_warehouse_history_loading)
            state.error != null -> context.getString(R.string.own_warehouse_error, state.error)
            state.notice != null -> state.notice
            state.warehouses.isEmpty() -> context.getString(R.string.own_warehouse_empty)
            else -> context.getString(R.string.own_warehouse_count, state.warehouses.size, state.totalCount)
        }
        status.setTextColor(if (state.error != null) ERROR else MUTED)
        coverage.text = if (state.truncated) context.getString(R.string.own_warehouse_truncated) else
            context.getString(R.string.own_warehouse_no_default_notice)
        coverage.setTextColor(MUTED)
        rows.removeAllViews()
        state.warehouses.forEach { warehouse -> rows.addView(warehouseCard(warehouse, state), spaced()) }
        content.getChildAt(5)?.isEnabled = !state.loading && !state.saving
        content.getChildAt(6)?.isEnabled = !state.loading && !state.saving
        renderHistoryDialog(state)
    }

    private fun warehouseCard(warehouse: OwnWarehouse, state: OwnWarehouseState): View {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground()
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        card.addView(label(warehouse.name + "  •  " + warehouse.warehouseCode, 16f, INK, true))
        card.addView(label(
            context.getString(
                if (warehouse.status == "active") R.string.own_warehouse_status_active
                else R.string.own_warehouse_status_archived
            ), 12f, if (warehouse.status == "active") SUCCESS else MUTED, true
        ), spaced())
        card.addView(label(warehouse.formattedAddress, 13f, INK), spaced())
        if (warehouse.contactName.isNotBlank() || warehouse.contactPhone.isNotBlank()) {
            card.addView(label(
                context.getString(R.string.own_warehouse_contact, warehouse.contactName.ifBlank { "—" }, warehouse.contactPhone.ifBlank { "—" }),
                12f, MUTED
            ), spaced())
        }
        card.addView(label(
            context.getString(R.string.own_warehouse_updated, warehouse.updatedAt, warehouse.version),
            11f, MUTED
        ), spaced())
        if (state.loading || state.saving) return card
        card.addView(button(context.getString(R.string.own_warehouse_locations)) {
            actions.onManageLocations(warehouse.id)
        }, spaced())
        card.addView(button(context.getString(R.string.own_warehouse_history)) {
            pendingHistoryDialogWarehouseId = warehouse.id
            actions.onLoadHistory(warehouse.id)
        }, spaced())
        if (warehouse.status == "active") {
            card.addView(button(context.getString(R.string.own_warehouse_edit)) { showEditor(warehouse) }, spaced())
            card.addView(button(context.getString(R.string.own_warehouse_archive)) {
                showTransitionDialog(warehouse, "archived")
            }, spaced())
        } else {
            card.addView(button(context.getString(R.string.own_warehouse_reactivate)) {
                showTransitionDialog(warehouse, "active")
            }, spaced())
        }
        return card
    }

    private fun showEditor(existing: OwnWarehouse?) {
        if (latestState.loading || latestState.saving) return
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        fun field(label: String, value: String = "", inputType: Int = InputType.TYPE_CLASS_TEXT): EditText {
            form.addView(TextView(context).apply {
                text = label
                textSize = 12f
                setTextColor(MUTED)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(7), 0, dp(3))
            })
            return EditText(context).apply {
                setSingleLine(true)
                textSize = 14f
                this.inputType = inputType
                setText(value)
                form.addView(this)
            }
        }
        val code = field(context.getString(R.string.own_warehouse_code), existing?.warehouseCode.orEmpty())
        val name = field(context.getString(R.string.own_warehouse_name), existing?.name.orEmpty())
        val line1 = field(context.getString(R.string.own_warehouse_address_line1), existing?.addressLine1.orEmpty())
        val line2 = field(context.getString(R.string.own_warehouse_address_line2), existing?.addressLine2.orEmpty())
        val area = field(context.getString(R.string.own_warehouse_area), existing?.area.orEmpty())
        val city = field(context.getString(R.string.own_warehouse_city), existing?.city.orEmpty())
        val district = field(context.getString(R.string.own_warehouse_district), existing?.district.orEmpty())
        val postal = field(context.getString(R.string.own_warehouse_postal), existing?.postalCode.orEmpty())
        val country = field(context.getString(R.string.own_warehouse_country_code), existing?.countryCode ?: "BD")
        val contact = field(context.getString(R.string.own_warehouse_contact_name), existing?.contactName.orEmpty())
        val phone = field(context.getString(R.string.own_warehouse_contact_phone), existing?.contactPhone.orEmpty(), InputType.TYPE_CLASS_PHONE)
        val reason = field(context.getString(R.string.own_warehouse_reason), "", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)

        val dialog = AlertDialog.Builder(context)
            .setTitle(if (existing == null) R.string.own_warehouse_create_title else R.string.own_warehouse_edit_title)
            .setView(ScrollView(context).apply { addView(form) })
            .setNegativeButton(R.string.own_warehouse_cancel, null)
            .setPositiveButton(R.string.own_warehouse_save, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val draft = OwnWarehouseDraft(
                    warehouseCode = code.text.toString(),
                    name = name.text.toString(),
                    addressLine1 = line1.text.toString(),
                    addressLine2 = line2.text.toString(),
                    area = area.text.toString(),
                    city = city.text.toString(),
                    district = district.text.toString(),
                    postalCode = postal.text.toString(),
                    countryCode = country.text.toString(),
                    contactName = contact.text.toString(),
                    contactPhone = phone.text.toString(),
                    reason = reason.text.toString()
                )
                val validation = validate(draft)
                if (validation != null) {
                    reason.error = validation
                    return@setOnClickListener
                }
                actions.onSave(existing?.id, draft)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun validate(draft: OwnWarehouseDraft): String? = when {
        draft.warehouseCode.trim().length !in 2..30 -> context.getString(R.string.own_warehouse_validation_code)
        draft.name.trim().length !in 2..120 -> context.getString(R.string.own_warehouse_validation_name)
        draft.addressLine1.trim().length !in 3..180 -> context.getString(R.string.own_warehouse_validation_address)
        draft.city.trim().length !in 2..100 || draft.district.trim().length !in 2..100 ->
            context.getString(R.string.own_warehouse_validation_city)
        draft.countryCode.trim().length != 2 -> context.getString(R.string.own_warehouse_validation_country)
        draft.reason.trim().length !in 3..500 -> context.getString(R.string.own_warehouse_validation_reason)
        else -> null
    }


    private fun renderHistoryDialog(state: OwnWarehouseState) {
        val requestedId = pendingHistoryDialogWarehouseId ?: return
        if (state.historyWarehouseId != requestedId || state.historyLoading) return
        pendingHistoryDialogWarehouseId = null
        val warehouse = state.warehouses.firstOrNull { it.id == requestedId }
        val title = context.getString(R.string.own_warehouse_history_title, warehouse?.name.orEmpty())
        val message = when {
            state.historyError != null -> context.getString(R.string.own_warehouse_history_error, state.historyError)
            state.history.isEmpty() -> context.getString(R.string.own_warehouse_history_empty)
            else -> state.history.joinToString("\n\n") { event ->
                val eventLabel = when (event.eventType) {
                    "created" -> context.getString(R.string.own_warehouse_event_created)
                    "updated" -> context.getString(R.string.own_warehouse_event_updated)
                    "archived" -> context.getString(R.string.own_warehouse_event_archived)
                    "reactivated" -> context.getString(R.string.own_warehouse_event_reactivated)
                    else -> event.eventType
                }
                val previous = event.previousSnapshot?.let(::snapshotSummary)
                val next = snapshotSummary(event.nextSnapshot)
                buildString {
                    append(eventLabel)
                    append("\n")
                    append(context.getString(R.string.own_warehouse_history_actor, event.actorId))
                    append("\n")
                    append(context.getString(R.string.own_warehouse_history_time, event.createdAt))
                    if (previous != null) {
                        append("\n")
                        append(context.getString(R.string.own_warehouse_history_before, previous))
                    }
                    if (next != null) {
                        append("\n")
                        append(context.getString(R.string.own_warehouse_history_after, next))
                    }
                    append("\n")
                    append(context.getString(R.string.own_warehouse_history_reason, event.reason))
                }
            }
        }
        val builder = AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton(R.string.own_warehouse_cancel, null)
        if (state.historyError != null) {
            builder.setNeutralButton(R.string.own_warehouse_history_retry) { _, _ ->
                pendingHistoryDialogWarehouseId = requestedId
                actions.onLoadHistory(requestedId)
            }
        }
        builder.show()
    }

    private fun snapshotSummary(json: String): String? = runCatching {
        val row = JSONObject(json)
        listOf(
            row.optString("warehouse_code"),
            row.optString("name"),
            row.optString("address_line1"),
            row.optString("area"),
            row.optString("city"),
            row.optString("district"),
            row.optString("country_code"),
            row.optString("status")
        ).filter(String::isNotBlank).joinToString(" • ")
    }.getOrNull()

    private fun showTransitionDialog(warehouse: OwnWarehouse, target: String) {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_warehouse_reason)
            minLines = 2
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(if (target == "archived") R.string.own_warehouse_archive_title else R.string.own_warehouse_reactivate_title)
            .setMessage(if (target == "archived") R.string.own_warehouse_archive_message else R.string.own_warehouse_reactivate_message)
            .setView(reason)
            .setNegativeButton(R.string.own_warehouse_cancel, null)
            .setPositiveButton(R.string.own_warehouse_confirm, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = reason.text.toString().trim()
                if (value.length !in 3..500) {
                    reason.error = context.getString(R.string.own_warehouse_validation_reason)
                    return@setOnClickListener
                }
                actions.onTransition(warehouse.id, target, value)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun button(title: String, onClick: () -> Unit) = android.widget.Button(context).apply {
        text = title
        isAllCaps = false
        minHeight = dp(46)
        setOnClickListener { onClick() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    private fun cardBackground() = android.graphics.drawable.GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), 0xFFE6E9EF.toInt())
    }

    private fun spaced() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(9) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val INK = 0xFF172033.toInt()
        const val MUTED = 0xFF6B7280.toInt()
        const val SUCCESS = 0xFF14804A.toInt()
        const val ERROR = 0xFFB42318.toInt()
    }
}
