package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.navigation.BusinessAppHeader
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation.OwnDashboardController
import com.mmbazaar.admin.feature.ownbusiness.dashboard.presentation.OwnDashboardView
import com.mmbazaar.admin.feature.ownbusiness.orders.presentation.OwnOrdersView
import com.mmbazaar.admin.feature.ownbusiness.orders.presentation.OwnOrdersController
import com.mmbazaar.admin.feature.ownbusiness.orders.presentation.OwnOrderIntakeController
import com.mmbazaar.admin.feature.ownbusiness.orders.presentation.OwnOrderIntakeView
import com.mmbazaar.admin.feature.ownbusiness.orders.presentation.OwnOrderDetailView
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttachmentDownload
import com.mmbazaar.admin.feature.ownbusiness.customers.presentation.OwnCustomerController
import com.mmbazaar.admin.feature.ownbusiness.customers.presentation.OwnCustomerView
import com.mmbazaar.admin.feature.ownbusiness.customers.presentation.OwnKnowledgeBaseController
import com.mmbazaar.admin.feature.ownbusiness.customers.presentation.OwnKnowledgeBaseView
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnKnowledgeArticleDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.presentation.OwnMarketingController
import com.mmbazaar.admin.feature.ownbusiness.marketing.presentation.OwnMarketingView
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCampaignDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnMarketingCreativeAssetDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnOfferPolicyDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnReferralAttributionDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCustomerContactVerificationDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnRepeatPurchaseReminderDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnStaleOrderFollowupDraft
import com.mmbazaar.admin.feature.ownbusiness.marketing.presentation.OwnOfferPolicyController
import com.mmbazaar.admin.feature.ownbusiness.marketing.presentation.OwnOfferPolicyView
import com.mmbazaar.admin.integration.ownbusiness.cost.OwnCouponMarginEstimator
import com.mmbazaar.admin.feature.ownbusiness.finance.presentation.OwnFinanceController
import com.mmbazaar.admin.feature.ownbusiness.finance.data.SharedPreferencesOwnStatementImportRetryStore
import com.mmbazaar.admin.feature.ownbusiness.finance.presentation.OwnFinanceView
import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.presentation.OwnAccountingController
import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.presentation.OwnAccountingView
import com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.presentation.OwnInventoryCostBaselineController
import com.mmbazaar.admin.feature.ownbusiness.finance.costbaseline.presentation.OwnInventoryCostBaselineView
import com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.*
import com.mmbazaar.admin.feature.ownbusiness.finance.presentation.OwnStatementImportView
import com.mmbazaar.admin.feature.ownbusiness.products.data.OwnProductImageContentReader
import com.mmbazaar.admin.feature.ownbusiness.products.data.OwnProductMediaContentReader
import com.mmbazaar.admin.feature.ownbusiness.products.data.OwnProductPimCsvContentReader
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductCatalogController
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductCatalogView
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductVariantController
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductVariantView
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductPimController
import com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductPimView
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeDefinition
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductMedia
import com.mmbazaar.admin.feature.ownbusiness.inventory.presentation.OwnInventoryController
import com.mmbazaar.admin.feature.ownbusiness.inventory.presentation.OwnInventoryView
import com.mmbazaar.admin.feature.ownbusiness.inventory.presentation.OwnStocktakeController
import com.mmbazaar.admin.feature.ownbusiness.inventory.presentation.OwnStocktakeView
import com.mmbazaar.admin.feature.ownbusiness.warehouses.presentation.OwnWarehouseController
import com.mmbazaar.admin.feature.ownbusiness.warehouses.presentation.OwnWarehouseView
import com.mmbazaar.admin.feature.ownbusiness.warehouses.presentation.OwnWarehouseLocationController
import com.mmbazaar.admin.feature.ownbusiness.warehouses.presentation.OwnWarehouseLocationView
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseDraft
import com.mmbazaar.admin.feature.ownbusiness.warehouses.domain.OwnWarehouseLocationDraft
import com.mmbazaar.admin.feature.ownbusiness.delivery.presentation.OwnCourierController
import com.mmbazaar.admin.feature.ownbusiness.delivery.presentation.OwnCourierView
import com.mmbazaar.admin.feature.ownbusiness.delivery.presentation.OwnCourierManifestController
import com.mmbazaar.admin.feature.ownbusiness.delivery.presentation.OwnCourierManifestView
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierDraft
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierCoverageDraft
import com.mmbazaar.admin.feature.ownbusiness.inventory.presentation.OwnBinStockController
import com.mmbazaar.admin.feature.ownbusiness.inventory.presentation.OwnBinStockView
import com.mmbazaar.admin.feature.ownbusiness.purchases.presentation.OwnPurchaseController
import com.mmbazaar.admin.feature.ownbusiness.purchases.presentation.OwnPurchaseView
import com.mmbazaar.admin.feature.ownbusiness.purchases.presentation.OwnProcurementController
import com.mmbazaar.admin.feature.ownbusiness.purchases.presentation.OwnProcurementView
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnProcurementVendorDraft
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnProcurementRequisitionInput
import com.mmbazaar.admin.feature.ownbusiness.reports.presentation.OwnReportsController
import com.mmbazaar.admin.feature.ownbusiness.reports.presentation.OwnReportsView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Admin-only Own Business workspace. It rechecks the in-memory server-resolved
 * identity on entry and applies the feature action policy before constructing screens.
 * Supplier and Reseller workspaces are intentionally not exposed here.
 */
class OwnBusinessWorkspaceActivity : ScopedPreferencesActivity() {
    override fun preferencesScopeKey(): String = "own"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var body: LinearLayout
    private lateinit var notice: TextView
    private var productView: OwnProductCatalogView? = null
    private var productVariantView: OwnProductVariantView? = null
    private var productPimView: OwnProductPimView? = null
    private var pendingPimMediaId: String? = null
    private var pendingPimCsvTemplate: String? = null
    private var pendingPimCsvReport: String? = null
    private var pendingOrderAttachmentOrderId: String? = null
    private var pendingOrderAttachmentDownload: OwnOrderAttachmentDownload? = null
    private var pendingOwnOrderExportCsv: String? = null
    private var pendingStatementDisputeManifest: String? = null
    private var pendingOwnInventoryExportCsv: String? = null
    private var inventoryView: OwnInventoryView? = null
    private var pendingInventoryEvidenceOrderId: String? = null
    private var pendingInventoryEvidenceProductId: String? = null
    private var stocktakeObserver: Job? = null
    private var warehouseView: OwnWarehouseView? = null
    private var warehouseLocationView: OwnWarehouseLocationView? = null
    private var binStockView: OwnBinStockView? = null
    private var courierView: OwnCourierView? = null
    private var courierManifestView: OwnCourierManifestView? = null
    private var purchaseView: OwnPurchaseView? = null
    private var procurementView: OwnProcurementView? = null
    private var financeView: OwnFinanceView? = null
    private var accountingView: OwnAccountingView? = null
    private var costBaselineView: OwnInventoryCostBaselineView? = null
    private var costBaselineObserver: Job? = null
    private var statementImportView: OwnStatementImportView? = null
    private var dashboardView: OwnDashboardView? = null
    private var ordersView: OwnOrdersView? = null
    private var orderIntakeView: OwnOrderIntakeView? = null
    private var orderDetailView: OwnOrderDetailView? = null
    private var customerView: OwnCustomerView? = null
    private var knowledgeBaseView: OwnKnowledgeBaseView? = null
    private var marketingView: OwnMarketingView? = null
    private var offerPolicyView: OwnOfferPolicyView? = null
    private var reportsView: OwnReportsView? = null
    private var cleanupAlertBadgeCount: Int = 0
    private var cleanupCriticalAlertBadgeCount: Int = 0

