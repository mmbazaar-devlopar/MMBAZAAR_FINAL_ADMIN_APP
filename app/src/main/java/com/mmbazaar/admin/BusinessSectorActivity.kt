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

        window.statusBarColor = Color.rgb(255, 250, 240)
        window.navigationBarColor = Color.WHITE
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(255, 250, 240))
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
            gravity = Gravity.TOP
        }
        val brandColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            // Raised header card: preserve its existing footprint while increasing
            // the visible edge weight and dimensional lift.
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.rgb(255, 255, 255), Color.rgb(247, 249, 252))
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(3), Color.rgb(174, 190, 211))
            }
            setPadding(dp(12), dp(3), dp(12), dp(3))
            elevation = dp(11).toFloat()
            translationZ = dp(2).toFloat()
        }
        addMmBazaarBrandHeader(brandColumn)
        header.addView(brandColumn, LinearLayout.LayoutParams(0, dp(72), 1f))
        val menuButton = headerActionButton("☰", "Menu") { showHeaderMenu(canAdminTools, activityAllowed) }
        header.addView(menuButton, LinearLayout.LayoutParams(dp(42), dp(42)).apply {
            leftMargin = dp(8)
            topMargin = dp(2)
        })
        page.addView(header)

        val welcomeCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, dp(16)).apply { setStroke(dp(1), BORDER) }
            elevation = dp(3).toFloat()
            setPadding(dp(14), dp(9), dp(14), dp(9))
            addView(TextView(this@BusinessSectorActivity).apply {
                text = "স্বাগতম, Admin"
                textSize = 16f
                typeface = Typeface.create("sans-serif", Typeface.BOLD)
                setTextColor(NAVY)
            })
            addView(txt("আপনার অ্যাডমিন কন্ট্রোল প্যানেলে স্বাগতম।", 11f, MUTED).apply {
                setPadding(0, dp(2), 0, 0)
            })
        }
        page.addView(welcomeCard, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(10)
            bottomMargin = dp(16)
        })

        // Four edge-to-edge summary cards. Mini charts are structural visuals, not business metrics.
        val summaryGrid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, dp(16)).apply { setStroke(dp(1), BORDER) }
            clipToOutline = true
        }
        val rowOne = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowOne.addView(summaryCard("Business Models", "03", Color.rgb(47, 125, 210), 0),
            LinearLayout.LayoutParams(0, dp(132), 1f))
        rowOne.addView(summaryCard("Workspaces", "03", Color.rgb(52, 157, 111), 1),
            LinearLayout.LayoutParams(0, dp(132), 1f))
        val rowTwo = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        rowTwo.addView(summaryCard("Access", if (canOwn || canSupplier || canReseller || canAdminTools) "Secure" else "Limited",
            Color.rgb(222, 157, 35), 2), LinearLayout.LayoutParams(0, dp(132), 1f))
        rowTwo.addView(summaryCard("System", "Active", Color.rgb(133, 94, 194), 3),
            LinearLayout.LayoutParams(0, dp(132), 1f))
        summaryGrid.addView(rowOne)
        summaryGrid.addView(View(this).apply { setBackgroundColor(BORDER) },
            LinearLayout.LayoutParams(-1, dp(1)))
        summaryGrid.addView(rowTwo)
        page.addView(summaryGrid, LinearLayout.LayoutParams(-1, -2))

        val chartCard = card().apply {
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.WHITE, Color.rgb(246, 249, 253))
            ).apply {
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.rgb(205, 216, 230))
            }
            elevation = dp(5).toFloat()
        }
        val chartHeading = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        chartHeading.addView(txt("▥", 27f, Color.rgb(205, 148, 15), true))
        val headingText = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), 0, 0, 0)
            addView(txt("Business Overview", 20f, NAVY, true))
            addView(txt("Business model structure", 10f, MUTED).apply {
                setPadding(0, dp(2), 0, 0)
            })
        }
        chartHeading.addView(headingText, LinearLayout.LayoutParams(0, -2, 1f))
        chartHeading.addView(txt("03 MODELS", 9f, Color.rgb(38, 103, 164), true).apply {
            background = rounded(Color.rgb(230, 241, 252), dp(20))
            setPadding(dp(10), dp(7), dp(10), dp(7))
        })
        chartCard.addView(chartHeading)
        chartCard.addView(View(this).apply { setBackgroundColor(Color.rgb(228, 234, 242)) },
            LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(14) })
        chartCard.addView(BusinessOverviewChart(this), LinearLayout.LayoutParams(-1, dp(250)).apply {
            topMargin = dp(8)
        })
        val legend = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.WHITE, dp(14)).apply {
                setStroke(dp(1), Color.rgb(229, 235, 242))
            }
            setPadding(dp(8), dp(11), dp(8), dp(11))
        }
        legend.addView(legendItem(Color.rgb(224, 164, 0), "Own"))
        legend.addView(legendItem(Color.rgb(35, 125, 225), "Supplier"))
        legend.addView(legendItem(Color.rgb(77, 170, 80), "Reseller"))
        chartCard.addView(legend, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(8)
        })
        chartCard.addView(txt("তিনটি বিজনেস মডেল স্বতন্ত্রভাবে পরিচালিত হয়। চার্টটি কাঠামোগত ভিজ্যুয়াল, বিক্রি বা আয়ের তথ্য নয়।", 10f, MUTED).apply {
            gravity = Gravity.CENTER
            setLineSpacing(dp(2).toFloat(), 1f)
            setPadding(dp(4), dp(12), dp(4), 0)
        })
        page.addView(chartCard, LinearLayout.LayoutParams(-1, -2).apply {
            leftMargin = -dp(18)
            rightMargin = -dp(18)
            topMargin = dp(2)
        })

        root.addView(bottomNavigation(canOwn, canSupplier, canReseller, canAdminTools),
            LinearLayout.LayoutParams(-1, dp(60)).apply {
                leftMargin = dp(12)
                rightMargin = dp(12)
                bottomMargin = dp(5)
            })
        setContentView(root)
    }

    private fun summaryCard(title: String, value: String, tint: Int, chartStyle: Int) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(Color.WHITE, dp(12))
            setPadding(dp(11), dp(9), dp(11), dp(7))
            addView(txt(title, 10f, MUTED, true))
            addView(txt(value, 17f, NAVY, true).apply {
                setPadding(0, dp(1), 0, 0)
            })
            addView(MiniSummaryChart(this@BusinessSectorActivity, tint, chartStyle),
                LinearLayout.LayoutParams(-1, 0, 1f).apply { topMargin = dp(3) })
        }

    /** Compact decorative chart motifs; no synthetic business data is displayed. */
    private inner class MiniSummaryChart(
        context: android.content.Context,
        private val tint: Int,
        private val style: Int
    ) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val d = resources.displayMetrics.density
            val w = width.toFloat()
            val h = height.toFloat()
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeWidth = 3f * d
            when (style) {
                0 -> {
                    val heights = floatArrayOf(.42f, .78f, .58f, .94f, .68f)
                    val gap = 7f * d
                    val barW = (w - gap * 4f) / 5f
                    heights.forEachIndexed { i, fraction ->
                        val left = i * (barW + gap)
                        paint.color = Color.argb(35, Color.red(tint), Color.green(tint), Color.blue(tint))
                        canvas.drawRoundRect(left, 1f, left + barW, h - 1f, 4f * d, 4f * d, paint)
                        paint.color = tint
                        canvas.drawRoundRect(left, h * (1f - fraction), left + barW, h - 1f,
                            4f * d, 4f * d, paint)
                    }
                }
                1 -> {
                    val radius = minOf(h * .37f, w * .17f)
                    val bounds = RectF(3f, h / 2f - radius, 3f + radius * 2f, h / 2f + radius)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 7f * d
                    paint.color = Color.argb(35, Color.red(tint), Color.green(tint), Color.blue(tint))
                    canvas.drawArc(bounds, 0f, 360f, false, paint)
                    paint.color = tint
                    canvas.drawArc(bounds, -90f, 255f, false, paint)
                    paint.style = Paint.Style.FILL
                    val lineY = h * .28f
                    for (i in 0..3) {
                        val x = w * .48f + i * w * .13f
                        canvas.drawRoundRect(x, lineY + (i % 2) * h * .17f, x + 5f * d, h * .83f,
                            3f * d, 3f * d, paint.apply { color = tint })
                    }
                }
                2 -> {
                    for (i in 0..2) {
                        val y = h * (.22f + i * .29f)
                        paint.color = Color.argb(35, Color.red(tint), Color.green(tint), Color.blue(tint))
                        canvas.drawRoundRect(0f, y, w, y + 5f * d, 4f * d, 4f * d, paint)
                        paint.color = tint
                        canvas.drawRoundRect(0f, y, w * floatArrayOf(.88f, .63f, .76f)[i],
                            y + 5f * d, 4f * d, 4f * d, paint)
                    }
                }
                else -> {
                    val points = floatArrayOf(.78f, .53f, .65f, .27f, .39f, .14f)
                    val path = Path()
                    points.forEachIndexed { i, v ->
                        val x = if (points.size == 1) 0f else i * (w / (points.size - 1))
                        val y = h * v
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    paint.color = tint
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = 2.5f * d
                    canvas.drawPath(path, paint)
                    paint.style = Paint.Style.FILL
                    points.forEachIndexed { i, v ->
                        canvas.drawCircle(i * (w / (points.size - 1)), h * v, 2.3f * d, paint)
                    }
                }
            }
            paint.style = Paint.Style.FILL
        }
    }

    /** Five destinations: Home, Own, Supplier, Reseller and Admin. */
    private fun bottomNavigation(canOwn: Boolean, canSupplier: Boolean, canReseller: Boolean, canAdmin: Boolean) =
        LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rounded(Color.WHITE, dp(19)).apply { setStroke(dp(1), BORDER) }
            elevation = dp(5).toFloat()
            setPadding(dp(2), dp(2), dp(2), dp(2))
            addView(navItem("home", "Home", true) { scroll.smoothScrollTo(0, 0) },
                LinearLayout.LayoutParams(0, -1, 1f))
            addView(navDivider(), LinearLayout.LayoutParams(dp(1), dp(30)))
            addView(navItem("own", "Own", false) {
                if (canOwn) startActivity(Intent(this@BusinessSectorActivity, OwnBusinessWorkspaceActivity::class.java))
                else deniedAccess()
            }, LinearLayout.LayoutParams(0, -1, 1f))
            addView(navDivider(), LinearLayout.LayoutParams(dp(1), dp(30)))
            addView(navItem("supplier", "Supplier", false) {
                if (canSupplier) {
                    val target = if (AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS))
                        SupplierManagementActivity::class.java else SupplierOrdersActivity::class.java
                    startActivity(Intent(this@BusinessSectorActivity, target))
                } else deniedAccess()
            }, LinearLayout.LayoutParams(0, -1, 1f))
            addView(navDivider(), LinearLayout.LayoutParams(dp(1), dp(48)))
            addView(navItem("reseller", "Reseller", false) {
                if (canReseller) startActivity(Intent(this@BusinessSectorActivity, ResellerBusinessActivity::class.java))
                else deniedAccess()
            }, LinearLayout.LayoutParams(0, -1, 1f))
            addView(navDivider(), LinearLayout.LayoutParams(dp(1), dp(48)))
            addView(navItem("admin", "Admin", false) { showAdminMenu(canAdmin) },
                LinearLayout.LayoutParams(0, -1, 1f))
        }

    private fun navDivider() = View(this).apply { setBackgroundColor(BORDER) }

    private fun deniedAccess() {
        android.widget.Toast.makeText(this, "এই বিভাগের অনুমতি আপনার অ্যাকাউন্টে নেই।", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun showAdminMenu(canAdmin: Boolean) {
        val current = principal ?: return
        val options = mutableListOf<Pair<String, Class<out Activity>>>()
        if (AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF))
            options += "People & Permissions" to PeopleManagementActivity::class.java
        if (AdminAccessPolicy.allows(current, AdminAction.VIEW_ACTIVITY))
            options += "Activity & Alerts" to AdminActivityActivity::class.java
        if (AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF))
            options += "Global Overview" to GlobalOverviewActivity::class.java
        val labels = options.map { it.first }.toMutableList().apply { add("Sign out") }
        if (!canAdmin) {
            deniedAccess()
            return
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Admin")
            .setItems(labels.toTypedArray()) { _, which ->
                if (which < options.size) startActivity(Intent(this, options[which].second))
                else signOut()
            }
            .show()
    }

    private fun headerActionButton(icon: String, label: String, action: () -> Unit) =
        TextView(this).apply {
            text = icon
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(NAVY)
            background = rounded(Color.WHITE, dp(30)).apply { setStroke(dp(1), BORDER) }
            contentDescription = label
            isClickable = true
            isFocusable = true
            setOnClickListener { action() }
        }

    /** Single header menu keeps the three former shortcuts available in one place. */
    private fun showHeaderMenu(canAdmin: Boolean, activityAllowed: Boolean) {
        val labels = listOf("Profile", "Settings", "Notifications")
        android.app.AlertDialog.Builder(this)
            .setTitle("Menu")
            .setItems(labels.toTypedArray()) { _, which ->
                when (which) {
                    0 -> showProfile()
                    1 -> showSettingsMenu(canAdmin)
                    2 -> if (activityAllowed) {
                        startActivity(Intent(this@BusinessSectorActivity, AdminActivityActivity::class.java))
                    } else deniedAccess()
                }
            }
            .show()
    }

    /** Shows only identity information available in the authenticated in-memory principal. */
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

    /** Header settings shortcut reuses existing permission-gated Admin destinations. */
    private fun showSettingsMenu(canAdmin: Boolean) {
        val current = principal ?: return
        val options = mutableListOf<Pair<String, Class<out Activity>>>()
        if (AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF))
            options += "People & Permissions" to PeopleManagementActivity::class.java
        if (AdminAccessPolicy.allows(current, AdminAction.VIEW_ACTIVITY))
            options += "Activity & Alerts" to AdminActivityActivity::class.java
        if (AdminAccessPolicy.allows(current, AdminAction.MANAGE_STAFF))
            options += "Global Overview" to GlobalOverviewActivity::class.java
        val labels = options.map { it.first }.toMutableList().apply { add("Sign out") }
        if (!canAdmin) {
            deniedAccess()
            return
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Settings")
            .setItems(labels.toTypedArray()) { _, which ->
                if (which < options.size) startActivity(Intent(this, options[which].second))
                else signOut()
            }
            .show()
    }

    private fun navItem(icon: String, label: String, selected: Boolean, action: () -> Unit) =
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = label
            setPadding(dp(1), dp(1), dp(1), dp(1))
            addView(PremiumNavIcon(this@BusinessSectorActivity, icon,
                if (selected) GREEN else MUTED), LinearLayout.LayoutParams(dp(25), dp(25)))
            addView(TextView(this@BusinessSectorActivity).apply {
                text = label
                textSize = 9f
                gravity = Gravity.CENTER
                typeface = if (selected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setTextColor(if (selected) NAVY else MUTED)
                setPadding(0, dp(1), 0, 0)
            })
            setOnClickListener { action() }
        }

    /** Minimal premium-style outline icons drawn consistently without font glyph dependencies. */
    private inner class PremiumNavIcon(
        context: android.content.Context,
        private val kind: String,
        color: Int
    ) : View(context) {
        private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val s = dp(24).toFloat()
            val x = (width - s) / 2f
            val y = (height - s) / 2f
            canvas.save()
            canvas.translate(x, y)
            val p = Path()
            when (kind) {
                "home" -> {
                    p.moveTo(3f, 11f); p.lineTo(12f, 3f); p.lineTo(21f, 11f)
                    p.moveTo(5.5f, 10f); p.lineTo(5.5f, 21f); p.lineTo(18.5f, 21f); p.lineTo(18.5f, 10f)
                    p.moveTo(10f, 21f); p.lineTo(10f, 14f); p.lineTo(14f, 14f); p.lineTo(14f, 21f)
                }
                "own" -> {
                    p.moveTo(3f, 9f); p.quadTo(3f, 7f, 5f, 7f); p.lineTo(19f, 7f); p.quadTo(21f, 7f, 21f, 9f)
                    p.lineTo(21f, 19f); p.quadTo(21f, 21f, 19f, 21f); p.lineTo(5f, 21f); p.quadTo(3f, 21f, 3f, 19f); p.close()
                    p.moveTo(9f, 7f); p.lineTo(9f, 5f); p.quadTo(9f, 3f, 11f, 3f); p.lineTo(13f, 3f); p.quadTo(15f, 3f, 15f, 5f); p.lineTo(15f, 7f)
                    p.moveTo(3f, 13f); p.lineTo(21f, 13f); p.moveTo(10f, 13f); p.lineTo(10f, 15f); p.lineTo(14f, 15f); p.lineTo(14f, 13f)
                }
                "supplier" -> {
                    p.moveTo(2f, 6f); p.lineTo(14f, 6f); p.lineTo(14f, 17f); p.lineTo(2f, 17f); p.close()
                    p.moveTo(14f, 10f); p.lineTo(18f, 10f); p.lineTo(22f, 14f); p.lineTo(22f, 17f); p.lineTo(14f, 17f)
                    p.addCircle(7f, 18f, 2f, Path.Direction.CW); p.addCircle(18f, 18f, 2f, Path.Direction.CW)
                }
                "reseller" -> {
                    p.addCircle(9f, 8f, 4f, Path.Direction.CW)
                    p.addCircle(17f, 10f, 3f, Path.Direction.CW)
                    p.moveTo(2f, 21f); p.quadTo(2f, 14f, 9f, 14f); p.quadTo(16f, 14f, 16f, 21f)
                    p.moveTo(15f, 15f); p.quadTo(22f, 15f, 22f, 21f)
                }
                else -> {
                    p.moveTo(12f, 2f); p.lineTo(20f, 5f); p.lineTo(19f, 14f)
                    p.quadTo(18f, 19f, 12f, 22f); p.quadTo(6f, 19f, 5f, 14f); p.lineTo(4f, 5f); p.close()
                    p.moveTo(8.5f, 12f); p.lineTo(11f, 14.5f); p.lineTo(16f, 9.5f)
                }
            }
            canvas.drawPath(p, stroke)
            canvas.restore()
        }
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

    private inner class BusinessOverviewChart(context: android.content.Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val d = resources.displayMetrics.density
            val left = 10f * d
            val right = width - 10f * d
            val top = 16f * d
            val bottom = height - 14f * d
            paint.color = Color.rgb(235, 235, 235)
            paint.strokeWidth = 1f * d
            for (i in 0..3) {
                val y = top + (bottom - top) * i / 3f
                canvas.drawLine(left, y, right, y, paint)
            }
            val series = listOf(
                Pair(Color.rgb(224, 164, 0), floatArrayOf(.72f, .48f, .31f, .38f, .14f)),
                Pair(Color.rgb(35, 125, 225), floatArrayOf(.88f, .72f, .57f, .62f, .40f)),
                Pair(Color.rgb(77, 170, 80), floatArrayOf(.98f, .86f, .73f, .76f, .57f))
            )
            series.forEachIndexed { seriesIndex, (color, values) ->
                val line = Path()
                values.forEachIndexed { index, value ->
                    val x = left + (right - left) * index / (values.size - 1)
                    val y = top + (bottom - top) * value
                    if (index == 0) line.moveTo(x, y) else line.cubicTo(
                        x - (right - left) / 12f, y,
                        x - (right - left) / 12f, y,
                        x, y
                    )
                }
                val area = Path(line).apply {
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
                paint.color = Color.argb(if (seriesIndex == 0) 25 else 13, Color.red(color), Color.green(color), Color.blue(color))
                paint.style = Paint.Style.FILL
                canvas.drawPath(area, paint)
                paint.color = color
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3.2f * d
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeJoin = Paint.Join.ROUND
                canvas.drawPath(line, paint)
                paint.style = Paint.Style.FILL
                values.forEachIndexed { index, value ->
                    val x = left + (right - left) * index / (values.size - 1)
                    val y = top + (bottom - top) * value
                    paint.color = Color.WHITE
                    canvas.drawCircle(x, y, 5.2f * d, paint)
                    paint.color = color
                    canvas.drawCircle(x, y, 3.4f * d, paint)
                }
            }
        }
    }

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
