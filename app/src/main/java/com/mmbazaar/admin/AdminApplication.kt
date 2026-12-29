package com.mmbazaar.admin

import android.app.Application
import com.mmbazaar.admin.core.auth.AdminIdentityResolver
import com.mmbazaar.admin.core.auth.AdminSessionCoordinator
import com.mmbazaar.admin.core.auth.AndroidKeystoreAdminSessionTokenStore
import com.mmbazaar.admin.core.auth.SupabaseAuthClient
import com.mmbazaar.admin.core.auth.SupabaseProjectConfig
import com.mmbazaar.admin.core.auth.UrlConnectionSupabaseTransport
import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.shell.BusinessSession
import com.mmbazaar.admin.feature.ownbusiness.products.data.SupabaseOwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.data.SupabaseOwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.data.SupabaseOwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.data.SupabaseOwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository

data class AdminAuthRuntime(
    val sessionCoordinator: AdminSessionCoordinator
)

/**
 * Application composition root. Supabase values are injected through Gradle
 * properties/environment variables; missing configuration keeps Auth unavailable.
 */
class AdminApplication : Application() {

    var authRuntime: AdminAuthRuntime? = null
        private set

    var ownProductRepository: OwnProductRepository? = null
        private set

    var ownInventoryRepository: OwnInventoryRepository? = null
        private set

    var ownPurchaseRepository: OwnPurchaseRepository? = null
        private set

    var ownOrderRepository: OwnOrderRepository? = null
        private set

    var businessSession: BusinessSession? = null
        private set

    /** Reuses the session for the same identity so in-flight state is kept. */
    fun openBusinessSession(principal: AdminPrincipal): BusinessSession? {
        businessSession?.let { if (it.principal == principal) return it }
        closeBusinessSession()
        return BusinessSession(
            principal = principal,
            productRepository = ownProductRepository ?: return null,
            inventoryRepository = ownInventoryRepository ?: return null,
            purchaseRepository = ownPurchaseRepository ?: return null,
            orderRepository = ownOrderRepository ?: return null
        ).also { businessSession = it }
    }

    fun closeBusinessSession() {
        businessSession?.close()
        businessSession = null
    }

    override fun onCreate() {
        super.onCreate()

        val projectUrl = BuildConfig.SUPABASE_PROJECT_URL
        val publishableKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
        if (projectUrl.isBlank() || publishableKey.isBlank()) return

        // A malformed build value shows the missing-configuration message instead of crashing at launch.
        val config = runCatching {
            SupabaseProjectConfig(projectUrl.trim(), publishableKey.trim())
        }.getOrNull() ?: return
        val tokenStore = AndroidKeystoreAdminSessionTokenStore(applicationContext)
        val authClient = SupabaseAuthClient(
            transport = UrlConnectionSupabaseTransport(config),
            tokenStore = tokenStore
        )
        authRuntime = AdminAuthRuntime(
            sessionCoordinator = AdminSessionCoordinator(
                authGateway = authClient,
                identityResolver = AdminIdentityResolver(authClient)
            )
        )
        ownProductRepository = SupabaseOwnProductRepository(authClient)
        ownInventoryRepository = SupabaseOwnInventoryRepository(authClient)
        ownPurchaseRepository = SupabaseOwnPurchaseRepository(authClient)
        ownOrderRepository = SupabaseOwnOrderRepository(authClient)
    }
}
