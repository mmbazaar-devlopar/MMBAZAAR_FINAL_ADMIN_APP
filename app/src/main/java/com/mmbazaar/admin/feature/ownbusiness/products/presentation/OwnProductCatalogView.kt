package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory
import java.io.ByteArrayOutputStream
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger
import javax.net.ssl.HttpsURLConnection

/** Own Products UI component. No inventory/cost actions exist here. */
class OwnProductCatalogView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {

    interface Actions {
        fun onReload()
        fun onSearch(query: String)
        fun onFilterCategory(categoryId: String?)
        fun onFilterActive(value: String)
        fun onCreate()
        fun onEdit(productId: String)
        fun onSetActive(productId: String, active: Boolean)
        fun onDraftChanged(draft: OwnProductDraft)
        fun onSelectImage()
        fun onSave()
        fun onCancel()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(24), dp(20), dp(24))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private lateinit var exportButton: Button
    private val products = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }
    private val editor = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(16), dp(16), dp(16))
        visibility = View.GONE
    }
    private val titleInput = field("পণ্যের নাম")
    private val priceInput = field("বিক্রয় মূল্য", decimal = true)
    private val previousPriceInput = field("পূর্বের মূল্য (ঐচ্ছিক)", decimal = true)
    private val brandInput = field("ব্র্যান্ড (ঐচ্ছিক)")
    private val descriptionInput = field("বিবরণ (ঐচ্ছিক)", multiline = true)
    private val categorySpinner = Spinner(context)
    private val categoryFilterSpinner = Spinner(context)
    private val activeFilterSpinner = Spinner(context)
    private lateinit var saveButton: Button
    private lateinit var imageButton: Button
    private val imageStatus = TextView(context)
    private val editorImagePreview = ImageView(context)
    private val imageExecutor = Executors.newSingleThreadExecutor()
    private val imageRequestIds = AtomicInteger(0)
    private var currentDraft: OwnProductDraft? = null
    private var currentCategories: List<OwnProductCategory> = emptyList()
    private var renderedState = OwnProductCatalogState()
    private var suppressChanges = false
    private var suppressFilterChanges = false

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, AdminDesignTokens.light.textSecondary))
        content.addView(label("পণ্য ব্যবস্থাপনা", 27f, AdminDesignTokens.light.textPrimary, true))
        content.addView(status, matchWidth())
        content.addView(button("রিফ্রেশ") { actions.onReload() }, spaced())
        val search = field("নাম বা ব্র্যান্ড দিয়ে খুঁজুন")
        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                actions.onSearch(s?.toString().orEmpty())
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        content.addView(search, spaced())
        val filters = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(categoryFilterSpinner, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginEnd = dp(6)
            })
            addView(activeFilterSpinner, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginStart = dp(6)
            })
        }
        content.addView(filters, spaced())
        exportButton = button("ফিল্টার করা পণ্য CSV শেয়ার") { shareProducts() }
        content.addView(exportButton, spaced())
        categoryFilterSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!suppressFilterChanges) actions.onFilterCategory(currentCategories.getOrNull(position - 1)?.id)
            }
        }
        activeFilterSpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf("সব অবস্থা", "সক্রিয়", "নিষ্ক্রিয়")
        )
        activeFilterSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!suppressFilterChanges) actions.onFilterActive(listOf("all", "active", "inactive").getOrElse(position) { "all" })
            }
        }
        content.addView(button("নতুন পণ্য যোগ করুন") { actions.onCreate() }, spaced())
        content.addView(products, spaced())
        buildEditor()
        content.addView(editor, spaced())
        addView(content)
    }

    fun render(state: OwnProductCatalogState) {
        renderedState = state
        exportButton.isEnabled = !state.isLoading && !state.permissionDenied && state.visibleProducts.isNotEmpty()
        status.text = when {
            state.isLoading -> "পণ্য ও বিভাগ লোড হচ্ছে…"
            state.isUploadingImage -> "পণ্যের ছবি আপলোড হচ্ছে…"
            state.permissionDenied -> "এই কাজের অনুমতি নেই। Admin/Staff permission যাচাই করুন।"
            state.error != null -> state.error
            state.success != null -> state.success
            state.visibleProducts.isEmpty() -> "কোনো পণ্য পাওয়া যায়নি।"
            else -> "${state.visibleProducts.size}টি পণ্য"
        }
        status.setTextColor(
            if (state.error != null || state.permissionDenied) AdminDesignTokens.Status.error
            else AdminDesignTokens.light.textSecondary
        )
        products.removeAllViews()
        currentCategories = state.categories
        suppressFilterChanges = true
        categoryFilterSpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf("সব বিভাগ") + state.categories.map { it.name }
        )
        categoryFilterSpinner.setSelection(
            state.categories.indexOfFirst { it.id == state.categoryFilterId }.let { if (it < 0) 0 else it + 1 }
        )
        activeFilterSpinner.setSelection(listOf("all", "active", "inactive").indexOf(state.activeFilter).coerceAtLeast(0))
        suppressFilterChanges = false
        if (!state.isLoading && !state.permissionDenied) {
            state.visibleProducts.forEach { product ->
                val card = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    background = cardBackground()
                    setPadding(dp(14), dp(12), dp(14), dp(12))
                }
                card.addView(label(product.title, 17f, AdminDesignTokens.light.textPrimary, true))
                product.imageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    val preview = imageView("পণ্যের ছবি: ${product.title}")
                    card.addView(preview, LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(156)
                    ).apply { topMargin = dp(6) })
                    loadImage(url, preview)
                }
                card.addView(
                    label(
                        "৳ ${product.sellingPrice.toPlainString()}  •  " +
                            if (product.isActive) "সক্রিয়" else "নিষ্ক্রিয়",
                        14f,
                        if (product.isActive) AdminDesignTokens.Status.success else AdminDesignTokens.Status.error
                    )
                )
                product.previousPrice?.let { previous ->
                    card.addView(label("পূর্বের মূল্য: ৳ ${previous.toPlainString()}", 12f, AdminDesignTokens.light.textTertiary))
                }
                val categoryName = currentCategories.firstOrNull { it.id == product.categoryId }?.name
                if (!categoryName.isNullOrBlank()) {
                    card.addView(label("বিভাগ: $categoryName", 12f, AdminDesignTokens.light.textSecondary))
                }
                if (product.brand.isNotBlank()) {
                    card.addView(label("ব্র্যান্ড: ${product.brand}", 13f, AdminDesignTokens.light.textTertiary))
                }
                if (product.description.isNotBlank()) {
                    card.addView(label(product.description, 12f, AdminDesignTokens.light.textSecondary))
                }
                if (!product.imageUrl.isNullOrBlank()) {
                    card.addView(label("পণ্যের ছবি সংযুক্ত", 12f, AdminDesignTokens.Status.success))
                }
                val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(
                    button("সম্পাদনা") { actions.onEdit(product.id) },
                    LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(6) }
                )
                row.addView(
                    button(if (product.isActive) "নিষ্ক্রিয় করুন" else "সক্রিয় করুন") {
                        actions.onSetActive(product.id, !product.isActive)
                    },
                    LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginStart = dp(6) }
                )
                card.addView(row, spaced())
                products.addView(card, spaced())
            }
        }
        renderEditor(state)
        if (state.draft != null) {
            saveButton.isEnabled = !state.isSaving && !state.isUploadingImage
            imageButton.isEnabled = !state.isUploadingImage
        }
    }

    private fun shareProducts() {
        val state = renderedState
        val products = state.visibleProducts
        if (state.isLoading || state.permissionDenied || products.isEmpty()) return
        val csv = OwnProductCatalogCsv.export(products, state.categories)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Own Business Product Catalogue")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        context.startActivity(Intent.createChooser(intent, "Own product catalogue শেয়ার করুন"))
    }

    private fun buildEditor() {
        editor.addView(label("পণ্যের তথ্য", 19f, AdminDesignTokens.light.textPrimary, true))
        listOf(titleInput, priceInput, previousPriceInput, brandInput, descriptionInput).forEach {
            editor.addView(it, spaced())
        }
        imageButton = button("পণ্যের ছবি নির্বাচন করুন") { actions.onSelectImage() }
        editorImagePreview.scaleType = ImageView.ScaleType.CENTER_CROP
        editorImagePreview.background = cardBackground()
        editor.addView(editorImagePreview, LinearLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(180)
        ).apply { topMargin = dp(8) })
        editor.addView(imageButton, spaced())
        imageStatus.textSize = 13f
        imageStatus.setTextColor(AdminDesignTokens.light.textSecondary)
        editor.addView(imageStatus, spaced())
        editor.addView(categorySpinner, spaced())
        saveButton = button("সংরক্ষণ") { actions.onSave() }
        editor.addView(saveButton, spaced())
        editor.addView(button("বাতিল") { actions.onCancel() }, spaced())
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                emitDraft()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        }
        listOf(titleInput, priceInput, previousPriceInput, brandInput, descriptionInput)
            .forEach { it.addTextChangedListener(watcher) }
        categorySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(
                parent: android.widget.AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                if (!suppressChanges) {
                    currentDraft?.let { draft ->
                        // An inactive category is not listed; showing the placeholder
                        // must not silently remove it from the product.
                        if (position == 0 && draft.categoryId != null &&
                            currentCategories.none { it.id == draft.categoryId }
                        ) return
                        val categoryId = currentCategories.getOrNull(position - 1)?.id
                        val updated = draft.copy(categoryId = categoryId)
                        currentDraft = updated
                        actions.onDraftChanged(updated)
                    }
                }
            }
        }
    }

    private fun renderEditor(state: OwnProductCatalogState) {
        val draft = state.draft
        editor.visibility = if (draft == null) View.GONE else View.VISIBLE
        if (draft == null) {
            currentDraft = null
            return
        }
        // The editor sits under the product list, so bring it into view when it opens.
        if (currentDraft == null) editor.post { smoothScrollTo(0, editor.top) }
        val draftChanged = draft != currentDraft
        currentDraft = draft
        currentCategories = state.categories
        if (!draftChanged) return

        suppressChanges = true
        titleInput.setText(draft.title)
        priceInput.setText(draft.sellingPrice)
        previousPriceInput.setText(draft.previousPrice)
        brandInput.setText(draft.brand)
        descriptionInput.setText(draft.description)
        val names = listOf("বিভাগ নির্বাচন করুন") + state.categories.map { it.name }
        categorySpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item, names
        )
        val selected = state.categories.indexOfFirst { it.id == draft.categoryId }
        categorySpinner.setSelection(if (selected >= 0) selected + 1 else 0)
        imageStatus.text = if (draft.imageUrl.isNullOrBlank()) {
            editorImagePreview.setImageDrawable(null)
            "এখনো কোনো ছবি যুক্ত করা হয়নি।"
        } else {
            loadImage(draft.imageUrl, editorImagePreview)
            "পণ্যের ছবি সংযুক্ত আছে।"
        }
        imageButton.isEnabled = !state.isUploadingImage
        saveButton.isEnabled = !state.isSaving && !state.isUploadingImage
        suppressChanges = false
    }

    private fun emitDraft() {
        if (suppressChanges) return
        val draft = currentDraft ?: return
        val updated = draft.copy(
            title = titleInput.text.toString(),
            sellingPrice = priceInput.text.toString(),
            previousPrice = previousPriceInput.text.toString(),
            brand = brandInput.text.toString(),
            description = descriptionInput.text.toString()
        )
        currentDraft = updated
        actions.onDraftChanged(updated)
    }

    private fun imageView(description: String) = ImageView(context).apply {
        contentDescription = description
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = cardBackground()
    }

    private fun loadImage(value: String, target: ImageView) {
        val uri = runCatching { java.net.URI(value) }.getOrNull() ?: return
        if (!uri.scheme.equals("https", true) ||
            !uri.path.orEmpty().contains("/storage/v1/object/public/product-images/")
        ) return
        val requestId = imageRequestIds.incrementAndGet()
        target.tag = "$requestId:$value"
        imageExecutor.execute {
            val bitmap = runCatching {
                val connection = URL(value).openConnection() as HttpsURLConnection
                connection.connectTimeout = 8_000
                connection.readTimeout = 8_000
                connection.instanceFollowRedirects = false
                try {
                    require(connection.responseCode in 200..299) { "Image request failed" }
                    val bytes = ByteArrayOutputStream().use { output ->
                        connection.inputStream.use { input ->
                            val buffer = ByteArray(8 * 1024)
                            var total = 0
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 8 * 1024 * 1024) { "Image too large" }
                                output.write(buffer, 0, count)
                            }
                        }
                        output.toByteArray()
                    }
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Invalid image" }
                    var sample = 1
                    while (bounds.outWidth / sample > 1000 || bounds.outHeight / sample > 1000) sample *= 2
                    BitmapFactory.decodeByteArray(
                        bytes, 0, bytes.size,
                        BitmapFactory.Options().apply { inSampleSize = sample }
                    )
                } finally {
                    connection.disconnect()
                }
            }.getOrNull()
            target.post {
                if (target.tag == "$requestId:$value" && bitmap != null) {
                    target.setImageBitmap(bitmap)
                }
            }
        }
    }

    override fun onDetachedFromWindow() {
        imageExecutor.shutdownNow()
        super.onDetachedFromWindow()
    }

    private fun field(
        hintText: String,
        decimal: Boolean = false,
        multiline: Boolean = false
    ) = EditText(context).apply {
        hint = hintText
        textSize = 15f
        setSingleLine(!multiline)
        if (decimal) inputType = android.text.InputType.TYPE_CLASS_NUMBER or
            android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        if (multiline) {
            minLines = 3
            gravity = android.view.Gravity.TOP
        }
    }

    private fun button(textValue: String, onClick: () -> Unit) =
        Button(context).apply {
            text = textValue
            isAllCaps = false
            setOnClickListener { onClick() }
        }

    private fun label(
        value: String,
        size: Float,
        color: Int,
        bold: Boolean = false
    ) = TextView(context).apply {
        text = value
        textSize = size
        setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        setPadding(0, dp(5), 0, dp(5))
    }

    private fun cardBackground() = GradientDrawable().apply {
        setColor(Color.WHITE)
        cornerRadius = dp(16).toFloat()
        setStroke(dp(1), AdminDesignTokens.light.border)
    }

    private fun spaced() = LinearLayout.LayoutParams(
        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun matchWidth() = LinearLayout.LayoutParams(
        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
        android.view.ViewGroup.LayoutParams.WRAP_CONTENT
    )

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
