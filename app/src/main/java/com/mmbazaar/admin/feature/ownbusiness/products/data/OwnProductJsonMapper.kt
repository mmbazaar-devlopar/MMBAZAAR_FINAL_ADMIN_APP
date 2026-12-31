package com.mmbazaar.admin.feature.ownbusiness.products.data

import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariant
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariantHistoryEntry
import org.json.JSONObject
import java.math.BigDecimal

/** Maps only Own catalogue fields. Stock and purchase cost are never projected. */
internal object OwnProductJsonMapper {
    fun toDomain(row: JSONObject): OwnProduct {
        val active = if (row.isNull("is_active")) false else row.getBoolean("is_active")
        return OwnProduct(
            id = row.getString("id"),
            title = row.getString("title"),
            sellingPrice = BigDecimal(row.get("price").toString()),
            previousPrice = if (row.isNull("old_price")) null
                else BigDecimal(row.get("old_price").toString()),
            brand = row.optString("brand"),
            description = row.optString("description"),
            categoryId = optionalString(row, "category_id"),
            imageUrl = optionalString(row, "image_url"),
            isActive = active
        )
    }

    fun variantToDomain(row: JSONObject): OwnProductVariant {
        val options = row.optJSONObject("option_values") ?: JSONObject()
        val optionValues = buildMap {
            val keys = options.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                put(key, options.optString(key))
            }
        }
        return OwnProductVariant(
            id = row.optString("id"),
            productId = row.getString("product_id"),
            sku = row.getString("sku"),
            barcode = optionalString(row, "barcode"),
            optionValues = optionValues,
            unit = row.optString("unit", "piece"),
            priceOverride = optionalDecimal(row, "price_override"),
            weightGrams = optionalDecimal(row, "weight_grams"),
            lengthCm = optionalDecimal(row, "length_cm"),
            widthCm = optionalDecimal(row, "width_cm"),
            heightCm = optionalDecimal(row, "height_cm"),
            isActive = row.optBoolean("is_active", false),
            version = row.optInt("version", 0)
        )
    }

    fun variantHistoryToDomain(row: JSONObject): OwnProductVariantHistoryEntry =
        OwnProductVariantHistoryEntry(
            variantId = row.getString("variant_id"),
            productId = row.getString("product_id"),
            version = row.getInt("version"),
            eventType = row.getString("event_type"),
            beforeState = if (row.isNull("before_state")) null else stateMap(row.getJSONObject("before_state")),
            afterState = stateMap(row.getJSONObject("after_state")),
            actorId = optionalString(row, "actor_id"),
            occurredAt = row.optString("occurred_at")
        )

    private fun stateMap(value: JSONObject): Map<String, String> = buildMap {
        val keys = value.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (!value.isNull(key)) {
                val raw = value.get(key)
                put(key, if (raw is JSONObject || raw is org.json.JSONArray) raw.toString() else raw.toString())
            }
        }
    }

    fun toVariantSaveRpcPayload(variant: OwnProductVariant): JSONObject =
        JSONObject()
            .put("p_variant_id", variant.id.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_product_id", variant.productId)
            .put("p_sku", variant.sku)
            .put("p_barcode", variant.barcode ?: JSONObject.NULL)
            .put("p_option_values", JSONObject().apply {
                variant.optionValues.forEach { (key, value) -> put(key, value) }
            })
            .put("p_unit", variant.unit)
            .put("p_price_override", variant.priceOverride ?: JSONObject.NULL)
            .put("p_weight_grams", variant.weightGrams ?: JSONObject.NULL)
            .put("p_length_cm", variant.lengthCm ?: JSONObject.NULL)
            .put("p_width_cm", variant.widthCm ?: JSONObject.NULL)
            .put("p_height_cm", variant.heightCm ?: JSONObject.NULL)
            .put("p_is_active", variant.isActive)
            .put("p_expected_version", variant.version)

    fun toSaveRpcPayload(product: OwnProduct): JSONObject =
        JSONObject()
            .put("p_product_id", product.id.takeIf(String::isNotBlank) ?: JSONObject.NULL)
            .put("p_title", product.title)
            .put("p_price", product.sellingPrice)
            .put("p_old_price", product.previousPrice ?: JSONObject.NULL)
            .put("p_brand", product.brand)
            .put("p_description", product.description)
            .put("p_category_id", product.categoryId ?: JSONObject.NULL)
            .put("p_image_url", product.imageUrl.orEmpty())
            .put("p_is_active", product.isActive)

    private fun optionalString(row: JSONObject, key: String): String? =
        if (row.isNull(key)) null else row.optString(key).trim().takeIf(String::isNotEmpty)

    private fun optionalDecimal(row: JSONObject, key: String): BigDecimal? =
        if (row.isNull(key)) null else BigDecimal(row.get(key).toString())
}
