package com.mmbazaar.admin.feature.resellerbusiness.orders.presentation

import com.mmbazaar.admin.core.design.AdminDesignTokens

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.TextView
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrder
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrdersState
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerCustomerCollection
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerCustomerCollectionEvidence
import com.mmbazaar.admin.feature.resellerbusiness.orders.domain.ResellerOrderFulfillmentEvidence
import java.text.NumberFormat
import java.util.Locale

class ResellerOrdersView(context: Context, private val actions: Actions) : ScrollView(context) {
    interface Actions {
        fun reload()
        fun search(query: String)
        fun next()
        fun previous()
        fun recordCollection(orderId: String, amount: String, method: String, reference: String, note: String)
        fun reviewCollection(collectionEventId: String, decision: String, evidenceNote: String)
        fun loadCollectionEvidence(
            collectionEventId: String,
            onComplete: (Result<List<ResellerCustomerCollectionEvidence>>) -> Unit
        )
        fun pickCollectionEvidenceFile(order: ResellerOrder, collection: ResellerCustomerCollection)
        fun uploadCollectionEvidence(
            order: ResellerOrder,
            collection: ResellerCustomerCollection,
            fileName: String,
            mimeType: String,
            bytes: ByteArray,
            evidenceType: String,
            note: String,
            onComplete: (Result<Unit>) -> Unit
        )
        fun openCollectionEvidence(objectPath: String)
        fun loadFulfillmentEvidence(
            order: ResellerOrder,
            onComplete: (Result<List<ResellerOrderFulfillmentEvidence>>) -> Unit
        )
        fun pickFulfillmentEvidenceFile(order: ResellerOrder)
        fun uploadFulfillmentEvidence(
            order: ResellerOrder, fileName: String, mimeType: String, bytes: ByteArray,
            evidenceType: String, note: String, onComplete: (Result<Unit>) -> Unit
        )
        fun openFulfillmentEvidence(objectPath: String)
        fun exportAll(onComplete: (Result<List<ResellerOrder>>) -> Unit)
    }

