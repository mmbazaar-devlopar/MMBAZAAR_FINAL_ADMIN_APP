package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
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

/** Reseller-only workspace; no Own or Supplier business repository is injected. */
class ResellerBusinessActivity : Activity() {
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (principal !is AdminPrincipal.AdminAccount ||
            !AdminAccessPolicy.allows(principal, AdminAction.MANAGE_SETTINGS)
        ) {
            finish()
            return
        }
        window.statusBarColor = AdminDesignTokens.light.textPrimary
        window.navigationBarColor = AdminDesignTokens.light.textPrimary
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(AdminDesignTokens.light.canvas)
        }
        addMmBazaarBrandHeader(root)
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        header.addView(TextView(this).apply {
            text = "MM BAZAAR / RESELLER BUSINESS"
            textSize = 12f
            setTextColor(AdminDesignTokens.light.reseller)
        })
        header.addView(TextView(this).apply {
            text = "রিসেলার ব্যবসা ব্যবস্থাপনা"
            textSize = 23f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        header.addView(android.widget.HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(LinearLayout(this@ResellerBusinessActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(Button(this@ResellerBusinessActivity).apply {
                text = "ড্যাশবোর্ড"; isAllCaps = false; setOnClickListener { showDashboard() }
            })
            addView(Button(this@ResellerBusinessActivity).apply {
                text = "ক্যাটালগ"; isAllCaps = false; setOnClickListener { showCatalogue() }
            })
            addView(Button(this@ResellerBusinessActivity).apply {
                text = "রিসেলার"; isAllCaps = false; setOnClickListener { showProfiles() }
            })
            addView(Button(this@ResellerBusinessActivity).apply {
                text = "পণ্য বরাদ্দ"; isAllCaps = false; setOnClickListener { showEligibility() }
            })
            addView(Button(this@ResellerBusinessActivity).apply {
                text = "নীতি ও সেটিংস"; isAllCaps = false; setOnClickListener { showPolicies() }
            })
            addView(Button(this@ResellerBusinessActivity).apply {
                text = "অর্ডার"; isAllCaps = false; setOnClickListener { showOrders() }
            })
            if (AdminAccessPolicy.allows(principal, AdminAction.MANAGE_FINANCE)) {
                addView(Button(this@ResellerBusinessActivity).apply {
                    text = "সেটেলমেন্ট"; isAllCaps = false; setOnClickListener { showSettlement() }
                })
            }
            addView(Button(this@ResellerBusinessActivity).apply {
                text = "সেক্টর"; isAllCaps = false; setOnClickListener { finish() }
            })
            })
        })
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(header)
        root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        showDashboard()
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

    private companion object {
        const val REQUEST_PAYOUT_EVIDENCE = 8124
    }

    private fun showPolicies() {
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
