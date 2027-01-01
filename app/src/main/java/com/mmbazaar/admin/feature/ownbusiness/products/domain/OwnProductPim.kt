package com.mmbazaar.admin.feature.ownbusiness.products.domain

/** Own Business-only PIM attribute dictionary entry. */
data class OwnProductAttributeDefinition(
    val id: String = "",
    val categoryId: String? = null,
    val key: String,
    val displayName: String,
    val dataType: String,
    val allowedValues: List<String> = emptyList(),
    val required: Boolean = false,
    val active: Boolean = true,
    val sortOrder: Int = 0,
    val version: Int = 0
)

data class OwnProductAttributeValue(
    val attributeId: String,
    val value: String,
    val version: Int
)

data class OwnProductMedia(
    val id: String = "",
    val productId: String,
    val mediaType: String = "image",
    val sourceUrl: String,
    val altText: String = "",
    val sourceName: String,
    val usageRights: String,
    val rightsReference: String? = null,
    val rightsExpiresAt: String? = null,
    val sortOrder: Int = 0,
    val active: Boolean = true,
    val version: Int = 0,
    val rightsReviewStatus: String = "draft",
    val rightsReviewVersion: Int = 1,
    val rightsSubmittedBy: String? = null,
    val rightsSubmittedAt: String? = null,
    val rightsReviewedBy: String? = null,
    val rightsReviewedAt: String? = null,
    val rightsReviewReason: String = ""
)

data class OwnProductPimSnapshot(
    val definitions: List<OwnProductAttributeDefinition>,
    val values: List<OwnProductAttributeValue>,
    val media: List<OwnProductMedia>,
    val assets: List<OwnProductMediaAsset> = emptyList(),
    val scanEvents: List<OwnProductMediaScanEvent> = emptyList(),
    val template: OwnProductAttributeTemplate? = null,
    val completeness: OwnProductPimCompleteness? = null,
    val templates: List<OwnProductAttributeTemplate> = emptyList(),
    val completenessHistory: List<OwnProductPimCompletenessHistoryEntry> = emptyList()
)

object OwnProductPimPolicy {
    private val keyPattern = Regex("[a-z][a-z0-9_]{1,47}")
    private val rights = setOf("owned", "licensed", "permission_granted", "public_domain", "unknown")
    private val types = setOf("text", "number", "boolean", "choice", "multi_choice")

    fun normalizeDefinition(value: OwnProductAttributeDefinition): OwnProductAttributeDefinition {
        val key = value.key.trim().lowercase()
        val name = value.displayName.trim()
        require(keyPattern.matches(key)) { "Attribute key 2–48 অক্ষরের lowercase identifier হতে হবে।" }
        require(name.isNotEmpty() && name.length <= 80) { "Attribute name ১–৮০ অক্ষরের হতে হবে।" }
        require(value.dataType in types) { "Attribute type সঠিক নয়।" }
        val choices = value.allowedValues.map(String::trim).filter(String::isNotEmpty).distinct()
        require(choices.size <= 100) { "সর্বোচ্চ ১০০টি option দেওয়া যাবে।" }
        if (value.dataType == "choice" || value.dataType == "multi_choice") {
            require(choices.isNotEmpty()) { "Choice attribute-এর allowed values আবশ্যক।" }
        }
        return value.copy(key = key, displayName = name, allowedValues = choices)
    }

    fun normalizeMedia(value: OwnProductMedia): OwnProductMedia {
        val url = value.sourceUrl.trim()
        val uri = runCatching { java.net.URI(url) }.getOrNull()
        require(uri != null && uri.scheme.equals("https", true) && !uri.host.isNullOrBlank()) {
            "Media source অবশ্যই বৈধ HTTPS URL হতে হবে।"
        }
        require(value.mediaType in setOf("image", "video", "document")) { "Media type সঠিক নয়।" }
        require(value.usageRights in rights) { "Usage rights নির্বাচন করুন।" }
        require(value.sourceName.trim().isNotEmpty() && value.sourceName.trim().length <= 120) {
            "Media source/creator-এর নাম আবশ্যক।"
        }
        require(value.altText.length <= 300) { "Alt text ৩০০ অক্ষরের মধ্যে হতে হবে।" }
        if (value.usageRights in setOf("licensed", "permission_granted", "public_domain")) {
            require(!value.rightsReference.isNullOrBlank()) { "License বা permission reference আবশ্যক।" }
        }
        require(value.sortOrder >= 0 && value.version >= 0) { "Media order/version সঠিক নয়।" }
        return value.copy(sourceUrl = url, sourceName = value.sourceName.trim())
    }
}


data class OwnProductAttributeTemplate(
    val id: String = "",
    val categoryId: String,
    val name: String,
    val description: String = "",
    val requiredAttributeIds: List<String> = emptyList(),
    val version: Int = 0,
    val active: Boolean = true
)

data class OwnProductPimCompleteness(
    val productId: String,
    val templateId: String?,
    val templateVersion: Int,
    val requiredCount: Int,
    val completedCount: Int,
    val missingAttributeIds: List<String>,
    val evaluatedAt: String
) {
    val percentage: Int get() = if (requiredCount == 0) 100 else (completedCount * 100 / requiredCount).coerceIn(0, 100)
}


data class OwnProductPimTemplateImpact(
    val categoryId: String,
    val activeProductCount: Int,
    val incompleteProductCount: Int,
    val completeProductCount: Int
)

