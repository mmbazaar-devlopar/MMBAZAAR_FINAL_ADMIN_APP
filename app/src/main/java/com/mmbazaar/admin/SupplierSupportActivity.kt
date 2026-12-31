package com.mmbazaar.admin

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.OpenableColumns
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
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.core.security.AdminAccessPolicy
import com.mmbazaar.admin.core.security.AdminAction
import com.mmbazaar.admin.feature.supplier.domain.SupplierSupportTicket
import com.mmbazaar.admin.feature.supplier.domain.SupplierSupportTicketDetail
import com.mmbazaar.admin.feature.supplier.domain.SupplierSupportAttachment
import com.mmbazaar.admin.feature.supplier.domain.SupplierProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/** Supplier-only operational support cases. Customer order linkage is validated by Supplier attribution in Supabase. */
class SupplierSupportActivity : ScopedPreferencesActivity() {
    override fun preferencesScopeKey(): String = "supplier"

    private val app get() = application as AdminApplication
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var suppliers: List<SupplierProfile> = emptyList()
    private var tickets = mutableListOf<SupplierSupportTicket>()
    private var selectedSupplierId = ""
    private var selectedStatus = "all"
    private var query = ""
    private var offset = 0
    private var hasMore = false
    private var loading = false
    private var pendingAttachment: SupplierSupportTicketDetail? = null
    private lateinit var supplierFilter: Spinner
    private lateinit var statusFilter: Spinner
    private lateinit var search: EditText
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private var suppressFilters = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val principal = (app.authRuntime?.sessionCoordinator?.state as? AdminSessionState.Authenticated)?.principal
        if (!AdminAccessPolicy.allows(principal, AdminAction.MANAGE_ORDERS)) {
            finish()
            return
        }
        buildScreen()
        loadSuppliers()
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
        root.addView(SupplierBusinessNavigation.header(this, "Supplier Support"))
        root.addView(text(
            "Supplier-scoped operational cases, internal notes, SLA, escalation ও private attachments. Customer-visible messages এই module থেকে পাঠানো হয় না.",
            12f, MUTED
        ))
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("ফিরে যান") { finish() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("Refresh") { loadTickets() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        actions.addView(button("＋ New case") { showCreateTicket() }, LinearLayout.LayoutParams(0, dp(44), 1f))
        root.addView(actions, spaced())
        supplierFilter = Spinner(this)
        statusFilter = Spinner(this)
        val filters = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        filters.addView(supplierFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginEnd = dp(4) })
        filters.addView(statusFilter, LinearLayout.LayoutParams(0, dp(48), 1f).apply { marginStart = dp(4) })
        root.addView(filters, spaced())
        search = EditText(this).apply {
            hint = "Ticket number, subject, order ID"
            setSingleLine(true)
        }
        root.addView(search, LinearLayout.LayoutParams(-1, dp(48)))
        status = text("Supplier support cases লোড হচ্ছে…", 12f, MUTED)
        root.addView(status)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        supplierFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedSupplierId = suppliers.getOrNull(position)?.id.orEmpty()
                loadTickets()
            }
        }
        val statuses = listOf("সব", "Open", "In progress", "Waiting Supplier", "Waiting Internal", "Resolved", "Closed", "Rejected")
        statusFilter.adapter = adapter(statuses)
        statusFilter.onItemSelectedListener = listener { position ->
            if (!suppressFilters) {
                selectedStatus = listOf("all", "open", "in_progress", "waiting_supplier", "waiting_internal", "resolved", "closed", "rejected")
                    .getOrElse(position) { "all" }
                loadTickets()
            }
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                query = s?.toString().orEmpty()
                loadTickets()
            }
            override fun afterTextChanged(s: android.text.Editable?) = Unit
        })
    }

    private fun loadSuppliers() {
        status.text = "Supplier list লোড হচ্ছে…"
        scope.launch {
            runCatching { requireNotNull(app.supplierRepository).fetchSuppliers() }
                .onSuccess { result ->
                    suppliers = result
                    if (suppliers.isEmpty()) {
                        status.text = "Supplier support শুরু করতে আগে Supplier profile তৈরি করুন।"
                        return@onSuccess
                    }
                    suppressFilters = true
                    supplierFilter.adapter = adapter(suppliers.map { "${it.name} • ${it.id}" })
                    selectedSupplierId = suppliers.first().id
                    statusFilter.setSelection(0)
                    suppressFilters = false
                    loadTickets()
                }
                .onFailure { status.text = "Supplier list লোড হয়নি: ${it.message ?: "অজানা সমস্যা"}" }
        }
    }

    private fun loadTickets() {
        if (loading || selectedSupplierId.isBlank()) return
        loading = true
        offset = 0
        scope.launch {
            runCatching {
                requireNotNull(app.supplierSupportRepository)
                    .fetchTickets(selectedSupplierId, selectedStatus, query, 0, PAGE_SIZE)
            }.onSuccess { page ->
                tickets.clear()
                tickets.addAll(page.rows)
                hasMore = page.hasMore
                offset = page.rows.size
                renderTickets()
            }.onFailure { failure ->
                status.text = "Supplier support queue লোড হয়নি: ${failure.message ?: "অজানা সমস্যা"}"
                list.removeAllViews()
            }
            loading = false
        }
    }

    private fun loadMore() {
        if (loading || !hasMore) return
        loading = true
        scope.launch {
            runCatching {
                requireNotNull(app.supplierSupportRepository)
                    .fetchTickets(selectedSupplierId, selectedStatus, query, offset, PAGE_SIZE)
            }.onSuccess { page ->
                val known = tickets.mapTo(mutableSetOf(), SupplierSupportTicket::id)
                tickets.addAll(page.rows.filter { known.add(it.id) })
                offset += page.rows.size
                hasMore = page.hasMore
                renderTickets()
            }.onFailure { status.text = "আরও ticket লোড হয়নি: ${it.message ?: "অজানা সমস্যা"}" }
            loading = false
        }
    }

    private fun renderTickets() {
        list.removeAllViews()
        status.text = "${tickets.size}টি Supplier support case ${if (hasMore) "• আরও আছে" else ""}"
        if (tickets.isEmpty()) list.addView(text("এই Supplier-এর কোনো support case নেই।", 13f, MUTED))
        tickets.forEach { ticket ->
            val card = card()
            card.addView(text("${ticket.ticketNumber} • ${ticket.subject}", 14f, INK, true))
            card.addView(text(
                "${ticket.category} • ${ticket.priority.uppercase(Locale.ROOT)} • ${statusLabel(ticket.status)}",
                11f, if (ticket.status == "resolved" || ticket.status == "closed") GREEN else MUTED
            ))
            card.addView(text(
                "Order: ${ticket.orderId.ifBlank { "Not linked" }} • SLA: ${ticket.slaTargetAt ?: "Not configured"}",
                11f, MUTED
            ))
            card.addView(button("Case detail / actions") { showTicketDetail(ticket.id) }, spaced())
            list.addView(card, spaced())
        }
        if (hasMore) list.addView(button("আরও case লোড করুন") { loadMore() }, spaced())
    }

    private fun showCreateTicket() {
        if (suppliers.isEmpty()) return
        val supplier = Spinner(this).apply {
            adapter = adapter(suppliers.map { "${it.name} • ${it.id}" })
            setSelection(suppliers.indexOfFirst { it.id == selectedSupplierId }.coerceAtLeast(0))
        }
        val category = EditText(this).apply { hint = "Category (delivery, product, payment, account…)" }
        val priority = Spinner(this).apply { adapter = adapter(listOf("Normal", "Low", "High", "Urgent")) }
        val subject = EditText(this).apply { hint = "Subject" }
        val description = EditText(this).apply { hint = "Description (minimum 10 characters)"; minLines = 3; maxLines = 6 }
        val orderId = EditText(this).apply { hint = "Supplier-attributed customer Order ID (optional)" }
        val sla = EditText(this).apply { hint = "SLA target ISO-8601 (optional)" }
        val form = formBox().apply {
            addView(text("Customer order link দিলে backend order-time supplier attribution যাচাই করবে।", 11f, MUTED))
            addView(supplier, spaced())
            addView(category, spaced())
            addView(priority, spaced())
            addView(subject, spaced())
            addView(description, spaced())
            addView(orderId, spaced())
            addView(sla, spaced())
        }
        val dialog = AlertDialog.Builder(this).setTitle("Create Supplier support case")
            .setView(ScrollView(this).apply { addView(form) })
            .setNegativeButton("Cancel", null).setPositiveButton("Create", null).create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save ->
                if (subject.text.isNullOrBlank() || description.text.length < 10 || category.text.isNullOrBlank()) {
                    subject.error = if (subject.text.isNullOrBlank()) "Subject required" else null
                    description.error = if (description.text.length < 10) "Minimum 10 characters" else null
                    category.error = if (category.text.isNullOrBlank()) "Category required" else null
                    return@setOnClickListener
                }
                val supplierProfile = suppliers.getOrNull(supplier.selectedItemPosition) ?: return@setOnClickListener
                val priorityKey = listOf("normal", "low", "high", "urgent").getOrElse(priority.selectedItemPosition) { "normal" }
                save.isEnabled = false
                scope.launch {
                    runCatching {
                        requireNotNull(app.supplierSupportRepository).createTicket(
                            supplierProfile.id, category.text.toString(), priorityKey,
                            subject.text.toString(), description.text.toString(),
                            orderId.text.toString(), sla.text.toString().trim().ifBlank { null }
                        )
                    }.onSuccess { id ->
                        dialog.dismiss()
                        selectedSupplierId = supplierProfile.id
                        status.text = "Supplier support case created: $id"
                        loadTickets()
                        showTicketDetail(id)
                    }.onFailure {
                        save.isEnabled = true
                        status.text = "Support case তৈরি হয়নি: ${it.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showTicketDetail(ticketId: String) {
        scope.launch {
            runCatching { requireNotNull(app.supplierSupportRepository).fetchTicketDetail(ticketId) }
                .onSuccess { detail -> renderTicketDetail(detail) }
                .onFailure { status.text = "Ticket detail লোড হয়নি: ${it.message ?: "অজানা সমস্যা"}" }
        }
    }

    private fun renderTicketDetail(detail: SupplierSupportTicketDetail) {
        val ticket = detail.ticket
        val box = formBox()
        box.addView(text(
            "${ticket.ticketNumber} • ${ticket.status.uppercase(Locale.ROOT)} • ${ticket.priority.uppercase(Locale.ROOT)}\n" +
                "Supplier: ${suppliers.firstOrNull { it.id == ticket.supplierId }?.name ?: ticket.supplierId}\n" +
                "Order: ${ticket.orderId.ifBlank { "Not linked" }}\nSLA: ${ticket.slaTargetAt ?: "Not configured"} • ${detail.slaState}",
            12f, if (detail.slaState == "overdue") ERROR else MUTED, true
        ))
        box.addView(text(ticket.subject, 16f, INK, true), spaced())
        box.addView(text(ticket.description, 13f, MUTED), spaced())
        box.addView(text("Timeline", 13f, INK, true), spaced())
        detail.events.take(30).forEach { event ->
            box.addView(text(
                "${event.eventType} • ${event.previousStatus} → ${event.newStatus}\n${event.reason}\n${event.createdAt}",
                11f, MUTED
            ), spaced())
        }
        box.addView(text("Internal notes", 13f, INK, true), spaced())
        if (detail.messages.isEmpty()) box.addView(text("No internal note yet.", 11f, MUTED))
        detail.messages.take(20).forEach { message ->
            box.addView(text("${message.body}\n${message.createdAt}", 11f, MUTED), spaced())
        }
        box.addView(text("Private attachments", 13f, INK, true), spaced())
        if (detail.attachments.isEmpty()) box.addView(text("No attachment yet.", 11f, MUTED))
        detail.attachments.forEach { attachment ->
            box.addView(button("${attachment.fileName} • ${attachment.byteSize} bytes") {
                openAttachment(attachment)
            }, spaced())
        }
        box.addView(button("Internal note যোগ করুন") { showAddNote(ticket.id) }, spaced())
        box.addView(button("Status / assignment / SLA update") { showUpdateTicket(ticket) }, spaced())
        box.addView(button("Escalate priority") { showEscalate(ticket.id) }, spaced())
        box.addView(button("Private attachment upload") { pickAttachment(detail) }, spaced())
        AlertDialog.Builder(this).setTitle("Supplier Support • ${ticket.ticketNumber}")
            .setView(ScrollView(this).apply { addView(box) })
            .setPositiveButton("Close", null).show()
    }

    private fun showAddNote(ticketId: String) {
        val body = EditText(this).apply { hint = "Internal note"; minLines = 3; maxLines = 6 }
        AlertDialog.Builder(this).setTitle("Internal Supplier support note")
            .setView(body).setNegativeButton("Cancel", null)
            .setPositiveButton("Save note") { _, _ ->
                val value = body.text.toString().trim()
                if (value.isBlank() || value.length > 5000) {
                    status.text = "Internal note ১–৫,০০০ অক্ষরের মধ্যে হতে হবে।"
                    return@setPositiveButton
                }
                scope.launch {
                    runCatching { requireNotNull(app.supplierSupportRepository).addInternalNote(ticketId, value) }
                        .onSuccess { showTicketDetail(ticketId) }
                        .onFailure { status.text = "Internal note সংরক্ষিত হয়নি: ${it.message ?: "অজানা সমস্যা"}" }
                }
            }.show()
    }

    private fun showUpdateTicket(ticket: SupplierSupportTicket) {
        val statuses = listOf("open", "in_progress", "waiting_supplier", "waiting_internal", "resolved", "closed", "rejected")
        val statusSpinner = Spinner(this).apply { adapter = adapter(statuses.map(::statusLabel)); setSelection(statuses.indexOf(ticket.status).coerceAtLeast(0)) }
        val assigned = EditText(this).apply { hint = "Assigned staff UUID (optional)"; setText(ticket.assignedTo.orEmpty()) }
        val sla = EditText(this).apply { hint = "SLA target ISO-8601 (optional)"; setText(ticket.slaTargetAt.orEmpty()) }
        val reason = EditText(this).apply { hint = "Update reason"; minLines = 2 }
        val form = formBox().apply {
            addView(statusSpinner)
            addView(assigned, spaced())
            addView(sla, spaced())
            addView(reason, spaced())
        }
        AlertDialog.Builder(this).setTitle("Update ${ticket.ticketNumber}")
            .setView(form).setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null).create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save ->
                        val note = reason.text.toString().trim()
                        if (note.length < 4) { reason.error = "Reason required"; return@setOnClickListener }
                        save.isEnabled = false
                        scope.launch {
                            runCatching {
                                requireNotNull(app.supplierSupportRepository).updateTicket(
                                    ticket.id, statuses[statusSpinner.selectedItemPosition],
                                    assigned.text.toString().trim().ifBlank { null },
                                    sla.text.toString().trim().ifBlank { null }, note
                                )
                            }.onSuccess { dialog.dismiss(); showTicketDetail(ticket.id); loadTickets() }
                                .onFailure { save.isEnabled = true; status.text = "Ticket update হয়নি: ${it.message ?: "অজানা সমস্যা"}" }
                        }
                    }
                }
                dialog.show()
            }
    }

    private fun showEscalate(ticketId: String) {
        val reason = EditText(this).apply { hint = "Escalation reason"; minLines = 2 }
        AlertDialog.Builder(this).setTitle("Escalate Supplier support")
            .setView(reason).setNegativeButton("Cancel", null)
            .setPositiveButton("Escalate") { _, _ ->
                val value = reason.text.toString().trim()
                if (value.length < 4) { status.text = "Escalation reason প্রয়োজন।"; return@setPositiveButton }
                scope.launch {
                    runCatching { requireNotNull(app.supplierSupportRepository).escalateTicket(ticketId, value) }
                        .onSuccess { showTicketDetail(ticketId); loadTickets() }
                        .onFailure { status.text = "Escalation হয়নি: ${it.message ?: "অজানা সমস্যা"}" }
                }
            }.show()
    }

    private fun pickAttachment(detail: SupplierSupportTicketDetail) {
        pendingAttachment = detail
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/plain"))
        }
        startActivityForResult(intent, REQUEST_SUPPORT_ATTACHMENT)
    }

    @Deprecated("Legacy document picker retained for minSdk compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_SUPPORT_ATTACHMENT || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        val detail = pendingAttachment ?: return
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { readAttachment(uri) } }
                .onSuccess { file -> confirmAttachmentUpload(detail, file.first, file.second, file.third) }
                .onFailure { status.text = "Attachment পড়া যায়নি: ${it.message ?: "অজানা সমস্যা"}" }
        }
    }

    private fun readAttachment(uri: Uri): Triple<ByteArray, String, String> {
        val name = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
            ?.takeIf(String::isNotBlank) ?: "supplier-support-file"
        require(name.length <= 240)
        val mime = contentResolver.getType(uri)?.lowercase(Locale.ROOT).orEmpty()
        require(mime in setOf("application/pdf", "image/jpeg", "image/png", "image/webp", "text/plain"))
        val bytes = contentResolver.openInputStream(uri)?.use { input ->
            val output = java.io.ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= 10 * 1024 * 1024) { "Attachment সর্বোচ্চ ১০ MB হতে পারবে।" }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        } ?: error("Attachment file পড়া যায়নি।")
        return Triple(bytes, name, mime)
    }

    private fun confirmAttachmentUpload(detail: SupplierSupportTicketDetail, bytes: ByteArray, name: String, mime: String) {
        val note = EditText(this).apply { hint = "Attachment note (optional)" }
        AlertDialog.Builder(this).setTitle("Upload private attachment")
            .setMessage("$name • $mime • ${bytes.size} bytes")
            .setView(note).setNegativeButton("Cancel", null)
            .setPositiveButton("Upload", null).create().also { dialog ->
                dialog.setOnShowListener {
                    dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save ->
                        if (note.text.length > 1000) { note.error = "Maximum 1,000 characters"; return@setOnClickListener }
                        save.isEnabled = false
                        scope.launch {
                            runCatching {
                                requireNotNull(app.supplierSupportRepository).uploadAttachment(
                                    detail.ticket.id, detail.ticket.supplierId, name, mime, bytes, note.text.toString()
                                )
                            }.onSuccess { dialog.dismiss(); showTicketDetail(detail.ticket.id) }
                                .onFailure { save.isEnabled = true; status.text = "Attachment upload হয়নি: ${it.message ?: "অজানা সমস্যা"}" }
                        }
                    }
                }
                dialog.show()
            }
    }

    private fun openAttachment(item: SupplierSupportAttachment) {
        scope.launch {
            runCatching {
                val url = requireNotNull(app.supplierSupportRepository).createAttachmentSignedUrl(item.storageObjectPath)
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure { status.text = "Private attachment খোলা যায়নি: ${it.message ?: "অজানা সমস্যা"}" }
        }
    }

    private fun statusLabel(value: String) = when (value) {
        "open" -> "Open"
        "in_progress" -> "In progress"
        "waiting_supplier" -> "Waiting Supplier"
        "waiting_internal" -> "Waiting Internal"
        "resolved" -> "Resolved"
        "closed" -> "Closed"
        "rejected" -> "Rejected"
        else -> value
    }

    private fun listener(action: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = action(position)
    }
    private fun adapter(values: List<String>) = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, values)
    private fun formBox() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(8), dp(18), dp(8))
    }
    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = GradientDrawable().apply {
            setColor(SURFACE); cornerRadius = dp(14).toFloat(); setStroke(dp(1), BORDER)
        }
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }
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
    private fun spaced() = LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(8) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private val INK get() = scopedPalette.textPrimary
    private val MUTED get() = scopedPalette.textSecondary
    private val BACKGROUND get() = scopedPalette.canvas
    private val SURFACE get() = scopedPalette.surface
    private val BORDER get() = scopedPalette.border
    private val GREEN get() = AdminDesignTokens.Status.success
    private val ERROR get() = AdminDesignTokens.Status.error

    private companion object {
        const val PAGE_SIZE = 50
        const val REQUEST_SUPPORT_ATTACHMENT = 5300
    }
}
