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
import com.mmbazaar.admin.R
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocation
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationDraft
import org.json.JSONObject

class OwnWarehouseLocationView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {

    interface Actions {
        fun onBack()
        fun onManageBinStock(binId: String)
        fun onReload()
        fun onSave(locationId: String?, draft: OwnWarehouseLocationDraft)
        fun onTransition(locationId: String, targetStatus: String, reason: String)
        fun onLoadHistory(locationId: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(28))
        setBackgroundColor(0xFFF6F8FC.toInt())
    }
    private val status = TextView(context)
    private val warehouseHeading = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var latestState = OwnWarehouseLocationState()
    private var pendingHistoryDialogLocationId: String? = null

    init {
        isFillViewport = true
        content.addView(button(context.getString(R.string.own_warehouse_location_back)) { actions.onBack() })
        content.addView(label(context.getString(R.string.own_warehouse_location_title), 24f, INK, true), spaced())
        content.addView(warehouseHeading, spaced())
        content.addView(status, spaced())
        content.addView(button(context.getString(R.string.own_warehouse_location_refresh)) { actions.onReload() }, spaced())
        content.addView(button(context.getString(R.string.own_warehouse_location_add)) { showEditor(null) }, spaced())
        content.addView(rows, spaced())
        addView(content)
    }

    fun render(state: OwnWarehouseLocationState) {
        latestState = state
        val directory = state.directory
        warehouseHeading.text = if (directory == null) "" else
            context.getString(
                R.string.own_warehouse_location_warehouse,
                directory.warehouseName,
                directory.warehouseCode
            )
        status.text = when {
            state.loading -> context.getString(R.string.own_warehouse_location_loading)
            state.saving -> context.getString(R.string.own_warehouse_location_saving)
            state.historyLoading -> context.getString(R.string.own_warehouse_location_history_loading)
            state.error != null -> context.getString(R.string.own_warehouse_location_error, state.error)
            state.notice != null -> state.notice
            directory?.warehouseStatus == "archived" -> context.getString(R.string.own_warehouse_location_warehouse_archived)
            directory?.locations.isNullOrEmpty() -> context.getString(R.string.own_warehouse_location_empty)
            else -> context.getString(R.string.own_warehouse_location_count, directory?.locations?.size ?: 0)
        }
        status.setTextColor(if (state.error != null) ERROR else MUTED)
        content.getChildAt(4)?.isEnabled = !state.loading && !state.saving
        content.getChildAt(5)?.isEnabled = !state.loading && !state.saving &&
            directory?.warehouseStatus == "active"
        rows.removeAllViews()
        directory?.locations?.forEach { location ->
            rows.addView(locationCard(location, state), spaced())
        }
        renderHistoryDialog(state)
    }

    private fun locationCard(location: OwnWarehouseLocation, state: OwnWarehouseLocationState): View {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBackground()
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        card.addView(label(location.name + " • " + location.locationCode, 15f, INK, true))
        card.addView(label(
            context.getString(locationTypeLabel(location.locationType)) + " • " +
                context.getString(if (location.status == "active") R.string.own_warehouse_location_active else R.string.own_warehouse_location_archived),
            11f, if (location.status == "active") SUCCESS else MUTED
        ), spaced())
        card.addView(label(location.locationPath, 12f, MUTED), spaced())
        location.parentName?.let {
            card.addView(label(context.getString(R.string.own_warehouse_location_parent, it), 11f, MUTED), spaced())
        }
        card.addView(label(
            context.getString(R.string.own_warehouse_location_version, location.version, location.updatedAt),
            10f, MUTED
        ), spaced())
        if (state.loading || state.saving) return card
        if (location.locationType == "bin") {
            card.addView(button(context.getString(R.string.own_warehouse_location_manage_bin_stock)) {
                actions.onManageBinStock(location.id)
            }, spaced())
        }
        card.addView(button(context.getString(R.string.own_warehouse_location_history)) {
            pendingHistoryDialogLocationId = location.id
            actions.onLoadHistory(location.id)
        }, spaced())
        if (state.directory?.warehouseStatus != "active") return card
        if (location.status == "active") {
            card.addView(button(context.getString(R.string.own_warehouse_location_edit)) {
                showEditor(location)
            }, spaced())
            card.addView(button(context.getString(R.string.own_warehouse_location_archive)) {
                showTransitionDialog(location, "archived")
            }, spaced())
        } else {
            card.addView(button(context.getString(R.string.own_warehouse_location_reactivate)) {
                showTransitionDialog(location, "active")
            }, spaced())
        }
        return card
    }

