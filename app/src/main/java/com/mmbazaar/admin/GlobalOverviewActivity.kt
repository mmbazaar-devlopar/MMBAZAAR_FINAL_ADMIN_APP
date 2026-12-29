package com.mmbazaar.admin

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.overview.domain.GlobalOverviewSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Admin-only operational overview. It deliberately contains no cross-sector financial totals. */
class GlobalOverviewActivity : Activity() {
    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var body: LinearLayout
    private lateinit var status: TextView
    private var loading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_STAFF)) {
            finish()
            return
        }
        buildScreen()
        load()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildScreen() {
        window.statusBarColor = INK
        window.navigationBarColor = INK
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
            setBackgroundColor(BACKGROUND)
        }
        addMmBazaarBrandHeader(root)
        root.addView(text("MM BAZAAR  /  ADMINISTRATION", 12f, MUTED))
        root.addView(text("Global Operational Overview", 24f, INK, true))
        root.addView(text(
            "Own Business এবং Supplier Business-এর অপারেশনাল সংখ্যা আলাদা দেখানো হয়। কোনো combined GMV, revenue, COD, cash received, commission বা receivable যোগ করা হয় না।",
            12f, MUTED
        ))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("ফিরে যান") { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("রিফ্রেশ") { load() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions)
        status = text("Overview লোড হচ্ছে…", 13f, MUTED)
        root.addView(status)
        val scroll = ScrollView(this)
        body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun load() {
        if (loading) return
        loading = true
        status.text = "Own এবং Supplier operational data লোড হচ্ছে…"
        scope.launch {
            runCatching { requireNotNull(app.globalOverviewRepository).fetchSnapshot() }
                .onSuccess {
                    status.text = "Overview আপডেট হয়েছে"
                    render(it)
                }
                .onFailure {
                    status.text = "Overview লোড করা যায়নি: ${it.message ?: "অজানা সমস্যা"}"
                    body.removeAllViews()
                    body.addView(text("Admin permission এবং সংশ্লিষ্ট sector repository access যাচাই করে আবার রিফ্রেশ করুন।", 14f, ERROR))
                }
            loading = false
        }
    }

    private fun render(data: GlobalOverviewSnapshot) {
        body.removeAllViews()
        body.addView(sectionTitle("MM BAZAAR — Own Business"))
        body.addView(metric("নিজস্ব পণ্য", data.ownProductCount.toString()))
        body.addView(metric("মোট স্টক ইউনিট", data.ownStockUnits.toString()))
        body.addView(metric("স্টক শেষ পণ্য", data.ownOutOfStockCount.toString()))
        body.addView(sectionTitle("MM BAZAAR — Supplier Business"))
        body.addView(metric("সাপ্লায়ার প্রোফাইল", data.supplierCount.toString()))
        body.addView(metric("সাপ্লায়ার পণ্য", data.supplierProductCount.toString()))
        body.addView(metric("সক্রিয় সাপ্লায়ার পণ্য", data.supplierActiveProductCount.toString()))
        body.addView(metric("স্টক শেষ সাপ্লায়ার পণ্য", data.supplierOutOfStockCount.toString()))
        body.addView(metric("Supplier-order rows", data.supplierOrderRows.toString()))
        body.addView(metric("Supplier tracking রেকর্ড নেই", data.supplierUnrecordedRows.toString()))
        body.addView(metric("Supplier order হয়নি", data.supplierNotOrderedRows.toString()))
        body.addView(text(
            "গুরুত্বপূর্ণ: Supplier-order rows হলো explicit order-time supplierId snapshot-ভিত্তিক order × supplier রেকর্ড, unique customer order নয়; snapshot না থাকলে row auto-assign হয় না। এই Overview-তে কোনো আর্থিক যোগফল বা sector cross-subsidy দেখানো হয় না।",
            12f, MUTED
        ), spaced())
    }

    private fun sectionTitle(value: String) = text(value, 18f, INK, true).apply {
        setPadding(0, dp(16), 0, dp(6))
    }

    private fun metric(label: String, value: String) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), Color.rgb(226, 232, 240))
        }
        setPadding(dp(14), dp(10), dp(14), dp(10))
        addView(text(label, 12f, MUTED))
        addView(text(value, 21f, INK, true))
        layoutParams = spaced()
    }

    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(5))
        }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val INK = Color.rgb(15, 23, 42)
        val MUTED = Color.rgb(71, 85, 105)
        val BACKGROUND = Color.rgb(246, 248, 251)
        val ERROR = Color.rgb(185, 28, 28)
    }
}
