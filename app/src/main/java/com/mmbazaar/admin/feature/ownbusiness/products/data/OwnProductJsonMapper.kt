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

    fun toPayload(product: OwnProduct, creating: Boolean): JSONObject =
        JSONObject()
            .put("title", product.title)
            .put("price", product.sellingPrice)
            .put("old_price", product.previousPrice ?: JSONObject.NULL)
            .put("brand", product.brand)
            .put("description", product.description)
            .put("category_id", product.categoryId ?: JSONObject.NULL)
            .put("image_url", product.imageUrl.orEmpty())
            .put("is_active", product.isActive)
            .put("supplier_id", "own")
            .apply {
                // The legacy DB default is 50. New catalogue records start with no
                // inventory; subsequent quantity/cost movements belong to Inventory.
                if (creating) put("stock", 0)
            }

    private fun optionalString(row: JSONObject, key: String): String? =
        if (row.isNull(key)) null else row.optString(key).trim().takeIf(String::isNotEmpty)
}
