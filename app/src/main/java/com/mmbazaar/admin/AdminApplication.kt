package com.mmbazaar.admin

import android.app.Application
import com.mmbazaar.admin.core.auth.AdminIdentityResolver
import com.mmbazaar.admin.core.auth.AdminSessionCoordinator
import com.mmbazaar.admin.core.auth.AndroidKeystoreAdminSessionTokenStore
import com.mmbazaar.admin.core.auth.SupabaseAuthClient
import com.mmbazaar.admin.core.auth.SupabaseProjectConfig
import com.mmbazaar.admin.core.auth.UrlConnectionSupabaseTransport
import com.mmbazaar.admin.feature.ownbusiness.products.data.SupabaseOwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.data.SupabaseOwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.data.SupabaseOwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnPurchaseRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.data.SupabaseOwnProcurementRepository
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnProcurementRepository
import com.mmbazaar.admin.feature.ownbusiness.warehouses.data.SupabaseOwnWarehouseRepository
import com.mmbazaar.admin.feature.ownbusiness.warehouses.data.SupabaseOwnWarehouseLocationRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.data.SupabaseOwnBinStockRepository
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseRepository
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDestinationDirectory
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationRepository
import com.mmbazaar.admin.feature.ownbusiness.delivery.data.SupabaseOwnCourierRepository
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierRepository
import com.mmbazaar.admin.feature.ownbusiness.delivery.data.SupabaseOwnCourierManifestRepository
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifestRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnBinStockRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinDirectory
import com.mmbazaar.admin.feature.ownbusiness.settings.data.SupabaseOwnBusinessProfileSettingsRepository
import com.mmbazaar.admin.feature.ownbusiness.settings.domain.OwnBusinessProfileSettingsRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.data.SupabaseOwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.data.SupabaseOwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnExpenseRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.data.CompositeOwnReportsRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.data.SupabaseOwnReportsExportRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsExportRepository
import com.mmbazaar.admin.feature.ownbusiness.reports.domain.OwnReportsRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.data.SupabaseOwnAccountingRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.OwnAccountingRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.data.SupabaseOwnInventoryCostBaselineRepository
import com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.domain.OwnInventoryCostBaselineRepository
import com.mmbazaar.admin.feature.ownbusiness.customers.data.SupabaseOwnCustomerRepository
import com.mmbazaar.admin.feature.ownbusiness.marketing.data.SupabaseOwnMarketingRepository
import com.mmbazaar.admin.feature.ownbusiness.marketing.data.SupabaseOwnOfferPolicyRepository
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingRepository
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyRepository
import com.mmbazaar.admin.feature.supplier.data.SupabaseSupplierRepository
import com.mmbazaar.admin.feature.supplier.data.SupabaseSupplierOnboardingRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierOnboardingRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierRepository
import com.mmbazaar.admin.feature.supplier.data.SupabaseSupplierCatalogRepository
import com.mmbazaar.admin.feature.supplier.data.SupabaseSupplierOrderRepository
import com.mmbazaar.admin.feature.supplier.data.SupabaseSupplierFinanceRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierFinanceRepository
import com.mmbazaar.admin.feature.settings.data.SupabaseScopedSettingsRepository
import com.mmbazaar.admin.feature.people.data.SupabasePeopleDirectoryRepository
import com.mmbazaar.admin.feature.people.domain.PeopleDirectoryRepository
import com.mmbazaar.admin.feature.activity.data.SupabaseAdminActivityRepository
import com.mmbazaar.admin.feature.activity.domain.AdminActivityRepository
import com.mmbazaar.admin.integration.admin.SupabaseOperationalAlertSnapshotProviderV1
import com.mmbazaar.admin.feature.resellerbusiness.policy.data.SupabaseResellerPolicyRepository
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.data.SupabaseResellerCatalogueRepository
import com.mmbazaar.admin.integration.catalogue.ResellerSourceCatalogueSync
import com.mmbazaar.admin.feature.resellerbusiness.profiles.data.SupabaseResellerProfileRepository
import com.mmbazaar.admin.feature.resellerbusiness.eligibility.data.SupabaseResellerEligibilityRepository
import com.mmbazaar.admin.feature.resellerbusiness.orders.data.SupabaseResellerOrderRepository
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.data.SupabaseResellerDashboardRepository
import com.mmbazaar.admin.feature.resellerbusiness.settlement.data.SupabaseResellerSettlementRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderRepository
import com.mmbazaar.admin.feature.supplier.data.SupabaseSupplierSupportRepository
import com.mmbazaar.admin.feature.supplier.domain.SupplierSupportRepository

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

    var ownActiveBinDirectory: OwnActiveBinDirectory? = null
        private set

    var ownPurchaseRepository: OwnPurchaseRepository? = null
        private set

    var ownProcurementRepository: OwnProcurementRepository? = null
        private set

    var ownBusinessProfileSettingsRepository: OwnBusinessProfileSettingsRepository? = null
        private set

    var ownWarehouseRepository: OwnWarehouseRepository? = null
        private set

    var ownWarehouseDestinationDirectory: OwnWarehouseDestinationDirectory? = null
        private set

    var ownWarehouseLocationRepository: OwnWarehouseLocationRepository? = null
        private set

    var ownBinStockRepository: OwnBinStockRepository? = null
        private set

    var ownCourierRepository: OwnCourierRepository? = null
        private set

    var ownCourierManifestRepository: OwnCourierManifestRepository? = null
        private set

    var ownOrderRepository: OwnOrderRepository? = null
        private set

    var ownExpenseRepository: OwnExpenseRepository? = null
        private set

    var ownReportsRepository: OwnReportsRepository? = null
        private set

    var ownReportsExportRepository: OwnReportsExportRepository? = null
        private set

    var ownAccountingRepository: OwnAccountingRepository? = null
        private set

    var ownInventoryCostBaselineRepository: OwnInventoryCostBaselineRepository? = null
        private set

    var ownCustomerRepository: SupabaseOwnCustomerRepository? = null
        private set

    var ownMarketingRepository: OwnMarketingRepository? = null
        private set

    var ownOfferPolicyRepository: OwnOfferPolicyRepository? = null
        private set

    var supplierRepository: SupplierRepository? = null
        private set

    var supplierOnboardingRepository: SupplierOnboardingRepository? = null
        private set

    var supplierCatalogRepository: SupabaseSupplierCatalogRepository? = null
        private set

    var supplierOrderRepository: SupplierOrderRepository? = null
        private set

    var supplierFinanceRepository: SupplierFinanceRepository? = null
        private set

    var supplierSupportRepository: SupplierSupportRepository? = null
        private set

    var scopedSettingsRepository: SupabaseScopedSettingsRepository? = null
        private set

    var peopleDirectoryRepository: PeopleDirectoryRepository? = null
        private set

    var adminActivityRepository: AdminActivityRepository? = null
        private set

    var resellerPolicyRepository: SupabaseResellerPolicyRepository? = null
        private set

    var resellerCatalogueRepository: SupabaseResellerCatalogueRepository? = null
        private set

    var resellerSourceCatalogueSync: ResellerSourceCatalogueSync? = null
        private set

    var resellerProfileRepository: SupabaseResellerProfileRepository? = null
        private set

    var resellerEligibilityRepository: SupabaseResellerEligibilityRepository? = null
        private set

    var resellerOrderRepository: SupabaseResellerOrderRepository? = null
        private set

    var resellerDashboardRepository: SupabaseResellerDashboardRepository? = null
        private set

    var resellerSettlementRepository: SupabaseResellerSettlementRepository? = null
        private set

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
        val ownInventoryRepositoryInstance = SupabaseOwnInventoryRepository(authClient)
        ownInventoryRepository = ownInventoryRepositoryInstance
        ownActiveBinDirectory = ownInventoryRepositoryInstance
        ownPurchaseRepository = SupabaseOwnPurchaseRepository(authClient)
        ownProcurementRepository = SupabaseOwnProcurementRepository(authClient)
        ownBusinessProfileSettingsRepository = SupabaseOwnBusinessProfileSettingsRepository(authClient)
        val ownWarehouseRepositoryInstance = SupabaseOwnWarehouseRepository(authClient)
        ownWarehouseRepository = ownWarehouseRepositoryInstance
        ownWarehouseDestinationDirectory = ownWarehouseRepositoryInstance
        ownWarehouseLocationRepository = SupabaseOwnWarehouseLocationRepository(authClient)
        ownBinStockRepository = SupabaseOwnBinStockRepository(authClient)
        ownCourierRepository = SupabaseOwnCourierRepository(authClient)
        ownCourierManifestRepository = SupabaseOwnCourierManifestRepository(authClient)
        ownOrderRepository = SupabaseOwnOrderRepository(authClient)
        ownCustomerRepository = SupabaseOwnCustomerRepository(authClient)
        ownMarketingRepository = SupabaseOwnMarketingRepository(authClient)
        ownOfferPolicyRepository = SupabaseOwnOfferPolicyRepository(authClient)
        ownAccountingRepository = SupabaseOwnAccountingRepository(authClient)
        ownInventoryCostBaselineRepository = SupabaseOwnInventoryCostBaselineRepository(authClient)
        ownExpenseRepository = SupabaseOwnExpenseRepository(authClient) {
            (authRuntime?.sessionCoordinator?.state as? com.mmbazaar.admin.core.auth.AdminSessionState.Authenticated)
                ?.principal?.userId
        }
        ownReportsRepository = CompositeOwnReportsRepository(
            requireNotNull(ownOrderRepository), requireNotNull(ownInventoryRepository),
            requireNotNull(ownExpenseRepository), requireNotNull(ownCustomerRepository)
        )
        ownReportsExportRepository = SupabaseOwnReportsExportRepository(authClient)
        supplierRepository = SupabaseSupplierRepository(authClient)
        supplierOnboardingRepository = SupabaseSupplierOnboardingRepository(authClient)
        supplierCatalogRepository = SupabaseSupplierCatalogRepository(authClient)
        supplierOrderRepository = SupabaseSupplierOrderRepository(
            authClient,
            requireNotNull(supplierRepository)
        )
        supplierFinanceRepository = SupabaseSupplierFinanceRepository(
            authClient,
            requireNotNull(supplierRepository)
        )
        supplierSupportRepository = SupabaseSupplierSupportRepository(authClient)
        scopedSettingsRepository = SupabaseScopedSettingsRepository(authClient)
        peopleDirectoryRepository = SupabasePeopleDirectoryRepository(authClient)
        val operationalAlertProvider = SupabaseOperationalAlertSnapshotProviderV1(authClient)
        adminActivityRepository = SupabaseAdminActivityRepository(
            authClient,
            operationalAlertProvider
        )
        resellerPolicyRepository = SupabaseResellerPolicyRepository(authClient)
        resellerCatalogueRepository = SupabaseResellerCatalogueRepository(authClient)
        resellerSourceCatalogueSync = ResellerSourceCatalogueSync(authClient)
        resellerProfileRepository = SupabaseResellerProfileRepository(authClient)
        resellerEligibilityRepository = SupabaseResellerEligibilityRepository(authClient)
        resellerOrderRepository = SupabaseResellerOrderRepository(authClient)
        resellerDashboardRepository = SupabaseResellerDashboardRepository(authClient)
        resellerSettlementRepository = SupabaseResellerSettlementRepository(authClient)
    }
}
