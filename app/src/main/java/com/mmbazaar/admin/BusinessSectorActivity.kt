package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.navigation.BusinessAppHeader
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry

import android.app.Activity
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.core.security.AdminPrincipal
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Parent launcher. It only routes to independently owned business applications;
 * business dashboards and module navigation live inside their own applications.
 */
class BusinessSectorActivity : Activity() {
    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var principal: AdminPrincipal? = null
    private var showingProfile = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        principal = ((app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal)
        val current = principal
        val allowed = current != null && (
            AdminAccessPolicy.allows(current, AdminAction.MANAGE_PRODUCTS) ||
                AdminAccessPolicy.allows(current, AdminAction.MANAGE_ORDERS) ||
                AdminAccessPolicy.allows(current, AdminAction.MANAGE_SETTINGS) ||
                AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF) ||
                AdminAccessPolicy.allows(current, AdminAction.VIEW_ACTIVITY)
            )
        if (!allowed) {
            finish()
            return
        }
        render()
        handlePendingParentRoute(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePendingParentRoute(intent)
    }

    private fun handlePendingParentRoute(source: Intent?) {
        val routeId = source?.getStringExtra(EXTRA_PARENT_ROUTE) ?: return
        source.removeExtra(EXTRA_PARENT_ROUTE)
        openParentRoute(routeId)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun render() {
        val current = principal ?: return
        val canOwn = AdminRouteRegistry.canOpen(
            "parent.app.own.dashboard", AdminRouteRegistry.AppOwner.OWN, current
        )
        val canSupplier = AdminRouteRegistry.canOpen(
            "parent.app.supplier.dashboard", AdminRouteRegistry.AppOwner.SUPPLIER, current
        )
        val canReseller = AdminRouteRegistry.canOpen(
            "parent.app.reseller.dashboard", AdminRouteRegistry.AppOwner.RESELLER, current
        )
        val canAdminTools = AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF) ||
            AdminAccessPolicy.allows(current, AdminAction.VIEW_ACTIVITY)

        val palette = AdminDesignTokens.light
        window.statusBarColor = palette.canvas
        window.navigationBarColor = palette.canvas
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.canvas)
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
        }
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(28))
        }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        showingProfile = false
        content.addView(BusinessAppHeader.create(
            activity = this,
            appIdentity = "PARENT ADMIN",
            pageTitle = "Business Applications",
            accentColor = palette.brandGold
        ) { showHeaderMenu() })

        content.addView(TextView(this).apply {
            text = "Business Applications"
            textSize = 23f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(palette.textPrimary)
            setPadding(0, dp(28), 0, dp(5))
        })
        content.addView(text(
            "প্রতিটি ব্যবসার জন্য আলাদা অ্যাপ, নিজস্ব Dashboard এবং নিজস্ব কাজের পরিবেশ।",
            13f,
            palette.textSecondary
        ).apply {
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, 0, 0, dp(22))
        })

        var visibleApps = 0
        if (canOwn) {
            content.addView(applicationEntry(
                number = "01",
                title = "MM BAZAAR OWN BUSINESS",
                subtitle = "নিজস্ব পণ্য, স্টক, অর্ডার, কাস্টমার ও আর্থিক কার্যক্রম",
                accent = palette.own,
                actionLabel = "Open Own Business"
            ) {
                startActivity(Intent(this, OwnBusinessWorkspaceActivity::class.java))
            }, entryParams())
            visibleApps++
        }
        if (canSupplier) {
            content.addView(applicationEntry(
                number = "02",
                title = "MM BAZAAR SUPPLIER",
                subtitle = "Supplier catalogue, supplier orders, collection ও settlement",
                accent = palette.supplier,
                actionLabel = "Open Supplier Business"
            ) {
                startActivity(Intent(this, SupplierBusinessWorkspaceActivity::class.java))
            }, entryParams())
            visibleApps++
        }
        if (canReseller) {
            content.addView(applicationEntry(
                number = "03",
                title = "MM BAZAAR RESELLER",
                subtitle = "Approved product feeds, reseller orders, margin ও settlement",
                accent = palette.reseller,
                actionLabel = "Open Reseller Business"
            ) {
                startActivity(Intent(this, ResellerBusinessActivity::class.java))
            }, entryParams())
            visibleApps++
        }

        if (visibleApps == 0) {
            content.addView(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(palette.surface, dp(16)).apply {
                    setStroke(dp(1), palette.border)
                }
                setPadding(dp(18), dp(18), dp(18), dp(18))
                addView(text("কোনো Business App access দেওয়া হয়নি", 15f, palette.textPrimary, true))
                addView(text(
                    "আপনার অ্যাকাউন্টে কোনো ব্যবসায়িক অ্যাপের প্রবেশাধিকার নেই। Parent Admin menu থেকে অনুমোদিত প্রশাসনিক কাজ ব্যবহার করুন।",
                    12f,
                    palette.textSecondary
                ).apply { setPadding(0, dp(7), 0, 0) })
            }, entryParams())
        }

        if (canAdminTools) {
            content.addView(text(
                "Parent-level administration",
                12f,
                palette.textTertiary,
                true
            ).apply { setPadding(0, dp(12), 0, dp(4)) })
            content.addView(text(
                "ব্যবসার নিজস্ব Dashboard ও Navigation সংশ্লিষ্ট অ্যাপের মধ্যেই থাকবে। Parent menu থেকে শুধু অনুমোদিত প্রশাসনিক গন্তব্য খুলবে।",
                12f,
                palette.textSecondary
            ).apply { setLineSpacing(dp(3).toFloat(), 1f) })
        }

        setContentView(root)
    }

    private fun applicationEntry(
        number: String,
        title: String,
        subtitle: String,
        accent: Int,
        actionLabel: String,
        onOpen: () -> Unit
    ) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        isClickable = true
        isFocusable = true
        contentDescription = "$title. $subtitle"
        background = rounded(AdminDesignTokens.light.surface, dp(18)).apply {
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
        setPadding(dp(18), dp(17), dp(18), dp(17))
        elevation = dp(1).toFloat()

        val identity = LinearLayout(this@BusinessSectorActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addView(TextView(this@BusinessSectorActivity).apply {
            text = number
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(accent)
            background = rounded(accent.withAlpha(24), dp(10))
        }, LinearLayout.LayoutParams(dp(38), dp(34)))
        identity.addView(TextView(this@BusinessSectorActivity).apply {
            text = "SEPARATE BUSINESS APP"
            textSize = 9f
            letterSpacing = .08f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(AdminDesignTokens.light.textTertiary)
            setPadding(dp(10), 0, 0, 0)
        })
        addView(identity)
        addView(TextView(this@BusinessSectorActivity).apply {
            text = title
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(AdminDesignTokens.light.textPrimary)
            setPadding(0, dp(15), 0, dp(5))
        })
        addView(TextView(this@BusinessSectorActivity).apply {
            text = subtitle
            textSize = 12f
            setTextColor(AdminDesignTokens.light.textSecondary)
            setLineSpacing(dp(2).toFloat(), 1f)
        })
        addView(TextView(this@BusinessSectorActivity).apply {
            text = actionLabel
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(AdminDesignTokens.light.onBrand)
            background = rounded(AdminDesignTokens.light.brandAction, dp(12))
            minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
            setPadding(dp(14), 0, dp(14), 0)
            setOnClickListener { onOpen() }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(16) })
        setOnClickListener { onOpen() }
    }

    private data class ParentMenuItem(val routeId: String, val title: String)

    private fun showHeaderMenu() {
        val current = principal ?: return
        val candidates = listOf(
            ParentMenuItem("parent.people.permissions", "People & Permissions"),
            ParentMenuItem("parent.activity.alerts", "Activity & Alerts"),
            ParentMenuItem("parent.global.overview", "Global Overview"),
            ParentMenuItem("parent.settings.root", "Settings & Control Center"),
            ParentMenuItem("parent.profile", "Profile"),
            ParentMenuItem("parent.session.sign_out", "Sign out")
        )
        val options = candidates.filter { item ->
            AdminRouteRegistry.canOpen(item.routeId, AdminRouteRegistry.AppOwner.PARENT, current)
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Parent Admin")
            .setItems(options.map { it.title }.toTypedArray()) { _, which ->
                options.getOrNull(which)?.let { openParentRoute(it.routeId) }
            }
            .show()
    }

    private fun openParentRoute(routeId: String) {
        val current = principal ?: return
        val contract = AdminRouteRegistry.screenContract(
            routeId, AdminRouteRegistry.AppOwner.PARENT, current
        ) ?: return
        when (val destination = AdminRouteRegistry.authorizedDestination(
            routeId, AdminRouteRegistry.AppOwner.PARENT, current
        ) ?: return) {
            is AdminRouteRegistry.Destination.Activity -> {
                val target = when (routeId) {
                    "parent.people.permissions" -> PeopleManagementActivity::class.java
                    "parent.activity.alerts" -> AdminActivityActivity::class.java
                    "parent.global.overview" -> GlobalOverviewActivity::class.java
                    else -> return
                }
                startActivity(Intent(this, target))
            }
            is AdminRouteRegistry.Destination.InActivity -> when (destination.screenKey) {
                "profile" -> showProfilePage(contract)
                else -> Unit
            }
            is AdminRouteRegistry.Destination.SessionAction -> signOut()
            else -> Unit
        }
    }

    private fun showProfilePage(contract: com.mmbazaar.admin.core.navigation.AdminScreenContractRegistry.ScreenContract) {
        showingProfile = true
        val current = principal ?: return
        val role = when (current) {
            is AdminPrincipal.AdminAccount -> "Admin account"
            else -> current::class.java.simpleName.ifBlank { "Authenticated account" }
        }
        val palette = AdminDesignTokens.light
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.canvas)
        }
        root.addView(BusinessAppHeader.create(
            activity = this,
            appIdentity = "PARENT ADMIN",
            pageTitle = contract.purpose,
            accentColor = palette.brandGold
        ) { render() })
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(24))
        }
        body.addView(text("Profile", 22f, palette.textPrimary, true))
        body.addView(text("Signed in", 14f, palette.textSecondary).apply {
            setPadding(0, dp(14), 0, dp(5))
        })
        body.addView(text("Account type: $role", 14f, palette.textPrimary))
        body.addView(TextView(this).apply {
            text = "Sign out"
            textSize = 14f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(palette.onBrand)
            background = rounded(palette.brandAction, dp(12))
            minHeight = dp(48)
            setOnClickListener { openParentRoute("parent.session.sign_out") }
        }, LinearLayout.LayoutParams(-1, dp(48)).apply { topMargin = dp(24) })
        root.addView(body)
        setContentView(root)
    }

    override fun onBackPressed() {
        if (showingProfile) render() else super.onBackPressed()
    }

    private fun signOut() {
        val coordinator = app.authRuntime?.sessionCoordinator ?: return
        scope.launch {
            runCatching { coordinator.signOut() }
            startActivity(Intent(this@BusinessSectorActivity, MainActivity::class.java))
            finish()
        }
    }

    private fun entryParams() = LinearLayout.LayoutParams(-1, -2).apply {
        bottomMargin = dp(14)
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private inner class HamburgerGlyph(context: android.content.Context, color: Int) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            strokeWidth = dp(2).toFloat()
            strokeCap = Paint.Cap.ROUND
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val left = width * .16f
            val right = width * .84f
            val first = height * .25f
            val middle = height * .5f
            val last = height * .75f
            canvas.drawLine(left, first, right, first, paint)
            canvas.drawLine(left, middle, right, middle, paint)
            canvas.drawLine(left, last, right, last, paint)
        }
    }

    private fun Int.withAlpha(alpha: Int): Int =
        (this and 0x00FFFFFF) or ((alpha.coerceIn(0, 255)) shl 24)

    companion object {
        const val EXTRA_PARENT_ROUTE = "extra_parent_route"
    }
}
