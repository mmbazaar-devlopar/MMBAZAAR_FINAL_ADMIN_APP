package com.mmbazaar.admin

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.supplier.domain.SupplierCatalogProduct
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Supplier-owned catalogue only. This screen never edits own-business inventory or prices. */
class SupplierCatalogActivity : Activity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val app get() = application as AdminApplication
    private val products = mutableListOf<SupplierCatalogProduct>()
    private lateinit var content: LinearLayout
    private lateinit var search: EditText
    private lateinit var status: TextView
    private var query = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_PRODUCTS)) {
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
            setBackgroundColor(BACKGROUND)
            setPadding(dp(16), dp(12), dp(16), dp(8))
        }
        root.addView(text("MM BAZAAR  /  SUPPLIER BUSINESS", 12f, MUTED))
        root.addView(text("সাপ্লায়ার পণ্য ক্যাটালগ", 23f, INK, true))
        root.addView(text("সাপ্লায়ারের পণ্য, ক্রয়মূল্য, বিক্রয়মূল্য ও স্টক। এটি নিজস্ব ব্যবসার ইনভেন্টরি নয়।", 12f, MUTED))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("ফিরে যান") { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("রিফ্রেশ") { load() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions)
        search = EditText(this).apply {
            hint = "পণ্যের নাম, ব্র্যান্ড বা ক্যাটাগরি খুঁজুন"
            setSingleLine(true)
            addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    query = s?.toString().orEmpty()
                    render()
                }
                override fun afterTextChanged(s: Editable?) = Unit
            })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        status = text("লোড হচ্ছে…", 13f, MUTED)
        root.addView(status)
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun load() {
        status.text = "সাপ্লায়ার পণ্য লোড হচ্ছে…"
        scope.launch {
            runCatching { requireNotNull(app.supplierCatalogRepository).fetchProducts() }
                .onSuccess {
                    products.clear()
                    products.addAll(it)
                    status.text = "${it.size}টি সাপ্লায়ার পণ্য"
                    render()
                }
                .onFailure {
                    status.text = "লোড করা যায়নি: ${it.message ?: "অজানা সমস্যা"}"
                    content.removeAllViews()
                    content.addView(text("সার্ভার থেকে পণ্য পাওয়া যায়নি। আবার রিফ্রেশ করুন।", 14f, Color.rgb(185, 28, 28)))
                }
        }
    }

    private fun render() {
        if (!::content.isInitialized) return
        content.removeAllViews()
        val needle = query.trim().lowercase()
        val visible = products.filter {
            needle.isBlank() || listOf(it.title, it.brand, it.category, it.supplierProductId)
                .any { value -> value.lowercase().contains(needle) }
        }
        if (visible.isEmpty()) {
            content.addView(text(if (products.isEmpty()) "এখনো কোনো সাপ্লায়ার পণ্য নেই।" else "এই অনুসন্ধানে পণ্য পাওয়া যায়নি।", 14f, MUTED))
            return
        }
        visible.forEach { product ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.WHITE)
                setPadding(dp(14), dp(12), dp(14), dp(12))
                layoutParams = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(10)
                }
            }
            card.addView(text(product.title.ifBlank { "নামহীন পণ্য" }, 16f, INK, true))
            val meta = listOf(product.brand, product.category).filter(String::isNotBlank).joinToString(" • ")
            if (meta.isNotBlank()) card.addView(text(meta, 12f, MUTED))
            card.addView(text("ক্রয়মূল্য ৳${money(product.purchasePrice)}   বিক্রয়মূল্য ৳${money(product.sellingPrice)}", 13f, INK))
            card.addView(text("মূল্য ব্যবধান ৳${money(product.margin)}   স্টক: ${product.stock}", 12f, MUTED))
            card.addView(text("স্ট্যাটাস: ${if (product.active) "সক্রিয়" else "নিষ্ক্রিয়"}   Supplier ID: ${product.supplierProductId.ifBlank { "—" }}", 11f, MUTED))
            if (product.sizes.isNotEmpty()) card.addView(text("সাইজ: ${product.sizes.joinToString(", ")}", 11f, MUTED))
            if (product.colors.isNotEmpty()) card.addView(text("রং: ${product.colors.joinToString(", ")}", 11f, MUTED))
            content.addView(card)
        }
        status.text = "${visible.size} / ${products.size}টি পণ্য"
    }

    private fun money(value: Double) = String.format(java.util.Locale.US, "%.2f", value)
    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(4), 0, dp(5))
        }
    private fun button(value: String, action: () -> Unit) = Button(this).apply {
        text = value
        isAllCaps = false
        setOnClickListener { action() }
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val INK = Color.rgb(15, 23, 42)
        val MUTED = Color.rgb(71, 85, 105)
        val BACKGROUND = Color.rgb(246, 248, 251)
    }
}
