package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.supplier.presentation.SupplierManagementController
import com.mmbazaar.admin.feature.supplier.presentation.SupplierManagementView
import com.mmbazaar.admin.feature.supplier.domain.SupplierOperationalReportCsv
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogProduct
import com.mmbazaar.admin.feature.supplier.domain.SupplierOrderQueueItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Separate Supplier Business profile workspace; supplier records never enter Own Business ledgers. */
class SupplierManagementActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val app get() = application as AdminApplication
    private lateinit var notice: TextView
    private lateinit var body: LinearLayout
    private lateinit var overview: TextView
    private var supplierCount = 0
    private var productCount = 0
    private var activeProductCount = 0
    private var outOfStockCount = 0
    private var productsLoaded = false
    private var supplierOrderCount: Int? = null
    private var pendingSupplierOrderCount: Int? = null
    private var unrecordedSupplierOrderCount: Int? = null
    private var supplierView: SupplierManagementView? = null
    private val controller by lazy {
        SupplierManagementController(requireNotNull(app.supplierRepository), scope)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS)) {
            finish()
            return
        }
        buildScreen()
        scope.launch {
            controller.state.collect {
                supplierCount = it.suppliers.size
                supplierView?.render(it)
                renderOverview()
            }
        }
        controller.load()
        loadOverview()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildScreen() {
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
            text = "MM BAZAAR  /  SUPPLIER BUSINESS"
            textSize = 12f
            setTextColor(AdminDesignTokens.light.supplier)
        })
        header.addView(TextView(this).apply {
            text = "সাপ্লায়ার ব্যবস্থাপনা"
            textSize = 22f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        overview = TextView(this).apply {
            text = "Supplier operational overview লোড হচ্ছে…"
            textSize = 12f
            setTextColor(AdminDesignTokens.light.textSecondary)
            setPadding(0, dp(5), 0, dp(7))
        }
        header.addView(overview)
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(Button(this@SupplierManagementActivity).apply {
            text = "নিজস্ব ব্যবসায় ফিরুন"
            isAllCaps = false
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(dp(124), dp(44)).apply { marginEnd = dp(6) })
        actions.addView(Button(this@SupplierManagementActivity).apply {
            text = "সাপ্লায়ার পণ্য"
            isAllCaps = false
            setOnClickListener { startActivity(Intent(this@SupplierManagementActivity, SupplierCatalogActivity::class.java)) }
        }, LinearLayout.LayoutParams(dp(124), dp(44)).apply { marginEnd = dp(6) })
        actions.addView(Button(this@SupplierManagementActivity).apply {
            text = "অপারেশন রিপোর্ট"
            isAllCaps = false
            setOnClickListener { shareOperationalReport() }
        }, LinearLayout.LayoutParams(dp(124), dp(44)).apply { marginEnd = dp(6) })
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (AdminAccessPolicy.allows(principal, AdminAction.MANAGE_FINANCE)) {
            actions.addView(Button(this@SupplierManagementActivity).apply {
                text = "Supplier Finance"
                isAllCaps = false
                setOnClickListener { startActivity(Intent(this@SupplierManagementActivity, SupplierFinanceActivity::class.java)) }
            }, LinearLayout.LayoutParams(dp(124), dp(44)).apply { marginEnd = dp(6) })
        }
        if (AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) {
            actions.addView(Button(this@SupplierManagementActivity).apply {
                text = "সাপ্লায়ার অর্ডার"
                isAllCaps = false
                setOnClickListener { startActivity(Intent(this@SupplierManagementActivity, SupplierOrdersActivity::class.java)) }
            }, LinearLayout.LayoutParams(dp(124), dp(44)).apply { marginEnd = dp(6) })
        }
        actions.addView(Button(this@SupplierManagementActivity).apply {
            text = "সাইন আউট"
            isAllCaps = false
            setOnClickListener { signOut() }
        }, LinearLayout.LayoutParams(dp(124), dp(44)).apply { marginEnd = dp(6) })
        header.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(actions)
        })
        notice = TextView(this).apply {
            text = "Supplier profile & connection"
            textSize = 12f
            setTextColor(AdminDesignTokens.light.textSecondary)
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, 0, 1f)
        }
        root.addView(header)
        root.addView(notice)
        root.addView(body)
        supplierView = SupplierManagementView(this, object : SupplierManagementView.Actions {
            override fun reload() = controller.load()
            override fun search(value: String) = controller.search(value)
            override fun create() = controller.create()
            override fun edit(id: String) {
                controller.state.value.suppliers.firstOrNull { it.id == id }?.let(controller::edit)
            }
            override fun draftChanged(draft: com.mmbazaar.admin.feature.supplier.domain.SupplierDraft) =
                controller.updateDraft(draft)
            override fun save() = controller.save()
            override fun cancel() = controller.cancelEdit()
        })
        body.addView(supplierView, LinearLayout.LayoutParams(-1, -1))
        setContentView(root)
    }

    private fun loadOverview() {
        scope.launch {
            runCatching {
                val repository = requireNotNull(app.supplierCatalogRepository)
                var offset = 0
                var total = 0
                var active = 0
                var outOfStock = 0
                while (true) {
                    val page = repository.fetchProductsPage(offset, OVERVIEW_PAGE_SIZE)
                    total += page.size
                    active += page.count { it.active }
                    outOfStock += page.count { it.active && it.stock <= 0 }
                    if (page.size < OVERVIEW_PAGE_SIZE) break
                    offset += page.size
                }
                productCount = total
                activeProductCount = active
                outOfStockCount = outOfStock
                productsLoaded = true
            }
            val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
            if (AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) {
                runCatching {
                    val repository = requireNotNull(app.supplierOrderRepository)
                    var offset = 0
                    var total = 0
                    var pending = 0
                    var unrecorded = 0
                    while (true) {
                        val page = repository.fetchQueuePage(offset, OVERVIEW_PAGE_SIZE)
                        total += page.rows.size
                        pending += page.rows.count { it.supplierStatus == "not_ordered" }
                        unrecorded += page.rows.count { it.supplierStatus == "unrecorded" }
                        if (!page.hasMore) break
                        require(page.nextOrderOffset > offset) {
                            "Supplier overview pagination did not advance."
                        }
                        offset = page.nextOrderOffset
                    }
                    supplierOrderCount = total
                    pendingSupplierOrderCount = pending
                    unrecordedSupplierOrderCount = unrecorded
                }
            }
            renderOverview()
        }
    }

    private fun renderOverview() {
        if (!::overview.isInitialized) return
        val parts = mutableListOf("সাপ্লায়ার $supplierCount")
        if (productsLoaded) {
            parts += "পণ্য $productCount"
            parts += "সক্রিয় $activeProductCount"
            parts += "স্টক শেষ $outOfStockCount"
        } else {
            parts += "পণ্য লোড হয়নি"
        }
        supplierOrderCount?.let { count ->
            parts += "Supplier-order $count"
            unrecordedSupplierOrderCount?.let { parts += "Tracking রেকর্ড নেই $it" }
            pendingSupplierOrderCount?.let { parts += "অর্ডার হয়নি $it" }
        }
        overview.text = parts.joinToString("  •  ")
    }

    private fun shareOperationalReport() {
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal
        val canReadOrders = AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)
        notice.text = "Supplier operational report তৈরি হচ্ছে…"
        scope.launch {
            try {
                val suppliers = requireNotNull(app.supplierRepository).fetchSuppliers()
                val products = mutableListOf<SupplierCatalogProduct>()
                var productOffset = 0
                while (true) {
                    val page = requireNotNull(app.supplierCatalogRepository)
                        .fetchProductsPage(productOffset, REPORT_PAGE_SIZE)
                    products.addAll(page)
                    if (page.size < REPORT_PAGE_SIZE) break
                    productOffset += page.size
                }

                val orders: List<SupplierOrderQueueItem>? = if (canReadOrders) {
                    val allOrders = mutableListOf<SupplierOrderQueueItem>()
                    var orderOffset = 0
                    while (true) {
                        val page = requireNotNull(app.supplierOrderRepository)
                            .fetchQueuePage(orderOffset, REPORT_PAGE_SIZE)
                        allOrders.addAll(page.rows)
                        if (!page.hasMore) break
                        require(page.nextOrderOffset > orderOffset) {
                            "Supplier order report pagination did not advance."
                        }
                        orderOffset = page.nextOrderOffset
                    }
                    allOrders
                } else null

                val csv = SupplierOperationalReportCsv.toCsv(suppliers, products, orders)
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Supplier Operational Report")
                    putExtra(Intent.EXTRA_TEXT, csv)
                }
                notice.text = "Operational report প্রস্তুত: ${suppliers.size} supplier, ${products.size} product" +
                    (orders?.let { ", ${it.size} supplier-order" } ?: ", order data এই role-এর জন্য উপলভ্য নয়")
                startActivity(Intent.createChooser(send, "Supplier Operational Report শেয়ার করুন"))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                notice.text = "Operational report তৈরি করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
            }
        }
    }

    private fun signOut() {
        val coordinator = app.authRuntime?.sessionCoordinator ?: return
        scope.launch {
            coordinator.signOut()
            startActivity(Intent(this@SupplierManagementActivity, MainActivity::class.java))
            finish()
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        const val REPORT_PAGE_SIZE = 50\n        const val OVERVIEW_PAGE_SIZE = 50
    }
}
        const val REPORT_PAGE_SIZE = 50
        const val OVERVIEW_PAGE_SIZE = 50