package com.mmbazaar.admin.feature.ownbusiness.products.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeDefinition
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMedia
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMediaAssetUploadResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMediaSignedAccess
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimSnapshot
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeTemplate
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimTemplateImpact
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimIncompleteProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimBulkResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimRecomputeJob
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportCandidate
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportPreview
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportApplyResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportJob
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportJobRow
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportJobEvent
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportCompensationRow
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDuplicateCandidate
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMergePreview
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMergeResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantIdentityDiagnostics
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantIdentityCandidate
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMergeHistoryEntry
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportIdentityMatch
import com.mmbazaar.admin.feature.ownbusiness.products.data.OwnProductPimCsvReader
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimPolicy
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnProductPimState(
    val productId: String? = null,
    val snapshot: OwnProductPimSnapshot? = null,
    val loading: Boolean = false,
    val saving: Boolean = false,
    val permissionDenied: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val uploadingMediaId: String? = null,
    val lastUpload: OwnProductMediaAssetUploadResult? = null,
    val openingAssetId: String? = null,
    val categories: List<OwnProductCategory> = emptyList(),
    val templateDefinitions: List<OwnProductAttributeDefinition> = emptyList(),
    val categoryTemplates: List<OwnProductAttributeTemplate> = emptyList(),
    val selectedTemplateCategoryId: String? = null,
    val templateImpact: OwnProductPimTemplateImpact? = null,
    val incompleteProducts: List<OwnProductPimIncompleteProduct> = emptyList(),
    val loadingIncomplete: Boolean = false,
    val incompleteError: String? = null,
    val incompleteOffset: Int = 0,
    val incompleteHasMore: Boolean = false,
    val bulkResult: OwnProductPimBulkResult? = null,
    val queueJobs: List<OwnProductPimRecomputeJob> = emptyList(),
    val queueLoading: Boolean = false,
    val queueError: String? = null,
    val csvPreview: OwnProductPimImportPreview? = null,
    val csvApplyResult: OwnProductPimImportApplyResult? = null,
    val csvImportError: String? = null,
    val csvImportLoading: Boolean = false,
    val csvNextOffset: Int = 0,
    val csvImportJob: OwnProductPimImportJob? = null,
    val csvImportJobs: List<OwnProductPimImportJob> = emptyList(),
    val csvJobRows: List<OwnProductPimImportJobRow> = emptyList(),
    val csvJobEvents: List<OwnProductPimImportJobEvent> = emptyList(),
    val csvCompensationRows: List<OwnProductPimImportCompensationRow> = emptyList(),
    val csvCompensationLoading: Boolean = false,
    val csvCorrectionProducts: List<OwnProduct> = emptyList(),
    val duplicateCandidates: List<OwnProductDuplicateCandidate> = emptyList(),
    val mergePreview: OwnProductMergePreview? = null,
    val mergeResult: OwnProductMergeResult? = null,
    val mergeLoading: Boolean = false,
    val variantIdentityDiagnostics: OwnProductVariantIdentityDiagnostics? = null,
    val variantIdentityCandidates: List<OwnProductVariantIdentityCandidate> = emptyList(),
    val variantIdentitySearchQuery: String = "",
    val variantIdentitySearchLoading: Boolean = false,
    val variantIdentitySearchError: String? = null,
    val mergeHistory: List<OwnProductMergeHistoryEntry> = emptyList(),
    val csvHeaders: List<String> = emptyList(),
    val csvRawRows: List<Map<String, String>> = emptyList(),
    val csvFileName: String = "Own-PIM-Import.csv",
    val csvIdentityMatches: List<OwnProductPimImportIdentityMatch> = emptyList(),
    val csvMappingTargets: Map<String, String> = emptyMap()
)

