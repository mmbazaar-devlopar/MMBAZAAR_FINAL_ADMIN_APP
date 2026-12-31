package com.mmbazaar.admin

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import com.mmbazaar.admin.core.auth.AdminSessionState
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.activity.domain.ActivityLogEntry
import com.mmbazaar.admin.feature.activity.domain.OutOfStockAlert
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

/** Admin-only read view. Push notifications and mutable audit actions are not fabricated. */
class AdminActivityActivity : ScopedPreferencesActivity() {
    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val logs = mutableListOf<ActivityLogEntry>()
    private var alerts: List<OutOfStockAlert> = emptyList()
    private var mode = "activity"
    private var query = ""
    private var offset = 0
    private var hasMore = false
    private var loading = false
    private var suppressModeChange = false
    private lateinit var modeSpinner: Spinner
    private lateinit var search: EditText
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private lateinit var loadMoreButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.VIEW_ACTIVITY)) {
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
        window.statusBarColor = BACKGROUND
        window.navigationBarColor = BACKGROUND
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(BACKGROUND)
        }
        root.addView(ParentAdminNavigation.header(this, getString(R.string.activity_page_title)))
        root.addView(text(
            getString(R.string.activity_page_description),
            12f, MUTED
        ))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button(getString(R.string.common_back)) { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button(getString(R.string.common_refresh)) { load() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button(getString(R.string.common_export_csv)) { exportCsv() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions)
        modeSpinner = Spinner(this).apply {
            adapter = adapter(listOf(getString(R.string.activity_mode_log), getString(R.string.activity_mode_out_of_stock)))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (suppressModeChange) return
                    val next = if (position == 0) "activity" else "alerts"
                    if (next != mode) {
                        mode = next
                        search.setText("")
                        query = ""
                        load()
                    }
                }
            }
        }
        root.addView(modeSpinner, LinearLayout.LayoutParams(-1, dp(48)))
        search = EditText(this).apply {
            hint = getString(R.string.activity_search_hint)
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
        status = text(getString(R.string.common_loading), 13f, MUTED)
        root.addView(status)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        loadMoreButton = button(getString(R.string.activity_load_more)) { loadNextPage() }
        root.addView(loadMoreButton, LinearLayout.LayoutParams(-1, dp(46)))
        setContentView(root)
    }

    private fun load() {
        if (loading) return
        loading = true
        status.text = getString(if (mode == "activity") R.string.activity_loading_log else R.string.activity_loading_stock)
        scope.launch {
            runCatching {
                if (mode == "activity") {
                    offset = 0
                    hasMore = false
                    logs.clear()
                    loadLogPage()
                } else {
                    alerts = requireNotNull(app.adminActivityRepository).fetchOutOfStockAlerts()
                    render()
                }
            }.onFailure {
                status.text = getString(R.string.common_load_failed_format, it.message ?: getString(R.string.common_unknown_error))
                list.removeAllViews()
                list.addView(text(getString(R.string.activity_load_error_help), 14f, ERROR))
            }
            loading = false
        }
    }

    private suspend fun loadLogPage() {
        val page = requireNotNull(app.adminActivityRepository).fetchActivityPage(offset, PAGE_SIZE)
        logs.addAll(page.items)
        offset += PAGE_SIZE
        hasMore = page.hasMore
        render()
    }

    private fun loadNextPage() {
        if (loading || !hasMore || mode != "activity") return
        loading = true
        status.text = getString(R.string.activity_loading_more)
        scope.launch {
            runCatching { loadLogPage() }
                .onFailure { status.text = getString(R.string.activity_load_more_failed_format, it.message ?: getString(R.string.common_unknown_error)) }
            loading = false
        }
    }

    private fun render() {
        if (!::list.isInitialized) return
        list.removeAllViews()
        if (mode == "activity") {
            val visible = logs.filter {
                query.isBlank() || listOf(it.action, it.actor, it.sector, it.timestamp)
                    .any { value -> value.contains(query.trim(), true) }
            }
            list.addView(text(getString(R.string.activity_log_count_format, logs.size, visible.size), 12f, MUTED))
            visible.forEach { row ->
                val card = card()
                card.addView(text(row.action.ifBlank { getString(R.string.activity_generic) }, 15f, INK, true))
                card.addView(text(getString(R.string.activity_actor_sector_format, row.actor.ifBlank { "—" }, row.sector.ifBlank { "—" }), 12f, MUTED))
                card.addView(text(row.timestamp, 11f, MUTED))
                list.addView(card, spaced())
            }
            status.text = getString(R.string.activity_loaded_format, logs.size)
            loadMoreButton.visibility = if (hasMore) View.VISIBLE else View.GONE
        } else {
            val visible = alerts.filter {
                query.isBlank() || listOf(it.title, it.sector, it.supplierName, it.productId)
                    .any { value -> value.contains(query.trim(), true) }
            }
            list.addView(text(getString(R.string.activity_stock_count_format, alerts.size, visible.size), 12f, MUTED))
            visible.forEach { alert ->
                val card = card()
                card.addView(text(alert.title.ifBlank { getString(R.string.common_unnamed_product) }, 15f, INK, true))
                card.addView(text(getString(R.string.activity_sector_supplier_format, alert.sector, alert.supplierName.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""), 12f, MUTED))
                card.addView(text(getString(R.string.activity_stock_product_format, alert.stock, alert.productId), 12f, ERROR))
                list.addView(card, spaced())
            }
            status.text = getString(R.string.activity_stock_rule)
            loadMoreButton.visibility = View.GONE
        }
        if (list.childCount == 1) list.addView(text(getString(R.string.common_no_records), 14f, MUTED), spaced())
    }

    private fun exportCsv() {
        val payload = if (mode == "activity") {
            val rows = logs.filter {
                query.isBlank() || listOf(it.action, it.actor, it.sector, it.timestamp).any { value -> value.contains(query.trim(), true) }
            }
            if (rows.isEmpty()) return noRows()
            buildList {
                add(listOf("Action", "Actor", "Sector", "Timestamp").joinToString(",") { csv(it) })
                rows.forEach { add(listOf(it.action, it.actor, it.sector, it.timestamp).joinToString(",") { value -> csv(value) }) }
            }.joinToString("\n")
        } else {
            val rows = alerts.filter {
                query.isBlank() || listOf(it.title, it.sector, it.supplierName, it.productId).any { value -> value.contains(query.trim(), true) }
            }
            if (rows.isEmpty()) return noRows()
            buildList {
                add(listOf("Sector", "Supplier", "Product ID", "Title", "Stock").joinToString(",") { csv(it) })
                rows.forEach { add(listOf(it.sector, it.supplierName, it.productId, it.title, it.stock).joinToString(",") { value -> csv(value) }) }
            }.joinToString("\n")
        }
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.activity_csv_subject))
            putExtra(Intent.EXTRA_TEXT, "\uFEFF$payload")
        }, getString(R.string.activity_share_csv)))
    }

    private fun noRows() {
        status.text = getString(R.string.common_no_export_rows)
    }
    private fun csv(value: Any?): String = "\"${value?.toString().orEmpty().replace("\"", "\"\"")}\""
    private fun adapter(items: List<String>) = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items)
    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(14).toFloat()
            setStroke(dp(1), Color.rgb(226, 232, 240))
        }
        setPadding(dp(14), dp(12), dp(14), dp(12))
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

    private val INK get() = scopedPalette.textPrimary
    private val MUTED get() = scopedPalette.textSecondary
    private val BACKGROUND get() = scopedPalette.canvas

    private companion object {
        const val PAGE_SIZE = 50
        val ERROR = AdminDesignTokens.Status.error
    }
}
