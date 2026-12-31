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
import com.mmbazaar.admin.core.security.AdminPrincipal
import com.mmbazaar.admin.core.security.AdminRole
import com.mmbazaar.admin.feature.people.domain.CustomerAccount
import com.mmbazaar.admin.feature.people.domain.GuestOrderContact
import com.mmbazaar.admin.feature.people.domain.StaffAccount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Locale

/** Admin-only people directory. Identity, block and staff provisioning writes are intentionally absent. */
class PeopleManagementActivity : ScopedPreferencesActivity() {
    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val customers = mutableListOf<CustomerAccount>()
    private val staff = mutableListOf<StaffAccount>()
    private val guestOrders = mutableListOf<GuestOrderContact>()
    private var staffIds: Set<String> = emptySet()
    private var staffIdsLoaded = false
    private var mode = "customers"
    private var query = ""
    private var offset = 0
    private var hasMore = false
    private var loading = false
    private lateinit var modeSpinner: Spinner
    private lateinit var search: EditText
    private lateinit var status: TextView
    private lateinit var list: LinearLayout
    private lateinit var loadMoreButton: Button
    private var suppressModeChange = false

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
        window.statusBarColor = BACKGROUND
        window.navigationBarColor = BACKGROUND
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            setBackgroundColor(BACKGROUND)
        }
        root.addView(ParentAdminNavigation.header(this, getString(R.string.people_page_title)))
        root.addView(text(
            getString(R.string.people_page_description),
            12f, MUTED
        ))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button(getString(R.string.common_back)) { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button(getString(R.string.common_refresh)) { load() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button(getString(R.string.common_export_csv)) { exportCsv() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions)
        modeSpinner = Spinner(this).apply {
            adapter = adapter(listOf(getString(R.string.people_mode_customers), getString(R.string.people_mode_guest_orders), getString(R.string.people_mode_staff), getString(R.string.people_mode_permissions)))
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onNothingSelected(parent: AdapterView<*>?) = Unit
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (suppressModeChange) return
                    val next = listOf("customers", "guest_orders", "staff", "permissions").getOrElse(position) { "customers" }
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
            hint = getString(R.string.people_search_hint)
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
        loadMoreButton = button(getString(R.string.common_load_more)) { loadNextPage() }
        root.addView(loadMoreButton, LinearLayout.LayoutParams(-1, dp(46)))
        setContentView(root)
    }

    private fun load() {
        if (loading) return
        if (mode == "permissions") {
            renderPermissions()
            return
        }
        loading = true
        status.text = getString(R.string.people_loading_contacts)
        scope.launch {
            runCatching {
                if (!staffIdsLoaded) {
                    staffIds = requireNotNull(app.peopleDirectoryRepository).fetchStaffIds()
                    staffIdsLoaded = true
                }
                loadPage(reset = true)
            }.onFailure {
                status.text = getString(R.string.common_load_failed_format, it.message ?: getString(R.string.common_unknown_error))
                list.removeAllViews()
                list.addView(text(getString(R.string.people_load_error_help), 14f, ERROR))
            }
            loading = false
        }
    }

    private suspend fun loadPage(reset: Boolean) {
        if (reset) {
            offset = 0
            hasMore = false
            customers.clear()
            staff.clear()
            guestOrders.clear()
        }
        val repository = requireNotNull(app.peopleDirectoryRepository)
        when (mode) {
            "customers" -> {
                val page = repository.fetchCustomers(offset, PAGE_SIZE, staffIds)
                customers.addAll(page.items)
                hasMore = page.hasMore
                offset += PAGE_SIZE
            }
            "guest_orders" -> {
                val page = repository.fetchGuestOrders(offset, PAGE_SIZE)
                guestOrders.addAll(page.items)
                hasMore = page.hasMore
                offset += PAGE_SIZE
            }
            "staff" -> {
                val page = repository.fetchStaff(offset, PAGE_SIZE)
                staff.addAll(page.items)
                hasMore = page.hasMore
                offset += PAGE_SIZE
            }
        }
        render()
    }

    private fun loadNextPage() {
        if (loading || !hasMore || mode == "permissions") return
        loading = true
        status.text = getString(R.string.common_loading_more)
        scope.launch {
            runCatching { loadPage(reset = false) }
                .onFailure { status.text = getString(R.string.common_load_more_failed_format, it.message ?: getString(R.string.common_unknown_error)) }
            loading = false
        }
    }

    private fun render() {
        if (!::list.isInitialized || mode == "permissions") return
        list.removeAllViews()
        if (mode == "customers") {
            val visible = customers.filter {
                query.isBlank() || listOf(it.name, it.email, it.phone, it.address)
                    .any { value -> value.contains(query.trim(), true) }
            }
            list.addView(text(getString(R.string.people_customer_count_format, customers.size, visible.size), 12f, MUTED))
            visible.forEach { customer ->
                val card = card()
                card.addView(text(customer.name.ifBlank { getString(R.string.common_name_missing) }, 16f, INK, true))
                card.addView(text(getString(R.string.people_contact_format, customer.phone.ifBlank { "—" }, customer.email.ifBlank { "—" }), 12f, MUTED))
                if (customer.address.isNotBlank()) card.addView(text(getString(R.string.common_address_format, customer.address), 12f, MUTED))
                card.addView(text(getString(R.string.people_customer_status_format, customer.loyaltyPoints, getString(if (customer.blocked) R.string.common_blocked else R.string.common_active)), 12f, if (customer.blocked) ERROR else GREEN))
                card.addView(text(getString(R.string.common_created_format, customer.createdAt), 11f, MUTED))
                list.addView(card, spaced())
            }
            status.text = getString(R.string.people_customer_loaded_format, customers.size)
        } else if (mode == "guest_orders") {
            val visible = guestOrders.filter {
                query.isBlank() || listOf(it.orderId, it.name, it.phone, it.address)
                    .any { value -> value.contains(query.trim(), true) }
            }
            list.addView(text(getString(R.string.people_guest_count_format, guestOrders.size, visible.size), 12f, MUTED))
            visible.forEach { guest ->
                val card = card()
                card.addView(text(guest.name.ifBlank { getString(R.string.people_guest_customer) }, 16f, INK, true))
                card.addView(text(getString(R.string.people_guest_order_format, guest.orderId, guest.phone), 12f, MUTED))
                if (guest.address.isNotBlank()) card.addView(text(getString(R.string.common_address_format, guest.address), 12f, MUTED))
                card.addView(text(getString(R.string.people_order_date_format, guest.createdAt), 11f, MUTED))
                list.addView(card, spaced())
            }
            status.text = getString(R.string.people_guest_loaded_format, guestOrders.size)
        } else {
            val visible = staff.filter {
                query.isBlank() || listOf(it.name, it.email, it.role)
                    .any { value -> value.contains(query.trim(), true) }
            }
            list.addView(text(getString(R.string.people_staff_count_format, staff.size, visible.size), 12f, MUTED))
            visible.forEach { member ->
                val card = card()
                card.addView(text(member.name.ifBlank { "নাম নেই" }, 16f, INK, true))
                card.addView(text(getString(R.string.common_email_format, member.email), 12f, MUTED))
                card.addView(text(getString(R.string.people_role_status_format, roleLabel(member.role), getString(if (member.active) R.string.common_active else R.string.common_inactive)), 12f, if (member.active) GREEN else ERROR))
                card.addView(text(getString(R.string.common_created_format, member.createdAt), 11f, MUTED))
                list.addView(card, spaced())
            }
            status.text = getString(R.string.people_staff_loaded_format, staff.size)
        }
        loadMoreButton.visibility = if (hasMore) View.VISIBLE else View.GONE
        if (list.childCount == 1) list.addView(text(getString(R.string.common_no_records), 14f, MUTED), spaced())
    }

    private fun renderPermissions() {
        list.removeAllViews()
        status.text = getString(R.string.people_permission_projection)
        val actions = listOf(
            AdminAction.MANAGE_PRODUCTS to getString(R.string.permission_manage_products),
            AdminAction.MANAGE_ORDERS to getString(R.string.permission_manage_orders),
            AdminAction.MANAGE_FINANCE to getString(R.string.permission_manage_finance),
            AdminAction.MANAGE_USERS to getString(R.string.permission_manage_customers),
            AdminAction.MANAGE_STAFF to getString(R.string.permission_manage_staff),
            AdminAction.MANAGE_SETTINGS to getString(R.string.permission_manage_settings),
            AdminAction.VIEW_ACTIVITY to getString(R.string.permission_view_activity),
            AdminAction.MANAGE_SUPPLIER_ACCOUNTING to getString(R.string.permission_supplier_accounting),
            AdminAction.ACCESS_RESELLER to getString(R.string.permission_reseller_sector)
        )
        val roles = listOf(
            getString(R.string.role_admin) to AdminPrincipal.AdminAccount("permission-preview", false),
            getString(R.string.role_manager) to AdminPrincipal.StaffAccount("permission-preview", AdminRole.MANAGER, true),
            getString(R.string.role_order_manager) to AdminPrincipal.StaffAccount("permission-preview", AdminRole.ORDER_MANAGER, true),
            getString(R.string.role_product_manager) to AdminPrincipal.StaffAccount("permission-preview", AdminRole.PRODUCT_MANAGER, true)
        )
        roles.forEach { (label, principal) ->
            val card = card()
            card.addView(text(label, 16f, INK, true))
            actions.forEach { (action, actionLabel) ->
                val allowed = AdminAccessPolicy.allows(principal, action)
                card.addView(text(getString(R.string.people_permission_status_format, actionLabel, getString(if (allowed) R.string.common_allowed else R.string.common_denied)), 12f, if (allowed) GREEN else MUTED))
            }
            list.addView(card, spaced())
        }
        list.addView(text(
            getString(R.string.people_permission_disclaimer),
            12f, MUTED
        ), spaced())
        loadMoreButton.visibility = View.GONE
    }

    private fun exportCsv() {
        val payload = when (mode) {
            "customers" -> {
                val rows = customers.filter {
                    query.isBlank() || listOf(it.name, it.email, it.phone, it.address).any { value -> value.contains(query.trim(), true) }
                }
                if (rows.isEmpty()) return noExportRows()
                val lines = buildList {
                    add(listOf("Name", "Email", "Phone", "Address", "Loyalty Points", "Blocked", "Created At").joinToString(",") { csv(it) })
                    rows.forEach { add(listOf(it.name, it.email, it.phone, it.address, it.loyaltyPoints, it.blocked, it.createdAt).joinToString(",") { value -> csv(value) }) }
                }
                lines.joinToString("\n")
            }
            "guest_orders" -> {
                val rows = guestOrders.filter {
                    query.isBlank() || listOf(it.orderId, it.name, it.phone, it.address).any { value -> value.contains(query.trim(), true) }
                }
                if (rows.isEmpty()) return noExportRows()
                val lines = buildList {
                    add(listOf("Order ID", "Name", "Phone", "Address", "Order Date").joinToString(",") { csv(it) })
                    rows.forEach { add(listOf(it.orderId, it.name, it.phone, it.address, it.createdAt).joinToString(",") { value -> csv(value) }) }
                }
                lines.joinToString("\\n")
            }
            "staff" -> {
                val rows = staff.filter {
                    query.isBlank() || listOf(it.name, it.email, it.role).any { value -> value.contains(query.trim(), true) }
                }
                if (rows.isEmpty()) return noExportRows()
                val lines = buildList {
                    add(listOf("Name", "Email", "Role", "Active", "Created At").joinToString(",") { csv(it) })
                    rows.forEach { add(listOf(it.name, it.email, it.role, it.active, it.createdAt).joinToString(",") { value -> csv(value) }) }
                }
                lines.joinToString("\n")
            }
            else -> return noExportRows()
        }
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR People Directory")
            putExtra(Intent.EXTRA_TEXT, "\uFEFF$payload")
        }, getString(R.string.people_share_csv)))
    }

    private fun noExportRows() {
        status.text = getString(R.string.common_no_export_rows)
    }

    private fun csv(value: Any?): String = "\"${value?.toString().orEmpty().replace("\"", "\"\"")}\""

    private fun roleLabel(role: String) = when (role) {
        "manager" -> getString(R.string.role_manager)
        "order_manager" -> getString(R.string.role_order_manager)
        "product_manager" -> getString(R.string.role_product_manager)
        "admin" -> getString(R.string.role_admin)
        else -> role.ifBlank { getString(R.string.common_unknown) }
    }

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
        val GREEN = AdminDesignTokens.Status.success
        val ERROR = AdminDesignTokens.Status.error
    }
}
