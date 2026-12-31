package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDetail
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnQcLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentDraft
import java.text.NumberFormat
import java.util.Locale

/** Full-page, Own-only canonical order detail with immutable item and operational timelines. */
class OwnOrderDetailView(
    context: Context,
    private val orderId: String,
    private val actions: Actions,
    private val canManageProducts: Boolean,
    private val canManageFinance: Boolean
) : ScrollView(context) {

    interface Actions {
        fun back()
        fun reload(orderId: String)
        fun loadOrderAttachments(orderId: String)
        fun reserveStock(orderId: String)
        fun releaseStock(orderId: String, reason: String)
        fun consumeStock(orderId: String)
        fun transitionStatus(orderId: String, nextStatus: String, reason: String)
        fun startPicking(orderId: String)
        fun updatePickedQuantity(orderId: String, orderItemId: String, quantity: Int, reason: String)
        fun updatePackCheck(orderId: String, checkKey: String, checked: Boolean, note: String)
        fun recordQc(orderId: String, passed: Boolean, reason: String)
        fun completePacking(orderId: String, reason: String)
        fun saveShipment(orderId: String, draft: OwnOrderShipmentDraft)
        fun dispatchShipment(orderId: String, reason: String, evidenceReference: String)
        fun recordDeliveryAttempt(
            orderId: String, outcome: String, recipientName: String, receiverPhone: String,
            evidenceReference: String, note: String, reason: String
        )
        fun cancelOrder(orderId: String, reason: String)
        fun receiveStockRecovery(
            orderId: String, source: String, reason: String, evidenceReference: String,
            items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryLineRequest>
        )
        fun createCustomerReturn(
            orderId: String, reason: String, evidenceReference: String,
            items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLineRequest>
        )
        fun recordCustomerReturnQc(
            returnId: String,
            items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnQcLineRequest>
        )
        fun loadRefundEligibility(orderId: String)
        fun recordCustomerRefund(
            orderId: String, returnId: String, collectionId: String, amount: java.math.BigDecimal,
            paymentChannel: String, method: String, transactionReference: String, reason: String
        )
        fun recordCustomerCollection(
            orderId: String, amount: String, paymentChannel: String, method: String,
            transactionReference: String, note: String
        )
    }

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(18), dp(20), dp(28))
        setBackgroundColor(AdminDesignTokens.light.canvas)
    }
    private var currentState = OwnOrdersState()
    private var selectedPodAttachmentId: String? = null

    init {
        isFillViewport = true
        content.addView(button("‹  অর্ডার তালিকায় ফিরুন") { actions.back() }, spaced())
        content.addView(text("OWN BUSINESS  /  ORDER DETAIL", 11f, BRAND, true), spaced())
        content.addView(text("অর্ডারের বিস্তারিত", 25f, INK, true), spaced())
        addView(content)
        actions.reload(orderId)
        actions.loadOrderAttachments(orderId)
    }

    fun render(state: OwnOrdersState) {
        currentState = state
        content.removeViews(3, (content.childCount - 3).coerceAtLeast(0))
        if (state.detailLoadingOrderId == orderId && state.orderDetails[orderId] == null) {
            content.addView(text("Canonical order detail লোড হচ্ছে…", 14f, MUTED), spaced())
            return
        }
        val detail = state.orderDetails[orderId]
        if (detail == null) {
            content.addView(text(
                state.orderDetailErrors[orderId] ?: "অর্ডারের তথ্য এখনো পাওয়া যায়নি।",
                14f, DANGER
            ), spaced())
            content.addView(button("আবার চেষ্টা করুন") { actions.reload(orderId) }, spaced())
            return
        }

        content.addView(text("#${detail.orderId}", 22f, INK, true), spaced())
        content.addView(text(
            "Status: ${detail.status}   •   Source: ${detail.orderSource.ifBlank { detail.source }}",
            13f, BRAND, true
        ), spaced())
        if (state.detailLoadingOrderId == orderId) {
            content.addView(text("তথ্য refresh হচ্ছে…", 11f, MUTED), spaced())
        }
        state.orderDetailErrors[orderId]?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        state.stockOperationMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
        state.stockOperationError?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        state.lifecycleActionMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
        state.lifecycleActionError?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        state.fulfilmentActionMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
        state.fulfilmentActionError?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        state.shipmentActionMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
        state.shipmentActionError?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        state.cancellationActionMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
        state.cancellationActionError?.let { content.addView(text(it, 12f, DANGER), spaced()) }

        section("গ্রাহক ও ডেলিভারি")
        cardSection {
            line("গ্রাহক", detail.customerName)
            line("ফোন", detail.phone)
            line("ঠিকানা", detail.address)
            if (detail.notes.isNotBlank()) line("নোট", detail.notes)
            line("তৈরি", detail.createdAt)
            line("সর্বশেষ পরিবর্তন", detail.updatedAt)
        }

        section("অর্ডারের পণ্য ও immutable price snapshot")
        if (detail.items.isEmpty()) {
            content.addView(text("এই অর্ডারে normalized item snapshot নেই।", 12f, WARNING), spaced())
        } else {
            detail.items.forEach { item ->
                cardSection {
                    line(item.productTitle, "× ${item.quantity}")
                    line("প্রতি ইউনিট", money(item.unitPrice))
                    line("লাইন মোট", money(item.lineTotal))
                    line("Product reference", item.productId)
                }
            }
        }

        section("অর্থের সারাংশ")
        cardSection {
            line("Subtotal", money(detail.subtotal))
            line("Discount", money(detail.discount))
            line("Tax", money(detail.tax))
            line("Delivery charge", money(detail.deliveryCharge))
            line("Payable amount", money(detail.payableAmount))
            line("Order total snapshot", money(detail.totalAmount))
            line("Payment method", detail.paymentMethod)
            line("Payment collection", "এই detail view-তে collection নিশ্চিত করা হয় না")
        }

        if (detail.cancellation.cancelled) {
            section("Cancellation recovery")
            cardSection {
                line("Cancelled from", detail.cancellation.fromStatus)
                line("Reason", detail.cancellation.reason)
                line("Released reservations", detail.cancellation.releasedReservationCount.toString())
                line("Expired reservations", detail.cancellation.expiredReservationCount.toString())
                line("Cancelled at", detail.cancellation.createdAt)
                if (detail.cancellation.actorId.isNotBlank()) {
                    line("Actor", "…${detail.cancellation.actorId.takeLast(6)}")
                }
            }
        }

        section("Order lifecycle")
        cardSection {
            line("Canonical status", detail.lifecycle.status)
            line("Version", detail.lifecycle.version.toString())
            detail.lifecycle.events.forEach { event ->
                line(
                    "${event.fromStatus.ifBlank { "শুরু" }} → ${event.toStatus} • v${event.version}",
                    "${event.createdAt}\n${event.reason}" +
                        event.actorId.takeLast(6).takeIf(String::isNotBlank)?.let { "\nActor …$it" }.orEmpty()
                )
            }
        }

        section("Stock reservation ও availability")
        if (detail.stock.stock.isEmpty()) {
            content.addView(text("এই অর্ডারের জন্য stock projection নেই।", 12f, MUTED), spaced())
        } else {
            detail.stock.stock.forEach { stock ->
                cardSection {
                    line(stock.productTitle, "হাতে ${stock.onHand}")
                    line("সংরক্ষিত", stock.reserved.toString())
                    line("ব্যবহারযোগ্য", stock.available.toString())
                }
            }
        }
        detail.stock.reservations.forEach { reservation ->
            cardSection {
                line(reservation.productTitle, "× ${reservation.quantity}")
                line("Reservation status", reservation.status)
                line("Expiry", reservation.expiresAt)
                line("Created", reservation.createdAt)
            }
        }
        detail.stock.events.forEach { event ->
            content.addView(text(
                "${event.eventType} × ${event.quantity} • ${event.createdAt}" +
                    event.reason.takeIf(String::isNotBlank)?.let { "\nকারণ: $it" }.orEmpty(),
                11f, MUTED
            ), spaced())
        }

        section("Picking, packing ও quality control")
        val fulfilment = detail.fulfilment
        val fulfilmentBusy = state.fulfilmentActionOrderId == orderId
        val canEditFulfilment = !fulfilmentBusy && detail.lifecycle.status == "processing"
        lineInline("Workflow phase", fulfilment.phase)
        lineInline("Fulfilment version", fulfilment.version.toString())
        if (fulfilment.phase == "not_started") {
            content.addView(button("Picking workflow শুরু করুন") {
                actions.startPicking(orderId)
            }.apply {
                isEnabled = canEditFulfilment
            }, spaced())
            if (detail.lifecycle.status != "processing") {
                content.addView(text(
                    "Picking শুরু করতে order status Processing হতে হবে।",
                    11f, MUTED
                ), spaced())
            }
        } else {
            fulfilment.items.forEach { item ->
                cardSection {
                    line(item.productTitle, "Ordered ${item.expectedQuantity} • Picked ${item.pickedQuantity}")
                    line("QC", item.qcStatus)
                    if (item.qcNote.isNotBlank()) line("QC note", item.qcNote)
                    addView(button("Picked quantity আপডেট") {
                        requestPickedQuantity(item.orderItemId, item.pickedQuantity)
                    }.apply { isEnabled = canEditFulfilment && fulfilment.phase in listOf("picking", "packing", "qc_failed") })
                }
            }
            content.addView(text("Pack checklist", 14f, INK, true), spaced())
            fulfilment.checks.forEach { check ->
                val checkbox = android.widget.CheckBox(context).apply {
                    text = check.label + if (check.required) " • বাধ্যতামূলক" else ""
                    isChecked = check.checked
                    isEnabled = !fulfilmentBusy && fulfilment.phase in listOf("picking", "packing", "qc_failed")
                    minHeight = dp(48)
                    setOnCheckedChangeListener { _, checked ->
                        actions.updatePackCheck(orderId, check.checkKey, checked, "")
                    }
                }
                content.addView(checkbox, spaced())
                if (check.note.isNotBlank()) content.addView(text(check.note, 11f, MUTED), spaced())
            }
            if (fulfilment.phase in listOf("picking", "packing", "qc_failed")) {
                content.addView(button("QC Pass") {
                    requestQc(true)
                }.apply { isEnabled = canEditFulfilment })
                content.addView(button("QC Fail") {
                    requestQc(false)
                }.apply { isEnabled = !fulfilmentBusy })
            }
            if (fulfilment.phase == "qc_passed") {
                content.addView(text(
                    "সব item pick এবং required pack check সম্পন্ন। এখনই stock বা payment পরিবর্তন হবে না।",
                    12f, SUCCESS
                ), spaced())
                content.addView(button("Packing complete করে Packed status দিন") {
                    requestPackingCompletion()
                }.apply {
                    isEnabled = !fulfilmentBusy && detail.lifecycle.status == "processing"
                }, spaced())
            }
            fulfilment.events.forEach { event ->
                content.addView(text(
                    "${event.eventType} • ${event.createdAt}" +
                        event.reason.takeIf(String::isNotBlank)?.let { "\n${it}" }.orEmpty(),
                    11f, MUTED
                ), spaced())
            }
        }

        section("Shipment ও dispatch")
        val shipment = detail.shipment.shipment
        val shipmentBusy = state.shipmentActionOrderId == orderId
        when {
            shipment == null -> {
                content.addView(text(
                    "Shipment এখনো তৈরি হয়নি। Packed status-এর পরে manual carrier বা courier record যোগ করা যাবে।",
                    12f, MUTED
                ), spaced())
                content.addView(button("Carrier / shipment assign করুন") {
                    requestShipmentDraft(detail)
                }.apply { isEnabled = !shipmentBusy && detail.lifecycle.status == "packed" }, spaced())
            }
            else -> {
                cardSection {
                    line("Carrier", "${shipment.carrierName} • ${shipment.carrierType}")
                    if (shipment.carrierContact.isNotBlank()) line("Carrier contact", shipment.carrierContact)
                    if (shipment.trackingReference.isNotBlank()) line("Tracking reference", shipment.trackingReference)
                    if (shipment.trackingUrl.isNotBlank()) line("Tracking URL", shipment.trackingUrl)
                    line("Shipment status", shipment.status)
                    line("Shipment version", shipment.version.toString())
                    if (shipment.dispatchedAt.isNotBlank()) line("Dispatched at", shipment.dispatchedAt)
                    if (shipment.dispatchEvidenceReference.isNotBlank()) {
                        line("Dispatch evidence reference", shipment.dispatchEvidenceReference)
                    }
                    if (shipment.dispatchNote.isNotBlank()) line("Dispatch note", shipment.dispatchNote)
                }
                if (shipment.status == "prepared") {
                    content.addView(button("Shipment assignment সম্পাদনা") {
                        requestShipmentDraft(detail)
                    }.apply { isEnabled = !shipmentBusy && detail.lifecycle.status == "packed" }, spaced())
                    content.addView(button("Dispatch নিশ্চিত করুন") {
                        requestDispatch()
                    }.apply { isEnabled = !shipmentBusy && detail.lifecycle.status == "packed" }, spaced())
                }
            }
        }
        detail.shipment.events.forEach { event ->
            content.addView(text(
                "${event.eventType} • ${event.createdAt}" +
                    event.actorId.takeLast(6).takeIf(String::isNotBlank)?.let { " • actor …$it" }.orEmpty() +
                    event.reason.takeIf(String::isNotBlank)?.let { "\\n${it}" }.orEmpty(),
                11f, MUTED
            ), spaced())
        }
        if (shipment?.status == "dispatched") {
            content.addView(button("Delivery attempt / POD রেকর্ড করুন") {
                requestDeliveryAttempt()
            }.apply { isEnabled = !shipmentBusy }, spaced())
        }
        if (shipment?.status == "returned_to_origin") {
            content.addView(text(
                "Shipment Return-to-origin হিসেবে চিহ্নিত। এটি Delivered নয় এবং order lifecycle Dispatched-এই রয়েছে।",
                12f, WARNING
            ), spaced())
        }
        section("Private POD evidence attachments")
        if (state.attachmentLoadingOrderId == orderId) {
            content.addView(text("Evidence metadata লোড হচ্ছে…", 11f, MUTED), spaced())
        }
        state.attachmentErrors[orderId]?.let { content.addView(text(it, 11f, DANGER), spaced()) }
        val orderEvidence = state.orderAttachments[orderId].orEmpty()
        if (orderEvidence.isEmpty()) {
            content.addView(text("এই order-এর private evidence attachment নেই। Delivered confirm করার আগে order evidence upload করুন।", 11f, MUTED), spaced())
        }
        orderEvidence.forEach { attachment ->
            content.addView(text(
                "\${attachment.fileName} • \${attachment.mimeType} • \${attachment.byteSize} bytes\nAttachment ID: \${attachment.id}",
                11f, MUTED
            ), spaced())
            content.addView(button(if (selectedPodAttachmentId == attachment.id) "Selected as POD evidence" else "Use as POD evidence") {
                selectedPodAttachmentId = attachment.id
            }, spaced())
        }
        detail.shipment.attempts.forEach { attempt ->
            cardSection {
                line("Attempt #${attempt.attemptNumber}", attempt.outcome)
                line("Attempted at", attempt.attemptedAt)
                if (attempt.recipientName.isNotBlank()) line("Receiver", attempt.recipientName)
                if (attempt.receiverPhone.isNotBlank()) line("Receiver phone", attempt.receiverPhone)
                if (attempt.evidenceReference.isNotBlank()) line("Evidence reference", attempt.evidenceReference)
                if (attempt.evidenceAttachmentId.isNotBlank()) line("Private evidence attachment", attempt.evidenceAttachmentId)
                line("Reason", attempt.reason)
                if (attempt.note.isNotBlank()) line("Note", attempt.note)
                if (attempt.actorId.isNotBlank()) line("Actor", "…${attempt.actorId.takeLast(6)}")
            }
        }

        section("Consumed stock recovery / return receiving")
        val recovery = detail.stockRecovery
        val outstandingRecovery = recovery.consumptions.filter { it.outstandingQuantity > 0 }
        if (recovery.consumptions.isEmpty()) {
            content.addView(text(
                "এই অর্ডারের কোনো traceable consumed-stock adjustment পাওয়া যায়নি।",
                12f, MUTED
            ), spaced())
        }
        recovery.consumptions.forEach { consumed ->
            cardSection {
                line(consumed.productTitle, "Consumed ${consumed.consumedQuantity}")
                line("Already recovered", consumed.recoveredQuantity.toString())
                line("Outstanding", consumed.outstandingQuantity.toString())
                line("Original unit cost snapshot", money(consumed.unitCostSnapshot))
            }
        }
        recovery.receipts.forEach { receipt ->
            cardSection {
                line("Receipt", "${receipt.source} • ${receipt.createdAt}")
                line("Reason", receipt.reason)
                line("Lines", receipt.items.size.toString())
                receipt.items.forEach { item ->
                    line(
                        item.productId,
                        "Received ${item.receivedQuantity} • Accepted ${item.acceptedQuantity} • Rejected ${item.rejectedQuantity}"
                    )
                    if (item.inventoryAdjustmentId.isNotBlank()) {
                        line("Inventory adjustment", item.inventoryAdjustmentId)
                    }
                }
            }
        }
        val recoverySource = when {
            shipment?.status == "returned_to_origin" -> "return_to_origin"
            shipment?.status == "delivered" && detail.lifecycle.status == "delivered" &&
                detail.customerReturns.returns.any { receipt ->
                    receipt.items.any { (it.acceptedQuantity ?: 0) > 0 }
                } -> "customer_return"
            (shipment == null || shipment.status == "prepared") &&
                detail.lifecycle.status in listOf("pending", "confirmed", "processing", "packed") ->
                "pre_dispatch_recovery"
            else -> null
        }
        if (outstandingRecovery.isNotEmpty() && recoverySource != null) {
            content.addView(button(
                if (recoverySource == "return_to_origin") "Returned stock receive ও QC করুন"
                else if (recoverySource == "customer_return") "Customer returned stock receive ও QC করুন"
                else "Pre-dispatch stock recovery receive ও QC করুন"
            ) {
                requestStockRecovery(outstandingRecovery, recoverySource)
            }.apply { isEnabled = state.recoveryActionOrderId != orderId }, spaced())
        } else if (outstandingRecovery.isNotEmpty()) {
            content.addView(text(
                "বর্তমান shipment/order state-এ এই stock recovery path অনুমোদিত নয়।",
                11f, MUTED
            ), spaced())
        }

        section("Customer returns ও refund")
        val returns = detail.customerReturns
        if (detail.lifecycle.status == "delivered" && shipment?.status == "delivered") {
            content.addView(button("Customer return intake তৈরি করুন") {
                requestCustomerReturn(detail)
            }.apply { isEnabled = state.returnActionOrderId != orderId }, spaced())
        }
        returns.returns.forEach { returnReceipt ->
            cardSection {
                line("Return #${returnReceipt.returnId}", returnReceipt.createdAt)
                line("Reason", returnReceipt.reason)
                if (returnReceipt.evidenceReference.isNotBlank()) {
                    line("Evidence reference", returnReceipt.evidenceReference)
                }
                returnReceipt.items.forEach { line ->
                    line(
                        line.productTitle,
                        "Returned ${line.returnedQuantity} • Accepted ${line.acceptedQuantity ?: "QC pending"} • Rejected ${line.rejectedQuantity ?: "—"}"
                    )
                    if (line.qcReason.isNotBlank()) line("QC reason", line.qcReason)
                }
            }
            val pendingQc = returnReceipt.items.filter { it.acceptedQuantity == null }
            if (pendingQc.isNotEmpty()) {
                content.addView(button("Return line QC রেকর্ড করুন") {
                    requestReturnQc(returnReceipt.returnId, pendingQc)
                }.apply { isEnabled = state.returnActionOrderId != orderId }, spaced())
            }
        }
        returns.events.forEach { event ->
            content.addView(text(
                "${event.eventType} • ${event.createdAt}" +
                    event.actorId.takeLast(6).takeIf(String::isNotBlank)?.let { " • actor …$it" }.orEmpty() +
                    event.reason.takeIf(String::isNotBlank)?.let { "\\n${it}" }.orEmpty(),
                11f, MUTED
            ), spaced())
        }
        if (canManageFinance) {
            section("Actual collection ও refund reconciliation")
            content.addView(button("বাস্তবে পাওয়া customer payment রেকর্ড করুন") {
                requestCustomerCollection()
            }.apply { isEnabled = state.collectionActionOrderId != orderId }, spaced())
            val eligibility = state.refundEligibility[orderId]
            if (eligibility == null) {
                content.addView(button("Finance ledger থেকে actual collection/refund লোড করুন") {
                    actions.loadRefundEligibility(orderId)
                }.apply { isEnabled = state.refundEligibilityLoadingOrderId != orderId }, spaced())
            } else {
                val collected = eligibility.collections.fold(java.math.BigDecimal.ZERO) { total, row ->
                    total.add(row.amountCollected)
                }
                val refunded = eligibility.collections.fold(java.math.BigDecimal.ZERO) { total, row ->
                    total.add(row.refundedAmount)
                }
                val netCollected = collected.subtract(refunded)
                cardSection {
                    line("Actual collected", money(collected))
                    line("Actual refunds", money(refunded))
                    line("Net recorded cash retained", money(netCollected))
                    line("Stored order payable snapshot (not a receipt)", money(detail.payableAmount))
                    line("Outstanding due", "এখানে গণনা করা হয় না; অনুমোদিত settlement policy প্রয়োজন")
                }
                if (eligibility.collections.isEmpty()) {
                    content.addView(text(
                        "এই Own order-এর জন্য কোনো actual customer collection ledger row নেই। Order total থেকে payment অনুমান করা হয় না।",
                        12f, MUTED
                    ), spaced())
                }
                eligibility.collections.forEach { collection ->
                    cardSection {
                        line("Collection #${collection.collectionId}", money(collection.amountCollected))
                        line("Method / channel / received", "${collection.method} • ${collection.paymentChannel.ifBlank { "Unclassified" }} • ${collection.receivedAt}")
                        if (collection.transactionReference.isNotBlank()) {
                            line("Actual transaction reference", collection.transactionReference)
                        }
                        line("Refunded", money(collection.refundedAmount))
                        line("Refundable balance", money(collection.refundableBalance))
                    }
                    val eligibleReturns = returns.returns.filter { receipt ->
                        receipt.items.any { (it.acceptedQuantity ?: 0) > 0 } &&
                            receipt.items.all { it.acceptedQuantity != null }
                    }
                    if (collection.refundableBalance > java.math.BigDecimal.ZERO) {
                        eligibleReturns.forEach { receipt ->
                            content.addView(button("Return #${receipt.returnId.takeLast(8)} • এই collection থেকে actual refund record") {
                                requestCustomerRefund(receipt.returnId, collection.collectionId)
                            }.apply { isEnabled = state.refundActionOrderId != orderId }, spaced())
                        }
                    }
                }
                eligibility.refunds.forEach { refund ->
                    content.addView(text(
                        "Refund ${money(refund.amount)} • ${refund.method} / ${refund.paymentChannel} • ${refund.processedAt}\nRef: ${refund.transactionReference}",
                        11f, MUTED
                    ), spaced())
                }
            }
            state.refundEligibilityErrors[orderId]?.let {
                content.addView(text("Finance reconciliation: $it", 11f, DANGER), spaced())
            }
            state.refundActionMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
            state.refundActionError?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        state.collectionActionMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
        state.collectionActionError?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        }

        section("অপারেশন")
        val busy = state.stockOperationOrderId == orderId ||
            state.lifecycleActionOrderId == orderId || state.detailLoadingOrderId == orderId ||
            fulfilmentBusy || shipmentBusy || state.cancellationActionOrderId == orderId ||
            state.recoveryActionOrderId == orderId
        content.addView(button("Stock reservation তৈরি করুন") {
            AlertDialog.Builder(context)
                .setTitle("Own stock reservation")
                .setMessage("অর্ডারের Own product quantity-এর জন্য ৩০ মিনিটের stock reservation তৈরি হবে। On-hand stock এখনই কমবে না।")
                .setNegativeButton("বাতিল", null)
                .setPositiveButton("Reservation তৈরি") { _, _ -> actions.reserveStock(orderId) }
                .show()
        }.apply {
            isEnabled = !busy && detail.items.isNotEmpty() &&
                detail.lifecycle.status in listOf("pending", "confirmed", "processing", "packed")
        })
        content.addView(button("Active reservation release") {
            requestReason("Reservation release", "Release-এর কারণ") { actions.releaseStock(orderId, it) }
        }.apply { isEnabled = !busy && detail.stock.reservations.any { it.status == "active" } })
        if (canManageProducts) {
            content.addView(button("Reserved stock consume") {
                AlertDialog.Builder(context)
                    .setTitle("Stock deduction নিশ্চিত করুন")
                    .setMessage("Unexpired reservation অনুযায়ী Own on-hand stock কমবে এবং inventory adjustment ledger-এ entry হবে। এটি destructive operation।")
                    .setNegativeButton("বাতিল", null)
                    .setPositiveButton("Consume") { _, _ -> actions.consumeStock(orderId) }
                    .show()
            }.apply {
                isEnabled = !busy && detail.stock.reservations.any { it.status == "active" }
            })
        }

        if (detail.lifecycle.status in listOf("pending", "confirmed", "processing", "packed")) {
            content.addView(button("অর্ডার বাতিল করুন") {
                requestCancellation()
            }.apply { isEnabled = !busy }, spaced())
        }
        val nextStatuses = when (detail.lifecycle.status) {
            "pending" -> listOf("confirmed", "cancelled")
            "confirmed" -> listOf("processing", "cancelled")
            "processing" -> listOf("packed", "cancelled")
            "packed" -> listOf("dispatched", "cancelled")
            "dispatched" -> listOf("delivered")
            else -> emptyList()
        }
        nextStatuses.forEach { next ->
            content.addView(button("Status → ${next.replaceFirstChar { it.uppercase() }}") {
                requestReason(
                    "Order status পরিবর্তন",
                    "এই transition-এর কারণ"
                ) { actions.transitionStatus(orderId, next, it) }
            }.apply { isEnabled = !busy })
        }
        content.addView(button("Detail refresh") { actions.reload(orderId) }.apply {
            isEnabled = !busy
        }, spaced())
    }

    private fun requestCustomerReturn(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val editors = detail.items.map { item ->
            val previouslyReturned = detail.customerReturns.returns
                .flatMap { it.items }
                .filter { it.orderItemId == item.orderItemId }
                .sumOf { it.returnedQuantity }
            val remaining = (item.quantity - previouslyReturned).coerceAtLeast(0)
            val quantity = EditText(context).apply {
                hint = "${item.productTitle} • returned quantity (remaining ${remaining})"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText("0")
                isEnabled = remaining > 0
            }
            panel.addView(quantity, spaced())
            ReturnIntakeEditor(item.orderItemId, remaining, quantity)
        }
        val reason = EditText(context).apply {
            hint = "Customer return reason (আবশ্যক)"
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = "Return evidence reference (ঐচ্ছিক)"
        }
        panel.addView(reason, spaced())
        panel.addView(evidence, spaced())
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle("Own customer return intake")
            .setMessage("শুধু Delivered order with POD গ্রহণযোগ্য। Return quantity original order line-এর অবশিষ্ট ফেরতযোগ্য quantity অতিক্রম করতে পারবে না।")
            .setView(scroll)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Return intake সংরক্ষণ") { _, _ ->
                val parsedQuantities = editors.map { editor ->
                    editor to (editor.quantity.text?.toString()?.toIntOrNull())
                }
                val invalidQuantity = parsedQuantities.any { (editor, quantity) ->
                    quantity == null || quantity !in 0..editor.remainingQuantity
                }
                val lines = parsedQuantities.mapNotNull { (editor, quantity) ->
                    quantity?.takeIf { it > 0 }?.let {
                        OwnCustomerReturnLineRequest(editor.orderItemId, it)
                    }
                }
                val reasonText = reason.text?.toString().orEmpty().trim()
                if (invalidQuantity || lines.isEmpty() || reasonText.isBlank()) {
                    AlertDialog.Builder(context)
                        .setMessage("প্রতিটি returned quantity ০ থেকে ordered quantity-এর মধ্যে এবং কমপক্ষে একটি quantity positive হতে হবে; reason-ও আবশ্যক।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                } else {
                    actions.createCustomerReturn(
                        orderId, reasonText, evidence.text?.toString().orEmpty().trim(), lines
                    )
                }
            }
            .show()
    }

    private fun requestReturnQc(
        returnId: String,
        pending: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLine>
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val editors = pending.map { line ->
            val accepted = EditText(context).apply {
                hint = "${line.productTitle} • accepted qty"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText("0")
            }
            val rejected = EditText(context).apply {
                hint = "Rejected qty (returned ${line.returnedQuantity})"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText(line.returnedQuantity.toString())
            }
            val conditions = listOf("good", "damaged", "incomplete", "other")
            val condition = android.widget.Spinner(context).apply {
                adapter = android.widget.ArrayAdapter(
                    context, android.R.layout.simple_spinner_dropdown_item, conditions
                )
                setSelection(1)
            }
            val reason = EditText(context).apply { hint = "QC reason (আবশ্যক)" }
            panel.addView(text(
                "${line.productTitle} • Returned ${line.returnedQuantity}",
                12f, INK, true
            ), spaced())
            listOf(accepted, rejected, condition, reason).forEach { panel.addView(it, spaced()) }
            ReturnQcEditor(line.returnItemId, line.returnedQuantity, accepted, rejected, condition, reason)
        }
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle("Customer return QC")
            .setMessage("Accepted + rejected quantity অবশ্যই returned quantity-এর সমান হতে হবে। Accepted quantity-এর condition Good হতে হবে।")
            .setView(scroll)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("QC সংরক্ষণ") { _, _ ->
                val decisions = editors.mapNotNull { editor ->
                    val accepted = editor.accepted.text?.toString()?.toIntOrNull() ?: return@mapNotNull null
                    val rejected = editor.rejected.text?.toString()?.toIntOrNull() ?: return@mapNotNull null
                    val reason = editor.reason.text?.toString().orEmpty().trim()
                    if (accepted < 0 || rejected < 0 ||
                        accepted + rejected != editor.returnedQuantity || reason.isBlank()
                    ) return@mapNotNull null
                    OwnCustomerReturnQcLineRequest(
                        editor.returnItemId, accepted, rejected,
                        editor.condition.selectedItem?.toString().orEmpty(), reason
                    )
                }
                if (decisions.size != editors.size) {
                    AlertDialog.Builder(context)
                        .setMessage("প্রতিটি QC line-এর quantity, condition ও reason সঠিকভাবে দিন।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                } else actions.recordCustomerReturnQc(returnId, decisions)
            }
            .show()
    }

    private fun requestCustomerCollection() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val channels = listOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
        }
        val amount = EditText(context).apply {
            hint = "বাস্তবে পাওয়া amount (৳)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val method = EditText(context).apply { hint = "Payment method (cash / bank / wallet etc.)" }
        val reference = EditText(context).apply { hint = "Actual transaction reference (ঐচ্ছিক)" }
        val note = EditText(context).apply { hint = "Collection note (ঐচ্ছিক)" }
        listOf(text("Payment channel", 12f, MUTED), channel, amount, method, reference, note).forEach { panel.addView(it, spaced()) }
        AlertDialog.Builder(context)
            .setTitle("Record actual customer collection")
            .setMessage("শুধু বাস্তবে গ্রহণ করা payment রেকর্ড করুন। Order payable/total থেকে amount auto-fill বা payment received অনুমান করা হয় না।")
            .setView(panel)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Collection ledger-এ সংরক্ষণ") { _, _ ->
                val amountText = amount.text?.toString().orEmpty().trim()
                val methodText = method.text?.toString().orEmpty().trim()
                val parsed = runCatching { java.math.BigDecimal(amountText) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    parsed.scale() > 2 || methodText.isBlank()
                ) {
                    AlertDialog.Builder(context)
                        .setMessage("Positive actual amount (সর্বোচ্চ ২ decimal) এবং payment method আবশ্যক।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                } else {
                    actions.recordCustomerCollection(
                        orderId,
                        amountText,
                        channel.selectedItem?.toString().orEmpty(),
                        methodText,
                        reference.text?.toString().orEmpty(),
                        note.text?.toString().orEmpty()
                    )
                }
            }
            .show()
    }

    private fun requestCustomerRefund(returnId: String, collectionId: String) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        fun field(hintText: String) = EditText(context).apply { hint = hintText }
        val amount = field("Actual refunded amount (৳)")
        amount.inputType = android.text.InputType.TYPE_CLASS_NUMBER or
            android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        val channels = listOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
        }
        val method = field("Actual refund method")
        val reference = field("Actual provider / cash refund transaction reference")
        val reason = field("Refund reason")
        listOf(text("Refund channel", 12f, MUTED), channel, amount, method, reference, reason).forEach { panel.addView(it, spaced()) }
        AlertDialog.Builder(context)
            .setTitle("Record actual refund")
            .setMessage("এই action কোনো payment পাঠায় না। বাস্তবে ফেরত দেওয়া amount, method ও transaction reference রেকর্ড করুন। Refund amount শুধু selected actual collection-এর refundable balance থেকে সীমাবদ্ধ।")
            .setView(panel)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Actual refund ledger-এ সংরক্ষণ") { _, _ ->
                val value = runCatching {
                    java.math.BigDecimal(amount.text?.toString()?.trim().orEmpty())
                }.getOrNull()
                val methodText = method.text?.toString().orEmpty().trim()
                val referenceText = reference.text?.toString().orEmpty().trim()
                val reasonText = reason.text?.toString().orEmpty().trim()
                if (value == null || value <= java.math.BigDecimal.ZERO ||
                    methodText.isBlank() || referenceText.isBlank() || reasonText.isBlank()
                ) {
                    AlertDialog.Builder(context)
                        .setMessage("Positive amount, actual method, transaction reference ও reason আবশ্যক।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                } else {
                    actions.recordCustomerRefund(
                        orderId, returnId, collectionId, value,
                        channel.selectedItem?.toString().orEmpty(),
                        methodText, referenceText, reasonText
                    )
                }
            }
            .show()
    }

    private data class ReturnIntakeEditor(
        val orderItemId: String,
        val remainingQuantity: Int,
        val quantity: EditText
    )

    private data class ReturnQcEditor(
        val returnItemId: String,
        val returnedQuantity: Int,
        val accepted: EditText,
        val rejected: EditText,
        val condition: android.widget.Spinner,
        val reason: EditText
    )

    private fun requestStockRecovery(
        outstanding: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockConsumptionLink>,
        source: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val editors = outstanding.map { link ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(8), dp(8), dp(8), dp(8))
                background = GradientDrawable().apply {
                    setColor(AdminDesignTokens.light.surface)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                }
            }
            val received = EditText(context).apply {
                hint = "বাস্তবে ফেরত পাওয়া quantity (max ${link.outstandingQuantity})"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText(link.outstandingQuantity.toString())
            }
            val accepted = EditText(context).apply {
                hint = "QC-accepted quantity (default 0)"
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText("0")
            }
            val conditions = listOf("good", "damaged", "missing", "incomplete", "other")
            val condition = android.widget.Spinner(context).apply {
                adapter = android.widget.ArrayAdapter(
                    context, android.R.layout.simple_spinner_dropdown_item, conditions
                )
                setSelection(4)
            }
            val note = EditText(context).apply { hint = "QC note (ঐচ্ছিক)" }
            row.addView(text(
                "${link.productTitle} • বাকি ${link.outstandingQuantity} • Cost ${money(link.unitCostSnapshot)}",
                12f, INK, true
            ))
            row.addView(received)
            row.addView(accepted)
            row.addView(text("Condition", 11f, MUTED))
            row.addView(condition)
            row.addView(note)
            panel.addView(row, spaced())
            RecoveryEditor(link.consumptionLinkId, received, accepted, condition, note)
        }
        val reason = EditText(context).apply {
            hint = "Receiving / QC reason (আবশ্যক)"
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = if (source in listOf("return_to_origin", "customer_return")) "Return evidence reference (আবশ্যক)" else "Evidence reference (ঐচ্ছিক)"
        }
        panel.addView(text(
            "শুধু QC-accepted quantity Own on-hand stock-এ যোগ হবে। Rejected বা missing quantity stock-এ ফেরত যাবে না।",
            12f, MUTED
        ), spaced())
        panel.addView(reason)
        panel.addView(evidence)
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle("Own stock receiving & QC")
            .setMessage("Source: $source. Evidence reference আগে থেকে authorized storage-এ থাকা file/path নির্দেশ করবে; এখানে file upload হয় না।")
            .setView(scroll)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Receive & QC সংরক্ষণ") { _, _ ->
                val lines = editors.mapNotNull { editor ->
                    val receivedQty = editor.received.text?.toString()?.toIntOrNull() ?: return@mapNotNull null
                    val acceptedQty = editor.accepted.text?.toString()?.toIntOrNull() ?: return@mapNotNull null
                    if (receivedQty < 0 || acceptedQty < 0 || acceptedQty > receivedQty) {
                        return@mapNotNull null
                    }
                    OwnOrderStockRecoveryLineRequest(
                        consumptionLinkId = editor.linkId,
                        receivedQuantity = receivedQty,
                        acceptedQuantity = acceptedQty,
                        condition = editor.condition.selectedItem?.toString().orEmpty(),
                        note = editor.note.text?.toString().orEmpty().trim()
                    )
                }
                val reasonText = reason.text?.toString().orEmpty().trim()
                val evidenceText = evidence.text?.toString().orEmpty().trim()
                if (lines.size != editors.size || reasonText.isBlank() ||
                    (source in listOf("return_to_origin", "customer_return") && evidenceText.isBlank())
                ) {
                    AlertDialog.Builder(context)
                        .setMessage("প্রতিটি quantity, QC condition, reason এবং প্রযোজ্য evidence reference সঠিকভাবে দিন।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                } else {
                    actions.receiveStockRecovery(orderId, source, reasonText, evidenceText, lines)
                }
            }
            .show()
    }

    private data class RecoveryEditor(
        val linkId: String,
        val received: EditText,
        val accepted: EditText,
        val condition: android.widget.Spinner,
        val note: EditText
    )

    private fun requestCancellation() {
        val reason = EditText(context).apply {
            hint = "Cancellation-এর কারণ (আবশ্যক)"
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        AlertDialog.Builder(context)
            .setTitle("Own order cancellation")
            .setMessage("শুধু pre-dispatch order বাতিল হবে। Active stock reservation একই transaction-এ release/expire হবে। Dispatched shipment এই action দিয়ে বাতিল করা যাবে না।")
            .setView(reason)
            .setNegativeButton("ফিরে যান", null)
            .setPositiveButton("অর্ডার বাতিল নিশ্চিত করুন") { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) actions.cancelOrder(orderId, value)
                else AlertDialog.Builder(context)
                    .setMessage("Cancellation-এর কারণ লিখতে হবে।")
                    .setPositiveButton("ঠিক আছে", null)
                    .show()
            }
            .show()
    }

    private fun requestDeliveryAttempt() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val outcomes = listOf(
            "delivered", "failed", "recipient_unavailable",
            "address_issue", "refused", "return_to_origin"
        )
        val outcome = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, outcomes
            )
        }
        fun field(hintText: String) = EditText(context).apply {
            hint = hintText
            minHeight = dp(48)
        }
        val recipient = field("Receiver / recipient name (Delivered হলে আবশ্যক)")
        val phone = field("Receiver phone (ঐচ্ছিক)")
        val evidence = field("Uploaded order evidence attachment ID (Delivered হলে আবশ্যক)").apply { setText(selectedPodAttachmentId.orEmpty()) }
        val note = field("Delivery note (ঐচ্ছিক)")
        val reason = field("Attempt outcome-এর কারণ")
        listOf(outcome, recipient, phone, evidence, note, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle("Delivery attempt")
            .setMessage("Delivered বেছে নিলে receiver ও এই order-এর private uploaded evidence attachment আবশ্যক। Evidence section থেকে একটি attachment select করুন। Failed attempt এবং Return-to-origin কখনো Delivered হিসেবে গণ্য হবে না।")
            .setView(panel)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Attempt সংরক্ষণ") { _, _ ->
                val reasonText = reason.text?.toString().orEmpty().trim()
                val recipientText = recipient.text?.toString().orEmpty().trim()
                val evidenceText = evidence.text?.toString().orEmpty().trim()
                if (reasonText.isBlank()) {
                    AlertDialog.Builder(context)
                        .setMessage("Delivery attempt-এর কারণ লিখতে হবে।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                } else {
                    actions.recordDeliveryAttempt(
                        orderId,
                        outcome.selectedItem?.toString().orEmpty(),
                        recipientText,
                        phone.text?.toString().orEmpty(),
                        evidenceText,
                        note.text?.toString().orEmpty(),
                        reasonText
                    )
                }
            }
            .show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val name = field("Carrier / delivery service name", existing?.carrierName.orEmpty())
        val contact = field("Carrier contact (ঐচ্ছিক)", existing?.carrierContact.orEmpty())
        val tracking = field("Tracking reference (ঐচ্ছিক)", existing?.trackingReference.orEmpty())
        val url = field("Tracking URL (HTTP/HTTPS, ঐচ্ছিক)", existing?.trackingUrl.orEmpty())
        val note = field("Dispatch note", existing?.dispatchNote.orEmpty())
        listOf(
            text("Carrier type", 12f, MUTED), type, name, contact, tracking, url, note
        ).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(if (existing == null) "Shipment assignment" else "Shipment assignment update")
            .setMessage("শুধু Packed Own order-এর জন্য। Courier provider API সংযুক্ত নয়; এখানে manual carrier metadata সংরক্ষিত হবে।")
            .setView(panel)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ") { _, _ ->
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = type.selectedItem?.toString().orEmpty(),
                        carrierName = name.text?.toString().orEmpty(),
                        carrierContact = contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty()
                    )
                )
            }
            .show()
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = "Dispatch reason"
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = "Dispatch evidence reference (ঐচ্ছিক)"
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle("Own order dispatch")
            .setMessage("এই action shipment status এবং canonical order status Dispatched করবে। Tracking/evidence বাস্তব না হলে বানিয়ে লিখবেন না।")
            .setView(panel)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("Dispatch করুন") { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage("Dispatch reason লিখতে হবে।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text("$label: $value", 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = "Picked quantity"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = "Pick note (ঐচ্ছিক)"
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle("Picked quantity update")
            .setView(panel)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("সংরক্ষণ") { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage("সঠিক picked quantity লিখুন।")
                        .setPositiveButton("ঠিক আছে", null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            if (passed) "Quality control pass" else "Quality control fail",
            if (passed) "QC পর্যবেক্ষণ / note" else "QC failure-এর কারণ"
        ) { actions.recordQc(orderId, passed, it) }
    }

    private fun requestPackingCompletion() {
        requestReason(
            "Packing completion",
            "Packing সম্পন্ন হওয়ার audit reason"
        ) { actions.completePacking(orderId, it) }
    }

    private fun requestReason(title: String, hintText: String, submit: (String) -> Unit) {
        val reason = EditText(context).apply {
            hint = hintText
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(reason)
            .setNegativeButton("বাতিল", null)
            .setPositiveButton("নিশ্চিত করুন") { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage("কারণ লিখতে হবে।")
                    .setPositiveButton("ঠিক আছে", null)
                    .show()
            }
            .show()
    }

    private fun section(title: String) {
        content.addView(text(title, 16f, INK, true), spaced())
    }

    private fun cardSection(block: LinearLayout.() -> Unit) {
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = GradientDrawable().apply {
                setColor(AdminDesignTokens.light.surface)
                cornerRadius = dp(14).toFloat()
                setStroke(dp(1), AdminDesignTokens.light.border)
            }
            block()
        }
        content.addView(card, spaced())
    }

    private fun LinearLayout.line(label: String, value: String) {
        addView(text(label, 11f, MUTED, true))
        addView(text(value, 13f, INK))
    }

    private fun button(title: String, action: () -> Unit) = Button(context).apply {
        text = title
        isAllCaps = false
        minHeight = dp(48)
        setOnClickListener { action() }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) typeface = Typeface.DEFAULT_BOLD
            setPadding(0, dp(3), 0, dp(3))
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }

    private fun spaced() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { topMargin = dp(8) }

    private fun money(value: java.math.BigDecimal) =
        NumberFormat.getCurrencyInstance(Locale("bn", "BD")).format(value)

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private companion object {
        val INK = AdminDesignTokens.light.textPrimary
        val MUTED = AdminDesignTokens.light.textSecondary
        val BRAND = AdminDesignTokens.light.own
        val DANGER = AdminDesignTokens.Status.error
        val SUCCESS = AdminDesignTokens.Status.success
        val WARNING = AdminDesignTokens.Status.warning
    }
}
