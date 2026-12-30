package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens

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
        val canReseller = current is AdminPrincipal.AdminAccount &&
            AdminAccessPolicy.allows(current, AdminAction.MANAGE_SETTINGS)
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

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        addMmBazaarBrandHeader(brand, dark = false)
        header.addView(brand, LinearLayout.LayoutParams(0, dp(56), 1f))
        val menuButton = FrameLayout(this).apply {
            contentDescription = "Parent Admin menu"
            isClickable = true
            isFocusable = true
            setBackground(rounded(palette.surface, dp(14)).apply {
                setStroke(dp(1), palette.border)
            })
            addView(HamburgerGlyph(this@BusinessSectorActivity, palette.textPrimary),
                FrameLayout.LayoutParams(dp(24), dp(24), Gravity.CENTER))
            setOnClickListener { showHeaderMenu(canAdminTools) }
        }
        header.addView(menuButton, LinearLayout.LayoutParams(dp(48), dp(48)).apply {
            marginStart = dp(10)
        })
        content.addView(header)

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
                val target = if (canSupplierProducts) SupplierManagementActivity::class.java
                    else SupplierOrdersActivity::class.java
                startActivity(Intent(this, target))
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

    private fun showHeaderMenu(canAdmin: Boolean) {
        val current = principal ?: return
        val options = mutableListOf<Pair<String, Class<out Activity>>>()
        if (AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF))
            options += "People & Permissions" to PeopleManagementActivity::class.java
        if (AdminAccessPolicy.allows(current, AdminAction.VIEW_ACTIVITY))
            options += "Activity & Alerts" to AdminActivityActivity::class.java
        if (AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF))
            options += "Global Overview" to GlobalOverviewActivity::class.java

        val labels = options.map { it.first }.toMutableList().apply {
            add("Profile")
            add("Sign out")
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Parent Admin")
            .setItems(labels.toTypedArray()) { _, which ->
                when {
                    which < options.size -> startActivity(Intent(this, options[which].second))
                    which == options.size -> showProfile()
                    else -> signOut()
                }
            }
            .show()
    }

    private fun showProfile() {
        val current = principal ?: return
        val role = when (current) {
            is AdminPrincipal.AdminAccount -> "Admin account"
            else -> current::class.java.simpleName.ifBlank { "Authenticated account" }
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Profile")
            .setMessage("Signed in\nAccount type: $role")
            .setPositiveButton("Close", null)
            .setNegativeButton("Sign out") { _, _ -> signOut() }
            .show()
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
}
