package com.mmbazaar.admin.feature.ownbusiness.products.data

import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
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
}
