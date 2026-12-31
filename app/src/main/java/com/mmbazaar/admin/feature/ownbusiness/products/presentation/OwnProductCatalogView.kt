package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.content.Context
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
    private val products = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
    }
    private val editor = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = cardBackground()
        setPadding(dp(16), dp(16), dp(16), dp(16))
        visibility = View.GONE
    }
    private val titleInput = field(context.getString(R.string.own_product_name_hint))
    private val priceInput = field(context.getString(R.string.own_product_selling_price_hint), decimal = true)
    private val previousPriceInput = field(context.getString(R.string.own_product_previous_price_hint), decimal = true)
    private val brandInput = field(context.getString(R.string.own_product_brand_hint))
    private val descriptionInput = field(context.getString(R.string.own_product_description_hint), multiline = true)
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
    private var suppressChanges = false
    private var suppressFilterChanges = false

    init {
        isFillViewport = true
        content.addView(label("MM BAZAAR  /  OWN BUSINESS", 12f, AdminDesignTokens.light.textSecondary))
        content.addView(label(context.getString(R.string.own_product_management_title), 27f, AdminDesignTokens.light.textPrimary, true))
        content.addView(status, matchWidth())
        content.addView(button(context.getString(R.string.own_common_refresh)) { actions.onReload() }, spaced())
        val search = field(context.getString(R.string.own_product_search_hint))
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
        categoryFilterSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!suppressFilterChanges) actions.onFilterCategory(currentCategories.getOrNull(position - 1)?.id)
            }
        }
        activeFilterSpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf(context.getString(R.string.own_product_all_statuses), context.getString(R.string.own_common_active), context.getString(R.string.own_common_inactive))
        )
        activeFilterSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (!suppressFilterChanges) actions.onFilterActive(listOf("all", "active", "inactive").getOrElse(position) { "all" })
            }
        }
        content.addView(button(context.getString(R.string.own_product_add_new)) { actions.onCreate() }, spaced())
        content.addView(products, spaced())
        buildEditor()
        content.addView(editor, spaced())
        addView(content)
    }

    fun render(state: OwnProductCatalogState) {
        status.text = when {
            state.isLoading -> context.getString(R.string.own_product_loading)
            state.isUploadingImage -> context.getString(R.string.own_product_image_uploading)
            state.permissionDenied -> context.getString(R.string.own_product_permission_denied)
            state.error != null -> state.error
            state.errorMessage != null -> productMessage(state.errorMessage)
            state.success != null -> state.success
            state.successMessage != null -> productMessage(state.successMessage)
            state.visibleProducts.isEmpty() -> context.getString(R.string.own_product_empty)
            else -> context.getString(R.string.own_product_count, state.visibleProducts.size)
        }
        status.setTextColor(
            if (state.error != null || state.errorMessage != null || state.permissionDenied) AdminDesignTokens.Status.error
            else AdminDesignTokens.light.textSecondary
        )
        products.removeAllViews()
        currentCategories = state.categories
        suppressFilterChanges = true
        categoryFilterSpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            listOf(context.getString(R.string.own_product_all_categories)) + state.categories.map { it.name }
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
                    val preview = imageView(context.getString(R.string.own_product_image_description, product.title))
                    card.addView(preview, LinearLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT, dp(156)
                    ).apply { topMargin = dp(6) })
                    loadImage(url, preview)
                }
                card.addView(
                    label(
                        "৳ ${product.sellingPrice.toPlainString()}  •  " +
                            if (product.isActive) context.getString(R.string.own_common_active) else context.getString(R.string.own_common_inactive),
                        14f,
                        if (product.isActive) AdminDesignTokens.Status.success else AdminDesignTokens.Status.error
                    )
                )
                product.previousPrice?.let { previous ->
                    card.addView(label(context.getString(R.string.own_product_previous_price, previous.toPlainString()), 12f, AdminDesignTokens.light.textTertiary))
                }
                val categoryName = currentCategories.firstOrNull { it.id == product.categoryId }?.name
                if (!categoryName.isNullOrBlank()) {
                    card.addView(label(context.getString(R.string.own_product_category, categoryName), 12f, AdminDesignTokens.light.textSecondary))
                }
                if (product.brand.isNotBlank()) {
                    card.addView(label(context.getString(R.string.own_product_brand, product.brand), 13f, AdminDesignTokens.light.textTertiary))
                }
                if (product.description.isNotBlank()) {
                    card.addView(label(product.description, 12f, AdminDesignTokens.light.textSecondary))
                }
                if (!product.imageUrl.isNullOrBlank()) {
                    card.addView(label(context.getString(R.string.own_product_image_attached), 12f, AdminDesignTokens.Status.success))
                }
                val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                row.addView(
                    button(context.getString(R.string.own_common_edit)) { actions.onEdit(product.id) },
                    LinearLayout.LayoutParams(0, dp(44), 1f).apply { marginEnd = dp(6) }
                )
                row.addView(
                    button(if (product.isActive) context.getString(R.string.own_product_deactivate) else context.getString(R.string.own_product_activate)) {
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

    private fun productMessage(message: OwnProductCatalogMessage): String = context.getString(when (message) {\n        OwnProductCatalogMessage.LOAD_FAILED -> R.string.own_product_load_failed\n        OwnProductCatalogMessage.IMAGE_UPLOAD_FAILED -> R.string.own_product_image_upload_failed\n        OwnProductCatalogMessage.IMAGE_UPLOAD_SUCCEEDED -> R.string.own_product_image_upload_succeeded\n        OwnProductCatalogMessage.INVALID_PRICES -> R.string.own_product_invalid_prices\n        OwnProductCatalogMessage.INVALID_PRODUCT -> R.string.own_product_invalid_data\n        OwnProductCatalogMessage.SAVE_FAILED -> R.string.own_product_save_failed\n        OwnProductCatalogMessage.SAVE_SUCCEEDED -> R.string.own_product_save_succeeded\n        OwnProductCatalogMessage.PRODUCT_ACTIVATED -> R.string.own_product_activated\n        OwnProductCatalogMessage.PRODUCT_DEACTIVATED -> R.string.own_product_deactivated\n        OwnProductCatalogMessage.STATUS_CHANGE_FAILED -> R.string.own_product_status_change_failed\n    })\n\n    private fun productMessage(message: OwnProductCatalogMessage): String = context.getString(when (message) {
        OwnProductCatalogMessage.LOAD_FAILED -> R.string.own_product_load_failed
        OwnProductCatalogMessage.IMAGE_UPLOAD_FAILED -> R.string.own_product_image_upload_failed
        OwnProductCatalogMessage.IMAGE_UPLOAD_SUCCEEDED -> R.string.own_product_image_upload_succeeded
        OwnProductCatalogMessage.INVALID_PRICES -> R.string.own_product_invalid_prices
        OwnProductCatalogMessage.INVALID_PRODUCT -> R.string.own_product_invalid_data
        OwnProductCatalogMessage.SAVE_FAILED -> R.string.own_product_save_failed
        OwnProductCatalogMessage.SAVE_SUCCEEDED -> R.string.own_product_save_succeeded
        OwnProductCatalogMessage.PRODUCT_ACTIVATED -> R.string.own_product_activated
        OwnProductCatalogMessage.PRODUCT_DEACTIVATED -> R.string.own_product_deactivated
        OwnProductCatalogMessage.STATUS_CHANGE_FAILED -> R.string.own_product_status_change_failed
    })

    private fun buildEditor() {
        editor.addView(label(context.getString(R.string.own_product_information), 19f, AdminDesignTokens.light.textPrimary, true))
        listOf(titleInput, priceInput, previousPriceInput, brandInput, descriptionInput).forEach {
            editor.addView(it, spaced())
        }
        imageButton = button(context.getString(R.string.own_product_select_image)) { actions.onSelectImage() }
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
        saveButton = button(context.getString(R.string.own_common_save)) { actions.onSave() }
        editor.addView(saveButton, spaced())
        editor.addView(button(context.getString(R.string.own_common_cancel)) { actions.onCancel() }, spaced())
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
        val names = listOf(context.getString(R.string.own_product_select_category)) + state.categories.map { it.name }
        categorySpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item, names
        )
        val selected = state.categories.indexOfFirst { it.id == draft.categoryId }
        categorySpinner.setSelection(if (selected >= 0) selected + 1 else 0)
        imageStatus.text = if (draft.imageUrl.isNullOrBlank()) {
            editorImagePreview.setImageDrawable(null)
            context.getString(R.string.own_product_no_image)
        } else {
            loadImage(draft.imageUrl, editorImagePreview)
            context.getString(R.string.own_product_image_is_attached)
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
