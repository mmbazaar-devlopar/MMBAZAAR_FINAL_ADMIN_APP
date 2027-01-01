package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.ArrayAdapter
import android.widget.Spinner
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeDefinition
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMedia
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeTemplate

/** Own-only PIM surface: attribute dictionary, product values and media rights metadata. */
class OwnProductPimView(
    context: Context,
    private val productTitle: String,
    private val actions: Actions,
    private val canReviewRights: Boolean = false
) : ScrollView(context) {
    interface Actions {
        fun onBack()
        fun onReload()
        fun onSaveDefinition(value: OwnProductAttributeDefinition)
        fun onSaveValues(values: Map<String, String>)
        fun onSaveTemplate(value: OwnProductAttributeTemplate)
        fun onSelectTemplateCategory(categoryId: String)
        fun onPreviewTemplateImpact(categoryId: String, requiredIds: List<String>)
        fun onLoadIncompleteProducts(categoryId: String, search: String, append: Boolean)
        fun onOpenIncompleteProduct(productId: String)
        fun onBulkFillMissingAttribute(categoryId: String, attributeId: String, productIds: List<String>, value: String)
        fun onRefreshQueue(categoryId: String)
        fun onRetryQueueJob(categoryId: String, jobId: Long)
        fun onSelectCsvImport()
        fun onExportCsvTemplate(categoryId: String, attributeKeys: List<String>)
        fun onConfirmCsvImportMapping(categoryId: String, mapping: Map<String, String>)
        fun onApplyCsvImport(categoryId: String, mode: String)
        fun onOpenCsvImportJob(categoryId: String, jobId: String)
        fun onCancelCsvImportJob(categoryId: String, jobId: String)
        fun onArchiveCsvImportJob(categoryId: String, jobId: String, reason: String)
        fun onRestoreCsvImportJob(categoryId: String, jobId: String)
        fun onPreviewCsvCompensation(jobId: String)
        fun onCompensateCsvImport(categoryId: String, jobId: String)
        fun onCorrectCsvImportRow(categoryId: String, jobId: String, rowNumber: Int, productId: String)
        fun onExportCsvImportReport(fileName: String, csvContent: String)
        fun onLoadDuplicateCandidates(categoryId: String)
        fun onSearchVariantIdentityCandidates(categoryId: String, query: String)
        fun onPreviewOwnProductMerge(sourceProductId: String, targetProductId: String)
        fun onMergeOwnProducts(sourceProductId: String, targetProductId: String, reason: String)
        fun onSaveMedia(value: OwnProductMedia)
        fun onReviewMediaRights(mediaId: String, expectedVersion: Int, action: String, reason: String)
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
    private val templateCategoryId = field("Template category ID").apply { visibility = View.GONE }
    private val templateCategorySpinner = Spinner(context)
    private val templateAttributeChoices = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val templateLifecycleActions = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val incompleteSearch = field("অসম্পূর্ণ পণ্য খুঁজুন")
    private val incompleteList = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val bulkAttributeSpinner = Spinner(context)
    private val bulkValueInput = field("একই মান দিয়ে নির্বাচিত পণ্যগুলো পূরণ করুন")
    private val bulkResultView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val completenessSummary = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val completenessHistoryView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val queueList = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val csvImportStatus = TextView(context)
    private val csvImportRows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val csvMappingContainer = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val csvJobEventsView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val csvCompensationView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val csvArchiveReasonInput = field("Archive reason (3–300 characters)")
    private val csvCorrectionSearch = field("পণ্যের নাম বা ID দিয়ে Own product খুঁজুন")
    private val mergeReasonInput = field("Merge reason (3–500 characters)")
    private val variantIdentitySearch = field(context.getString(R.string.own_pim_variant_identity_search_hint))
    private val duplicateCandidatesView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val mergeHistoryView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val mergePreviewView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var lastRenderedState: OwnProductPimState? = null
    private val csvImportJobsView = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val templateImpactSummary = TextView(context)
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
    private val selectedTemplateAttributeIds = linkedSetOf<String>()
    private var suppressTemplateCategoryChanges = false
    private var boundCategories: List<com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory> = emptyList()
    private var boundBulkDefinitions: List<OwnProductAttributeDefinition> = emptyList()
    private var selectedBulkAttributeId: String? = null
    private val selectedIncompleteProductIds = linkedSetOf<String>()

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
        content.addView(templateCategorySpinner, spaced())
        content.addView(templateCategoryId, spaced())
        listOf(templateName, templateDescription).forEach { content.addView(it, spaced()) }
        content.addView(label("Required attributes", 14f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(templateAttributeChoices, spaced())
        content.addView(templateRequiredIds, spaced())
        content.addView(button("Impact preview") { previewTemplateImpact() }, spaced())
        content.addView(button("Category template সংরক্ষণ") { saveTemplate() }, spaced())
        content.addView(templateLifecycleActions, spaced())
        content.addView(label("Completeness score", 15f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(templateImpactSummary, spaced())
        content.addView(completenessSummary, spaced())
        content.addView(completenessHistoryView, spaced())
        content.addView(incompleteSearch, spaced())
        content.addView(button("অসম্পূর্ণ Own products দেখুন") { loadIncomplete(false) }, spaced())
        content.addView(label("Bulk missing-field repair", 14f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(bulkAttributeSpinner, spaced())
        content.addView(bulkValueInput, spaced())
        content.addView(button("নির্বাচিত পণ্যে একই মান প্রয়োগ") { bulkFill() }, spaced())
        content.addView(bulkResultView, spaced())
        content.addView(incompleteList, spaced())
        content.addView(label("Completeness recompute queue", 15f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(button("Queue refresh") { templateCategoryId.text.toString().trim().takeIf(String::isNotBlank)?.let(actions::onRefreshQueue) }, spaced())
        content.addView(queueList, spaced())
        content.addView(label("CSV attribute import", 15f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(button("CSV file নির্বাচন ও preview") { actions.onSelectCsvImport() }, spaced())
        content.addView(button("এই category-এর CSV template export") {
            val selectedCategory = templateCategoryId.text.toString().trim()
            if (selectedCategory.isBlank()) {
                csvImportStatus.text = "আগে একটি Own product category নির্বাচন করুন।"
            } else {
                actions.onExportCsvTemplate(selectedCategory, boundBulkDefinitions.map(OwnProductAttributeDefinition::key))
            }
        }, spaced())
        content.addView(csvImportStatus, spaced())
        content.addView(csvCorrectionSearch, spaced())
        content.addView(csvMappingContainer, spaced())
        content.addView(csvImportRows, spaced())
        content.addView(label("Import event timeline", 13f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(csvJobEventsView, spaced())
        content.addView(label("Partial import compensation", 13f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(csvCompensationView, spaced())
        content.addView(label("Import job history", 13f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(csvArchiveReasonInput, spaced())
        content.addView(csvImportJobsView, spaced())
        content.addView(button("Atomic apply • সব row সফল না হলে rollback") {
            actions.onApplyCsvImport(templateCategoryId.text.toString().trim(), "atomic")
        }, spaced())
        content.addView(button("Partial apply • valid row আলাদা সংরক্ষণ") {
            actions.onApplyCsvImport(templateCategoryId.text.toString().trim(), "partial")
        }, spaced())
        content.addView(sectionTitle("Own product duplicate detection & safe merge"), spaced())
        content.addView(label(
            "Exact normalized title + brand + category match candidates. Merge is preview-first and blocked when stock, variants, PIM, media, orders or inventory history exist.",
            12f, AdminDesignTokens.light.textSecondary
        ), spaced())
        content.addView(button("এই category-তে duplicate candidates খুঁজুন") {
            actions.onLoadDuplicateCandidates(templateCategoryId.text.toString().trim())
        }, spaced())
        content.addView(variantIdentitySearch, spaced())
        content.addView(button(context.getString(R.string.own_pim_variant_identity_search_button)) {
            actions.onSearchVariantIdentityCandidates(
                templateCategoryId.text.toString().trim(), variantIdentitySearch.text.toString().trim()
            )
        }, spaced())
        content.addView(mergeReasonInput, spaced())
        content.addView(mergePreviewView, spaced())
        content.addView(duplicateCandidatesView, spaced())
        content.addView(label("Own product merge history", 13f, AdminDesignTokens.light.textPrimary, true), spaced())
        content.addView(mergeHistoryView, spaced())
        content.addView(sectionTitle("২. Product attributes"), spaced())
        content.addView(label("প্রতিটি field-এর type ও required rule অনুযায়ী মান দিন। ফাঁকা optional value মুছে যাবে।", 13f, AdminDesignTokens.light.textSecondary))
        content.addView(values, spaced())
        content.addView(button("Product attributes সংরক্ষণ") { saveValues() }, spaced())

        content.addView(sectionTitle("৩. Media library & usage rights"), spaced())
        content.addView(label("এখানে media metadata ও rights declaration সংরক্ষণ হয়। Binary upload নয়; HTTPS source URL দিতে হবে।", 13f, AdminDesignTokens.light.textSecondary))
        listOf(mediaUrl, mediaType, mediaAlt, mediaSource, mediaRights, rightsReference, rightsExpiry, mediaOrder).forEach { content.addView(it, spaced()) }
        content.addView(button("Media metadata যোগ করুন") { saveMedia() }, spaced())
        content.addView(mediaList, spaced())
        bulkAttributeSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedBulkAttributeId = boundBulkDefinitions.getOrNull(position)?.id
            }
        }
        csvCorrectionSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(value: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(value: CharSequence?, start: Int, before: Int, count: Int) {
                lastRenderedState?.let(::render)
            }
            override fun afterTextChanged(value: android.text.Editable?) = Unit
        })
        templateCategorySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (suppressTemplateCategoryChanges) return
                val category = boundCategories.getOrNull(position) ?: return
                if (templateCategoryId.text.toString() != category.id) {
                    editingTemplate = null
                    selectedTemplateAttributeIds.clear()
                    templateName.setText("")
                    templateDescription.setText("")
                    templateRequiredIds.setText("")
                    templateCategoryId.setText(category.id)
                    actions.onSelectTemplateCategory(category.id)
                }
            }
        }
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
        lastRenderedState = state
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
        boundBulkDefinitions = state.templateDefinitions
        bulkAttributeSpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            boundBulkDefinitions.map { "${it.displayName} • ${it.dataType}" }
        )
        selectedBulkAttributeId = boundBulkDefinitions.firstOrNull()?.id
        bulkResultView.removeAllViews()
        state.bulkResult?.let { result ->
            bulkResultView.addView(label(
                "Bulk result • Saved ${result.savedCount} • Conflict ${result.conflictCount} • Failed ${result.failedCount}",
                12f, AdminDesignTokens.light.textPrimary, true
            ))
            result.rows.filter { it.status != "saved" }.forEach { row ->
                bulkResultView.addView(label(
                    "${row.productId}: ${row.status} • ${row.message.orEmpty()}",
                    11f, AdminDesignTokens.Status.error
                ), spaced())
            }
        }
        boundCategories = state.categories
        suppressTemplateCategoryChanges = true
        templateCategorySpinner.adapter = ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            state.categories.map { it.name }
        )
        val selectedCategoryIndex = state.categories.indexOfFirst { it.id == state.selectedTemplateCategoryId }
        if (selectedCategoryIndex >= 0) templateCategorySpinner.setSelection(selectedCategoryIndex)
        suppressTemplateCategoryChanges = false
        definitions.removeAllViews()
        values.removeAllViews()
        mediaList.removeAllViews()
        valueInputs.clear()
        val snapshot = state.snapshot ?: return

        templateAttributeChoices.removeAllViews()
        val templateDefinitionIds = state.templateDefinitions.map(OwnProductAttributeDefinition::id).toSet()
        selectedTemplateAttributeIds.retainAll(templateDefinitionIds)
        state.templateDefinitions.forEach { definition ->
            val checkbox = CheckBox(context).apply {
                text = "${definition.displayName} • ${definition.key}"
                minHeight = dp(48)
                isChecked = definition.id in selectedTemplateAttributeIds
                setOnCheckedChangeListener { _, checked ->
                    if (checked) selectedTemplateAttributeIds.add(definition.id)
                    else selectedTemplateAttributeIds.remove(definition.id)
                    templateRequiredIds.setText(selectedTemplateAttributeIds.joinToString(","))
                }
            }
            templateAttributeChoices.addView(checkbox, spaced())
        }
        if (state.templateDefinitions.isEmpty()) {
            templateAttributeChoices.addView(label("এই category-তে active attribute definition নেই। আগে dictionary-তে attribute তৈরি করুন।", 12f, AdminDesignTokens.light.textSecondary))
        }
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
            if (template.categoryId == state.selectedTemplateCategoryId) {
                editingTemplate = template
                templateCategoryId.setText(template.categoryId)
                templateName.setText(template.name)
                templateDescription.setText(template.description)
                selectedTemplateAttributeIds.clear()
                selectedTemplateAttributeIds.addAll(template.requiredAttributeIds)
                templateRequiredIds.setText(template.requiredAttributeIds.joinToString(","))
            }
        }
        templateImpactSummary.text = state.templateImpact?.let { impact ->
            "Impact preview • Active products ${impact.activeProductCount} • Incomplete after template ${impact.incompleteProductCount} • Complete ${impact.completeProductCount}"
        }.orEmpty()
        templateImpactSummary.setTextColor(AdminDesignTokens.light.textSecondary)
        completenessSummary.removeAllViews()
        completenessHistoryView.removeAllViews()
        csvImportRows.removeAllViews()
        csvMappingContainer.removeAllViews()
        if (state.csvHeaders.isNotEmpty()) {
            csvMappingContainer.addView(label(
                "Column mapping • প্রতিটি CSV header-এর target নির্বাচন করে নিচে preview তৈরি করুন।",
                13f, AdminDesignTokens.light.textPrimary, true
            ), spaced())
            val identityTargets = listOf(
                "skip" to "বাদ দিন",
                "product_id" to "Own Product ID",
                "sku" to "Variant SKU",
                "barcode" to "Variant barcode",
                "variant_id" to "Variant ID",
                "variant_sku" to "Variant SKU (explicit)",
                "variant_barcode" to "Variant barcode (explicit)"
            )
            val attributeTargets = state.templateDefinitions.map { definition ->
                "attribute:${definition.key}" to "Attribute • ${definition.displayName} (${definition.key})"
            }
            val targetOptions = identityTargets + attributeTargets
            val mappingSpinners = linkedMapOf<String, Pair<Spinner, List<Pair<String, String>>>>()
            state.csvHeaders.forEach { header ->
                csvMappingContainer.addView(label(header, 12f, AdminDesignTokens.light.textSecondary, true), spaced())
                val spinner = Spinner(context)
                spinner.adapter = ArrayAdapter(
                    context, android.R.layout.simple_spinner_dropdown_item,
                    targetOptions.map { it.second }
                )
                val selected = targetOptions.indexOfFirst {
                    it.first == state.csvMappingTargets[header]
                }.coerceAtLeast(0)
                spinner.setSelection(selected)
                csvMappingContainer.addView(spinner, spaced())
                mappingSpinners[header] = spinner to targetOptions
            }
            csvMappingContainer.addView(button("Mapping review করে identity preview তৈরি করুন") {
                val mapping = mappingSpinners.mapValues { (_, pair) ->
                    pair.second.getOrNull(pair.first.selectedItemPosition)?.first ?: "skip"
                }
                actions.onConfirmCsvImportMapping(templateCategoryId.text.toString().trim(), mapping)
            }, spaced())
        }
        if (state.csvIdentityMatches.isNotEmpty()) {
            csvMappingContainer.addView(label("Identity resolution • matched ${state.csvIdentityMatches.count { it.status == "matched" }} • ambiguous ${state.csvIdentityMatches.count { it.status == "ambiguous" }} • conflict ${state.csvIdentityMatches.count { it.status == "conflict" }} • not found ${state.csvIdentityMatches.count { it.status == "not_found" || it.status == "missing_identifier" }}", 12f, AdminDesignTokens.light.textPrimary, true), spaced())
            state.csvIdentityMatches.filter { it.status != "matched" }.take(100).forEach { match ->
                csvMappingContainer.addView(label(
                    "Row ${match.rowNumber} • ${match.status} • candidates: ${match.candidateProductIds.joinToString()}",
                    11f, AdminDesignTokens.Status.error
                ), spaced())
            }
        }
        csvImportStatus.text = when {
            state.csvImportLoading -> "CSV preview/apply চলছে… ${state.csvNextOffset}/${state.csvImportJob?.totalRows ?: state.csvPreview?.totalRows ?: 0} row completed"
            state.csvImportError != null -> state.csvImportError
            state.csvHeaders.isNotEmpty() -> "Mapping ready • ${state.csvHeaders.size} columns • ${state.csvRawRows.size} rows • target review required"
            state.csvImportJob != null ->
                "Job ${state.csvImportJob.id.take(8)} • ${state.csvImportJob.status} • ${state.csvImportJob.nextOffset}/${state.csvImportJob.totalRows} • saved ${state.csvImportJob.savedCount} • failed ${state.csvImportJob.failedCount}"
            state.csvPreview != null ->
                "Preview: ${state.csvPreview.validRows} valid • ${state.csvPreview.invalidRows} invalid • total ${state.csvPreview.totalRows}"
            else -> "যেকোনো CSV header ব্যবহার করুন; mapping wizard-এ product identifier ও category attribute নির্ধারণ করুন।"
        }
        csvImportStatus.setTextColor(
            if (state.csvImportError != null || (state.csvPreview?.invalidRows ?: 0) > 0)
                AdminDesignTokens.Status.error else AdminDesignTokens.light.textSecondary
        )
        state.csvJobRows.filter { it.status in setOf("invalid", "failed", "conflict") }.forEach { row ->
            csvImportRows.addView(label(
                "Row ${row.rowNumber} • ${row.productId ?: "no product_id"} • ${row.status} • identity ${row.identityStatus ?: "unavailable"} • compensation ${row.compensationStatus}: ${row.errors.joinToString("; ")}",
                11f, AdminDesignTokens.Status.error
            ), spaced())
            if (state.csvImportJob?.status == "previewed" && state.csvImportJob.nextOffset == 0) {
                val query = csvCorrectionSearch.text.toString().trim()
                val correctionProducts = state.csvCorrectionProducts.filter {
                    query.isBlank() || it.title.contains(query, ignoreCase = true) || it.id.contains(query, ignoreCase = true)
                }
                val productChoices = Spinner(context)
                productChoices.adapter = ArrayAdapter(
                    context, android.R.layout.simple_spinner_dropdown_item,
                    correctionProducts.map { "${it.title} • ${it.id}" }
                )
                val candidateIndex = correctionProducts.indexOfFirst {
                    it.id in row.identityCandidateProductIds
                }
                if (candidateIndex >= 0) productChoices.setSelection(candidateIndex)
                val productIdInput = if (correctionProducts.isEmpty()) {
                    field("সঠিক Own product ID দিন").apply {
                        setText(row.identityCandidateProductIds.singleOrNull().orEmpty())
                    }
                } else null
                if (correctionProducts.isNotEmpty()) csvImportRows.addView(productChoices, spaced())
                else productIdInput?.let { csvImportRows.addView(it, spaced()) }
                csvImportRows.addView(button("এই row-এর product match সংশোধন করুন") {
                    val jobId = state.csvImportJob?.id ?: return@button
                    val selectedProductId = if (correctionProducts.isNotEmpty()) {
                        correctionProducts.getOrNull(productChoices.selectedItemPosition)?.id.orEmpty()
                    } else productIdInput?.text?.toString().orEmpty()
                    actions.onCorrectCsvImportRow(
                        templateCategoryId.text.toString().trim(), jobId,
                        row.rowNumber, selectedProductId
                    )
                }, spaced())
            }
        }
        state.csvImportJob?.mappingSnapshot?.takeIf { it.isNotEmpty() }?.let { mapping ->
            csvImportRows.addView(label(
                "Saved mapping • " + mapping.entries.joinToString(" • ") { "${it.key} → ${it.value}" },
                11f, AdminDesignTokens.light.textSecondary
            ), spaced())
        }
        mergePreviewView.removeAllViews()
        duplicateCandidatesView.removeAllViews()
        mergeHistoryView.removeAllViews()
        if (state.mergeLoading) {
            mergePreviewView.addView(label("Duplicate/merge operation চলছে…", 11f, AdminDesignTokens.light.textSecondary))
        }
        state.mergePreview?.let { preview ->
            mergePreviewView.addView(label(
                "Merge preview • ${preview.sourceTitle} (${preview.sourceProductId}) → ${preview.targetTitle} (${preview.targetProductId})",
                12f, AdminDesignTokens.light.textPrimary, true
            ), spaced())
            mergePreviewView.addView(label(
                "Dependency counts: " + preview.dependencyCounts.entries.joinToString(" • ") { "${it.key} ${it.value}" },
                11f, AdminDesignTokens.light.textSecondary
            ), spaced())
            preview.blockers.forEach { blocker ->
                mergePreviewView.addView(label("Blocked: $blocker", 11f, AdminDesignTokens.Status.error), spaced())
            }
            if (preview.canMerge) {
                mergePreviewView.addView(button("নির্বাচিত duplicate source-কে target-এ merge করুন") {
                    actions.onMergeOwnProducts(
                        preview.sourceProductId, preview.targetProductId,
                        mergeReasonInput.text.toString()
                    )
                }, spaced())
            }
        }
        state.mergeResult?.let { result ->
            mergePreviewView.addView(label(
                "Merge recorded • ${result.sourceProductId} → ${result.targetProductId} • ${result.status}",
                12f, AdminDesignTokens.Status.success, true
            ), spaced())
        }
        if (state.variantIdentitySearchLoading) {
            duplicateCandidatesView.addView(label(context.getString(R.string.own_pim_variant_identity_search_loading), 11f, AdminDesignTokens.light.textSecondary), spaced())
        }
        state.variantIdentitySearchError?.let {
            duplicateCandidatesView.addView(label(context.getString(R.string.own_pim_variant_identity_search_error, it), 11f, AdminDesignTokens.Status.error), spaced())
        }
        state.variantIdentityCandidates.forEach { candidate ->
            duplicateCandidatesView.addView(label(
                context.getString(R.string.own_pim_variant_identity_item_format, candidate.productTitle, candidate.productId, candidate.matchType, candidate.matchedValue, candidate.sku, candidate.barcode.orEmpty(), candidate.variantId),
                11f, AdminDesignTokens.light.textPrimary
            ), spaced())
        }
        if (state.duplicateCandidates.isEmpty()) {
            duplicateCandidatesView.addView(label(
                "কোনো exact title/brand/category duplicate candidate নেই বা এখনো search করা হয়নি।",
                11f, AdminDesignTokens.light.textSecondary
            ))
        } else {
            state.duplicateCandidates.forEach { candidate ->
                duplicateCandidatesView.addView(label(
                    "Possible duplicate • ${candidate.sourceTitle} / ${candidate.sourceBrand} • ${candidate.sourceProductId} ↔ ${candidate.targetProductId} • ${candidate.matchType}",
                    11f, AdminDesignTokens.light.textPrimary
                ), spaced())
                duplicateCandidatesView.addView(button("এই pair-এর merge safety preview") {
                    actions.onPreviewOwnProductMerge(candidate.sourceProductId, candidate.targetProductId)
                }, spaced())
            }
        }
        state.variantIdentityDiagnostics?.let { diagnostics ->
            duplicateCandidatesView.addView(label(
                "Variant identity diagnostics • SKU conflicts ${diagnostics.skuConflicts.size} • Barcode conflicts ${diagnostics.barcodeConflicts.size}",
                12f, if (diagnostics.skuConflicts.isEmpty() && diagnostics.barcodeConflicts.isEmpty())
                    AdminDesignTokens.Status.success else AdminDesignTokens.Status.error, true
            ), spaced())
            diagnostics.skuConflicts.forEach { conflict ->
                duplicateCandidatesView.addView(label(
                    "Duplicate SKU ${conflict.identifier} • products ${conflict.productIds.joinToString()} • variants ${conflict.variantCount}",
                    11f, AdminDesignTokens.Status.error
                ), spaced())
            }
            diagnostics.barcodeConflicts.forEach { conflict ->
                duplicateCandidatesView.addView(label(
                    "Duplicate barcode ${conflict.identifier} • products ${conflict.productIds.joinToString()} • variants ${conflict.variantCount}",
                    11f, AdminDesignTokens.Status.error
                ), spaced())
            }
        }
        if (state.mergeHistory.isEmpty()) {
            mergeHistoryView.addView(label("এই category-তে কোনো recorded product merge নেই।", 11f, AdminDesignTokens.light.textSecondary))
        } else state.mergeHistory.forEach { entry ->
            mergeHistoryView.addView(label(
                "#${entry.mergeId} • ${entry.sourceTitle} (${entry.sourceProductId}) → ${entry.targetTitle} (${entry.targetProductId}) • ${entry.occurredAt.replace("T", " ").take(19)}",
                11f, AdminDesignTokens.light.textPrimary
            ), spaced())
            mergeHistoryView.addView(label(
                "Reason: ${entry.reason} • Before: ${entry.beforeStateJson.take(180)} • After: ${entry.afterStateJson.take(180)}",
                10f, AdminDesignTokens.light.textSecondary
            ), spaced())
        }
        csvCompensationView.removeAllViews()
        val selectedJob = state.csvImportJob
        if (selectedJob != null && selectedJob.status in setOf("completed", "cancelled", "failed")) {
            if (selectedJob.archivedAt == null) {
                csvCompensationView.addView(button("Compensation safety preview") {
                    actions.onPreviewCsvCompensation(selectedJob.id)
                }, spaced())
                if (state.csvCompensationLoading) {
                    csvCompensationView.addView(label("Compensation safety preview চলছে…", 11f, AdminDesignTokens.light.textSecondary))
                } else if (state.csvCompensationRows.isEmpty()) {
                    csvCompensationView.addView(label("এখনো কোনো saved row-এর compensation snapshot preview করা হয়নি বা eligible snapshot নেই।", 11f, AdminDesignTokens.light.textSecondary))
                }
                state.csvCompensationRows.forEach { row ->
                    csvCompensationView.addView(label(
                        "Row ${row.rowNumber} • ${row.productId} • ${row.status} • ${row.attributeCount} attributes • ${if (row.canCompensate) "safe" else "blocked"}${if (row.conflicts.isEmpty()) "" else " • ${row.conflicts.joinToString("; ")}"}",
                        11f, if (row.canCompensate) AdminDesignTokens.light.textSecondary else AdminDesignTokens.Status.error
                    ), spaced())
                }
                if (state.csvCompensationRows.any { it.canCompensate }) {
                    csvCompensationView.addView(button("শুধু safe row-গুলো compensate করুন") {
                        actions.onCompensateCsvImport(templateCategoryId.text.toString().trim(), selectedJob.id)
                    }, spaced())
                }
                csvCompensationView.addView(label(
                    "Compensation শুধু import-এর recorded after-state এখনো অপরিবর্তিত থাকলে restore করবে। পরবর্তী manual edit থাকলে row conflict হিসেবে বাদ যাবে।",
                    11f, AdminDesignTokens.light.textSecondary
                ), spaced())
            } else {
                csvCompensationView.addView(label("Archived job restore না করা পর্যন্ত compensation বন্ধ।", 11f, AdminDesignTokens.light.textSecondary))
            }
        } else {
            csvCompensationView.addView(label("Completed/cancelled/failed job নির্বাচন করলে compensation safety preview পাওয়া যাবে।", 11f, AdminDesignTokens.light.textSecondary))
        }
        csvJobEventsView.removeAllViews()
        if (state.csvJobEvents.isEmpty()) {
            csvJobEventsView.addView(label("এই job-এর event timeline এখনো লোড হয়নি।", 11f, AdminDesignTokens.light.textSecondary))
        } else {
            state.csvJobEvents.take(200).forEach { event ->
                csvJobEventsView.addView(label(
                    "${event.eventType} • ${event.occurredAt.replace("T", " ").take(19)} • ${event.detailsJson.take(240)}",
                    11f, AdminDesignTokens.light.textSecondary
                ), spaced())
            }
        }
        state.csvImportJob?.let { job ->
            if (state.csvJobRows.isNotEmpty()) {
                csvJobEventsView.addView(button("Row-level import report export") {
                    val headers = listOf(
                        "row_number", "product_id", "status", "identity_status",
                        "identity_match_type", "candidate_product_ids", "compensation_status", "compensated_at", "errors"
                    )
                    val lines = state.csvJobRows.map { row ->
                        listOf(
                            row.rowNumber.toString(), row.productId.orEmpty(), row.status,
                            row.identityStatus.orEmpty(), row.identityMatchType.orEmpty(),
                            row.identityCandidateProductIds.joinToString("|"), row.compensationStatus,
                            row.compensatedAt.orEmpty(), row.errors.joinToString(" | ")
                        ).joinToString(",") { csvCell(it) }
                    }
                    val csv = (headers.joinToString(",") { csvCell(it) } + "\n" + lines.joinToString("\n"))
                    actions.onExportCsvImportReport(
                        "own-pim-import-${job.id.take(12)}-results.csv", csv
                    )
                }, spaced())
                csvJobEventsView.addView(button("Full import audit export • mapping + before/after + events") {
                    val headers = listOf(
                        "record_type", "job_id", "job_status", "mapping_snapshot",
                        "row_number", "product_id", "row_status", "identity_status",
                        "identity_match_type", "identity_candidates", "before_values", "after_values",
                        "compensation_status", "compensated_at", "event_type", "event_timestamp", "event_details"
                    )
                    val records = mutableListOf<List<String>>()
                    records += listOf(
                        "job", job.id, job.status, job.mappingSnapshot.toString(),
                        "", "", "", "", "", "", "", "", "", "", "", "", "archive=${job.archivedAt.orEmpty()} reason=${job.archiveReason.orEmpty()}"
                    )
                    state.csvJobRows.forEach { row ->
                        records += listOf(
                            "row", job.id, job.status, job.mappingSnapshot.toString(),
                            row.rowNumber.toString(), row.productId.orEmpty(), row.status,
                            row.identityStatus.orEmpty(), row.identityMatchType.orEmpty(),
                            row.identityCandidateProductIds.joinToString("|"), "",
                            "", row.compensationStatus, row.compensatedAt.orEmpty(),
                            "", "", row.errors.joinToString(" | ")
                        )
                    }
                    state.csvJobEvents.forEach { event ->
                        records += listOf(
                            "event", job.id, job.status, job.mappingSnapshot.toString(),
                            "", "", "", "", "", "", "", "", "", "", event.eventType,
                            event.occurredAt, event.detailsJson
                        )
                    }
                    val csv = (headers.joinToString(",") { csvCell(it) } + "\n" +
                        records.joinToString("\n") { record -> record.joinToString(",") { csvCell(it) } })
                    actions.onExportCsvImportReport(
                        "own-pim-import-${job.id.take(12)}-audit.csv", csv
                    )
                }, spaced())
            }
        }
        csvImportJobsView.removeAllViews()
        state.csvImportJobs.take(20).forEach { job ->
            csvImportJobsView.addView(label(
                "${job.fileName} • ${job.status} • ${job.nextOffset}/${job.totalRows} • saved ${job.savedCount} • failed ${job.failedCount}",
                12f, AdminDesignTokens.light.textSecondary
            ), spaced())
            csvImportJobsView.addView(button("Import job খুলুন / resume") {
                actions.onOpenCsvImportJob(templateCategoryId.text.toString().trim(), job.id)
            }, spaced())
            if (job.status in setOf("previewed", "applying")) {
                csvImportJobsView.addView(button("Import job cancel করুন") {
                    actions.onCancelCsvImportJob(templateCategoryId.text.toString().trim(), job.id)
                }, spaced())
            }
            if (job.archivedAt != null) {
                csvImportJobsView.addView(label(
                    "Archived • ${job.archivedAt.replace("T", " ").take(19)} • ${job.archiveReason.orEmpty()}",
                    11f, AdminDesignTokens.light.textSecondary
                ), spaced())
                csvImportJobsView.addView(button("Import job restore করুন") {
                    actions.onRestoreCsvImportJob(templateCategoryId.text.toString().trim(), job.id)
                }, spaced())
            } else if (job.status in setOf("completed", "cancelled", "failed")) {
                csvImportJobsView.addView(button("Import job archive করুন") {
                    actions.onArchiveCsvImportJob(
                        templateCategoryId.text.toString().trim(), job.id,
                        csvArchiveReasonInput.text.toString()
                    )
                }, spaced())
            }
        }
        queueList.removeAllViews()
        when {
            state.queueLoading -> queueList.addView(label("Recompute queue লোড হচ্ছে…", 12f, AdminDesignTokens.light.textSecondary))
            state.queueError != null -> queueList.addView(label(state.queueError, 12f, AdminDesignTokens.Status.error))
            state.queueJobs.isEmpty() -> queueList.addView(label("কোনো recompute job নেই।", 12f, AdminDesignTokens.light.textSecondary))
            else -> state.queueJobs.take(50).forEach { job ->
                queueList.addView(label(
                    "#${job.id} • ${job.productTitle} • ${job.status.uppercase()} • attempts ${job.attempts} • ${job.reason}${job.lastError?.let { " • $it" } ?: ""}",
                    11f, if (job.status == "failed") AdminDesignTokens.Status.error else AdminDesignTokens.light.textSecondary
                ), spaced())
                if (job.status == "failed") queueList.addView(button("Failed job retry") {
                    actions.onRetryQueueJob(templateCategoryId.text.toString().trim(), job.id)
                }, spaced())
            }
        }
        incompleteList.removeAllViews()
        when {
            state.loadingIncomplete -> incompleteList.addView(label("অসম্পূর্ণ product queue লোড হচ্ছে…", 12f, AdminDesignTokens.light.textSecondary))
            state.incompleteError != null -> incompleteList.addView(label(state.incompleteError, 12f, AdminDesignTokens.Status.error))
            state.incompleteProducts.isEmpty() -> incompleteList.addView(label("এই category-তে অসম্পূর্ণ product নেই বা এখনো তালিকা লোড হয়নি।", 12f, AdminDesignTokens.light.textSecondary))
            else -> {
                state.incompleteProducts.forEach { product ->
                    val row = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
                    val select = CheckBox(context).apply {
                        text = "Bulk repair select"
                        isChecked = product.productId in selectedIncompleteProductIds
                        setOnCheckedChangeListener { _, checked ->
                            if (checked) selectedIncompleteProductIds.add(product.productId)
                            else selectedIncompleteProductIds.remove(product.productId)
                        }
                    }
                    row.addView(select)
                    row.addView(label(
                        "${product.title} • ${product.completenessPercent}% • ${product.completedCount}/${product.requiredCount} • Missing: ${product.missingAttributeIds.joinToString()}",
                        12f, AdminDesignTokens.light.textPrimary
                    ))
                    row.addView(button("পণ্য খুলুন ও তথ্য পূরণ করুন") {
                        actions.onOpenIncompleteProduct(product.productId)
                    }, spaced())
                    incompleteList.addView(row, spaced())
                }
                if (state.incompleteHasMore) incompleteList.addView(
                    button("আরও পণ্য লোড করুন") { loadIncomplete(true) }, spaced()
                )
            }
        }
        state.templateDefinitions.forEachIndexed { index, definition ->
            val checkbox = templateAttributeChoices.getChildAt(index) as? CheckBox
            if (checkbox != null) checkbox.isChecked = definition.id in selectedTemplateAttributeIds
        }
        templateLifecycleActions.removeAllViews()
        if (state.categoryTemplates.isEmpty()) {
            templateLifecycleActions.addView(label("এই category-তে কোনো saved template নেই।", 12f, AdminDesignTokens.light.textSecondary))
        } else state.categoryTemplates.forEach { template ->
            templateLifecycleActions.addView(label(
                "${template.name} • v${template.version} • ${if (template.active) "Active" else "Archived"}",
                13f, AdminDesignTokens.light.textPrimary, true
            ), spaced())
            templateLifecycleActions.addView(button("Template edit/load") {
                editingTemplate = template
                templateCategoryId.setText(template.categoryId)
                templateName.setText(template.name)
                templateDescription.setText(template.description)
                selectedTemplateAttributeIds.clear()
                selectedTemplateAttributeIds.addAll(template.requiredAttributeIds)
                templateRequiredIds.setText(template.requiredAttributeIds.joinToString(","))
                state.templateDefinitions.forEachIndexed { index, definition ->
                    (templateAttributeChoices.getChildAt(index) as? CheckBox)?.isChecked =
                        definition.id in selectedTemplateAttributeIds
                }
            }, spaced())
            templateLifecycleActions.addView(button(if (template.active) "Template archive করুন" else "Template restore করুন") {
                actions.onSaveTemplate(template.copy(active = !template.active))
            }, spaced())
        }
        snapshot.completeness?.let { completeness ->
            val names = completeness.missingAttributeIds.mapNotNull { id ->
                snapshot.definitions.firstOrNull { it.id == id }?.displayName
            }
            completenessSummary.addView(label(
                "${completeness.percentage}% • পূরণ ${completeness.completedCount}/${completeness.requiredCount} • Template version ${completeness.templateVersion}",
                14f, if (completeness.percentage == 100) AdminDesignTokens.Status.success else AdminDesignTokens.light.textPrimary, true
            ), spaced())
            if (names.isNotEmpty()) completenessSummary.addView(label("যে তথ্যগুলো বাকি: ${names.joinToString(", ")}", 12f, AdminDesignTokens.Status.error), spaced())
        }
        if (snapshot.completenessHistory.isNotEmpty()) {
            completenessHistoryView.addView(label("Completeness history", 14f, AdminDesignTokens.light.textPrimary, true))
            snapshot.completenessHistory.take(20).forEach { entry ->
                completenessHistoryView.addView(label(
                    "${entry.completenessPercent}% • ${entry.completedCount}/${entry.requiredCount} • Template v${entry.templateVersion} • ${entry.evaluatedAt.replace("T", " ").take(19)}",
                    11f, AdminDesignTokens.light.textSecondary
                ), spaced())
            }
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
            card.addView(label(
                "Rights: ${media.usageRights} • Ref: ${media.rightsReference ?: "N/A"}" +
                    (media.rightsExpiresAt?.let { " • Expires: $it" } ?: "") +
                    " • ${if (media.active) "Active" else "Archived"}",
                12f, AdminDesignTokens.light.textSecondary
            ))
            val rightsStatusColor = when (media.rightsReviewStatus) {
                "approved" -> AdminDesignTokens.Status.success
                "rejected" -> AdminDesignTokens.Status.error
                else -> AdminDesignTokens.light.textSecondary
            }
            card.addView(label(
                "Creative / rights approval: ${media.rightsReviewStatus.uppercase()} • review v${media.rightsReviewVersion}" +
                    (media.rightsSubmittedBy?.let { " • submitted by $it" } ?: "") +
                    (media.rightsReviewedBy?.let { " • reviewer $it" } ?: "") +
                    (media.rightsReviewedAt?.let { " • ${it.replace("T", " ").take(19)}" } ?: ""),
                12f, rightsStatusColor, true
            ), spaced())
            if (media.rightsReviewReason.isNotBlank()) {
                card.addView(label("Review note: ${media.rightsReviewReason}", 12f, AdminDesignTokens.light.textSecondary), spaced())
            }
            if (media.rightsReviewStatus in setOf("draft", "rejected")) {
                card.addView(button("Creative asset ও rights review-এ জমা দিন") {
                    askRightsReviewReason("Review submission reason", media, "submit")
                }, spaced())
            } else if (media.rightsReviewStatus == "submitted" && canReviewRights) {
                card.addView(button("Approve creative asset & rights") {
                    askRightsReviewReason("Approval reason", media, "approve")
                }, spaced())
                card.addView(button("Reject creative asset & rights") {
                    askRightsReviewReason("Rejection reason", media, "reject")
                }, spaced())
            }
            if (media.altText.isNotBlank()) card.addView(label("Alt: ${media.altText}", 12f, AdminDesignTokens.light.textTertiary))
            val linkedAssets = snapshot.assets.filter { it.mediaId == media.id }
            if (linkedAssets.isEmpty()) {
                card.addView(label("Binary asset সংযুক্ত নয়।", 12f, AdminDesignTokens.light.textTertiary))
            } else linkedAssets.forEach { asset ->
                card.addView(label(
                    "${asset.fileName} • ${asset.mimeType} • ${asset.byteSize / 1024} KB • Scan: ${asset.scanStatus}",
                    12f, if (asset.scanStatus == "clean") AdminDesignTokens.Status.success else AdminDesignTokens.light.textSecondary
                ))
                card.addView(label("PIM asset ID: " + asset.id, 10f, AdminDesignTokens.light.textTertiary).apply {
                    setTextIsSelectable(true)
                })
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

    private fun previewTemplateImpact() {
        val category = templateCategoryId.text.toString().trim()
        if (category.isBlank()) {
            status.text = "Category নির্বাচন করুন।"
            return
        }
        actions.onPreviewTemplateImpact(category, selectedTemplateAttributeIds.toList())
    }

    private fun bulkFill() {
        val category = templateCategoryId.text.toString().trim()
        val attributeId = selectedBulkAttributeId
        if (category.isBlank() || attributeId.isNullOrBlank() || selectedIncompleteProductIds.isEmpty()) {
            status.text = "Category, attribute এবং অন্তত একটি product নির্বাচন করুন।"
            return
        }
        actions.onBulkFillMissingAttribute(
            category, attributeId, selectedIncompleteProductIds.toList(), bulkValueInput.text.toString()
        )
    }

    private fun loadIncomplete(append: Boolean) {
        if (!append) selectedIncompleteProductIds.clear()
        val category = templateCategoryId.text.toString().trim()
        if (category.isBlank()) {
            status.text = "Category নির্বাচন করুন।"
            return
        }
        actions.onLoadIncompleteProducts(category, incompleteSearch.text.toString(), append)
    }

    private fun saveTemplate() {
        try {
            val ids = selectedTemplateAttributeIds.toList()
            templateRequiredIds.setText(ids.joinToString(","))
            actions.onSaveTemplate(OwnProductAttributeTemplate(
                id = editingTemplate?.id.orEmpty(),
                categoryId = templateCategoryId.text.toString().trim(),
                name = templateName.text.toString().trim(),
                description = templateDescription.text.toString().trim(),
                requiredAttributeIds = ids,
                version = editingTemplate?.version ?: 0,
                active = editingTemplate?.active ?: true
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

    private fun askRightsReviewReason(title: String, media: OwnProductMedia, action: String) {
        val reasonInput = field("Reason (4–500 characters)").apply { minLines = 2 }
        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(reasonInput)
            .setPositiveButton("Continue") { _, _ ->
                val reason = reasonInput.text.toString().trim()
                if (reason.length !in 4..500) {
                    status.text = "Review reason ৪–৫০০ অক্ষরের মধ্যে হতে হবে।"
                    status.setTextColor(AdminDesignTokens.Status.error)
                } else {
                    actions.onReviewMediaRights(media.id, media.rightsReviewVersion, action, reason)
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun csvCell(value: String): String =
        "\"" + value.replace("\"", "\"\"") + "\""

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
