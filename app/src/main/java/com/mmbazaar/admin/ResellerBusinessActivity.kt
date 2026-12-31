package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.navigation.BusinessAppHeader
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.feature.resellerbusiness.policy.presentation.ResellerPolicyController
import com.mmbazaar.admin.feature.resellerbusiness.policy.presentation.ResellerPolicyView
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.presentation.ResellerCatalogueController
import com.mmbazaar.admin.feature.resellerbusiness.catalogue.presentation.ResellerCatalogueView
import com.mmbazaar.admin.feature.resellerbusiness.profiles.presentation.ResellerProfileController
import com.mmbazaar.admin.feature.resellerbusiness.profiles.presentation.ResellerProfileView
import com.mmbazaar.admin.feature.resellerbusiness.profiles.domain.ResellerProfile
import com.mmbazaar.admin.feature.resellerbusiness.eligibility.presentation.ResellerEligibilityController
import com.mmbazaar.admin.feature.resellerbusiness.eligibility.presentation.ResellerEligibilityView
import com.mmbazaar.admin.feature.resellerbusiness.orders.presentation.ResellerOrderController
import com.mmbazaar.admin.feature.resellerbusiness.orders.presentation.ResellerOrderRequestJournalStore
import com.mmbazaar.admin.feature.resellerbusiness.orders.presentation.ResellerOrdersView
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrder
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerCustomerCollection
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrderFulfillmentEvidence
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.presentation.ResellerDashboardController
import com.mmbazaar.admin.feature.resellerbusiness.dashboard.presentation.ResellerDashboardView
import com.mmbazaar.admin.feature.resellerbusiness.settlement.presentation.ResellerSettlementController
import com.mmbazaar.admin.feature.resellerbusiness.settlement.presentation.ResellerSettlementView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import java.util.Locale
import java.util.Locale

/** Reseller-only workspace; no Own or Supplier business repository is injected. */
class ResellerBusinessActivity : ScopedPreferencesActivity() {
    override fun preferencesScopeKey(): String = "reseller"

    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val policyController by lazy { ResellerPolicyController(requireNotNull(app.resellerPolicyRepository), scope) }
    private val catalogueController by lazy {
        ResellerCatalogueController(
            requireNotNull(app.resellerCatalogueRepository),
            requireNotNull(app.resellerSourceCatalogueSync),
            scope
        )
    }
    private val profileController by lazy { ResellerProfileController(requireNotNull(app.resellerProfileRepository), scope) }
    private val eligibilityController by lazy { ResellerEligibilityController(requireNotNull(app.resellerEligibilityRepository), scope) }
    private val orderController by lazy {
        ResellerOrderController(
            requireNotNull(app.resellerOrderRepository),
            scope,
            ResellerOrderRequestJournalStore(applicationContext)
        )
    }
    private val dashboardController by lazy { ResellerDashboardController(requireNotNull(app.resellerDashboardRepository), scope) }
    private val settlementController by lazy {
        ResellerSettlementController(requireNotNull(app.resellerSettlementRepository), scope)
    }