data class OwnProductPimIncompleteProduct(
    val productId: String,
    val title: String,
    val requiredCount: Int,
    val completedCount: Int,
    val missingAttributeIds: List<String>,
    val completenessPercent: Int
)


data class OwnProductPimCompletenessHistoryEntry(
    val id: Long,
    val templateVersion: Int,
    val requiredCount: Int,
    val completedCount: Int,
    val missingAttributeIds: List<String>,
    val completenessPercent: Int,
    val evaluatedAt: String
)


data class OwnProductPimBulkRowResult(
    val productId: String,
    val status: String,
    val message: String?
)

data class OwnProductPimBulkResult(
    val savedCount: Int,
    val conflictCount: Int,
    val failedCount: Int,
    val rows: List<OwnProductPimBulkRowResult>
)


data class OwnProductPimRecomputeJob(
    val id: Long,
    val productId: String,
    val productTitle: String,
    val reason: String,
    val status: String,
    val attempts: Int,
    val lastError: String?,
    val requestedAt: String,
    val completedAt: String?
)


data class OwnProductPimImportIdentityMatch(
    val rowNumber: Int,
    val status: String,
    val productId: String?,
    val productTitle: String?,
    val matchType: String?,
    val candidateProductIds: List<String> = emptyList()
)

data class OwnProductPimImportCandidate(
    val productId: String,
    val values: Map<String, String>
)

data class OwnProductPimImportPreviewRow(
    val rowNumber: Int,
    val productId: String?,
    val valid: Boolean,
    val errors: List<String>
)

data class OwnProductPimImportPreview(
    val totalRows: Int,
    val validRows: Int,
    val invalidRows: Int,
    val rows: List<OwnProductPimImportPreviewRow>
)

data class OwnProductPimImportApplyRow(
    val rowNumber: Int,
    val productId: String?,
    val status: String,
    val message: String?
)

data class OwnProductPimImportApplyResult(
    val mode: String,
    val savedCount: Int,
    val failedCount: Int,
    val rows: List<OwnProductPimImportApplyRow>
)


data class OwnProductPimImportJob(
    val id: String,
    val categoryId: String,
    val fileName: String,
    val status: String,
    val totalRows: Int,
    val validRows: Int,
    val invalidRows: Int,
    val nextOffset: Int,
    val savedCount: Int,
    val failedCount: Int,
    val lastError: String?,
    val createdAt: String,
    val completedAt: String?,
    val mappingSnapshot: Map<String, String> = emptyMap(),
    val identityMatches: List<OwnProductPimImportIdentityMatch> = emptyList(),
    val archivedAt: String? = null,
    val archiveReason: String? = null
)


data class OwnProductVariantIdentityCandidate(
    val productId: String,
    val productTitle: String,
    val brand: String,
    val variantId: String,
    val sku: String,
    val barcode: String?,
    val matchType: String,
    val matchedValue: String
)

data class OwnProductVariantIdentityConflict(
    val identifier: String,
    val productIds: List<String>,
    val variantCount: Int
)

data class OwnProductVariantIdentityDiagnostics(
    val skuConflicts: List<OwnProductVariantIdentityConflict>,
    val barcodeConflicts: List<OwnProductVariantIdentityConflict>
)

data class OwnProductMergeHistoryEntry(
    val mergeId: Long,
    val sourceProductId: String,
    val sourceTitle: String,
    val targetProductId: String,
    val targetTitle: String,
    val reason: String,
    val beforeStateJson: String,
    val afterStateJson: String,
    val actorId: String?,
    val occurredAt: String
)

data class OwnProductDuplicateCandidate(
    val sourceProductId: String,
    val sourceTitle: String,
    val sourceBrand: String,
    val targetProductId: String,
    val targetTitle: String,
    val targetBrand: String,
    val matchType: String
)

data class OwnProductMergePreview(
    val sourceProductId: String,
    val sourceTitle: String,
    val targetProductId: String,
    val targetTitle: String,
    val categoryId: String?,
    val dependencyCounts: Map<String, Int>,
    val blockers: List<String>,
    val canMerge: Boolean
)

data class OwnProductMergeResult(
    val sourceProductId: String,
    val targetProductId: String,
    val status: String
)

data class OwnProductPimImportCompensationRow(
    val rowNumber: Int,
    val productId: String,
    val status: String,
    val canCompensate: Boolean,
    val attributeCount: Int,
    val conflicts: List<String>,
    val compensatedAt: String? = null,
    val beforeValuesJson: String = "{}",
    val afterValuesJson: String = "{}"
)

data class OwnProductPimImportCompensationResult(
    val compensatedCount: Int,
    val conflictCount: Int,
    val rows: List<OwnProductPimImportCompensationRow>
)

data class OwnProductPimImportJobEvent(
    val id: Long,
    val eventType: String,
    val detailsJson: String,
    val actorId: String?,
    val occurredAt: String
)

data class OwnProductPimImportJobRow(
    val rowNumber: Int,
    val productId: String?,
    val status: String,
    val errors: List<String>,
    val identityStatus: String? = null,
    val identityMatchType: String? = null,
    val identityCandidateProductIds: List<String> = emptyList(),
    val compensationStatus: String = "not_applicable",
    val compensatedAt: String? = null
)
