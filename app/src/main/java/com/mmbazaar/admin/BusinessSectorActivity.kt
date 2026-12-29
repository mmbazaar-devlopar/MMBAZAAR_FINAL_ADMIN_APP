package com.mmbazaar.admin

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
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

/** Global sector entry. Each business sector opens its own independent workspace. */
class BusinessSectorActivity : Activity() {
    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var principal: AdminPrincipal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        principal = ((app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)
            ?.principal)
        val current = principal
        val canEnterAnySector = current != null && (
            (AdminAccessPolicy.allows(current, AdminAction.MANAGE_PRODUCTS) && AdminAccessPolicy.allows(current, AdminAction.MANAGE_ORDERS)) ||
                AdminAccessPolicy.allows(current, AdminAction.MANAGE_PRODUCTS) ||
                AdminAccessPolicy.allows(current, AdminAction.MANAGE_ORDERS)
            )
        if (!canEnterAnySector) {
            finish()
            return
        }
        render()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun render() {
        val current = principal ?: return
        val canOwn = AdminAccessPolicy.allows(current, AdminAction.MANAGE_PRODUCTS) &&
            AdminAccessPolicy.allows(current, AdminAction.MANAGE_ORDERS)
        val canSupplierProducts = AdminAccessPolicy.allows(current, AdminAction.MANAGE_PRODUCTS)
        val canSupplierOrders = AdminAccessPolicy.allows(current, AdminAction.MANAGE_ORDERS)
        val canSupplier = canSupplierProducts || canSupplierOrders
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(24))
            setBackgroundColor(Color.rgb(246, 248, 251))
        }
        root.addView(TextView(this).apply {
            text = "MM BAZAAR"
            textSize = 13f
            letterSpacing = .14f
            setTextColor(Color.rgb(71, 85, 105))
        })
        root.addView(TextView(this).apply {
            text = "ব্যবসার সেক্টর নির্বাচন"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(15, 23, 42))
            setPadding(0, dp(8), 0, dp(4))
        })
        root.addView(TextView(this).apply {
            text = "প্রতিটি ব্যবসার তথ্য, কার্যপ্রবাহ ও হিসাব আলাদা রাখা হয়েছে।"
            textSize = 14f
            setTextColor(Color.rgb(71, 85, 105))
            setPadding(0, 0, 0, dp(20))
        })
        if (canOwn) root.addView(sectorCard(
            "MM BAZAAR",
            "নিজস্ব পণ্য, স্টক, ক্রয়, অর্ডার ও Finance",
            "নিজস্ব ব্যবসায় প্রবেশ"
        ) { startActivity(Intent(this, OwnBusinessWorkspaceActivity::class.java)) })
        if (canSupplier) root.addView(sectorCard(
            "MM BAZAAR (Supplier)",
            "সাপ্লায়ার প্রোফাইল/ক্যাটালগ অথবা Supplier Orders (role অনুযায়ী)",
            "সাপ্লায়ার ব্যবসায় প্রবেশ"
        ) {
            val target = if (canSupplierProducts) SupplierManagementActivity::class.java else SupplierOrdersActivity::class.java
            startActivity(Intent(this, target))
        })
        if (AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF)) root.addView(sectorCard(
            "Global Overview",
            "Own ও Supplier sector-এর আলাদা operational counts",
            "Overview খুলুন"
        ) { startActivity(Intent(this, GlobalOverviewActivity::class.java)) })
        if (AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF)) root.addView(sectorCard(
            "MM BAZAAR Admin",
            "কাস্টমার directory, staff directory ও role permissions",
            "Admin tools খুলুন"
        ) { startActivity(Intent(this, PeopleManagementActivity::class.java)) })
        if (AdminAccessPolicy.allows(current, AdminAction.VIEW_ACTIVITY)) root.addView(sectorCard(
            "Activity & Alerts",
            "Read-only activity log ও out-of-stock alerts",
            "Activity খুলুন"
        ) { startActivity(Intent(this, AdminActivityActivity::class.java)) })
        if (current is AdminPrincipal.AdminAccount &&
            AdminAccessPolicy.allows(current, AdminAction.MANAGE_SETTINGS)
        ) root.addView(sectorCard(
            "MM BAZAAR (Reseller)",
            "স্বাধীন Reseller policy, pricing, delivery ও payout settings",
            "রিসেলার ব্যবসায় প্রবেশ"
        ) { startActivity(Intent(this, ResellerBusinessActivity::class.java)) })
        root.addView(Button(this).apply {
            text = "সাইন আউট"
            isAllCaps = false
            setOnClickListener {
                val coordinator = app.authRuntime?.sessionCoordinator ?: return@setOnClickListener
                scope.launch {
                    runCatching { coordinator.signOut() }
                    startActivity(Intent(this@BusinessSectorActivity, MainActivity::class.java))
                    finish()
                }
            }
        })
        setContentView(ScrollView(this).apply { addView(root) })
    }

    private fun sectorCard(title: String, subtitle: String, action: String, enabled: Boolean = true, onClick: () -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(16))
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(Color.WHITE)
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.rgb(226, 232, 240))
            }
            alpha = if (enabled) 1f else .55f
            addView(TextView(this@BusinessSectorActivity).apply {
                text = title
                textSize = 18f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.rgb(15, 23, 42))
            })
            addView(TextView(this@BusinessSectorActivity).apply {
                text = subtitle
                textSize = 13f
                setTextColor(Color.rgb(71, 85, 105))
                setPadding(0, dp(5), 0, dp(10))
            })
            addView(Button(this@BusinessSectorActivity).apply {
                text = action
                isAllCaps = false
                isEnabled = enabled
                setOnClickListener { onClick() }
            })
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
        }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}
