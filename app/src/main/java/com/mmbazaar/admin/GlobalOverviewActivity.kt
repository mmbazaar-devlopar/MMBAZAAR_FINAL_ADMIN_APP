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
        root.addView(ParentAdminNavigation.header(this, "Independent Business Workspaces"))
        root.addView(label(
            "Own Business, Supplier Business এবং Reseller Business সম্পূর্ণ আলাদা workspace। " +
                "এই Admin hub কোনো sector-এর business data পড়ে না, একত্র করে না বা এক sector থেকে অন্য sector-এ প্রবেশ করে না।",
            14f, MUTED
        ))
        root.addView(label("প্রতিটি মডেলের তথ্য তার নিজস্ব workspace-এ দেখুন।", 13f, INK, true))
        if (AdminRouteRegistry.canOpen(
                "parent.app.own.dashboard", AdminRouteRegistry.AppOwner.OWN, principal
            )) {
            addDestination(root, "Own Business", "নিজস্ব পণ্য, স্টক, অর্ডার ও হিসাব") {
                startActivity(Intent(this, OwnBusinessWorkspaceActivity::class.java))
            }
        }
        if (AdminRouteRegistry.canOpen(
                "parent.app.supplier.dashboard", AdminRouteRegistry.AppOwner.SUPPLIER, principal
            )) {
            addDestination(root, "Supplier Business", "সাপ্লায়ার, catalogue, supplier order ও finance") {
                startActivity(Intent(this, SupplierBusinessWorkspaceActivity::class.java))
            }
        }
        if (AdminRouteRegistry.canOpen(
                "parent.app.reseller.dashboard", AdminRouteRegistry.AppOwner.RESELLER, principal
            )) {
            addDestination(root, "Reseller Business", "Reseller policy, catalogue, profile ও order") {
                startActivity(Intent(this, ResellerBusinessActivity::class.java))
            }
        }
        root.addView(Button(this).apply {
            text = "ফিরে যান"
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
                text = "Workspace খুলুন"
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
