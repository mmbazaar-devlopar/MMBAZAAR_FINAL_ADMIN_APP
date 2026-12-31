package com.mmbazaar.admin.feature.ownbusiness.purchases.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.purchases.domain.*
import java.math.BigDecimal

/** Own-only procurement workspace. All writes are routed through the authenticated procurement controller. */
class OwnProcurementView(
    context: Context,
    private val actions: Actions
) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun saveVendor(draft: OwnProcurementVendorDraft)
        fun createRequisition(input: OwnProcurementRequisitionInput)
        fun openRequisition(id: String)
        fun createRfq(input: OwnProcurementRfqDraft)
        fun reviewRequisition(id: String, approved: Boolean, lines: List<OwnProcurementLineInput>, note: String)
        fun openRfq(id: String)
        fun recordQuotation(input: OwnVendorQuotationInput)
        fun awardQuotation(quotationId: String, notes: String)
        fun openPurchaseOrder(id: String)
        fun receivePurchaseOrder(id: String, lines: List<OwnProcurementReceiptLineInput>, reference: String, note: String)
        fun registerInvoice(input: OwnSupplierInvoiceInput)
        fun openGoodsReceipt(id: String)
        fun inspectReceipt(id: String, lines: List<OwnProcurementInspectionLineInput>, note: String)
        fun openInvoice(id: String)
        fun reviewInvoice(id: String, approve: Boolean, reason: String)
        fun backToPurchases()
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(18), dp(20), dp(18), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private val status = TextView(context)
    private val metrics = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val vendors = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val details = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var products: List<OwnProduct> = emptyList()
    private var stateVendors: List<OwnProcurementVendor> = emptyList()

    init {
        isFillViewport = true
        content.addView(label("OWN BUSINESS  /  PROCUREMENT", 11f, MUTED, true))
        content.addView(label("Procurement Control Center", 25f, INK, true))
        content.addView(label("Vendor, requisition ও purchasing workflow", 13f, MUTED))
        content.addView(status, spaced())
        content.addView(button("রিফ্রেশ") { actions.reload() }, spaced())
        content.addView(button("নতুন Vendor যোগ করুন") { showVendorDialog() }, spaced())
        content.addView(button("Purchase Requisition তৈরি করুন") { showRequisitionDialog() }, spaced())
        content.addView(label("Operational overview", 19f, INK, true), spaced())
        content.addView(metrics, spaced())
        content.addView(label("Own Business Vendors", 19f, INK, true), spaced())
        content.addView(vendors, spaced())
        content.addView(details, spaced())
        content.addView(button("সাধারণ Purchase Ledger-এ ফিরে যান") { actions.backToPurchases() }, spaced())
        addView(content)
    }

    fun render(state: OwnProcurementState) {
        products = state.products
        stateVendors = state.vendors
        status.text = when {
            state.loading -> "Procurement তথ্য লোড হচ্ছে…"
            state.saving -> "পরিবর্তন সংরক্ষণ হচ্ছে…"
            state.permissionDenied -> "এই Procurement কাজের অনুমতি নেই।"
            state.error != null -> state.error
            state.success != null -> state.success
            else -> "Own Business-এর procurement records আলাদা scope-এ পরিচালিত হচ্ছে।"
        }
        status.setTextColor(if (state.error != null || state.permissionDenied) DANGER else MUTED)
        metrics.removeAllViews()
        vendors.removeAllViews()
        details.removeAllViews()
        val overview = state.overview
        if (overview != null) {
            metric("Active vendors", overview.activeVendorCount.toString())
            metric("Pending requisitions", overview.pendingRequisitionCount.toString())
            metric("Open purchase orders", overview.openPurchaseOrderCount.toString())
            metric("Pending inspections", overview.pendingInspectionCount.toString())
            sectionRows(metrics, "Recent requisitions", overview.recentRequisitions, "বিস্তারিত") { actions.openRequisition(it) }
            sectionRows(metrics, "Recent RFQs", overview.recentRfqs, "Quotation comparison") { actions.openRfq(it) }
            sectionRows(metrics, "Recent purchase orders", overview.recentPurchaseOrders, "Receive goods") { actions.openPurchaseOrder(it) }
            sectionRows(metrics, "Recent goods receipts", overview.recentReceipts, "Inspection") { actions.openGoodsReceipt(it) }
            sectionRows(metrics, "Recent supplier invoices", overview.recentInvoices, "Review invoice") { actions.openInvoice(it) }
            if (state.payablesLoading) {
                metrics.addView(label("Supplier payable ledger লোড হচ্ছে…", 12f, MUTED), spaced())
            } else if (state.payablesPermissionDenied) {
                metrics.addView(label("Supplier payable ledger দেখতে Finance permission প্রয়োজন।", 12f, MUTED), spaced())
            } else {
                sectionStaticRows(metrics, "Approved supplier payables", state.supplierPayables.map {
                    "${it.invoiceNumber} • ${it.vendorName} • ${it.status} • Outstanding ৳ ${it.outstandingAmount.toPlainString()} • Overdue ${it.overdueDays} days"
                })
            }
        } else if (!state.loading) {
            metrics.addView(label("কোনো procurement overview পাওয়া যায়নি।", 13f, MUTED))
        }
        if (state.vendors.isEmpty()) {
            vendors.addView(label("এখনো কোনো vendor যোগ করা হয়নি।", 13f, MUTED))
        } else {
            state.vendors.forEach { vendor ->
                val card = card()
                card.addView(label(vendor.legalName, 15f, INK, true))
                card.addView(label(vendor.vendorCode + "  •  " + vendor.status, 11f, MUTED))
                if (vendor.contactName.isNotBlank()) card.addView(label(vendor.contactName, 12f, MUTED))
                if (vendor.phone.isNotBlank()) card.addView(label(vendor.phone, 12f, MUTED))
                card.addView(label(
                    "Terms: ${vendor.paymentTermsDays} days  •  Lead time: ${vendor.leadTimeDays} days  •  MOQ: ৳ ${vendor.minimumOrderValue.toPlainString()}",
                    11f, MUTED
                ))
                vendors.addView(card, spaced())
            }
        }
    }

        state.requisitionDetail?.let { requisition ->
            val panel = card()
            panel.addView(label("Requisition ${requisition.requisitionNumber} • ${requisition.status}", 15f, INK, true))
            panel.addView(label(requisition.reason, 12f, MUTED))
            requisition.items.forEach { line ->
                panel.addView(label(
                    "${line.productTitle} • Requested ${line.requestedQuantity}" +
                        (line.approvedQuantity?.let { " • Approved $it" } ?: ""),
                    12f, MUTED
                ))
            }
            if (requisition.status == "submitted") {
                panel.addView(button("Requisition অনুমোদন") {
                    actions.reviewRequisition(
                        requisition.id, true,
                        requisition.items.map { OwnProcurementLineInput(it.productId, it.requestedQuantity) },
                        "Approved from Own Procurement Control Center"
                    )
                }, spaced())
                panel.addView(button("Requisition প্রত্যাখ্যান") {
                    actions.reviewRequisition(requisition.id, false, emptyList(), "Rejected from Own Procurement Control Center")
                }, spaced())
            }
            if (requisition.status == "approved") {
                panel.addView(button("RFQ তৈরি করুন") { showRfqDialog(requisition) }, spaced())
            }
            details.addView(panel, spaced())
        }
        state.quotations.forEach { quotation ->
            val panel = card()
            panel.addView(label("${quotation.vendorName} • ${quotation.quotationNumber}", 14f, INK, true))
            panel.addView(label(
                "Total ৳ ${quotation.totalAmount.toPlainString()} • Delivery ${quotation.deliveryDays} days • ${quotation.status}",
                12f, MUTED
            ))
            if (quotation.status == "submitted") {
                panel.addView(button("এই quotation থেকে PO ইস্যু করুন") {
                    actions.awardQuotation(quotation.id, "Awarded from quotation comparison")
                }, spaced())
            }
            details.addView(panel, spaced())
        }
        state.rfqDetail?.let { rfq ->
            val panel = card()
            panel.addView(label("RFQ ${rfq.rfqNumber} • ${rfq.status}", 15f, INK, true))
            panel.addView(label("Invited vendors", 13f, INK, true))
            rfq.vendors.forEach { vendor ->
                panel.addView(label("${vendor.legalName} • ${vendor.responseStatus}", 12f, MUTED))
            }
            panel.addView(label("Approved requisition lines", 13f, INK, true))
            rfq.items.forEach { line ->
                panel.addView(label("${line.productTitle} • Approved ${line.approvedQuantity}", 12f, MUTED))
            }
            if (rfq.status == "open") {
                panel.addView(button("Vendor quotation record করুন") { showQuotationDialog(rfq) }, spaced())
            }
            details.addView(panel, spaced())
        }
        state.purchaseOrderDetail?.let { po ->
            val panel = card()
            panel.addView(label("Purchase Order ${po.purchaseOrderNumber} • ${po.status}", 15f, INK, true))
            panel.addView(label("Vendor: ${po.vendorName} • Subtotal ৳ ${po.subtotal.toPlainString()}", 12f, MUTED))
            po.items.forEach { line ->
                panel.addView(label(
                    "${line.productTitle} • Ordered ${line.orderedQuantity} • Received ${line.receivedQuantity} • Outstanding ${line.outstandingQuantity}",
                    12f, MUTED
                ))
            }
            if (po.items.any { it.outstandingQuantity > 0 }) {
                panel.addView(button("Goods receive / GRN তৈরি করুন") { showReceiveDialog(po) }, spaced())
            }
            panel.addView(button("Supplier invoice register করুন") { showInvoiceRegisterDialog(po) }, spaced())
            details.addView(panel, spaced())
        }
        state.goodsReceiptDetail?.let { grn ->
            val panel = card()
            panel.addView(label("GRN ${grn.grnNumber} • ${grn.status}", 15f, INK, true))
            grn.items.forEach { line ->
                panel.addView(label(
                    "${line.productTitle} • Received ${line.receivedQuantity} • Accepted ${line.acceptedQuantity} • Rejected ${line.rejectedQuantity} • ${line.inspectionStatus}",
                    12f, MUTED
                ))
            }
            if (grn.status == "inspection_pending") {
                panel.addView(button("Inspection সম্পন্ন করুন") { showInspectionDialog(grn) }, spaced())
            }
            details.addView(panel, spaced())
        }
        state.supplierInvoiceDetail?.let { invoice ->
            val panel = card()
            panel.addView(label("Invoice ${invoice.invoiceNumber} • ${invoice.status}", 15f, INK, true))
            panel.addView(label("Vendor: ${invoice.vendorName} • Total ৳ ${invoice.totalAmount.toPlainString()}", 12f, MUTED))
            invoice.items.forEach { line ->
                panel.addView(label(
                    "${line.productTitle} • Qty ${line.quantity} • ৳ ${line.unitCost.toPlainString()}",
                    12f, MUTED
                ))
            }
            if (invoice.status in setOf("matched", "variance", "disputed")) {
                panel.addView(button("Invoice approve / dispute") { showInvoiceReviewDialog(invoice) }, spaced())
            }
            details.addView(panel, spaced())
        }

    private fun showRfqDialog(requisition: OwnPurchaseRequisitionDetail) {
        if (stateVendors.isEmpty()) {
            status.text = "RFQ তৈরির আগে Active vendor যোগ করুন।"
            return
        }
        val selected = BooleanArray(stateVendors.size)
        val names = stateVendors.map { "${it.legalName} (${it.vendorCode})" }.toTypedArray()
        val note = input("RFQ notes (optional)")
        AlertDialog.Builder(context).setTitle("Vendor নির্বাচন করে RFQ তৈরি")
            .setMultiChoiceItems(names, selected) { _, which, checked -> selected[which] = checked }
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("RFQ তৈরি") { _, _ ->
                val ids = stateVendors.filterIndexed { index, _ -> selected[index] }.map { it.id }
                actions.createRfq(OwnProcurementRfqDraft(requisition.id, ids))
            }.show()
    }

    private fun showReceiveDialog(po: OwnPurchaseOrderDetail) {
        val fields = po.items.filter { it.outstandingQuantity > 0 }.map { line ->
            line to input("${line.productTitle} • received qty", InputType.TYPE_CLASS_NUMBER)
                .apply { setText(line.outstandingQuantity.toString()) }
        }
        val reference = input("Supplier delivery reference")
        val note = input("Receiving note")
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            fields.forEach { (line, field) ->
                addView(label("${line.productTitle} • outstanding ${line.outstandingQuantity}", 12f, MUTED))
                addView(field, spaced())
            }
            addView(reference, spaced())
            addView(note, spaced())
        }
        AlertDialog.Builder(context).setTitle("Goods Receipt Note")
            .setView(form).setNegativeButton("বাতিল", null)
            .setPositiveButton("Receipt সংরক্ষণ") { _, _ ->
                val lines = fields.mapNotNull { (line, field) ->
                    val qty = field.text.toString().toIntOrNull() ?: 0
                    if (qty > 0) OwnProcurementReceiptLineInput(line.id, qty) else null
                }
                actions.receivePurchaseOrder(po.id, lines, reference.text.toString(), note.text.toString())
            }.show()
    }

    private fun showQuotationDialog(rfq: OwnPurchaseRfqDetail) {
        if (rfq.vendors.isEmpty() || rfq.items.isEmpty()) return
        var selectedVendor = 0
        val vendorPicker = TextView(context).apply {
            text = rfq.vendors.first().legalName
            textSize = 14f
            setTextColor(INK)
            setPadding(0, dp(10), 0, dp(10))
            setOnClickListener {
                AlertDialog.Builder(context).setTitle("Invited vendor নির্বাচন")
                    .setSingleChoiceItems(rfq.vendors.map { it.legalName }.toTypedArray(), selectedVendor) { dialog, which ->
                        selectedVendor = which
                        text = rfq.vendors[which].legalName
                        dialog.dismiss()
                    }.setNegativeButton("বন্ধ", null).show()
            }
        }
        val quotationNo = input("Quotation number")
        val deliveryDays = input("Delivery days", InputType.TYPE_CLASS_NUMBER).apply { setText("0") }
        val paymentTerms = input("Payment terms")
        val freight = input("Freight cost", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val other = input("Other charges", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val lineFields = rfq.items.map { line ->
            val quantity = input("${line.productTitle} • offered qty (max ${line.approvedQuantity})", InputType.TYPE_CLASS_NUMBER)
                .apply { setText(line.approvedQuantity.toString()) }
            val cost = input("${line.productTitle} • unit cost", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
            Triple(line, quantity, cost)
        }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(vendorPicker)
            addView(quotationNo, spaced())
            addView(deliveryDays, spaced())
            addView(paymentTerms, spaced())
            addView(freight, spaced())
            addView(other, spaced())
            lineFields.forEach { (line, quantity, cost) ->
                addView(label(line.productTitle, 12f, INK, true))
                addView(quantity, spaced())
                addView(cost, spaced())
            }
        }
        AlertDialog.Builder(context).setTitle("Record vendor quotation")
            .setView(form).setNegativeButton("বাতিল", null)
            .setPositiveButton("Quotation সংরক্ষণ") { _, _ ->
                val lines = lineFields.mapNotNull { (line, quantity, cost) ->
                    val qty = quantity.text.toString().toIntOrNull() ?: 0
                    val unitCost = cost.text.toString().toBigDecimalOrNull()
                    if (qty > 0 && unitCost != null) OwnVendorQuotationLineInput(line.requisitionItemId, qty, unitCost) else null
                }
                actions.recordQuotation(OwnVendorQuotationInput(
                    rfqId = rfq.id,
                    vendorId = rfq.vendors[selectedVendor].id,
                    quotationNumber = quotationNo.text.toString(),
                    lines = lines,
                    deliveryDays = deliveryDays.text.toString().toIntOrNull() ?: -1,
                    paymentTerms = paymentTerms.text.toString(),
                    freightCost = freight.text.toString().toBigDecimalOrNull() ?: BigDecimal("-1"),
                    otherCost = other.text.toString().toBigDecimalOrNull() ?: BigDecimal("-1")
                ))
            }.show()
    }

    private fun showInvoiceRegisterDialog(po: OwnPurchaseOrderDetail) {
        val number = input("Supplier invoice number")
        val invoiceDate = input("Invoice date (YYYY-MM-DD)")
        val dueDate = input("Due date (YYYY-MM-DD, optional)")
        val freight = input("Freight cost", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val tax = input("Tax amount", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val quantities = po.items.map { line ->
            line to input("${line.productTitle} • invoice qty", InputType.TYPE_CLASS_NUMBER)
                .apply { setText(line.receivedQuantity.toString()) }
        }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(number, spaced())
            addView(invoiceDate, spaced())
            addView(dueDate, spaced())
            addView(freight, spaced())
            addView(tax, spaced())
            quantities.forEach { (line, field) ->
                addView(label("${line.productTitle} • PO unit cost ৳ ${line.unitCost.toPlainString()}", 12f, MUTED))
                addView(field, spaced())
            }
        }
        AlertDialog.Builder(context).setTitle("Supplier Invoice")
            .setView(form).setNegativeButton("বাতিল", null)
            .setPositiveButton("Three-way match সংরক্ষণ") { _, _ ->
                val lines = quantities.mapNotNull { (line, field) ->
                    val qty = field.text.toString().toIntOrNull() ?: 0
                    if (qty > 0) OwnSupplierInvoiceLineInput(
                        line.id, line.productId, qty, line.unitCost
                    ) else null
                }
                actions.registerInvoice(OwnSupplierInvoiceInput(
                    vendorId = po.vendorId,
                    purchaseOrderId = po.id,
                    invoiceNumber = number.text.toString(),
                    invoiceDate = invoiceDate.text.toString(),
                    dueDate = dueDate.text.toString().ifBlank { null },
                    freightCost = freight.text.toString().toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    taxAmount = tax.text.toString().toBigDecimalOrNull() ?: BigDecimal.ZERO,
                    lines = lines
                ))
            }.show()
    }

    private fun showInspectionDialog(grn: OwnGoodsReceiptDetail) {
        val fields = grn.items.filter { it.inspectionStatus == "pending" }.map { line ->
            line to input("${line.productTitle} • accepted qty", InputType.TYPE_CLASS_NUMBER)
                .apply { setText(line.receivedQuantity.toString()) }
        }
        val note = input("Inspection note")
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            fields.forEach { (line, field) ->
                addView(label("${line.productTitle} • received ${line.receivedQuantity}", 12f, MUTED))
                addView(field, spaced())
            }
            addView(note, spaced())
        }
        AlertDialog.Builder(context).setTitle("Quality inspection")
            .setView(form).setNegativeButton("বাতিল", null)
            .setPositiveButton("Inspection complete") { _, _ ->
                val lines = fields.map { (line, field) ->
                    val accepted = field.text.toString().toIntOrNull() ?: 0
                    OwnProcurementInspectionLineInput(
                        line.id, accepted, (line.receivedQuantity - accepted).coerceAtLeast(0),
                        note.text.toString()
                    )
                }
                actions.inspectReceipt(grn.id, lines, note.text.toString())
            }.show()
    }

    private fun showInvoiceReviewDialog(invoice: OwnSupplierInvoiceDetail) {
        val reason = input("Approval / dispute reason")
        AlertDialog.Builder(context).setTitle("Invoice ${invoice.invoiceNumber}")
            .setMessage("Current match status: ${invoice.status}. Variance approval requires a reason.")
            .setView(reason)
            .setNegativeButton("Dispute") { _, _ ->
                actions.reviewInvoice(invoice.id, false, reason.text.toString())
            }
            .setPositiveButton("Approve") { _, _ ->
                actions.reviewInvoice(invoice.id, true, reason.text.toString())
            }.show()
    }

    private fun showVendorDialog() {
        val legal = input("Legal vendor name")
        val display = input("Display name (optional)")
        val contact = input("Contact person")
        val phone = input("Phone")
        val email = input("Email", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS)
        val address = input("Address")
        val terms = input("Payment terms (days)", InputType.TYPE_CLASS_NUMBER).apply { setText("0") }
        val lead = input("Lead time (days)", InputType.TYPE_CLASS_NUMBER).apply { setText("0") }
        val minimum = input("Minimum order value", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL).apply { setText("0") }
        val note = input("Notes (optional)")
        val form = form(listOf(legal, display, contact, phone, email, address, terms, lead, minimum, note))
        AlertDialog.Builder(context).setTitle("নতুন Own Business Vendor")
            .setView(form).setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ") { _, _ ->
                actions.saveVendor(OwnProcurementVendorDraft(
                    legalName = legal.text.toString(),
                    displayName = display.text.toString(),
                    contactName = contact.text.toString(),
                    phone = phone.text.toString(),
                    email = email.text.toString(),
                    address = address.text.toString(),
                    paymentTermsDays = terms.text.toString().toIntOrNull() ?: -1,
                    leadTimeDays = lead.text.toString().toIntOrNull() ?: -1,
                    minimumOrderValue = minimum.text.toString().toBigDecimalOrNull() ?: BigDecimal("-1"),
                    notes = note.text.toString()
                ))
            }.show()
    }

    private fun showRequisitionDialog() {
        if (products.isEmpty()) {
            status.text = "Requisition তৈরির আগে Own Business-এ পণ্য যোগ করুন।"
            return
        }
        val names = products.map { it.title }.toTypedArray()
        var selected = 0
        val quantity = input("Requested quantity", InputType.TYPE_CLASS_NUMBER).apply { setText("1") }
        val reason = input("Purchase reason")
        val priority = input("Priority: low / normal / high / urgent").apply { setText("normal") }
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
            addView(TextView(context).apply { text = "Own Business product"; textSize = 13f; setTextColor(MUTED) })
            addView(TextView(context).apply {
                text = names[0]
                textSize = 15f
                setTextColor(INK)
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener {
                    AlertDialog.Builder(context).setTitle("পণ্য নির্বাচন")
                        .setSingleChoiceItems(names, selected) { dialog, which ->
                            selected = which
                            text = names[which]
                            dialog.dismiss()
                        }.setNegativeButton("বন্ধ", null).show()
                }
            })
            addView(quantity, spaced())
            addView(reason, spaced())
            addView(priority, spaced())
        }
        AlertDialog.Builder(context).setTitle("Purchase Requisition")
            .setView(form).setNegativeButton("বাতিল", null)
            .setPositiveButton("জমা দিন") { _, _ ->
                val count = quantity.text.toString().toIntOrNull() ?: 0
                actions.createRequisition(OwnProcurementRequisitionInput(
                    lines = listOf(OwnProcurementLineInput(products[selected].id, count)),
                    reason = reason.text.toString(),
                    priority = priority.text.toString().trim().lowercase()
                ))
            }.show()
    }

    private fun sectionRows(
        parent: LinearLayout,
        title: String,
        rows: List<OwnProcurementSummaryRow>,
        actionLabel: String,
        onOpen: (String) -> Unit
    ) {
        parent.addView(label(title, 14f, INK, true), spaced())
        if (rows.isEmpty()) {
            parent.addView(label("কোনো রেকর্ড নেই।", 12f, MUTED))
            return
        }
        rows.forEach { row ->
            val item = card()
            item.addView(label(
                "${row.reference} • ${row.status.uppercase()}",
                13f, INK, true
            ))
            if (row.description.isNotBlank()) item.addView(label(row.description, 11f, MUTED))
            if (row.amount > BigDecimal.ZERO) item.addView(label("৳ ${row.amount.toPlainString()}", 12f, MUTED))
            item.addView(button(actionLabel) { onOpen(row.id) })
            parent.addView(item, spaced())
        }
    }

    private fun sectionStaticRows(parent: LinearLayout, title: String, rows: List<String>) {
        parent.addView(label(title, 14f, INK, true), spaced())
        if (rows.isEmpty()) {
            parent.addView(label("কোনো approved payable নেই।", 12f, MUTED))
        } else {
            rows.forEach { parent.addView(label(it, 12f, MUTED), spaced()) }
        }
    }

    private fun metric(title: String, value: String) {
        val item = card()
        item.orientation = LinearLayout.HORIZONTAL
        item.gravity = android.view.Gravity.CENTER_VERTICAL
        item.addView(label(title, 13f, MUTED), LinearLayout.LayoutParams(0, -2, 1f))
        item.addView(label(value, 19f, INK, true))
        metrics.addView(item, spaced())
    }

    private fun card() = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(16).toFloat()
            setStroke(dp(1), AdminDesignTokens.light.border)
        }
        setPadding(dp(14), dp(12), dp(14), dp(12))
    }

    private fun form(fields: List<EditText>) = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(8), dp(20), dp(4))
        fields.forEach { addView(it, spaced()) }
    }

    private fun input(hintText: String, type: Int = InputType.TYPE_CLASS_TEXT) =
        EditText(context).apply { hint = hintText; inputType = type; textSize = 14f; setSingleLine(true) }

    private fun button(value: String, click: () -> Unit) = Button(context).apply {
        text = value
        isAllCaps = false
        minHeight = dp(AdminDesignTokens.Layout.touchTargetMinDp)
        setOnClickListener { click() }
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(4), 0, dp(4))
        }

    private fun spaced() = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(7) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private companion object {
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val DANGER = AdminDesignTokens.Status.error
    }
}
