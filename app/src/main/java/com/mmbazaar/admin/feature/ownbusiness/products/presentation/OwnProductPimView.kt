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
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeDefinition
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMedia
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeTemplate

/** Own-only PIM surface: attribute dictionary, product values and media rights metadata. */
class OwnProductPimView(
    context: Context,
    private val productTitle: String,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun onBack()
        fun onReload()
        fun onSaveDefinition(value: OwnProductAttributeDefinition)
        fun onSaveValues(values: Map<String, String>)
        fun onSaveTemplate(value: OwnProductAttributeTemplate)
        fun onSaveMedia(value: OwnProductMedia)
        fun onUploadAsset(mediaId: String)
        fun onOpenAsset(assetId: String)
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(20), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = label("", 13f, AdminDesignTokens.light.textSecondary)
    private val definitions = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val values = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val mediaList = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val attributeKey = field("Attribute key (e.g. material)")
    private val attributeName = field("Display name")
    private val attributeType = field("Type: text / number / boolean / choice / multi_choice")
    private val allowedValues = field("Allowed values, comma separated (choice types)")
    private val categoryId = field("Category ID (blank = all Own categories)")
    private val templateCategoryId = field("Template category ID")
    private val templateName = field("Template name")
    private val templateDescription = field("Template description")
    private val templateRequiredIds = field("Required attribute IDs, comma separated")
    private val required = field("Required? true / false")
    private val mediaUrl = field("HTTPS media URL")
    private val mediaType = field("Media type: image / video / document")
    private val mediaAlt = field("Alt text / document description")
    private val mediaSource = field("Creator / source name")
    private val mediaRights = field("Usage rights: owned / licensed / permission_granted / public_domain / unknown")
    private val rightsReference = field("License / permission reference (when applicable)")
    private val rightsExpiry = field("Rights expiry YYYY-MM-DD (optional)")
    private val mediaOrder = field("Display order")
    private val valueInputs = linkedMapOf<String, EditText>()
    private var productId = ""
    private var editingDefinition: OwnProductAttributeDefinition? = null
    private var editingMedia: OwnProductMedia? = null
    private var editingTemplate: OwnProductAttributeTemplate? = null

    init {
        isFillViewport = true
        content.addView(button("← পণ্যের তালিকায় ফিরুন") { actions.onBack() }, spaced())
        content.addView(label("OWN BUSINESS  /  PRODUCT INFORMATION MANAGEMENT", 11f, AdminDesignTokens.light.textSecondary))
        content.addView(label("Product information & media", 25f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(label(productTitle, 15f, AdminDesignTokens.light.textSecondary), spaced())
        content.addView(status, spaced())
        content.addView(button("রিফ্রেশ") { if (productId.isNotBlank()) actions.onReload() }, spaced())

        content.addView(sectionTitle("১. Attribute dictionary"), spaced())
        content.addView(label("Category-aware product specification fields. Existing definitions are listed below.", 13f, AdminDesignTokens.light.textSecondary))
        listOf(attributeKey, attributeName, attributeType, allowedValues, categoryId, required).forEach { content.addView(it, spaced()) }
        content.addView(button("নতুন attribute definition সংরক্ষণ") { saveDefinition() }, spaced())
        content.addView(definitions, spaced())

        content.addView(sectionTitle("Category template & completeness"), spaced())
        content.addView(label("Category-specific required attribute template. Attribute IDs are shown in the dictionary above.", 13f, AdminDesignTokens.light.textSecondary))
        listOf(templateCategoryId, templateName, templateDescription, templateRequiredIds).forEach { content.addView(it, spaced()) }
        content.addView(button("Category template সংরক্ষণ") { saveTemplate() }, spaced())
        content.addView(label("Completeness score", 15f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(sectionTitle("২. Product attributes"), spaced())
        content.addView(label("প্রতিটি field-এর type ও required rule অনুযায়ী মান দিন। ফাঁকা optional value মুছে যাবে।", 13f, AdminDesignTokens.light.textSecondary))
        content.addView(values, spaced())
        content.addView(button("Product attributes সংরক্ষণ") { saveValues() }, spaced())

        content.addView(sectionTitle("৩. Media library & usage rights"), spaced())
        content.addView(label("এখানে media metadata ও rights declaration সংরক্ষণ হয়। Binary upload নয়; HTTPS source URL দিতে হবে।", 13f, AdminDesignTokens.light.textSecondary))
        listOf(mediaUrl, mediaType, mediaAlt, mediaSource, mediaRights, rightsReference, rightsExpiry, mediaOrder).forEach { content.addView(it, spaced()) }
        content.addView(button("Media metadata যোগ করুন") { saveMedia() }, spaced())
        content.addView(mediaList, spaced())
        addView(content)
    }

    fun bindProduct(id: String, productCategoryId: String? = null) {
        productId = id
        if (productCategoryId != null && templateCategoryId.text.isNullOrBlank()) {
            templateCategoryId.setText(productCategoryId)
            categoryId.setText(productCategoryId)
        }
    }

    fun render(state: OwnProductPimState) {
        status.text = when {
            state.loading -> "PIM তথ্য লোড হচ্ছে…"
            state.uploadingMediaId != null -> "Private media upload চলছে…"
            state.permissionDenied -> "এই Own PIM পরিচালনার অনুমতি নেই।"
            state.error != null -> state.error
            state.message != null -> state.message
            state.snapshot == null -> "PIM তথ্য পাওয়া যায়নি। রিফ্রেশ করুন।"
            else -> "Attribute: ${state.snapshot.definitions.size} • Media: ${state.snapshot.media.size}"
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) AdminDesignTokens.Status.error else AdminDesignTokens.light.textSecondary)
        content.isEnabled = !state.saving
        definitions.removeAllViews()
        values.removeAllViews()
        mediaList.removeAllViews()
        valueInputs.clear()
        val snapshot = state.snapshot ?: return

        if (snapshot.definitions.isEmpty()) {
            definitions.addView(label("এখনো কোনো attribute definition নেই। উপরের ফর্ম দিয়ে তৈরি করুন।", 13f, AdminDesignTokens.light.textSecondary))
        } else snapshot.definitions.forEach { definition ->
            definitions.addView(label(
                "${definition.displayName} • ${definition.key} • ${definition.dataType} • ID: ${definition.id}${if (definition.required) " • আবশ্যক" else ""}",
                13f, AdminDesignTokens.light.textPrimary, true
            ), spaced())
            definitions.addView(button("Definition সম্পাদনা") {
                editingDefinition = definition
                attributeKey.setText(definition.key)
                attributeName.setText(definition.displayName)
                attributeType.setText(definition.dataType)
                allowedValues.setText(definition.allowedValues.joinToString(", "))
                categoryId.setText(definition.categoryId.orEmpty())
                required.setText(definition.required.toString())
            }, spaced())
            val existing = snapshot.values.firstOrNull { it.attributeId == definition.id }?.value.orEmpty()
            val input = field(when (definition.dataType) {
                "choice" -> "একটি নির্বাচন: ${definition.allowedValues.joinToString(", ")}"
                "multi_choice" -> "একাধিক নির্বাচন comma separated: ${definition.allowedValues.joinToString(", ")}"
                "boolean" -> "true / false"
                else -> definition.dataType
            }).apply { setText(existing) }
            valueInputs[definition.id] = input
            values.addView(input, spaced())
        }
        if (snapshot.definitions.isEmpty()) values.addView(label("Attribute তৈরি হওয়ার পর এখানে product-specific value field দেখা যাবে।", 13f, AdminDesignTokens.light.textSecondary))
        snapshot.template?.let { template ->
            editingTemplate = template
            templateCategoryId.setText(template.categoryId)
            templateName.setText(template.name)
            templateDescription.setText(template.description)
            templateRequiredIds.setText(template.requiredAttributeIds.joinToString(","))
        }
        snapshot.completeness?.let { completeness ->
            val names = completeness.missingAttributeIds.mapNotNull { id ->
                snapshot.definitions.firstOrNull { it.id == id }?.displayName
            }
            content.addView(label(
                "${completeness.percentage}% • পূরণ ${completeness.completedCount}/${completeness.requiredCount} • Template version ${completeness.templateVersion}",
                14f, if (completeness.percentage == 100) AdminDesignTokens.Status.success else AdminDesignTokens.light.textPrimary, true
            ), spaced())
            if (names.isNotEmpty()) content.addView(label("যে তথ্যগুলো বাকি: ${names.joinToString(", ")}", 12f, AdminDesignTokens.Status.error), spaced())
        }

        content.addView(sectionTitle("Media security scan history"), spaced())
        if (snapshot.scanEvents.isEmpty()) {
            content.addView(label("এখনো কোনো scanner event নেই।", 12f, AdminDesignTokens.light.textTertiary), spaced())
        } else snapshot.scanEvents.take(40).forEach { event ->
            content.addView(label(
                "${event.verdict.uppercase()} • ${event.scannerProvider} • ${event.occurredAt.replace("T", " ").take(19)}${event.detailCode?.let { " • $it" } ?: ""}",
                12f, if (event.verdict == "clean") AdminDesignTokens.Status.success else AdminDesignTokens.light.textSecondary
            ), spaced())
        }
        if (snapshot.media.isEmpty()) {
            mediaList.addView(label("কোনো media metadata নেই। HTTPS source ও usage rights দিয়ে শুরু করুন।", 13f, AdminDesignTokens.light.textSecondary))
        } else snapshot.media.forEach { media ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(12), dp(12), dp(12))
                background = cardBackground()
            }
            card.addView(label("${media.mediaType.uppercase()} • ${media.sourceName}", 14f, AdminDesignTokens.light.textPrimary, true))
            card.addView(label(media.sourceUrl, 12f, AdminDesignTokens.light.textSecondary))
            card.addView(label("Rights: ${media.usageRights} • Ref: ${media.rightsReference ?: "N/A"} • ${if (media.active) "Active" else "Archived"}", 12f, AdminDesignTokens.light.textSecondary))
            if (media.altText.isNotBlank()) card.addView(label("Alt: ${media.altText}", 12f, AdminDesignTokens.light.textTertiary))
            val linkedAssets = snapshot.assets.filter { it.mediaId == media.id }
            if (linkedAssets.isEmpty()) {
                card.addView(label("Binary asset সংযুক্ত নয়।", 12f, AdminDesignTokens.light.textTertiary))
            } else linkedAssets.forEach { asset ->
                card.addView(label(
                    "${asset.fileName} • ${asset.mimeType} • ${asset.byteSize / 1024} KB • Scan: ${asset.scanStatus}",
                    12f, if (asset.scanStatus == "clean") AdminDesignTokens.Status.success else AdminDesignTokens.light.textSecondary
                ))
                if (asset.scanStatus == "clean" && media.active) {
                    card.addView(button("নিরাপদ preview / download") { actions.onOpenAsset(asset.id) }, spaced())
                } else {
                    card.addView(label("Scan clean না হওয়া পর্যন্ত file access বন্ধ।", 11f, AdminDesignTokens.light.textTertiary))
                }
            }
            card.addView(button("Private binary file upload") { actions.onUploadAsset(media.id) }, spaced())
            card.addView(button("Media metadata সম্পাদনা") {
                editingMedia = media
                mediaUrl.setText(media.sourceUrl)
                mediaType.setText(media.mediaType)
                mediaAlt.setText(media.altText)
                mediaSource.setText(media.sourceName)
                mediaRights.setText(media.usageRights)
                rightsReference.setText(media.rightsReference.orEmpty())
                rightsExpiry.setText(media.rightsExpiresAt.orEmpty())
                mediaOrder.setText(media.sortOrder.toString())
            }, spaced())
            card.addView(button(if (media.active) "Archive media" else "Restore media") {
                actions.onSaveMedia(media.copy(active = !media.active))
            }, spaced())
            mediaList.addView(card, spaced())
        }
    }

    private fun saveDefinition() {
        try {
            val type = attributeType.text.toString().trim()
            val choices = allowedValues.text.toString().split(",").map(String::trim).filter(String::isNotEmpty)
            val requiredValue = required.text.toString().trim().ifBlank { "false" }
            require(requiredValue == "true" || requiredValue == "false") { "Required field-এ true অথবা false দিন।" }
            actions.onSaveDefinition(OwnProductAttributeDefinition(
                id = editingDefinition?.id.orEmpty(), version = editingDefinition?.version ?: 0,
                categoryId = categoryId.text.toString().trim().ifBlank { null },
                key = attributeKey.text.toString(), displayName = attributeName.text.toString(),
                dataType = type, allowedValues = choices, required = requiredValue == "true"
            ))
            editingDefinition = null
        } catch (failure: IllegalArgumentException) {
            status.text = failure.message ?: "Attribute তথ্য সঠিক নয়।"
            status.setTextColor(AdminDesignTokens.Status.error)
        }
    }

    private fun saveTemplate() {
        try {
            val ids = templateRequiredIds.text.toString().split(",").map(String::trim).filter(String::isNotEmpty)
            actions.onSaveTemplate(OwnProductAttributeTemplate(
                id = editingTemplate?.id.orEmpty(),
                categoryId = templateCategoryId.text.toString().trim(),
                name = templateName.text.toString().trim(),
                description = templateDescription.text.toString().trim(),
                requiredAttributeIds = ids,
                version = editingTemplate?.version ?: 0
            ))
        } catch (failure: IllegalArgumentException) {
            status.text = failure.message ?: "Template তথ্য সঠিক নয়।"
            status.setTextColor(AdminDesignTokens.Status.error)
        }
    }

    private fun saveValues() {
        val snapshot = valueInputs.mapValues { it.value.text.toString() }
        actions.onSaveValues(snapshot)
    }

    private fun saveMedia() {
        try {
            val order = mediaOrder.text.toString().trim().ifBlank { "0" }.toInt()
            actions.onSaveMedia(OwnProductMedia(
                id = editingMedia?.id.orEmpty(), version = editingMedia?.version ?: 0,
                active = editingMedia?.active ?: true,
                productId = productId, mediaType = mediaType.text.toString().trim().ifBlank { "image" },
                sourceUrl = mediaUrl.text.toString(), altText = mediaAlt.text.toString(),
                sourceName = mediaSource.text.toString(), usageRights = mediaRights.text.toString().trim(),
                rightsReference = rightsReference.text.toString().trim().ifBlank { null },
                rightsExpiresAt = rightsExpiry.text.toString().trim().ifBlank { null },
                sortOrder = order
            ))
            editingMedia = null
        } catch (failure: IllegalArgumentException) {
            status.text = failure.message ?: "Media তথ্য সঠিক নয়।"
            status.setTextColor(AdminDesignTokens.Status.error)
        }
    }

    private fun field(hintText: String) = EditText(context).apply {
        hint = hintText
        textSize = 14f
        minHeight = dp(48)
        setSingleLine(false)
        maxLines = 3
    }

    private fun sectionTitle(value: String) = label(value, 18f, AdminDesignTokens.light.textPrimary, true)
    private fun button(value: String, action: () -> Unit) = Button(context).apply {
        text = value
        isAllCaps = false
        minHeight = dp(48)
        setOnClickListener { action() }
    }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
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
    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
