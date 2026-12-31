package com.mmbazaar.admin.feature.supplier.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.feature.supplier.domain.SupplierDraft

class SupplierManagementView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(value: String)
        fun create()
        fun edit(id: String)
        fun onboarding(id: String)
        fun draftChanged(draft: SupplierDraft)
        fun save()
        fun cancel()
    }

    private val root = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val content = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var searchField: EditText? = null

    init {
        isFillViewport = true
        setBackgroundColor(BACKGROUND)
        addView(root)
        root.addView(label("সাপ্লায়ার ম্যানেজমেন্ট", 23f, INK, true))
        root.addView(label("যোগাযোগ ও API সংযোগের প্রাথমিক তথ্য", 13f, MUTED))
        val toolbar = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(button("নতুন সাপ্লায়ার") { actions.create() }, weighted())
            addView(button("রিফ্রেশ") { actions.reload() }, weighted())
        }
        root.addView(toolbar)
        searchField = field("নাম, ফোন, WhatsApp বা ঠিকানা দিয়ে খুঁজুন").apply {
            inputType = InputType.TYPE_CLASS_TEXT
            addTextChangedListener(SimpleTextWatcher { actions.search(it) })
        }
        root.addView(searchField)
        root.addView(content)
    }

    fun render(state: SupplierManagementState) {
        content.removeAllViews()
        state.error?.let { content.addView(message(it, AdminDesignTokens.Status.error)) }
        state.message?.let { content.addView(message(it, AdminDesignTokens.Status.success)) }
        if (state.loading) content.addView(message("সাপ্লায়ারের তথ্য লোড হচ্ছে…", MUTED))
        state.draft?.let { renderEditor(it, state.saving); return }
        if (state.suppliers.isEmpty() && !state.loading) {
            content.addView(card {
                addView(label("এখনো কোনো সাপ্লায়ার যোগ করা হয়নি।", 15f, INK, true))
                addView(label("প্রথমে একটি সাপ্লায়ার প্রোফাইল তৈরি করুন।", 12f, MUTED))
                addView(button("সাপ্লায়ার যোগ করুন") { actions.create() })
            })
            return
        }
        if (state.visibleSuppliers.isEmpty() && !state.loading) {
            content.addView(message("এই অনুসন্ধানে কোনো সাপ্লায়ার পাওয়া যায়নি।", MUTED))
        }
        state.visibleSuppliers.forEach { supplier ->
            content.addView(card {
                addView(label(supplier.name, 17f, INK, true))
                addView(label("ফোন: ${supplier.phone.ifBlank { "নেই" }}  •  WhatsApp: ${supplier.whatsapp.ifBlank { "নেই" }}", 12f, MUTED))
                if (supplier.address.isNotBlank()) addView(label(supplier.address, 12f, MUTED))
                addView(label("Integration: ${supplier.integrationKey}  •  API endpoint: ${if (supplier.apiEndpoint.isBlank()) "সেট করা নেই" else "সেট করা আছে"}", 12f, MUTED))
                addView(label("ব্যবসার নিয়ম: ${supplier.businessRulesStatus}  •  Pricing: ${supplier.pricingMode}  •  Markup: ${supplier.profitPercent}%", 12f, MUTED))
                addView(label("Delivery: ${supplier.deliveryCostMode}  •  Settlement: ${supplier.settlementMode}", 12f, MUTED))
                addView(label(if (supplier.automationEnabled) "Automation: Enabled" else "Automation: Disabled", 12f, MUTED))
                addView(button("প্রোফাইল সম্পাদনা") { actions.edit(supplier.id) })
                addView(button("Onboarding / KYC / Verification") { actions.onboarding(supplier.id) })
            })
        }
    }

    private fun renderEditor(draft: SupplierDraft, saving: Boolean) {
        content.addView(card {
            addView(label(if (draft.id.isBlank()) "নতুন সাপ্লায়ার" else "সাপ্লায়ার প্রোফাইল সম্পাদনা", 18f, INK, true))
            val name = editorField("সাপ্লায়ারের নাম", draft.name)
            val phone = editorField("ফোন নম্বর", draft.phone)
            val whatsapp = editorField("WhatsApp নম্বর", draft.whatsapp)
            val address = editorField("ঠিকানা", draft.address, multiline = true)
            val endpoint = editorField("API Endpoint (ঐচ্ছিক HTTPS URL)", draft.apiEndpoint)
            val integration = editorField("Integration: manual অথবা resellhat", draft.integrationKey)
            val markup = editorField("Customer price markup percentage (ঐচ্ছিক)", draft.profitPercent).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            }
            listOf(name, phone, whatsapp, address, endpoint, integration, markup).forEach(::addView)
            fun current() = draft.copy(
                name = name.text.toString(), phone = phone.text.toString(),
                whatsapp = whatsapp.text.toString(), address = address.text.toString(),
                apiEndpoint = endpoint.text.toString(), integrationKey = integration.text.toString(),
                profitPercent = markup.text.toString()
            )
            addView(button(if (saving) "সংরক্ষণ হচ্ছে…" else "সংরক্ষণ") {
                if (!saving) actions.draftChanged(current()).also { actions.save() }
            }.apply { isEnabled = !saving })
            addView(button("বাতিল") { actions.cancel() }.apply { isEnabled = !saving })
            addView(label("Markup supplier purchase cost-এর উপর প্রয়োগ হবে। এটি supplier-এর retained amount বা COD নয়। Product delivery charge আলাদাভাবে প্রতি পণ্যে সেট হবে।", 11f, MUTED))
        })
    }

    private fun editorField(hint: String, value: String, multiline: Boolean = false) =
        field(hint).apply {
            setText(value)
            inputType = if (multiline) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                else InputType.TYPE_CLASS_TEXT
            if (multiline) minLines = 2
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }

    private fun card(block: LinearLayout.() -> Unit) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Color.WHITE)
        setPadding(dp(14), dp(14), dp(14), dp(14))
        block()
        layoutParams = LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(10) }
    }

    private fun field(hint: String) = EditText(context).apply {
        this.hint = hint
        textSize = 14f
        setTextColor(INK)
        setHintTextColor(MUTED)
        background = rounded(Color.WHITE)
        setPadding(dp(12), dp(8), dp(12), dp(8))
    }

    private fun button(title: String, action: () -> Unit) = Button(context).apply {
        text = title
        isAllCaps = false
        textSize = 12f
        setOnClickListener { action() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(6))
        }

    private fun message(value: String, color: Int) = label(value, 13f, color)
    private fun rounded(color: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(12).toFloat()
        setStroke(dp(1), AdminDesignTokens.light.border)
    }
    private fun weighted() = LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class SimpleTextWatcher(private val changed: (String) -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
            changed(s?.toString().orEmpty())
        }
        override fun afterTextChanged(s: android.text.Editable?) = Unit
    }

    private companion object {
        val BACKGROUND = AdminDesignTokens.light.canvas
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
    }
}
