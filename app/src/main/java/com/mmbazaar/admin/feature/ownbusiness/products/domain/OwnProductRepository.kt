package com.mmbazaar.admin.feature.ownbusiness.products.domain

/** Narrow read-only catalogue projection for dependent Own Business workflows. */
interface OwnProductDirectory {
    suspend fun fetchProducts(): List<OwnProduct>
}

/** Own catalogue persistence contract. Inventory fields are intentionally absent. */
interface OwnProductRepository : OwnProductDirectory {
    override suspend fun fetchProducts(): List<OwnProduct>
    suspend fun fetchCategories(): List<OwnProductCategory>
    suspend fun saveProduct(product: OwnProduct): OwnProduct
    suspend fun setActive(productId: String, isActive: Boolean): OwnProduct
    suspend fun uploadProductImage(jpegBytes: ByteArray): OwnProductImageUploadResult
    suspend fun fetchVariants(productId: String): List<OwnProductVariant>
    suspend fun saveVariant(variant: OwnProductVariant): OwnProductVariant
    suspend fun fetchVariantHistory(productId: String, variantId: String? = null): List<OwnProductVariantHistoryEntry>
    suspend fun fetchPimSnapshot(productId: String): OwnProductPimSnapshot
    suspend fun saveAttributeDefinition(definition: OwnProductAttributeDefinition): OwnProductAttributeDefinition
    suspend fun saveAttributeValues(productId: String, values: Map<String, String>): OwnProductPimSnapshot
    suspend fun saveProductMedia(media: OwnProductMedia): OwnProductMedia
    suspend fun transitionProductMediaRights(mediaId: String, expectedVersion: Int, action: String, reason: String): OwnProductMedia
    suspend fun uploadProductMediaAsset(productId: String, mediaId: String, fileName: String, mimeType: String, bytes: ByteArray): OwnProductMediaAssetUploadResult
    suspend fun createProductMediaSignedAccess(assetId: String): OwnProductMediaSignedAccess
    suspend fun saveAttributeTemplate(template: OwnProductAttributeTemplate): OwnProductAttributeTemplate
    suspend fun fetchAttributeDefinitions(categoryId: String): List<OwnProductAttributeDefinition>
    suspend fun fetchAttributeTemplates(categoryId: String): List<OwnProductAttributeTemplate>
    suspend fun previewTemplateImpact(categoryId: String, requiredAttributeIds: List<String>): OwnProductPimTemplateImpact
    suspend fun fetchIncompleteProducts(categoryId: String, search: String, limit: Int, offset: Int): List<OwnProductPimIncompleteProduct>
    suspend fun bulkFillMissingAttribute(categoryId: String, attributeId: String, productIds: List<String>, value: String): OwnProductPimBulkResult
    suspend fun fetchPimRecomputeJobs(categoryId: String, status: String?, limit: Int, offset: Int): List<OwnProductPimRecomputeJob>
    suspend fun retryPimRecomputeJob(jobId: Long)
    suspend fun previewPimImport(categoryId: String, rows: List<OwnProductPimImportCandidate>): OwnProductPimImportPreview
    suspend fun applyPimImport(categoryId: String, rows: List<OwnProductPimImportCandidate>, mode: String): OwnProductPimImportApplyResult
    suspend fun resolvePimImportIdentifiers(categoryId: String, rows: List<Map<String, String>>): List<OwnProductPimImportIdentityMatch>
    suspend fun createPimImportJob(categoryId: String, fileName: String, rows: List<OwnProductPimImportCandidate>, mappingSnapshot: Map<String, String> = emptyMap(), identityResolution: List<OwnProductPimImportIdentityMatch> = emptyList()): OwnProductPimImportJob
    suspend fun applyPimImportJobBatch(jobId: String, categoryId: String, mode: String, batchSize: Int): OwnProductPimImportJob
    suspend fun cancelPimImportJob(jobId: String)
    suspend fun correctPimImportJobRow(jobId: String, rowNumber: Int, productId: String)
    suspend fun archivePimImportJob(jobId: String, reason: String)
    suspend fun restorePimImportJob(jobId: String)
    suspend fun previewPimImportCompensation(jobId: String): List<OwnProductPimImportCompensationRow>
    suspend fun compensatePimImportJobRows(jobId: String, rowNumbers: List<Int>): OwnProductPimImportCompensationResult
    suspend fun fetchOwnProductDuplicateCandidates(categoryId: String, limit: Int): List<OwnProductDuplicateCandidate>
    suspend fun previewOwnProductMerge(sourceProductId: String, targetProductId: String): OwnProductMergePreview
    suspend fun mergeOwnProducts(sourceProductId: String, targetProductId: String, reason: String): OwnProductMergeResult
    suspend fun fetchOwnProductVariantIdentityDiagnostics(categoryId: String): OwnProductVariantIdentityDiagnostics
    suspend fun searchOwnProductVariantIdentityCandidates(categoryId: String, query: String, limit: Int): List<OwnProductVariantIdentityCandidate>
    suspend fun fetchOwnProductMergeHistory(categoryId: String, limit: Int): List<OwnProductMergeHistoryEntry>
    suspend fun fetchPimImportJobs(categoryId: String, limit: Int): List<OwnProductPimImportJob>
    suspend fun fetchPimImportJobRows(jobId: String): List<OwnProductPimImportJobRow>
    suspend fun fetchPimImportJobEvents(jobId: String): List<OwnProductPimImportJobEvent>
}
