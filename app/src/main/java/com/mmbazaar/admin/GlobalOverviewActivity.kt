package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.navigation.AdminRouteRegistry

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction

/**
 * Admin navigation hub only. It intentionally does not read or aggregate business-sector data.
 * Each sector owns its data, repositories, calculations and operational dashboard.
 */
class GlobalOverviewActivity : ScopedPreferencesActivity() {
    private val app get() = application as AdminApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_STAFF)) {
            finish()
            return
        }

        window.statusBarColor = BACKGROUND
        window.navigationBarColor = BACKGROUND
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(18))
            setBackgroundColor(BACKGROUND)
        }
        root.addView(ParentAdminNavigation.header(this, getString(R.string.global_overview_title)))
        root.addView(label(
            getString(R.string.global_overview_description),
            14f, MUTED
        ))
        root.addView(label(getString(R.string.global_overview_instruction), 13f, INK, true))
        if (AdminRouteRegistry.canOpen(
                "parent.app.own.dashboard", AdminRouteRegistry.AppOwner.OWN, principal
            )) {
            addDestination(root, getString(R.string.business_own), getString(R.string.global_own_description)) {
                startActivity(Intent(this, OwnBusinessWorkspaceActivity::class.java))
            }
        }
        if (AdminRouteRegistry.canOpen(
                "parent.app.supplier.dashboard", AdminRouteRegistry.AppOwner.SUPPLIER, principal
            )) {
            addDestination(root, getString(R.string.business_supplier), getString(R.string.global_supplier_description)) {
                startActivity(Intent(this, SupplierBusinessWorkspaceActivity::class.java))
            }
        }
        if (AdminRouteRegistry.canOpen(
                "parent.app.reseller.dashboard", AdminRouteRegistry.AppOwner.RESELLER, principal
            )) {
            addDestination(root, getString(R.string.business_reseller), getString(R.string.global_reseller_description)) {
                startActivity(Intent(this, ResellerBusinessActivity::class.java))
            }
        }
        root.addView(Button(this).apply {
            text = getString(R.string.common_back)
            isAllCaps = false
            setOnClickListener { finish() }
        }, spaced())
        setContentView(root)
    }

    private fun addDestination(root: LinearLayout, title: String, detail: String, action: () -> Unit) {
        root.addView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            setBackgroundColor(Color.WHITE)
            addView(label(title, 18f, INK, true))
            addView(label(detail, 12f, MUTED))
            addView(Button(this@GlobalOverviewActivity).apply {
                text = getString(R.string.global_open_workspace)
                isAllCaps = false
                setOnClickListener { action() }
            })
        }, spaced())
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = android.graphics.Typeface.DEFAULT_BOLD
            setPadding(0, dp(5), 0, dp(5))
        }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(12) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private val INK get() = scopedPalette.textPrimary
    private val MUTED get() = scopedPalette.textSecondary
    private val BACKGROUND get() = scopedPalette.canvas

    private companion object {

    }
}
