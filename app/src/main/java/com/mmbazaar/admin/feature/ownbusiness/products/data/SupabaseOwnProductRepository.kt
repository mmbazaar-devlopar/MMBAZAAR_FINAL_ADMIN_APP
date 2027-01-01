package com.mmbazaar.admin.feature.ownbusiness.products.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductCategory
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPolicy
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariant
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantPolicy
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductImageUploadResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeDefinition
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeValue
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMedia
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMediaAssetUploadResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMediaAsset
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMediaSignedAccess
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeTemplate
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimCompleteness
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimTemplateImpact
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimIncompleteProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimBulkResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimBulkRowResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimRecomputeJob
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportCandidate
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportIdentityMatch
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportPreview
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportPreviewRow
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportApplyResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportApplyRow
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportJob
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportJobRow
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportJobEvent
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportCompensationRow
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimImportCompensationResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDuplicateCandidate
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMergePreview
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMergeResult
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantIdentityConflict
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantIdentityCandidate
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantIdentityDiagnostics
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMergeHistoryEntry
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimCompletenessHistoryEntry
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMediaScanEvent
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimSnapshot
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductPimPolicy
import org.json.JSONArray
import java.net.URI

/**
 * Canonical Own catalogue adapter. Reads and writes use narrow role-checked RPCs;
 * inventory/cost fields are excluded.
 */