    private fun showEditor(existing: OwnWarehouseLocation?) {
        val directory = latestState.directory ?: return
        if (latestState.loading || latestState.saving || directory.warehouseStatus != "active") return
        var selectedType = existing?.locationType ?: "zone"
        var selectedParentId = existing?.parentId
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        val typePicker = TextView(context).apply {
            setTextColor(INK)
            textSize = 14f
            setPadding(dp(10), dp(12), dp(10), dp(12))
            setBackground(cardBackground())
            text = context.getString(locationTypeLabel(selectedType))
            isEnabled = existing == null
        }
        val parentPicker = TextView(context).apply {
            setTextColor(INK)
            textSize = 14f
            setPadding(dp(10), dp(12), dp(10), dp(12))
            setBackground(cardBackground())
        }
        fun eligibleParents(type: String) = directory.locations.filter {
            it.status == "active" && it.locationType == parentTypeFor(type)
        }
        parentPicker.isEnabled = existing == null
        fun refreshParentText() {
            parentPicker.text = if (selectedType == "zone") {
                context.getString(R.string.own_warehouse_location_no_parent)
            } else {
                eligibleParents(selectedType).firstOrNull { it.id == selectedParentId }?.let {
                    it.name + " • " + it.locationPath
                } ?: context.getString(R.string.own_warehouse_location_select_parent)
            }
        }
        typePicker.setOnClickListener {
            val types = arrayOf("zone", "aisle", "shelf", "bin")
            AlertDialog.Builder(context)
                .setTitle(R.string.own_warehouse_location_type)
                .setSingleChoiceItems(types.map { context.getString(locationTypeLabel(it)) }.toTypedArray(),
                    types.indexOf(selectedType)) { dialog, which ->
                    selectedType = types[which]
                    selectedParentId = null
                    typePicker.text = context.getString(locationTypeLabel(selectedType))
                    refreshParentText()
                    dialog.dismiss()
                }
                .setNegativeButton(R.string.own_warehouse_location_cancel, null)
                .show()
        }
        parentPicker.setOnClickListener {
            if (selectedType == "zone") return@setOnClickListener
            val parents = eligibleParents(selectedType)
            if (parents.isEmpty()) {
                parentPicker.error = context.getString(R.string.own_warehouse_location_parent_required)
                return@setOnClickListener
            }
            AlertDialog.Builder(context)
                .setTitle(R.string.own_warehouse_location_select_parent)
                .setSingleChoiceItems(parents.map { it.name + " • " + it.locationPath }.toTypedArray(),
                    parents.indexOfFirst { it.id == selectedParentId }) { dialog, which ->
                    selectedParentId = parents[which].id
                    refreshParentText()
                    dialog.dismiss()
                }
                .setNegativeButton(R.string.own_warehouse_location_cancel, null)
                .show()
        }
        val code = field(form, context.getString(R.string.own_warehouse_location_code), existing?.locationCode.orEmpty())
        val name = field(form, context.getString(R.string.own_warehouse_location_name), existing?.name.orEmpty())
        val reason = field(form, context.getString(R.string.own_warehouse_location_reason), "")
        form.addView(label(context.getString(R.string.own_warehouse_location_type), 12f, MUTED, true))
        form.addView(typePicker, spaced())
        form.addView(label(context.getString(R.string.own_warehouse_location_parent_label), 12f, MUTED, true), spaced())
        form.addView(parentPicker, spaced())
        refreshParentText()
        val dialog = AlertDialog.Builder(context)
            .setTitle(if (existing == null) R.string.own_warehouse_location_create else R.string.own_warehouse_location_edit_title)
            .setView(ScrollView(context).apply { addView(form) })
            .setNegativeButton(R.string.own_warehouse_location_cancel, null)
            .setPositiveButton(R.string.own_warehouse_location_save, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val draft = OwnWarehouseLocationDraft(
                    warehouseId = directory.warehouseId,
                    parentId = if (selectedType == "zone") null else selectedParentId,
                    locationType = selectedType,
                    locationCode = code.text.toString(),
                    name = name.text.toString(),
                    reason = reason.text.toString()
                )
                val validation = when {
                    draft.locationCode.trim().length !in 2..30 -> context.getString(R.string.own_warehouse_location_validation_code)
                    draft.name.trim().length !in 2..120 -> context.getString(R.string.own_warehouse_location_validation_name)
                    selectedType != "zone" && selectedParentId == null -> context.getString(R.string.own_warehouse_location_parent_required)
                    draft.reason.trim().length !in 3..500 -> context.getString(R.string.own_warehouse_location_validation_reason)
                    else -> null
                }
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

    private fun showTransitionDialog(location: OwnWarehouseLocation, target: String) {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_warehouse_location_reason)
            minLines = 2
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(if (target == "archived") R.string.own_warehouse_location_archive_title else R.string.own_warehouse_location_reactivate_title)
            .setMessage(if (target == "archived") R.string.own_warehouse_location_archive_message else R.string.own_warehouse_location_reactivate_message)
            .setView(reason)
            .setNegativeButton(R.string.own_warehouse_location_cancel, null)
            .setPositiveButton(R.string.own_warehouse_location_confirm, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = reason.text.toString().trim()
                if (value.length !in 3..500) {
                    reason.error = context.getString(R.string.own_warehouse_location_validation_reason)
                    return@setOnClickListener
                }
                actions.onTransition(location.id, target, value)
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    private fun renderHistoryDialog(state: OwnWarehouseLocationState) {
        val requestedId = pendingHistoryDialogLocationId ?: return
        if (state.historyLocationId != requestedId || state.historyLoading) return
        pendingHistoryDialogLocationId = null
        val message = when {
            state.historyError != null -> context.getString(R.string.own_warehouse_location_history_error, state.historyError)
            state.history.isEmpty() -> context.getString(R.string.own_warehouse_location_history_empty)
            else -> state.history.joinToString("\n\n") { event ->
                val eventLabel = when (event.eventType) {
                    "created" -> context.getString(R.string.own_warehouse_location_event_created)
                    "updated" -> context.getString(R.string.own_warehouse_location_event_updated)
                    "archived" -> context.getString(R.string.own_warehouse_location_event_archived)
                    "reactivated" -> context.getString(R.string.own_warehouse_location_event_reactivated)
                    else -> event.eventType
                }
                val next = snapshotSummary(event.nextSnapshot)
                buildString {
                    append(eventLabel)
                    append("\n")
                    append(context.getString(R.string.own_warehouse_location_history_time, event.createdAt))
                    if (next != null) {
                        append("\n")
                        append(next)
                    }
                    append("\n")
                    append(context.getString(R.string.own_warehouse_location_history_reason, event.reason))
                }
            }
        }
        val builder = AlertDialog.Builder(context)
            .setTitle(R.string.own_warehouse_location_history_title)
            .setMessage(message)
            .setPositiveButton(R.string.own_warehouse_location_cancel, null)
        if (state.historyError != null) {
            builder.setNeutralButton(R.string.own_warehouse_location_retry) { _, _ ->
                pendingHistoryDialogLocationId = requestedId
                actions.onLoadHistory(requestedId)
            }
        }
        builder.show()
    }

    private fun snapshotSummary(json: String): String? = runCatching {
        val row = JSONObject(json)
        row.optString("location_type") + " • " + row.optString("location_code") + " • " + row.optString("name")
    }.getOrNull()

    private fun field(parent: LinearLayout, hintText: String, value: String): EditText {
        parent.addView(label(hintText, 12f, MUTED, true))
        return EditText(context).apply {
            setSingleLine(true)
            textSize = 14f
            setText(value)
            parent.addView(this, spaced())
        }
    }

    private fun parentTypeFor(type: String) = when (type) {
        "aisle" -> "zone"
        "shelf" -> "aisle"
        "bin" -> "shelf"
        else -> ""
    }

    private fun locationTypeLabel(type: String) = when (type) {
        "zone" -> R.string.own_warehouse_location_type_zone
        "aisle" -> R.string.own_warehouse_location_type_aisle
        "shelf" -> R.string.own_warehouse_location_type_shelf
        else -> R.string.own_warehouse_location_type_bin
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