    private lateinit var content: LinearLayout
    private var policyView: ResellerPolicyView? = null
    private var catalogueView: ResellerCatalogueView? = null
    private var profileView: ResellerProfileView? = null
    private var eligibilityView: ResellerEligibilityView? = null
    private var ordersView: ResellerOrdersView? = null
    private var dashboardView: ResellerDashboardView? = null
    private var settlementView: ResellerSettlementView? = null
    private var renderJob: Job? = null
    private var pendingEvidencePayoutId: String? = null
    private var pendingCollectionEvidenceOrder: ResellerOrder? = null
    private var pendingCollectionEvidence: ResellerCustomerCollection? = null
    private var pendingFulfillmentEvidenceOrder: ResellerOrder? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.ACCESS_RESELLER)) {
            finish()
            return
        }
        window.statusBarColor = scopedPalette.canvas
        window.navigationBarColor = scopedPalette.canvas
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            if (scopedPalette == AdminDesignTokens.dark) 0 else
                android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(scopedPalette.canvas)
        }
        root.addView(BusinessAppHeader.create(
            activity = this,
            appIdentity = "RESELLER BUSINESS",
            pageTitle = "রিসেলার ব্যবসা ব্যবস্থাপনা",
            accentColor = scopedPalette.reseller
        ) { showDrawer() })

        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        showDashboard()
        handlePendingSettingsRoute(intent)
    }


    private fun handlePendingSettingsRoute(source: Intent?) {
        when (source?.getStringExtra(EXTRA_OPEN_SCREEN)) {
            "reseller.profiles.list" -> showProfiles()
            "reseller.catalogue.list" -> showCatalogue()
            "reseller.policy.settings" -> showPolicies()
            "reseller.orders.list" -> showOrders()
            "reseller.settlement.list" -> showSettlement()
        }
        source?.removeExtra(EXTRA_OPEN_SCREEN)
    }

    private fun showDrawer() {
        val dialog = Dialog(this)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(scopedPalette.surface)
        }
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(16), dp(24))
        }
        body.addView(drawerLabel("MM BAZAAR", 10f, scopedPalette.textTertiary, true))
        body.addView(drawerLabel("RESELLER BUSINESS", 19f, scopedPalette.reseller, true).apply {
            setPadding(0, dp(6), 0, dp(20))
        })
        drawerSection(body, "OVERVIEW")
        drawerItem(body, "ড্যাশবোর্ড", "reseller.dashboard.home", true) {
            dialog.dismiss(); showDashboard()
        }
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (routeAllowed("reseller.catalogue.list")) {
            drawerSection(body, "RESELLER CATALOGUE")
            drawerItem(body, "অনুমোদিত পণ্য ক্যাটালগ", "reseller.catalogue.list") {
                dialog.dismiss(); showCatalogue()
            }
            drawerItem(body, "পণ্য বরাদ্দ ও Eligibility", "reseller.eligibility.list") {
                dialog.dismiss(); showEligibility()
            }
        }
        if (routeAllowed("reseller.profiles.list")) {
            drawerSection(body, "RESELLER PROFILES")
            drawerItem(body, "রিসেলার প্রোফাইল", "reseller.profiles.list") {
                dialog.dismiss(); showProfiles()
            }
        }
        if (routeAllowed("reseller.policy.settings")) {
            drawerSection(body, "POLICY & SETTINGS")
            drawerItem(body, "নীতি ও ব্যবসার সেটিংস", "reseller.policy.settings") {
                dialog.dismiss(); showPolicies()
            }
        }
        if (routeAllowed("reseller.orders.list")) {
            drawerSection(body, "ORDERS & FULFILMENT")
            drawerItem(body, "রিসেলার অর্ডার", "reseller.orders.list") {
                dialog.dismiss(); showOrders()
            }
        }
        if (routeAllowed("reseller.settlement.list")) {
            drawerSection(body, "FINANCE & SETTLEMENT")
            drawerItem(body, "রিসেলার সেটেলমেন্ট", "reseller.settlement.list") {
                dialog.dismiss(); showSettlement()
            }
        }
        if (routeAllowed("reseller.settings.root")) {
            drawerItem(body, "Settings & Control Center", "reseller.settings.root") {
                dialog.dismiss()
                startActivity(Intent(this, SettingsControlCenterActivity::class.java)
                    .putExtra(SettingsControlCenterActivity.EXTRA_SCOPE, "reseller"))
            }
        }
        body.addView(android.view.View(this).apply {
            setBackgroundColor(scopedPalette.divider)
        }, LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(18)
            bottomMargin = dp(12)
        })
        drawerItem(body, "ব্যবসার অ্যাপ নির্বাচন", "reseller.navigation.app_switcher") {
            dialog.dismiss()
            startActivity(Intent(this, BusinessSectorActivity::class.java))
            finish()
        }
        drawerItem(body, "সাইন আউট", "reseller.session.sign_out", destructive = true) {
            dialog.dismiss()
            signOut()
        }
        scroll.addView(body)
        dialog.setContentView(scroll)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.show()
        dialog.window?.apply {
            setLayout(dp(312), WindowManager.LayoutParams.MATCH_PARENT)
            setGravity(Gravity.START)
            addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            attributes = attributes.apply { dimAmount = .42f }
        }
    }

    private fun drawerSection(parent: LinearLayout, title: String) {
        parent.addView(drawerLabel(title, 10f, scopedPalette.textTertiary, true).apply {
            letterSpacing = .08f
            setPadding(dp(2), dp(12), 0, dp(6))
        })
    }

    private fun routeAllowed(routeId: String): Boolean {
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal ?: return false
        val route = AdminRouteRegistry.find(routeId) ?: return false
        val destination = AdminRouteRegistry.authorizedDestination(
            routeId, AdminRouteRegistry.AppOwner.RESELLER, principal
        ) ?: return false
        return when (route.destinationType) {
            AdminRouteRegistry.DestinationType.FULL_PAGE_ACTIVITY,
            AdminRouteRegistry.DestinationType.FULL_PAGE_IN_ACTIVITY,
            AdminRouteRegistry.DestinationType.RECORD_DETAIL ->
                AdminRouteRegistry.screenContract(
                    routeId, AdminRouteRegistry.AppOwner.RESELLER, principal
                ) != null
            else -> destination !is AdminRouteRegistry.Destination.ExternalHandoff ||
                route.deepLinkPolicy != AdminRouteRegistry.DeepLinkPolicy.DISABLED
        }
    }

    private fun drawerItem(
        parent: LinearLayout,
        title: String,
        actionId: String,
        selected: Boolean = false,
        destructive: Boolean = false,
        onClick: () -> Unit
    ) {
        if (!routeAllowed(actionId)) return
        parent.addView(TextView(this).apply {
            text = title
            textSize = 14f
            gravity = Gravity.CENTER_VERTICAL
            minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
            setPadding(dp(12), 0, dp(8), 0)
            setTextColor(when {
                destructive -> AdminDesignTokens.Status.error
                selected -> scopedPalette.reseller
                else -> scopedPalette.textPrimary
            })
            typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            tag = actionId
            isClickable = true
            isFocusable = true
            val value = android.util.TypedValue()
            theme.resolveAttribute(android.R.attr.selectableItemBackground, value, true)
            background = if (value.resourceId != 0) getDrawable(value.resourceId)
                else ColorDrawable(Color.TRANSPARENT)
            setOnClickListener { onClick() }
        }, LinearLayout.LayoutParams(-1, dp(AdminDesignTokens.Layout.touchTargetMinDp)))
    }

    private fun drawerLabel(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun signOut() {
        val coordinator = app.authRuntime?.sessionCoordinator ?: return
        scope.launch {
            runCatching { coordinator.signOut() }
            startActivity(Intent(this@ResellerBusinessActivity, MainActivity::class.java))
            finish()
        }
    }

    private fun showDashboard() {
        renderJob?.cancel()
        if (dashboardView == null) {
            dashboardView = ResellerDashboardView(this) { dashboardController.load() }
        }
        content.removeAllViews()
        content.addView(requireNotNull(dashboardView), LinearLayout.LayoutParams(-1, -1))
        renderJob = scope.launch { dashboardController.state.collect { dashboardView?.render(it) } }
        dashboardController.load()
    }

    private fun showCatalogue() {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS)) return
        renderJob?.cancel()
        if (catalogueView == null) {
            catalogueView = ResellerCatalogueView(this, object : ResellerCatalogueView.Actions {
                override fun reload() = catalogueController.load()
                override fun syncSources() = catalogueController.syncSources()
                override fun save(
                    sector: String, id: String, supplier: String, revision: String, title: String,
                    brand: String, category: String, description: String, image: String, base: String,
                    markup: String, delivery: String, published: Boolean, sourceUpdatedAt: String?,
                    sourceSnapshotJson: String
                ) = catalogueController.save(
                    sector, id, supplier, revision, title, brand, category, description, image,
                    base, markup, delivery, published, sourceUpdatedAt, sourceSnapshotJson
                )
            })
        }
        content.removeAllViews()
        content.addView(requireNotNull(catalogueView), LinearLayout.LayoutParams(-1, -1))
        renderJob = scope.launch { catalogueController.state.collect { catalogueView?.render(it) } }
        catalogueController.load()
    }

    private fun showProfiles() {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_USERS)) return
        renderJob?.cancel()
        if (profileView == null) {
            profileView = ResellerProfileView(this, object : ResellerProfileView.Actions {
                override fun reload() = profileController.load()
                override fun save(
                    id: String, name: String, phone: String, whatsapp: String, email: String,
                    address: String, status: String, notes: String, markup: String, authUserId: String
                ) = profileController.save(id, name, phone, whatsapp, email, address, status, notes, markup, authUserId)
                override fun changeStatus(profile: ResellerProfile, status: String) =
                    profileController.changeStatus(profile, status)
            })
        }
        content.removeAllViews()
        content.addView(requireNotNull(profileView), LinearLayout.LayoutParams(-1, -1))
        renderJob = scope.launch { profileController.state.collect { profileView?.render(it) } }
        profileController.load()
    }


    private fun showEligibility() {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS)) return
        renderJob?.cancel()
        if (eligibilityView == null) {
            eligibilityView = ResellerEligibilityView(this, object : ResellerEligibilityView.Actions {
                override fun reload() = eligibilityController.load()
                override fun selectReseller(id: String) = eligibilityController.selectReseller(id)
                override fun save(productId: String, eligible: Boolean, markup: String, delivery: String) =
                    eligibilityController.save(productId, eligible, markup, delivery)
            })
        }
        content.removeAllViews()
        content.addView(requireNotNull(eligibilityView), LinearLayout.LayoutParams(-1, -1))
        renderJob = scope.launch { eligibilityController.state.collect { eligibilityView?.render(it) } }
        eligibilityController.load()
    }

    private fun showOrders() {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) return
        renderJob?.cancel()
        if (ordersView == null) {
            ordersView = ResellerOrdersView(this, object : ResellerOrdersView.Actions {
                override fun reload() = orderController.load()
                override fun search(query: String) = orderController.search(query)
                override fun next() = orderController.nextPage()
                override fun previous() = orderController.previousPage()
                override fun recordCollection(orderId: String, amount: String, method: String, reference: String, note: String) =
                    orderController.recordCollection(orderId, amount, method, reference, note)
                override fun reviewCollection(collectionEventId: String, decision: String, evidenceNote: String) =
                    orderController.reviewCollection(collectionEventId, decision, evidenceNote)
                override fun loadCollectionEvidence(
                    collectionEventId: String,
                    onComplete: (Result<List<com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerCustomerCollectionEvidence>>) -> Unit
                ) {
                    scope.launch {
                        runCatching {
                            requireNotNull(app.resellerOrderRepository).fetchCollectionEvidence(collectionEventId)
                        }.onSuccess { onComplete(Result.success(it)) }
                            .onFailure { onComplete(Result.failure(it)) }
                    }
                }
                override fun pickCollectionEvidenceFile(order: ResellerOrder, collection: ResellerCustomerCollection) =
                    chooseCollectionEvidenceFile(order, collection)
                override fun uploadCollectionEvidence(
                    order: ResellerOrder,
                    collection: ResellerCustomerCollection,
                    fileName: String,
                    mimeType: String,
                    bytes: ByteArray,
                    evidenceType: String,
                    note: String,
                    onComplete: (Result<Unit>) -> Unit
                ) {
                    scope.launch {
                        runCatching {
                            requireNotNull(app.resellerOrderRepository).uploadCollectionEvidence(
                                collectionEventId = collection.id,
                                orderId = order.id,
                                resellerId = order.resellerId,
                                fileName = fileName,
                                mimeType = mimeType,
                                bytes = bytes,
                                evidenceType = evidenceType,
                                note = note
                            )
                        }.onSuccess { onComplete(Result.success(Unit)) }
                            .onFailure { onComplete(Result.failure(it)) }
                    }
                }
                override fun openCollectionEvidence(objectPath: String) =
                    openPrivateCollectionEvidence(objectPath)
                override fun loadFulfillmentEvidence(
                    order: ResellerOrder,
                    onComplete: (Result<List<ResellerOrderFulfillmentEvidence>>) -> Unit
                ) {
                    scope.launch {
                        runCatching { requireNotNull(app.resellerOrderRepository).fetchFulfillmentEvidence(order.id) }
                            .onSuccess { onComplete(Result.success(it)) }
                            .onFailure { onComplete(Result.failure(it)) }
                    }
                }
                override fun pickFulfillmentEvidenceFile(order: ResellerOrder) =
                    chooseFulfillmentEvidenceFile(order)
                override fun uploadFulfillmentEvidence(
                    order: ResellerOrder, fileName: String, mimeType: String, bytes: ByteArray,
                    evidenceType: String, note: String, onComplete: (Result<Unit>) -> Unit
                ) {
                    scope.launch {
                        runCatching {
                            requireNotNull(app.resellerOrderRepository).uploadFulfillmentEvidence(
                                order.id, order.resellerId, fileName, mimeType, bytes, evidenceType, note
                            )
                        }.onSuccess { onComplete(Result.success(Unit)) }
                            .onFailure { onComplete(Result.failure(it)) }
                    }
                }
                override fun openFulfillmentEvidence(objectPath: String) =
                    openPrivateFulfillmentEvidence(objectPath)
                override fun exportAll(onComplete: (Result<List<com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrder>>) -> Unit) =
                    orderController.exportAll(onComplete)
            })
        }
        content.removeAllViews()
        content.addView(requireNotNull(ordersView), LinearLayout.LayoutParams(-1, -1))
        renderJob = scope.launch { orderController.state.collect { ordersView?.render(it) } }
        orderController.load()
    }

    private fun showSettlement() {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_FINANCE)) return
        renderJob?.cancel()
        if (settlementView == null) {
            val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
            settlementView = ResellerSettlementView(
                context = this,
                reload = { settlementController.load() },
                recordPayout = { requestId, resellerId, amount, method, reference, note ->
                    settlementController.recordPayout(requestId, resellerId, amount, method, reference, note)
                },
                allocatePayout = { requestId, payoutId, payableId, amount ->
                    settlementController.allocatePayout(requestId, payoutId, payableId, amount)
                },
                submitDispute = { payableId, payoutId, subject, description ->
                    settlementController.submitDispute(payableId, payoutId, subject, description)
                },
                updateDispute = { id, expected, next, reason ->
                    settlementController.updateDispute(id, expected, next, reason)
                },
                registerEvidence = { payoutId, type, reference, description, privatePath ->
                    settlementController.registerPayoutEvidence(payoutId, type, reference, description, privatePath)
                },
                reviewEvidence = { id, expected, decision, reason ->
                    settlementController.reviewPayoutEvidence(id, expected, decision, reason)
                },
                loadStatement = { resellerId ->
                    settlementController.loadStatement(resellerId)
                },
                pickEvidenceFile = { payoutId -> choosePayoutEvidenceFile(payoutId) },
                openEvidence = { objectPath -> openPrivatePayoutEvidence(objectPath) },
                archiveEvidence = { id, expected, reason ->
                    settlementController.archivePayoutEvidence(id,expected,reason)
                },
                restoreEvidence = { id, reason ->
                    settlementController.restorePayoutEvidence(id,reason)
                },
                setEvidenceReviewPolicy = { days, reason ->
                    settlementController.setEvidenceReviewPolicy(days,reason)
                },
                filterEvidenceReviewQueue = { status, search ->
                    settlementController.filterEvidenceReviewQueue(status,search)
                },
                loadMoreEvidenceReviewQueue = {
                    settlementController.loadMoreEvidenceReviewQueue()
                },
                canReview = AdminAccessPolicy.allows(principal, AdminAction.MANAGE_FINANCE)
            )
        }
        content.removeAllViews()
        content.addView(requireNotNull(settlementView), LinearLayout.LayoutParams(-1, -1))
        renderJob = scope.launch { settlementController.state.collect { settlementView?.render(it) } }
        settlementController.load()
    }


    private fun choosePayoutEvidenceFile(payoutId: String) {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_FINANCE)) return
        pendingEvidencePayoutId = payoutId
        startActivityForResult(
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf","image/jpeg","image/png","image/webp"))
            },
            REQUEST_PAYOUT_EVIDENCE
        )
    }

    @Deprecated("Legacy activity result is retained for this Activity's existing navigation model")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_RESELLER_FULFILLMENT_EVIDENCE) {
            val order = pendingFulfillmentEvidenceOrder
            pendingFulfillmentEvidenceOrder = null
            if (resultCode == RESULT_OK && order != null) {
                data?.data?.let { uri -> readAndPresentFulfillmentEvidence(order, uri) }
            }
            return
        }\n        if (requestCode == REQUEST_RESELLER_COLLECTION_EVIDENCE) {
            val order = pendingCollectionEvidenceOrder
            val collection = pendingCollectionEvidence
            pendingCollectionEvidenceOrder = null
            pendingCollectionEvidence = null
            if (resultCode == RESULT_OK && order != null && collection != null) {
                val uri = data?.data
                if (uri != null) readAndPresentCollectionEvidence(order, collection, uri)
            }
            return
        }
        if (requestCode != REQUEST_PAYOUT_EVIDENCE) return
        val payoutId = pendingEvidencePayoutId ?: return
        pendingEvidencePayoutId = null
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        scope.launch {
            try {
                val mime = contentResolver.getType(uri).orEmpty()
                require(mime in setOf("application/pdf","image/jpeg","image/png","image/webp")) {
                    "শুধু PDF, JPEG, PNG অথবা WebP evidence গ্রহণযোগ্য।"
                }
                val name = queryEvidenceFileName(uri)
                val bytes = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 10 * 1024 * 1024) { "Evidence file ১০ MB-এর বেশি হতে পারবে না।" }
                            output.write(buffer,0,count)
                        }
                        output.toByteArray()
                    } ?: throw IllegalStateException("Evidence file পড়া যায়নি।")
                }
                settlementController.uploadPayoutEvidenceFile(payoutId,name,mime,bytes)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.widget.Toast.makeText(this@ResellerBusinessActivity,
                    failure.message ?: "Evidence file upload হয়নি।",android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun queryEvidenceFileName(uri: Uri): String {
        var name = "payout-evidence"
        contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = cursor.getString(index).orEmpty().ifBlank { name }
            }
        }
        return name
    }


    private fun chooseCollectionEvidenceFile(order: ResellerOrder, collection: ResellerCustomerCollection) {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) return
        pendingCollectionEvidenceOrder = order
        pendingCollectionEvidence = collection
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                "application/pdf","image/jpeg","image/png","image/webp","text/csv","text/plain"
            ))
        }
        startActivityForResult(intent, REQUEST_RESELLER_COLLECTION_EVIDENCE)
    }

    private fun readAndPresentCollectionEvidence(
        order: ResellerOrder,
        collection: ResellerCustomerCollection,
        uri: Uri
    ) {
        scope.launch {
            try {
                val mime = contentResolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
                require(mime in setOf(
                    "application/pdf","image/jpeg","image/png","image/webp","text/csv","text/plain"
                )) { "শুধু PDF, JPEG, PNG, WebP, CSV বা text evidence গ্রহণযোগ্য।" }
                val name = queryEvidenceFileName(uri)
                val bytes = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 10 * 1024 * 1024) { "Collection evidence file ১০ MB-এর বেশি হতে পারবে না।" }
                            output.write(buffer,0,count)
                        }
                        output.toByteArray()
                    } ?: throw IllegalStateException("Collection evidence file পড়া যায়নি।")
                }
                ordersView?.showCollectionEvidenceUploadDialog(order,collection,name,mime,bytes)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.widget.Toast.makeText(
                    this@ResellerBusinessActivity,
                    failure.message ?: "Collection evidence file পড়া যায়নি.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun openPrivateCollectionEvidence(objectPath: String) {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) return
        scope.launch {
            try {
                val signed = requireNotNull(app.resellerOrderRepository)
                    .createCollectionEvidenceSignedUrl(objectPath)
                val url = if (signed.startsWith("https://")) signed
                    else BuildConfig.SUPABASE_PROJECT_URL.trimEnd('/') + "/" + signed.trimStart('/')
                startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.widget.Toast.makeText(
                    this@ResellerBusinessActivity,
                    failure.message ?: "Collection evidence খোলা যায়নি।",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }


    private fun chooseFulfillmentEvidenceFile(order: ResellerOrder) {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) return
        pendingFulfillmentEvidenceOrder = order
        startActivityForResult(
            Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                    "application/pdf","image/jpeg","image/png","image/webp","text/csv","text/plain"
                ))
            },
            REQUEST_RESELLER_FULFILLMENT_EVIDENCE
        )
    }

    private fun readAndPresentFulfillmentEvidence(order: ResellerOrder, uri: Uri) {
        scope.launch {
            try {
                val mime = contentResolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
                require(mime in setOf("application/pdf","image/jpeg","image/png","image/webp","text/csv","text/plain")) {
                    "শুধু PDF, JPEG, PNG, WebP, CSV বা text evidence গ্রহণযোগ্য।"
                }
                val name = queryEvidenceFileName(uri)
                val bytes = withContext(Dispatchers.IO) {
                    contentResolver.openInputStream(uri)?.use { input ->
                        val output = java.io.ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            require(total <= 10 * 1024 * 1024) { "Evidence file ১০ MB-এর বেশি হতে পারবে না।" }
                            output.write(buffer,0,count)
                        }
                        output.toByteArray()
                    } ?: throw IllegalStateException("Evidence file পড়া যায়নি।")
                }
                ordersView?.showFulfillmentEvidenceUploadDialog(order,name,mime,bytes)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.widget.Toast.makeText(this@ResellerBusinessActivity,
                    failure.message ?: "Fulfilment evidence file পড়া যায়নি।",android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openPrivateFulfillmentEvidence(objectPath: String) {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) return
        scope.launch {
            try {
                val signed = requireNotNull(app.resellerOrderRepository).createFulfillmentEvidenceSignedUrl(objectPath)
                val url = if (signed.startsWith("https://")) signed
                    else BuildConfig.SUPABASE_PROJECT_URL.trimEnd('/') + "/" + signed.trimStart('/')
                startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.widget.Toast.makeText(this@ResellerBusinessActivity,
                    failure.message ?: "Fulfilment evidence খোলা যায়নি।",android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun openPrivatePayoutEvidence(objectPath: String) {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_FINANCE)) return
        scope.launch {
            try {
                val signed = requireNotNull(app.resellerSettlementRepository)
                    .createPayoutEvidenceSignedUrl(objectPath)
                val url = if (signed.startsWith("https://")) signed
                    else BuildConfig.SUPABASE_PROJECT_URL.trimEnd('/') + "/" + signed.trimStart('/')
                startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                android.widget.Toast.makeText(this@ResellerBusinessActivity,
                    failure.message ?: "Evidence খোলা যায়নি।",android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    companion object {
        const val REQUEST_PAYOUT_EVIDENCE = 8124
        const val REQUEST_RESELLER_COLLECTION_EVIDENCE = 8125
        const val REQUEST_RESELLER_FULFILLMENT_EVIDENCE = 8126
        const val EXTRA_OPEN_SCREEN = "extra_reseller_open_screen"
    }

    private fun showPolicies() {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_SETTINGS)) return
        renderJob?.cancel()
        if (policyView == null) {
            policyView = ResellerPolicyView(this, object : ResellerPolicyView.Actions {
                override fun reload() = policyController.load()
                override fun pricing(min: String, max: String, scope: String, value: String) =
                    policyController.savePricing(min, max, scope, value)
                override fun delivery(scope: String, amount: String) =
                    policyController.saveDelivery(scope, amount)
                override fun payout(event: String, days: String) =
                    policyController.savePayout(event, days)
            })
        }
        content.removeAllViews()
        content.addView(requireNotNull(policyView), LinearLayout.LayoutParams(-1, -1))
        renderJob = scope.launch { policyController.state.collect { policyView?.render(it) } }
        policyController.load()
    }

    override fun onDestroy() {
        renderJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

}
