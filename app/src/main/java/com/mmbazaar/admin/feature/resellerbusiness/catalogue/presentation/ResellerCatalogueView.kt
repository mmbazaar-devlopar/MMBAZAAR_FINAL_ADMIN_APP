package com.mmbazaar.admin.feature.resellerbusiness.catalogue.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.widget.*
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.domain.ResellerCatalogueProduct
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.domain.ResellerCatalogueState

class ResellerCatalogueView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun syncSources()
        fun save(
            sector: String, id: String, supplier: String, revision: String, title: String,
            brand: String, category: String, description: String, image: String, base: String,
            markup: String, delivery: String, published: Boolean, sourceUpdatedAt: String?,
            sourceSnapshotJson: String
        )
    }

    private val palette = AdminDesignTokens.light
    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(AdminDesignTokens.Layout.space4Dp), dp(AdminDesignTokens.Layout.space3Dp),
            dp(AdminDesignTokens.Layout.space4Dp), dp(AdminDesignTokens.Layout.space6Dp))
        setBackgroundColor(palette.canvas)
    }
    private val status = TextView(context).apply {
        textSize = 13f
        setTextColor(palette.textSecondary)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = surfaceBackground(palette.surface, palette.border, AdminDesignTokens.Layout.compactRadiusDp)
    }
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val search = EditText(context).apply {
        hint = "পণ্যের নাম / Source ID দিয়ে খুঁজুন"
        setSingleLine(true)
        textSize = 14f
        setTextColor(palette.textPrimary)
        setHintTextColor(palette.textTertiary)
        setPadding(dp(12), dp(10), dp(12), dp(10))
        background = fieldBackground()
    }
    private val sector = Spinner(context)
    private val publish = CheckBox(context).apply {
        text = "Reseller App ও Website-এ প্রকাশ করুন"
        textSize = 14f
        setTextColor(palette.textPrimary)
        minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
        buttonTintList = android.content.res.ColorStateList.valueOf(palette.reseller)
    }
    private val fields = mutableListOf<EditText>()
    private lateinit var saveButton: TextView
    private lateinit var clearButton: TextView
    private lateinit var syncButton: TextView
    private lateinit var reloadButton: TextView
    private var selectedProduct: ResellerCatalogueProduct? = null
    private var allProducts: List<ResellerCatalogueProduct> = emptyList()
    private var busy = false

    init {
        setFillViewport(true)
        setBackgroundColor(palette.canvas)
        isVerticalScrollBarEnabled = false
        addView(body)

        body.addView(TextView(context).apply {
            text = "রিসেলার ক্যাটালগ"
            textSize = 22f
            setTextColor(palette.textPrimary)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, dp(4))
        })
        body.addView(TextView(context).apply {
            text = "অনুমোদিত Own ও Supplier source থেকে পণ্য সংরক্ষণ, মূল্য নির্ধারণ এবং প্রকাশনা পরিচালনা করুন।"
            textSize = 13f
            setTextColor(palette.textSecondary)
            setPadding(0, 0, 0, dp(12))
        })
        body.addView(status, spacedParams(bottom = 12))

        body.addView(sectionTitle("ক্যাটালগ অনুসন্ধান"))
        body.addView(search, spacedParams(bottom = 12))
        search.addTextChangedListener(SimpleTextWatcher { renderProducts() })

        sector.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf("Own Business", "Supplier Business")
        ).also { it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        body.addView(label("Source Business"))
        body.addView(sector, spacedParams(bottom = 12))

        body.addView(sectionTitle("Source snapshot ও Reseller configuration"))
        val hints = listOf(
            "Source Product ID", "Source Revision / Version", "Supplier ID (Supplier হলে)",
            "Product Title", "Brand", "Category", "Description", "Image URL",
            "Source Base / Supply Price", "Reseller Markup %", "Delivery Charge Override (optional)"
        )
        hints.forEachIndexed { index, hint ->
            body.addView(label(hint))
            val field = EditText(context).apply {
                this.hint = hint
                textSize = 14f
                setTextColor(palette.textPrimary)
                setHintTextColor(palette.textTertiary)
                setPadding(dp(12), dp(10), dp(12), dp(10))
                background = fieldBackground()
                minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
                if (index in 8..10) {
                    inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or
                        (if (index == 9) InputType.TYPE_NUMBER_FLAG_SIGNED else 0)
                }
            }
            fields += field
            body.addView(field, spacedParams(bottom = 8))
        }

        body.addView(publish, spacedParams(bottom = 12))
        saveButton = actionButton("ক্যাটালগ সংরক্ষণ", primary = true) {
            val values = fields.map { it.text.toString().trim() }
            val product = selectedProduct
            actions.save(
                if (sector.selectedItemPosition == 0) "own_business" else "supplier_business",
                values[0], values[2], values[1], values[3], values[4], values[5],
                values[6], values[7], values[8], values[9], values[10], publish.isChecked,
                product?.sourceUpdatedAt, product?.sourceSnapshotJson ?: "{}"
            )
        }
        body.addView(saveButton, spacedParams(bottom = 8))
        clearButton = actionButton("নতুন / ফর্ম পরিষ্কার", primary = false) { clearForm() }
        body.addView(clearButton, spacedParams(bottom = 8))
        syncButton = actionButton("Own + Supplier থেকে পণ্য Sync", primary = false) { actions.syncSources() }
        body.addView(syncButton, spacedParams(bottom = 8))
        reloadButton = actionButton("রিফ্রেশ", primary = false) { actions.reload() }
        body.addView(reloadButton, spacedParams(bottom = 20))

        body.addView(sectionTitle("সংরক্ষিত পণ্য"))
        body.addView(list)
    }

    fun render(state: ResellerCatalogueState) {
        allProducts = state.products
        busy = state.loading || state.saving
        status.text = when {
            state.loading -> "ক্যাটালগ ও source snapshot লোড হচ্ছে…"
            state.saving -> "পরিবর্তন সংরক্ষণ হচ্ছে…"
            state.error != null -> "সমস্যা: " + state.error
            else -> "Pricing: " + (if (state.pricingConfigured) "Configured" else "Not configured") +
                "  •  Delivery: " + (if (state.deliveryConfigured) "Configured" else "Not configured") +
                (state.message?.takeIf { it.isNotBlank() }?.let { "\n$it" } ?: "")
        }
        status.setTextColor(if (state.error != null) AdminDesignTokens.Status.error else palette.textSecondary)
        setActionEnabled(saveButton, !busy)
        setActionEnabled(clearButton, !busy)
        setActionEnabled(syncButton, !busy)
        setActionEnabled(reloadButton, !busy)
        renderProducts()
    }

    private fun renderProducts() {
        list.removeAllViews()
        val query = search.text.toString().trim()
        val filtered = allProducts.filter { product ->
            query.isBlank() || listOf(
                product.title, product.sourceProductId, product.sourceSector,
                product.sourceSupplierId.orEmpty(), product.category, product.brand
            ).any { it.contains(query, ignoreCase = true) }
        }
        if (filtered.isEmpty()) {
            val empty = TextView(context).apply {
                text = if (allProducts.isEmpty()) "এখনও কোনো পণ্য sync হয়নি। Source sync করে শুরু করুন।"
                    else "এই অনুসন্ধানের সঙ্গে মেলে এমন কোনো পণ্য পাওয়া যায়নি।"
                textSize = 13f
                setTextColor(palette.textSecondary)
                setPadding(dp(16), dp(18), dp(16), dp(18))
                background = surfaceBackground(palette.surface, palette.border, AdminDesignTokens.Layout.cardRadiusDp)
            }
            list.addView(empty, spacedParams(bottom = 8))
        }
        filtered.forEach { product ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(14), dp(14), dp(12))
                background = surfaceBackground(palette.surface, palette.border, AdminDesignTokens.Layout.cardRadiusDp)
                elevation = dp(1).toFloat()
            }
            card.addView(TextView(context).apply {
                text = product.title
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(palette.textPrimary)
            })
            card.addView(TextView(context).apply {
                text = product.sourceSector.replace('_', ' ').uppercase() + "  •  Source ID: " + product.sourceProductId +
                    "\nBase ৳" + product.sourceBasePrice + "  •  Markup " +
                    (product.markupPercent?.toPlainString() ?: "—") + "%  •  Customer ৳" +
                    (product.customerPrice?.toPlainString() ?: "—") +
                    "\nDelivery override: " +
                    (product.deliveryChargeOverride?.let { "৳" + it.toPlainString() } ?: "Policy default")
                textSize = 13f
                setTextColor(palette.textSecondary)
                setLineSpacing(dp(3).toFloat(), 1f)
                setPadding(0, dp(6), 0, dp(10))
            })
            val publication = TextView(context).apply {
                text = if (product.published) "প্রকাশিত" else "Draft"
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(if (product.published) AdminDesignTokens.Status.success else AdminDesignTokens.Status.warning)
            }
            card.addView(publication)
            card.addView(actionButton("সম্পাদনা / প্রকাশনা নিয়ন্ত্রণ", primary = false) { edit(product) })
            list.addView(card, spacedParams(bottom = 10))
        }
    }

    private fun edit(product: ResellerCatalogueProduct) {
        selectedProduct = product
        sector.setSelection(if (product.sourceSector == "own_business") 0 else 1)
        val values = listOf(
            product.sourceProductId, product.sourceRevision, product.sourceSupplierId.orEmpty(),
            product.title, product.brand, product.category, product.description,
            product.imageUrl.orEmpty(), product.sourceBasePrice.toPlainString(),
            product.markupPercent?.toPlainString().orEmpty(),
            product.deliveryChargeOverride?.toPlainString().orEmpty()
        )
        values.forEachIndexed { index, value -> fields[index].setText(value) }
        publish.isChecked = product.published
        fields.forEachIndexed { index, field -> field.isEnabled = index == 9 || index == 10 }
        sector.isEnabled = false
        status.text = "সম্পাদনা: " + product.title +
            " · Source identity, details ও base price অপরিবর্তনীয়; শুধু markup, delivery override ও publication পরিবর্তনযোগ্য।"
        status.setTextColor(palette.textSecondary)
        smoothScrollTo(0, 0)
    }

    private fun clearForm() {
        selectedProduct = null
        fields.forEach { it.text.clear(); it.isEnabled = true }
        publish.isChecked = false
        sector.isEnabled = true
        sector.setSelection(0)
        status.text = "নতুন source snapshot যোগ করুন অথবা তালিকা থেকে পণ্য সম্পাদনা করুন।"
        status.setTextColor(palette.textSecondary)
    }

    private fun sectionTitle(value: String) = TextView(context).apply {
        text = value
        textSize = 15f
        setTypeface(typeface, Typeface.BOLD)
        setTextColor(palette.textPrimary)
        setPadding(0, dp(8), 0, dp(8))
    }

    private fun label(value: String) = TextView(context).apply {
        text = value
        textSize = 12f
        setTextColor(palette.textSecondary)
        setPadding(0, 0, 0, dp(5))
    }

    private fun actionButton(value: String, primary: Boolean, onClick: () -> Unit) =
        TextView(context).apply {
            text = value
            textSize = 14f
            gravity = Gravity.CENTER
            setTypeface(typeface, Typeface.BOLD)
            minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setTextColor(if (primary) palette.onBrand else palette.reseller)
            background = surfaceBackground(
                if (primary) palette.brandAction else palette.surface,
                if (primary) palette.brandAction else palette.borderStrong,
                AdminDesignTokens.Layout.fieldRadiusDp
            )
            contentDescription = value
            setOnClickListener { if (isEnabled) onClick() }
        }

    private fun setActionEnabled(view: TextView, enabled: Boolean) {
        view.isEnabled = enabled
        view.alpha = if (enabled) 1f else 0.55f
    }

    private fun fieldBackground() = surfaceBackground(
        palette.surface, palette.border, AdminDesignTokens.Layout.fieldRadiusDp
    )

    private fun surfaceBackground(color: Int, stroke: Int, radiusDp: Int) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radiusDp).toFloat()
            setStroke(dp(1), stroke)
        }

    private fun spacedParams(bottom: Int = 0) =
        LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply {
            bottomMargin = dp(bottom)
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class SimpleTextWatcher(private val changed: () -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = changed()
        override fun afterTextChanged(s: android.text.Editable?) = Unit
    }
}