class SupabaseOwnProductRepository(
    private val gateway: AuthenticatedSupabaseRestGateway,
    private val imageEncoder: OwnProductImageEncoder = AndroidBase64OwnProductImageEncoder()
) : OwnProductRepository {

    override suspend fun fetchProducts(): List<OwnProduct> {
        val result = mutableListOf<OwnProduct>()
        var offset = 0
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "POST",
                    pathAndQuery = OWN_PRODUCTS_RPC_PATH,
                    body = "{}",
                    headers = mapOf("Range-Unit" to "items", "Range" to "$offset-${offset + PAGE_SIZE - 1}")
                )
            )
            requireSuccess(response.statusCode)
            val page = JSONArray(response.body)
            for (index in 0 until page.length()) result += OwnProductJsonMapper.toDomain(page.getJSONObject(index))
            if (page.length() < PAGE_SIZE) break
            offset += PAGE_SIZE
        }
        return result
    }

    override suspend fun fetchCategories(): List<OwnProductCategory> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = "$CATEGORY_PATH?select=id,name,parent_id&is_active=eq.true&order=sort_order.asc"
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList(rows.length()) {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                val id = row.optString("id").trim()
                val name = row.optString("name").trim()
                if (id.isNotEmpty() && name.isNotEmpty()) {
                    add(
                        OwnProductCategory(
                            id = id,
                            name = name,
                            parentId = if (row.isNull("parent_id")) null
                                else row.optString("parent_id").trim().takeIf(String::isNotEmpty)
                        )
                    )
                }
            }
        }
    }

    override suspend fun saveProduct(product: OwnProduct): OwnProduct {
        val normalized = OwnProductPolicy.normalize(product)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = SAVE_OWN_PRODUCT_RPC_PATH,
                body = OwnProductJsonMapper.toSaveRpcPayload(normalized).toString()
            )
        )
        requireSuccess(response.statusCode)
        return OwnProductJsonMapper.toDomain(org.json.JSONObject(response.body))
    }

    override suspend fun setActive(productId: String, isActive: Boolean): OwnProduct {
        require(productId.isNotBlank()) { "Product id is required" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = SET_OWN_PRODUCT_ACTIVE_RPC_PATH,
                body = org.json.JSONObject().put("p_product_id", productId)
                    .put("p_is_active", isActive).toString()
            )
        )
        requireSuccess(response.statusCode)
        return OwnProductJsonMapper.toDomain(org.json.JSONObject(response.body))
    }

    override suspend fun fetchVariants(productId: String): List<OwnProductVariant> {
        require(productId.isNotBlank()) { "Product id is required" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = LIST_OWN_PRODUCT_VARIANTS_RPC_PATH,
                body = org.json.JSONObject().put("p_product_id", productId).toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList(rows.length()) {
            for (index in 0 until rows.length()) {
                add(OwnProductJsonMapper.variantToDomain(rows.getJSONObject(index)))
            }
        }
    }

    override suspend fun saveVariant(variant: OwnProductVariant): OwnProductVariant {
        val normalized = OwnProductVariantPolicy.normalize(variant)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = SAVE_OWN_PRODUCT_VARIANT_RPC_PATH,
                body = OwnProductJsonMapper.toVariantSaveRpcPayload(normalized).toString()
            )
        )
        requireSuccess(response.statusCode)
        return OwnProductJsonMapper.variantToDomain(org.json.JSONObject(response.body))
    }

    override suspend fun fetchVariantHistory(
        productId: String,
        variantId: String?
    ): List<com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantHistoryEntry> {
        require(productId.isNotBlank()) { "Product id is required" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = LIST_OWN_PRODUCT_VARIANT_HISTORY_RPC_PATH,
                body = org.json.JSONObject()
                    .put("p_product_id", productId)
                    .put("p_variant_id", variantId ?: org.json.JSONObject.NULL)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList(rows.length()) {
            for (index in 0 until rows.length()) {
                add(OwnProductJsonMapper.variantHistoryToDomain(rows.getJSONObject(index)))
            }
        }
    }

    override suspend fun fetchPimSnapshot(productId: String): OwnProductPimSnapshot {
        require(productId.isNotBlank()) { "Product id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_ATTRIBUTES_RPC_PATH,
            body = org.json.JSONObject().put("p_product_id", productId).toString()
        ))
        requireSuccess(response.statusCode)
        val payload = org.json.JSONObject(response.body)
        val definitionsJson = payload.optJSONArray("definitions") ?: JSONArray()
        val valuesJson = payload.optJSONArray("values") ?: JSONArray()
        val definitions = buildList {
            for (i in 0 until definitionsJson.length()) {
                val row = definitionsJson.getJSONObject(i)
                val choices = row.optJSONArray("allowed_values") ?: JSONArray()
                add(OwnProductAttributeDefinition(
                    id = row.optString("id"), categoryId = if (row.isNull("category_id")) null else row.optString("category_id"),
                    key = row.optString("attribute_key"), displayName = row.optString("display_name"),
                    dataType = row.optString("data_type"), allowedValues = buildList {
                        for (j in 0 until choices.length()) add(choices.optString(j))
                    }, required = row.optBoolean("is_required"), active = row.optBoolean("is_active"),
                    sortOrder = row.optInt("sort_order"), version = row.optInt("version")
                ))
            }
        }
        val values = buildList {
            for (i in 0 until valuesJson.length()) {
                val row = valuesJson.getJSONObject(i)
                add(OwnProductAttributeValue(
                    attributeId = row.optString("attribute_id"),
                    value = when (val raw = row.opt("value")) {
                        is String -> raw
                        is JSONArray -> buildList {
                            for (index in 0 until raw.length()) add(raw.optString(index))
                        }.joinToString(", ")
                        null, org.json.JSONObject.NULL -> ""
                        else -> raw.toString()
                    },
                    version = row.optInt("version")
                ))
            }
        }
        val mediaResponse = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PRODUCT_MEDIA_RPC_PATH,
            body = org.json.JSONObject().put("p_product_id", productId).toString()
        ))
        requireSuccess(mediaResponse.statusCode)
        val mediaRows = JSONArray(mediaResponse.body)
        val media = buildList {
            for (i in 0 until mediaRows.length()) add(mediaToDomain(mediaRows.getJSONObject(i)))
        }
        val assetsResponse = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PRODUCT_MEDIA_ASSETS_RPC_PATH,
            body = org.json.JSONObject().put("p_product_id", productId).toString()
        ))
        requireSuccess(assetsResponse.statusCode)
        val assetRows = JSONArray(assetsResponse.body)
        val assets = buildList {
            for (i in 0 until assetRows.length()) {
                val row = assetRows.getJSONObject(i)
                add(OwnProductMediaAsset(
                    id = row.optString("id"), productId = row.optString("product_id"),
                    mediaId = row.optString("media_id"), storageObjectPath = row.optString("storage_object_path"),
                    fileName = row.optString("file_name"), mimeType = row.optString("mime_type"),
                    byteSize = row.optLong("byte_size"), sha256 = row.optString("sha256"),
                    scanStatus = row.optString("scan_status"), uploadedAt = row.optString("uploaded_at")
                ))
            }
        }
        val scanResponse = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PRODUCT_MEDIA_SCAN_EVENTS_RPC_PATH,
            body = org.json.JSONObject().put("p_product_id", productId).toString()
        ))
        requireSuccess(scanResponse.statusCode)
        val scanRows = JSONArray(scanResponse.body)
        val scanEvents = buildList {
            for (i in 0 until scanRows.length()) {
                val row = scanRows.getJSONObject(i)
                add(OwnProductMediaScanEvent(
                    assetId = row.optString("asset_id"), productId = row.optString("product_id"),
                    scannerJobId = row.optString("scanner_job_id"), scannerProvider = row.optString("scanner_provider"),
                    scannerVersion = if (row.isNull("scanner_version")) null else row.optString("scanner_version"),
                    sha256 = row.optString("file_sha256"), verdict = row.optString("verdict"),
                    detailCode = if (row.isNull("detail_code")) null else row.optString("detail_code"),
                    occurredAt = row.optString("occurred_at")
                ))
            }
        }
        val overviewResponse = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = GET_OWN_PIM_OVERVIEW_RPC_PATH,
            body = org.json.JSONObject().put("p_product_id", productId).toString()
        ))
        requireSuccess(overviewResponse.statusCode)
        val overview = org.json.JSONObject(overviewResponse.body)
        val templateJson = overview.optJSONObject("template")
        val template = templateJson?.let { row ->
            val requiredIds = row.optJSONArray("required_attribute_ids") ?: JSONArray()
            OwnProductAttributeTemplate(
                id = row.optString("id"), categoryId = row.optString("category_id"),
                name = row.optString("name"), description = row.optString("description"),
                requiredAttributeIds = buildList { for (i in 0 until requiredIds.length()) add(requiredIds.optString(i)) },
                version = row.optInt("version"), active = row.optBoolean("is_active")
            )
        }
        val completenessJson = overview.optJSONObject("completeness")
        val completeness = completenessJson?.let { row ->
            val missing = row.optJSONArray("missing_attribute_ids") ?: JSONArray()
            OwnProductPimCompleteness(
                productId = row.optString("product_id"),
                templateId = if (row.isNull("template_id")) null else row.optString("template_id"),
                templateVersion = row.optInt("template_version"),
                requiredCount = row.optInt("required_count"),
                completedCount = row.optInt("completed_count"),
                missingAttributeIds = buildList { for (i in 0 until missing.length()) add(missing.optString(i)) },
                evaluatedAt = row.optString("evaluated_at")
            )
        }
        val templateCategoryId = overview.optString("category_id").takeIf(String::isNotBlank)
        val templateResponse = if (templateCategoryId != null) gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_TEMPLATES_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", templateCategoryId).toString()
        )) else null
        val templates = if (templateResponse != null && templateResponse.statusCode in 200..299) {
            val rows = JSONArray(templateResponse.body)
            buildList {
                for (i in 0 until rows.length()) {
                    val row = rows.getJSONObject(i)
                    val ids = row.optJSONArray("required_attribute_ids") ?: JSONArray()
                    add(OwnProductAttributeTemplate(
                        id = row.optString("id"), categoryId = row.optString("category_id"),
                        name = row.optString("name"), description = row.optString("description"),
                        requiredAttributeIds = buildList { for (j in 0 until ids.length()) add(ids.optString(j)) },
                        version = row.optInt("version"), active = row.optBoolean("is_active")
                    ))
                }
            }
        } else emptyList()
        val completenessHistoryResponse = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_COMPLETENESS_HISTORY_RPC_PATH,
            body = org.json.JSONObject().put("p_product_id", productId).toString()
        ))
        requireSuccess(completenessHistoryResponse.statusCode)
        val completenessRows = JSONArray(completenessHistoryResponse.body)
        val completenessHistory = buildList {
            for (i in 0 until completenessRows.length()) {
                val row = completenessRows.getJSONObject(i)
                val missing = row.optJSONArray("missing_attribute_ids") ?: JSONArray()
                add(OwnProductPimCompletenessHistoryEntry(
                    id = row.optLong("id"), templateVersion = row.optInt("template_version"),
                    requiredCount = row.optInt("required_count"), completedCount = row.optInt("completed_count"),
                    missingAttributeIds = buildList { for (j in 0 until missing.length()) add(missing.optString(j)) },
                    completenessPercent = row.optDouble("completeness_percent").toInt(),
                    evaluatedAt = row.optString("evaluated_at")
                ))
            }
        }
        return OwnProductPimSnapshot(definitions, values, media, assets, scanEvents, template, completeness, templates, completenessHistory)
    }

    override suspend fun saveAttributeDefinition(
        definition: OwnProductAttributeDefinition
    ): OwnProductAttributeDefinition {
        val value = OwnProductPimPolicy.normalizeDefinition(definition)
        val payload = org.json.JSONObject()
            .put("p_attribute_id", value.id.takeIf(String::isNotBlank) ?: org.json.JSONObject.NULL)
            .put("p_category_id", value.categoryId ?: org.json.JSONObject.NULL)
            .put("p_attribute_key", value.key).put("p_display_name", value.displayName)
            .put("p_data_type", value.dataType)
            .put("p_allowed_values", JSONArray(value.allowedValues))
            .put("p_is_required", value.required).put("p_sort_order", value.sortOrder)
            .put("p_expected_version", value.version)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = SAVE_OWN_PIM_ATTRIBUTE_RPC_PATH, body = payload.toString()
        ))
        requireSuccess(response.statusCode)
        val row = org.json.JSONObject(response.body)
        val choices = row.optJSONArray("allowed_values") ?: JSONArray()
        return value.copy(
            id = row.optString("id"), categoryId = if (row.isNull("category_id")) null else row.optString("category_id"),
            version = row.optInt("version"), active = row.optBoolean("is_active"),
            allowedValues = buildList { for (i in 0 until choices.length()) add(choices.optString(i)) }
        )
    }

    override suspend fun saveAttributeValues(
        productId: String,
        values: Map<String, String>
    ): OwnProductPimSnapshot {
        require(productId.isNotBlank()) { "Product id is required" }
        val definitions = fetchPimSnapshot(productId).definitions.associateBy(OwnProductAttributeDefinition::id)
        val json = org.json.JSONObject()
        values.forEach { (key, raw) ->
            val definition = definitions[key] ?: throw IllegalArgumentException("Unknown attribute")
            val value = raw.trim()
            json.put(key, when {
                value.isEmpty() -> org.json.JSONObject.NULL
                definition.dataType == "boolean" -> value.toBooleanStrictOrNull()
                    ?: throw IllegalArgumentException("${definition.displayName}: true অথবা false দিন।")
                definition.dataType == "number" -> value.toBigDecimalOrNull()
                    ?: throw IllegalArgumentException("${definition.displayName}: বৈধ সংখ্যা দিন।")
                definition.dataType == "multi_choice" -> org.json.JSONArray(
                    value.split(",").map(String::trim).filter(String::isNotEmpty)
                )
                else -> value
            })
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = SAVE_OWN_PIM_VALUES_RPC_PATH,
            body = org.json.JSONObject().put("p_product_id", productId).put("p_values", json).toString()
        ))
        requireSuccess(response.statusCode)
        return fetchPimSnapshot(productId)
    }

    override suspend fun saveProductMedia(media: OwnProductMedia): OwnProductMedia {
        val value = OwnProductPimPolicy.normalizeMedia(media)
        val payload = org.json.JSONObject()
            .put("p_media_id", value.id.takeIf(String::isNotBlank) ?: org.json.JSONObject.NULL)
            .put("p_product_id", value.productId).put("p_media_type", value.mediaType)
            .put("p_source_url", value.sourceUrl).put("p_alt_text", value.altText)
            .put("p_source_name", value.sourceName).put("p_usage_rights", value.usageRights)
            .put("p_rights_reference", value.rightsReference ?: org.json.JSONObject.NULL)
            .put("p_rights_expires_at", value.rightsExpiresAt ?: org.json.JSONObject.NULL)
            .put("p_sort_order", value.sortOrder).put("p_is_active", value.active)
            .put("p_expected_version", value.version)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = SAVE_OWN_PRODUCT_MEDIA_RPC_PATH, body = payload.toString()
        ))
        requireSuccess(response.statusCode)
        return mediaToDomain(org.json.JSONObject(response.body))
    }

    override suspend fun transitionProductMediaRights(
        mediaId: String, expectedVersion: Int, action: String, reason: String
    ): OwnProductMedia {
        require(mediaId.isNotBlank() && expectedVersion > 0 && reason.trim().length in 4..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST",
            pathAndQuery = "/rest/v1/rpc/admin_transition_own_product_media_rights",
            body = org.json.JSONObject()
                .put("p_media_id", mediaId)
                .put("p_expected_version", expectedVersion)
                .put("p_action", action)
                .put("p_reason", reason.trim())
                .toString()
        ))
        requireSuccess(response.statusCode)
        return mediaToDomain(org.json.JSONObject(response.body))
    }

    override suspend fun uploadProductMediaAsset(
        productId: String,
        mediaId: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): OwnProductMediaAssetUploadResult {
        require(productId.isNotBlank() && mediaId.isNotBlank()) { "Product and media ids are required" }
        require(bytes.isNotEmpty() && bytes.size <= MAX_MEDIA_ASSET_BYTES) { "Media file must be 1 byte to 25 MB" }
        require(mimeType in ALLOWED_MEDIA_MIME_TYPES) { "Unsupported media MIME type" }
        val payload = org.json.JSONObject()
            .put("product_id", productId)
            .put("media_id", mediaId)
            .put("file_name", fileName.take(240))
            .put("mime_type", mimeType)
            .put("file_base64", imageEncoder.encode(bytes))
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = OWN_PRODUCT_MEDIA_UPLOAD_FUNCTION_PATH, body = payload.toString()
        ))
        if (response.statusCode !in 200..299) {
            val message = runCatching { org.json.JSONObject(response.body).optString("error") }
                .getOrNull().orEmpty().take(200)
            throw SupabaseHttpException(
                response.statusCode,
                message.ifBlank { "Private media upload failed (HTTP ${response.statusCode})" }
            )
        }
        val asset = org.json.JSONObject(response.body).optJSONObject("asset")
            ?: throw IllegalStateException("Media upload response did not include asset metadata")
        return OwnProductMediaAssetUploadResult(
            assetId = asset.optString("id"),
            productId = asset.optString("product_id"),
            mediaId = asset.optString("media_id"),
            storageObjectPath = asset.optString("storage_object_path"),
            fileName = asset.optString("file_name"),
            mimeType = asset.optString("mime_type"),
            byteSize = asset.optLong("byte_size"),
            sha256 = asset.optString("sha256"),
            scanStatus = asset.optString("scan_status", "pending_scan")
        )
    }

    override suspend fun fetchAttributeDefinitions(categoryId: String): List<OwnProductAttributeDefinition> {
        require(categoryId.isNotBlank()) { "Category id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_ATTRIBUTE_DEFINITIONS_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val choices = row.optJSONArray("allowed_values") ?: JSONArray()
                add(OwnProductAttributeDefinition(
                    id = row.optString("id"),
                    categoryId = if (row.isNull("category_id")) null else row.optString("category_id"),
                    key = row.optString("attribute_key"), displayName = row.optString("display_name"),
                    dataType = row.optString("data_type"),
                    allowedValues = buildList { for (j in 0 until choices.length()) add(choices.optString(j)) },
                    required = row.optBoolean("is_required"), active = row.optBoolean("is_active"),
                    sortOrder = row.optInt("sort_order"), version = row.optInt("version")
                ))
            }
        }
    }

    override suspend fun fetchAttributeTemplates(categoryId: String): List<OwnProductAttributeTemplate> {
        require(categoryId.isNotBlank()) { "Category id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_TEMPLATES_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val ids = row.optJSONArray("required_attribute_ids") ?: JSONArray()
                add(OwnProductAttributeTemplate(
                    id = row.optString("id"), categoryId = row.optString("category_id"),
                    name = row.optString("name"), description = row.optString("description"),
                    requiredAttributeIds = buildList { for (j in 0 until ids.length()) add(ids.optString(j)) },
                    version = row.optInt("version"), active = row.optBoolean("is_active")
                ))
            }
        }
    }

    override suspend fun previewTemplateImpact(
        categoryId: String,
        requiredAttributeIds: List<String>
    ): OwnProductPimTemplateImpact {
        require(categoryId.isNotBlank()) { "Category id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = PREVIEW_OWN_PIM_TEMPLATE_IMPACT_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId)
                .put("p_required_attribute_ids", JSONArray(requiredAttributeIds)).toString()
        ))
        requireSuccess(response.statusCode)
        val row = org.json.JSONObject(response.body)
        return OwnProductPimTemplateImpact(
            categoryId = row.optString("category_id"),
            activeProductCount = row.optInt("active_product_count"),
            incompleteProductCount = row.optInt("incomplete_product_count"),
            completeProductCount = row.optInt("complete_product_count")
        )
    }

    override suspend fun resolvePimImportIdentifiers(
        categoryId: String,
        rows: List<Map<String, String>>
    ): List<OwnProductPimImportIdentityMatch> {
        require(categoryId.isNotBlank() && rows.isNotEmpty() && rows.size <= 100) {
            "Identity resolution accepts 1–100 Own category rows"
        }
        val payloadRows = JSONArray().apply {
            rows.forEachIndexed { index, identifiers ->
                val values = org.json.JSONObject()
                identifiers.forEach { (type, value) ->
                    if (value.isNotBlank()) values.put(type, value.trim())
                }
                put(org.json.JSONObject()
                    .put("row_number", index + 1)
                    .put("identifiers", values))
            }
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = RESOLVE_OWN_PIM_IMPORT_IDENTIFIERS_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId)
                .put("p_rows", payloadRows).toString()
        ))
        requireSuccess(response.statusCode)
        val resultRows = org.json.JSONObject(response.body).optJSONArray("rows") ?: JSONArray()
        return buildList {
            for (index in 0 until resultRows.length()) {
                val row = resultRows.getJSONObject(index)
                val candidates = row.optJSONArray("candidate_product_ids") ?: JSONArray()
                add(OwnProductPimImportIdentityMatch(
                    rowNumber = row.optInt("row_number"),
                    status = row.optString("status"),
                    productId = if (row.isNull("product_id")) null else row.optString("product_id"),
                    productTitle = if (row.isNull("product_title")) null else row.optString("product_title"),
                    matchType = if (row.isNull("match_type")) null else row.optString("match_type"),
                    candidateProductIds = buildList {
                        for (candidateIndex in 0 until candidates.length()) add(candidates.optString(candidateIndex))
                    }
                ))
            }
        }
    }

    override suspend fun createPimImportJob(
        categoryId: String,
        fileName: String,
        rows: List<OwnProductPimImportCandidate>,
        mappingSnapshot: Map<String, String>,
        identityResolution: List<OwnProductPimImportIdentityMatch>
    ): OwnProductPimImportJob {
        val encoded = encodePimImportRows(categoryId, rows, maxRows = 1000)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = CREATE_OWN_PIM_IMPORT_JOB_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId)
                .put("p_file_name", fileName.take(240)).put("p_rows", encoded).toString()
        ))
        requireSuccess(response.statusCode)
        val jobId = org.json.JSONObject(response.body).optString("job_id")
        if (mappingSnapshot.isNotEmpty() && identityResolution.isNotEmpty()) {
            val mappingJson = org.json.JSONObject().apply {
                mappingSnapshot.forEach { (header, target) -> put(header, target) }
            }
            val evidenceJson = JSONArray().apply {
                identityResolution.forEach { match ->
                    put(org.json.JSONObject()
                        .put("row_number", match.rowNumber)
                        .put("status", match.status)
                        .put("product_id", match.productId ?: org.json.JSONObject.NULL)
                        .put("product_title", match.productTitle ?: org.json.JSONObject.NULL)
                        .put("match_type", match.matchType ?: org.json.JSONObject.NULL)
                        .put("candidate_product_ids", JSONArray(match.candidateProductIds)))
                }
            }
            val attached = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
                method = "POST", pathAndQuery = ATTACH_OWN_PIM_IMPORT_IDENTITY_SNAPSHOT_RPC_PATH,
                body = org.json.JSONObject().put("p_job_id", jobId)
                    .put("p_mapping_snapshot", mappingJson)
                    .put("p_identity_resolution", evidenceJson).toString()
            ))
            requireSuccess(attached.statusCode)
        }
        return fetchPimImportJobs(categoryId, 100).firstOrNull { it.id == jobId }
            ?: throw IllegalStateException("Created Own PIM import job could not be loaded")
    }

    override suspend fun applyPimImportJobBatch(
        jobId: String,
        categoryId: String,
        mode: String,
        batchSize: Int
    ): OwnProductPimImportJob {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = APPLY_OWN_PIM_IMPORT_JOB_BATCH_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId)
                .put("p_mode", mode).put("p_batch_size", batchSize).toString()
        ))
        requireSuccess(response.statusCode)
        return fetchPimImportJobs(categoryId, 100).firstOrNull { it.id == jobId }
            ?: throw IllegalStateException("Updated Own PIM import job could not be loaded")
    }

    override suspend fun searchOwnProductVariantIdentityCandidates(
        categoryId: String,
        query: String,
        limit: Int
    ): List<OwnProductVariantIdentityCandidate> {
        require(categoryId.isNotBlank() && query.trim().length in 2..80 && limit in 1..100)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = SEARCH_OWN_PRODUCT_VARIANT_IDENTITY_CANDIDATES_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId)
                .put("p_query", query.trim()).put("p_limit", limit).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                add(OwnProductVariantIdentityCandidate(
                    productId = row.optString("product_id"),
                    productTitle = row.optString("product_title"),
                    brand = row.optString("brand"),
                    variantId = row.optString("variant_id"),
                    sku = row.optString("sku"),
                    barcode = row.optString("barcode").takeIf { it.isNotBlank() && it != "null" },
                    matchType = row.optString("match_type"),
                    matchedValue = row.optString("matched_value")
                ))
            }
        }
    }

    override suspend fun fetchOwnProductVariantIdentityDiagnostics(
        categoryId: String
    ): OwnProductVariantIdentityDiagnostics {
        require(categoryId.isNotBlank()) { "Category is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = GET_OWN_PRODUCT_VARIANT_IDENTITY_CONFLICTS_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId).toString()
        ))
        requireSuccess(response.statusCode)
        val payload = org.json.JSONObject(response.body)
        fun conflicts(key: String, identifierKey: String): List<OwnProductVariantIdentityConflict> {
            val rows = payload.optJSONArray(key) ?: JSONArray()
            return buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.getJSONObject(index)
                    val productIds = row.optJSONArray("product_ids") ?: JSONArray()
                    add(OwnProductVariantIdentityConflict(
                        identifier = row.optString(identifierKey),
                        productIds = buildList { for (i in 0 until productIds.length()) add(productIds.optString(i)) },
                        variantCount = row.optInt("variant_count")
                    ))
                }
            }
        }
        return OwnProductVariantIdentityDiagnostics(
            skuConflicts = conflicts("sku_conflicts", "normalized_sku"),
            barcodeConflicts = conflicts("barcode_conflicts", "barcode")
        )
    }

    override suspend fun fetchOwnProductMergeHistory(
        categoryId: String,
        limit: Int
    ): List<OwnProductMergeHistoryEntry> {
        require(categoryId.isNotBlank() && limit in 1..100) { "Invalid merge history request" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PRODUCT_MERGE_HISTORY_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId).put("p_limit", limit).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                add(OwnProductMergeHistoryEntry(
                    mergeId = row.optLong("merge_id"),
                    sourceProductId = row.optString("source_product_id"),
                    sourceTitle = row.optString("source_title"),
                    targetProductId = row.optString("target_product_id"),
                    targetTitle = row.optString("target_title"),
                    reason = row.optString("reason"),
                    beforeStateJson = row.optJSONObject("before_state")?.toString() ?: "{}",
                    afterStateJson = row.optJSONObject("after_state")?.toString() ?: "{}",
                    actorId = if (row.isNull("actor_id")) null else row.optString("actor_id"),
                    occurredAt = row.optString("occurred_at")
                ))
            }
        }
    }

    override suspend fun fetchOwnProductDuplicateCandidates(
        categoryId: String,
        limit: Int
    ): List<OwnProductDuplicateCandidate> {
        require(categoryId.isNotBlank() && limit in 1..100) { "Invalid duplicate search request" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PRODUCT_DUPLICATE_CANDIDATES_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId).put("p_limit", limit).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                add(OwnProductDuplicateCandidate(
                    sourceProductId = row.optString("source_product_id"),
                    sourceTitle = row.optString("source_title"),
                    sourceBrand = row.optString("source_brand"),
                    targetProductId = row.optString("target_product_id"),
                    targetTitle = row.optString("target_title"),
                    targetBrand = row.optString("target_brand"),
                    matchType = row.optString("match_type")
                ))
            }
        }
    }

    override suspend fun previewOwnProductMerge(
        sourceProductId: String,
        targetProductId: String
    ): OwnProductMergePreview {
        require(sourceProductId.isNotBlank() && targetProductId.isNotBlank()) { "Source and target products are required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = PREVIEW_OWN_PRODUCT_MERGE_RPC_PATH,
            body = org.json.JSONObject().put("p_source_product_id", sourceProductId)
                .put("p_target_product_id", targetProductId).toString()
        ))
        requireSuccess(response.statusCode)
        val row = org.json.JSONObject(response.body)
        val counts = row.optJSONObject("dependency_counts") ?: org.json.JSONObject()
        val blockers = row.optJSONArray("blockers") ?: JSONArray()
        return OwnProductMergePreview(
            sourceProductId = row.optString("source_product_id"),
            sourceTitle = row.optString("source_title"),
            targetProductId = row.optString("target_product_id"),
            targetTitle = row.optString("target_title"),
            categoryId = if (row.isNull("category_id")) null else row.optString("category_id"),
            dependencyCounts = buildMap {
                val keys = counts.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    put(key, counts.optInt(key))
                }
            },
            blockers = buildList { for (index in 0 until blockers.length()) add(blockers.optString(index)) },
            canMerge = row.optBoolean("can_merge")
        )
    }

    override suspend fun mergeOwnProducts(
        sourceProductId: String,
        targetProductId: String,
        reason: String
    ): OwnProductMergeResult {
        require(sourceProductId.isNotBlank() && targetProductId.isNotBlank() && reason.trim().length in 3..500) {
            "Source, target and a merge reason are required"
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = MERGE_OWN_PRODUCTS_RPC_PATH,
            body = org.json.JSONObject().put("p_source_product_id", sourceProductId)
                .put("p_target_product_id", targetProductId).put("p_reason", reason.trim()).toString()
        ))
        requireSuccess(response.statusCode)
        val row = org.json.JSONObject(response.body)
        return OwnProductMergeResult(
            sourceProductId = row.optString("source_product_id"),
            targetProductId = row.optString("target_product_id"),
            status = row.optString("status")
        )
    }

    override suspend fun previewPimImportCompensation(
        jobId: String
    ): List<OwnProductPimImportCompensationRow> {
        require(jobId.isNotBlank()) { "Import job id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = PREVIEW_OWN_PIM_IMPORT_COMPENSATION_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = org.json.JSONObject(response.body).optJSONArray("rows") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                val conflicts = row.optJSONArray("conflicts") ?: JSONArray()
                add(OwnProductPimImportCompensationRow(
                    rowNumber = row.optInt("row_number"),
                    productId = row.optString("product_id"),
                    status = row.optString("compensation_status"),
                    canCompensate = row.optBoolean("can_compensate"),
                    attributeCount = row.optInt("attribute_count"),
                    conflicts = buildList { for (i in 0 until conflicts.length()) add(conflicts.optString(i)) },
                    compensatedAt = if (row.isNull("compensated_at")) null else row.optString("compensated_at"),
                    beforeValuesJson = row.optJSONObject("before_values")?.toString() ?: "{}",
                    afterValuesJson = row.optJSONObject("after_values")?.toString() ?: "{}"
                ))
            }
        }
    }

    override suspend fun compensatePimImportJobRows(
        jobId: String,
        rowNumbers: List<Int>
    ): OwnProductPimImportCompensationResult {
        require(jobId.isNotBlank() && rowNumbers.isNotEmpty() && rowNumbers.all { it > 0 }) {
            "Select one or more eligible import rows"
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = COMPENSATE_OWN_PIM_IMPORT_JOB_ROWS_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId)
                .put("p_row_numbers", JSONArray(rowNumbers.distinct())).toString()
        ))
        requireSuccess(response.statusCode)
        val payload = org.json.JSONObject(response.body)
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        return OwnProductPimImportCompensationResult(
            compensatedCount = payload.optInt("compensated_count"),
            conflictCount = payload.optInt("conflict_count"),
            rows = buildList {
                for (index in 0 until rows.length()) {
                    val row = rows.getJSONObject(index)
                    val conflicts = row.optJSONArray("conflicts") ?: JSONArray()
                    add(OwnProductPimImportCompensationRow(
                        rowNumber = row.optInt("row_number"),
                        productId = row.optString("product_id"),
                        status = row.optString("status"),
                        canCompensate = row.optString("status") == "compensated",
                        attributeCount = 0,
                        conflicts = buildList { for (i in 0 until conflicts.length()) add(conflicts.optString(i)) }
                    ))
                }
            }
        )
    }

    override suspend fun archivePimImportJob(jobId: String, reason: String) {
        require(jobId.isNotBlank() && reason.trim().length in 3..300) {
            "Import job and archive reason are required"
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = ARCHIVE_OWN_PIM_IMPORT_JOB_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId)
                .put("p_reason", reason.trim()).toString()
        ))
        requireSuccess(response.statusCode)
    }

    override suspend fun restorePimImportJob(jobId: String) {
        require(jobId.isNotBlank()) { "Import job id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = RESTORE_OWN_PIM_IMPORT_JOB_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId).toString()
        ))
        requireSuccess(response.statusCode)
    }

    override suspend fun correctPimImportJobRow(jobId: String, rowNumber: Int, productId: String) {
        require(jobId.isNotBlank() && rowNumber > 0 && productId.isNotBlank()) {
            "Import job, row number and product ID are required"
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = CORRECT_OWN_PIM_IMPORT_JOB_ROW_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId)
                .put("p_row_number", rowNumber).put("p_product_id", productId).toString()
        ))
        requireSuccess(response.statusCode)
    }

    override suspend fun cancelPimImportJob(jobId: String) {
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = CANCEL_OWN_PIM_IMPORT_JOB_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId).toString()
        ))
        requireSuccess(response.statusCode)
    }

    override suspend fun fetchPimImportJobRows(jobId: String): List<OwnProductPimImportJobRow> {
        require(jobId.isNotBlank()) { "Import job id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_IMPORT_JOB_ROWS_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val errors = row.optJSONArray("errors") ?: JSONArray()
                add(OwnProductPimImportJobRow(
                    rowNumber = row.optInt("row_number"),
                    productId = if (row.isNull("product_id")) null else row.optString("product_id"),
                    status = row.optString("status"),
                    errors = buildList { for (j in 0 until errors.length()) add(errors.optString(j)) },
                    identityStatus = if (row.isNull("identity_status")) null else row.optString("identity_status"),
                    identityMatchType = if (row.isNull("identity_match_type")) null else row.optString("identity_match_type"),
                    identityCandidateProductIds = buildList {
                        val candidates = row.optJSONArray("identity_candidate_product_ids") ?: JSONArray()
                        for (j in 0 until candidates.length()) add(candidates.optString(j))
                    },
                    compensationStatus = row.optString("compensation_status", "not_applicable"),
                    compensatedAt = if (row.isNull("compensated_at")) null else row.optString("compensated_at")
                ))
            }
        }
    }

    override suspend fun fetchPimImportJobEvents(jobId: String): List<OwnProductPimImportJobEvent> {
        require(jobId.isNotBlank()) { "Import job id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_IMPORT_JOB_EVENTS_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                add(OwnProductPimImportJobEvent(
                    id = row.optLong("id"),
                    eventType = row.optString("event_type"),
                    detailsJson = row.optJSONObject("details")?.toString() ?: "{}",
                    actorId = if (row.isNull("actor_id")) null else row.optString("actor_id"),
                    occurredAt = row.optString("occurred_at")
                ))
            }
        }
    }

    override suspend fun fetchPimImportJobs(categoryId: String, limit: Int): List<OwnProductPimImportJob> {
        require(categoryId.isNotBlank() && limit in 1..100) { "Invalid Own PIM import history request" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_IMPORT_JOBS_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId).put("p_limit", limit).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (i in 0 until rows.length()) add(importJobFromJson(rows.getJSONObject(i)))
        }
    }

    private fun importJobFromJson(row: org.json.JSONObject) = OwnProductPimImportJob(
        id = row.optString("id"), categoryId = row.optString("category_id"),
        fileName = row.optString("file_name"), status = row.optString("status"),
        totalRows = row.optInt("total_rows"), validRows = row.optInt("valid_rows"),
        invalidRows = row.optInt("invalid_rows"), nextOffset = row.optInt("next_offset"),
        savedCount = row.optInt("saved_count"), failedCount = row.optInt("failed_count"),
        lastError = if (row.isNull("last_error")) null else row.optString("last_error"),
        createdAt = row.optString("created_at"),
        completedAt = if (row.isNull("completed_at")) null else row.optString("completed_at"),
        archivedAt = if (row.isNull("archived_at")) null else row.optString("archived_at"),
        archiveReason = if (row.isNull("archive_reason")) null else row.optString("archive_reason"),
        mappingSnapshot = buildMap {
            val mapping = row.optJSONObject("mapping_snapshot") ?: org.json.JSONObject()
            val keys = mapping.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, mapping.optString(key))
            }
        },
        identityMatches = buildList {
            val evidence = row.optJSONArray("identity_resolution") ?: JSONArray()
            for (i in 0 until evidence.length()) {
                val item = evidence.getJSONObject(i)
                val candidates = item.optJSONArray("candidate_product_ids") ?: JSONArray()
                add(OwnProductPimImportIdentityMatch(
                    rowNumber = item.optInt("row_number"),
                    status = item.optString("status"),
                    productId = if (item.isNull("product_id")) null else item.optString("product_id"),
                    productTitle = if (item.isNull("product_title")) null else item.optString("product_title"),
                    matchType = if (item.isNull("match_type")) null else item.optString("match_type"),
                    candidateProductIds = buildList {
                        for (j in 0 until candidates.length()) add(candidates.optString(j))
                    }
                ))
            }
        }
    )

    override suspend fun previewPimImport(
        categoryId: String,
        rows: List<OwnProductPimImportCandidate>
    ): OwnProductPimImportPreview {
        val encoded = encodePimImportRows(categoryId, rows)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = PREVIEW_OWN_PIM_IMPORT_RPC_PATH,
            body = org.json.JSONObject().put("p_rows", encoded).toString()
        ))
        requireSuccess(response.statusCode)
        val payload = org.json.JSONObject(response.body)
        val resultRows = payload.optJSONArray("rows") ?: JSONArray()
        return OwnProductPimImportPreview(
            totalRows = payload.optInt("total_rows"),
            validRows = payload.optInt("valid_rows"),
            invalidRows = payload.optInt("invalid_rows"),
            rows = buildList {
                for (i in 0 until resultRows.length()) {
                    val row = resultRows.getJSONObject(i)
                    val errors = row.optJSONArray("errors") ?: JSONArray()
                    add(OwnProductPimImportPreviewRow(
                        rowNumber = row.optInt("row_number"),
                        productId = if (row.isNull("product_id")) null else row.optString("product_id"),
                        valid = row.optBoolean("valid"),
                        errors = buildList { for (j in 0 until errors.length()) add(errors.optString(j)) }
                    ))
                }
            }
        )
    }

    override suspend fun applyPimImport(
        categoryId: String,
        rows: List<OwnProductPimImportCandidate>,
        mode: String
    ): OwnProductPimImportApplyResult {
        require(mode in setOf("atomic", "partial")) { "Import mode must be atomic or partial" }
        val encoded = encodePimImportRows(categoryId, rows)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = APPLY_OWN_PIM_IMPORT_RPC_PATH,
            body = org.json.JSONObject().put("p_rows", encoded).put("p_mode", mode).toString()
        ))
        requireSuccess(response.statusCode)
        val payload = org.json.JSONObject(response.body)
        val resultRows = payload.optJSONArray("rows") ?: JSONArray()
        return OwnProductPimImportApplyResult(
            mode = payload.optString("mode"), savedCount = payload.optInt("saved_count"),
            failedCount = payload.optInt("failed_count"),
            rows = buildList {
                for (i in 0 until resultRows.length()) {
                    val row = resultRows.getJSONObject(i)
                    add(OwnProductPimImportApplyRow(
                        rowNumber = row.optInt("row_number"),
                        productId = if (row.isNull("product_id")) null else row.optString("product_id"),
                        status = row.optString("status"),
                        message = if (row.isNull("message")) null else row.optString("message")
                    ))
                }
            }
        )
    }

    private suspend fun encodePimImportRows(
        categoryId: String,
        rows: List<OwnProductPimImportCandidate>,
        maxRows: Int = 100
    ): JSONArray {
        require(categoryId.isNotBlank() && rows.isNotEmpty() && rows.size <= maxRows) {
            "CSV import accepts 1–$maxRows rows for an Own category"
        }
        val definitions = fetchAttributeDefinitions(categoryId).associateBy(OwnProductAttributeDefinition::key)
        return JSONArray().apply {
            rows.forEach { candidate ->
                val values = org.json.JSONObject()
                candidate.values.forEach { (key, raw) ->
                    val definition = definitions[key]
                        ?: throw IllegalArgumentException("Unknown attribute column: $key")
                    val value = raw.trim()
                    if (value.isNotEmpty()) {
                        val typed: Any = when (definition.dataType) {
                            "boolean" -> value.toBooleanStrictOrNull() ?: value
                            "number" -> value.toBigDecimalOrNull() ?: value
                            "multi_choice" -> JSONArray(value.split(",").map(String::trim).filter(String::isNotEmpty))
                            else -> value
                        }
                        values.put(definition.id, typed)
                    }
                }
                put(org.json.JSONObject().put("product_id", candidate.productId).put("values", values))
            }
        }
    }

    override suspend fun fetchPimRecomputeJobs(
        categoryId: String,
        status: String?,
        limit: Int,
        offset: Int
    ): List<OwnProductPimRecomputeJob> {
        require(categoryId.isNotBlank() && limit in 1..100 && offset >= 0) { "Invalid queue request" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_RECOMPUTE_JOBS_RPC_PATH,
            body = org.json.JSONObject().put("p_category_id", categoryId)
                .put("p_status", status ?: org.json.JSONObject.NULL)
                .put("p_limit", limit).put("p_offset", offset).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                add(OwnProductPimRecomputeJob(
                    id = row.optLong("job_id"), productId = row.optString("product_id"),
                    productTitle = row.optString("product_title"), reason = row.optString("reason"),
                    status = row.optString("status"), attempts = row.optInt("attempts"),
                    lastError = if (row.isNull("last_error")) null else row.optString("last_error"),
                    requestedAt = row.optString("requested_at"),
                    completedAt = if (row.isNull("completed_at")) null else row.optString("completed_at")
                ))
            }
        }
    }

    override suspend fun retryPimRecomputeJob(jobId: Long) {
        require(jobId > 0) { "Queue job id is invalid" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = RETRY_OWN_PIM_RECOMPUTE_JOB_RPC_PATH,
            body = org.json.JSONObject().put("p_job_id", jobId).toString()
        ))
        requireSuccess(response.statusCode)
    }

    override suspend fun bulkFillMissingAttribute(
        categoryId: String,
        attributeId: String,
        productIds: List<String>,
        value: String
    ): OwnProductPimBulkResult {
        require(categoryId.isNotBlank() && attributeId.isNotBlank()) { "Category and attribute are required" }
        require(productIds.isNotEmpty() && productIds.size <= 100) { "Select 1–100 Own products" }
        val definition = fetchAttributeDefinitions(categoryId).firstOrNull { it.id == attributeId }
            ?: throw IllegalArgumentException("Attribute is not available for this category")
        val raw = value.trim()
        require(raw.isNotEmpty()) { "Bulk value is required" }
        val typedValue: Any = when (definition.dataType) {
            "boolean" -> raw.toBooleanStrictOrNull()
                ?: throw IllegalArgumentException("true অথবা false দিন।")
            "number" -> raw.toBigDecimalOrNull()
                ?: throw IllegalArgumentException("বৈধ সংখ্যা দিন।")
            "multi_choice" -> JSONArray(raw.split(",").map(String::trim).filter(String::isNotEmpty))
            else -> raw
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = BULK_FILL_OWN_PIM_ATTRIBUTE_RPC_PATH,
            body = org.json.JSONObject()
                .put("p_category_id", categoryId)
                .put("p_attribute_id", attributeId)
                .put("p_product_ids", JSONArray(productIds.distinct()))
                .put("p_value", typedValue).toString()
        ))
        requireSuccess(response.statusCode)
        val payload = org.json.JSONObject(response.body)
        val rows = payload.optJSONArray("results") ?: JSONArray()
        return OwnProductPimBulkResult(
            savedCount = payload.optInt("saved_count"),
            conflictCount = payload.optInt("conflict_count"),
            failedCount = payload.optInt("failed_count"),
            rows = buildList {
                for (i in 0 until rows.length()) {
                    val row = rows.getJSONObject(i)
                    add(OwnProductPimBulkRowResult(
                        productId = row.optString("product_id"),
                        status = row.optString("status"),
                        message = if (row.isNull("message")) null else row.optString("message")
                    ))
                }
            }
        )
    }

    override suspend fun fetchIncompleteProducts(
        categoryId: String,
        search: String,
        limit: Int,
        offset: Int
    ): List<OwnProductPimIncompleteProduct> {
        require(categoryId.isNotBlank() && limit in 1..100 && offset >= 0) {
            "Invalid Own PIM incomplete queue request"
        }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = LIST_OWN_PIM_INCOMPLETE_PRODUCTS_RPC_PATH,
            body = org.json.JSONObject()
                .put("p_category_id", categoryId)
                .put("p_search", search.trim().ifBlank { org.json.JSONObject.NULL })
                .put("p_limit", limit).put("p_offset", offset).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (i in 0 until rows.length()) {
                val row = rows.getJSONObject(i)
                val missing = row.optJSONArray("missing_attribute_ids") ?: JSONArray()
                add(OwnProductPimIncompleteProduct(
                    productId = row.optString("product_id"), title = row.optString("product_title"),
                    requiredCount = row.optInt("required_count"), completedCount = row.optInt("completed_count"),
                    missingAttributeIds = buildList { for (j in 0 until missing.length()) add(missing.optString(j)) },
                    completenessPercent = row.optDouble("completeness_percent").toInt()
                ))
            }
        }
    }

    override suspend fun saveAttributeTemplate(
        template: OwnProductAttributeTemplate
    ): OwnProductAttributeTemplate {
        require(template.categoryId.isNotBlank() && template.name.isNotBlank()) {
            "Category and template name are required"
        }
        require(template.requiredAttributeIds.distinct().size == template.requiredAttributeIds.size) {
            "Duplicate attribute ids are not allowed"
        }
        val payload = org.json.JSONObject()
            .put("p_template_id", template.id.takeIf(String::isNotBlank) ?: org.json.JSONObject.NULL)
            .put("p_category_id", template.categoryId)
            .put("p_name", template.name.trim())
            .put("p_description", template.description.trim())
            .put("p_required_attribute_ids", JSONArray(template.requiredAttributeIds))
            .put("p_is_active", template.active)
            .put("p_expected_version", template.version)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = SAVE_OWN_PIM_TEMPLATE_RPC_PATH, body = payload.toString()
        ))
        requireSuccess(response.statusCode)
        val row = org.json.JSONObject(response.body)
        val requiredIds = row.optJSONArray("required_attribute_ids") ?: JSONArray()
        return template.copy(
            id = row.optString("id"), categoryId = row.optString("category_id"),
            name = row.optString("name"), description = row.optString("description"),
            requiredAttributeIds = buildList { for (i in 0 until requiredIds.length()) add(requiredIds.optString(i)) },
            version = row.optInt("version"), active = row.optBoolean("is_active")
        )
    }

    override suspend fun createProductMediaSignedAccess(assetId: String): OwnProductMediaSignedAccess {
        require(assetId.isNotBlank()) { "Asset id is required" }
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = OWN_PRODUCT_MEDIA_SIGNED_URL_FUNCTION_PATH,
            body = org.json.JSONObject().put("asset_id", assetId).toString()
        ))
        if (response.statusCode !in 200..299) {
            val message = runCatching { org.json.JSONObject(response.body).optString("error") }
                .getOrNull().orEmpty().take(200)
            throw SupabaseHttpException(response.statusCode, message.ifBlank { "Media access denied" })
        }
        val payload = org.json.JSONObject(response.body)
        val url = payload.optString("signed_url")
        val uri = runCatching { URI(url) }.getOrNull()
        require(uri != null && uri.scheme.equals("https", true) && !uri.host.isNullOrBlank()) {
            "Signed media URL is invalid"
        }
        return OwnProductMediaSignedAccess(
            assetId = payload.optString("asset_id"),
            signedUrl = url,
            expiresInSeconds = payload.optInt("expires_in_seconds", 60),
            mimeType = payload.optString("mime_type"),
            fileName = payload.optString("file_name")
        )
    }

    private fun mediaToDomain(row: org.json.JSONObject) = OwnProductMedia(
        id = row.optString("id"), productId = row.optString("product_id"),
        mediaType = row.optString("media_type"), sourceUrl = row.optString("source_url"),
        altText = row.optString("alt_text"), sourceName = row.optString("source_name"),
        usageRights = row.optString("usage_rights"), rightsReference = if (row.isNull("rights_reference")) null else row.optString("rights_reference"),
        rightsExpiresAt = if (row.isNull("rights_expires_at")) null else row.optString("rights_expires_at"),
        sortOrder = row.optInt("sort_order"), active = row.optBoolean("is_active"),
        version = row.optInt("version"),
        rightsReviewStatus = row.optString("rights_review_status", "draft"),
        rightsReviewVersion = row.optInt("rights_review_version", 1),
        rightsSubmittedBy = row.optString("rights_submitted_by").takeIf(String::isNotBlank),
        rightsSubmittedAt = row.optString("rights_submitted_at").takeIf(String::isNotBlank),
        rightsReviewedBy = row.optString("rights_reviewed_by").takeIf(String::isNotBlank),
        rightsReviewedAt = row.optString("rights_reviewed_at").takeIf(String::isNotBlank),
        rightsReviewReason = row.optString("rights_review_reason")
    )

    override suspend fun uploadProductImage(jpegBytes: ByteArray): OwnProductImageUploadResult {
        require(jpegBytes.isNotEmpty() && jpegBytes.size <= MAX_JPEG_BYTES) {
            "ছবির আকার ৫ MB-এর মধ্যে হতে হবে।"
        }
        require(
            jpegBytes.size >= 3 &&
                jpegBytes[0] == 0xff.toByte() &&
                jpegBytes[1] == 0xd8.toByte() &&
                jpegBytes[2] == 0xff.toByte()
        ) { "শুধু বৈধ JPEG ছবি আপলোড করা যাবে।" }

        val requestBody = org.json.JSONObject()
            .put("image_base64", imageEncoder.encode(jpegBytes))
            .put("content_type", "image/jpeg")
            .toString()
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = IMAGE_UPLOAD_FUNCTION_PATH,
                body = requestBody
            )
        )
        if (response.statusCode !in 200..299) {
            val message = runCatching {
                org.json.JSONObject(response.body).optString("error")
            }.getOrNull().orEmpty().take(200)
            throw SupabaseHttpException(
                response.statusCode,
                message.ifBlank { "পণ্যের ছবি আপলোড করা যায়নি (HTTP ${response.statusCode})" }
            )
        }

        val payload = org.json.JSONObject(response.body)
        val webpUrl = requirePublicProductImageUrl(payload.optString("public_url"), ".webp")
        val avifUrl = requirePublicProductImageUrl(payload.optString("avif_url"), ".avif")
        val originalUrl = requirePublicProductImageUrl(payload.optString("original_url"), ".jpg")
        val webpPath = requireImagePath(payload.optString("path"), ".webp")
        val avifPath = requireImagePath(payload.optString("avif_path"), ".avif")
        val originalPath = requireImagePath(payload.optString("original_path"), ".jpg")
        return OwnProductImageUploadResult(
            webpUrl = webpUrl,
            avifUrl = avifUrl,
            originalUrl = originalUrl,
            webpPath = webpPath,
            avifPath = avifPath,
            originalPath = originalPath
        )
    }

    private fun requirePublicProductImageUrl(value: String, suffix: String): String {
        val uri = runCatching { URI(value) }.getOrNull()
        require(
            uri != null &&
                uri.scheme.equals("https", ignoreCase = true) &&
                !uri.host.isNullOrBlank() &&
                uri.path.orEmpty().contains("/storage/v1/object/public/product-images/") &&
                uri.path.orEmpty().endsWith(suffix)
        ) { "Image upload returned an invalid public storage URL" }
        return value
    }

    private fun requireImagePath(value: String, suffix: String): String {
        require(
            value.startsWith("admin/") &&
                value.contains("/") &&
                value.endsWith(suffix) &&
                !value.contains("..")
        ) { "Image upload returned an invalid storage path" }
        return value
    }

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private companion object {
        const val OWN_PRODUCTS_RPC_PATH = "/rest/v1/rpc/admin_get_own_products"
        const val SAVE_OWN_PRODUCT_RPC_PATH = "/rest/v1/rpc/admin_save_own_product"
        const val SET_OWN_PRODUCT_ACTIVE_RPC_PATH = "/rest/v1/rpc/admin_set_own_product_active"
        const val LIST_OWN_PRODUCT_VARIANTS_RPC_PATH = "/rest/v1/rpc/admin_list_own_product_variants"
        const val SAVE_OWN_PRODUCT_VARIANT_RPC_PATH = "/rest/v1/rpc/admin_save_own_product_variant"
        const val LIST_OWN_PRODUCT_VARIANT_HISTORY_RPC_PATH = "/rest/v1/rpc/admin_list_own_product_variant_history"
        const val LIST_OWN_PIM_ATTRIBUTES_RPC_PATH = "/rest/v1/rpc/admin_list_own_pim_attributes"
        const val SAVE_OWN_PIM_ATTRIBUTE_RPC_PATH = "/rest/v1/rpc/admin_save_own_pim_attribute"
        const val SAVE_OWN_PIM_VALUES_RPC_PATH = "/rest/v1/rpc/admin_save_own_pim_values"
        const val LIST_OWN_PRODUCT_MEDIA_RPC_PATH = "/rest/v1/rpc/admin_list_own_product_media"
        const val LIST_OWN_PRODUCT_MEDIA_ASSETS_RPC_PATH = "/rest/v1/rpc/admin_list_own_product_media_assets"
        const val LIST_OWN_PRODUCT_MEDIA_SCAN_EVENTS_RPC_PATH = "/rest/v1/rpc/admin_list_own_product_media_scan_events"
        const val GET_OWN_PIM_OVERVIEW_RPC_PATH = "/rest/v1/rpc/admin_get_own_product_pim_overview"
        const val LIST_OWN_PIM_COMPLETENESS_HISTORY_RPC_PATH = "/rest/v1/rpc/admin_list_own_product_pim_completeness_history"
        const val SAVE_OWN_PIM_TEMPLATE_RPC_PATH = "/rest/v1/rpc/admin_upsert_own_product_attribute_template_v2"
        const val LIST_OWN_PIM_ATTRIBUTE_DEFINITIONS_RPC_PATH = "/rest/v1/rpc/admin_list_own_pim_attribute_definitions"
        const val LIST_OWN_PIM_TEMPLATES_RPC_PATH = "/rest/v1/rpc/admin_list_own_pim_attribute_templates"
        const val PREVIEW_OWN_PIM_TEMPLATE_IMPACT_RPC_PATH = "/rest/v1/rpc/admin_preview_own_pim_template_impact"
        const val LIST_OWN_PIM_INCOMPLETE_PRODUCTS_RPC_PATH = "/rest/v1/rpc/admin_list_own_pim_incomplete_products"
        const val BULK_FILL_OWN_PIM_ATTRIBUTE_RPC_PATH = "/rest/v1/rpc/admin_bulk_fill_own_pim_attribute"
        const val RESOLVE_OWN_PIM_IMPORT_IDENTIFIERS_RPC_PATH = "/rest/v1/rpc/admin_resolve_own_pim_import_identifiers"
        const val CREATE_OWN_PIM_IMPORT_JOB_RPC_PATH = "/rest/v1/rpc/admin_create_own_pim_import_job"
        const val ATTACH_OWN_PIM_IMPORT_IDENTITY_SNAPSHOT_RPC_PATH = "/rest/v1/rpc/admin_attach_own_pim_import_identity_snapshot"
        const val CORRECT_OWN_PIM_IMPORT_JOB_ROW_RPC_PATH = "/rest/v1/rpc/admin_correct_own_pim_import_job_row"
        const val APPLY_OWN_PIM_IMPORT_JOB_BATCH_RPC_PATH = "/rest/v1/rpc/admin_apply_own_pim_import_job_batch"
        const val CANCEL_OWN_PIM_IMPORT_JOB_RPC_PATH = "/rest/v1/rpc/admin_cancel_own_pim_import_job"
        const val LIST_OWN_PIM_IMPORT_JOBS_RPC_PATH = "/rest/v1/rpc/admin_list_own_pim_import_jobs"
        const val LIST_OWN_PIM_IMPORT_JOB_ROWS_RPC_PATH = "/rest/v1/rpc/admin_list_own_pim_import_job_rows"
        const val LIST_OWN_PIM_IMPORT_JOB_EVENTS_RPC_PATH = "/rest/v1/rpc/admin_list_own_pim_import_job_events"
        const val ARCHIVE_OWN_PIM_IMPORT_JOB_RPC_PATH = "/rest/v1/rpc/admin_archive_own_pim_import_job"
        const val RESTORE_OWN_PIM_IMPORT_JOB_RPC_PATH = "/rest/v1/rpc/admin_restore_own_pim_import_job"
        const val PREVIEW_OWN_PIM_IMPORT_COMPENSATION_RPC_PATH = "/rest/v1/rpc/admin_preview_own_pim_import_compensation"
        const val COMPENSATE_OWN_PIM_IMPORT_JOB_ROWS_RPC_PATH = "/rest/v1/rpc/admin_compensate_own_pim_import_job_rows"
        const val LIST_OWN_PRODUCT_DUPLICATE_CANDIDATES_RPC_PATH = "/rest/v1/rpc/admin_list_own_product_duplicate_candidates"
        const val PREVIEW_OWN_PRODUCT_MERGE_RPC_PATH = "/rest/v1/rpc/admin_preview_own_product_merge"
        const val MERGE_OWN_PRODUCTS_RPC_PATH = "/rest/v1/rpc/admin_merge_own_products"
        const val GET_OWN_PRODUCT_VARIANT_IDENTITY_CONFLICTS_RPC_PATH = "/rest/v1/rpc/admin_get_own_product_variant_identity_conflicts"
        const val SEARCH_OWN_PRODUCT_VARIANT_IDENTITY_CANDIDATES_RPC_PATH = "/rest/v1/rpc/admin_search_own_product_variant_identity_candidates"
        const val LIST_OWN_PRODUCT_MERGE_HISTORY_RPC_PATH = "/rest/v1/rpc/admin_list_own_product_merge_history"
        const val PREVIEW_OWN_PIM_IMPORT_RPC_PATH = "/rest/v1/rpc/admin_preview_own_pim_import"
        const val APPLY_OWN_PIM_IMPORT_RPC_PATH = "/rest/v1/rpc/admin_apply_own_pim_import"
        const val LIST_OWN_PIM_RECOMPUTE_JOBS_RPC_PATH = "/rest/v1/rpc/admin_list_own_pim_recompute_jobs"
        const val RETRY_OWN_PIM_RECOMPUTE_JOB_RPC_PATH = "/rest/v1/rpc/admin_retry_own_pim_recompute_job"
        const val SAVE_OWN_PRODUCT_MEDIA_RPC_PATH = "/rest/v1/rpc/admin_save_own_product_media"
        const val OWN_PRODUCT_MEDIA_UPLOAD_FUNCTION_PATH = "/functions/v1/own-product-media-upload"
        const val OWN_PRODUCT_MEDIA_SIGNED_URL_FUNCTION_PATH = "/functions/v1/own-product-media-signed-url"
        const val MAX_MEDIA_ASSET_BYTES = 25 * 1024 * 1024
        val ALLOWED_MEDIA_MIME_TYPES = setOf("image/jpeg", "image/png", "image/webp", "video/mp4", "application/pdf")
        const val CATEGORY_PATH = "/rest/v1/categories"
        const val PAGE_SIZE = 500
        const val MAX_JPEG_BYTES = 5 * 1024 * 1024
        const val IMAGE_UPLOAD_FUNCTION_PATH = "/functions/v1/admin-image-upload"
    }
}