    private val body = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(12), dp(16), dp(24))
    }
    private val search = EditText(context).apply {
        hint = "অর্ডার ID, রিসেলার বা কাস্টমার ফোন"
        setSingleLine(true)
    }
    private val status = TextView(context).apply {
        textSize = 13f
        setTextColor(AdminDesignTokens.light.textSecondary)
    }
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private var renderedOrders = emptyList<ResellerOrder>()
    private val previous = Button(context).apply {
        text = "আগের পৃষ্ঠা"; isAllCaps = false
        setOnClickListener { actions.previous() }
    }
    private val next = Button(context).apply {
        text = "পরের পৃষ্ঠা"; isAllCaps = false
        setOnClickListener { actions.next() }
    }
    private val money = NumberFormat.getNumberInstance(Locale("en", "BD")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }

    init {
        isFillViewport = true
        addView(body)
        body.addView(TextView(context).apply {
            text = "রিসেলার অর্ডার"
            textSize = 21f
            setTextColor(AdminDesignTokens.light.textPrimary)
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        })
        body.addView(TextView(context).apply {
            text = "শুধু Reseller Business-এর আলাদা intake queue। জমা পড়া মানেই অনুমোদিত, পরিশোধিত বা ডেলিভারি সম্পন্ন নয়।"
            textSize = 13f
            setTextColor(AdminDesignTokens.light.textSecondary)
            setPadding(0, dp(5), 0, dp(8))
        })
        body.addView(search)
        body.addView(Button(context).apply {
            text = "খুঁজুন"; isAllCaps = false
            setOnClickListener { actions.search(search.text.toString()) }
        })
        body.addView(Button(context).apply {
            text = "রিফ্রেশ"; isAllCaps = false
            setOnClickListener { actions.reload() }
        })
        body.addView(Button(context).apply {
            text = "সব ফিল্টারকৃত অর্ডার CSV শেয়ার"; isAllCaps = false
            setOnClickListener {
                status.text = "সম্পূর্ণ রিপোর্ট প্রস্তুত হচ্ছে…"
                actions.exportAll { result ->
                    result.onSuccess { orders -> shareCsv(orders) }
                    result.onFailure { failure ->
                        status.text = failure.message ?: "সম্পূর্ণ রিপোর্ট তৈরি হয়নি।"
                    }
                }
            }
        })
        body.addView(status)
        body.addView(list)
        body.addView(LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            addView(previous, LinearLayout.LayoutParams(0, -2, 1f))
            addView(next, LinearLayout.LayoutParams(0, -2, 1f))
        })
    }

    fun render(state: ResellerOrdersState) {
        status.text = when {
            state.loading -> "অর্ডার লোড হচ্ছে…"
            state.error != null -> state.error
            state.saving -> "কালেকশন সংরক্ষণ হচ্ছে…"
            state.message != null -> state.message
            else -> "মোট ${state.totalCount}টি · ${if (state.orders.isEmpty()) 0 else state.offset + 1}–${state.offset + state.orders.size}"
        }
        renderedOrders = state.orders
        previous.isEnabled = !state.loading && state.hasPrevious
        next.isEnabled = !state.loading && state.hasNext
        list.removeAllViews()
        if (state.orders.isEmpty() && !state.loading && state.error == null) {
            list.addView(TextView(context).apply {
                text = "এখনও কোনো রিসেলার অর্ডার জমা পড়েনি।"
                setPadding(0, dp(16), 0, dp(16))
                setTextColor(Color.DKGRAY)
            })
        }
        state.orders.forEach { order ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(10), dp(12), dp(10))
                setBackgroundColor(Color.WHITE)
                setOnClickListener { showDetails(order) }
            }
            card.addView(TextView(context).apply {
                text = "${order.customerName} · ${order.customerPhone}\n" +
                    "রিসেলার: ${order.resellerName} · ${order.resellerPhone}\n" +
                    "পণ্য মূল্য: ৳${money.format(order.productSubtotal)} · রেকর্ডেড: ৳${money.format(order.customerCollectedTotal)} · Reconciled: ৳${money.format(order.customerReconciledTotal)}\n" +
                    "Channel: ${order.submittedVia} · Status: ${order.status.uppercase(Locale.ROOT)}\n" +
                    order.submittedAt
                textSize = 14f
                setTextColor(AdminDesignTokens.light.textPrimary)
            })
            list.addView(card, LayoutParams(-1, LayoutParams.WRAP_CONTENT).apply {
                bottomMargin = dp(8)
            })
        }
    }

    private fun shareCsv(current: List<ResellerOrder>) {
        if (current.isEmpty()) {
            status.text = "এক্সপোর্ট করার মতো রিসেলার অর্ডার নেই।"
            return
        }
        fun csv(value: Any?): String = encodeResellerCsvCell(value)
        val rows = buildList {
            add(listOf(
                "Order ID", "Reseller", "Reseller Phone", "Channel", "Status",
                "Customer", "Customer Phone", "Delivery Address", "Product Subtotal",
                "Customer Collected", "Customer Reconciled", "Base Price Snapshot Subtotal",
                "Customer Price Snapshot Subtotal", "Reseller Gross Spread Snapshot (Not Payout)",
                "Snapshot Reconciliation Delta", "Collection Audit", "Delivery Scope", "Submitted At", "Products"
            ).joinToString(",") { csv(it) })
            current.forEach { order ->
                val products = order.items.joinToString(" | ") {
                    "${it.productTitle} x${it.quantity} @ ${it.customerPriceSnapshot}"
                }
                val collectionAudit = order.collections.joinToString(" | ") { collection ->
                    listOfNotNull(
                        "৳${money.format(collection.amount)} ${collection.paymentMethod}",
                        collection.reference.takeIf(String::isNotBlank)?.let { "Ref: $it" },
                        collection.verificationStatus,
                        collection.reviewedAt.takeIf(String::isNotBlank)?.let { "Reviewed: $it" },
                        collection.reviewedBy.takeIf(String::isNotBlank)?.let { "Reviewer: $it" },
                        collection.verificationNote.takeIf(String::isNotBlank)?.let { "Evidence: $it" },
                        collection.note.takeIf(String::isNotBlank)?.let { "Note: $it" }
                    ).joinToString(" · ")
                }
                add(listOf(
                    order.id, order.resellerName, order.resellerPhone, order.submittedVia,
                    order.status, order.customerName, order.customerPhone, order.deliveryAddress,
                    order.productSubtotal, order.customerCollectedTotal, order.customerReconciledTotal,
                    order.baseProductSubtotalSnapshot, order.customerPriceSubtotalSnapshot,
                    order.resellerGrossSpreadSnapshot, order.snapshotReconciliationDelta,
                    collectionAudit, order.deliveryChargeScopeSnapshot, order.submittedAt, products
                ).joinToString(",") { csv(it) })
            }
        }
        val payload = "\uFEFF" + rows.joinToString("\n")
        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "MM BAZAAR Reseller Orders (${current.size})")
            putExtra(Intent.EXTRA_TEXT, payload)
        }, "সম্পূর্ণ রিসেলার অর্ডার রিপোর্ট শেয়ার করুন"))
        status.text = "সম্পূর্ণ রিপোর্ট শেয়ার করার জন্য প্রস্তুত: ${current.size}টি অর্ডার"
    }

    private fun showDetails(order: ResellerOrder) {
        val details = buildString {
            append("Order ID: ").append(order.id)
            append("\nStatus: ").append(order.status.uppercase(Locale.ROOT))
            append("\nChannel: ").append(order.submittedVia)
            append("\nSubmitted: ").append(order.submittedAt)
            append("\n\nReseller: ").append(order.resellerName)
            append("\nReseller phone: ").append(order.resellerPhone)
            append("\n\nCustomer: ").append(order.customerName)
            append("\nPhone: ").append(order.customerPhone)
            append("\nAddress: ").append(order.deliveryAddress)
            if (order.customerNote.isNotBlank()) append("\nNote: ").append(order.customerNote)
            append("\n\nProduct subtotal: ৳").append(money.format(order.productSubtotal))
            append("\nCustomer collection recorded: ৳").append(money.format(order.customerCollectedTotal))
            append("\nCustomer collection reconciled: ৳").append(money.format(order.customerReconciledTotal))
            append("\nBase price snapshot subtotal: ৳").append(money.format(order.baseProductSubtotalSnapshot))
            append("\nCustomer price snapshot subtotal: ৳").append(money.format(order.customerPriceSubtotalSnapshot))
            append("\nReseller gross spread snapshot: ৳").append(money.format(order.resellerGrossSpreadSnapshot))
            append("\nSnapshot reconciliation delta: ৳").append(money.format(order.snapshotReconciliationDelta))
            append("\n(Spread is a commercial snapshot, not approved payout or net profit.)")
            order.collections.forEach { collection ->
                append("\n  ").append(collection.receivedAt)
                append(" · ৳").append(money.format(collection.amount))
                append(" · ").append(collection.paymentMethod)
                if (collection.reference.isNotBlank()) append(" · Ref: ").append(collection.reference)
                append(" · ").append(collection.verificationStatus.uppercase(Locale.ROOT))
                if (collection.reviewedAt.isNotBlank()) append(" · Reviewed: ").append(collection.reviewedAt)
                if (collection.reviewedBy.isNotBlank()) append(" · Reviewer: ").append(collection.reviewedBy)
                if (collection.verificationNote.isNotBlank()) append("\n    Verification: ").append(collection.verificationNote)
                if (collection.note.isNotBlank()) append("\n    ").append(collection.note)
            }
            append("\nDelivery policy snapshot: ").append(order.deliveryChargeScopeSnapshot)
            append("\n\nProducts:")
            order.items.forEach { item ->
                append("\n• ").append(item.productTitle)
                append("\n  Qty ").append(item.quantity)
                append(" × ৳").append(money.format(item.customerPriceSnapshot))
                append(" = ৳").append(money.format(item.productSubtotalSnapshot))
                append("\n  Delivery snapshot: ৳").append(money.format(item.deliveryChargeSnapshot))
                append("\n  Base snapshot: ৳").append(money.format(item.sourceBasePriceSnapshot))
                append(" · Customer snapshot: ৳").append(money.format(item.customerPriceSnapshot))
                append("\n  Gross spread snapshot: ৳").append(
                    money.format(item.customerPriceSnapshot.subtract(item.sourceBasePriceSnapshot)
                        .multiply(java.math.BigDecimal.valueOf(item.quantity.toLong())))
                )
                append(" · Reseller markup: ").append(item.resellerMarkupPercentSnapshot.toPlainString()).append("%")
                append("\n  Source: ").append(item.sourceSector).append(" / ").append(item.sourceProductId)
            }
            append("\n\nGross spread কেবল order snapshot থেকে হিসাব করা commercial difference; এটি payout entitlement বা net profit নয়। এই queue-তে order status পরিবর্তন, payment বা payout posting নেই।")
        }
        val detailPanel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            addView(TextView(context).apply {
                text = details
                textSize = 12f
                setTextColor(AdminDesignTokens.light.textPrimary)
            })
            addView(Button(context).apply {\n                text = "Shipment / Delivery evidence"\n                isAllCaps = false\n                setOnClickListener { showFulfillmentEvidenceDialog(order) }\n            })\n            if (order.collections.isNotEmpty()) {
                addView(TextView(context).apply {
                    text = "Customer collection proof"
                    textSize = 15f
                    setTypeface(typeface, android.graphics.Typeface.BOLD)
                    setPadding(0, dp(10), 0, dp(4))
                })
                order.collections.forEach { collection ->
                    addView(Button(context).apply {
                        text = "৳${money.format(collection.amount)} · ${collection.verificationStatus} · Evidence"
                        isAllCaps = false
                        setOnClickListener { showCollectionEvidenceDialog(order, collection) }
                    })
                }
            }
        }
        AlertDialog.Builder(context)
            .setTitle("রিসেলার অর্ডারের বিবরণ")
            .setView(ScrollView(context).apply { addView(detailPanel) })
            .setNeutralButton("কালেকশন যাচাই") { _, _ -> showCollectionReviewDialog(order) }
            .setNegativeButton("কালেকশন রেকর্ড") { _, _ -> showCollectionDialog(order) }
            .setPositiveButton("বন্ধ", null)
            .show()
    }


    private fun showFulfillmentEvidenceDialog(order: ResellerOrder) {
        actions.loadFulfillmentEvidence(order) { result ->
            result.onSuccess { evidence -> renderFulfillmentEvidenceDialog(order, evidence) }
                .onFailure { failure ->
                    AlertDialog.Builder(context).setTitle("Reseller fulfilment evidence")
                        .setMessage(failure.message ?: "Evidence list লোড করা যায়নি।")
                        .setNegativeButton("বন্ধ", null)
                        .setPositiveButton("ফাইল যোগ করুন") { _, _ -> actions.pickFulfillmentEvidenceFile(order) }
                        .show()
                }
        }
    }

    private fun renderFulfillmentEvidenceDialog(
        order: ResellerOrder, evidence: List<ResellerOrderFulfillmentEvidence>
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            addView(TextView(context).apply {
                text = "Order: ${order.id}\\nEvidence is immutable proof only. Upload does not change order status, delivery completion, stock or reseller payable."
                textSize = 12f
                setTextColor(AdminDesignTokens.light.textSecondary)
            })
        }
        if (evidence.isEmpty()) panel.addView(TextView(context).apply {
            text = "এই অর্ডারের কোনো fulfilment evidence নেই।"
            setTextColor(AdminDesignTokens.light.textSecondary)
        })
        evidence.forEach { item ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE); cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(TextView(context).apply {
                text = "${item.fileName} · ${item.evidenceType}"
                textSize = 13f; setTextColor(AdminDesignTokens.light.textPrimary)
            })
            card.addView(TextView(context).apply {
                text = "${item.mimeType} · ${item.byteSize} bytes\\nSHA-256: ${item.sha256}\\nVerified: ${item.verifiedAt}" +
                    item.note.takeIf(String::isNotBlank)?.let { "\\n$it" }.orEmpty()
                textSize = 10f; setTextColor(AdminDesignTokens.light.textSecondary)
            })
            card.addView(Button(context).apply {
                text = "Private evidence খুলুন"; isAllCaps = false
                setOnClickListener { actions.openFulfillmentEvidence(item.storageObjectPath) }
            })
            panel.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
        AlertDialog.Builder(context).setTitle("Reseller shipment / delivery proof")
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton("বন্ধ", null)
            .setPositiveButton("＋ Evidence যোগ করুন") { _, _ -> actions.pickFulfillmentEvidenceFile(order) }
            .show()
    }

    fun showFulfillmentEvidenceUploadDialog(
        order: ResellerOrder, fileName: String, mimeType: String, bytes: ByteArray
    ) {
        val labels = listOf("Packing proof","Dispatch proof","Courier receipt","Delivery proof",
            "Failed delivery proof","Return proof","Other")
        val types = listOf("packing_proof","dispatch_proof","courier_receipt","delivery_proof",
            "failed_delivery_proof","return_proof","other")
        val type = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, labels).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        }
        val note = EditText(context).apply { hint = "Evidence note (optional)"; minLines = 2 }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(18),dp(8),dp(18),dp(8))
            addView(TextView(context).apply {
                text = "$fileName · $mimeType · ${bytes.size} bytes"
                textSize = 12f; setTextColor(AdminDesignTokens.light.textSecondary)
            })
            addView(type); addView(note)
        }
        val dialog = AlertDialog.Builder(context).setTitle("Fulfilment evidence upload")
            .setView(panel).setNegativeButton("বাতিল",null)
            .setPositiveButton("Upload & verify",null).create()
        dialog.setOnShowListener {
            val submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            submit.setOnClickListener {
                val clean = note.text.toString().trim()
                if (clean.length > 2000) { note.error = "সর্বোচ্চ ২,০০০ অক্ষর।"; return@setOnClickListener }
                submit.isEnabled = false
                actions.uploadFulfillmentEvidence(order,fileName,mimeType,bytes,types[type.selectedItemPosition],clean) { result ->
                    result.onSuccess { dialog.dismiss(); showFulfillmentEvidenceDialog(order) }
                        .onFailure { failure ->
                            submit.isEnabled = true
                            status.text = "Fulfilment evidence upload ব্যর্থ: ${failure.message ?: "অজানা সমস্যা"}"
                        }
                }
            }
        }
        dialog.show()
    }

    private fun showCollectionReviewDialog(order: ResellerOrder) {
        val pending = order.collections.filter {
            it.verificationStatus == "pending_verification"
        }
        if (pending.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage("এই অর্ডারে যাচাই করার মতো Pending Verification কালেকশন নেই।")
                .setPositiveButton("বন্ধ", null)
                .show()
            return
        }
        val labels = pending.map {
            "৳${money.format(it.amount)} · ${it.paymentMethod}" +
                if (it.reference.isBlank()) "" else " · ${it.reference}"
        }.toTypedArray()
        AlertDialog.Builder(context)
            .setTitle("যাচাইয়ের জন্য কালেকশন নির্বাচন")
            .setItems(labels) { _, which ->
                val selected = pending[which]
                val note = EditText(context).apply {
                    hint = "যাচাইকৃত প্রমাণের বিবরণ / রেফারেন্স (অন্তত ৩ অক্ষর)"
                    minLines = 2
                }
                AlertDialog.Builder(context)
                    .setTitle("প্রমাণ যাচাইয়ের নোট")
                    .setView(note)
                    .setNegativeButton("বাতিল", null)
                    .setPositiveButton("সিদ্ধান্ত") { _, _ ->
                        val evidence = note.text.toString().trim()
                        if (evidence.length < 3) {
                            status.text = "যাচাইয়ের প্রমাণের নোট লিখতে হবে।"
                        } else {
                            AlertDialog.Builder(context)
                                .setTitle("চূড়ান্ত যাচাই")
                                .setMessage("প্রমাণ পরীক্ষা করা হয়েছে? Reconciled করলে এই সিদ্ধান্ত অপরিবর্তনীয় থাকবে।")
                                .setNegativeButton("বাতিল", null)
                                .setNeutralButton("Rejected") { _, _ ->
                                    actions.reviewCollection(selected.id, "rejected", evidence)
                                }
                                .setPositiveButton("Reconciled") { _, _ ->
                                    actions.reviewCollection(selected.id, "reconciled", evidence)
                                }
                                .show()
                        }
                    }
                    .show()
            }
            .show()
    }


    private fun showCollectionEvidenceDialog(
        order: ResellerOrder,
        collection: ResellerCustomerCollection
    ) {
        actions.loadCollectionEvidence(collection.id) { result ->
            result.onSuccess { evidence ->
                renderCollectionEvidenceDialog(order, collection, evidence)
            }.onFailure { failure ->
                AlertDialog.Builder(context)
                    .setTitle("Customer collection evidence")
                    .setMessage("Evidence list লোড করা যায়নি: ${failure.message ?: "অজানা সমস্যা"}")
                    .setNegativeButton("বন্ধ", null)
                    .setPositiveButton("ফাইল যোগ করুন") { _, _ ->
                        actions.pickCollectionEvidenceFile(order, collection)
                    }
                    .show()
            }
        }
    }

    private fun renderCollectionEvidenceDialog(
        order: ResellerOrder,
        collection: ResellerCustomerCollection,
        evidence: List<ResellerCustomerCollectionEvidence>
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
            addView(TextView(context).apply {
                text = "Collection: ৳${money.format(collection.amount)} · ${collection.paymentMethod}\nOrder: ${order.id}\nProof upload/review does not change collection amount or reconciliation status."
                textSize = 12f
                setTextColor(AdminDesignTokens.light.textSecondary)
            })
        }
        if (evidence.isEmpty()) {
            panel.addView(TextView(context).apply {
                text = "এই collection event-এর কোনো file evidence নেই।"
                textSize = 13f
                setTextColor(AdminDesignTokens.light.textSecondary)
            })
        }
        evidence.forEach { item ->
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(10), dp(8), dp(10), dp(8))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            card.addView(TextView(context).apply {
                text = "${item.fileName} · ${item.evidenceType}"
                textSize = 13f
                setTextColor(AdminDesignTokens.light.textPrimary)
                setTypeface(typeface, android.graphics.Typeface.BOLD)
            })
            card.addView(TextView(context).apply {
                text = "${item.mimeType} · ${item.byteSize} bytes\nSHA-256: ${item.sha256}\nVerified: ${item.verifiedAt}" +
                    item.note.takeIf(String::isNotBlank)?.let { "\n$it" }.orEmpty()
                textSize = 10f
                setTextColor(AdminDesignTokens.light.textSecondary)
            })
            card.addView(Button(context).apply {
                text = "Private proof খুলুন"
                isAllCaps = false
                setOnClickListener { actions.openCollectionEvidence(item.storageObjectPath) }
            })
            panel.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) })
        }
        AlertDialog.Builder(context)
            .setTitle("Reseller customer collection evidence")
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton("বন্ধ", null)
            .setPositiveButton("＋ Payment proof যোগ করুন") { _, _ ->
                actions.pickCollectionEvidenceFile(order, collection)
            }
            .show()
    }

    fun showCollectionEvidenceUploadDialog(
        order: ResellerOrder,
        collection: ResellerCustomerCollection,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ) {
        val types = listOf(
            "Payment receipt", "Bank statement", "Mobile wallet receipt", "Cash receipt", "Other"
        )
        val type = Spinner(context).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_item, types).also {
                it.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        }
        val note = EditText(context).apply {
            hint = "Evidence note (optional)"
            minLines = 2
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
            addView(TextView(context).apply {
                text = "$fileName · $mimeType · ${bytes.size} bytes"
                textSize = 12f
                setTextColor(AdminDesignTokens.light.textSecondary)
            })
            addView(type)
            addView(note)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle("Collection proof upload")
            .setView(panel)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Upload & verify", null)
            .create()
        dialog.setOnShowListener {
            val submit = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            submit.setOnClickListener {
                val cleanNote = note.text.toString().trim()
                if (cleanNote.length > 2000) {
                    note.error = "সর্বোচ্চ ২,০০০ অক্ষর।"
                    return@setOnClickListener
                }
                val evidenceType = when (type.selectedItemPosition) {
                    0 -> "payment_receipt"
                    1 -> "bank_statement"
                    2 -> "mobile_wallet_receipt"
                    3 -> "cash_receipt"
                    else -> "other"
                }
                submit.isEnabled = false
                actions.uploadCollectionEvidence(
                    order, collection, fileName, mimeType, bytes, evidenceType, cleanNote
                ) { result ->
                    result.onSuccess {
                        dialog.dismiss()
                        showCollectionEvidenceDialog(order, collection)
                    }.onFailure { failure ->
                        submit.isEnabled = true
                        status.text = "Collection proof upload ব্যর্থ: ${failure.message ?: "অজানা সমস্যা"}"
                    }
                }
            }
        }
        dialog.show()
    }

    private fun showCollectionDialog(order: ResellerOrder) {
        val form = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), 0)
        }
        val amount = EditText(context).apply {
            hint = "সংগৃহীত টাকা"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val method = EditText(context).apply { hint = "পেমেন্ট পদ্ধতি" }
        val reference = EditText(context).apply { hint = "ট্রানজেকশন / রেফারেন্স (ঐচ্ছিক)" }
        val note = EditText(context).apply {
            hint = "নোট (ঐচ্ছিক)"
            minLines = 2
        }
        form.addView(amount)
        form.addView(method)
        form.addView(reference)
        form.addView(note)
        AlertDialog.Builder(context)
            .setTitle("প্রকৃত কাস্টমার কালেকশন রেকর্ড")
            .setView(form)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("পরবর্তী") { _, _ ->
                val amountValue = amount.text.toString().trim()
                val methodValue = method.text.toString().trim()
                val referenceValue = reference.text.toString().trim()
                val noteValue = note.text.toString().trim()
                AlertDialog.Builder(context)
                    .setTitle("কালেকশন নিশ্চিত করুন")
                    .setMessage(
                        "অর্ডার: ${order.id}\nপরিমাণ: ৳${amountValue}\nপদ্ধতি: ${methodValue}\n" +
                            (if (referenceValue.isBlank()) "" else "রেফারেন্স: ${referenceValue}\n") +
                            "এই টাকা বাস্তবে MM BAZAAR গ্রহণ করেছে এবং তথ্য সঠিক?"
                    )
                    .setNegativeButton("ফিরে যান", null)
                    .setPositiveButton("নিশ্চিত করে রেকর্ড") { _, _ ->
                        actions.recordCollection(
                            order.id, amountValue, methodValue, referenceValue, noteValue
                        )
                    }
                    .show()
            }
            .show()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
}

internal fun encodeResellerCsvCell(value: Any?): String {
    val text = value?.toString().orEmpty()
    val first = text.firstOrNull()
    val firstNonWhitespace = text.firstOrNull { !it.isWhitespace() }
    val isNumericValue = text.trim().toBigDecimalOrNull() != null
    val formulaPrefix = firstNonWhitespace != null &&
        (firstNonWhitespace in setOf('=', '+', '@') ||
            firstNonWhitespace == '-' && !isNumericValue)
    val controlPrefix = first != null && Character.isISOControl(first)
    val spreadsheetSafe = if (formulaPrefix || controlPrefix) "'$text" else text
    return "\"" + spreadsheetSafe.replace("\"", "\"\"") + "\""
}
