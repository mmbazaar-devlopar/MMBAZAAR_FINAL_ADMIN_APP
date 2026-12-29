package com.mmbazaar.admin.feature.overview.data

import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import com.mmbazaar.admin.feature.overview.domain.GlobalOverviewRepository
import com.mmbazaar.admin.feature.overview.domain.GlobalOverviewSnapshot
import com.mmbazaar.admin.feature.supplier.data.SupabaseSupplierCatalogRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository

/** Read-only operational counts with strict Own/Supplier sector separation. */
class SupabaseGlobalOverviewRepository(
    private val ownInventory: OwnInventoryRepository,
    private val ownProducts: OwnProductDirectory,
    private val suppliers: SupplierRepository,
    private val supplierCatalogue: SupabaseSupplierCatalogRepository,
    private val supplierOrders: SupplierOrderRepository
) : GlobalOverviewRepository {

    override suspend fun fetchSnapshot(): GlobalOverviewSnapshot {
        val own = ownInventory.fetchSnapshot()
        val activeOwnProductIds = ownProducts.fetchProducts().filter { it.isActive }.map { it.id }.toSet()
        val supplierProfiles = suppliers.fetchSuppliers()
        val supplierProducts = supplierCatalogue.fetchProducts()
        val supplierOrderRows = supplierOrders.fetchQueue()
        return GlobalOverviewSnapshot(
            ownProductCount = own.products.size,
            ownStockUnits = own.summary.stockUnits,
            ownOutOfStockCount = own.products.count { it.stock <= 0 && it.id in activeOwnProductIds },
            supplierCount = supplierProfiles.size,
            supplierProductCount = supplierProducts.size,
            supplierActiveProductCount = supplierProducts.count { it.active },
            supplierOutOfStockCount = supplierProducts.count { it.active && it.stock <= 0 },
            supplierOrderRows = supplierOrderRows.size,
            supplierNotOrderedRows = supplierOrderRows.count { it.supplierStatus == "not_ordered" },
            supplierUnrecordedRows = supplierOrderRows.count { it.supplierStatus == "unrecorded" }
        )
    }
}