    private val app get() = application as AdminApplication
    private val dashboardController by lazy {
        OwnDashboardController(
            requireNotNull(app.ownProductRepository),
            requireNotNull(app.ownInventoryRepository),
            requireNotNull(app.ownOrderRepository),
            requireNotNull(app.ownPurchaseRepository),
            requireNotNull(app.ownExpenseRepository),
            requireNotNull(app.ownCustomerRepository),
            scope
        )
    }
    private val productController by lazy {
        OwnProductCatalogController(requireNotNull(app.ownProductRepository), scope)
    }
    private val productVariantController by lazy {
        OwnProductVariantController(requireNotNull(app.ownProductRepository), scope)
    }
    private val productPimController by lazy {
        OwnProductPimController(requireNotNull(app.ownProductRepository), scope)
    }
    private val inventoryController by lazy {
        OwnInventoryController(requireNotNull(app.ownInventoryRepository), scope)
    }
    private val stocktakeController by lazy {
        OwnStocktakeController(requireNotNull(app.ownInventoryRepository), scope)
    }
    private val warehouseController by lazy {
        OwnWarehouseController(requireNotNull(app.ownWarehouseRepository), scope)
    }
    private val warehouseLocationController by lazy {
        OwnWarehouseLocationController(requireNotNull(app.ownWarehouseLocationRepository), scope)
    }
    private val binStockController by lazy {
        OwnBinStockController(requireNotNull(app.ownBinStockRepository), scope)
    }
    private val courierController by lazy {
        OwnCourierController(requireNotNull(app.ownCourierRepository), scope)
    }
    private val courierManifestController by lazy {
        OwnCourierManifestController(requireNotNull(app.ownCourierManifestRepository), scope)
    }
    private val purchaseController by lazy {
        OwnPurchaseController(
            requireNotNull(app.ownProductRepository),
            requireNotNull(app.ownPurchaseRepository),
            scope
        )
    }
    private val procurementController by lazy {
        OwnProcurementController(
            requireNotNull(app.ownProcurementRepository),
            requireNotNull(app.ownProductRepository),
            requireNotNull(app.ownWarehouseDestinationDirectory),
            requireNotNull(app.ownActiveBinDirectory),
            scope
        )
    }
    private val ordersController by lazy {
        OwnOrdersController(requireNotNull(app.ownOrderRepository), requireNotNull(app.ownActiveBinDirectory), scope)
    }
    private val orderIntakeController by lazy {
        OwnOrderIntakeController(
            requireNotNull(app.ownProductRepository),
            requireNotNull(app.ownOrderRepository),
            scope
        )
    }
    private val customerController by lazy {
        OwnCustomerController(requireNotNull(app.ownCustomerRepository), scope)
    }
    private val knowledgeBaseController by lazy {
        OwnKnowledgeBaseController(requireNotNull(app.ownCustomerRepository), scope)
    }
    private val marketingController by lazy {
        OwnMarketingController(
            requireNotNull(app.ownMarketingRepository), scope,
            AdminAccessPolicy.allows(authenticatedPrincipal(), AdminAction.MANAGE_FINANCE),
            AdminAccessPolicy.allows(authenticatedPrincipal(), AdminAction.MANAGE_PRODUCTS),
            requireNotNull((application as AdminApplication).ownProductRepository)
        )
    }
    private val offerPolicyController by lazy {
        OwnOfferPolicyController(
            requireNotNull(app.ownOfferPolicyRepository), scope,
            AdminAccessPolicy.allows(authenticatedPrincipal(), AdminAction.MANAGE_FINANCE),
            OwnCouponMarginEstimator(requireNotNull(app.ownPurchaseRepository))
        )
    }
    private val accountingController by lazy {
        OwnAccountingController(requireNotNull(app.ownAccountingRepository), scope)
    }
    private val costBaselineController by lazy {
        OwnInventoryCostBaselineController(requireNotNull(app.ownInventoryCostBaselineRepository), scope)
    }
    private val reportsController by lazy {
        OwnReportsController(
            scope, requireNotNull(app.ownReportsRepository), requireNotNull(app.ownReportsExportRepository)
        )
    }
    private val financeController by lazy {
        OwnFinanceController(
            requireNotNull(app.ownExpenseRepository), scope,
            SharedPreferencesOwnStatementImportRetryStore(
                getSharedPreferences("own_statement_import_retry", MODE_PRIVATE)
            )
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val session = app.authRuntime?.sessionCoordinator?.state
        val principal = (session as? AdminSessionState.Authenticated)?.principal
        if (principal !is AdminPrincipal.AdminAccount ||
            !AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS) ||
            !AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)
        ) {
            finish()
            return
        }
        buildShell()
        observeFeatureStates()
        if (AdminAccessPolicy.allows(principal, AdminAction.MANAGE_SETTINGS)) {
            reportsController.loadCleanupAlertTriage()
        }
        when (intent.getStringExtra(EXTRA_OPEN_SCREEN)) {
            "own.products.catalogue" -> showProducts()
            "own.inventory.warehouses" -> showWarehouses()
            "own.delivery.couriers" -> showCouriers()
            "own.delivery.manifests" -> showCourierManifests()
            "own.reports" -> showReports(focusCleanupTriage = true)
            "own.knowledge_base" -> showKnowledgeBase()
            "own.marketing.campaigns" -> showMarketing()
            else -> showDashboard()
        }
    }

    override fun onResume() {
        super.onResume()
        val principal = authenticatedPrincipal()
        if (principal != null && AdminAccessPolicy.allows(principal, AdminAction.MANAGE_SETTINGS)) {
            reportsController.loadCleanupAlertTriage()
        }
    }

    private fun authenticatedPrincipal(): AdminPrincipal? =
        (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildShell() {
        window.statusBarColor = scopedPalette.canvas
        window.navigationBarColor = scopedPalette.canvas
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(scopedPalette.canvas)
        }
        root.addView(BusinessAppHeader.create(
            activity = this,
            appIdentity = "OWN BUSINESS",
            pageTitle = getString(R.string.own_shell_page_title),
            accentColor = scopedPalette.own
        ) { showManagementMenu(root) })
        notice = text("", 13f, MUTED)
        notice.setPadding(dp(18), dp(6), dp(18), dp(6))
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            )
        }
        root.addView(notice)
        root.addView(body)
        setContentView(root)
    }

    private fun showManagementMenu(anchor: android.view.View) {
        val palette = scopedPalette
        val drawer = Dialog(this)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(palette.surface)
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(16), dp(24))
        }
        content.addView(text("MM BAZAAR", 11f, palette.textTertiary, true))
        content.addView(text("OWN BUSINESS", 20f, palette.own, true).apply {
            setPadding(0, dp(5), 0, dp(5))
        })
        content.addView(text(getString(R.string.own_shell_description), 12f, palette.textSecondary).apply {
            setPadding(0, 0, 0, dp(22))
        })
        drawerSection(content, getString(R.string.own_nav_overview_section))
        drawerItem(content, getString(R.string.own_nav_dashboard), "own.dashboard.home", true) {
            drawer.dismiss()
            showDashboard()
        }
        drawerSection(content, getString(R.string.own_nav_operations_section))
        if (routeAllowed("own.products.list")) {
            drawerItem(content, getString(R.string.own_nav_products), "own.products.list") { drawer.dismiss(); showProducts() }
        }
        if (routeAllowed("own.inventory.overview")) {
            drawerItem(content, getString(R.string.own_nav_inventory), "own.inventory.overview") { drawer.dismiss(); showInventory() }
            if (routeAllowed("own.inventory.stocktake")) {
                drawerItem(content, getString(R.string.route_own_stocktake), "own.inventory.stocktake") { drawer.dismiss(); showStocktake() }
            }
        }
        if (routeAllowed("own.inventory.warehouses")) {
            drawerItem(content, getString(R.string.own_warehouse_title), "own.inventory.warehouses") { drawer.dismiss(); showWarehouses() }
        }
        if (routeAllowed("own.delivery.couriers")) {
            drawerItem(content, getString(R.string.own_courier_title), "own.delivery.couriers") { drawer.dismiss(); showCouriers() }
        }
        if (routeAllowed("own.delivery.manifests")) {
            drawerItem(content, getString(R.string.own_courier_manifest_title), "own.delivery.manifests") { drawer.dismiss(); showCourierManifests() }
        }
        if (routeAllowed("own.purchases.list")) {
            drawerItem(content, getString(R.string.own_nav_purchases), "own.purchases.list") { drawer.dismiss(); showPurchases() }
        }
        if (routeAllowed("own.orders.list")) {
            drawerItem(content, getString(R.string.own_nav_orders), "own.orders.list") { drawer.dismiss(); showOrders() }
        }
        if (routeAllowed("own.orders.create")) {
            drawerItem(content, getString(R.string.own_nav_create_order), "own.orders.create") { drawer.dismiss(); showOrderIntake() }
        }
        if (routeAllowed("own.customers.list")) {
            drawerItem(content, getString(R.string.own_nav_customers), "own.customers.list") { drawer.dismiss(); showCustomers() }
        }
        if (routeAllowed("own.knowledge_base")) {
            drawerItem(content, getString(R.string.own_nav_knowledge_base), "own.knowledge_base") {
                drawer.dismiss()
                showKnowledgeBase()
            }
        }
        if (routeAllowed("own.marketing.campaigns")) {
            drawerItem(content, getString(R.string.own_nav_marketing), "own.marketing.campaigns") {
                drawer.dismiss()
                showMarketing()
            }
        }
        if (routeAllowed("own.finance.overview")) {
            drawerSection(content, getString(R.string.own_nav_finance_section))
            drawerItem(content, getString(R.string.own_nav_finance), "own.finance.overview") { drawer.dismiss(); showFinance() }
        }
        if (routeAllowed("own.reports")) {
            drawerSection(content, getString(R.string.own_nav_analytics_section))
            drawerItem(
                content, getString(R.string.own_nav_reports), "own.reports",
                badgeCount = cleanupAlertBadgeCount,
                badgeColor = if (cleanupCriticalAlertBadgeCount > 0) AdminDesignTokens.Status.error else AdminDesignTokens.Status.warning
            ) {
                drawer.dismiss()
                showReports(focusCleanupTriage = true)
            }
            if (cleanupCriticalAlertBadgeCount > 0 && routeAllowed("own.reports")) {
                drawerItem(
                    content, getString(R.string.own_nav_critical_cleanup_alerts), "own.reports",
                    badgeCount = cleanupCriticalAlertBadgeCount,
                    badgeColor = AdminDesignTokens.Status.error
                ) {
                    drawer.dismiss()
                    showReports(focusCleanupTriage = true, focusCriticalAlerts = true)
                }
            }
        }
        if (routeAllowed("own.settings.root")) {
            drawerItem(content, getString(R.string.own_nav_settings), "own.settings.root") {
                drawer.dismiss()
                startActivity(Intent(this, SettingsControlCenterActivity::class.java)
                    .putExtra(SettingsControlCenterActivity.EXTRA_SCOPE, "own"))
            }
        }
        content.addView(android.view.View(this).apply {
            setBackgroundColor(palette.divider)
        }, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(18)
            bottomMargin = dp(14)
        })
        drawerItem(content, getString(R.string.own_nav_app_switcher), "own.navigation.app_switcher") {
            drawer.dismiss()
            startActivity(Intent(this, BusinessSectorActivity::class.java))
            finish()
        }
        drawerItem(content, getString(R.string.own_nav_sign_out), "own.session.sign_out", destructive = true) {
            drawer.dismiss()
            signOut()
        }
        scroll.addView(content)
        drawer.setContentView(scroll)
        drawer.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        drawer.setOnShowListener {
            drawer.window?.apply {
                setLayout(dp(312), WindowManager.LayoutParams.MATCH_PARENT)
                setGravity(Gravity.START)
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                attributes = attributes.apply { dimAmount = 0.42f }
            }
        }
        drawer.show()
        drawer.window?.setLayout(dp(312), WindowManager.LayoutParams.MATCH_PARENT)
        drawer.window?.setGravity(Gravity.START)
    }

    private fun drawerSection(parent: LinearLayout, title: String) {
        parent.addView(text(title, 10f, scopedPalette.textTertiary, true).apply {
            letterSpacing = .08f
            setPadding(dp(2), dp(10), 0, dp(7))
        })
    }

    private fun drawerItem(
        parent: LinearLayout,
        title: String,
        actionId: String,
        selected: Boolean = false,
        destructive: Boolean = false,
        badgeCount: Int = 0,
        badgeColor: Int = AdminDesignTokens.Status.warning,
        onClick: () -> Unit
    ) {
        if (!routeAllowed(actionId)) return
        val palette = scopedPalette
        val item = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
            setPadding(dp(12), 0, dp(10), 0)
            contentDescription = if (badgeCount > 0) getString(R.string.own_nav_reports_alert_badge, title, badgeCount) else title
            tag = actionId
            isClickable = true
            isFocusable = true
            background = android.util.TypedValue().let {
                val value = android.util.TypedValue()
                theme.resolveAttribute(android.R.attr.selectableItemBackground, value, true)
                if (value.resourceId != 0) getDrawable(value.resourceId) else ColorDrawable(Color.TRANSPARENT)
            }
            setOnClickListener { onClick() }
        }
        item.addView(TextView(this).apply {
            text = title
            textSize = 14f
            setTextColor(
                when {
                    destructive -> AdminDesignTokens.Status.error
                    selected -> palette.own
                    else -> palette.textPrimary
                }
            )
            typeface = if (selected) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, -1, 1f)
        })
        if (badgeCount > 0) {
            item.addView(TextView(this).apply {
                text = if (badgeCount > 99) "99+" else badgeCount.toString()
                textSize = 10f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                minWidth = dp(22)
                minHeight = dp(22)
                setPadding(dp(6), dp(2), dp(6), dp(2))
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(badgeColor)
                }
            }, LinearLayout.LayoutParams(-2, dp(22)))
        }
        parent.addView(item, LinearLayout.LayoutParams(-1, dp(AdminDesignTokens.Layout.touchTargetMinDp)))
    }

    private fun observeFeatureStates() {
        scope.launch { dashboardController.state.collect { dashboardView?.render(it) } }
        scope.launch { productController.state.collect { productView?.render(it) } }
        scope.launch { productVariantController.state.collect { productVariantView?.render(it) } }
        scope.launch { productPimController.state.collect { productPimView?.render(it) } }
        scope.launch { inventoryController.state.collect { inventoryView?.render(it) } }
        scope.launch { warehouseController.state.collect { warehouseView?.render(it) } }
        scope.launch { warehouseLocationController.state.collect { warehouseLocationView?.render(it) } }
        scope.launch { binStockController.state.collect { binStockView?.render(it) } }
        scope.launch { courierController.state.collect { courierView?.render(it) } }
        scope.launch { courierManifestController.state.collect { courierManifestView?.render(it) } }
        scope.launch { purchaseController.state.collect { purchaseView?.render(it) } }
        scope.launch { procurementController.state.collect { procurementView?.render(it) } }
        scope.launch { financeController.state.collect { financeView?.render(it); statementImportView?.render(it) } }
        scope.launch {
            accountingController.state.collect { state ->
                accountingView?.render(state)
                financeView?.setAccountingOptions(
                    accounts = state.accounts,
                    periods = state.periods,
                    loading = state.loading,
                    error = state.error
                )
            }
        }
        scope.launch { ordersController.state.collect { ordersView?.render(it) } }
        scope.launch { orderIntakeController.state.collect { orderIntakeView?.render(it) } }
        scope.launch { ordersController.state.collect { orderDetailView?.render(it) } }
        scope.launch { customerController.state.collect { customerView?.render(it) } }
        scope.launch { knowledgeBaseController.state.collect { knowledgeBaseView?.render(it) } }
        scope.launch { marketingController.state.collect { marketingView?.render(it) } }
        scope.launch { offerPolicyController.state.collect { offerPolicyView?.render(it) } }
        scope.launch {
            reportsController.state.collect { state ->
                reportsView?.render(state)
                cleanupAlertBadgeCount = state.cleanupAlertTriage?.unacknowledgedAlerts ?: 0
                cleanupCriticalAlertBadgeCount = state.cleanupAlertTriage?.criticalUnacknowledged ?: 0
            }
        }
    }

    private fun shareOwnReportDownloadUrl(downloadUrl: String) {
        runCatching {
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, downloadUrl)
                putExtra(Intent.EXTRA_SUBJECT, getString(R.string.own_reports_share_chooser))
            }
            startActivity(Intent.createChooser(shareIntent, getString(R.string.own_reports_share_chooser)))
        }.onFailure {
            notice.text = getString(R.string.own_reports_export_share_failed, it.message.orEmpty())
        }
    }

    private fun showReports(focusCleanupTriage: Boolean = false, focusCriticalAlerts: Boolean = false) {
        if (!routeAllowed("own.reports")) {
            notice.text = getString(R.string.own_reports_access_denied)
            return
        }
        body.removeAllViews()
        val showAuditHistory = AdminAccessPolicy.allows(authenticatedPrincipal(), AdminAction.MANAGE_SETTINGS)
        val view = OwnReportsView(this, object : OwnReportsView.Actions {
            override fun onBack() = showDashboard()
            override fun onLoad(fromDate: String, toDate: String) = reportsController.load(fromDate, toDate)
            override fun onExport(reason: String) = reportsController.export(reason)
            override fun onLoadExportHistory() = reportsController.loadExportHistory()
            override fun onShareExportLink(url: String) = shareOwnReportDownloadUrl(url)
            override fun onRefreshExportLink() = reportsController.refreshDownloadLink()
            override fun onLoadDeliveryHistory(exportId: String) = reportsController.loadDeliveryHistory(exportId)
            override fun onLoadCleanupHistory() = reportsController.loadCleanupHistory()
            override fun onLoadCleanupWorkerHealth() = reportsController.loadCleanupWorkerHealth()
            override fun onLoadCleanupAlerts() = reportsController.loadCleanupAlerts()
            override fun onFilterCleanupAlerts(
                acknowledgementFilter: String, severityFilter: String,
                fromDate: String?, toDate: String?, runStatusFilter: String
            ) = reportsController.loadCleanupAlerts(
                acknowledgementFilter, severityFilter, fromDate, toDate, runStatusFilter
            )
            override fun onAcknowledgeCleanupAlert(alertId: String, reason: String) =
                reportsController.acknowledgeCleanupAlert(alertId, reason)
            override fun onLoadCleanupAlertTriage() = reportsController.loadCleanupAlertTriage()
            override fun onOpenCleanupRun(runId: String) = reportsController.openCleanupRun(runId)
        }, showAuditHistory)
        reportsView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_reports)
        if (focusCleanupTriage) view.focusCleanupTriage()
        view.loadInitial()
        if (focusCriticalAlerts) {
            scope.launch {
                val loaded = reportsController.state.first { it.snapshot != null || it.error != null }
                if (loaded.snapshot != null) reportsController.loadCleanupAlerts("open", "critical")
            }
        }
    }

    private fun showDashboard() {
        if (!allowed(AdminAction.MANAGE_ORDERS) || !allowed(AdminAction.MANAGE_PRODUCTS)) return
        body.removeAllViews()
        val view = OwnDashboardView(this)
        dashboardView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_dashboard)
        dashboardController.load()
    }

    private fun showProducts() {
        if (!allowed(AdminAction.MANAGE_PRODUCTS)) return
        body.removeAllViews()
        val view = OwnProductCatalogView(this, object : OwnProductCatalogView.Actions {
            override fun onReload() = productController.load()
            override fun onSearch(query: String) = productController.search(query)
            override fun onFilterCategory(categoryId: String?) = productController.filterCategory(categoryId)
            override fun onFilterActive(value: String) = productController.filterActive(value)
            override fun onCreate() = productController.createNew()
            override fun onManageVariants(productId: String) = showProductVariants(productId)
            override fun onManagePim(productId: String) = showProductPim(productId)
            override fun onEdit(productId: String) {
                productController.state.value.products.firstOrNull { it.id == productId }
                    ?.let(productController::edit)
            }
            override fun onSetActive(productId: String, active: Boolean) {
                productController.state.value.products.firstOrNull { it.id == productId }
                    ?.let { productController.setActive(it, active) }
            }
            override fun onDraftChanged(draft: com.mmbazaar.admin.feature.ownbusiness.products.presentation.OwnProductDraft) =
                productController.updateDraft(draft)
            override fun onSelectImage() {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                }
                startActivityForResult(intent, REQUEST_PRODUCT_IMAGE)
            }
            override fun onSave() = productController.save()
            override fun onCancel() = productController.cancelEdit()
        })
        productView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_products)
        productController.load()
    }

    private fun showProductVariants(productId: String) {
        if (!allowed(AdminAction.MANAGE_PRODUCTS) || productId.isBlank()) return
        val product = productController.state.value.products.firstOrNull { it.id == productId } ?: return
        body.removeAllViews()
        val view = OwnProductVariantView(this, product.title, object : OwnProductVariantView.Actions {
            override fun onBack() = showProducts()
            override fun onReload() = productVariantController.load(productId)
            override fun onSave(variant: com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductVariant) =
                productVariantController.save(variant)
        })
        productVariantView = view
        view.bindProduct(productId)
        body.addView(view, fill())
        notice.text = "Own Business • ${product.title} • SKU ও ভ্যারিয়েন্ট"
        productVariantController.load(productId)
    }

    private fun showProductPim(productId: String) {
        if (!allowed(AdminAction.MANAGE_PRODUCTS) || productId.isBlank()) return
        val product = productController.state.value.products.firstOrNull { it.id == productId } ?: return
        body.removeAllViews()
        val view = OwnProductPimView(this, product.title, object : OwnProductPimView.Actions {
            override fun onBack() = showProducts()
            override fun onReload() = productPimController.load(productId)
            override fun onSaveDefinition(value: OwnProductAttributeDefinition) =
                productPimController.saveDefinition(value)
            override fun onSaveValues(values: Map<String, String>) =
                productPimController.saveValues(values)
            override fun onSaveTemplate(value: com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductAttributeTemplate) =
                productPimController.saveTemplate(value)
            override fun onSelectTemplateCategory(categoryId: String) =
                productPimController.loadTemplateCategory(categoryId)
            override fun onPreviewTemplateImpact(categoryId: String, requiredIds: List<String>) =
                productPimController.previewTemplateImpact(categoryId, requiredIds)
            override fun onLoadIncompleteProducts(categoryId: String, search: String, append: Boolean) =
                productPimController.loadIncompleteProducts(categoryId, search, append)
            override fun onBulkFillMissingAttribute(categoryId: String, attributeId: String, productIds: List<String>, value: String) =
                productPimController.bulkFillMissingAttribute(categoryId, attributeId, productIds, value)
            override fun onRefreshQueue(categoryId: String) = productPimController.loadQueue(categoryId)
            override fun onRetryQueueJob(categoryId: String, jobId: Long) =
                productPimController.retryQueueJob(categoryId, jobId)
            override fun onSelectCsvImport() {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/csv", "text/plain", "application/vnd.ms-excel"))
                }
                startActivityForResult(intent, REQUEST_OWN_PIM_CSV)
            }
            override fun onConfirmCsvImportMapping(categoryId: String, mapping: Map<String, String>) =
                productPimController.confirmCsvImportMapping(categoryId, mapping)
            override fun onExportCsvTemplate(categoryId: String, attributeKeys: List<String>) {
                val headers = (listOf("product_id", "variant_id", "variant_sku", "variant_barcode") + attributeKeys)
                    .distinct()
                pendingPimCsvTemplate = headers.joinToString(",") + "\n" +
                    headers.joinToString(",") { "" }
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "text/csv"
                    putExtra(Intent.EXTRA_TITLE, "own-pim-\${categoryId.take(12)}-template.csv")
                }
                startActivityForResult(intent, REQUEST_OWN_PIM_CSV_TEMPLATE)
            }
            override fun onApplyCsvImport(categoryId: String, mode: String) =
                productPimController.applyCsvImport(categoryId, mode)
            override fun onOpenCsvImportJob(categoryId: String, jobId: String) =
                productPimController.openCsvImportJob(categoryId, jobId)
            override fun onCorrectCsvImportRow(categoryId: String, jobId: String, rowNumber: Int, productId: String) =
                productPimController.correctCsvImportJobRow(categoryId, jobId, rowNumber, productId)
            override fun onLoadDuplicateCandidates(categoryId: String) =
                productPimController.loadOwnProductDuplicateCandidates(categoryId)
            override fun onSearchVariantIdentityCandidates(categoryId: String, query: String) =
                productPimController.searchOwnProductVariantIdentityCandidates(categoryId, query)
            override fun onPreviewOwnProductMerge(sourceProductId: String, targetProductId: String) =
                productPimController.previewOwnProductMerge(sourceProductId, targetProductId)
            override fun onMergeOwnProducts(sourceProductId: String, targetProductId: String, reason: String) =
                productPimController.mergeOwnProducts(sourceProductId, targetProductId, reason)
            override fun onExportCsvImportReport(fileName: String, csvContent: String) {
                pendingPimCsvReport = csvContent
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "text/csv"
                    putExtra(Intent.EXTRA_TITLE, fileName)
                }
                startActivityForResult(intent, REQUEST_OWN_PIM_CSV_REPORT)
            }
            override fun onArchiveCsvImportJob(categoryId: String, jobId: String, reason: String) =
                productPimController.archiveCsvImportJob(categoryId, jobId, reason)
            override fun onPreviewCsvCompensation(jobId: String) =
                productPimController.previewCsvImportCompensation(jobId)
            override fun onCompensateCsvImport(categoryId: String, jobId: String) =
                productPimController.compensateCsvImport(categoryId, jobId)
            override fun onRestoreCsvImportJob(categoryId: String, jobId: String) =
                productPimController.restoreCsvImportJob(categoryId, jobId)
            override fun onCancelCsvImportJob(categoryId: String, jobId: String) =
                productPimController.cancelCsvImportJob(categoryId, jobId)
            override fun onOpenIncompleteProduct(productId: String) {
                val product = productController.state.value.products.firstOrNull { it.id == productId }
                if (product == null) {
                    notice.text = "পণ্যটি catalogue list-এ পাওয়া যায়নি। Product list refresh করুন।"
                    return
                }
                showProducts()
                productController.edit(product)
            }
            override fun onSaveMedia(value: OwnProductMedia) =
                productPimController.saveMedia(value)
            override fun onOpenAsset(assetId: String) {
                productPimController.openMediaAsset(assetId) { access ->
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(android.net.Uri.parse(access.signedUrl), access.mimeType)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        })
                    } catch (_: android.content.ActivityNotFoundException) {
                        notice.text = "এই media type খোলার উপযুক্ত অ্যাপ পাওয়া যায়নি।"
                    }
                }
            }
            override fun onUploadAsset(mediaId: String) {
                pendingPimMediaId = mediaId
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/jpeg", "image/png", "image/webp", "video/mp4", "application/pdf"))
                }
                startActivityForResult(intent, REQUEST_PRODUCT_MEDIA)
            }
        })
        productPimView = view
        view.bindProduct(productId, product.categoryId)
        body.addView(view, fill())
        notice.text = "Own Business • ${product.title} • Product Information Management"
        productPimController.load(productId, product.categoryId)
    }

    private fun showInventory(refresh: Boolean = true) {
        if (!allowed(AdminAction.MANAGE_PRODUCTS)) return
        body.removeAllViews()
        val view = OwnInventoryView(this, object : OwnInventoryView.Actions {
            override fun onReload() = inventoryController.load()
            override fun onSearch(query: String) = inventoryController.search(query)
            override fun onMovementFiltersChanged(type: String, fromDate: String, toDate: String) =
                inventoryController.filterMovements(type, fromDate, toDate)
            override fun onAdjustStock(productId: String, binId: String, delta: String, reason: String) =
                inventoryController.adjustStock(productId, binId, delta, reason)
            override fun onLoadMoreMovements() = inventoryController.loadMoreMovements()
            override fun onLoadProductVariants(productId: String) = inventoryController.loadProductVariantReferences(productId)
            override fun onLoadReconciliation() = inventoryController.loadReconciliation()
            override fun onLoadReturnRecoveryReconciliation() = inventoryController.loadReturnRecoveryReconciliation()
            override fun onLoadBinTransferReconciliation() = inventoryController.loadBinTransferReconciliation()
            override fun onLoadGrnPurchaseBinReconciliation() = inventoryController.loadGrnPurchaseBinReconciliation()
            override fun onLoadMoreGrnPurchaseBinReconciliation() = inventoryController.loadMoreGrnPurchaseBinReconciliation()
            override fun onLoadMoreOrderStockReconciliation() = inventoryController.loadMoreOrderStockConsumptionReconciliation()
            override fun onOpenOrderDetail(orderId: String, productId: String, evidenceContext: String, autoResumed: Boolean): Unit {
                pendingInventoryEvidenceOrderId = null
                pendingInventoryEvidenceProductId = null
                showOrderDetail(orderId, productId, evidenceContext, autoResumed)
            }
            override fun onLoadOrderStockConsumptionReconciliation() = inventoryController.loadOrderStockConsumptionReconciliation()
            override fun onLoadStocktakeApplicationReconciliation() = inventoryController.loadStocktakeApplicationReconciliation()
            override fun onExportMovements(reason: String) {
                inventoryController.exportMovements(reason) { csv ->
                    pendingOwnInventoryExportCsv = csv
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "text/csv"
                        putExtra(Intent.EXTRA_TITLE, "own-inventory-movements.csv")
                    }
                    startActivityForResult(intent, REQUEST_OWN_INVENTORY_EXPORT)
                }
            }
        }, canManageOrders = allowed(AdminAction.MANAGE_ORDERS),
            pendingEvidenceOrderId = pendingInventoryEvidenceOrderId,
            pendingEvidenceProductId = pendingInventoryEvidenceProductId,
            retainedSnapshot = !refresh)
        inventoryView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_inventory)
        if (refresh) inventoryController.load() else view.render(inventoryController.state.value)
    }

    private fun showStocktake() {
        if (!allowed(AdminAction.MANAGE_PRODUCTS) || !routeAllowed("own.inventory.overview")) return
        body.removeAllViews()
        val view = OwnStocktakeView(this, object : OwnStocktakeView.Actions {
            override fun onLoadBins() = stocktakeController.loadBins()
            override fun onLoadHistory() = stocktakeController.loadHistory()
            override fun onLoadMoreHistory() = stocktakeController.loadMoreHistory()
            override fun onLoadMoreEvents() = stocktakeController.loadMoreEvents()
            override fun onStart(binId: String, purpose: String) = stocktakeController.start(binId, purpose)
            override fun onOpen(sessionId: String) = stocktakeController.open(sessionId)
            override fun onBlindCount(lineId: String, quantity: Int) = stocktakeController.submitBlindCount(lineId, quantity)
            override fun onRecount(lineId: String, quantity: Int) = stocktakeController.submitRecount(lineId, quantity)
            override fun onInvestigate(lineId: String, quantity: Int, reason: String) =
                stocktakeController.resolveInvestigation(lineId, quantity, reason)
            override fun onApprove(lineId: String, reason: String) = stocktakeController.approve(lineId, reason)
            override fun onApply(lineId: String) = stocktakeController.apply(lineId)
            override fun onRefreshStaleLine(lineId: String) = stocktakeController.refreshStaleLine(lineId)
            override fun onCancelSession(reason: String) = stocktakeController.cancelSession(reason)
        })
        stocktakeObserver?.cancel()
        stocktakeObserver = scope.launch { stocktakeController.state.collect { view.render(it) } }
        body.addView(view, fill())
        notice.text = "Own Business • Physical Stocktake"
        stocktakeController.loadBins()
        stocktakeController.loadHistory()
    }

    private fun showWarehouses() {
        if (!allowed(AdminAction.MANAGE_PRODUCTS)) return
        body.removeAllViews()
        val view = OwnWarehouseView(this, object : OwnWarehouseView.Actions {
            override fun onReload() = warehouseController.load()
            override fun onManageLocations(warehouseId: String) = showWarehouseLocations(warehouseId)
            override fun onLoadHistory(warehouseId: String) = warehouseController.loadHistory(warehouseId)
            override fun onSave(warehouseId: String?, draft: OwnWarehouseDraft) =
                warehouseController.save(warehouseId, draft)
            override fun onTransition(warehouseId: String, targetStatus: String, reason: String) =
                warehouseController.transitionStatus(warehouseId, targetStatus, reason)
        })
        warehouseView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_warehouse_title)
        warehouseController.load()
    }

    private fun showCourierManifests() {
        if (!allowed(AdminAction.MANAGE_ORDERS) || !routeAllowed("own.delivery.manifests")) return
        body.removeAllViews()
        val view = OwnCourierManifestView(this, object : OwnCourierManifestView.Actions {
            override fun reload() = courierManifestController.load()
            override fun create(
                courierId: String, routeCode: String, pickupScheduledAt: String,
                notes: String, shipmentIds: List<String>, reason: String
            ) = courierManifestController.create(
                courierId, routeCode, pickupScheduledAt, notes, shipmentIds, reason
            )
            override fun confirmPickup(
                manifest: com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierManifest,
                reference: String, reason: String
            ) = courierManifestController.confirmPickup(manifest, reference, reason)
        })
        courierManifestView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_courier_manifest_title)
        courierManifestController.load()
    }

    private fun showCouriers() {
        if (!allowed(AdminAction.MANAGE_ORDERS) || !routeAllowed("own.delivery.couriers")) return
        body.removeAllViews()
        val view = OwnCourierView(this, object : OwnCourierView.Actions {
            override fun onReload() = courierController.load()
            override fun onLoadPerformance() = courierController.loadPerformance()
            override fun onSaveCourier(courierId: String?, draft: OwnCourierDraft) =
                courierController.saveCourier(courierId, draft)
            override fun onTransitionCourier(courierId: String, targetStatus: String, reason: String) =
                courierController.transitionCourier(courierId, targetStatus, reason)
            override fun onSaveCoverage(courierId: String, coverageId: String?, draft: OwnCourierCoverageDraft) =
                courierController.saveCoverage(courierId, coverageId, draft)
            override fun onTransitionCoverage(courierId: String, coverageId: String, targetStatus: String, reason: String) =
                courierController.transitionCoverage(courierId, coverageId, targetStatus, reason)
        })
        courierView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_courier_title)
        courierController.load()
    }

    private fun showWarehouseLocations(warehouseId: String) {
        if (!allowed(AdminAction.MANAGE_PRODUCTS) || !routeAllowed("own.inventory.warehouse_locations")) return
        body.removeAllViews()
        val view = OwnWarehouseLocationView(this, object : OwnWarehouseLocationView.Actions {
            override fun onBack() = showWarehouses()
            override fun onManageBinStock(binId: String) = showBinStock(binId)
            override fun onReload() = warehouseLocationController.load(warehouseId)
            override fun onSave(locationId: String?, draft: OwnWarehouseLocationDraft) =
                warehouseLocationController.save(locationId, draft)
            override fun onTransition(locationId: String, targetStatus: String, reason: String) =
                warehouseLocationController.transitionStatus(locationId, targetStatus, reason)
            override fun onLoadHistory(locationId: String) = warehouseLocationController.loadHistory(locationId)
        })
        warehouseLocationView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_warehouse_location_title)
        warehouseLocationController.load(warehouseId)
    }

    private fun showBinStock(binId: String) {
        if (!allowed(AdminAction.MANAGE_PRODUCTS) || !routeAllowed("own.inventory.bin_stock")) return
        val warehouseId = binStockController.state.value.directory?.warehouseId
        body.removeAllViews()
        val view = OwnBinStockView(this, object : OwnBinStockView.Actions {
            override fun onBack() {
                val previousWarehouseId = binStockController.state.value.directory?.warehouseId ?: warehouseId
                if (previousWarehouseId != null) showWarehouseLocations(previousWarehouseId) else showWarehouses()
            }
            override fun onReload() = binStockController.load(binId)
            override fun onAllocate(productId: String, quantity: String, reason: String) =
                binStockController.allocate(productId, quantity, reason)
            override fun onRelease(productId: String, quantity: String, reason: String) =
                binStockController.release(productId, quantity, reason)
            override fun onTransfer(productId: String, destinationBinId: String, quantity: String, reason: String) =
                binStockController.transfer(productId, destinationBinId, quantity, reason)
            override fun onLoadHistory() = binStockController.loadHistory()
        })
        binStockView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_bin_stock_title)
        binStockController.load(binId)
    }

    private fun showPurchases() {
        if (!allowed(AdminAction.MANAGE_PRODUCTS)) return
        body.removeAllViews()
        val view = OwnPurchaseView(this, object : OwnPurchaseView.Actions {
            override fun onReload() = purchaseController.load()
            override fun onOpenProcurement() = showProcurement()
            override fun onSearch(query: String) = purchaseController.search(query)
            override fun onRecordPurchase(
                productId: String, quantity: String, unitCost: String,
                vendorName: String, invoiceRef: String, note: String
            ) = purchaseController.recordPurchase(
                productId, quantity, unitCost, vendorName, invoiceRef, note
            )
            override fun onLoadMoreHistory() = purchaseController.loadMoreHistory()
        })
        purchaseView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_purchases)
        purchaseController.load()
    }

    private fun showProcurement() {
        if (!allowed(AdminAction.MANAGE_PRODUCTS)) return
        body.removeAllViews()
        val view = OwnProcurementView(this, object : OwnProcurementView.Actions {
            override fun reload() = procurementController.load()
            override fun saveVendor(draft: OwnProcurementVendorDraft) = procurementController.saveVendor(draft)
            override fun transitionVendor(id: String, targetStatus: String, reason: String) =
                procurementController.transitionVendor(id, targetStatus, reason)
            override fun createRequisition(input: OwnProcurementRequisitionInput) =
                procurementController.createRequisition(input)
            override fun openRequisition(id: String) = procurementController.loadRequisitionDetail(id)
            override fun createRfq(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnProcurementRfqDraft) =
                procurementController.createRfq(input)
            override fun reviewRequisition(
                id: String, approved: Boolean,
                lines: List<com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnProcurementLineInput>,
                note: String
            ) = procurementController.reviewRequisition(id, approved, lines, note)
            override fun openRfq(id: String) {
                procurementController.loadRfqDetail(id)
                procurementController.loadQuotationComparison(id)
            }
            override fun recordQuotation(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnVendorQuotationInput) =
                procurementController.recordQuotation(input)
            override fun awardQuotation(quotationId: String, warehouseId: String, notes: String) =
                procurementController.awardQuotation(quotationId, warehouseId, notes)
            override fun openPurchaseOrder(id: String) = procurementController.loadPurchaseOrderDetail(id)
            override fun receivePurchaseOrder(
                id: String,
                lines: List<com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnProcurementReceiptLineInput>,
                reference: String,
                note: String
            ) = procurementController.receivePurchaseOrder(id, lines, reference, note)
            override fun openGoodsReceipt(id: String) = procurementController.loadGoodsReceiptDetail(id)
            override fun registerInvoice(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierInvoiceInput) =
                procurementController.registerInvoice(input)
            override fun loadMoreGoodsReceiptAuditEvents() = procurementController.loadMoreGoodsReceiptAuditEvents()
            override fun refreshGoodsReceiptAuditTimeline() = procurementController.refreshGoodsReceiptAuditTimeline()
            override fun inspectReceipt(
                id: String,
                lines: List<com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnProcurementInspectionLineInput>,
                binId: String?,
                note: String
            ) = procurementController.inspectReceipt(id, lines, binId, note)
            override fun openInvoice(id: String) = procurementController.loadSupplierInvoiceDetail(id)
            override fun reviewInvoice(id: String, approve: Boolean, reason: String) =
                procurementController.reviewInvoice(id, approve, reason)
            override fun recordInvoiceVariance(id: String, reason: String) =
                procurementController.recordInvoiceVariance(id, reason)
            override fun openPayable(id: String) = procurementController.loadSupplierPayableDetail(id)
            override fun recordPayablePayment(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierPayablePaymentInput) =
                procurementController.recordSupplierPayablePayment(input)
            override fun recordPayableCreditNote(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierPayableCreditNoteInput) =
                procurementController.recordSupplierPayableCreditNote(input)
            override fun refreshSupplierDiscrepancies() = procurementController.refreshSupplierDiscrepancies()
            override fun loadMoreSupplierDiscrepancies() = procurementController.loadMoreSupplierDiscrepancies()
            override fun createSupplierClaim(sourceType: String, sourceLineId: String, reason: String) =
                procurementController.createSupplierClaim(sourceType, sourceLineId, reason)
            override fun openSupplierClaim(id: String) = procurementController.openSupplierClaim(id)
            override fun transitionSupplierClaim(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierClaimTransitionInput) =
                procurementController.transitionSupplierClaim(input)
            override fun refreshSupplierClaims() = procurementController.refreshSupplierClaims()
            override fun loadMoreSupplierClaims() = procurementController.loadMoreSupplierClaims()
            override fun createSupplierDebitNote(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierDebitNoteCreateInput) =
                procurementController.createSupplierDebitNote(input)
            override fun openSupplierDebitNote(id: String) = procurementController.openSupplierDebitNote(id)
            override fun transitionSupplierDebitNote(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierDebitNoteTransitionInput) =
                procurementController.transitionSupplierDebitNote(input)
            override fun reconcileSupplierDebitNote(debitNoteId: String, payableId: String, supplierCreditNoteReference: String, reason: String) =
                procurementController.reconcileSupplierDebitNote(debitNoteId, payableId, supplierCreditNoteReference, reason)
            override fun refreshSupplierDebitNotes() = procurementController.refreshSupplierDebitNotes()
            override fun loadMoreSupplierDebitNotes() = procurementController.loadMoreSupplierDebitNotes()
            override fun createSupplierReturnCase(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierReturnCaseCreateInput) =
                procurementController.createSupplierReturnCase(input)
            override fun openSupplierReturnCase(id: String) = procurementController.openSupplierReturnCase(id)
            override fun transitionSupplierReturnCase(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierReturnCaseTransitionInput) =
                procurementController.transitionSupplierReturnCase(input)
            override fun refreshSupplierReturnCases() = procurementController.refreshSupplierReturnCases()
            override fun loadMoreSupplierReturnCases() = procurementController.loadMoreSupplierReturnCases()
            override fun createSupplierReplacementShipment(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierReplacementShipmentCreateInput) =
                procurementController.createSupplierReplacementShipment(input)
            override fun openSupplierReplacementShipment(id: String) = procurementController.openSupplierReplacementShipment(id)
            override fun transitionSupplierReplacementShipment(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierReplacementShipmentTransitionInput) =
                procurementController.transitionSupplierReplacementShipment(input)
            override fun recordSupplierReplacementReceipt(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierReplacementReceiptInput) =
                procurementController.recordSupplierReplacementReceipt(input)
            override fun inspectSupplierReplacementShipment(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierReplacementInspectionInput) =
                procurementController.inspectSupplierReplacementShipment(input)
            override fun postSupplierReplacementToStock(input: com.mmbazaar.admin.feature.ownbusiness.purchases.domain.OwnSupplierReplacementStockPostInput) =
                procurementController.postSupplierReplacementToStock(input)
            override fun refreshSupplierReplacementShipments() = procurementController.refreshSupplierReplacementShipments()
            override fun loadMoreSupplierReplacementShipments() = procurementController.loadMoreSupplierReplacementShipments()
            override fun loadMorePayableEvents() = procurementController.loadMoreSupplierPayableEvents()
            override fun loadMoreRequisitionTimeline() = procurementController.loadMoreRequisitionTimeline()
            override fun backToPurchases() = showPurchases()
        })
        procurementView = view
        body.addView(view, fill())
        notice.text = "Own Business procurement • vendors, requisitions and receiving"
        procurementController.load()
    }

    private fun showOrders() {
        if (!allowed(AdminAction.MANAGE_ORDERS)) return
        body.removeAllViews()
        val view = OwnOrdersView(this, object : OwnOrdersView.Actions {
            override fun reload() = ordersController.load()
            override fun search(query: String) = ordersController.search(query)
            override fun filterStatus(status: String) = ordersController.filterStatus(status)
            override fun loadMore() = ordersController.loadMore()
            override fun reserveStock(orderId: String) = ordersController.reserveStock(orderId)
            override fun releaseStock(orderId: String, reason: String) =
                ordersController.releaseStock(orderId, reason)
            override fun consumeStock(orderId: String, assignments: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBinAssignment>) =
                ordersController.consumeStock(orderId, assignments)
            override fun loadStockSnapshot(orderId: String) = ordersController.loadStockSnapshot(orderId)
            override fun loadLifecycle(orderId: String) = ordersController.loadLifecycle(orderId)
            override fun transitionStatus(orderId: String, nextStatus: String, reason: String) =
                ordersController.transitionStatus(orderId, nextStatus, reason)
            override fun createOrder() = showOrderIntake()
            override fun openOrderDetail(orderId: String) = showOrderDetail(orderId)
            override fun loadOrderOperations(orderId: String) = ordersController.loadOrderOperations(orderId)
            override fun updateOrderOperations(
                orderId: String, assigneeId: String?, assignToMe: Boolean, priority: String,
                tags: List<String>, expectedVersion: Long, reason: String
            ) = ordersController.updateOrderOperations(
                orderId, assigneeId, assignToMe, priority, tags, expectedVersion, reason
            )
            override fun addOrderInternalNote(orderId: String, note: String) =
                ordersController.addOrderInternalNote(orderId, note)
            override fun loadOrderSlaQueue(filter: String) = ordersController.loadOrderSlaQueue(filter)
            override fun loadOrderSla(orderId: String) = ordersController.loadOrderSla(orderId)
            override fun setOrderSla(orderId: String, dueAt: String, expectedVersion: Long, reason: String) =
                ordersController.setOrderSla(orderId, dueAt, expectedVersion, reason)
            override fun escalateOrderSla(orderId: String, expectedVersion: Long, reason: String) =
                ordersController.escalateOrderSla(orderId, expectedVersion, reason)
            override fun resolveOrderSla(orderId: String, resolved: Boolean, expectedVersion: Long, reason: String) =
                ordersController.resolveOrderSla(orderId, resolved, expectedVersion, reason)
            override fun selectOrderForBulk(orderId: String, selected: Boolean) =
                ordersController.selectOrderForBulk(orderId, selected)
            override fun clearBulkSelection() = ordersController.clearBulkSelection()
            override fun previewBulkOperation(action: String, payload: Map<String, String>) =
                ordersController.previewBulkOperation(action, payload)
            override fun applyBulkOperation(jobId: String) = ordersController.applyBulkOperation(jobId)
            override fun openBulkOperationJob(jobId: String) = ordersController.openBulkOperationJob(jobId)
            override fun exportBulkOperationJob(jobId: String) {
                ordersController.exportBulkOperationJob(jobId) { csv ->
                    pendingOwnOrderExportCsv = csv
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "text/csv"
                        putExtra(Intent.EXTRA_TITLE, "own-oms-bulk-${jobId.take(12)}-audit.csv")
                    }
                    startActivityForResult(intent, REQUEST_OWN_ORDER_EXPORT)
                }
            }
            override fun loadOrderAttachments(orderId: String) = ordersController.loadOrderAttachments(orderId)
            override fun selectOrderAttachment(orderId: String) {
                pendingOrderAttachmentOrderId = orderId
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/jpeg", "image/png", "application/pdf", "text/plain"))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivityForResult(intent, REQUEST_OWN_ORDER_ATTACHMENT_UPLOAD)
            }
            override fun downloadOrderAttachment(attachmentId: String) {
                ordersController.downloadOrderAttachment(attachmentId) { download ->
                    pendingOrderAttachmentDownload = download
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = download.mimeType
                        putExtra(Intent.EXTRA_TITLE, download.fileName)
                    }
                    startActivityForResult(intent, REQUEST_OWN_ORDER_ATTACHMENT_DOWNLOAD)
                }
            }
            override fun exportOrders(
                status: String, from: String?, to: String?, columns: List<String>,
                includePii: Boolean, reason: String
            ) {
                ordersController.exportOwnOrders(status, from, to, columns, includePii, reason) { csv ->
                    pendingOwnOrderExportCsv = csv
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "text/csv"
                        putExtra(Intent.EXTRA_TITLE, "own-orders-report.csv")
                    }
                    startActivityForResult(intent, REQUEST_OWN_ORDER_EXPORT)
                }
            }
            override fun filterPriority(priority: String) = ordersController.filterPriority(priority)
            override fun filterSla(slaFilter: String) = ordersController.filterSla(slaFilter)
            override fun setAssignedToMeOnly(enabled: Boolean) = ordersController.setAssignedToMeOnly(enabled)
            override fun loadSavedOrderViews() = ordersController.loadSavedOrderViews()
            override fun saveCurrentOrderView(name: String) = ordersController.saveCurrentOrderView(name)
            override fun deleteSavedOrderView(viewId: String) = ordersController.deleteSavedOrderView(viewId)
            override fun applySavedOrderView(view: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderSavedView) =
                ordersController.applySavedOrderView(view)
            override fun loadDeliveryExceptions(query: String, outcome: String) =
                ordersController.loadDeliveryExceptions(query, outcome)
            override fun loadMoreDeliveryExceptions() = ordersController.loadMoreDeliveryExceptions()
        }, canConsumeStock = allowed(AdminAction.MANAGE_PRODUCTS),
            canCreateOrder = allowed(AdminAction.MANAGE_PRODUCTS))
        ordersView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_orders)
        ordersController.load()
    }

    private fun showOrderIntake() {
        if (!allowed(AdminAction.MANAGE_ORDERS) || !allowed(AdminAction.MANAGE_PRODUCTS)) return
        body.removeAllViews()
        val view = OwnOrderIntakeView(this, object : OwnOrderIntakeView.Actions {
            override fun loadProducts() = orderIntakeController.loadProducts()
            override fun addLine(productId: String, quantity: String) =
                orderIntakeController.addLine(productId, quantity)
            override fun removeLine(productId: String) =
                orderIntakeController.removeLine(productId)
            override fun submit(
                customerName: String,
                phone: String,
                address: String,
                deliveryDistrict: String,
                deliveryArea: String,
                deliveryPostalCode: String,
                notes: String,
                paymentMethod: String
            ) = orderIntakeController.submit(
                customerName, phone, address, deliveryDistrict, deliveryArea, deliveryPostalCode,
                notes, paymentMethod
            )
            override fun cancel() {
                orderIntakeController.clearResult()
                showOrders()
            }
        })
        orderIntakeView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_order_intake)
        orderIntakeController.loadProducts()
    }

    private fun showOrderDetail(orderId: String, focusProductId: String? = null, evidenceContext: String? = null, evidenceAutoResumed: Boolean = false) {
        if (!allowed(AdminAction.MANAGE_ORDERS) || orderId.isBlank()) return
        if (allowed(AdminAction.MANAGE_PRODUCTS)) ordersController.loadActiveBins()
        if (courierController.state.value.couriers.isEmpty()) courierController.load()
        body.removeAllViews()
        val view = OwnOrderDetailView(
            context = this,
            orderId = orderId,
            canManageProducts = allowed(AdminAction.MANAGE_PRODUCTS),
            canManageFinance = allowed(AdminAction.MANAGE_FINANCE),
            courierDirectory = { courierController.state.value.couriers },
            focusProductId = focusProductId,
            evidenceContext = evidenceContext,
            evidenceAutoResumed = evidenceAutoResumed,
            actions = object : OwnOrderDetailView.Actions {
                override fun back() = showOrders()
                override fun retryActiveBins() = ordersController.loadActiveBins()
                override fun refreshInventoryReconciliation() {
                    pendingInventoryEvidenceOrderId = orderId
                    pendingInventoryEvidenceProductId = focusProductId
                    showInventory()
                }
                override fun returnToInventoryReconciliation() {
                    pendingInventoryEvidenceOrderId = orderId
                    pendingInventoryEvidenceProductId = focusProductId
                    showInventory(refresh = false)
                }
                override fun reload(orderId: String) = ordersController.loadOrderDetail(orderId)
                override fun recordOrderAttributionTouch(
                    orderId: String,
                    draft: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttributionTouchDraft
                ) = ordersController.recordOrderAttributionTouch(orderId, draft)
                override fun loadOrderAttachments(orderId: String) = ordersController.loadOrderAttachments(orderId)
                override fun downloadOrderAttachment(attachmentId: String) {
                    ordersController.downloadOrderAttachment(attachmentId) { download ->
                        pendingOrderAttachmentDownload = download
                        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = download.mimeType
                            putExtra(Intent.EXTRA_TITLE, download.fileName)
                        }
                        startActivityForResult(intent, REQUEST_OWN_ORDER_ATTACHMENT_DOWNLOAD)
                    }
                }
                override fun previewOrderAttachment(
                    attachmentId: String,
                    onPreviewed: (com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttachmentDownload) -> Unit
                ) {
                    ordersController.downloadOrderAttachment(attachmentId, onPreviewed)
                }
                override fun reserveStock(orderId: String) = ordersController.reserveStock(orderId)
                override fun releaseStock(orderId: String, reason: String) =
                    ordersController.releaseStock(orderId, reason)
                override fun consumeStock(orderId: String, assignments: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBinAssignment>) =
                    ordersController.consumeStock(orderId, assignments)
                override fun transitionStatus(orderId: String, nextStatus: String, reason: String) =
                    ordersController.transitionStatus(orderId, nextStatus, reason)
                override fun startPicking(orderId: String) = ordersController.startPicking(orderId)
                override fun updatePickedQuantity(
                    orderId: String, orderItemId: String, quantity: Int, reason: String
                ) = ordersController.updatePickedQuantity(orderId, orderItemId, quantity, reason)
                override fun updatePackCheck(
                    orderId: String, checkKey: String, checked: Boolean, note: String
                ) = ordersController.updatePackCheck(orderId, checkKey, checked, note)
                override fun recordQc(orderId: String, passed: Boolean, reason: String) =
                    ordersController.recordQc(orderId, passed, reason)
                override fun completePacking(orderId: String, reason: String) =
                    ordersController.completePacking(orderId, reason)
                override fun saveShipment(
                    orderId: String,
                    draft: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentDraft
                ) = ordersController.saveShipment(orderId, draft)
                override fun dispatchShipment(
                    orderId: String, reason: String, evidenceReference: String
                ) = ordersController.dispatchShipment(orderId, reason, evidenceReference)
                override fun recordDeliveryAttempt(
                    orderId: String,
                    outcome: String,
                    recipientName: String,
                    receiverPhone: String,
                    evidenceReference: String,
                    note: String,
                    reason: String
                ) = ordersController.recordDeliveryAttempt(
                    orderId, outcome, recipientName, receiverPhone,
                    evidenceReference, note, reason
                )
                override fun recordTrackingEvent(
                    orderId: String, eventType: String, location: String, description: String
                ) = ordersController.recordShipmentTrackingEvent(orderId, eventType, location, description)
                override fun createCourierClaim(
                    orderId: String, claimType: String, requestedAmount: java.math.BigDecimal,
                    currencyCode: String, reason: String, evidenceAttachmentIds: List<String>
                ) = ordersController.createCourierClaim(
                    orderId, claimType, requestedAmount, currencyCode, reason, evidenceAttachmentIds
                )
                override fun transitionCourierClaim(
                    orderId: String, claimId: String, targetStatus: String,
                    approvedAmount: java.math.BigDecimal?, decisionNote: String
                ) = ordersController.transitionCourierClaim(
                    orderId, claimId, targetStatus, approvedAmount, decisionNote
                )
                override fun recordCourierClaimRecovery(
                    orderId: String, claimId: String, amount: java.math.BigDecimal,
                    reference: String, reason: String
                ) = ordersController.recordCourierClaimRecovery(orderId, claimId, amount, reference, reason)
                override fun updateDeliveryDestination(
                    orderId: String, district: String, area: String, postalCode: String, reason: String
                ) = ordersController.updateOrderDeliveryDestination(orderId, district, area, postalCode, reason)
                override fun addShipmentPackages(
                    orderId: String,
                    packages: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft>,
                    reason: String
                ) = ordersController.addShipmentPackages(orderId, packages, reason)
                override fun recordPackageTrackingEvent(
                    orderId: String, packageId: String, expectedPackageVersion: Long,
                    eventType: String, location: String, description: String, occurredAt: String
                ) = ordersController.recordPackageTrackingEvent(
                    orderId, packageId, expectedPackageVersion, eventType, location, description, occurredAt
                )
                override fun recordPackageDeliveryAttempt(
                    orderId: String, packageId: String, expectedPackageVersion: Long,
                    outcome: String, recipientName: String, receiverPhone: String,
                    evidenceReference: String, note: String, reason: String
                ) = ordersController.recordPackageDeliveryAttempt(
                    orderId, packageId, expectedPackageVersion, outcome, recipientName,
                    receiverPhone, evidenceReference, note, reason
                )
                override fun setShipmentPackageContents(
                    orderId: String, packageId: String,
                    items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageContentDraft>,
                    reason: String
                ) = ordersController.setShipmentPackageContents(orderId, packageId, items, reason)
                override fun createPackageRtoReturn(
                    orderId: String, packageId: String, expectedPackageVersion: Long,
                    reason: String, evidenceReference: String
                ) = ordersController.createPackageRtoReturn(
                    orderId, packageId, expectedPackageVersion, reason, evidenceReference
                )
                override fun createPackageRtoReattempt(
                    orderId: String, packageId: String, expectedPackageVersion: Long,
                    trackingReference: String, routeCode: String, pickupScheduledAt: String,
                    notes: String, reason: String
                ) = ordersController.createPackageRtoReattempt(
                    orderId, packageId, expectedPackageVersion, trackingReference,
                    routeCode, pickupScheduledAt, notes, reason
                )
                override fun recordPackageRtoReattemptTrackingEvent(
                    orderId: String, reattemptId: String, expectedVersion: Long,
                    eventType: String, location: String, description: String, occurredAt: String
                ) = ordersController.recordPackageRtoReattemptTrackingEvent(
                    orderId, reattemptId, expectedVersion, eventType, location, description, occurredAt
                )
                override fun dispatchPackageRtoReattempt(
                    orderId: String, reattemptId: String, expectedVersion: Long,
                    dispatchReference: String, reason: String
                ) = ordersController.dispatchPackageRtoReattempt(
                    orderId, reattemptId, expectedVersion, dispatchReference, reason
                )
                override fun recordPackageRtoReattemptAttempt(
                    orderId: String, reattemptId: String, expectedVersion: Long, outcome: String,
                    recipientName: String, receiverPhone: String, evidenceReference: String, note: String, reason: String
                ) = ordersController.recordPackageRtoReattemptAttempt(
                    orderId, reattemptId, expectedVersion, outcome,
                    recipientName, receiverPhone, evidenceReference, note, reason
                )
                override fun cancelOrder(orderId: String, reason: String) =
                    ordersController.cancelOrder(orderId, reason)
                override fun receiveStockRecovery(
                    orderId: String,
                    source: String,
                    reason: String,
                    evidenceReference: String,
                    items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryLineRequest>
                ) = ordersController.receiveStockRecovery(
                    orderId, source, reason, evidenceReference, items
                )
                override fun createCustomerReturn(
                    orderId: String,
                    reason: String,
                    evidenceReference: String,
                    items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLineRequest>,
                    evidenceAttachmentIds: List<String>
                ) = ordersController.createCustomerReturn(
                    orderId, reason, evidenceReference, items, evidenceAttachmentIds
                )
                override fun createCustomerReturnLogistics(
                    orderId: String,
                    method: String,
                    reason: String,
                    items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLineRequest>
                ) = ordersController.createCustomerReturnLogistics(orderId, method, reason, items)
                override fun transitionCustomerReturnLogistics(
                    orderId: String,
                    request: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLogisticsRequest,
                    targetStatus: String,
                    carrierName: String,
                    trackingReference: String,
                    pickupScheduledAt: String,
                    warehouseReceiptReference: String,
                    reason: String
                ) = ordersController.transitionCustomerReturnLogistics(
                    orderId, request, targetStatus, carrierName, trackingReference,
                    pickupScheduledAt, warehouseReceiptReference, reason
                )
                override fun recordCustomerReturnQc(
                    returnId: String,
                    items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnQcLineRequest>
                ) = ordersController.recordCustomerReturnQc(returnId, items)
                override fun loadRefundEligibility(orderId: String) =
                    ordersController.loadRefundEligibility(orderId)
                override fun requestCustomerRefundApproval(
                    orderId: String,
                    returnId: String,
                    collectionId: String,
                    amount: java.math.BigDecimal,
                    paymentChannel: String,
                    method: String,
                    reason: String,
                    itemAllocations: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApprovalItemAllocation>,
                    deliveryRefundAmount: java.math.BigDecimal,
                    feeRefundAmount: java.math.BigDecimal,
                    otherAdjustmentAmount: java.math.BigDecimal,
                    allocationReason: String
                ) = ordersController.requestCustomerRefundApproval(
                    orderId, returnId, collectionId, amount, paymentChannel, method, reason,
                    itemAllocations, deliveryRefundAmount, feeRefundAmount, otherAdjustmentAmount, allocationReason
                )
                override fun decideCustomerRefundApproval(
                    orderId: String,
                    approval: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerRefundApproval,
                    decision: String,
                    reason: String
                ) = ordersController.decideCustomerRefundApproval(orderId, approval, decision, reason)
                override fun recordCustomerRefund(
                    orderId: String,
                    approvalRequestId: String,
                    returnId: String,
                    collectionId: String,
                    amount: java.math.BigDecimal,
                    paymentChannel: String,
                    method: String,
                    transactionReference: String,
                    reason: String
                ) = ordersController.recordCustomerRefund(
                    orderId, approvalRequestId, returnId, collectionId, amount,
                    paymentChannel, method, transactionReference, reason
                )
                override fun exportRefundApprovalAudit(
                    orderId: String,
                    from: String?,
                    to: String?,
                    reason: String
                ) {
                    ordersController.exportRefundApprovalAudit(orderId, from, to, reason) { csv ->
                        pendingOwnOrderExportCsv = csv
                        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "text/csv"
                            putExtra(Intent.EXTRA_TITLE, "own-refund-approval-audit.csv")
                        }
                        startActivityForResult(intent, REQUEST_OWN_ORDER_EXPORT)
                    }
                }
                override fun recordCustomerCollection(
                    orderId: String, amount: String, paymentChannel: String, method: String,
                    transactionReference: String, note: String
                ) = ordersController.recordCustomerCollection(
                    orderId, amount, paymentChannel, method, transactionReference, note
                )
                override fun createAccountingJournal(
                    context: com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.OwnJournalSourceContext
                ) {
                    if (!allowed(AdminAction.MANAGE_FINANCE)) return
                    accountingController.prepareJournalSource(context)
                    showAccounting()
                }
            }
        )
        orderDetailView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_order_detail, orderId)
    }

    private fun showCustomers() {
        if (!allowed(AdminAction.MANAGE_ORDERS)) return
        body.removeAllViews()
        val view = OwnCustomerView(this, object : OwnCustomerView.Actions {
            override fun reload() = customerController.load()
            override fun search(value: String) = customerController.search(value)
            override fun loadMore() = customerController.loadMore()
            override fun openProfile(customerKey: String) = customerController.openProfile(customerKey)
            override fun saveProfile(customerKey: String, name: String, email: String, language: String, notes: String) =
                customerController.saveProfile(customerKey, name, email, language, notes)
            override fun saveAddress(
                customerKey: String,
                draft: com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerAddressDraft
            ) = customerController.saveAddress(customerKey, draft)
            override fun archiveAddress(addressId: String, reason: String) =
                customerController.archiveAddress(addressId, reason)
            override fun recordConsent(
                customerKey: String, channel: String, granted: Boolean, source: String, evidence: String
            ) = customerController.recordConsent(customerKey, channel, granted, source, evidence)
            override fun createSupportTicket(
                customerKey: String, category: String, priority: String, subject: String,
                description: String, orderId: String, slaTargetAt: String?
            ) = customerController.createSupportTicket(customerKey, category, priority, subject, description, orderId, slaTargetAt)
            override fun openTicket(id: String) = customerController.openTicket(id)
            override fun recordSupportTicketCallAttempt(
                ticketId: String, outcome: String, durationSeconds: Int, followUpAt: String?, note: String
            ) = customerController.recordSupportTicketCallAttempt(
                ticketId, outcome, durationSeconds, followUpAt, note
            )
            override fun updateTicket(id: String, status: String, assignedTo: String?, slaTargetAt: String?, reason: String) =
                customerController.updateSupportTicket(id, status, assignedTo, slaTargetAt, reason)
            override fun createPrivacyRequest(customerKey: String, type: String, reason: String) =
                customerController.createPrivacyRequest(customerKey, type, reason)
            override fun loadPrivacyRequests() = customerController.loadPrivacyRequests()
            override fun reviewPrivacyRequest(id: String, decision: String, reason: String) =
                customerController.reviewPrivacyRequest(id, decision, reason)
            override fun exportCustomerData(requestId: String) = customerController.exportCustomerData(requestId)
            override fun createResponseTemplate(code: String, title: String, category: String, locale: String, body: String) =
                customerController.createResponseTemplate(code, title, category, locale, body)
            override fun loadResponseTemplates() = customerController.loadResponseTemplates()
            override fun reviewResponseTemplate(id: String, approve: Boolean, reason: String) =
                customerController.reviewResponseTemplate(id, approve, reason)
            override fun addTicketMessage(
                id: String, visibility: String, body: String, templateId: String?, channel: String
            ) = customerController.addTicketMessage(id, visibility, body, templateId, channel)
            override fun retrySupportNotification(outboxId: String, reason: String) =
                customerController.retrySupportNotification(outboxId, reason)
            override fun loadSupportNotificationQueue() = customerController.loadSupportNotificationQueue()
            override fun escalateTicket(id: String, reason: String) = customerController.escalateTicket(id, reason)
            override fun loadFeedback() = customerController.loadFeedback()
            override fun recordFeedback(
                customerKey: String, rating: Int, comment: String, source: String, orderId: String, productId: String
            ) = customerController.recordFeedback(customerKey, rating, comment, source, orderId, productId)
            override fun reviewFeedback(id: String, approve: Boolean, reason: String) =
                customerController.reviewFeedback(id, approve, reason)
            override fun requestCustomerMerge(sourceKey: String, targetKey: String, reason: String) =
                customerController.requestCustomerMerge(sourceKey, targetKey, reason)
            override fun loadMergeRequests() = customerController.loadMergeRequests()
            override fun reviewCustomerMerge(
                id: String, expectedVersion: Long, approve: Boolean, reason: String, resolutionJson: String
            ) = customerController.reviewCustomerMerge(id, expectedVersion, approve, reason, resolutionJson)
        })
        customerView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_customers)
        customerController.load()
    }

    private fun showKnowledgeBase() {
        if (!allowed(AdminAction.MANAGE_ORDERS) || !routeAllowed("own.knowledge_base")) return
        body.removeAllViews()
        val view = OwnKnowledgeBaseView(this, object : OwnKnowledgeBaseView.Actions {
            override fun reload() = knowledgeBaseController.load()
            override fun search(query: String) = knowledgeBaseController.searchDebounced(query)
            override fun filter(type: String, audience: String, locale: String, status: String) =
                knowledgeBaseController.filter(articleType = type, audience = audience, locale = locale, status = status)
            override fun loadMore() = knowledgeBaseController.loadMore()
            override fun open(articleId: String) = knowledgeBaseController.open(articleId)
            override fun save(articleId: String?, expectedVersion: Long?, draft: OwnKnowledgeArticleDraft) =
                knowledgeBaseController.save(articleId, expectedVersion, draft)
            override fun transition(action: String, reason: String) = knowledgeBaseController.transition(action, reason)
            override fun clearSelection() = knowledgeBaseController.clearSelection()
        })
        knowledgeBaseView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_knowledge_base)
        knowledgeBaseController.load()
    }

    private fun showMarketing() {
        if (!allowed(AdminAction.MANAGE_ORDERS) || !allowed(AdminAction.MANAGE_PRODUCTS) || !routeAllowed("own.marketing.campaigns")) return
        body.removeAllViews()
        val view = OwnMarketingView(this, object : OwnMarketingView.Actions {
            override fun reload() = marketingController.load()
            override fun search(query: String) = marketingController.search(query)
            override fun filter(status: String) = marketingController.filter(status)
            override fun loadMore() = marketingController.loadMore()
            override fun open(campaignId: String) = marketingController.open(campaignId)
            override fun save(
                campaignId: String?, expectedVersion: Long?, draft: OwnMarketingCampaignDraft
            ) = marketingController.save(campaignId, expectedVersion, draft)
            override fun transition(action: String, reason: String) = marketingController.transition(action, reason)
            override fun saveCreative(
                campaignId: String, creativeId: String?, expectedVersion: Long?, draft: OwnMarketingCreativeAssetDraft
            ) = marketingController.saveCreative(campaignId, creativeId, expectedVersion, draft)
            override fun transitionCreative(
                campaignId: String, creativeId: String, expectedVersion: Long, action: String, reason: String
            ) = marketingController.transitionCreative(campaignId, creativeId, expectedVersion, action, reason)
            override fun loadLaunchProductOptions() = marketingController.loadLaunchProductOptions()
            override fun linkProduct(campaignId: String, productId: String, reason: String) =
                marketingController.linkProduct(campaignId, productId, reason)
            override fun refreshLaunchChecklist(
                campaignId: String, launchProductId: String, expectedVersion: Long, reason: String
            ) = marketingController.refreshLaunchChecklist(campaignId, launchProductId, expectedVersion, reason)
            override fun clearSelection() = marketingController.clearSelection()
        })
        val policyView = OwnOfferPolicyView(this, object : OwnOfferPolicyView.Actions {
            override fun reload() = offerPolicyController.load()
            override fun filter(kind: String) = offerPolicyController.filter(kind)
            override fun search(query: String) = offerPolicyController.search(query)
            override fun open(id: String) = offerPolicyController.open(id)
            override fun save(
                id: String?, version: Long?, kind: String, name: String, code: String?,
                policy: org.json.JSONObject, reason: String
            ) = offerPolicyController.save(id, version, OwnOfferPolicyDraft(kind, name, code, policy, reason))
            override fun transition(action: String, reason: String) = offerPolicyController.transition(action, reason)
            override fun previewCoupon(
                code: String, channel: String,
                items: List<com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreviewLine>
            ) = offerPolicyController.previewCoupon(code, channel, items)
            override fun previewReferralLoyalty(policyId: String, customerKey: String) =
                offerPolicyController.previewReferralLoyalty(policyId, customerKey)
            override fun recordCustomerContactVerification(draft: OwnCustomerContactVerificationDraft) =
                offerPolicyController.recordCustomerContactVerification(draft)
            override fun recordReferralAttribution(draft: OwnReferralAttributionDraft) =
                offerPolicyController.recordReferralAttribution(draft)
            override fun reloadRepeatPurchasePolicies() = offerPolicyController.loadRepeatPurchasePolicies()
            override fun selectRepeatPurchasePolicy(policyId: String) = offerPolicyController.selectRepeatPurchasePolicy(policyId)
            override fun saveRepeatPurchasePolicy(policyId: String?, expectedVersion: Long?, draft: OwnRepeatPurchaseReminderDraft) =
                offerPolicyController.saveRepeatPurchasePolicy(policyId, expectedVersion, draft)
            override fun transitionRepeatPurchasePolicy(action: String, reason: String) =
                offerPolicyController.transitionRepeatPurchasePolicy(action, reason)
            override fun previewRepeatPurchaseReminder(policyId: String, customerKey: String, channel: String) =
                offerPolicyController.previewRepeatPurchaseReminder(policyId, customerKey, channel)
            override fun reloadStaleOrderFollowupPolicies() = offerPolicyController.loadStaleOrderFollowupPolicies()
            override fun selectStaleOrderFollowupPolicy(policyId: String) =
                offerPolicyController.selectStaleOrderFollowupPolicy(policyId)
            override fun saveStaleOrderFollowupPolicy(
                policyId: String?, expectedVersion: Long?, draft: OwnStaleOrderFollowupDraft
            ) = offerPolicyController.saveStaleOrderFollowupPolicy(policyId, expectedVersion, draft)
            override fun transitionStaleOrderFollowupPolicy(action: String, reason: String) =
                offerPolicyController.transitionStaleOrderFollowupPolicy(action, reason)
            override fun previewStaleOrderFollowup(policyId: String, customerKey: String, channel: String) =
                offerPolicyController.previewStaleOrderFollowup(policyId, customerKey, channel)
            override fun clearSelection() = offerPolicyController.clearSelection()
        })
        view.attachOfferPolicySection(policyView)
        marketingView = view
        offerPolicyView = policyView
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_marketing)
        marketingController.load()
        offerPolicyController.load()
    }

    private fun showFinance() {
        if (!allowed(AdminAction.MANAGE_FINANCE)) return
        costBaselineObserver?.cancel()
        costBaselineObserver = null
        body.removeAllViews()
        val view = OwnFinanceView(this, object : OwnFinanceView.Actions {
            override fun reload() = financeController.load()
            override fun openAccounting() = showAccounting()
            override fun openCostBaseline() = showCostBaseline()
            override fun search(value: String) = financeController.search(value)
            override fun searchCollections(value: String) = financeController.searchCollections(value)
            override fun add(title: String, amount: String) = financeController.addExpense(title, amount)
            override fun openExpenseLifecycle(expenseId: String) = financeController.loadExpenseLifecycle(expenseId)
            override fun submitExpense(expenseId: String, reason: String) = financeController.submitExpense(expenseId, reason)
            override fun reviewExpense(expenseId: String, decision: String, reason: String) =
                financeController.reviewExpense(expenseId, decision, reason)
            override fun createExpenseJournal(
                expenseId: String, periodId: String, journalDate: String,
                expenseAccountId: String, offsetAccountId: String, reason: String
            ) = financeController.createExpenseJournal(
                expenseId, periodId, journalDate, expenseAccountId, offsetAccountId, reason
            )
            override fun recordCollection(orderId: String, amount: String, method: String, paymentChannel: String, reference: String, note: String) =
                financeController.recordCustomerCollection(orderId, amount, method, paymentChannel, reference, note)
            override fun retryCollection() = financeController.retryCustomerCollection()
            override fun recordDeliveryExpense(orderId: String, amount: String, provider: String, trackingRef: String, note: String) =
                financeController.recordDeliveryExpense(orderId, amount, provider, trackingRef, note)
            override fun loadMoreDeliveryExpenses() = financeController.loadMoreDeliveryExpenses()
            override fun loadMore() = financeController.loadMore()
            override fun loadMoreCollections() = financeController.loadMoreCollections()
            override fun loadCashDrawer() = financeController.loadCashDrawer()
            override fun openCashDrawer(businessDate: String, openingFloat: String, note: String) =
                financeController.openCashDrawer(businessDate, openingFloat, note)
            override fun closeCashDrawer(countedCash: String, varianceReason: String) =
                financeController.closeCashDrawer(countedCash, varianceReason)
            override fun decideCashDrawerClose(decision: String, reason: String) =
                financeController.decideCashDrawerClose(decision, reason)
            override fun loadLegacyPaymentChannelQueue() = financeController.loadLegacyPaymentChannelQueue()
            override fun classifyLegacyPaymentChannel(
                record: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnLegacyPaymentChannelRecord,
                paymentChannel: String,
                reason: String,
                reverse: Boolean
            ) = financeController.classifyLegacyPaymentChannel(record, paymentChannel, reason, reverse)
            override fun recordCashMovement(eventType: String, amount: String, reason: String) =
                financeController.recordCashMovement(eventType, amount, reason)
            override fun openStatementImport() = showStatementImport()
            override fun loadCollectionSettlements() = financeController.loadCollectionSettlements()
            override fun loadCourierClaimReconciliation() = financeController.loadCourierClaimReconciliation()
            override fun openSupplierPayable(id: String) = financeController.loadSupplierPayableDetail(id)
            override fun recordSupplierPayablePayment(
                id: String, amount: String, channel: String, reference: String, reason: String
            ) = financeController.recordSupplierPayablePayment(id, amount, channel, reference, reason)
            override fun retrySupplierPayablePayment() = financeController.retrySupplierPayablePayment()
            override fun recordCollectionSettlement(
                settlementType: String,
                provider: String,
                batchReference: String,
                feeAmount: String,
                actualReceived: String,
                reason: String,
                items: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementAllocationRequest>
            ) = financeController.recordCollectionSettlement(
                settlementType, provider, batchReference, feeAmount, actualReceived, reason, items
            )
            override fun reverseSettlement(
                settlementId: String, reversalReference: String, reason: String,
                items: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementReversalAllocationRequest>
            ) = financeController.reverseCollectionSettlement(settlementId, reversalReference, reason, items)
            override fun createAccountingJournal(
                context: com.mmbazaar.admin.feature.ownbusiness.finance.accounting.domain.OwnJournalSourceContext
            ) {
                if (!allowed(AdminAction.MANAGE_FINANCE)) return
                accountingController.prepareJournalSource(context)
                showAccounting()
            }
            override fun openAccountingJournal(journalId: String) {
                if (!allowed(AdminAction.MANAGE_FINANCE) || journalId.isBlank()) return
                showAccounting()
                accountingController.openJournal(journalId)
            }
        })
        financeView = view
        body.addView(view, fill())
        notice.text = getString(R.string.own_notice_finance)
        accountingController.load()
        financeController.load()
    }


    private fun showCostBaseline() {
        if (!allowed(AdminAction.MANAGE_FINANCE)) return
        costBaselineObserver?.cancel()
        body.removeAllViews()
        val view = OwnInventoryCostBaselineView(this, object : OwnInventoryCostBaselineView.Actions {
            override fun back() = showFinance()
            override fun reload() = costBaselineController.load()
            override fun loadMoreCoverage() = costBaselineController.loadCoverage(reset = false)
            override fun create(
                productId: String, quantity: String, valuationDate: String,
                directTotal: String, freight: String, duty: String, handling: String,
                sourceType: String, sourceReference: String, evidenceReference: String, reason: String
            ) = costBaselineController.create(
                productId, quantity, valuationDate, directTotal, freight, duty, handling,
                sourceType, sourceReference, evidenceReference, reason
            )
            override fun retryCreate() = costBaselineController.retryCreate()
            override fun submit(id: String, reason: String) = costBaselineController.submit(id, reason)
            override fun review(id: String, decision: String, confirmedQuantity: String, confirmedTotalValue: String, reason: String) =
                costBaselineController.review(id, decision, confirmedQuantity, confirmedTotalValue, reason)
        })
        costBaselineView = view
        body.addView(view, fill())
        notice.text = "Own Business Finance • Inventory cost baseline"
        costBaselineObserver = scope.launch {
            costBaselineController.state.collect { state -> view.render(state) }
        }
        costBaselineController.load()
    }
    private fun showAccounting() {
        if (!allowed(AdminAction.MANAGE_FINANCE)) return
        body.removeAllViews()
        val view = OwnAccountingView(this, object : OwnAccountingView.Actions {
            override fun reload() = accountingController.load()
            override fun saveAccount(draft: OwnChartAccountDraft) = accountingController.saveAccount(draft)
            override fun archiveAccount(id: String, reason: String) = accountingController.archiveAccount(id, reason)
            override fun createSettlementAccountMapping(draft: OwnSettlementAccountMappingDraft) =
                accountingController.createSettlementAccountMapping(draft)
            override fun reviewSettlementAccountMapping(id: String, approve: Boolean, reason: String) =
                accountingController.reviewSettlementAccountMapping(id, approve, reason)
            override fun retireSettlementAccountMapping(id: String, reason: String) =
                accountingController.retireSettlementAccountMapping(id, reason)
            override fun createPeriod(code: String, name: String, from: String, to: String) =
                accountingController.createPeriod(code, name, from, to)
            override fun lockPeriod(id: String, reason: String) = accountingController.lockPeriod(id, reason)
            override fun requestPeriodReopen(id: String, reason: String) =
                accountingController.requestPeriodReopen(id, reason)
            override fun reviewPeriodReopen(id: String, approve: Boolean, reason: String) =
                accountingController.reviewPeriodReopen(id, approve, reason)
            override fun createJournal(draft: OwnJournalDraft) = accountingController.createJournal(draft)
            override fun submitJournal(id: String) = accountingController.submitJournal(id)
            override fun reviewJournal(id: String, approve: Boolean, reason: String) =
                accountingController.reviewJournal(id, approve, reason)
            override fun postJournal(id: String) = accountingController.postJournal(id)
            override fun reverseJournal(id: String, date: String, reason: String) =
                accountingController.createJournalReversal(id, date, reason)
            override fun openJournal(id: String) = accountingController.openJournal(id)
            override fun openExpenseSource(expenseId: String) {
                showFinance()
                financeController.loadExpenseLifecycle(expenseId)
            }
            override fun loadStatements(asOf: String, from: String, to: String) =
                accountingController.loadStatements(asOf, from, to)
            override fun loadGeneralLedger(accountId: String, from: String, to: String) =
                accountingController.loadGeneralLedger(accountId, from, to)
            override fun back() = showFinance()
        })
        accountingView = view
        body.addView(view, fill())
        notice.text = "Own Business accounting • COA, journals and statements"
        accountingController.load()
    }

    private fun showStatementImport() {
        if (!allowed(AdminAction.MANAGE_FINANCE)) return
        body.removeAllViews()
        val view = OwnStatementImportView(this, object : OwnStatementImportView.Actions {
            override fun back() = showFinance()
            override fun pickFile() {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/csv", "application/csv", "text/plain", "application/vnd.ms-excel"))
                }
                startActivityForResult(intent, REQUEST_STATEMENT_CSV)
            }
            override fun importFile(
                bytes: ByteArray,
                fileName: String,
                channel: String,
                provider: String,
                accountReference: String
            ) = financeController.importStatementCsv(bytes, fileName, channel, provider, accountReference)
            override fun loadImport(importId: String) = financeController.loadStatementImport(importId)
            override fun loadHistory(query: String) = financeController.loadStatementHistory(query, refresh = true)
            override fun loadMoreHistory() = financeController.loadMoreStatementHistory()
            override fun exportImport(importId: String, reason: String) = financeController.exportStatementImport(importId, reason)
            override fun loadExports(importId: String?) = financeController.loadStatementExportHistory(importId, refresh = true)
            override fun loadMoreExports() = financeController.loadMoreStatementExportHistory()
            override fun downloadExport(exportId: String) = financeController.downloadStatementExport(exportId) { _, url ->
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
            }
            override fun loadCollisionGroup(statementRowId: String) = financeController.loadStatementCollisionGroup(statementRowId)
            override fun resolveCollision(statementRowId: String, reason: String, evidenceReference: String) =
                financeController.resolveStatementCollision(statementRowId, reason, evidenceReference)
            override fun reverseCollisionResolution(statementRowId: String, reason: String, evidenceReference: String) =
                financeController.reverseStatementCollisionResolution(statementRowId, reason, evidenceReference)
            override fun pickEvidence() {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain"))
                }
                startActivityForResult(intent, REQUEST_STATEMENT_EVIDENCE)
            }
            override fun uploadEvidence(
                importId: String,
                fileName: String,
                mimeType: String,
                bytes: ByteArray,
                evidenceType: String,
                description: String,
                collisionGroupFingerprint: String?
            ) = financeController.uploadStatementEvidence(
                importId, fileName, mimeType, bytes, evidenceType, description, collisionGroupFingerprint
            )
            override fun reviewEvidence(
                evidence: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidence,
                decision: String,
                reason: String
            ) = financeController.reviewStatementEvidence(evidence, decision, reason)
            override fun archiveEvidence(
                evidence: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidence,
                reason: String
            ) = financeController.archiveStatementEvidence(evidence, reason)
            override fun restoreEvidence(
                evidence: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidence,
                reason: String
            ) = financeController.restoreStatementEvidence(evidence, reason)
            override fun loadRetentionPolicy() = financeController.loadStatementEvidenceRetentionPolicy()
            override fun setRetentionPolicy(days: String, reason: String) =
                financeController.setStatementEvidenceRetentionPolicy(days, reason)
            override fun createDispute(
                importId: String,
                statementRowId: String,
                collectionId: String?,
                disputeType: String,
                subject: String,
                description: String
            ) = financeController.createStatementDispute(
                importId, statementRowId, collectionId, disputeType, subject, description
            )
            override fun updateDispute(
                dispute: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDispute,
                newStatus: String,
                reason: String
            ) = financeController.updateStatementDispute(dispute, newStatus, reason)
            override fun attachDisputeEvidence(
                dispute: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDispute,
                evidence: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementEvidence,
                note: String
            ) = financeController.attachStatementDisputeEvidence(dispute, evidence, note)
            override fun loadDisputeQueue(query: String, status: String, disputeType: String, priority: String, slaFilter: String) =
                financeController.loadStatementDisputeQueue(query, status, disputeType, priority, slaFilter)
            override fun loadMoreDisputeQueue() = financeController.loadMoreStatementDisputeQueue()
            override fun loadDisputeWorkflow(disputeId: String) = financeController.loadStatementDisputeWorkflow(disputeId)
            override fun updateDisputeWorkflow(
                item: com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnStatementDisputeQueueItem,
                assignToMe: Boolean, priority: String?, slaDueAt: String?, setSla: Boolean,
                escalate: Boolean, reason: String
            ) = financeController.updateStatementDisputeWorkflow(
                item, assignToMe, priority, slaDueAt, setSla, escalate, reason
            )
            override fun exportDisputeManifest(disputeId: String, reason: String) {
                financeController.exportStatementDisputeManifest(disputeId, reason) { manifest ->
                    pendingStatementDisputeManifest = manifest
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "application/json"
                        putExtra(Intent.EXTRA_TITLE, "statement-dispute-${disputeId.take(12)}-evidence-manifest.json")
                    }
                    startActivityForResult(intent, REQUEST_STATEMENT_DISPUTE_MANIFEST)
                }
            }
            override fun openEvidence(objectPath: String) {
                scope.launch {
                    try {
                        val url = requireNotNull(app.ownExpenseRepository).createStatementEvidenceSignedUrl(objectPath)
                        startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Private evidence খোলা যায়নি।"
                    }
                }
            }
            override fun recordSettlement(
                channel: String,
                provider: String,
                batchReference: String,
                fee: String,
                actualReceived: String,
                reason: String,
                items: List<com.mmbazaar.admin.feature.ownbusiness.finance.domain.OwnSettlementAllocationRequest>
            ) = financeController.recordCollectionSettlement(
                channel, provider, batchReference, fee, actualReceived, reason, items
            )
        })
        statementImportView = view
        body.addView(view, fill())
        notice.text = "Own Business bank / wallet statement reconciliation"
        financeController.loadStatementHistory()
        financeController.loadStatementExportHistory(importId = null, refresh = true)
        financeController.loadStatementEvidenceRetentionPolicy()
    }

    private fun readStatementCsv(uri: android.net.Uri): Pair<ByteArray, String> {
        val displayName = contentResolver.query(
            uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }?.takeIf { it.isNotBlank() } ?: "statement.csv"
        require(displayName.length <= 240) { "CSV file name অত্যধিক বড়।" }
        val stream = contentResolver.openInputStream(uri) ?: error("CSV file পড়া যায়নি।")
        val bytes = stream.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 5 * 1024 * 1024) { "CSV ফাইল সর্বোচ্চ ৫ MB হতে পারবে।" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        return bytes to displayName
    }


    private fun readStatementEvidence(uri: android.net.Uri): Triple<ByteArray, String, String> {
        val displayName = contentResolver.query(
            uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }?.takeIf { it.isNotBlank() } ?: "statement-evidence"
        require(displayName.length <= 240) { "Evidence file name অত্যধিক বড়।" }
        val mimeType = contentResolver.getType(uri)?.lowercase().orEmpty()
        require(mimeType in setOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/csv", "text/plain")) {
            "শুধু PDF, JPEG, PNG, WebP অথবা CSV evidence গ্রহণযোগ্য।"
        }
        val stream = contentResolver.openInputStream(uri) ?: error("Evidence file পড়া যায়নি।")
        val bytes = stream.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 10 * 1024 * 1024) { "Evidence file সর্বোচ্চ ১০ MB হতে পারবে।" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        return Triple(bytes, displayName, mimeType)
    }

    private fun routeAllowed(routeId: String): Boolean {
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal ?: return false
        val route = AdminRouteRegistry.find(routeId) ?: return false
        val destination = AdminRouteRegistry.authorizedDestination(
            routeId, AdminRouteRegistry.AppOwner.OWN, principal
        ) ?: return false
        return when (route.destinationType) {
            AdminRouteRegistry.DestinationType.FULL_PAGE_ACTIVITY,
            AdminRouteRegistry.DestinationType.FULL_PAGE_IN_ACTIVITY,
            AdminRouteRegistry.DestinationType.RECORD_DETAIL ->
                AdminRouteRegistry.screenContract(
                    routeId, AdminRouteRegistry.AppOwner.OWN, principal
                ) != null
            else -> destination !is AdminRouteRegistry.Destination.ExternalHandoff ||
                route.deepLinkPolicy != AdminRouteRegistry.DeepLinkPolicy.DISABLED
        }
    }

    private fun allowed(action: AdminAction): Boolean {
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal
        val permitted = AdminAccessPolicy.allows(principal, action)
        if (!permitted && ::notice.isInitialized) notice.text = "এই কাজের অনুমতি নেই।"
        return permitted
    }

    @Deprecated("Legacy activity result API retained for minSdk 23 compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        when (requestCode) {
            REQUEST_PRODUCT_IMAGE -> scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        OwnProductImageContentReader(contentResolver).readJpeg(uri)
                    }
                    productController.uploadImage(bytes)
                } catch (failure: Exception) {
                    notice.text = failure.message ?: "ছবি পড়া যায়নি।"
                }
            }
            REQUEST_PRODUCT_MEDIA -> {
                val mediaId = pendingPimMediaId ?: return
                pendingPimMediaId = null
                scope.launch {
                    try {
                        val media = withContext(Dispatchers.IO) {
                            OwnProductMediaContentReader(contentResolver).read(uri)
                        }
                        productPimController.uploadMediaAsset(mediaId, media.fileName, media.mimeType, media.bytes)
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Media file পড়া যায়নি।"
                    }
                }
            }
            REQUEST_OWN_ORDER_ATTACHMENT_UPLOAD -> {
                val orderId = pendingOrderAttachmentOrderId ?: return
                pendingOrderAttachmentOrderId = null
                scope.launch {
                    try {
                        val mimeType = contentResolver.getType(uri).orEmpty()
                        val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfter(':')
                            ?.takeIf { it.isNotBlank() } ?: "order-evidence"
                        val bytes = withContext(Dispatchers.IO) {
                            contentResolver.openInputStream(uri)?.use { input ->
                                val output = java.io.ByteArrayOutputStream()
                                val buffer = ByteArray(8192)
                                var total = 0
                                while (true) {
                                    val count = input.read(buffer)
                                    if (count < 0) break
                                    total += count
                                    require(total <= 10 * 1024 * 1024) { "Evidence file must be 10 MB or smaller." }
                                    output.write(buffer, 0, count)
                                }
                                output.toByteArray()
                            } ?: throw IllegalStateException("Evidence file পড়া যায়নি।")
                        }
                        ordersController.uploadOrderAttachment(orderId, fileName, mimeType, bytes)
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Order evidence upload শুরু করা যায়নি।"
                    }
                }
            }
            REQUEST_OWN_ORDER_ATTACHMENT_DOWNLOAD -> {
                val download = pendingOrderAttachmentDownload ?: return
                pendingOrderAttachmentDownload = null
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri, "wt")?.use { output ->
                                output.write(download.bytes)
                            } ?: throw IllegalStateException("Evidence download file তৈরি করা যায়নি।")
                        }
                        notice.text = "Order evidence নিরাপদভাবে সংরক্ষণ করা হয়েছে।"
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Evidence file সংরক্ষণ করা যায়নি।"
                    }
                }
            }
            REQUEST_OWN_INVENTORY_EXPORT -> {
                val csv = pendingOwnInventoryExportCsv ?: return
                pendingOwnInventoryExportCsv = null
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri, "wt")?.use { output ->
                                output.write(csv.toByteArray(Charsets.UTF_8))
                            } ?: throw IllegalStateException("Inventory CSV file তৈরি করা যায়নি।")
                        }
                        notice.text = "Audited Own inventory movement CSV সংরক্ষিত হয়েছে।"
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Inventory CSV সংরক্ষণ করা যায়নি।"
                    }
                }
            }
            REQUEST_STATEMENT_DISPUTE_MANIFEST -> {
                val manifest = pendingStatementDisputeManifest ?: return
                pendingStatementDisputeManifest = null
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri, "wt")?.use { output ->
                                output.write(manifest.toByteArray(Charsets.UTF_8))
                            } ?: throw IllegalStateException("Dispute manifest file তৈরি করা যায়নি।")
                        }
                        notice.text = "Dispute evidence manifest export সংরক্ষিত হয়েছে। Raw evidence file অন্তর্ভুক্ত নয়।"
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Dispute manifest সংরক্ষণ করা যায়নি।"
                    }
                }
            }
            REQUEST_OWN_ORDER_EXPORT -> {
                val csv = pendingOwnOrderExportCsv ?: return
                pendingOwnOrderExportCsv = null
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri, "wt")?.use { output ->
                                output.write(csv.toByteArray(Charsets.UTF_8))
                            } ?: throw IllegalStateException("Order CSV file তৈরি করা যায়নি।")
                        }
                        notice.text = "PII policy-checked Own order CSV export সংরক্ষিত হয়েছে।"
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Order CSV সংরক্ষণ করা যায়নি।"
                    }
                }
            }
            REQUEST_OWN_PIM_CSV_REPORT -> {
                val report = pendingPimCsvReport ?: return
                pendingPimCsvReport = null
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri, "wt")?.use { output ->
                                output.write(report.toByteArray(Charsets.UTF_8))
                            } ?: throw IllegalStateException("Import report file তৈরি করা যায়নি।")
                        }
                        notice.text = "Import row report সংরক্ষণ করা হয়েছে।"
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Import report সংরক্ষণ করা যায়নি।"
                    }
                }
            }
            REQUEST_OWN_PIM_CSV_TEMPLATE -> {
                val template = pendingPimCsvTemplate ?: return
                pendingPimCsvTemplate = null
                scope.launch {
                    try {
                        withContext(Dispatchers.IO) {
                            contentResolver.openOutputStream(uri, "wt")?.use { output ->
                                output.write(template.toByteArray(Charsets.UTF_8))
                            } ?: throw IllegalStateException("CSV template file তৈরি করা যায়নি।")
                        }
                        notice.text = "Category CSV template সংরক্ষণ করা হয়েছে।"
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "CSV template সংরক্ষণ করা যায়নি।"
                    }
                }
            }
            REQUEST_OWN_PIM_CSV -> scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        OwnProductPimCsvContentReader(contentResolver).read(uri)
                    }
                    val categoryId = productPimController.state.value.selectedTemplateCategoryId
                        ?: throw IllegalStateException("Own product category নির্বাচন করা নেই।")
                    productPimController.previewCsvImport(categoryId, bytes, uri.lastPathSegment ?: "Own-PIM-Import.csv")
                } catch (failure: Exception) {
                    notice.text = failure.message ?: "CSV file পড়া যায়নি।"
                }
            }
            REQUEST_STATEMENT_CSV -> {
                if (!allowed(AdminAction.MANAGE_FINANCE)) return
                scope.launch {
                    try {
                        val selected = withContext(Dispatchers.IO) { readStatementCsv(uri) }
                        statementImportView?.setSelectedFile(selected.first, selected.second)
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "CSV ফাইল পড়া যায়নি।"
                    }
                }
            }
            REQUEST_STATEMENT_EVIDENCE -> {
                if (!allowed(AdminAction.MANAGE_FINANCE)) return
                scope.launch {
                    try {
                        val selected = withContext(Dispatchers.IO) { readStatementEvidence(uri) }
                        statementImportView?.setSelectedEvidenceFile(selected.first, selected.second, selected.third)
                    } catch (failure: Exception) {
                        notice.text = failure.message ?: "Evidence file পড়া যায়নি।"
                    }
                }
            }
        }
    }

    private fun signOut() {
        val coordinator = app.authRuntime?.sessionCoordinator ?: return
        scope.launch {
            coordinator.signOut()
            startActivity(Intent(this@OwnBusinessWorkspaceActivity, MainActivity::class.java))
            finish()
        }
    }

    private fun navButton(label: String, action: () -> Unit) = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 12f
        setOnClickListener { action() }
        layoutParams = LinearLayout.LayoutParams(dp(82), dp(44)).apply {
            marginEnd = dp(3)
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun fill() = LinearLayout.LayoutParams(
        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT
    )

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private val INK get() = scopedPalette.textPrimary
    private val MUTED get() = scopedPalette.textSecondary

    companion object {
        const val EXTRA_OPEN_SCREEN = "com.mmbazaar.admin.extra.OWN_OPEN_SCREEN"
        private const val REQUEST_PRODUCT_IMAGE = 4107
        private const val REQUEST_STATEMENT_CSV = 4108
        private const val REQUEST_STATEMENT_EVIDENCE = 4109
        private const val REQUEST_OWN_PIM_CSV_TEMPLATE = 4110
        private const val REQUEST_OWN_PIM_CSV_REPORT = 4111
        private const val REQUEST_OWN_ORDER_ATTACHMENT_UPLOAD = 4112
        private const val REQUEST_OWN_ORDER_ATTACHMENT_DOWNLOAD = 4113
        private const val REQUEST_OWN_ORDER_EXPORT = 4114
        private const val REQUEST_STATEMENT_DISPUTE_MANIFEST = 4115
        private const val REQUEST_OWN_INVENTORY_EXPORT = 4116
        private const val REQUEST_OWN_PIM_CSV = 4117
        private const val REQUEST_PRODUCT_MEDIA = 4118
    }
}
