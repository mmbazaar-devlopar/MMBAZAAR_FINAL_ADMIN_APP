package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariant
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantHistoryEntry
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantPolicy
import java.math.BigDecimal

/** Full-page Own-only SKU and variant editor. Inventory quantities are intentionally absent. */
class OwnProductVariantView(
    context: Context,
    private val productTitle: String,
    private val actions: Actions
) : ScrollView(context) {

    interface Actions {
        fun onBack()
        fun onReload()
        fun onSave(variant: OwnProductVariant)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(22), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val historyList = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val editor = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = cardBackground()
        visibility = View.GONE
    }
    private val sku = field(context.getString(R.string.own_variant_sku))
    private val barcode = field(context.getString(R.string.own_variant_barcode))
    private val option1Name = field(context.getString(R.string.own_variant_option1_name))
    private val option1Value = field(context.getString(R.string.own_variant_option_value_xl))
    private val option2Name = field(context.getString(R.string.own_variant_option2_name))
    private val option2Value = field(context.getString(R.string.own_variant_option_value_black))
    private val option3Name = field(context.getString(R.string.own_variant_option3_name))
    private val option3Value = field(context.getString(R.string.own_variant_value))
    private val unit = field(context.getString(R.string.own_variant_unit))
    private val price = field(context.getString(R.string.own_variant_price_override), decimal = true)
    private val weight = field(context.getString(R.string.own_variant_weight), decimal = true)
    private val length = field(context.getString(R.string.own_variant_length), decimal = true)
    private val width = field(context.getString(R.string.own_variant_width), decimal = true)
    private val height = field(context.getString(R.string.own_variant_height), decimal = true)
    private lateinit var saveButton: Button
    private var editing: OwnProductVariant? = null
    private var productId: String = ""

    init {
        isFillViewport = true
        content.addView(button(context.getString(R.string.own_variant_back)) { actions.onBack() }, spaced())
        content.addView(label(context.getString(R.string.own_variant_brand), 11f, AdminDesignTokens.light.textSecondary))
        content.addView(label(context.getString(R.string.own_variant_title), 26f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(label(productTitle, 16f, AdminDesignTokens.light.textSecondary), spaced())
        content.addView(status, spaced())
        content.addView(button(context.getString(R.string.own_variant_refresh)) { if (productId.isNotBlank()) actions.onReload() }, spaced())
        content.addView(button(context.getString(R.string.own_variant_add)) { beginCreate() }, spaced())
        content.addView(list, spaced())
        content.addView(label(context.getString(R.string.own_variant_history), 19f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(historyList, spaced())
        editor.addView(label(context.getString(R.string.own_variant_editor_title), 18f, AdminDesignTokens.light.textPrimary, true))
        listOf(
            sku, barcode, option1Name, option1Value, option2Name, option2Value,
            option3Name, option3Value, unit, price, weight, length, width, height
        ).forEach { editor.addView(it, spaced()) }
        saveButton = button(context.getString(R.string.own_variant_save)) { save() }
        editor.addView(saveButton, spaced())
        editor.addView(button(context.getString(R.string.common_cancel)) { editor.visibility = View.GONE; editing = null }, spaced())
        content.addView(editor, spaced())
        addView(content)
    }

    fun bindProduct(id: String) {
        productId = id
    }

    fun render(state: OwnProductVariantState) {
        status.text = when {
            state.isLoading -> context.getString(R.string.own_variant_loading)
            state.permissionDenied -> context.getString(R.string.own_variant_permission_denied)
            state.error != null -> state.error
            state.success == OwnProductVariantMessage.SAVE_SUCCEEDED -> context.getString(R.string.own_variant_saved)
            state.success == OwnProductVariantMessage.VERSION_CONFLICT -> context.getString(R.string.own_variant_version_conflict)
            state.success == OwnProductVariantMessage.PERMISSION_DENIED -> context.getString(R.string.own_variant_action_denied)
            state.variants.isEmpty() -> context.getString(R.string.own_variant_empty)
            else -> context.getString(R.string.own_variant_count, state.variants.size, state.activeCount, state.inactiveCount)
        }
        status.setTextColor(
            if (state.error != null || state.permissionDenied ||
                state.success == OwnProductVariantMessage.VERSION_CONFLICT
            ) AdminDesignTokens.Status.error else AdminDesignTokens.light.textSecondary
        )
        saveButton.isEnabled = !state.isSaving
        if (state.success == OwnProductVariantMessage.SAVE_SUCCEEDED) editor.visibility = View.GONE
        list.removeAllViews()
        state.variants.forEach { variant ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = cardBackground()
            }
            card.addView(label(variant.sku, 17f, AdminDesignTokens.light.textPrimary, true))
            card.addView(label(context.getString(R.string.own_variant_barcode_value, variant.barcode ?: context.getString(R.string.own_variant_not_provided)), 13f, AdminDesignTokens.light.textSecondary))
            if (variant.optionValues.isNotEmpty()) {
                card.addView(label(
                    variant.optionValues.entries.joinToString("  •  ") { "${it.key}: ${it.value}" },
                    13f, AdminDesignTokens.light.textSecondary
                ))
            }
            card.addView(label(
                buildString {
                    append(context.getString(if (variant.isActive) R.string.own_variant_active else R.string.own_variant_inactive))
                    append(context.getString(R.string.own_variant_unit_value, variant.unit))
                    variant.priceOverride?.let { append(context.getString(R.string.own_variant_price_value, it.toPlainString())) }
                },
                13f,
                if (variant.isActive) AdminDesignTokens.Status.success else AdminDesignTokens.Status.error
            ))
            val dimensions = listOfNotNull(
                variant.weightGrams?.let { context.getString(R.string.own_variant_weight_value, it.toPlainString()) },
                variant.lengthCm?.let { context.getString(R.string.own_variant_length_value, it.toPlainString()) },
                variant.widthCm?.let { context.getString(R.string.own_variant_width_value, it.toPlainString()) },
                variant.heightCm?.let { context.getString(R.string.own_variant_height_value, it.toPlainString()) }
            )
            if (dimensions.isNotEmpty()) card.addView(label(dimensions.joinToString(" • "), 12f, AdminDesignTokens.light.textTertiary))
            card.addView(button(context.getString(R.string.own_variant_edit)) { beginEdit(variant) }, spaced())
            card.addView(button(context.getString(if (variant.isActive) R.string.own_variant_deactivate else R.string.own_variant_activate)) {
                actions.onSave(variant.copy(isActive = !variant.isActive))
            }, spaced())
            list.addView(card, spaced())
        }
        if (state.isLoading) {
            list.addView(label(context.getString(R.string.own_variant_request_loading), 13f, AdminDesignTokens.light.textSecondary))
        }
        historyList.removeAllViews()
        when {
            state.isLoadingHistory ->
                historyList.addView(label(context.getString(R.string.own_variant_history_loading), 13f, AdminDesignTokens.light.textSecondary))
            state.historyError != null ->
                historyList.addView(label(state.historyError, 13f, AdminDesignTokens.Status.error))
            state.history.isEmpty() ->
                historyList.addView(label(context.getString(R.string.own_variant_history_empty), 13f, AdminDesignTokens.light.textSecondary))
            else -> state.history.take(30).forEach { entry ->
                historyList.addView(historyCard(entry), spaced())
            }
        }
    }

    private fun historyCard(entry: OwnProductVariantHistoryEntry): View {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = cardBackground()
        }
        val eventLabel = when (entry.eventType) {
            "created" -> context.getString(R.string.own_variant_event_created)
            "activated" -> context.getString(R.string.own_variant_event_activated)
            "deactivated" -> context.getString(R.string.own_variant_event_deactivated)
            else -> context.getString(R.string.own_variant_event_updated)
        }
        card.addView(label(context.getString(R.string.own_variant_event_version, eventLabel, entry.version), 14f, AdminDesignTokens.light.textPrimary, true))
        card.addView(label(entry.occurredAt.replace("T", " ").take(19), 12f, AdminDesignTokens.light.textTertiary))
        val oldSku = entry.beforeState?.get("sku")
        val newSku = entry.afterState["sku"]
        if (oldSku != null || newSku != null) {
            card.addView(label(context.getString(R.string.own_variant_sku_change, oldSku ?: context.getString(R.string.own_variant_new), newSku ?: context.getString(R.string.own_variant_unknown)), 12f, AdminDesignTokens.light.textSecondary))
        }
        val options = entry.afterState["option_values"]
        if (!options.isNullOrBlank() && options != "{}") {
            card.addView(label(context.getString(R.string.own_variant_options_value, options), 12f, AdminDesignTokens.light.textSecondary))
        }
        return card
    }

    private fun beginCreate() {
        editing = null
        setFields(OwnProductVariant(productId = productId, sku = ""))
        editor.visibility = View.VISIBLE
    }

    private fun beginEdit(variant: OwnProductVariant) {
        editing = variant
        setFields(variant)
        editor.visibility = View.VISIBLE
        editor.post { smoothScrollTo(0, editor.top) }
    }

    private fun setFields(variant: OwnProductVariant) {
        sku.setText(variant.sku)
        barcode.setText(variant.barcode.orEmpty())
        val options = variant.optionValues.entries.toList()
        option1Name.setText(options.getOrNull(0)?.key.orEmpty())
        option1Value.setText(options.getOrNull(0)?.value.orEmpty())
        option2Name.setText(options.getOrNull(1)?.key.orEmpty())
        option2Value.setText(options.getOrNull(1)?.value.orEmpty())
        option3Name.setText(options.getOrNull(2)?.key.orEmpty())
        option3Value.setText(options.getOrNull(2)?.value.orEmpty())
        unit.setText(variant.unit)
        price.setText(variant.priceOverride?.toPlainString().orEmpty())
        weight.setText(variant.weightGrams?.toPlainString().orEmpty())
        length.setText(variant.lengthCm?.toPlainString().orEmpty())
        width.setText(variant.widthCm?.toPlainString().orEmpty())
        height.setText(variant.heightCm?.toPlainString().orEmpty())
    }

    private fun save() {
        val normalized = try {
            val options = linkedMapOf<String, String>()
            listOf(option1Name to option1Value, option2Name to option2Value, option3Name to option3Value)
                .forEach { (nameField, valueField) ->
                    val name = nameField.text.toString().trim()
                    val value = valueField.text.toString().trim()
                    require(name.isEmpty() == value.isEmpty()) { context.getString(R.string.own_variant_validation_option_pair) }
                    if (name.isNotEmpty()) {
                        require(name !in options) { context.getString(R.string.own_variant_validation_option_duplicate) }
                        options[name] = value
                    }
                }
            fun decimalOrNull(field: EditText): BigDecimal? {
                val raw = field.text.toString().trim()
                if (raw.isEmpty()) return null
                return raw.toBigDecimalOrNull()
                    ?: throw IllegalArgumentException(context.getString(R.string.own_variant_validation_number))
            }
            val draft = editing
            OwnProductVariant(
                id = draft?.id.orEmpty(),
                productId = productId,
                sku = sku.text.toString(),
                barcode = barcode.text.toString(),
                optionValues = options,
                unit = unit.text.toString().ifBlank { "piece" },
                priceOverride = decimalOrNull(price),
                weightGrams = decimalOrNull(weight),
                lengthCm = decimalOrNull(length),
                widthCm = decimalOrNull(width),
                heightCm = decimalOrNull(height),
                isActive = draft?.isActive ?: true,
                version = draft?.version ?: 0
            ).let(OwnProductVariantPolicy::normalize)
        } catch (failure: IllegalArgumentException) {
            status.text = failure.message ?: context.getString(R.string.own_variant_validation_invalid)
            status.setTextColor(AdminDesignTokens.Status.error)
            return
        }
        actions.onSave(normalized)
    }

    private fun field(hintText: String, decimal: Boolean = false) = EditText(context).apply {
        hint = hintText
        textSize = 15f
        minHeight = dp(48)
        if (decimal) inputType = android.text.InputType.TYPE_CLASS_NUMBER or
            android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        setSingleLine(true)
    }

    private fun button(title: String, action: () -> Unit) = Button(context).apply {
        text = title
        isAllCaps = false
        minHeight = dp(48)
        setOnClickListener { action() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun cardBackground() = GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(14).toFloat()
        setStroke(dp(1), AdminDesignTokens.light.border)
    }

    private fun spaced() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
