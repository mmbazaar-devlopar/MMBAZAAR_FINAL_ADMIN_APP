package com.mmbazaar.admin

import android.app.Activity
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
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

/** Main authenticated control dashboard. Business sectors remain independently routed. */
class BusinessSectorActivity : Activity() {
    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var principal: AdminPrincipal? = null
    private lateinit var scroll: ScrollView
    private lateinit var page: LinearLayout
    private var businessY = 0
    private var adminY = 0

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
        val canReseller = current is AdminPrincipal.AdminAccount &&
            AdminAccessPolicy.allows(current, AdminAction.MANAGE_SETTINGS)
        val adminAllowed = AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF)
        val activityAllowed = AdminAccessPolicy.allows(current, AdminAction.VIEW_ACTIVITY)
        val canAdminTools = adminAllowed || activityAllowed

        window.statusBarColor = BG
        window.navigationBarColor = NAVY
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG)
        }
        scroll = ScrollView(this).apply { isFillViewport = true; clipToPadding = false }
        page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(22))
        }
        scroll.addView(page)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brandColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addMmBazaarBrandHeader(brandColumn)
        header.addView(brandColumn, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(TextView(this).apply {
            text = "●  SECURE"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(GREEN)
            background = rounded(Color.rgb(226, 247, 239), 30)
            setPadding(dp(11), dp(8), dp(11), dp(8))
        })
        page.addView(header, spaced(0))

        val welcome = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(NAVY, Color.rgb(29, 69, 91))).apply { cornerRadius = dp(24).toFloat() }
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        welcome.addView(txt("MM BAZAAR  /  CONTROL CENTER", 10f, MINT, true))
        welcome.addView(TextView(this).apply {
            text = "স্বাগতম, Admin"
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(0, dp(8), 0, dp(4))
        })
        welcome.addView(txt("আপনার তিনটি স্বাধীন ব্যবসায়িক সিস্টেম এক জায়গা থেকে পরিচালনা করুন।", 12f, Color.rgb(211, 224, 233)))
        val chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(15), 0, 0)
        }
        chips.addView(chip("৩টি Business Model"))
        chips.addView(chip(" পৃথক Workspace").apply { setPadding(dp(9), dp(7), dp(9), dp(7)) })
        welcome.addView(chips)
        page.addView(welcome, spaced(dp(14)))

        page.addView(txt("AT A GLANCE", 10f, MUTED, true), spaced(dp(18)))
        page.addView(txt("Business structure", 20f, NAVY, true), spaced(dp(4)))
        page.addView(txt("এগুলো ব্যবসার কাঠামোগত অনুপাত, বিক্রি বা আয়ের পরিসংখ্যান নয়।", 11f, MUTED), spaced(dp(3)))

        val chartCard = card()
        chartCard.addView(txt("তিনটি স্বাধীন ব্যবসা", 14f, NAVY, true))
        chartCard.addView(txt("প্রতিটি মডেলের নিজস্ব ডেটা, অর্ডার ও পরিচালনা ব্যবস্থা", 10f, MUTED).apply {
            setPadding(0, dp(3), 0, dp(4))
        })
        chartCard.addView(StructureDonut(this), LinearLayout.LayoutParams(-1, dp(164)))
        val legend = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        legend.addView(legendItem(MINT, "Own"))
        legend.addView(legendItem(BLUE, "Supplier"))
        legend.addView(legendItem(ORANGE, "Reseller"))
        chartCard.addView(legend)
        page.addView(chartCard, spaced(dp(10)))

        val accessCard = card()
        accessCard.addView(txt("আপনার Access Overview", 14f, NAVY, true))
        accessCard.addView(txt("বর্তমান Admin permission অনুযায়ী প্রবেশযোগ্য বিভাগ", 10f, MUTED).apply {
            setPadding(0, dp(3), 0, dp(6))
        })
        val accessValues = listOf(
            "Own" to if (canOwn) 1 else 0,
            "Supplier" to if (canSupplier) 1 else 0,
            "Reseller" to if (canReseller) 1 else 0,
            "Admin tools" to if (canAdminTools) 1 else 0
        )
        accessCard.addView(AccessBars(this, accessValues), LinearLayout.LayoutParams(-1, dp(142)))
        page.addView(accessCard, spaced(dp(10)))

        businessY = page.childCount
        page.addView(sectionHeading("BUSINESS WORKSPACES", "যে ব্যবসাটি পরিচালনা করবেন সেটি নির্বাচন করুন"), spaced(dp(22)))
        if (canOwn) page.addView(sectorCard("01", "OWN BUSINESS", "নিজস্ব ব্যবসা",
            "নিজস্ব পণ্য, ইনভেন্টরি, ক্রয়, অর্ডার ও Finance", "নিজস্ব ব্যবসায় প্রবেশ", MINT
        ) { startActivity(Intent(this, OwnBusinessWorkspaceActivity::class.java)) }, spaced(dp(12)))

        if (canSupplier) page.addView(sectorCard("02", "SUPPLIER BUSINESS", "সাপ্লায়ার ব্যবসা",
            "সাপ্লায়ার প্রোফাইল, ক্যাটালগ, পণ্য ও Supplier Orders", "সাপ্লায়ার ব্যবসায় প্রবেশ", BLUE
        ) {
            val target = if (canSupplierProducts) SupplierManagementActivity::class.java else SupplierOrdersActivity::class.java
            startActivity(Intent(this, target))
        }, spaced(dp(12)))

        if (canReseller) page.addView(sectorCard("03", "RESELLER BUSINESS", "রিসেলার ব্যবসা",
            "স্বাধীন Reseller policy, pricing, delivery ও payout settings", "রিসেলার ব্যবসায় প্রবেশ", ORANGE
        ) { startActivity(Intent(this, ResellerBusinessActivity::class.java)) }, spaced(dp(12)))

        adminY = page.childCount
        if (canAdminTools) {
            page.addView(sectionHeading("GLOBAL ADMINISTRATION", "সিস্টেম ও অ্যাক্সেস পরিচালনা"), spaced(dp(22)))
            val toolsCard = card()
            if (adminAllowed) toolsCard.addView(toolRow("Global Overview", "সেক্টরভিত্তিক অপারেশনাল সারাংশ", "⌁") {
                startActivity(Intent(this, GlobalOverviewActivity::class.java))
            })
            if (adminAllowed) toolsCard.addView(divider())
            if (adminAllowed) toolsCard.addView(toolRow("People & Permissions", "স্টাফ ও অ্যাক্সেস নিয়ন্ত্রণ", "♙") {
                startActivity(Intent(this, PeopleManagementActivity::class.java))
            })
            if (activityAllowed) toolsCard.addView(divider())
            if (activityAllowed) toolsCard.addView(toolRow("Activity & Alerts", "অ্যাক্টিভিটি লগ ও স্টক অ্যালার্ট", "◷") {
                startActivity(Intent(this, AdminActivityActivity::class.java))
            })
            page.addView(toolsCard, spaced(dp(10)))
        }

        val footer = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(22), 0, dp(8))
        }
        footer.addView(txt("MM BAZAAR ADMIN  •  SECURE SESSION", 9f, MUTED, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        footer.addView(TextView(this).apply {
            text = "সাইন আউট"
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(185, 55, 55))
            setPadding(dp(10), dp(8), dp(4), dp(8))
            setOnClickListener { signOut() }
        })
        page.addView(footer)

        root.addView(bottomNavigation(canAdminTools), LinearLayout.LayoutParams(-1, dp(66)))
        setContentView(root)
    }

    /** Floating curved navigation dock with a raised central Businesses action. */
    private fun bottomNavigation(showAdmin: Boolean) = FrameLayout(this).apply {
        clipChildren = false
        clipToPadding = false
        setLayerType(View.LAYER_TYPE_SOFTWARE, null)

        addView(CurvedNavSurface(this@BusinessSectorActivity),
            FrameLayout.LayoutParams(-1, -1))

        val slots = LinearLayout(this@BusinessSectorActivity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(7), dp(17), dp(7), 0)
        }
        slots.addView(navItem("⌂", "Overview", true) {
            scroll.smoothScrollTo(0, 0)
        }, LinearLayout.LayoutParams(0, dp(59), 1f))
        // The centre slot is intentionally reserved for the floating Businesses button.
        slots.addView(View(this@BusinessSectorActivity),
            LinearLayout.LayoutParams(0, dp(59), 1f))
        slots.addView(navItem("⚙", "Admin", false) {
            scroll.post {
                if (adminY < page.childCount) scroll.smoothScrollTo(0, page.getChildAt(adminY).top)
            }
        }.apply { visibility = if (showAdmin) View.VISIBLE else View.INVISIBLE },
            LinearLayout.LayoutParams(0, dp(59), 1f))
        slots.addView(navItem("⇥", "Sign out", false) { signOut() },
            LinearLayout.LayoutParams(0, dp(59), 1f))
        addView(slots, FrameLayout.LayoutParams(-1, -1))

        val businessFab = LinearLayout(this@BusinessSectorActivity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = "Businesses"
            addView(TextView(this@BusinessSectorActivity).apply {
                text = "▦"
                gravity = Gravity.CENTER
                textSize = 25f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(NAVY)
                background = GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    intArrayOf(Color.rgb(255, 224, 145), Color.rgb(224, 174, 70))
                ).apply {
                    shape = GradientDrawable.OVAL
                    setStroke(dp(3), Color.WHITE)
                }
                elevation = dp(8).toFloat()
            }, LinearLayout.LayoutParams(dp(57), dp(57)))
            addView(TextView(this@BusinessSectorActivity).apply {
                text = "Businesses"
                textSize = 9f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(NAVY)
                gravity = Gravity.CENTER
                setPadding(0, dp(1), 0, 0)
            })
            setOnClickListener {
                scroll.post {
                    if (businessY < page.childCount) scroll.smoothScrollTo(0, page.getChildAt(businessY).top)
                }
            }
        }
        addView(businessFab, FrameLayout.LayoutParams(dp(76), dp(82), Gravity.TOP or Gravity.CENTER_HORIZONTAL))
    }

    private fun navItem(icon: String, label: String, selected: Boolean, action: () -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setPadding(dp(3), dp(4), dp(3), dp(3))
            addView(TextView(this@BusinessSectorActivity).apply {
                text = icon
                textSize = 20f
                gravity = Gravity.CENTER
                setTextColor(if (selected) GREEN else MUTED)
            }, LinearLayout.LayoutParams(-1, dp(28)))
            addView(TextView(this@BusinessSectorActivity).apply {
                text = label
                textSize = 9f
                gravity = Gravity.CENTER
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (selected) NAVY else MUTED)
            })
            setOnClickListener { action() }
        }

    /** White dock with a smooth raised notch beneath the central floating action. */
    private inner class CurvedNavSurface(context: android.content.Context) : View(context) {
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.FILL }
        private val path = Path()
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val mid = w / 2f
            val notchHalf = dp(47).toFloat()
            val top = dp(17).toFloat()
            path.reset()
            path.moveTo(0f, top)
            path.lineTo(mid - notchHalf - dp(13), top)
            path.cubicTo(mid - notchHalf, top, mid - notchHalf, dp(2).toFloat(), mid, dp(2).toFloat())
            path.cubicTo(mid + notchHalf, dp(2).toFloat(), mid + notchHalf, top, mid + notchHalf + dp(13), top)
            path.lineTo(w, top)
            path.lineTo(w, h)
            path.lineTo(0f, h)
            path.close()
            canvas.drawPath(path, fill)
        }
    }

    private fun sectorCard(number: String, code: String, title: String, description: String,
        action: String, accent: Int, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Color.WHITE, dp(20)).apply { setStroke(dp(1), BORDER) }
        setPadding(dp(17), dp(17), dp(17), dp(16))
        elevation = dp(2).toFloat()
        val head = LinearLayout(this@BusinessSectorActivity).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(TextView(this@BusinessSectorActivity).apply {
            text = number
            textSize = 12f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(NAVY)
            background = rounded(accent, dp(10))
        }, LinearLayout.LayoutParams(dp(38), dp(34)))
        head.addView(txt(code, 10f, MUTED, true).apply { setPadding(dp(10), 0, 0, 0) })
        addView(head)
        addView(txt(title, 19f, NAVY, true).apply { setPadding(0, dp(13), 0, dp(4)) })
        addView(txt(description, 12f, MUTED).apply { setLineSpacing(dp(2).toFloat(), 1f) })
        addView(TextView(this@BusinessSectorActivity).apply {
            text = "$action   →"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(NAVY)
            background = rounded(accent, dp(12))
            setPadding(dp(14), 0, dp(14), 0)
            setOnClickListener { onClick() }
        }, LinearLayout.LayoutParams(-1, dp(46)).apply { topMargin = dp(15) })
        setOnClickListener { onClick() }
    }

    private fun sectionHeading(kicker: String, title: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        addView(txt(kicker, 10f, MUTED, true))
        addView(txt(title, 19f, NAVY, true).apply { setPadding(0, dp(4), 0, 0) })
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(Color.WHITE, dp(19)).apply { setStroke(dp(1), BORDER) }
        setPadding(dp(16), dp(15), dp(16), dp(15))
        elevation = dp(1).toFloat()
    }

    private fun chip(label: String) = TextView(this).apply {
        text = label
        textSize = 9f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        background = rounded(Color.rgb(47, 87, 105), dp(20))
        setPadding(dp(9), dp(7), dp(9), dp(7))
        val lp = LinearLayout.LayoutParams(-2, -2)
        lp.marginEnd = dp(7)
        layoutParams = lp
    }

    private fun legendItem(color: Int, label: String) = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        val dot = View(this@BusinessSectorActivity).apply { background = rounded(color, dp(20)) }
        addView(dot, LinearLayout.LayoutParams(dp(8), dp(8)))
        addView(txt(label, 10f, MUTED, true).apply { setPadding(dp(5), 0, dp(10), 0) })
    }

    private fun toolRow(title: String, subtitle: String, icon: String, action: () -> Unit) =
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(13), 0, dp(13))
            val texts = LinearLayout(this@BusinessSectorActivity).apply {
                orientation = LinearLayout.VERTICAL
                addView(txt(title, 14f, NAVY, true))
                addView(txt(subtitle, 11f, MUTED).apply { setPadding(0, dp(3), 0, 0) })
            }
            addView(texts, LinearLayout.LayoutParams(0, -2, 1f))
            addView(txt(icon, 20f, MUTED, true))
            setOnClickListener { action() }
        }

    private fun divider() = View(this).apply {
        setBackgroundColor(BORDER)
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
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
        }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun spaced(top: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = top }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private inner class StructureDonut(context: android.content.Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val d = resources.displayMetrics.density
            val size = 126f * d
            val left = (width - size) / 2f
            val top = 9f * d
            val rect = RectF(left, top, left + size, top + size)
            val colors = intArrayOf(MINT, BLUE, ORANGE)
            var start = -90f
            colors.forEach { color ->
                paint.color = color
                canvas.drawArc(rect, start, 119f, false, paint.apply { style = Paint.Style.STROKE; strokeWidth = 17f * d; strokeCap = Paint.Cap.ROUND })
                start += 120f
            }
            paint.style = Paint.Style.FILL
            paint.color = NAVY
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            paint.textSize = 22f * d
            canvas.drawText("03", width / 2f, top + size / 2f + 2f * d, paint)
            paint.color = MUTED
            paint.textSize = 9f * d
            paint.typeface = Typeface.DEFAULT
            canvas.drawText("SEPARATE MODELS", width / 2f, top + size / 2f + 19f * d, paint)
        }
    }

    private inner class AccessBars(context: android.content.Context, private val values: List<Pair<String, Int>>) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val d = resources.displayMetrics.density
            val row = 31f * d
            val labelWidth = 82f * d
            val barWidth = width - labelWidth - 43f * d
            values.forEachIndexed { index, item ->
                val y = (index + 0.5f) * row + 7f * d
                paint.color = NAVY
                paint.textSize = 10f * d
                paint.typeface = Typeface.DEFAULT_BOLD
                paint.textAlign = Paint.Align.LEFT
                canvas.drawText(item.first, 0f, y + 4f * d, paint)
                paint.color = BORDER
                canvas.drawRoundRect(labelWidth, y - 5f * d, labelWidth + barWidth, y + 5f * d, 6f * d, 6f * d, paint)
                if (item.second == 1) {
                    paint.color = GREEN
                    canvas.drawRoundRect(labelWidth, y - 5f * d, labelWidth + barWidth, y + 5f * d, 6f * d, 6f * d, paint)
                }
                paint.color = if (item.second == 1) GREEN else MUTED
                paint.textAlign = Paint.Align.RIGHT
                paint.textSize = 9f * d
                canvas.drawText(if (item.second == 1) "Allowed" else "Restricted", width.toFloat(), y + 4f * d, paint)
            }
        }
    }

    private companion object {
        val NAVY = Color.rgb(15, 39, 58)
        val BG = Color.rgb(245, 248, 251)
        val MUTED = Color.rgb(104, 121, 137)
        val MINT = Color.rgb(112, 231, 190)
        val BLUE = Color.rgb(190, 211, 255)
        val ORANGE = Color.rgb(255, 218, 164)
        val GREEN = Color.rgb(28, 145, 105)
        val BORDER = Color.rgb(231, 237, 242)
    }
}
