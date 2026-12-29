package com.mmbazaar.admin

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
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

/** First authenticated landing screen. Business sectors stay independently routed. */
class BusinessSectorActivity : Activity() {
    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var principal: AdminPrincipal? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        principal = ((app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal)
        val current = principal
        val allowed = current != null && (
            AdminAccessPolicy.allows(current, AdminAction.MANAGE_PRODUCTS) ||
                AdminAccessPolicy.allows(current, AdminAction.MANAGE_ORDERS))
        if (!allowed) { finish(); return }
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
        window.statusBarColor = BG
        window.navigationBarColor = BG

        val scroll = ScrollView(this).apply { isFillViewport = true; setBackgroundColor(BG) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(26))
        }
        scroll.addView(page)

        val top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val brandMark = TextView(this).apply {
            text = "M"; textSize = 20f; gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD; setTextColor(NAVY)
            background = rounded(MINT, dp(13))
        }
        top.addView(brandMark, LinearLayout.LayoutParams(dp(44), dp(44)))
        val brandText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
            addView(txt("MM BAZAAR", 14f, NAVY, true))
            addView(txt("ADMIN WORKSPACE", 10f, MUTED, true))
        }
        top.addView(brandText, LinearLayout.LayoutParams(0, -2, 1f))
        top.addView(txt("●  SECURE", 10f, GREEN, true))
        page.addView(top)

        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(NAVY, Color.rgb(27, 61, 84))).apply { cornerRadius = dp(23).toFloat() }
            setPadding(dp(20), dp(22), dp(20), dp(22))
        }
        welcome.addView(txt("ADMIN DASHBOARD", 10f, MINT, true))
        welcome.addView(TextView(this).apply {
            text = "স্বাগতম,\nআপনার workspace প্রস্তুত।"
            textSize = 25f; setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setLineSpacing(dp(3).toFloat(), 1f)
            setPadding(0, dp(9), 0, dp(7))
        })
        welcome.addView(txt("যে ব্যবসাটি পরিচালনা করবেন সেটি নির্বাচন করুন। প্রতিটি সেক্টরের ডেটা ও কার্যপ্রবাহ আলাদা।", 12f, Color.rgb(205, 220, 231)))
        page.addView(welcome, spaced(dp(22)))

        page.addView(txt("আপনার ব্যবসা", 20f, NAVY, true), spaced(dp(3)))
        page.addView(txt("একটি সেক্টর বেছে নিয়ে কাজ শুরু করুন", 12f, MUTED), spaced(dp(3)))

        if (canOwn) page.addView(sectorCard(
            "01", "OWN BUSINESS", "নিজস্ব ব্যবসা",
            "নিজস্ব পণ্য, ইনভেন্টরি, ক্রয়, অর্ডার ও Finance",
            "নিজস্ব ব্যবসায় প্রবেশ", MINT
        ) { startActivity(Intent(this, OwnBusinessWorkspaceActivity::class.java)) }, spaced(dp(12)))

        if (canSupplier) page.addView(sectorCard(
            "02", "SUPPLIER BUSINESS", "সাপ্লায়ার ব্যবসা",
            "সাপ্লায়ার প্রোফাইল, ক্যাটালগ, পণ্য ও Supplier Orders",
            "সাপ্লায়ার ব্যবসায় প্রবেশ", Color.rgb(190, 211, 255)
        ) {
            val target = if (canSupplierProducts) SupplierManagementActivity::class.java else SupplierOrdersActivity::class.java
            startActivity(Intent(this, target))
        }, spaced(dp(12)))

        if (current is AdminPrincipal.AdminAccount &&
            AdminAccessPolicy.allows(current, AdminAction.MANAGE_SETTINGS)
        ) page.addView(sectorCard(
            "03", "RESELLER BUSINESS", "রিসেলার ব্যবসা",
            "স্বাধীন Reseller policy, pricing, delivery ও payout settings",
            "রিসেলার ব্যবসায় প্রবেশ", Color.rgb(255, 218, 164)
        ) { startActivity(Intent(this, ResellerBusinessActivity::class.java)) }, spaced(dp(12)))

        val adminAllowed = AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF)
        val activityAllowed = AdminAccessPolicy.allows(current, AdminAction.VIEW_ACTIVITY)
        if (adminAllowed || activityAllowed) {
            page.addView(txt("ADMIN TOOLS", 11f, MUTED, true), spaced(dp(22)))
            val toolsCard = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded(Color.WHITE, dp(18))
                setPadding(dp(16), dp(6), dp(16), dp(6))
            }
            if (adminAllowed) toolsCard.addView(toolRow("Global Overview", "সেক্টরভিত্তিক অপারেশনাল সারাংশ", "↗") {
                startActivity(Intent(this, GlobalOverviewActivity::class.java))
            })
            if (adminAllowed) toolsCard.addView(divider())
            if (adminAllowed) toolsCard.addView(toolRow("People & Permissions", "কাস্টমার, স্টাফ ও অ্যাক্সেস নিয়ন্ত্রণ", "↗") {
                startActivity(Intent(this, PeopleManagementActivity::class.java))
            })
            if (activityAllowed) toolsCard.addView(divider())
            if (activityAllowed) toolsCard.addView(toolRow("Activity & Alerts", "অ্যাক্টিভিটি লগ ও স্টক অ্যালার্ট", "↗") {
                startActivity(Intent(this, AdminActivityActivity::class.java))
            })
            page.addView(toolsCard, spaced(dp(9)))
        }

        val footer = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(20), 0, 0)
        }
        footer.addView(txt("MM BAZAAR ADMIN  •  SECURE SESSION", 9f, MUTED, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        val signOut = TextView(this).apply {
            text = "সাইন আউট"; textSize = 12f; typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(185, 55, 55)); setPadding(dp(12), dp(10), dp(4), dp(10))
            setOnClickListener { signOut() }
        }
        footer.addView(signOut)
        page.addView(footer)
        setContentView(scroll)
    }

    private fun sectorCard(
        number: String, code: String, title: String, description: String,
        action: String, accent: Int, onClick: () -> Unit
    ) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Color.WHITE, dp(20)).apply {
            setStroke(dp(1), Color.rgb(228, 234, 240))
        }
        setPadding(dp(17), dp(17), dp(17), dp(16))
        elevation = dp(2).toFloat()
        val head = LinearLayout(this@BusinessSectorActivity).apply { gravity = Gravity.CENTER_VERTICAL }
        val badge = TextView(this@BusinessSectorActivity).apply {
            text = number; textSize = 12f; gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD; setTextColor(NAVY)
            background = rounded(accent, dp(10))
        }
        head.addView(badge, LinearLayout.LayoutParams(dp(38), dp(34)))
        head.addView(txt(code, 10f, MUTED, true).apply { setPadding(dp(10), 0, 0, 0) })
        addView(head)
        addView(txt(title, 19f, NAVY, true).apply { setPadding(0, dp(13), 0, dp(4)) })
        addView(txt(description, 12f, MUTED).apply { setLineSpacing(dp(2).toFloat(), 1f) })
        val button = TextView(this@BusinessSectorActivity).apply {
            text = "$action   →"; textSize = 13f; typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER; setTextColor(NAVY)
            background = rounded(accent, dp(12))
            setPadding(dp(14), 0, dp(14), 0)
            setOnClickListener { onClick() }
        }
        addView(button, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(15) })
        setOnClickListener { onClick() }
    }

    private fun toolRow(title: String, subtitle: String, arrow: String, action: () -> Unit) =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(12), 0, dp(12))
            val texts = LinearLayout(this@BusinessSectorActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(txt(title, 14f, NAVY, true))
                addView(txt(subtitle, 11f, MUTED).apply { setPadding(0, dp(3), 0, 0) })
            }
            addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
            addView(txt(arrow, 19f, MUTED, true))
            setOnClickListener { action() }
        }

    private fun divider() = View(this).apply {
        setBackgroundColor(Color.rgb(238, 242, 246))
        layoutParams = LinearLayout.LayoutParams(-1, dp(1))
    }

    private fun signOut() {
        val coordinator = app.authRuntime?.sessionCoordinator ?: return
        scope.launch {
            runCatching { coordinator.signOut() }
            startActivity(Intent(this@BusinessSectorActivity, MainActivity::class.java))
            finish()
        }
    }

    private fun txt(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value; textSize = size; setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius.toFloat()
    }

    private fun spaced(top: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = top }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val NAVY = Color.rgb(15, 39, 58)
        val BG = Color.rgb(245, 248, 251)
        val MUTED = Color.rgb(104, 121, 137)
        val MINT = Color.rgb(112, 231, 190)
        val GREEN = Color.rgb(28, 145, 105)
    }
}
