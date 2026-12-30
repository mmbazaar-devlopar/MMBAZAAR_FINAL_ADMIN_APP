package com.mmbazaar.admin.feature.resellerbusiness.catalogue.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
import android.graphics.Color
import android.text.InputType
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

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val status = TextView(context).apply { textSize = 13f }
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val search = EditText(context).apply {
        hint = "পণ্যের নাম / Source ID দিয়ে খুঁজুন"
        setSingleLine(true)
    }
    private val sector = Spinner(context)
    private val publish = CheckBox(context).apply { text = "Reseller App ও Website-এ প্রকাশ করুন" }
    private val fields = mutableListOf<EditText>()
    private var selectedProduct: ResellerCatalogueProduct? = null
    private var allProducts: List<ResellerCatalogueProduct> = emptyList()

    init {
        setFillViewport(true)
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার ক্যাটালগ"
            textSize = 21f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        body.addView(status)
        body.addView(label("ক্যাটালগ খুঁজুন"))
        body.addView(search)
        search.addTextChangedListener(SimpleTextWatcher { renderProducts() })
        sector.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf("Own Business", "Supplier Business")
        )
        body.addView(label("Source Business"))
        body.addView(sector)

        val hints = listOf(
            "Source Product ID", "Source Revision / Version", "Supplier ID (Supplier হলে)",
            "Product Title", "Brand", "Category", "Description", "Image URL",
            "Source Base / Supply Price", "Reseller Markup %", "Delivery Charge Override (optional)"
        )
        hints.forEachIndexed { index, hint ->
            body.addView(label(hint))
            val field = EditText(context).apply {
                this.hint = hint
                if (index in 8..10) {
                    inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or
                        (if (index == 9) InputType.TYPE_NUMBER_FLAG_SIGNED else 0)
                }
            }
            fields += field
            body.addView(field)
        }

        body.addView(publish)
        body.addView(Button(context).apply {
            text = "ক্যাটালগ সংরক্ষণ"
            isAllCaps = false
            setOnClickListener {
                val values = fields.map { it.text.toString().trim() }
                val product = selectedProduct
                actions.save(
                    if (sector.selectedItemPosition == 0) "own_business" else "supplier_business",
                    values[0], values[2], values[1], values[3], values[4], values[5],
                    values[6], values[7], values[8], values[9], values[10], publish.isChecked,
                    product?.sourceUpdatedAt, product?.sourceSnapshotJson ?: "{}"
                )
            }
        })
        body.addView(Button(context).apply {
            text = "নতুন / ফর্ম পরিষ্কার"; isAllCaps = false
            setOnClickListener { clearForm() }
        })
        body.addView(Button(context).apply {
            text = "Own + Supplier থেকে পণ্য Sync"; isAllCaps = false
            setOnClickListener { actions.syncSources() }
        })
        body.addView(Button(context).apply {
            text = "রিফ্রেশ"; isAllCaps = false
            setOnClickListener { actions.reload() }
        })
        body.addView(label("সংরক্ষিত পণ্য"))
        body.addView(list)
    }

    fun render(state: ResellerCatalogueState) {
        allProducts = state.products
        status.text = when {
            state.loading -> "লোড হচ্ছে…"
            state.saving -> "সংরক্ষণ হচ্ছে…"
            state.error != null -> state.error
            else -> "Pricing: " + (if (state.pricingConfigured) "Configured" else "Not configured") +
                " · Delivery: " + (if (state.deliveryConfigured) "Configured" else "Not configured") +
                "\n" + state.message.orEmpty()
        }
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
            list.addView(TextView(context).apply {
                text = if (allProducts.isEmpty()) "এখনও কোনো পণ্য sync হয়নি।" else "মিল পাওয়া যায়নি।"
                setTextColor(Color.DKGRAY)
                setPadding(0, dp(12), 0, dp(12))
            })
        }
        filtered.forEach { product ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(Color.WHITE)
            }
            card.addView(TextView(context).apply {
                text = product.title + "\n" + product.sourceSector + " · " + product.sourceProductId +
                    "\nBase ৳" + product.sourceBasePrice + " · Markup " +
                    (product.markupPercent?.toPlainString() ?: "—") + "% · Customer ৳" +
                    (product.customerPrice?.toPlainString() ?: "—") +
                    "\nDelivery override: " +
                    (product.deliveryChargeOverride?.let { "৳" + it.toPlainString() } ?: "Policy default") +
                    "\n" + if (product.published) "Published" else "Draft"
                textSize = 14f
                setTextColor(AdminDesignTokens.light.textPrimary)
            })
            card.addView(Button(context).apply {
                text = "সম্পাদনা / প্রকাশনা নিয়ন্ত্রণ"; isAllCaps = false
                setOnClickListener { edit(product) }
            })
            list.addView(card, LayoutParams(-1, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            })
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
        fields.forEachIndexed { index, field ->
            field.isEnabled = index == 9 || index == 10
        }
        sector.isEnabled = false
        status.text = "সম্পাদনা: " + product.title +
            " · Source identity, details ও base price অপরিবর্তনীয়; শুধু markup, delivery override ও publication পরিবর্তনযোগ্য।"
        smoothScrollTo(0, 0)
    }

    private fun clearForm() {
        selectedProduct = null
        fields.forEach { it.text.clear(); it.isEnabled = true }
        publish.isChecked = false
        sector.isEnabled = true
        sector.setSelection(0)
        status.text = "নতুন source snapshot যোগ করুন অথবা তালিকা থেকে পণ্য সম্পাদনা করুন।"
    }

    private fun label(value: String) = TextView(context).apply {
        text = value
        textSize = 13f
        setTextColor(AdminDesignTokens.light.textSecondary)
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class SimpleTextWatcher(private val changed: () -> Unit) : android.text.TextWatcher {
        override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
        override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = changed()
        override fun afterTextChanged(s: android.text.Editable?) = Unit
    }
}