class OwnProductPimController(
    private val repository: OwnProductRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnProductPimState())
    private var requestId = 0L
    private var pendingCsvCandidates: List<OwnProductPimImportCandidate> = emptyList()
    private val csvReader = OwnProductPimCsvReader()
    val state: StateFlow<OwnProductPimState> = mutableState.asStateFlow()

    fun load(productId: String, categoryId: String? = null) {
        if (productId.isBlank()) return
        val request = ++requestId
        mutableState.value = mutableState.value.copy(productId = productId, snapshot = null, loading = true, error = null, message = null, permissionDenied = false)
        scope.launch {
            try {
                val categories = runCatching { repository.fetchCategories() }.getOrDefault(emptyList())
                val templateDefinitions = if (!categoryId.isNullOrBlank()) {
                    runCatching { repository.fetchAttributeDefinitions(categoryId) }.getOrDefault(emptyList())
                } else emptyList()
                val categoryTemplates = if (!categoryId.isNullOrBlank()) {
                    runCatching { repository.fetchAttributeTemplates(categoryId) }.getOrDefault(emptyList())
                } else emptyList()
                val queueJobs = if (!categoryId.isNullOrBlank()) {
                    runCatching { repository.fetchPimRecomputeJobs(categoryId, null, 50, 0) }.getOrDefault(emptyList())
                } else emptyList()
                val importJobs = if (!categoryId.isNullOrBlank()) {
                    runCatching { repository.fetchPimImportJobs(categoryId, 50) }.getOrDefault(emptyList())
                } else emptyList()
                val activeImportJob = importJobs.firstOrNull { it.status in setOf("previewed", "applying") }
                val activeImportRows = activeImportJob?.let {
                    runCatching { repository.fetchPimImportJobRows(it.id) }.getOrDefault(emptyList())
                }.orEmpty()
                val activeImportEvents = activeImportJob?.let {
                    runCatching { repository.fetchPimImportJobEvents(it.id) }.getOrDefault(emptyList())
                }.orEmpty()
                val snapshot = repository.fetchPimSnapshot(productId)
                if (request == requestId && mutableState.value.productId == productId) {
                    mutableState.value = mutableState.value.copy(snapshot = snapshot, categories = categories, templateDefinitions = templateDefinitions, categoryTemplates = categoryTemplates, queueJobs = queueJobs, csvImportJobs = importJobs, csvImportJob = activeImportJob, csvJobRows = activeImportRows, csvNextOffset = activeImportJob?.nextOffset ?: 0, selectedTemplateCategoryId = categoryId, loading = false)
                }
            } catch (cancelled: CancellationException) {
                if (request == requestId) mutableState.value = mutableState.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                if (request == requestId) mutableState.value = mutableState.value.copy(
                    loading = false,
                    permissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = failure.message ?: "PIM তথ্য লোড করা যায়নি।"
                )
            }
        }
    }

    fun saveDefinition(definition: OwnProductAttributeDefinition) {
        if (mutableState.value.saving) return
        val normalized = try { OwnProductPimPolicy.normalizeDefinition(definition) }
        catch (failure: IllegalArgumentException) {
            mutableState.value = mutableState.value.copy(error = failure.message ?: "Attribute তথ্য সঠিক নয়।")
            return
        }
        mutate {
            repository.saveAttributeDefinition(normalized)
            "Attribute definition সংরক্ষিত হয়েছে।"
        }
    }

    fun loadTemplateCategory(categoryId: String) {
        if (categoryId.isBlank()) return
        scope.launch {
            try {
                val definitions = repository.fetchAttributeDefinitions(categoryId)
                val templates = repository.fetchAttributeTemplates(categoryId)
                val queueJobs = repository.fetchPimRecomputeJobs(categoryId, null, 50, 0)
                val importJobs = repository.fetchPimImportJobs(categoryId, 50)
                val activeImportJob = importJobs.firstOrNull { it.status in setOf("previewed", "applying") }
                val activeImportRows = activeImportJob?.let { repository.fetchPimImportJobRows(it.id) }.orEmpty()
                val activeImportEvents = activeImportJob?.let { repository.fetchPimImportJobEvents(it.id) }.orEmpty()
                mutableState.value = mutableState.value.copy(
                    selectedTemplateCategoryId = categoryId,
                    templateDefinitions = definitions,
                    categoryTemplates = templates,
                    queueJobs = queueJobs,
                    csvImportJobs = importJobs, csvImportJob = activeImportJob,
                    csvJobRows = activeImportRows, csvJobEvents = activeImportEvents,
                    csvNextOffset = activeImportJob?.nextOffset ?: 0,
                    templateImpact = null,
                    incompleteProducts = emptyList(),
                    incompleteOffset = 0,
                    incompleteHasMore = false
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    error = failure.message ?: "Category attributes লোড করা যায়নি।"
                )
            }
        }
    }

    fun previewTemplateImpact(categoryId: String, requiredAttributeIds: List<String>) {
        scope.launch {
            try {
                val impact = repository.previewTemplateImpact(categoryId, requiredAttributeIds)
                mutableState.value = mutableState.value.copy(templateImpact = impact, error = null)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(error = failure.message ?: "Template impact preview পাওয়া যায়নি।")
            }
        }
    }

    fun previewCsvImport(categoryId: String, bytes: ByteArray, fileName: String = "Own-PIM-Import.csv") {
        mutableState.value = mutableState.value.copy(
            csvImportLoading = true, csvPreview = null, csvApplyResult = null,
            csvImportJob = null, csvJobRows = emptyList(), csvImportError = null,
            csvIdentityMatches = emptyList(), csvHeaders = emptyList(), csvRawRows = emptyList()
        )
        scope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) { csvReader.read(bytes) }
                val definitions = repository.fetchAttributeDefinitions(categoryId)
                val definitionKeys = definitions.map(OwnProductAttributeDefinition::key).toSet()
                val identityKeys = setOf("product_id", "sku", "barcode", "variant_id", "variant_sku", "variant_barcode")
                val initialMapping = parsed.headers.associateWith { header ->
                    val normalized = header.trim().lowercase().replace(' ', '_').replace('-', '_')
                    when {
                        normalized in identityKeys -> normalized
                        header.trim() in definitionKeys -> "attribute:${header.trim()}"
                        else -> "skip"
                    }
                }
                mutableState.value = mutableState.value.copy(
                    csvHeaders = parsed.headers,
                    csvRawRows = parsed.rows,
                    csvFileName = fileName,
                    csvImportLoading = false,
                    csvImportError = null,
                    csvMappingTargets = initialMapping
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(csvImportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    csvImportLoading = false,
                    csvImportError = failure.message ?: "CSV file পড়া যায়নি।"
                )
            }
        }
    }

    fun confirmCsvImportMapping(categoryId: String, mapping: Map<String, String>) {
        val state = mutableState.value
        if (state.csvImportLoading || state.csvRawRows.isEmpty() || state.csvHeaders.isEmpty()) return
        val allowedIdentityKeys = setOf("product_id", "sku", "barcode", "variant_id", "variant_sku", "variant_barcode")
        val mappedTargets = mapping.values.filter { it != "skip" }
        if (mappedTargets.distinct().size != mappedTargets.size) {
            mutableState.value = state.copy(csvImportError = "একই target-এ একাধিক CSV column map করা যাবে না।")
            return
        }
        val identityHeaders = mapping.filterValues { it in allowedIdentityKeys }
        if (identityHeaders.isEmpty()) {
            mutableState.value = state.copy(csvImportError = "Product শনাক্ত করতে product_id, SKU, barcode বা variant identifier map করুন।")
            return
        }
        val attributeTargets = mapping.values.filter { it.startsWith("attribute:") }
            .map { it.removePrefix("attribute:") }
        if (attributeTargets.isEmpty()) {
            mutableState.value = state.copy(csvImportError = "কমপক্ষে একটি category attribute column map করুন।")
            return
        }
        val definitions = state.templateDefinitions.associateBy(OwnProductAttributeDefinition::key)
        if (attributeTargets.any { it !in definitions }) {
            mutableState.value = state.copy(csvImportError = "নির্বাচিত attribute এই category-তে নেই।")
            return
        }
        mutableState.value = state.copy(csvImportLoading = true, csvImportError = null, csvIdentityMatches = emptyList())
        scope.launch {
            try {
                val identifierRows = state.csvRawRows.map { row ->
                    identityHeaders.mapNotNull { (header, target) ->
                        row[header]?.trim()?.takeIf(String::isNotEmpty)?.let { target to it }
                    }.toMap()
                }
                val matches = identifierRows.chunked(100).mapIndexed { chunkIndex, chunk ->
                    repository.resolvePimImportIdentifiers(categoryId, chunk)
                        .map { it.copy(rowNumber = it.rowNumber + chunkIndex * 100) }
                }.flatten()
                val candidates = state.csvRawRows.mapIndexed { index, row ->
                    val attributes = mapping.mapNotNull { (header, target) ->
                        if (!target.startsWith("attribute:")) null
                        else target.removePrefix("attribute:") to row[header].orEmpty()
                    }.toMap()
                    OwnProductPimImportCandidate(
                        productId = matches.getOrNull(index)?.productId.orEmpty(),
                        values = attributes
                    )
                }
                val previews = candidates.chunked(100).mapIndexed { index, batch ->
                    val batchPreview = repository.previewPimImport(categoryId, batch)
                    batchPreview.copy(rows = batchPreview.rows.map { it.copy(rowNumber = it.rowNumber + index * 100) })
                }
                val preview = OwnProductPimImportPreview(
                    totalRows = candidates.size,
                    validRows = previews.sumOf(OwnProductPimImportPreview::validRows),
                    invalidRows = previews.sumOf(OwnProductPimImportPreview::invalidRows),
                    rows = previews.flatMap(OwnProductPimImportPreview::rows)
                )
                val job = repository.createPimImportJob(categoryId, state.csvFileName, candidates, mapping, matches)
                val importJobs = repository.fetchPimImportJobs(categoryId, 50)
                val jobRows = repository.fetchPimImportJobRows(job.id)
                val jobEvents = repository.fetchPimImportJobEvents(job.id)
                val correctionProducts = repository.fetchProducts().filter { it.categoryId == categoryId }
                mutableState.value = mutableState.value.copy(
                    csvPreview = preview, csvImportJob = job, csvImportJobs = importJobs,
                    csvJobRows = jobRows, csvJobEvents = jobEvents, csvCorrectionProducts = correctionProducts, csvImportLoading = false,
                    csvImportError = null, csvNextOffset = job.nextOffset,
                    csvApplyResult = null, csvIdentityMatches = matches,
                    csvRawRows = emptyList(), csvHeaders = emptyList()
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(csvImportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    csvImportLoading = false,
                    csvImportError = failure.message ?: "CSV mapping/identity preview তৈরি করা যায়নি।"
                )
            }
        }
    }

    fun applyCsvImport(categoryId: String, mode: String) {
        val job = mutableState.value.csvImportJob ?: return
        if (mutableState.value.csvImportLoading || job.status !in setOf("previewed", "applying")) return
        if (mode == "atomic" && (job.totalRows > 100 || job.invalidRows > 0 || job.nextOffset > 0)) {
            mutableState.value = mutableState.value.copy(
                csvImportError = "Atomic apply-এর জন্য ১০০ বা কম valid row এবং untouched job প্রয়োজন।"
            )
            return
        }
        mutableState.value = mutableState.value.copy(csvImportLoading = true, csvImportError = null)
        val productId = mutableState.value.productId ?: return
        scope.launch {
            try {
                var current = job
                do {
                    current = repository.applyPimImportJobBatch(current.id, categoryId, mode, 100)
                    val rows = repository.fetchPimImportJobRows(current.id)
                    val events = repository.fetchPimImportJobEvents(current.id)
                    val jobs = repository.fetchPimImportJobs(categoryId, 50)
                    mutableState.value = mutableState.value.copy(
                        csvImportJob = current, csvImportJobs = jobs, csvJobRows = rows, csvJobEvents = events,
                        csvNextOffset = current.nextOffset
                    )
                } while (mode == "partial" && current.status == "applying")
                val snapshot = repository.fetchPimSnapshot(productId)
                val queue = repository.fetchPimRecomputeJobs(categoryId, null, 50, 0)
                mutableState.value = mutableState.value.copy(
                    snapshot = snapshot, queueJobs = queue,
                    csvImportJob = current, csvImportLoading = false, csvImportError = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(csvImportLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                val jobs = runCatching { repository.fetchPimImportJobs(categoryId, 50) }.getOrDefault(mutableState.value.csvImportJobs)
                val refreshed = jobs.firstOrNull { it.id == job.id } ?: mutableState.value.csvImportJob
                val rows = refreshed?.let { runCatching { repository.fetchPimImportJobRows(it.id) }.getOrDefault(mutableState.value.csvJobRows) }
                    ?: mutableState.value.csvJobRows
                mutableState.value = mutableState.value.copy(
                    csvImportJob = refreshed, csvImportJobs = jobs, csvJobRows = rows,
                    csvNextOffset = refreshed?.nextOffset ?: mutableState.value.csvNextOffset,
                    csvImportLoading = false,
                    csvImportError = failure.message ?: "CSV import apply failed. Durable job checkpoint is preserved."
                )
            }
        }
    }

    fun openCsvImportJob(categoryId: String, jobId: String) {
        scope.launch {
            try {
                val jobs = repository.fetchPimImportJobs(categoryId, 50)
                val job = jobs.firstOrNull { it.id == jobId } ?: return@launch
                val rows = repository.fetchPimImportJobRows(jobId)
                val events = repository.fetchPimImportJobEvents(jobId)
                val correctionProducts = repository.fetchProducts().filter { it.categoryId == categoryId }
                mutableState.value = mutableState.value.copy(
                    csvImportJob = job, csvImportJobs = jobs, csvJobRows = rows, csvJobEvents = events,
                    csvNextOffset = job.nextOffset, csvImportError = null,
                    csvIdentityMatches = job.identityMatches
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(csvImportError = failure.message ?: "Import job খোলা যায়নি।")
            }
        }
    }

    fun correctCsvImportJobRow(categoryId: String, jobId: String, rowNumber: Int, productId: String) {
        if (mutableState.value.csvImportLoading) return
        val normalizedProductId = productId.trim()
        if (normalizedProductId.isBlank()) {
            mutableState.value = mutableState.value.copy(csvImportError = "সঠিক Own product ID দিন।")
            return
        }
        mutableState.value = mutableState.value.copy(csvImportLoading = true, csvImportError = null)
        scope.launch {
            try {
                repository.correctPimImportJobRow(jobId, rowNumber, normalizedProductId)
                val jobs = repository.fetchPimImportJobs(categoryId, 50)
                val job = jobs.firstOrNull { it.id == jobId }
                    ?: throw IllegalStateException("Import job পাওয়া যায়নি।")
                val rows = repository.fetchPimImportJobRows(jobId)
                val events = repository.fetchPimImportJobEvents(jobId)
                mutableState.value = mutableState.value.copy(
                    csvImportJob = job, csvImportJobs = jobs, csvJobRows = rows,
                    csvIdentityMatches = job.identityMatches, csvJobEvents = events,
                    csvImportLoading = false, csvImportError = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    csvImportLoading = false,
                    csvImportError = failure.message ?: "Import row correction সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }

    fun loadOwnProductDuplicateCandidates(categoryId: String) {
        if (categoryId.isBlank() || mutableState.value.mergeLoading) return
        mutableState.value = mutableState.value.copy(mergeLoading = true, mergePreview = null, mergeResult = null)
        scope.launch {
            try {
                val candidates = repository.fetchOwnProductDuplicateCandidates(categoryId, 100)
                val diagnostics = repository.fetchOwnProductVariantIdentityDiagnostics(categoryId)
                val history = repository.fetchOwnProductMergeHistory(categoryId, 50)
                mutableState.value = mutableState.value.copy(
                    duplicateCandidates = candidates, variantIdentityDiagnostics = diagnostics,
                    mergeHistory = history, mergeLoading = false,
                    mergePreview = null, mergeResult = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    mergeLoading = false, error = failure.message ?: "Duplicate product list পাওয়া যায়নি।"
                )
            }
        }
    }

    fun searchOwnProductVariantIdentityCandidates(categoryId: String, query: String) {
        val normalized = query.trim()
        if (categoryId.isBlank() || normalized.length !in 2..80 || mutableState.value.variantIdentitySearchLoading) {
            mutableState.value = mutableState.value.copy(
                variantIdentitySearchError = "SKU/barcode search-এর জন্য ২–৮০ অক্ষর দিন।"
            )
            return
        }
        mutableState.value = mutableState.value.copy(
            variantIdentitySearchLoading = true, variantIdentitySearchQuery = normalized,
            variantIdentitySearchError = null, variantIdentityCandidates = emptyList()
        )
        scope.launch {
            try {
                val candidates = repository.searchOwnProductVariantIdentityCandidates(categoryId, normalized, 100)
                mutableState.value = mutableState.value.copy(
                    variantIdentitySearchLoading = false,
                    variantIdentityCandidates = candidates,
                    variantIdentitySearchError = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    variantIdentitySearchLoading = false,
                    variantIdentitySearchError = failure.message ?: "SKU/barcode candidate search হয়নি।"
                )
            }
        }
    }

    fun previewOwnProductMerge(sourceProductId: String, targetProductId: String) {
        mutableState.value = mutableState.value.copy(mergeLoading = true, mergePreview = null, mergeResult = null)
        scope.launch {
            try {
                val preview = repository.previewOwnProductMerge(sourceProductId, targetProductId)
                mutableState.value = mutableState.value.copy(mergePreview = preview, mergeLoading = false)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    mergeLoading = false, error = failure.message ?: "Product merge preview পাওয়া যায়নি।"
                )
            }
        }
    }

    fun mergeOwnProducts(sourceProductId: String, targetProductId: String, reason: String) {
        val preview = mutableState.value.mergePreview ?: return
        if (!preview.canMerge || preview.sourceProductId != sourceProductId ||
            preview.targetProductId != targetProductId || mutableState.value.mergeLoading) return
        mutableState.value = mutableState.value.copy(mergeLoading = true, mergeResult = null)
        scope.launch {
            try {
                val result = repository.mergeOwnProducts(sourceProductId, targetProductId, reason)
                val candidates = repository.fetchOwnProductDuplicateCandidates(
                    preview.categoryId.orEmpty(), 100
                )
                val history = repository.fetchOwnProductMergeHistory(preview.categoryId.orEmpty(), 50)
                val diagnostics = repository.fetchOwnProductVariantIdentityDiagnostics(preview.categoryId.orEmpty())
                mutableState.value = mutableState.value.copy(
                    mergeResult = result, duplicateCandidates = candidates,
                    mergeHistory = history, variantIdentityDiagnostics = diagnostics,
                    mergePreview = null, mergeLoading = false,
                    message = "Duplicate source product inactive করা হয়েছে এবং merge mapping audit-এ সংরক্ষিত।"
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    mergeLoading = false, error = failure.message ?: "Own product merge সম্পন্ন হয়নি।"
                )
            }
        }
    }

    fun previewCsvImportCompensation(jobId: String) {
        mutableState.value = mutableState.value.copy(csvCompensationLoading = true, csvImportError = null)
        scope.launch {
            try {
                val rows = repository.previewPimImportCompensation(jobId)
                mutableState.value = mutableState.value.copy(
                    csvCompensationRows = rows, csvCompensationLoading = false, csvImportError = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    csvCompensationLoading = false,
                    csvImportError = failure.message ?: "Compensation preview তৈরি করা যায়নি।"
                )
            }
        }
    }

    fun compensateCsvImport(categoryId: String, jobId: String) {
        val eligible = mutableState.value.csvCompensationRows.filter(OwnProductPimImportCompensationRow::canCompensate)
            .map(OwnProductPimImportCompensationRow::rowNumber)
        if (eligible.isEmpty() || mutableState.value.csvCompensationLoading) return
        mutableState.value = mutableState.value.copy(csvCompensationLoading = true, csvImportError = null)
        scope.launch {
            try {
                val result = repository.compensatePimImportJobRows(jobId, eligible)
                val jobs = repository.fetchPimImportJobs(categoryId, 50)
                val job = jobs.firstOrNull { it.id == jobId }
                val rows = repository.fetchPimImportJobRows(jobId)
                val events = repository.fetchPimImportJobEvents(jobId)
                val compensationRows = repository.previewPimImportCompensation(jobId)
                mutableState.value = mutableState.value.copy(
                    csvImportJobs = jobs, csvImportJob = job, csvJobRows = rows,
                    csvJobEvents = events, csvCompensationRows = compensationRows,
                    csvCompensationLoading = false,
                    csvImportError = if (result.conflictCount > 0)
                        "${result.compensatedCount} row compensated • ${result.conflictCount} conflict; conflict rows were not overwritten."
                    else null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    csvCompensationLoading = false,
                    csvImportError = failure.message ?: "Import compensation সম্পন্ন করা যায়নি।"
                )
            }
        }
    }

    fun archiveCsvImportJob(categoryId: String, jobId: String, reason: String) {
        scope.launch {
            try {
                repository.archivePimImportJob(jobId, reason)
                val jobs = repository.fetchPimImportJobs(categoryId, 50)
                val selected = jobs.firstOrNull { it.id == jobId }
                val events = if (selected != null) repository.fetchPimImportJobEvents(jobId) else emptyList()
                mutableState.value = mutableState.value.copy(
                    csvImportJobs = jobs,
                    csvImportJob = if (mutableState.value.csvImportJob?.id == jobId) selected else mutableState.value.csvImportJob,
                    csvJobEvents = if (mutableState.value.csvImportJob?.id == jobId) events else mutableState.value.csvJobEvents,
                    csvImportError = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(csvImportError = failure.message ?: "Import job archive করা যায়নি।")
            }
        }
    }

    fun restoreCsvImportJob(categoryId: String, jobId: String) {
        scope.launch {
            try {
                repository.restorePimImportJob(jobId)
                val jobs = repository.fetchPimImportJobs(categoryId, 50)
                val selected = jobs.firstOrNull { it.id == jobId }
                val events = if (selected != null) repository.fetchPimImportJobEvents(jobId) else emptyList()
                mutableState.value = mutableState.value.copy(
                    csvImportJobs = jobs,
                    csvImportJob = if (mutableState.value.csvImportJob?.id == jobId) selected else mutableState.value.csvImportJob,
                    csvJobEvents = if (mutableState.value.csvImportJob?.id == jobId) events else mutableState.value.csvJobEvents,
                    csvImportError = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(csvImportError = failure.message ?: "Import job restore করা যায়নি।")
            }
        }
    }

    fun cancelCsvImportJob(categoryId: String, jobId: String) {
        scope.launch {
            try {
                repository.cancelPimImportJob(jobId)
                val jobs = repository.fetchPimImportJobs(categoryId, 50)
                val job = jobs.firstOrNull { it.id == jobId }
                val rows = repository.fetchPimImportJobRows(jobId)
                val events = repository.fetchPimImportJobEvents(jobId)
                mutableState.value = mutableState.value.copy(
                    csvImportJobs = jobs, csvImportJob = job,
                    csvJobRows = rows, csvJobEvents = events,
                    csvImportError = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(csvImportError = failure.message ?: "Import job cancel করা যায়নি।")
            }
        }
    }

    fun loadQueue(categoryId: String, status: String? = null) {
        mutableState.value = mutableState.value.copy(queueLoading = true, queueError = null)
        scope.launch {
            try {
                val jobs = repository.fetchPimRecomputeJobs(categoryId, status, 50, 0)
                mutableState.value = mutableState.value.copy(queueJobs = jobs, queueLoading = false)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    queueLoading = false, queueError = failure.message ?: "Queue status লোড করা যায়নি।"
                )
            }
        }
    }

    fun retryQueueJob(categoryId: String, jobId: Long) {
        scope.launch {
            try {
                repository.retryPimRecomputeJob(jobId)
                loadQueue(categoryId)
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    queueError = failure.message ?: "Queue job retry করা যায়নি।"
                )
            }
        }
    }

    fun bulkFillMissingAttribute(
        categoryId: String,
        attributeId: String,
        productIds: List<String>,
        value: String
    ) {
        if (mutableState.value.saving) return
        val productId = mutableState.value.productId ?: return
        mutableState.value = mutableState.value.copy(saving = true, error = null, bulkResult = null)
        scope.launch {
            try {
                val result = repository.bulkFillMissingAttribute(categoryId, attributeId, productIds, value)
                val snapshot = repository.fetchPimSnapshot(productId)
                val refreshedQueue = repository.fetchIncompleteProducts(categoryId, "", 30, 0)
                mutableState.value = mutableState.value.copy(
                    snapshot = snapshot, incompleteProducts = refreshedQueue,
                    incompleteOffset = refreshedQueue.size, incompleteHasMore = refreshedQueue.size == 30,
                    loadingIncomplete = false, saving = false, bulkResult = result,
                    message = "Bulk fill: ${result.savedCount} saved, ${result.conflictCount} conflict, ${result.failedCount} failed."
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false, error = failure.message ?: "Bulk repair failed."
                )
            }
        }
    }

    fun loadIncompleteProducts(categoryId: String, search: String = "", append: Boolean = false) {
        if (mutableState.value.loadingIncomplete) return
        val offset = if (append) mutableState.value.incompleteOffset else 0
        mutableState.value = mutableState.value.copy(loadingIncomplete = true, incompleteError = null)
        scope.launch {
            try {
                val page = repository.fetchIncompleteProducts(categoryId, search, 30, offset)
                mutableState.value = mutableState.value.copy(
                    incompleteProducts = if (append) mutableState.value.incompleteProducts + page else page,
                    loadingIncomplete = false,
                    incompleteOffset = offset + page.size,
                    incompleteHasMore = page.size == 30,
                    incompleteError = null
                )
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    loadingIncomplete = false,
                    incompleteError = failure.message ?: "Incomplete product queue লোড করা যায়নি।"
                )
            }
        }
    }

    fun saveTemplate(template: OwnProductAttributeTemplate) {
        if (template.active && mutableState.value.categoryTemplates.any {
                it.active && it.id != template.id && it.categoryId == template.categoryId
            }) {
            mutableState.value = mutableState.value.copy(
                error = "এই category-তে আগে active template archive করুন, তারপর archived template restore করুন।"
            )
            return
        }
        if (template.categoryId.isBlank() || template.name.isBlank()) {
            mutableState.value = mutableState.value.copy(error = "Category ID ও template name আবশ্যক।")
            return
        }
        if (template.requiredAttributeIds.distinct().size != template.requiredAttributeIds.size) {
            mutableState.value = mutableState.value.copy(error = "একই attribute একাধিকবার নির্বাচন করা যাবে না।")
            return
        }
        mutate {
            repository.saveAttributeTemplate(template)
            "Category template সংরক্ষিত হয়েছে।"
        }
    }

    fun saveValues(values: Map<String, String>) {
        val productId = mutableState.value.productId ?: return
        mutate {
            repository.saveAttributeValues(productId, values)
            "Product attributes সংরক্ষিত হয়েছে।"
        }
    }

    fun openMediaAsset(assetId: String, onReady: (OwnProductMediaSignedAccess) -> Unit) {
        if (mutableState.value.openingAssetId != null) return
        val productId = mutableState.value.productId ?: return
        mutableState.value = mutableState.value.copy(openingAssetId = assetId, error = null)
        scope.launch {
            try {
                val access = repository.createProductMediaSignedAccess(assetId)
                if (mutableState.value.productId == productId) onReady(access)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    error = failure.message ?: "Media preview access পাওয়া যায়নি।"
                )
            } finally {
                if (mutableState.value.productId == productId) {
                    mutableState.value = mutableState.value.copy(openingAssetId = null)
                }
            }
        }
    }

    fun uploadMediaAsset(mediaId: String, fileName: String, mimeType: String, bytes: ByteArray) {
        val productId = mutableState.value.productId ?: return
        if (mutableState.value.uploadingMediaId != null) return
        mutableState.value = mutableState.value.copy(
            uploadingMediaId = mediaId, error = null, message = null, lastUpload = null
        )
        scope.launch {
            try {
                val result = repository.uploadProductMediaAsset(productId, mediaId, fileName, mimeType, bytes)
                val snapshot = repository.fetchPimSnapshot(productId)
                if (mutableState.value.productId == productId) {
                    mutableState.value = mutableState.value.copy(
                        snapshot = snapshot, uploadingMediaId = null, lastUpload = result,
                        message = "ফাইল private storage-এ সংরক্ষিত। নিরাপত্তা scan সম্পন্ন না হওয়া পর্যন্ত access বন্ধ থাকবে।"
                    )
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(uploadingMediaId = null)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    uploadingMediaId = null,
                    permissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = failure.message ?: "Private media upload করা যায়নি।"
                )
            }
        }
    }

    fun saveMedia(media: OwnProductMedia) {
        val normalized = try { OwnProductPimPolicy.normalizeMedia(media) }
        catch (failure: IllegalArgumentException) {
            mutableState.value = mutableState.value.copy(error = failure.message ?: "Media তথ্য সঠিক নয়।")
            return
        }
        mutate {
            repository.saveProductMedia(normalized)
            "Media metadata ও usage-rights সংরক্ষিত হয়েছে।"
        }
    }

    fun reviewMediaRights(mediaId: String, expectedVersion: Int, action: String, reason: String) {
        if (action !in setOf("submit", "approve", "reject")) return
        mutate {
            repository.transitionProductMediaRights(mediaId, expectedVersion, action, reason)
            when (action) {
                "submit" -> "Creative asset ও usage-rights review-এর জন্য জমা হয়েছে।"
                "approve" -> "Creative asset ও usage-rights অনুমোদিত হয়েছে।"
                else -> "Creative asset ও usage-rights review প্রত্যাখ্যাত হয়েছে।"
            }
        }
    }

    private fun mutate(operation: suspend () -> Any) {
        if (mutableState.value.saving) return
        val productId = mutableState.value.productId ?: return
        mutableState.value = mutableState.value.copy(saving = true, error = null, message = null)
        scope.launch {
            try {
                operation()
                val snapshot = repository.fetchPimSnapshot(productId)
                val selectedCategory = mutableState.value.selectedTemplateCategoryId
                val templates = if (!selectedCategory.isNullOrBlank()) repository.fetchAttributeTemplates(selectedCategory) else emptyList()
                if (mutableState.value.productId == productId) {
                    mutableState.value = mutableState.value.copy(snapshot = snapshot, categoryTemplates = templates, saving = false, message = "সংরক্ষণ সম্পন্ন।")
                }
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    permissionDenied = failure is SupabaseHttpException && failure.statusCode in 401..403,
                    error = failure.message ?: "পরিবর্তন সংরক্ষণ করা যায়নি।"
                )
            }
        }
    }
}
