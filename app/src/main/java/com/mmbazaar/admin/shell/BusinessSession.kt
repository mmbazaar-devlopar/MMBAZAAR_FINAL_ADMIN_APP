package com.mmbazaar.admin.shell

import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.presentation.OwnInventoryController
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.presentation.OwnOrdersController
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductCatalogController
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.presentation.OwnPurchaseController
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * Controllers for one signed-in identity. Held by the Application so that an
 * in-flight save, and an "outcome unknown" lock, survive leaving a page or
 * Activity recreation. Closed on sign-out.
 */
class BusinessSession(
    val principal: AdminPrincipal,
    productRepository: OwnProductRepository,
    inventoryRepository: OwnInventoryRepository,
    purchaseRepository: OwnPurchaseRepository,
    orderRepository: OwnOrderRepository,
    dispatcher: CoroutineDispatcher = Dispatchers.Main
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)

    val products = OwnProductCatalogController(productRepository, scope)
    val inventory = OwnInventoryController(inventoryRepository, scope)
    val purchases = OwnPurchaseController(productRepository, purchaseRepository, scope)
    val orders = OwnOrdersController(orderRepository, scope)

    fun close() = scope.cancel()
}
