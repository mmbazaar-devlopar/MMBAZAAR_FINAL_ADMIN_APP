package com.mmbazaar.admin.feature.activity.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.activity.domain.ActivityLogEntry
import com.mmbazaar.admin.feature.activity.domain.ActivityLogPage
import com.mmbazaar.admin.feature.activity.domain.AdminActivityRepository
import com.mmbazaar.admin.feature.activity.domain.OutOfStockAlert
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import com.mmbazaar.admin.feature.supplier.data.SupabaseSupplierCatalogRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import org.json.JSONArray

/** Read-only activity history and explicit zero-stock alerts. No push or audit mutation. */
class SupabaseAdminActivityRepository(
    private val gateway: AuthenticatedSupabaseRestGateway,
    private val ownInventory: OwnInventoryRepository,
    private val ownProducts: OwnProductDirectory,
    private val supplierCatalog: SupabaseSupplierCatalogRepository,
    private val suppliers: SupplierRepository
) : AdminActivityRepository {

    override suspend fun fetchActivityPage(offset: Int, limit: Int): ActivityLogPage {
        require(offset >= 0 && limit in 1..MAX_PAGE_SIZE)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = ACTIVITY_PATH,
                headers = mapOf(
                    "Range-Unit" to "items",
                    "Range" to "$offset-${offset + limit - 1}"
                )
            )
        )
        requireSuccess(response.statusCode, "Activity log")
        val page = JSONArray(response.body)
        val rows = buildList {
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                add(
                    ActivityLogEntry(
                        id = row.optString("id"),
                        action = row.optString("action"),
                        actor = row.optString("by"),
                        timestamp = row.optString("at"),
                        sector = row.optString("sector")
                    )
                )
            }
        }
        return ActivityLogPage(rows, page.length() == limit)
    }

    override suspend fun fetchOutOfStockAlerts(): List<OutOfStockAlert> {
        val activeOwnProductIds = ownProducts.fetchProducts().filter { it.isActive }.map { it.id }.toSet()
        val ownStockRows = ownInventory.fetchSnapshot().products
            .filter { it.stock <= 0 && it.id in activeOwnProductIds }
            .map { OutOfStockAlert("Own Business", it.id, it.title, it.stock) }
        val supplierNames = suppliers.fetchSuppliers().associate { it.id to it.name }
        val supplierProducts = supplierCatalog.fetchProducts()
            .filter { it.active && it.stock <= 0 }
            .map {
                OutOfStockAlert(
                    sector = "Supplier Business",
                    productId = it.id,
                    title = it.title,
                    stock = it.stock,
                    supplierName = supplierNames[it.supplierId].orEmpty()
                )
            }
        return (ownStockRows + supplierProducts)
            .sortedWith(compareBy<OutOfStockAlert> { it.sector }.thenBy { it.title.lowercase() })
    }

    private fun requireSuccess(status: Int, label: String) {
        if (status !in 200..299) {
            throw SupabaseHttpException(
                status,
                if (status == 401 || status == 403) "Activity/alert দেখার অনুমতি নেই।"
                else "$label লোড করা যায়নি (HTTP $status)।"
            )
        }
    }

    private companion object {
        const val MAX_PAGE_SIZE = 100
        const val ACTIVITY_PATH = "/rest/v1/activity_logs?select=id,action,by,at,sector&order=at.desc"
    }
}
