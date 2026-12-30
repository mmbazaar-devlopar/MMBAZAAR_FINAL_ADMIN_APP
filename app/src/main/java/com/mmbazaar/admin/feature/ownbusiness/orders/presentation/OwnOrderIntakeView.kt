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
    private val quantityInput = input("Quantity", InputType.TYPE_CLASS_NUMBER)
    private val lineContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val subtotal = text("Preview subtotal: ৳0.00", 17f, INK, true)
    private val error = text("", 13f, DANGER)
    private val result = text("", 14f, SUCCESS, true)
    private val customerName = input("গ্রাহকের নাম", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS)
    private val phone = input("ফোন নম্বর", InputType.TYPE_CLASS_PHONE)
    private val address = input("সম্পূর্ণ ডেলিভারি ঠিকানা", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
    private val notes = input("অর্ডার নোট (ঐচ্ছিক)", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE)
    private val paymentSpinner = Spinner(context)
    private val addLineButton = button("পণ্য অর্ডারে যোগ করুন") { addSelectedLine() }
    private val submitButton = button("অর্ডার তৈরি করুন") { submit() }
    private var currentState = OwnOrderIntakeState()

    init {
        isFillViewport = true
        content.addView(text("OWN BUSINESS  /  ORDER INTAKE", 11f, BRAND, true))
        content.addView(text("নতুন নিজস্ব অর্ডার", 26f, INK, true), spaced())
        content.addView(text(
            "শুধু সক্রিয় Own Business catalogue থেকে পণ্য নির্বাচন করা যাবে। মূল্য server-side canonical product price থেকে snapshot হবে।",
            13f, MUTED
        ), spaced())
        content.addView(status, spaced())
        content.addView(button("ক্যাটালগ আবার লোড করুন") { actions.loadProducts() }, spaced())
        section("১. গ্রাহকের তথ্য")
        field("গ্রাহকের নাম", customerName)
        field("ফোন নম্বর", phone)
        field("ডেলিভারি ঠিকানা", address)
        field("অর্ডার নোট", notes)
        section("২. অর্ডারের পণ্য")
        content.addView(text("Own catalogue product", 12f, MUTED, true), spaced())
        content.addView(productSpinner, spaced())
        content.addView(quantityInput, spaced())
        content.addView(addLineButton, spaced())
        content.addView(lineContainer, spaced())
        content.addView(subtotal, spaced())
        content.addView(text(
            "এটি preview মাত্র। Backend নিজস্ব পণ্যের বর্তমান selling price দিয়ে মোট পুনর্গণনা করবে। Discount, tax ও delivery charge এখানে শূন্য; কোনো অঘোষিত formula প্রয়োগ হয় না।",
            11f, MUTED
        ), spaced())
        section("৩. পেমেন্ট নির্দেশনা")
        content.addView(text("Customer payment method (record only)", 12f, MUTED, true), spaced())
        paymentSpinner.adapter = ArrayAdapter(
            context,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("cod", "cash", "bkash", "nagad", "rocket", "bank_transfer", "other")
        )
        content.addView(paymentSpinner, spaced())
        content.addView(error, spaced())
        content.addView(result, spaced())
        content.addView(submitButton, spaced())
        content.addView(button("বাতিল করে অর্ডার তালিকায় ফিরুন") { actions.cancel() }, spaced())
        addView(content)
        quantityInput.setText("1")
        actions.loadProducts()
    }

    fun render(state: OwnOrderIntakeState) {
        currentState = state
        status.text = when {
            state.productsLoading -> "Own catalogue লোড হচ্ছে…"
            state.productError != null -> "পণ্য ক্যাটালগ লোড হয়নি। Retry করুন।"
            state.products.isEmpty() -> "কোনো সক্রিয় Own product নেই। আগে Own Product Management-এ পণ্য সক্রিয় করুন।"
            else -> "${state.products.size}টি সক্রিয় Own product পাওয়া গেছে।"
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
            lineContainer.addView(text("এখনও কোনো পণ্য যোগ করা হয়নি।", 12f, MUTED))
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
                    "${product?.title ?: line.productId}\n${line.quantity} × ${product?.let { money(it.sellingPrice) } ?: "—"}",
                    13f, INK, true
                ), LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(button("বাদ দিন") { actions.removeLine(line.productId) }.apply {
                    isEnabled = !state.submitting && state.result == null
                })
                lineContainer.addView(row, spaced())
            }
        }
        subtotal.text = "Preview subtotal: ${money(state.subtotalPreview)}"
        error.text = state.productError ?: state.error.orEmpty()
        error.visibility = if (error.text.isBlank()) View.GONE else View.VISIBLE
        result.text = state.result?.let {
            "অর্ডার তৈরি হয়েছে: #${it.orderId}\nStatus: ${it.status} • ${it.itemCount}টি পণ্য লাইন\nServer subtotal/total: ${money(it.totalAmount)}" +
                if (it.idempotentReplay) "\nএটি আগের সফল request-এর নিরাপদ পুনরুদ্ধার।" else ""
        }.orEmpty()
        result.visibility = if (result.text.isBlank()) View.GONE else View.VISIBLE
        val locked = state.submitting || state.result != null
        listOf(customerName, phone, address, notes).forEach { it.isEnabled = !locked }
        paymentSpinner.isEnabled = !locked
        submitButton.isEnabled = !locked && !state.productsLoading && state.products.isNotEmpty()
        submitButton.text = when {
            state.submitting -> "অর্ডার সংরক্ষণ হচ্ছে…"
            state.result != null -> "অর্ডার সফলভাবে তৈরি হয়েছে"
            state.retryRequest != null -> "একই request নিরাপদে Retry করুন"
            else -> "অর্ডার তৈরি করুন"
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
