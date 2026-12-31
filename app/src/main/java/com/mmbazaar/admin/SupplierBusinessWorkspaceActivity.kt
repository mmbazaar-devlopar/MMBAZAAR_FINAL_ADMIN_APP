package com.mmbazaar.admin

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.navigation.BusinessAppHeader
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Supplier-owned application shell. It reads only Supplier repositories and keeps each module as a full-page destination. */
class SupplierBusinessWorkspaceActivity : ScopedPreferencesActivity() {
    override fun preferencesScopeKey(): String = "supplier"

    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val palette get() = scopedPalette
    private lateinit var summary: LinearLayout
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        val allowed = AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS) ||
            AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)
        if (!allowed) {
            finish()
            return
        }
        buildDashboard()
        loadSnapshot()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildDashboard() {
        window.statusBarColor = palette.canvas
        window.navigationBarColor = palette.canvas
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (palette == AdminDesignTokens.dark) 0 else
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.canvas)
        }
        root.addView(BusinessAppHeader.create(
            activity = this,
            appIdentity = "SUPPLIER BUSINESS",
            pageTitle = "সাপ্লায়ার ড্যাশবোর্ড",
            accentColor = palette.supplier
        ) { showDrawer() })

        val scroll = ScrollView(this).apply { isFillViewport = true }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
        }
        scroll.addView(page)
        page.addView(label("MM BAZAAR  /  SUPPLIER BUSINESS", 10f, palette.supplier, true))
        page.addView(label("সাপ্লায়ার ড্যাশবোর্ড", 24f, palette.textPrimary, true).apply {
            setPadding(0, dp(6), 0, dp(4))
        })
        page.addView(label(
            "সাপ্লায়ার ক্যাটালগ, অর্ডার হ্যান্ডঅফ, fulfilment এবং settlement-এর নিজস্ব কর্মপরিবেশ।",
            12f, palette.textSecondary
        ).apply { setLineSpacing(dp(3).toFloat(), 1f) })
        status = label("সাপ্লায়ার ব্যবসার তথ্য লোড হচ্ছে…", 12f, palette.textSecondary)
        page.addView(status, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(18)
            bottomMargin = dp(10)
        })
        summary = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(summary)
        page.addView(label("BUSINESS MODULES", 10f, palette.textTertiary, true).apply {
            setPadding(0, dp(22), 0, dp(10))
            letterSpacing = .08f
        })
        if (routeAllowed("supplier.profiles.list")) {
            page.addView(moduleCard("সাপ্লায়ার ব্যবস্থাপনা", "Supplier profile, contact ও source configuration") {
                open(SupplierManagementActivity::class.java)
            }, moduleParams())
        }
        if (routeAllowed("supplier.catalogue.list")) {
            page.addView(moduleCard("সাপ্লায়ার ক্যাটালগ", "Supplier product, availability ও catalogue controls") {
                open(SupplierCatalogActivity::class.java)
            }, moduleParams())
        }
        if (routeAllowed("supplier.orders.queue")) {
            page.addView(moduleCard("সাপ্লায়ার অর্ডার", "Supplier-wise order handoff, acknowledgement ও tracking") {
                open(SupplierOrdersActivity::class.java)
            }, moduleParams())
        }
        if (routeAllowed("supplier.support.queue")) {
            page.addView(moduleCard("Supplier Support", "Supplier-scoped support case, internal notes, SLA ও private attachments") {
                open(SupplierSupportActivity::class.java)
            }, moduleParams())
        }
        if (routeAllowed("supplier.finance.overview")) {
            page.addView(moduleCard("Supplier Finance", "Supplier receivable, remittance ও settlement records") {
                open(SupplierFinanceActivity::class.java)
            }, moduleParams())
        }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun loadSnapshot() {
        scope.launch {
            status.text = "সাপ্লায়ার প্রোফাইল, ক্যাটালগ ও অর্ডার সারাংশ লোড হচ্ছে…"
            try {
                val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
                var suppliers = 0
                var products = 0
                var active = 0
                var unavailable = 0
                if (AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS)) {
                    suppliers = requireNotNull(app.supplierRepository).fetchSuppliers().size
                    var offset = 0
                    while (true) {
                        val page = requireNotNull(app.supplierCatalogRepository).fetchProductsPage(offset, PAGE_SIZE)
                        products += page.size
                        active += page.count { it.active }
                        unavailable += page.count { it.active && it.stock <= 0 }
                        if (page.size < PAGE_SIZE) break
                        offset += page.size
                    }
                }
                var totalOrders: Int? = null
                var pendingOrders: Int? = null
                var unrecordedOrders: Int? = null
                if (routeAllowed("supplier.orders.queue")) {
                    var offset = 0
                    var total = 0
                    var pending = 0
                    var unrecorded = 0
                    while (true) {
                        val page = requireNotNull(app.supplierOrderRepository).fetchQueuePage(offset, PAGE_SIZE)
                        total += page.rows.size
                        pending += page.rows.count { it.supplierStatus == "not_ordered" }
                        unrecorded += page.rows.count { it.supplierStatus == "unrecorded" }
                        if (!page.hasMore) break
                        require(page.nextOrderOffset > offset) { "Supplier order pagination did not advance." }
                        offset = page.nextOrderOffset
                    }
                    totalOrders = total
                    pendingOrders = pending
                    unrecordedOrders = unrecorded
                }
                renderSnapshot(suppliers, products, active, unavailable, totalOrders, pendingOrders, unrecordedOrders)
                status.text = "উপলভ্য Supplier Business source data থেকে সর্বশেষ সারাংশ"
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                status.text = "ড্যাশবোর্ডের তথ্য লোড করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}"
            }
        }
    }

    private fun renderSnapshot(
        suppliers: Int, products: Int, active: Int, unavailable: Int,
        orders: Int?, pending: Int?, unrecorded: Int?
    ) {
        summary.removeAllViews()
        val rows = mutableListOf(
            listOf("সাপ্লায়ার প্রোফাইল", suppliers.toString()),
            listOf("ক্যাটালগ পণ্য", products.toString()),
            listOf("সক্রিয় পণ্য", active.toString()),
            listOf("স্টক শূন্য • সক্রিয়", unavailable.toString())
        )
        if (orders != null) {
            rows += listOf("Supplier order record", orders.toString())
            rows += listOf("Supplier acknowledgement pending", (pending ?: 0).toString())
            rows += listOf("Tracking record অনুপস্থিত", (unrecorded ?: 0).toString())
        }
        rows.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { item ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    background = rounded(palette.surface, 14, palette.border)
                    setPadding(dp(13), dp(13), dp(12), dp(13))
                    addView(label(item[0], 11f, palette.textSecondary))
                    addView(label(item[1], 22f, palette.textPrimary, true).apply {
                        setPadding(0, dp(5), 0, 0)
                    })
                }
                row.addView(card, LinearLayout.LayoutParams(0, -2, 1f).apply {
                    marginEnd = dp(7)
                })
            }
            if (pair.size == 1) row.addView(android.view.View(this), LinearLayout.LayoutParams(0, 1, 1f))
            summary.addView(row, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
    }

    private fun moduleCard(title: String, description: String, action: () -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            isClickable = true
            isFocusable = true
            background = rounded(palette.surface, 15, palette.border)
            setPadding(dp(15), dp(14), dp(15), dp(14))
            addView(label(title, 15f, palette.textPrimary, true))
            addView(label(description, 11f, palette.textSecondary).apply {
                setPadding(0, dp(5), 0, dp(10))
            })
            addView(label("খুলুন  ›", 12f, palette.supplier, true))
            setOnClickListener { action() }
        }

    private fun showDrawer() {
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
            ?: return
        val dialog = Dialog(this)
        val scroll = ScrollView(this).apply { setBackgroundColor(palette.surface) }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(24), dp(16), dp(24))
        }
        content.addView(label("MM BAZAAR", 10f, palette.textTertiary, true))
        content.addView(label("SUPPLIER BUSINESS", 19f, palette.supplier, true).apply {
            setPadding(0, dp(6), 0, dp(20))
        })
        drawerSection(content, "OVERVIEW")
        drawerItem(content, "ড্যাশবোর্ড", "supplier.dashboard.home", true) { dialog.dismiss() }
        if (routeAllowed("supplier.profiles.list") || routeAllowed("supplier.catalogue.list")) {
            drawerSection(content, "SUPPLIER OPERATIONS")
            drawerItem(content, "সাপ্লায়ার ব্যবস্থাপনা", "supplier.profiles.list") {
                dialog.dismiss(); open(SupplierManagementActivity::class.java)
            }
            drawerItem(content, "সাপ্লায়ার ক্যাটালগ", "supplier.catalogue.list") {
                dialog.dismiss(); open(SupplierCatalogActivity::class.java)
            }
        }
        if (AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) {
            drawerSection(content, "ORDERS & FULFILMENT")
            drawerItem(content, "সাপ্লায়ার অর্ডার", "supplier.orders.queue") {
                dialog.dismiss(); open(SupplierOrdersActivity::class.java)
            }
            drawerItem(content, "Supplier Support", "supplier.support.queue") {
                dialog.dismiss(); open(SupplierSupportActivity::class.java)
            }
        }
        if (routeAllowed("supplier.finance.overview")) {
            drawerSection(content, "FINANCE")
            drawerItem(content, "Supplier Finance", "supplier.finance.overview") {
                dialog.dismiss(); open(SupplierFinanceActivity::class.java)
            }
        }
        if (routeAllowed("supplier.settings.root")) {
            drawerItem(content, "Settings & Control Center", "supplier.settings.root") {
                dialog.dismiss()
                startActivity(Intent(this, SettingsControlCenterActivity::class.java)
                    .putExtra(SettingsControlCenterActivity.EXTRA_SCOPE, "supplier"))
            }
        }
        content.addView(android.view.View(this).apply { setBackgroundColor(palette.divider) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(18); bottomMargin = dp(12) })
        drawerItem(content, "ব্যবসার অ্যাপ নির্বাচন", "supplier.navigation.app_switcher") {
            dialog.dismiss()
            startActivity(Intent(this, BusinessSectorActivity::class.java))
            finish()
        }
        drawerItem(content, "সাইন আউট", "supplier.session.sign_out", destructive = true) {
            dialog.dismiss(); signOut()
        }
        scroll.addView(content)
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
        parent.addView(label(title, 10f, palette.textTertiary, true).apply {
            letterSpacing = .08f
            setPadding(dp(2), dp(12), 0, dp(6))
        })
    }

    private fun routeAllowed(routeId: String): Boolean {
        val principal = (app.authRuntime?.sessionCoordinator?.state as?
            AdminSessionState.Authenticated)?.principal ?: return false
        val route = AdminRouteRegistry.find(routeId) ?: return false
        val destination = AdminRouteRegistry.authorizedDestination(
            routeId, AdminRouteRegistry.AppOwner.SUPPLIER, principal
        ) ?: return false
        return when (route.destinationType) {
            AdminRouteRegistry.DestinationType.FULL_PAGE_ACTIVITY,
            AdminRouteRegistry.DestinationType.FULL_PAGE_IN_ACTIVITY,
            AdminRouteRegistry.DestinationType.RECORD_DETAIL ->
                AdminRouteRegistry.screenContract(
                    routeId, AdminRouteRegistry.AppOwner.SUPPLIER, principal
                ) != null
            else -> destination !is AdminRouteRegistry.Destination.ExternalHandoff ||
                route.deepLinkPolicy != AdminRouteRegistry.DeepLinkPolicy.DISABLED
        }
    }

    private fun drawerItem(
        parent: LinearLayout, title: String, actionId: String,
        selected: Boolean = false, destructive: Boolean = false, action: () -> Unit
    ) {
        if (!routeAllowed(actionId)) return
        parent.addView(TextView(this).apply {
            text = title
            textSize = 14f
            gravity = Gravity.CENTER_VERTICAL
            setTextColor(when {
                destructive -> AdminDesignTokens.Status.error
                selected -> palette.supplier
                else -> palette.textPrimary
            })
            typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
            setPadding(dp(12), 0, dp(8), 0)
            tag = actionId
            isClickable = true
            isFocusable = true
            val value = android.util.TypedValue()
            theme.resolveAttribute(android.R.attr.selectableItemBackground, value, true)
            background = if (value.resourceId != 0) getDrawable(value.resourceId) else ColorDrawable(Color.TRANSPARENT)
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, dp(AdminDesignTokens.Layout.touchTargetMinDp)))
    }

    private fun open(destination: Class<out Activity>) {
        startActivity(Intent(this, destination))
    }

    private fun signOut() {
        val coordinator = app.authRuntime?.sessionCoordinator ?: return
        scope.launch {
            coordinator.signOut()
            startActivity(Intent(this@SupplierBusinessWorkspaceActivity, MainActivity::class.java))
            finish()
        }
    }

    private fun moduleParams() = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) }
    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }
    private fun rounded(color: Int, radius: Int, stroke: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), stroke)
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object { const val PAGE_SIZE = 50 }
}
