package com.mmbazaar.admin.feature.resellerbusiness.eligibility.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
import android.graphics.Color
import android.text.InputType
import android.view.View
import android.widget.*
import com.mmbazaar.admin.feature.resellerbusiness.eligibility.domain.ResellerEligibilityProduct
import com.mmbazaar.admin.feature.resellerbusiness.eligibility.domain.ResellerEligibilityState

class ResellerEligibilityView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun selectReseller(id: String)
        fun save(productId: String, eligible: Boolean, markup: String, delivery: String)
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val status = TextView(context).apply { textSize = 13f }
    private val resellerSpinner = Spinner(context)
    private val products = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var settingSpinner = false
    private var currentResellerId = ""

    init {
        setFillViewport(true)
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার পণ্য বরাদ্দ"
            textSize = 21f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        body.addView(status)
        body.addView(label("রিসেলার নির্বাচন করুন"))
        body.addView(resellerSpinner)
        resellerSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long
            ) {
                if (!settingSpinner) {
                    val selected = parent?.getItemAtPosition(position)?.toString().orEmpty()
                    val resellerId = selected.substringBefore(" · ")
                    if (resellerId.isNotBlank() && resellerId != currentResellerId) {
                        currentResellerId = resellerId
                        actions.selectReseller(resellerId)
                    }
                }
            }
        }
        body.addView(Button(context).apply {
            text = "রিসেলার তালিকা রিফ্রেশ"; isAllCaps = false
            setOnClickListener { actions.reload() }
        })
        body.addView(label("প্রকাশিত ক্যাটালগ থেকে পণ্য নির্বাচন করুন"))
        body.addView(products)
    }

    fun render(state: ResellerEligibilityState) {
        status.text = when {
            state.loading -> "লোড হচ্ছে…"
            state.saving -> "সংরক্ষণ হচ্ছে…"
            state.error != null -> state.error
            else -> "Reseller: " + state.selectedResellerName + " · Status: " +
                state.selectedResellerStatus + " · Per-reseller markup: " +
                (state.resellerMarkupPercent?.toPlainString() ?: "Not set") +
                "\nPricing: " + (if (state.pricingConfigured) "Configured" else "Not configured") +
                " · Delivery: " + (if (state.deliveryConfigured) "Configured" else "Not configured") +
                "\n" + state.message.orEmpty()
        }
        val options = state.resellers.map { it.id + " · " + it.name + " · " + it.status }
        settingSpinner = true
        resellerSpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item, options
        )
        val selectedIndex = state.resellers.indexOfFirst { it.id == state.selectedResellerId }
        if (selectedIndex >= 0) resellerSpinner.setSelection(selectedIndex)
        currentResellerId = state.selectedResellerId
        settingSpinner = false

        products.removeAllViews()
        if (state.products.isEmpty()) {
            products.addView(TextView(context).apply {
                text = "প্রথমে ক্যাটালগে পণ্য sync ও publish করুন।"
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(12), 0, dp(12))
            })
        }
        state.products.forEach { product -> products.addView(productCard(product)) }
    }

    private fun productCard(product: ResellerEligibilityProduct): LinearLayout {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(10))
            setBackgroundColor(Color.WHITE)
        }
        card.addView(TextView(context).apply {
            text = product.title + "\n" + product.sourceSector + " · " + product.sourceProductId +
                "\nSource base ৳" + product.sourceBasePrice +
                "\nCurrent customer price: " + (product.customerPrice?.let { "৳$it" } ?: "Not calculated") +
                "\nDelivery charge: " + (product.deliveryCharge?.let { "৳$it" } ?: "Not configured")
            textSize = 14f
            setTextColor(AdminDesignTokens.light.textPrimary)
        })
        val eligible = CheckBox(context).apply {
            text = "এই রিসেলারকে পণ্যটি দিন"
            isChecked = product.eligible
        }
        card.addView(eligible)
        val markup = EditText(context).apply {
            hint = "Markup override % (per-reseller-product scope)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(if (product.eligible) product.markupPercent?.toPlainString().orEmpty() else "")
        }
        card.addView(markup)
        val delivery = EditText(context).apply {
            hint = "Delivery override ৳ (optional)"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(if (product.eligible) product.deliveryChargeOverride?.toPlainString().orEmpty() else "")
        }
        card.addView(delivery)
        card.addView(Button(context).apply {
            text = "বরাদ্দ সংরক্ষণ"; isAllCaps = false
            setOnClickListener {
                actions.save(
                    product.catalogueProductId, eligible.isChecked,
                    markup.text.toString(), delivery.text.toString()
                )
            }
        })
        return card
    }

    private fun label(value: String) = TextView(context).apply {
        text = value; textSize = 13f; setTextColor(AdminDesignTokens.light.textSecondary)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
