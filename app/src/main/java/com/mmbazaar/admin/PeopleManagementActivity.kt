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
class PeopleManagementActivity : Activity() {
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
        window.statusBarColor = INK
        window.navigationBarColor = INK
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(8))
            setBackgroundColor(BACKGROUND)
        }
        addMmBazaarBrandHeader(root)
        root.addView(text("MM BAZAAR  /  ADMINISTRATION", 12f, MUTED))
        root.addView(text("কাস্টমার, স্টাফ ও পারমিশন", 23f, INK, true))
        root.addView(text(
            "এই স্ক্রিনে পরিচিতি ও বর্তমান role status দেখা যাবে। Staff provisioning, activation এবং customer block/unblock আপাতত বন্ধ রাখা হয়েছে।",
            12f, MUTED
        ))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("ফিরে যান") { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("রিফ্রেশ") { load() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("CSV এক্সপোর্ট") { exportCsv() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions)
        modeSpinner = Spinner(this).apply {
            adapter = adapter(listOf("কাস্টমার", "গেস্ট অর্ডার", "স্টাফ", "রোল পারমিশন"))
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
            hint = "নাম, ইমেইল, ফোন বা role দিয়ে খুঁজুন"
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
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        loadMoreButton = button("আরও লোড করুন") { loadNextPage() }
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
        status.text = "পরিচিতির তথ্য লোড হচ্ছে…"
        scope.launch {
            runCatching {
                if (!staffIdsLoaded) {
                    staffIds = requireNotNull(app.peopleDirectoryRepository).fetchStaffIds()
                    staffIdsLoaded = true
                }
                loadPage(reset = true)
            }.onFailure {
                status.text = "লোড করা যায়নি: ${it.message ?: "অজানা সমস্যা"}"
                list.removeAllViews()
                list.addView(text("Admin permission এবং users/staff RLS access যাচাই করে আবার রিফ্রেশ করুন।", 14f, ERROR))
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
        status.text = "আরও তথ্য লোড হচ্ছে…"
        scope.launch {
            runCatching { loadPage(reset = false) }
                .onFailure { status.text = "আরও তথ্য লোড হয়নি: ${it.message ?: "অজানা সমস্যা"}" }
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
            list.addView(text("লোড করা কাস্টমার: ${customers.size}  •  এই অনুসন্ধানে: ${visible.size}", 12f, MUTED))
            visible.forEach { customer ->
                val card = card()
                card.addView(text(customer.name.ifBlank { "নাম নেই" }, 16f, INK, true))
                card.addView(text("Phone: ${customer.phone.ifBlank { "—" }}  •  Email: ${customer.email.ifBlank { "—" }}", 12f, MUTED))
                if (customer.address.isNotBlank()) card.addView(text("Address: ${customer.address}", 12f, MUTED))
                card.addView(text("Loyalty points: ${customer.loyaltyPoints}  •  ${if (customer.blocked) "Blocked" else "Active"}", 12f, if (customer.blocked) ERROR else GREEN))
                card.addView(text("Created: ${customer.createdAt}", 11f, MUTED))
                list.addView(card, spaced())
            }
            status.text = "কাস্টমার directory • ${customers.size}টি রেকর্ড লোড হয়েছে"
        } else if (mode == "guest_orders") {
            val visible = guestOrders.filter {
                query.isBlank() || listOf(it.orderId, it.name, it.phone, it.address)
                    .any { value -> value.contains(query.trim(), true) }
            }
            list.addView(text("লোড করা Guest order contact: ${guestOrders.size}  •  এই অনুসন্ধানে: ${visible.size}", 12f, MUTED))
            visible.forEach { guest ->
                val card = card()
                card.addView(text(guest.name.ifBlank { "Guest customer" }, 16f, INK, true))
                card.addView(text("Order #${guest.orderId}  •  Phone: ${guest.phone}", 12f, MUTED))
                if (guest.address.isNotBlank()) card.addView(text("Address: ${guest.address}", 12f, MUTED))
                card.addView(text("Order date: ${guest.createdAt}", 11f, MUTED))
                list.addView(card, spaced())
            }
            status.text = "Guest order contacts • ${guestOrders.size}টি রেকর্ড লোড হয়েছে"
        } else {
            val visible = staff.filter {
                query.isBlank() || listOf(it.name, it.email, it.role)
                    .any { value -> value.contains(query.trim(), true) }
            }
            list.addView(text("লোড করা স্টাফ: ${staff.size}  •  এই অনুসন্ধানে: ${visible.size}", 12f, MUTED))
            visible.forEach { member ->
                val card = card()
                card.addView(text(member.name.ifBlank { "নাম নেই" }, 16f, INK, true))
                card.addView(text("Email: ${member.email}", 12f, MUTED))
                card.addView(text("Role: ${roleLabel(member.role)}  •  ${if (member.active) "Active" else "Inactive"}", 12f, if (member.active) GREEN else ERROR))
                card.addView(text("Created: ${member.createdAt}", 11f, MUTED))
                list.addView(card, spaced())
            }
            status.text = "Staff directory • ${staff.size}টি রেকর্ড লোড হয়েছে"
        }
        loadMoreButton.visibility = if (hasMore) View.VISIBLE else View.GONE
        if (list.childCount == 1) list.addView(text("কোনো তথ্য পাওয়া যায়নি।", 14f, MUTED), spaced())
    }

    private fun renderPermissions() {
        list.removeAllViews()
        status.text = "Client role/action policy projection • Backend RLS/RPC remains authoritative"
        val actions = listOf(
            AdminAction.MANAGE_PRODUCTS to "পণ্য ব্যবস্থাপনা",
            AdminAction.MANAGE_ORDERS to "অর্ডার ব্যবস্থাপনা",
            AdminAction.MANAGE_FINANCE to "Finance",
            AdminAction.MANAGE_USERS to "কাস্টমার ব্যবস্থাপনা",
            AdminAction.MANAGE_STAFF to "স্টাফ ব্যবস্থাপনা",
            AdminAction.MANAGE_SETTINGS to "সেটিংস",
            AdminAction.VIEW_ACTIVITY to "Activity log",
            AdminAction.MANAGE_SUPPLIER_ACCOUNTING to "Supplier accounting",
            AdminAction.ACCESS_RESELLER to "Reseller sector"
        )
        val roles = listOf(
            "Admin" to AdminPrincipal.AdminAccount("permission-preview", false),
            "Manager" to AdminPrincipal.StaffAccount("permission-preview", AdminRole.MANAGER, true),
            "Order Manager" to AdminPrincipal.StaffAccount("permission-preview", AdminRole.ORDER_MANAGER, true),
            "Product Manager" to AdminPrincipal.StaffAccount("permission-preview", AdminRole.PRODUCT_MANAGER, true)
        )
        roles.forEach { (label, principal) ->
            val card = card()
            card.addView(text(label, 16f, INK, true))
            actions.forEach { (action, actionLabel) ->
                val allowed = AdminAccessPolicy.allows(principal, action)
                card.addView(text("$actionLabel: ${if (allowed) "অনুমোদিত" else "নিষিদ্ধ"}", 12f, if (allowed) GREEN else MUTED))
            }
            list.addView(card, spaced())
        }
        list.addView(text(
            "এই তালিকা অ্যাপের fail-closed UI policy দেখায়। Live Supabase RLS ও guarded RPC-ই চূড়ান্ত authorization; কোনো permission এখানে পরিবর্তন করা যায় না।",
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
        }, "Directory CSV শেয়ার করুন"))
    }

    private fun noExportRows() {
        status.text = "এক্সপোর্ট করার মতো তথ্য নেই।"
    }

    private fun csv(value: Any?): String = "\"${value?.toString().orEmpty().replace("\"", "\"\"")}\""

    private fun roleLabel(role: String) = when (role) {
        "manager" -> "Manager"
        "order_manager" -> "Order Manager"
        "product_manager" -> "Product Manager"
        "admin" -> "Admin"
        else -> role.ifBlank { "Unknown" }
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

    private companion object {
        const val PAGE_SIZE = 50
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val BACKGROUND = AdminDesignTokens.light.canvas
        val GREEN = AdminDesignTokens.Status.success
        val ERROR = AdminDesignTokens.Status.error
    }
}
