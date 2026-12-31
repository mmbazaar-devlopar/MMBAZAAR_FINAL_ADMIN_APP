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
class BusinessSectorActivity : ScopedPreferencesActivity() {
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

        val palette = scopedPalette
        window.statusBarColor = palette.canvas
        window.navigationBarColor = palette.canvas
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (palette == AdminDesignTokens.dark) 0 else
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
            pageTitle = getString(R.string.parent_launcher_title),
            accentColor = palette.brandGold
        ) { showHeaderMenu() })

        content.addView(TextView(this).apply {
            text = getString(R.string.parent_launcher_title)
            textSize = 23f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(palette.textPrimary)
            setPadding(0, dp(28), 0, dp(5))
        })
        content.addView(text(
            getString(R.string.parent_launcher_description),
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
                title = getString(R.string.parent_own_app_title),
                subtitle = getString(R.string.parent_own_app_description),
                accent = palette.own,
                actionLabel = getString(R.string.parent_open_own_app)
            ) {
                startActivity(Intent(this, OwnBusinessWorkspaceActivity::class.java))
            }, entryParams())
            visibleApps++
        }
        if (canSupplier) {
            content.addView(applicationEntry(
                number = "02",
                title = getString(R.string.parent_supplier_app_title),
                subtitle = getString(R.string.parent_supplier_app_description),
                accent = palette.supplier,
                actionLabel = getString(R.string.parent_open_supplier_app)
            ) {
                startActivity(Intent(this, SupplierBusinessWorkspaceActivity::class.java))
            }, entryParams())
            visibleApps++
        }
        if (canReseller) {
            content.addView(applicationEntry(
                number = "03",
                title = getString(R.string.parent_reseller_app_title),
                subtitle = getString(R.string.parent_reseller_app_description),
                accent = palette.reseller,
                actionLabel = getString(R.string.parent_open_reseller_app)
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
                addView(text(getString(R.string.parent_no_business_access_title), 15f, palette.textPrimary, true))
                addView(text(
                    getString(R.string.parent_no_business_access_description),
                    12f,
                    palette.textSecondary
                ).apply { setPadding(0, dp(7), 0, 0) })
            }, entryParams())
        }

        if (canAdminTools) {
            content.addView(text(
                getString(R.string.parent_administration_title),
                12f,
                palette.textTertiary,
                true
            ).apply { setPadding(0, dp(12), 0, dp(4)) })
            content.addView(text(
                getString(R.string.parent_administration_description),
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
        contentDescription = getString(R.string.parent_app_card_accessibility, title, subtitle)
        background = rounded(scopedPalette.surface, dp(18)).apply {
            setStroke(dp(1), scopedPalette.border)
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
            text = getString(R.string.parent_separate_business_app)
            textSize = 9f
            letterSpacing = .08f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(scopedPalette.textTertiary)
            setPadding(dp(10), 0, 0, 0)
        })
        addView(identity)
        addView(TextView(this@BusinessSectorActivity).apply {
            text = title
            textSize = 16f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(scopedPalette.textPrimary)
            setPadding(0, dp(15), 0, dp(5))
        })
        addView(TextView(this@BusinessSectorActivity).apply {
            text = subtitle
            textSize = 12f
            setTextColor(scopedPalette.textSecondary)
            setLineSpacing(dp(2).toFloat(), 1f)
        })
        addView(TextView(this@BusinessSectorActivity).apply {
            text = actionLabel
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(scopedPalette.onBrand)
            background = rounded(scopedPalette.brandAction, dp(12))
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
            ParentMenuItem("parent.people.permissions", getString(R.string.parent_menu_people)),
            ParentMenuItem("parent.activity.alerts", getString(R.string.parent_menu_activity)),
            ParentMenuItem("parent.global.overview", getString(R.string.parent_menu_overview)),
            ParentMenuItem("parent.settings.root", getString(R.string.parent_menu_settings)),
            ParentMenuItem("parent.profile", getString(R.string.parent_menu_profile)),
            ParentMenuItem("parent.session.sign_out", getString(R.string.parent_menu_sign_out))
        )
        val options = candidates.filter { item ->
            AdminRouteRegistry.canOpen(item.routeId, AdminRouteRegistry.AppOwner.PARENT, current)
        }
        android.app.AlertDialog.Builder(this)
            .setTitle(getString(R.string.parent_admin_title))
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
            is AdminPrincipal.AdminAccount -> getString(R.string.parent_profile_admin_account)
            else -> current::class.java.simpleName.ifBlank { getString(R.string.parent_profile_authenticated_account) }
        }
        val palette = scopedPalette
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
        body.addView(text(getString(R.string.parent_menu_profile), 22f, palette.textPrimary, true))
        body.addView(text(getString(R.string.parent_profile_signed_in), 14f, palette.textSecondary).apply {
            setPadding(0, dp(14), 0, dp(5))
        })
        body.addView(text(getString(R.string.parent_profile_account_type, role), 14f, palette.textPrimary))
        body.addView(TextView(this).apply {
            text = getString(R.string.parent_menu_sign_out)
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
