package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens
import java.text.NumberFormat
import java.util.Locale

/** Full-page Own Business manual order intake. No Supplier/Reseller product source is accepted. */
class OwnOrderIntakeView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {

    interface Actions {
        fun loadProducts()
        fun addLine(productId: String, quantity: String)
        fun removeLine(productId: String)
        fun submit(
            customerName: String,
            phone: String,
            address: String,
            deliveryDistrict: String,
            deliveryArea: String,
            deliveryPostalCode: String,
            notes: String,
            paymentMethod: String
        )
        fun cancel()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(18), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = text("", 12f, MUTED)
    private val productSpinner = Spinner(context)
    private val quantityInput = input(context.getString(R.string.own_order_intake_quantity_hint), InputType.TYPE_CLASS_NUMBER)
    private val lineContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val subtotal = text(context.getString(R.string.own_order_intake_preview_subtotal, "৳0.00"), 17f, INK, true)
    private val error = text("", 13f, DANGER)
    private val result = text("", 14f, SUCCESS, true)
    private val customerName = input(context.getString(R.string.own_order_intake_customer_name), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
    private val phone = input(context.getString(R.string.own_order_intake_phone), InputType.TYPE_CLASS_PHONE)
    private val address = input(context.getString(R.string.own_order_intake_address), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
    private val deliveryDistrict = input(context.getString(R.string.own_order_intake_delivery_district), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
    private val deliveryArea = input(context.getString(R.string.own_order_intake_delivery_area), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
    private val deliveryPostalCode = input(context.getString(R.string.own_order_intake_delivery_postal_code), InputType.TYPE_CLASS_TEXT)
    private val notes = input(context.getString(R.string.own_order_intake_notes), InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
    private val paymentSpinner = Spinner(context)
    private val addLineButton = button(context.getString(R.string.own_order_intake_add_line)) { addSelectedLine() }
    private val submitButton = button(context.getString(R.string.own_order_intake_submit)) { submit() }
    private var currentState = OwnOrderIntakeState()

    init {
        isFillViewport = true
        content.addView(text(context.getString(R.string.own_order_intake_header), 11f, BRAND, true))
        content.addView(text(context.getString(R.string.own_order_intake_title), 26f, INK, true), spaced())
        content.addView(text(
            context.getString(R.string.own_order_intake_description),
            13f, MUTED
        ), spaced())
        content.addView(status, spaced())
        content.addView(button(context.getString(R.string.own_order_intake_reload_catalogue)) { actions.loadProducts() }, spaced())
        section(context.getString(R.string.own_order_intake_customer_section))
        field(context.getString(R.string.own_order_intake_customer_name), customerName)
        field(context.getString(R.string.own_order_intake_phone), phone)
        field(context.getString(R.string.own_order_intake_address), address)
        field(context.getString(R.string.own_order_intake_delivery_district), deliveryDistrict)
        field(context.getString(R.string.own_order_intake_delivery_area), deliveryArea)
        field(context.getString(R.string.own_order_intake_delivery_postal_code), deliveryPostalCode)
        field(context.getString(R.string.own_order_intake_notes), notes)
        section(context.getString(R.string.own_order_intake_products_section))
        content.addView(text(context.getString(R.string.own_order_intake_product_label), 12f, MUTED, true), spaced())
        content.addView(productSpinner, spaced())
        content.addView(quantityInput, spaced())
        content.addView(addLineButton, spaced())
        content.addView(lineContainer, spaced())
        content.addView(subtotal, spaced())
        content.addView(text(
            context.getString(R.string.own_order_intake_preview_note),
            11f, MUTED
        ), spaced())
        section(context.getString(R.string.own_order_intake_payment_section))
        content.addView(text(context.getString(R.string.own_order_intake_payment_method), 12f, MUTED, true), spaced())
        paymentSpinner.adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("cod", "cash", "bkash", "nagad", "rocket", "bank_transfer", "other")
        )
        content.addView(paymentSpinner, spaced())
        content.addView(error, spaced())
        content.addView(result, spaced())
        content.addView(submitButton, spaced())
        content.addView(button(context.getString(R.string.own_order_intake_cancel)) { actions.cancel() }, spaced())
        addView(content)
        quantityInput.setText("1")
        actions.loadProducts()
    }

    fun render(state: OwnOrderIntakeState) {
        currentState = state
        status.text = when {
            state.productsLoading -> context.getString(R.string.own_order_intake_loading)
            state.productError != null -> context.getString(R.string.own_order_intake_load_error)
            state.products.isEmpty() -> context.getString(R.string.own_order_intake_empty_products)
            else -> context.getString(R.string.own_order_intake_product_count, state.products.size)
        }
        status.setTextColor(if (state.productError != null) DANGER else MUTED)
        if (state.products.isNotEmpty() && productSpinner.adapter == null) {
            productSpinner.adapter = ArrayAdapter(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                state.products.map { "${it.title} • ${money(it.sellingPrice)}" }
            )
        }
        productSpinner.isEnabled = !state.productsLoading && state.products.isNotEmpty() &&
            !state.submitting && state.result == null
        quantityInput.isEnabled = !state.submitting && state.result == null
        addLineButton.isEnabled = productSpinner.isEnabled
        lineContainer.removeAllViews()
        if (state.lines.isEmpty()) {
            lineContainer.addView(text(context.getString(R.string.own_order_intake_empty_lines), 12f, MUTED))
        } else {
            state.lines.forEach { line ->
                val product = state.products.firstOrNull { it.id == line.productId }
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = android.view.Gravity.CENTER_VERTICAL
                    background = card()
                    setPadding(dp(12), dp(8), dp(8), dp(8))
                }
                row.addView(text(
                    context.getString(
                        R.string.own_order_intake_line_format,
                        product?.title ?: line.productId, line.quantity,
                        product?.let { money(it.sellingPrice) } ?: "—"
                    ),
                    13f, INK, true
                ), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(button(context.getString(R.string.own_order_intake_remove_line)) { actions.removeLine(line.productId) }.apply {
                    isEnabled = !state.submitting && state.result == null
                })
                lineContainer.addView(row, spaced())
            }
        }
        subtotal.text = context.getString(R.string.own_order_intake_preview_subtotal, money(state.subtotalPreview))
        error.text = state.productError ?: state.error.orEmpty()
        error.visibility = if (error.text.isBlank()) View.GONE else View.VISIBLE
        result.text = state.result?.let {
            context.getString(
                R.string.own_order_intake_order_created,
                it.orderId, it.status, it.itemCount, money(it.totalAmount)
            ) + if (it.idempotentReplay) context.getString(R.string.own_order_intake_idempotent_replay) else ""
        }.orEmpty()
        result.visibility = if (result.text.isBlank()) View.GONE else View.VISIBLE
        val locked = state.submitting || state.result != null
        listOf(customerName, phone, address, deliveryDistrict, deliveryArea, deliveryPostalCode, notes).forEach { it.isEnabled = !locked }
        paymentSpinner.isEnabled = !locked
        submitButton.isEnabled = !locked && !state.productsLoading && state.products.isNotEmpty()
        submitButton.text = when {
            state.submitting -> context.getString(R.string.own_order_intake_saving)
            state.result != null -> context.getString(R.string.own_order_intake_created_success)
            state.retryRequest != null -> context.getString(R.string.own_order_intake_retry)
            else -> context.getString(R.string.own_order_intake_submit)
        }
    }

    private fun addSelectedLine() {
        val index = productSpinner.selectedItemPosition
        val product = currentState.products.getOrNull(index) ?: return
        actions.addLine(product.id, quantityInput.text?.toString().orEmpty())
        quantityInput.setText("1")
    }

    private fun submit() {
        actions.submit(
            customerName.text?.toString().orEmpty(),
            phone.text?.toString().orEmpty(),
            address.text?.toString().orEmpty(),
            deliveryDistrict.text?.toString().orEmpty(),
            deliveryArea.text?.toString().orEmpty(),
            deliveryPostalCode.text?.toString().orEmpty(),
            notes.text?.toString().orEmpty(),
            paymentSpinner.selectedItem?.toString().orEmpty()
        )
    }

    private fun field(title: String, view: EditText) {
        content.addView(text(title, 12f, MUTED, true), spaced())
        content.addView(view, spaced())
    }

    private fun section(title: String) {
        content.addView(text(title, 16f, INK, true), spaced())
    }

    private fun input(hintText: String, type: Int) = EditText(context).apply {
        hint = hintText
        contentDescription = hintText
        inputType = type
        textSize = 14f
        minHeight = dp(50)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = card()
        if ((type and InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0) minLines = 2
    }

    private fun button(title: String, onClick: () -> Unit) = Button(context).apply {
        text = title
        isAllCaps = false
        minHeight = dp(48)
        setOnClickListener { onClick() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(3), 0, dp(3))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }

    private fun card() = GradientDrawable().apply {
        setColor(AdminDesignTokens.light.surface)
        cornerRadius = dp(12).toFloat()
        setStroke(dp(1), AdminDesignTokens.light.border)
    }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun money(value: java.math.BigDecimal) =
        NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(value)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val BRAND = AdminDesignTokens.light.own
        val DANGER = AdminDesignTokens.Status.error
        val SUCCESS = AdminDesignTokens.Status.success
    }
}
