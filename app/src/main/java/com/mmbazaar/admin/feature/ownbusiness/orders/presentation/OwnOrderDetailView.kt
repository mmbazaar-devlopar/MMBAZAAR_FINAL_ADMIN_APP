package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import com.mmbazaar.admin.R
import com.mmbazaar.admin.core.design.AdminDesignTokens
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderDetail
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderAttachmentDownload
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCustomerReturnQcLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderStockRecoveryLineRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderBinAssignment
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentDraft
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourier
import com.mmbazaar.admin.feature.ownbusiness.delivery.domain.OwnCourierCoverage
import java.text.NumberFormat
import java.util.Locale

/** Full-page, Own-only canonical order detail with immutable item and operational timelines. */
class OwnOrderDetailView(
    context: Context,
    private val orderId: String,
    private val actions: Actions,
    private val canManageProducts: Boolean,
    private val canManageFinance: Boolean,
    private val courierDirectory: () -> List<OwnCourier> = { emptyList() }
) : ScrollView(context) {

    interface Actions {
        fun back()
        fun reload(orderId: String)
        fun loadOrderAttachments(orderId: String)
        fun downloadOrderAttachment(attachmentId: String)
        fun previewOrderAttachment(attachmentId: String, onPreviewed: (OwnOrderAttachmentDownload) -> Unit)
        fun reserveStock(orderId: String)
        fun releaseStock(orderId: String, reason: String)
        fun consumeStock(orderId: String, assignments: List<OwnOrderBinAssignment>)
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
        fun recordTrackingEvent(orderId: String, eventType: String, location: String, description: String)
        fun createCourierClaim(
            orderId: String, claimType: String, requestedAmount: java.math.BigDecimal,
            currencyCode: String, reason: String, evidenceAttachmentIds: List<String>
        )
        fun transitionCourierClaim(
            orderId: String, claimId: String, targetStatus: String,
            approvedAmount: java.math.BigDecimal?, decisionNote: String
        )
        fun recordCourierClaimRecovery(
            orderId: String, claimId: String, amount: java.math.BigDecimal,
            reference: String, reason: String
        )
        fun updateDeliveryDestination(
            orderId: String, district: String, area: String, postalCode: String, reason: String
        )
        fun addShipmentPackages(
            orderId: String, packages: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft>,
            reason: String
        )
        fun recordPackageTrackingEvent(
            orderId: String, packageId: String, expectedPackageVersion: Long,
            eventType: String, location: String, description: String, occurredAt: String
        )
        fun recordPackageDeliveryAttempt(
            orderId: String, packageId: String, expectedPackageVersion: Long,
            outcome: String, recipientName: String, receiverPhone: String,
            evidenceReference: String, note: String, reason: String
        )
        fun setShipmentPackageContents(
            orderId: String, packageId: String,
            items: List<com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageContentDraft>,
            reason: String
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
        content.addView(button(context.getString(R.string.own_order_detail_back)) { actions.back() }, spaced())
        content.addView(text(context.getString(R.string.own_order_detail_header), 11f, BRAND, true), spaced())
        content.addView(text(context.getString(R.string.own_order_detail_title), 25f, INK, true), spaced())
        addView(content)
        actions.reload(orderId)
        actions.loadOrderAttachments(orderId)
    }

    fun render(state: OwnOrdersState) {
        currentState = state
        content.removeViews(3, (content.childCount - 3).coerceAtLeast(0))
        if (state.detailLoadingOrderId == orderId && state.orderDetails[orderId] == null) {
            content.addView(text(context.getString(R.string.own_order_detail_loading), 14f, MUTED), spaced())
            return
        }
        val detail = state.orderDetails[orderId]
        if (detail == null) {
            content.addView(text(
                state.orderDetailErrors[orderId] ?: "অর্ডারের তথ্য এখনো পাওয়া যায়নি।",
                14f, DANGER
            ), spaced())
            content.addView(button(context.getString(R.string.own_order_detail_retry)) { actions.reload(orderId) }, spaced())
            return
        }

        content.addView(text(context.getString(R.string.own_order_detail_order_number, detail.orderId), 22f, INK, true), spaced())
        content.addView(text(
            context.getString(R.string.own_order_detail_status_source, detail.status, detail.orderSource.ifBlank { detail.source }),
            13f, BRAND, true
        ), spaced())
        if (state.detailLoadingOrderId == orderId) {
            content.addView(text(context.getString(R.string.own_order_detail_refreshing), 11f, MUTED), spaced())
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

        section(context.getString(R.string.own_order_detail_customer_delivery))
        cardSection {
            line(context.getString(R.string.own_order_detail_customer), detail.customerName)
            line(context.getString(R.string.own_order_detail_phone), detail.phone)
            line(context.getString(R.string.own_order_detail_address), detail.address)
            line(context.getString(R.string.own_order_detail_structured_destination),
                listOf(detail.deliveryDistrict, detail.deliveryArea, detail.deliveryPostalCode)
                    .filter(String::isNotBlank).joinToString(" • ").ifBlank { "—" })
            detail.destinationEvents.forEach { event ->
                val previous = runCatching { org.json.JSONObject(event.previousSnapshot) }.getOrNull()
                val next = runCatching { org.json.JSONObject(event.nextSnapshot) }.getOrNull()
                val previousLabel = listOf(
                    previous?.optString("delivery_district").orEmpty(),
                    previous?.optString("delivery_area").orEmpty(),
                    previous?.optString("delivery_postal_code").orEmpty()
                ).filter(String::isNotBlank).joinToString(" • ").ifBlank { "—" }
                val nextLabel = listOf(
                    next?.optString("delivery_district").orEmpty(),
                    next?.optString("delivery_area").orEmpty(),
                    next?.optString("delivery_postal_code").orEmpty()
                ).filter(String::isNotBlank).joinToString(" • ").ifBlank { "—" }
                line(context.getString(R.string.own_order_detail_destination_audit, event.createdAt),
                    previousLabel + " → " + nextLabel + "\n" + event.reason)
            }
            if (detail.notes.isNotBlank()) line(context.getString(R.string.own_order_detail_note), detail.notes)
            line(context.getString(R.string.own_order_detail_created_at), detail.createdAt)
            line(context.getString(R.string.own_order_detail_updated_at), detail.updatedAt)
        }

        section(context.getString(R.string.own_order_detail_products_snapshot))
        if (detail.items.isEmpty()) {
            content.addView(text(context.getString(R.string.own_order_detail_no_items), 12f, WARNING), spaced())
        } else {
            detail.items.forEach { item ->
                cardSection {
                    line(item.productTitle, context.getString(R.string.own_order_detail_quantity_multiplication, item.quantity))
                    line(context.getString(R.string.own_order_detail_unit_price), money(item.unitPrice))
                    line(context.getString(R.string.own_order_detail_line_total), money(item.lineTotal))
                    line(context.getString(R.string.own_order_detail_label_product_reference), item.productId)
                }
            }
        }

        section(context.getString(R.string.own_order_detail_financial_summary))
        cardSection {
            line(context.getString(R.string.own_order_detail_label_subtotal), money(detail.subtotal))
            line(context.getString(R.string.own_order_detail_label_discount), money(detail.discount))
            line(context.getString(R.string.own_order_detail_label_tax), money(detail.tax))
            line(context.getString(R.string.own_order_detail_label_delivery_charge), money(detail.deliveryCharge))
            line(context.getString(R.string.own_order_detail_label_payable), money(detail.payableAmount))
            line(context.getString(R.string.own_order_detail_label_order_total_snapshot), money(detail.totalAmount))
            line(context.getString(R.string.own_order_detail_label_payment_method), detail.paymentMethod)
            line(context.getString(R.string.own_order_detail_label_payment_collection), context.getString(R.string.own_order_detail_payment_not_confirmed))
        }

        if (detail.cancellation.cancelled) {
            section(context.getString(R.string.own_order_detail_cancellation_recovery))
            cardSection {
                line(context.getString(R.string.own_order_detail_label_cancelled_from), detail.cancellation.fromStatus)
                line(context.getString(R.string.own_order_detail_label_reason), detail.cancellation.reason)
                line(context.getString(R.string.own_order_detail_label_released_reservations), detail.cancellation.releasedReservationCount.toString())
                line(context.getString(R.string.own_order_detail_label_expired_reservations), detail.cancellation.expiredReservationCount.toString())
                line(context.getString(R.string.own_order_detail_label_cancelled_at), detail.cancellation.createdAt)
                if (detail.cancellation.actorId.isNotBlank()) {
                    line(context.getString(R.string.own_order_detail_label_actor), "…${detail.cancellation.actorId.takeLast(6)}")
                }
            }
        }

        section(context.getString(R.string.own_order_detail_lifecycle))
        cardSection {
            line(context.getString(R.string.own_order_detail_label_canonical_status), detail.lifecycle.status)
            line(context.getString(R.string.own_order_detail_label_version), detail.lifecycle.version.toString())
            detail.lifecycle.events.forEach { event ->
                line(
                    context.getString(R.string.own_order_detail_lifecycle_event_format, event.fromStatus.ifBlank { context.getString(R.string.own_order_detail_lifecycle_start) }, event.toStatus, event.version),
                    "${event.createdAt}\n${event.reason}" +
                        event.actorId.takeLast(6).takeIf(String::isNotBlank)?.let { "\n${context.getString(R.string.own_order_detail_label_actor)} …$it" }.orEmpty()
                )
            }
        }

        section(context.getString(R.string.own_order_detail_section_stock_reservation))
        if (detail.stock.stock.isEmpty()) {
            content.addView(text(context.getString(R.string.own_order_detail_no_stock_projection), 12f, MUTED), spaced())
        } else {
            detail.stock.stock.forEach { stock ->
                cardSection {
                    line(stock.productTitle, context.getString(R.string.own_order_detail_stock_on_hand, stock.onHand))
                    line(context.getString(R.string.own_order_detail_reserved), stock.reserved.toString())
                    line(context.getString(R.string.own_order_detail_available), stock.available.toString())
                }
            }
        }
        detail.stock.reservations.forEach { reservation ->
            cardSection {
                line(reservation.productTitle, context.getString(R.string.own_order_detail_quantity_multiplication, reservation.quantity))
                line(context.getString(R.string.own_order_detail_reservation_status), reservation.status)
                line(context.getString(R.string.own_order_detail_expiry), reservation.expiresAt)
                line(context.getString(R.string.own_order_detail_created), reservation.createdAt)
            }
        }
        detail.stock.events.forEach { event ->
            content.addView(text(
                context.getString(R.string.own_order_detail_event_quantity, event.eventType, event.quantity, event.createdAt) +
                    event.reason.takeIf(String::isNotBlank)?.let { context.getString(R.string.own_order_detail_event_reason_suffix, it) }.orEmpty(),
                11f, MUTED
            ), spaced())
        }

        section(context.getString(R.string.own_order_detail_fulfilment))
        val fulfilment = detail.fulfilment
        val fulfilmentBusy = state.fulfilmentActionOrderId == orderId
        val canEditFulfilment = !fulfilmentBusy && detail.lifecycle.status == "processing"
        lineInline(context.getString(R.string.own_order_detail_label_workflow_phase), fulfilment.phase)
        lineInline(context.getString(R.string.own_order_detail_label_fulfilment_version), fulfilment.version.toString())
        if (fulfilment.phase == "not_started") {
            content.addView(button(context.getString(R.string.own_order_detail_start_picking)) {
                actions.startPicking(orderId)
            }.apply {
                isEnabled = canEditFulfilment
            }, spaced())
            if (detail.lifecycle.status != "processing") {
                content.addView(text(
                    context.getString(R.string.own_order_detail_picking_precondition),
                    11f, MUTED
                ), spaced())
            }
        } else {
            fulfilment.items.forEach { item ->
                cardSection {
                    line(item.productTitle, context.getString(R.string.own_order_detail_label_ordered_picked, item.expectedQuantity, item.pickedQuantity))
                    line(context.getString(R.string.own_order_detail_label_qc), item.qcStatus)
                    if (item.qcNote.isNotBlank()) line(context.getString(R.string.own_order_detail_label_qc_note), item.qcNote)
                    addView(button(context.getString(R.string.own_order_detail_update_picked)) {
                        requestPickedQuantity(item.orderItemId, item.pickedQuantity)
                    }.apply { isEnabled = canEditFulfilment && fulfilment.phase in listOf("picking", "packing", "qc_failed") })
                }
            }
            content.addView(text(context.getString(R.string.own_order_detail_pack_checklist), 14f, INK, true), spaced())
            fulfilment.checks.forEach { check ->
                val checkbox = android.widget.CheckBox(context).apply {
                    text = check.label + if (check.required) context.getString(R.string.own_order_detail_required_marker) else ""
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
                content.addView(button(context.getString(R.string.own_order_detail_qc_pass)) {
                    requestQc(true)
                }.apply { isEnabled = canEditFulfilment })
                content.addView(button(context.getString(R.string.own_order_detail_qc_fail)) {
                    requestQc(false)
                }.apply { isEnabled = !fulfilmentBusy })
            }
            if (fulfilment.phase == "qc_passed") {
                content.addView(text(
                    context.getString(R.string.own_order_detail_picked_complete),
                    12f, SUCCESS
                ), spaced())
                content.addView(button(context.getString(R.string.own_order_detail_packing_complete)) {
                    requestPackingCompletion()
                }.apply {
                    isEnabled = !fulfilmentBusy && detail.lifecycle.status == "processing"
                }, spaced())
            }
            fulfilment.events.forEach { event ->
                content.addView(text(
                    context.getString(R.string.own_order_detail_event, event.eventType, event.createdAt) +
                        event.reason.takeIf(String::isNotBlank)?.let { "\n${it}" }.orEmpty(),
                    11f, MUTED
                ), spaced())
            }
        }

        section(context.getString(R.string.own_order_detail_shipment))
        val shipment = detail.shipment.shipment
        val shipmentBusy = state.shipmentActionOrderId == orderId
        when {
            shipment == null -> {
                content.addView(text(
                    context.getString(R.string.own_order_detail_shipment_missing),
                    12f, MUTED
                ), spaced())
                content.addView(button(context.getString(R.string.own_order_detail_assign_carrier)) {
                    requestShipmentDraft(detail)
                }.apply { isEnabled = !shipmentBusy && detail.lifecycle.status == "packed" }, spaced())
            }
            else -> {
                cardSection {
                    line(context.getString(R.string.own_order_detail_label_carrier), "${shipment.carrierName} • ${shipment.carrierType}")
                    if (shipment.carrierContact.isNotBlank()) line(context.getString(R.string.own_order_detail_carrier_contact_label), shipment.carrierContact)
                    if (shipment.trackingReference.isNotBlank()) line(context.getString(R.string.own_order_detail_tracking_reference_label), shipment.trackingReference)
                    if (shipment.trackingUrl.isNotBlank()) line(context.getString(R.string.own_order_detail_tracking_url_label), shipment.trackingUrl)
                    line(context.getString(R.string.own_order_detail_shipment_status), shipment.status)
                    line(context.getString(R.string.own_order_detail_shipment_version), shipment.version.toString())
                    if (shipment.dispatchedAt.isNotBlank()) line(context.getString(R.string.own_order_detail_dispatched_at), shipment.dispatchedAt)
                    if (shipment.dispatchEvidenceReference.isNotBlank()) {
                        line(context.getString(R.string.own_order_detail_dispatch_evidence_reference_label), shipment.dispatchEvidenceReference)
                    }
                    if (shipment.dispatchNote.isNotBlank()) line(context.getString(R.string.own_order_detail_dispatch_note), shipment.dispatchNote)
                    if (detail.shipment.packages.size > 1) {
                        val deliveredCount = detail.shipment.packages.count { it.status == "delivered" }
                        val returnedCount = detail.shipment.packages.count { it.status == "returned_to_origin" }
                        content.addView(text(
                            context.getString(R.string.own_order_detail_package_progress,
                                deliveredCount, returnedCount,
                                detail.shipment.packages.size - deliveredCount - returnedCount,
                                detail.shipment.packages.size),
                            12f, INK, true
                        ), spaced())
                    }
                    detail.shipment.packages.forEach { packageItem ->
                        packageItem.items.forEach { item ->
                            content.addView(text(
                                context.getString(R.string.own_order_detail_package_content_line,
                                    item.productTitle, item.quantity),
                                11f, MUTED
                            ), spaced())
                        }
                        if (shipment.status == "prepared") {
                            content.addView(button(context.getString(R.string.own_order_detail_package_contents)) {
                                requestPackageContents(detail, packageItem, shipment.version)
                            }.apply { isEnabled = !shipmentBusy }, spaced())
                        }
                        line(
                            context.getString(R.string.own_order_detail_package_line,
                                packageItem.packageNumber, packageItem.packageLabel,
                                packageItem.trackingReference.ifBlank { "—" }, packageItem.status),
                            listOfNotNull(
                                packageItem.weightGrams?.let { it.toString() + " g" },
                                packageItem.lengthMm?.let {
                                    it.toString() + "×" + (packageItem.widthMm ?: 0) + "×" +
                                        (packageItem.heightMm ?: 0) + " mm"
                                }
                            ).joinToString(" • ")
                        )
                        if (shipment.status in setOf("dispatched", "partially_delivered")) {
                            content.addView(button(context.getString(R.string.own_order_detail_package_tracking_update)) {
                                requestPackageTrackingEvent(packageItem)
                            }.apply { isEnabled = !shipmentBusy }, spaced())
                        }
                        packageItem.attempts.forEach { attempt ->
                            content.addView(text(
                                context.getString(R.string.own_order_detail_package_attempt,
                                    attempt.attemptNumber, attempt.outcome, attempt.attemptedAt) +
                                    "\n" + attempt.reason +
                                    attempt.evidenceReference.takeIf(String::isNotBlank)?.let {
                                        "\n" + context.getString(R.string.own_order_detail_package_attempt_evidence, it)
                                    }.orEmpty(),
                                11f, MUTED
                            ), spaced())
                        }
                        if (detail.shipment.packages.size > 1 && packageItem.status == "dispatched" &&
                            shipment.status in setOf("dispatched", "partially_delivered")) {
                            content.addView(button(context.getString(R.string.own_order_detail_package_delivery_attempt)) {
                                requestPackageDeliveryAttempt(packageItem)
                            }.apply { isEnabled = !shipmentBusy }, spaced())
                        }
                    }
                    if (shipment.carrierType == "courier" && shipment.quotedDeliveryTotal != null) {
                        line(context.getString(R.string.own_order_detail_customer_delivery_quote),
                            (shipment.quotedDeliveryFee ?: java.math.BigDecimal.ZERO).toPlainString() + " + " +
                                (shipment.quotedRemoteAreaSurcharge ?: java.math.BigDecimal.ZERO).toPlainString() +
                                " = " + shipment.quotedDeliveryTotal.toPlainString())
                        line(context.getString(R.string.own_order_detail_customer_consent),
                            shipment.customerConsentChannel + " • " + shipment.customerConsentReference +
                                " • " + shipment.customerConsentedAt)
                    }
                    if (shipment.carrierType == "courier" && shipment.courierCoverageSnapshot.isNotBlank()) {
                        val coverageSnapshot = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
                        if (coverageSnapshot != null) {
                            line(context.getString(R.string.own_order_detail_courier_snapshot),
                                coverageSnapshot.optString("district") + " • " +
                                    coverageSnapshot.optString("area") + " • " +
                                    coverageSnapshot.optString("delivery_fee") + " " +
                                    coverageSnapshot.optString("currency_code") + " + remote " +
                                    coverageSnapshot.optString("remote_area_surcharge") + " • COD " +
                                    coverageSnapshot.optString("cod_fixed_fee") + " + " +
                                    coverageSnapshot.optString("cod_percentage") + "% • SLA " +
                                    coverageSnapshot.optInt("minimum_sla_days") + "–" +
                                    coverageSnapshot.optInt("maximum_sla_days") + " days")
                        }
                    }
                }
                if (shipment.status == "prepared") {
                    val binStockConsumed = detail.stock.reservations.isNotEmpty() &&
                        detail.stock.reservations.all { it.status == "consumed" }
                    if (!binStockConsumed) {
                        content.addView(text(
                            context.getString(R.string.own_order_detail_dispatch_requires_bin_consumption),
                            12f, DANGER
                        ), spaced())
                    }
                    content.addView(button(context.getString(R.string.own_order_detail_edit_shipment)) {
                        requestShipmentDraft(detail)
                    }.apply { isEnabled = !shipmentBusy && detail.lifecycle.status == "packed" }, spaced())
                    content.addView(button(context.getString(R.string.own_order_detail_confirm_dispatch)) {
                        requestDispatch()
                    }.apply { isEnabled = !shipmentBusy && detail.lifecycle.status == "packed" && binStockConsumed }, spaced())
                }
            }
        }
        detail.shipment.events.forEach { event ->
            content.addView(text(
                context.getString(R.string.own_order_detail_event, event.eventType, event.createdAt) +
                    event.actorId.takeLast(6).takeIf(String::isNotBlank)?.let { context.getString(R.string.own_order_detail_event_actor_suffix, it) }.orEmpty() +
                    event.reason.takeIf(String::isNotBlank)?.let { context.getString(R.string.own_order_detail_event_reason_suffix, it) }.orEmpty(),
                11f, MUTED
            ), spaced())
        }
        if (shipment != null && shipment.status in setOf("prepared", "dispatched")) {
            content.addView(button(context.getString(R.string.own_order_detail_record_tracking_event)) {
                requestTrackingEvent()
            }.apply { isEnabled = !shipmentBusy }, spaced())
        }
        if (detail.shipment.trackingEvents.isNotEmpty()) {
            content.addView(text(context.getString(R.string.own_order_detail_tracking_timeline), 13f, INK), spaced())
            detail.shipment.trackingEvents.forEach { event ->
                val packagePrefix = event.packageNumber?.let {
                    context.getString(R.string.own_order_detail_tracking_package_prefix, it, event.packageLabel) + " • "
                }.orEmpty()
                content.addView(text(
                    packagePrefix + context.getString(R.string.own_order_detail_tracking_event,
                        event.eventType.replace('_', ' '), event.occurredAt, event.source) +
                        event.eventLocation.takeIf(String::isNotBlank)?.let {
                            context.getString(R.string.own_order_detail_tracking_location, it)
                        }.orEmpty() +
                        event.description.takeIf(String::isNotBlank)?.let {
                            context.getString(R.string.own_order_detail_tracking_description, it)
                        }.orEmpty(),
                    11f, MUTED
                ), spaced())
            }
        }
        detail.shipment.courierClaims.forEach { claim ->
            cardSection {
                line(claim.claimCode + " • " + claim.claimType.replace('_', ' '), claim.status)
                line(context.getString(R.string.own_order_detail_claim_requested),
                    claim.requestedAmount.toPlainString() + " " + claim.currencyCode)
                claim.approvedAmount?.let {
                    line(context.getString(R.string.own_order_detail_claim_approved), it.toPlainString() + " " + claim.currencyCode)
                }
                line(context.getString(R.string.own_order_detail_claim_recovered),
                    claim.recoveredAmount.toPlainString() + " " + claim.currencyCode)
                line(context.getString(R.string.own_order_detail_claim_reason), claim.reason)
                claim.evidence.forEach { evidence ->
                    line(context.getString(R.string.own_order_detail_claim_evidence), evidence.fileName)
                }
                claim.events.forEach { event ->
                    line(event.eventType.replace('_', ' ') + " • " + event.createdAt, event.reason)
                }
            }
            when (claim.status) {
                "submitted" -> content.addView(button(context.getString(R.string.own_order_detail_claim_review)) {
                    requestCourierClaimDecision(claim, "under_review")
                }.apply { isEnabled = !shipmentBusy }, spaced())
                "under_review" -> if (canManageFinance) {
                    content.addView(button(context.getString(R.string.own_order_detail_claim_approve)) {
                        requestCourierClaimDecision(claim, "approved")
                    }.apply { isEnabled = !shipmentBusy }, spaced())
                    content.addView(button(context.getString(R.string.own_order_detail_claim_reject)) {
                        requestCourierClaimDecision(claim, "rejected")
                    }.apply { isEnabled = !shipmentBusy }, spaced())
                }
                "approved", "partially_recovered" -> if (canManageFinance) {
                    content.addView(button(context.getString(R.string.own_order_detail_claim_record_recovery)) {
                        requestCourierClaimRecovery(claim)
                    }.apply { isEnabled = !shipmentBusy }, spaced())
                }
            }
        }
        val destinationLocked = shipment?.courierId?.isNotBlank() == true ||
            shipment?.status in setOf("dispatched", "delivered", "returned_to_origin")
        if (!destinationLocked) {
            content.addView(button(context.getString(R.string.own_order_detail_amend_destination)) {
                requestDestinationAmendment(detail)
            }.apply { isEnabled = state.detailLoadingOrderId != orderId }, spaced())
        }
        if (shipment != null && shipment.carrierType == "courier" && shipment.status == "prepared") {
            content.addView(button(context.getString(R.string.own_order_detail_add_package)) {
                requestAddShipmentPackage(shipment.version)
            }.apply { isEnabled = !shipmentBusy }, spaced())
        }
        if (shipment != null && shipment.carrierType == "courier" &&
            shipment.status in setOf("dispatched", "partially_delivered", "delivered", "returned_to_origin")) {
            content.addView(button(context.getString(R.string.own_order_detail_claim_create)) {
                requestCourierClaim(detail, state)
            }.apply { isEnabled = !shipmentBusy }, spaced())
        }
        if (shipment?.status == "dispatched" && detail.shipment.packages.size <= 1) {
            content.addView(button(context.getString(R.string.own_order_detail_delivery_attempt)) {
                requestDeliveryAttempt()
            }.apply { isEnabled = !shipmentBusy }, spaced())
        }
        if (shipment?.status == "returned_to_origin") {
            content.addView(text(
                context.getString(R.string.own_order_detail_return_to_origin),
                12f, WARNING
            ), spaced())
        }
        section(context.getString(R.string.own_order_pod_evidence_title))
        if (state.attachmentLoadingOrderId == orderId) {
            content.addView(text(context.getString(R.string.own_order_pod_evidence_loading), 11f, MUTED), spaced())
        }
        state.attachmentErrors[orderId]?.let { content.addView(text(it, 11f, DANGER), spaced()) }
        val orderEvidence = state.orderAttachments[orderId].orEmpty()
        if (orderEvidence.isEmpty()) {
            content.addView(text(context.getString(R.string.own_order_pod_evidence_empty), 11f, MUTED), spaced())
        }
        orderEvidence.forEach { attachment ->
            content.addView(text(
                "\${attachment.fileName} • \${attachment.mimeType} • \${attachment.byteSize} bytes\nAttachment ID: \${attachment.id}",
                11f, MUTED
            ), spaced())
            content.addView(button(if (selectedPodAttachmentId == attachment.id) context.getString(R.string.own_order_pod_evidence_selected) else context.getString(R.string.own_order_pod_evidence_select)) {
                selectedPodAttachmentId = attachment.id
            }, spaced())
            state.attachmentDownloadErrors[attachment.id]?.let {
                content.addView(text(it, 11f, DANGER), spaced())
            }
            content.addView(button(context.getString(R.string.own_order_pod_evidence_preview)) {
                if (attachment.byteSize > MAX_PREVIEW_BYTES) {
                    showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
                } else {
                    actions.previewOrderAttachment(attachment.id, ::showAttachmentPreview)
                }
            }, spaced())
            content.addView(button(context.getString(R.string.own_order_pod_evidence_download)) {
                actions.downloadOrderAttachment(attachment.id)
            }, spaced())
        }
        detail.shipment.attempts.forEach { attempt ->
            cardSection {
                line(context.getString(R.string.own_order_detail_label_attempt_number, attempt.attemptNumber), attempt.outcome)
                line(context.getString(R.string.own_order_detail_attempted_at), attempt.attemptedAt)
                if (attempt.recipientName.isNotBlank()) line(context.getString(R.string.own_order_detail_receiver), attempt.recipientName)
                if (attempt.receiverPhone.isNotBlank()) line(context.getString(R.string.own_order_detail_receiver_phone_label), attempt.receiverPhone)
                if (attempt.evidenceReference.isNotBlank()) line(context.getString(R.string.own_order_detail_evidence_reference), attempt.evidenceReference)
                if (attempt.evidenceAttachmentId.isNotBlank()) line(context.getString(R.string.own_order_detail_private_evidence_attachment), attempt.evidenceAttachmentId)
                line(context.getString(R.string.own_order_detail_reason), attempt.reason)
                if (attempt.note.isNotBlank()) line(context.getString(R.string.own_order_detail_note), attempt.note)
                if (attempt.actorId.isNotBlank()) line(context.getString(R.string.own_order_detail_actor), "…${attempt.actorId.takeLast(6)}")
            }
        }

        section(context.getString(R.string.own_order_detail_stock_recovery))
        val recovery = detail.stockRecovery
        val outstandingRecovery = recovery.consumptions.filter { it.outstandingQuantity > 0 }
        if (recovery.consumptions.isEmpty()) {
            content.addView(text(
                context.getString(R.string.own_order_detail_no_consumed_stock),
                12f, MUTED
            ), spaced())
        }
        recovery.consumptions.forEach { consumed ->
            cardSection {
                line(consumed.productTitle, context.getString(R.string.own_order_detail_consumed_quantity, consumed.consumedQuantity))
                line(context.getString(R.string.own_order_detail_already_recovered), consumed.recoveredQuantity.toString())
                line(context.getString(R.string.own_order_detail_outstanding), consumed.outstandingQuantity.toString())
                line(context.getString(R.string.own_order_detail_original_unit_cost), money(consumed.unitCostSnapshot))
            }
        }
        recovery.receipts.forEach { receipt ->
            cardSection {
                line(context.getString(R.string.own_order_detail_receipt), "${receipt.source} • ${receipt.createdAt}")
                line(context.getString(R.string.own_order_detail_label_reason), receipt.reason)
                line(context.getString(R.string.own_order_detail_lines), receipt.items.size.toString())
                receipt.items.forEach { item ->
                    line(
                        item.productId,
                        context.getString(R.string.own_order_detail_label_received_accepted_rejected, item.receivedQuantity, item.acceptedQuantity, item.rejectedQuantity)
                    )
                    if (item.binId.isNotBlank()) {
                        line(context.getString(R.string.own_order_detail_recovery_bin_label), item.binId)
                    }
                    if (item.inventoryAdjustmentId.isNotBlank()) {
                        line(context.getString(R.string.own_order_detail_inventory_adjustment), item.inventoryAdjustmentId)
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
                requestStockRecovery(outstandingRecovery, recoverySource, state.activeBins)
            }.apply { isEnabled = state.recoveryActionOrderId != orderId }, spaced())
        } else if (outstandingRecovery.isNotEmpty()) {
            content.addView(text(
                context.getString(R.string.own_order_detail_stock_recovery_blocked),
                11f, MUTED
            ), spaced())
        }

        section(context.getString(R.string.own_order_detail_returns_refunds))
        val returns = detail.customerReturns
        if (detail.lifecycle.status == "delivered" && shipment?.status == "delivered") {
            content.addView(button(context.getString(R.string.own_order_detail_create_return)) {
                requestCustomerReturn(detail)
            }.apply { isEnabled = state.returnActionOrderId != orderId }, spaced())
        }
        returns.returns.forEach { returnReceipt ->
            cardSection {
                line(context.getString(R.string.own_order_detail_label_return_number, returnReceipt.returnId), returnReceipt.createdAt)
                line(context.getString(R.string.own_order_detail_label_reason), returnReceipt.reason)
                if (returnReceipt.evidenceReference.isNotBlank()) {
                    line(context.getString(R.string.own_order_detail_evidence_reference), returnReceipt.evidenceReference)
                }
                returnReceipt.items.forEach { line ->
                    line(
                        line.productTitle,
                        context.getString(R.string.own_order_detail_return_line_summary, line.returnedQuantity, line.acceptedQuantity?.toString() ?: context.getString(R.string.own_order_detail_qc_pending), line.rejectedQuantity?.toString() ?: "—")
                    )
                    if (line.qcReason.isNotBlank()) line(context.getString(R.string.own_order_detail_qc_reason), line.qcReason)
                }
            }
            val pendingQc = returnReceipt.items.filter { it.acceptedQuantity == null }
            if (pendingQc.isNotEmpty()) {
                content.addView(button(context.getString(R.string.own_order_detail_record_return_qc)) {
                    requestReturnQc(returnReceipt.returnId, pendingQc)
                }.apply { isEnabled = state.returnActionOrderId != orderId }, spaced())
            }
        }
        returns.events.forEach { event ->
            content.addView(text(
                context.getString(R.string.own_order_detail_event, event.eventType, event.createdAt) +
                    event.actorId.takeLast(6).takeIf(String::isNotBlank)?.let { context.getString(R.string.own_order_detail_event_actor_suffix, it) }.orEmpty() +
                    event.reason.takeIf(String::isNotBlank)?.let { context.getString(R.string.own_order_detail_event_reason_suffix, it) }.orEmpty(),
                11f, MUTED
            ), spaced())
        }
        if (canManageFinance) {
            section(context.getString(R.string.own_order_detail_collection_reconciliation))
            content.addView(button(context.getString(R.string.own_order_detail_record_collection)) {
                requestCustomerCollection()
            }.apply { isEnabled = state.collectionActionOrderId != orderId }, spaced())
            val eligibility = state.refundEligibility[orderId]
            if (eligibility == null) {
                content.addView(button(context.getString(R.string.own_order_detail_load_finance)) {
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
                    line(context.getString(R.string.own_order_detail_actual_collected), money(collected))
                    line(context.getString(R.string.own_order_detail_actual_refunds), money(refunded))
                    line(context.getString(R.string.own_order_detail_net_collected), money(netCollected))
                    line(context.getString(R.string.own_order_detail_payable_snapshot), money(detail.payableAmount))
                    line(context.getString(R.string.own_order_detail_outstanding_due), context.getString(R.string.own_order_detail_outstanding_due_note))
                }
                if (eligibility.collections.isEmpty()) {
                    content.addView(text(
                        context.getString(R.string.own_order_detail_no_collection),
                        12f, MUTED
                    ), spaced())
                }
                eligibility.collections.forEach { collection ->
                    cardSection {
                        line(context.getString(R.string.own_order_detail_label_collection_number, collection.collectionId), money(collection.amountCollected))
                        line(context.getString(R.string.own_order_detail_label_method_channel_received), "${collection.method} • ${collection.paymentChannel.ifBlank { "Unclassified" }} • ${collection.receivedAt}")
                        if (collection.transactionReference.isNotBlank()) {
                            line(context.getString(R.string.own_order_detail_label_transaction_reference), collection.transactionReference)
                        }
                        line(context.getString(R.string.own_order_detail_refunded), money(collection.refundedAmount))
                        line(context.getString(R.string.own_order_detail_refundable_balance), money(collection.refundableBalance))
                    }
                    val eligibleReturns = returns.returns.filter { receipt ->
                        receipt.items.any { (it.acceptedQuantity ?: 0) > 0 } &&
                            receipt.items.all { it.acceptedQuantity != null }
                    }
                    if (collection.refundableBalance > java.math.BigDecimal.ZERO) {
                        eligibleReturns.forEach { receipt ->
                            content.addView(button(context.getString(R.string.own_order_detail_return_receipt, receipt.returnId.takeLast(8))) {
                                requestCustomerRefund(receipt.returnId, collection.collectionId)
                            }.apply { isEnabled = state.refundActionOrderId != orderId }, spaced())
                        }
                    }
                }
                eligibility.refunds.forEach { refund ->
                    content.addView(text(
                        context.getString(R.string.own_order_detail_refund_line, money(refund.amount), refund.method, refund.paymentChannel, refund.processedAt, refund.transactionReference),
                        11f, MUTED
                    ), spaced())
                }
            }
            state.refundEligibilityErrors[orderId]?.let {
                content.addView(text(context.getString(R.string.own_order_detail_finance_error, it), 11f, DANGER), spaced())
            }
            state.refundActionMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
            state.refundActionError?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        state.collectionActionMessage?.let { content.addView(text(it, 12f, SUCCESS), spaced()) }
        state.collectionActionError?.let { content.addView(text(it, 12f, DANGER), spaced()) }
        }

        section(context.getString(R.string.own_order_detail_operations))
        val busy = state.stockOperationOrderId == orderId ||
            state.lifecycleActionOrderId == orderId || state.detailLoadingOrderId == orderId ||
            fulfilmentBusy || shipmentBusy || state.cancellationActionOrderId == orderId ||
            state.recoveryActionOrderId == orderId
        content.addView(button(context.getString(R.string.own_order_detail_stock_reservation)) {
            AlertDialog.Builder(context)
                .setTitle(context.getString(R.string.own_order_detail_reservation_title))
                .setMessage(context.getString(R.string.own_order_detail_reservation_message))
                .setNegativeButton(context.getString(R.string.common_cancel), null)
                .setPositiveButton(context.getString(R.string.own_order_detail_create_reservation)) { _, _ -> actions.reserveStock(orderId) }
                .show()
        }.apply {
            isEnabled = !busy && detail.items.isNotEmpty() &&
                detail.lifecycle.status in listOf("pending", "confirmed", "processing", "packed")
        })
        content.addView(button(context.getString(R.string.own_order_detail_release_reservation)) {
            requestReason(context.getString(R.string.own_order_detail_release_reservation_title), context.getString(R.string.own_order_detail_release_reservation_hint)) { actions.releaseStock(orderId, it) }
        }.apply { isEnabled = !busy && detail.stock.reservations.any { it.status == "active" } })
        if (canManageProducts) {
            content.addView(button(context.getString(R.string.own_order_detail_consume_reservation)) {
                showConsumeStockDialog(detail, state.activeBins)
            }.apply {
                isEnabled = !busy && !state.activeBinsLoading && state.activeBins.isNotEmpty() &&
                    detail.stock.reservations.any { it.status == "active" }
            })
            if (state.activeBins.isEmpty() && detail.stock.reservations.any { it.status == "active" }) {
                content.addView(text(
                    state.activeBinsError ?: context.getString(R.string.own_order_detail_bin_required),
                    12f, DANGER
                ), spaced())
            }
        }

        if (detail.lifecycle.status in listOf("pending", "confirmed", "processing", "packed")) {
            content.addView(button(context.getString(R.string.own_order_detail_cancel_order)) {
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
            content.addView(button(context.getString(R.string.own_order_detail_status_transition, next.replaceFirstChar { it.uppercase() })) {
                requestReason(
                    context.getString(R.string.own_order_detail_status_transition_title),
                    context.getString(R.string.own_order_detail_status_transition_reason)
                ) { actions.transitionStatus(orderId, next, it) }
            }.apply { isEnabled = !busy })
        }
        content.addView(button(context.getString(R.string.own_order_detail_refresh)) { actions.reload(orderId) }.apply {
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
                hint = context.getString(R.string.own_order_detail_return_item_quantity_hint, item.productTitle, remaining)
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText("0")
                isEnabled = remaining > 0
            }
            panel.addView(quantity, spaced())
            ReturnIntakeEditor(item.orderItemId, remaining, quantity)
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_return_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_return_evidence_hint)
        }
        panel.addView(reason, spaced())
        panel.addView(evidence, spaced())
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_return_title))
            .setMessage(context.getString(R.string.own_order_detail_return_policy))
            .setView(scroll)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_save_return)) { _, _ ->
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
                        .setMessage(context.getString(R.string.own_order_detail_return_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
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
                hint = context.getString(R.string.own_order_detail_accepted_item_quantity_hint, line.productTitle)
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText("0")
            }
            val rejected = EditText(context).apply {
                hint = context.getString(R.string.own_order_detail_rejected_item_quantity_hint, line.returnedQuantity)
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
            val reason = EditText(context).apply { hint = context.getString(R.string.own_order_detail_qc_reason_hint) }
            panel.addView(text(
                context.getString(R.string.own_order_detail_return_line_format, line.productTitle, line.returnedQuantity),
                12f, INK, true
            ), spaced())
            listOf(accepted, rejected, condition, reason).forEach { panel.addView(it, spaced()) }
            ReturnQcEditor(line.returnItemId, line.returnedQuantity, accepted, rejected, condition, reason)
        }
        val scroll = ScrollView(context).apply { addView(panel) }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_return_qc_title))
            .setMessage(context.getString(R.string.own_order_detail_return_qc_policy))
            .setView(scroll)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_save_qc)) { _, _ ->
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
                        .setMessage(context.getString(R.string.own_order_detail_return_qc_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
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
            hint = context.getString(R.string.own_order_detail_actual_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val method = EditText(context).apply { hint = context.getString(R.string.own_order_detail_payment_method_hint) }
        val reference = EditText(context).apply { hint = context.getString(R.string.own_order_detail_transaction_reference_hint) }
        val note = EditText(context).apply { hint = context.getString(R.string.own_order_detail_collection_note_hint) }
        listOf(text(context.getString(R.string.own_order_detail_payment_channel), 12f, MUTED), channel, amount, method, reference, note).forEach { panel.addView(it, spaced()) }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_record_collection))
            .setMessage(context.getString(R.string.own_order_detail_collection_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_save_collection)) { _, _ ->
                val amountText = amount.text?.toString().orEmpty().trim()
                val methodText = method.text?.toString().orEmpty().trim()
                val parsed = runCatching { java.math.BigDecimal(amountText) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    parsed.scale() > 2 || methodText.isBlank()
                ) {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_collection_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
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
        val amount = field(context.getString(R.string.own_order_detail_refund_amount))
        amount.inputType = android.text.InputType.TYPE_CLASS_NUMBER or
            android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        val channels = listOf("cash", "cod_cash", "cod_courier", "bank", "mobile_wallet", "card", "other")
        val channel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, channels)
        }
        val method = field(context.getString(R.string.own_order_detail_refund_method))
        val reference = field(context.getString(R.string.own_order_detail_refund_reference))
        val reason = field(context.getString(R.string.own_order_detail_refund_reason))
        listOf(text(context.getString(R.string.own_order_detail_refund_channel), 12f, MUTED), channel, amount, method, reference, reason).forEach { panel.addView(it, spaced()) }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_refund_record))
            .setMessage(context.getString(R.string.own_order_detail_refund_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_save_actual_refund)) { _, _ ->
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
                        .setMessage(context.getString(R.string.own_order_detail_refund_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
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
        source: String,
        activeBins: List<OwnActiveBinOption>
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
                hint = context.getString(R.string.own_order_detail_stock_received_quantity_hint, link.outstandingQuantity)
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText(link.outstandingQuantity.toString())
            }
            val accepted = EditText(context).apply {
                hint = context.getString(R.string.own_order_detail_qc_accepted_default_hint)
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
            val note = EditText(context).apply { hint = context.getString(R.string.own_order_detail_qc_note_hint) }
            val selectedBin = arrayOfNulls<String>(1)
            val binPicker = TextView(context).apply {
                text = if (activeBins.isEmpty()) context.getString(R.string.own_order_detail_recovery_bin_no_active)
                    else context.getString(R.string.own_order_detail_recovery_bin_select)
                textSize = 13f
                setTextColor(INK)
                setPadding(dp(10), dp(12), dp(10), dp(12))
                setBackground(GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                isEnabled = activeBins.isNotEmpty()
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_recovery_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBin[0] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            row.addView(text(
                context.getString(R.string.own_order_detail_return_link_format, link.productTitle, link.outstandingQuantity, money(link.unitCostSnapshot)),
                12f, INK, true
            ))
            row.addView(received)
            row.addView(accepted)
            row.addView(text(context.getString(R.string.own_order_detail_condition), 11f, MUTED))
            row.addView(condition)
            row.addView(text(context.getString(R.string.own_order_detail_recovery_bin_notice), 11f, MUTED))
            row.addView(binPicker)
            row.addView(note)
            panel.addView(row, spaced())
            RecoveryEditor(link.consumptionLinkId, received, accepted, condition, note, binPicker, selectedBin)
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_receiving_qc_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(if (source in listOf("return_to_origin", "customer_return")) R.string.own_order_detail_return_evidence_required else R.string.own_order_detail_evidence_optional)
        }
        panel.addView(text(
            context.getString(R.string.own_order_detail_stock_return_note),
            12f, MUTED
        ), spaced())
        panel.addView(reason)
        panel.addView(evidence)
        val scroll = ScrollView(context).apply { addView(panel) }
        val dialog = AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_stock_receiving_title))
            .setMessage(context.getString(R.string.own_order_detail_stock_recovery_source_message, source))
            .setView(scroll)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_save_stock_receipt), null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val lines = editors.mapNotNull { editor ->
                    val receivedQty = editor.received.text?.toString()?.toIntOrNull() ?: return@mapNotNull null
                    val acceptedQty = editor.accepted.text?.toString()?.toIntOrNull() ?: return@mapNotNull null
                    if (receivedQty < 0 || acceptedQty < 0 || acceptedQty > receivedQty) {
                        return@mapNotNull null
                    }
                    val binId = if (acceptedQty > 0) editor.selectedBin[0] else null
                    OwnOrderStockRecoveryLineRequest(
                        consumptionLinkId = editor.linkId,
                        receivedQuantity = receivedQty,
                        acceptedQuantity = acceptedQty,
                        condition = editor.condition.selectedItem?.toString().orEmpty(),
                        note = editor.note.text?.toString().orEmpty().trim(),
                        binId = binId
                    )
                }
                val reasonText = reason.text?.toString().orEmpty().trim()
                val evidenceText = evidence.text?.toString().orEmpty().trim()
                val missingBin = editors.any { editor ->
                    val acceptedQty = editor.accepted.text?.toString()?.toIntOrNull() ?: 0
                    acceptedQty > 0 && editor.selectedBin[0].isNullOrBlank()
                }
                if (lines.size != editors.size || reasonText.isBlank() ||
                    (source in listOf("return_to_origin", "customer_return") && evidenceText.isBlank()) ||
                    missingBin
                ) {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(
                            if (missingBin) R.string.own_order_detail_recovery_bin_required
                            else R.string.own_order_detail_stock_qc_validation
                        ))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                    return@setOnClickListener
                }
                actions.receiveStockRecovery(orderId, source, reasonText, evidenceText, lines)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.94f).toInt(), -2)
    }

    private data class RecoveryEditor(
        val linkId: String,
        val received: EditText,
        val accepted: EditText,
        val condition: android.widget.Spinner,
        val note: EditText,
        val binPicker: TextView,
        val selectedBin: Array<String?>
    )

    private fun requestCancellation() {
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_cancellation_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_cancel_title))
            .setMessage(context.getString(R.string.own_order_detail_cancel_policy))
            .setView(reason)
            .setNegativeButton(context.getString(R.string.common_back), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_confirm_cancel)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) actions.cancelOrder(orderId, value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_cancel_reason))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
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
        val recipient = field(context.getString(R.string.own_order_detail_receiver_name))
        val phone = field(context.getString(R.string.own_order_detail_receiver_phone))
        val evidence = field(context.getString(R.string.own_order_pod_evidence_input_hint)).apply { setText(selectedPodAttachmentId.orEmpty()) }
        val note = field(context.getString(R.string.own_order_detail_delivery_note))
        val reason = field(context.getString(R.string.own_order_detail_attempt_reason))
        listOf(outcome, recipient, phone, evidence, note, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_delivery_attempt_title))
            .setMessage(context.getString(R.string.own_order_pod_evidence_dialog_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_save_attempt)) { _, _ ->
                val reasonText = reason.text?.toString().orEmpty().trim()
                val recipientText = recipient.text?.toString().orEmpty().trim()
                val evidenceText = evidence.text?.toString().orEmpty().trim()
                if (reasonText.isBlank()) {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_attempt_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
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

    private fun requestPackageContents(
        detail: OwnOrderDetail,
        packageItem: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackage,
        expectedShipmentVersion: Long
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val quantities = linkedMapOf<String, EditText>()
        detail.items.forEach { item ->
            panel.addView(text(
                item.productTitle + " • Ordered " + item.quantity,
                12f, INK, true
            ))
            val current = packageItem.items.firstOrNull { it.orderItemId == item.orderItemId }?.quantity ?: 0
            val quantity = EditText(context).apply {
                hint = context.getString(R.string.own_order_detail_package_content_quantity)
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                setText(current.toString())
            }
            quantities[item.orderItemId] = quantity
            panel.addView(quantity, spaced())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_package_content_reason)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(reason, spaced())
        AlertDialog.Builder(context).setTitle(
            context.getString(R.string.own_order_detail_package_contents) + " • " + packageItem.packageLabel
        ).setMessage(R.string.own_order_detail_package_contents_policy)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val allocations = quantities.mapNotNull { (itemId, input) ->
                    val value = input.text.toString().trim().toIntOrNull() ?: 0
                    if (value > 0) com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageContentDraft(
                        itemId, value
                    ) else null
                }
                val reasonValue = reason.text.toString().trim()
                if (allocations.isEmpty() || reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_contents_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.setShipmentPackageContents(orderId, packageItem.packageId, allocations, reasonValue)
            }.show()
    }

    private fun requestPackageDeliveryAttempt(
        packageItem: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackage
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val outcome = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("delivered", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin")
            )
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val recipient = field(R.string.own_order_detail_package_attempt_recipient)
        val phone = field(R.string.own_order_detail_package_attempt_phone).apply {
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        val evidence = field(R.string.own_order_detail_package_attempt_evidence_hint)
        val note = field(R.string.own_order_detail_package_attempt_note)
        val reason = field(R.string.own_order_detail_package_attempt_reason).apply { minLines = 2 }
        listOf(outcome, recipient, phone, evidence, note, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(
            context.getString(R.string.own_order_detail_package_delivery_attempt) + " • " + packageItem.packageLabel
        ).setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val selected = outcome.selectedItem?.toString().orEmpty()
                val recipientValue = recipient.text.toString().trim()
                val evidenceValue = evidence.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (reasonValue.isBlank() ||
                    (selected == "delivered" && (recipientValue.isBlank() || evidenceValue.isBlank()))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_attempt_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordPackageDeliveryAttempt(
                    orderId, packageItem.packageId, packageItem.version, selected,
                    recipientValue, phone.text.toString(), evidenceValue,
                    note.text.toString(), reasonValue
                )
            }.show()
    }

    private fun requestPackageTrackingEvent(
        packageItem: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackage
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val eventType = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("in_transit", "out_for_delivery", "delivery_failed", "delivery_exception",
                    "delivered", "returned_to_origin", "other")
            )
        }
        val location = EditText(context).apply { hint = context.getString(R.string.own_order_detail_tracking_location_hint) }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
        }
        panel.addView(eventType)
        panel.addView(location)
        panel.addView(description)
        AlertDialog.Builder(context).setTitle(
            context.getString(R.string.own_order_detail_package_tracking_update) + " • " + packageItem.packageLabel
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val text = description.text.toString().trim()
                if (text.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                } else actions.recordPackageTrackingEvent(
                    orderId, packageItem.packageId, packageItem.version,
                    eventType.selectedItem?.toString().orEmpty(), location.text.toString(),
                    text, java.time.Instant.now().toString()
                )
            }.show()
    }

    private fun requestAddShipmentPackage(expectedVersion: Long) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val label = field(R.string.own_order_detail_package_label_hint)
        val tracking = field(R.string.own_order_detail_package_tracking_hint)
        val weight = field(R.string.own_order_detail_package_weight_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val length = field(R.string.own_order_detail_package_length_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val width = field(R.string.own_order_detail_package_width_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val height = field(R.string.own_order_detail_package_height_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val reason = field(R.string.own_order_detail_package_reason_hint).apply {
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(label, tracking, weight, length, width, height, reason).forEach { panel.addView(it) }
        fun optionalInt(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_add_package)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedWeight = optionalInt(weight.text.toString())
                val parsedLength = optionalInt(length.text.toString())
                val parsedWidth = optionalInt(width.text.toString())
                val parsedHeight = optionalInt(height.text.toString())
                val reasonValue = reason.text.toString().trim()
                if (label.text.toString().trim().isBlank() || tracking.text.toString().trim().isBlank() ||
                    listOf(parsedWeight, parsedLength, parsedWidth, parsedHeight).any { it != null && it <= 0 } ||
                    reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.addShipmentPackages(
                    orderId,
                    listOf(
                        com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft(
                            packageLabel = label.text.toString(),
                            trackingReference = tracking.text.toString(),
                            weightGrams = parsedWeight,
                            lengthMm = parsedLength,
                            widthMm = parsedWidth,
                            heightMm = parsedHeight
                        )
                    ),
                    reasonValue
                )
            }.show()
    }

    private fun requestDestinationAmendment(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val label = field(R.string.own_order_detail_package_label_hint)
        val tracking = field(R.string.own_order_detail_package_tracking_hint)
        val weight = field(R.string.own_order_detail_package_weight_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val length = field(R.string.own_order_detail_package_length_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val width = field(R.string.own_order_detail_package_width_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val height = field(R.string.own_order_detail_package_height_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val reason = field(R.string.own_order_detail_package_reason_hint).apply {
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(label, tracking, weight, length, width, height, reason).forEach { panel.addView(it) }
        fun optionalInt(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_add_package)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedWeight = optionalInt(weight.text.toString())
                val parsedLength = optionalInt(length.text.toString())
                val parsedWidth = optionalInt(width.text.toString())
                val parsedHeight = optionalInt(height.text.toString())
                val reasonValue = reason.text.toString().trim()
                if (label.text.toString().trim().isBlank() || tracking.text.toString().trim().isBlank() ||
                    listOf(parsedWeight, parsedLength, parsedWidth, parsedHeight).any { it != null && it <= 0 } ||
                    reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.addShipmentPackages(
                    orderId,
                    listOf(
                        com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft(
                            packageLabel = label.text.toString(),
                            trackingReference = tracking.text.toString(),
                            weightGrams = parsedWeight,
                            lengthMm = parsedLength,
                            widthMm = parsedWidth,
                            heightMm = parsedHeight
                        )
                    ),
                    reasonValue
                )
            }.show()
    }

    private fun requestDestinationAmendment(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        packageItem: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackage
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val eventType = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("in_transit", "out_for_delivery", "delivery_failed", "delivery_exception",
                    "delivered", "returned_to_origin", "other")
            )
        }
        val location = EditText(context).apply { hint = context.getString(R.string.own_order_detail_tracking_location_hint) }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
        }
        panel.addView(eventType)
        panel.addView(location)
        panel.addView(description)
        AlertDialog.Builder(context).setTitle(
            context.getString(R.string.own_order_detail_package_tracking_update) + " • " + packageItem.packageLabel
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val text = description.text.toString().trim()
                if (text.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                } else actions.recordPackageTrackingEvent(
                    orderId, packageItem.packageId, packageItem.version,
                    eventType.selectedItem?.toString().orEmpty(), location.text.toString(),
                    text, java.time.Instant.now().toString()
                )
            }.show()
    }

    private fun requestAddShipmentPackage(expectedVersion: Long) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val label = field(R.string.own_order_detail_package_label_hint)
        val tracking = field(R.string.own_order_detail_package_tracking_hint)
        val weight = field(R.string.own_order_detail_package_weight_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val length = field(R.string.own_order_detail_package_length_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val width = field(R.string.own_order_detail_package_width_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val height = field(R.string.own_order_detail_package_height_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val reason = field(R.string.own_order_detail_package_reason_hint).apply {
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(label, tracking, weight, length, width, height, reason).forEach { panel.addView(it) }
        fun optionalInt(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_add_package)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedWeight = optionalInt(weight.text.toString())
                val parsedLength = optionalInt(length.text.toString())
                val parsedWidth = optionalInt(width.text.toString())
                val parsedHeight = optionalInt(height.text.toString())
                val reasonValue = reason.text.toString().trim()
                if (label.text.toString().trim().isBlank() || tracking.text.toString().trim().isBlank() ||
                    listOf(parsedWeight, parsedLength, parsedWidth, parsedHeight).any { it != null && it <= 0 } ||
                    reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.addShipmentPackages(
                    orderId,
                    listOf(
                        com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft(
                            packageLabel = label.text.toString(),
                            trackingReference = tracking.text.toString(),
                            weightGrams = parsedWeight,
                            lengthMm = parsedLength,
                            widthMm = parsedWidth,
                            heightMm = parsedHeight
                        )
                    ),
                    reasonValue
                )
            }.show()
    }

    private fun requestDestinationAmendment(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val label = field(R.string.own_order_detail_package_label_hint)
        val tracking = field(R.string.own_order_detail_package_tracking_hint)
        val weight = field(R.string.own_order_detail_package_weight_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val length = field(R.string.own_order_detail_package_length_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val width = field(R.string.own_order_detail_package_width_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val height = field(R.string.own_order_detail_package_height_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val reason = field(R.string.own_order_detail_package_reason_hint).apply {
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(label, tracking, weight, length, width, height, reason).forEach { panel.addView(it) }
        fun optionalInt(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_add_package)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedWeight = optionalInt(weight.text.toString())
                val parsedLength = optionalInt(length.text.toString())
                val parsedWidth = optionalInt(width.text.toString())
                val parsedHeight = optionalInt(height.text.toString())
                val reasonValue = reason.text.toString().trim()
                if (label.text.toString().trim().isBlank() || tracking.text.toString().trim().isBlank() ||
                    listOf(parsedWeight, parsedLength, parsedWidth, parsedHeight).any { it != null && it <= 0 } ||
                    reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.addShipmentPackages(
                    orderId,
                    listOf(
                        com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft(
                            packageLabel = label.text.toString(),
                            trackingReference = tracking.text.toString(),
                            weightGrams = parsedWeight,
                            lengthMm = parsedLength,
                            widthMm = parsedWidth,
                            heightMm = parsedHeight
                        )
                    ),
                    reasonValue
                )
            }.show()
    }

    private fun requestDestinationAmendment(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        packageItem: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackage
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val outcome = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("delivered", "failed", "recipient_unavailable", "address_issue", "refused", "return_to_origin")
            )
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val recipient = field(R.string.own_order_detail_package_attempt_recipient)
        val phone = field(R.string.own_order_detail_package_attempt_phone).apply {
            inputType = android.text.InputType.TYPE_CLASS_PHONE
        }
        val evidence = field(R.string.own_order_detail_package_attempt_evidence_hint)
        val note = field(R.string.own_order_detail_package_attempt_note)
        val reason = field(R.string.own_order_detail_package_attempt_reason).apply { minLines = 2 }
        listOf(outcome, recipient, phone, evidence, note, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(
            context.getString(R.string.own_order_detail_package_delivery_attempt) + " • " + packageItem.packageLabel
        ).setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val selected = outcome.selectedItem?.toString().orEmpty()
                val recipientValue = recipient.text.toString().trim()
                val evidenceValue = evidence.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (reasonValue.isBlank() ||
                    (selected == "delivered" && (recipientValue.isBlank() || evidenceValue.isBlank()))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_attempt_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordPackageDeliveryAttempt(
                    orderId, packageItem.packageId, packageItem.version, selected,
                    recipientValue, phone.text.toString(), evidenceValue,
                    note.text.toString(), reasonValue
                )
            }.show()
    }

    private fun requestPackageTrackingEvent(
        packageItem: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackage
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val eventType = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("in_transit", "out_for_delivery", "delivery_failed", "delivery_exception",
                    "delivered", "returned_to_origin", "other")
            )
        }
        val location = EditText(context).apply { hint = context.getString(R.string.own_order_detail_tracking_location_hint) }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
        }
        panel.addView(eventType)
        panel.addView(location)
        panel.addView(description)
        AlertDialog.Builder(context).setTitle(
            context.getString(R.string.own_order_detail_package_tracking_update) + " • " + packageItem.packageLabel
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val text = description.text.toString().trim()
                if (text.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                } else actions.recordPackageTrackingEvent(
                    orderId, packageItem.packageId, packageItem.version,
                    eventType.selectedItem?.toString().orEmpty(), location.text.toString(),
                    text, java.time.Instant.now().toString()
                )
            }.show()
    }

    private fun requestAddShipmentPackage(expectedVersion: Long) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val label = field(R.string.own_order_detail_package_label_hint)
        val tracking = field(R.string.own_order_detail_package_tracking_hint)
        val weight = field(R.string.own_order_detail_package_weight_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val length = field(R.string.own_order_detail_package_length_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val width = field(R.string.own_order_detail_package_width_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val height = field(R.string.own_order_detail_package_height_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val reason = field(R.string.own_order_detail_package_reason_hint).apply {
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(label, tracking, weight, length, width, height, reason).forEach { panel.addView(it) }
        fun optionalInt(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_add_package)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedWeight = optionalInt(weight.text.toString())
                val parsedLength = optionalInt(length.text.toString())
                val parsedWidth = optionalInt(width.text.toString())
                val parsedHeight = optionalInt(height.text.toString())
                val reasonValue = reason.text.toString().trim()
                if (label.text.toString().trim().isBlank() || tracking.text.toString().trim().isBlank() ||
                    listOf(parsedWeight, parsedLength, parsedWidth, parsedHeight).any { it != null && it <= 0 } ||
                    reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.addShipmentPackages(
                    orderId,
                    listOf(
                        com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft(
                            packageLabel = label.text.toString(),
                            trackingReference = tracking.text.toString(),
                            weightGrams = parsedWeight,
                            lengthMm = parsedLength,
                            widthMm = parsedWidth,
                            heightMm = parsedHeight
                        )
                    ),
                    reasonValue
                )
            }.show()
    }

    private fun requestDestinationAmendment(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val label = field(R.string.own_order_detail_package_label_hint)
        val tracking = field(R.string.own_order_detail_package_tracking_hint)
        val weight = field(R.string.own_order_detail_package_weight_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val length = field(R.string.own_order_detail_package_length_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val width = field(R.string.own_order_detail_package_width_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val height = field(R.string.own_order_detail_package_height_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val reason = field(R.string.own_order_detail_package_reason_hint).apply {
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(label, tracking, weight, length, width, height, reason).forEach { panel.addView(it) }
        fun optionalInt(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_add_package)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedWeight = optionalInt(weight.text.toString())
                val parsedLength = optionalInt(length.text.toString())
                val parsedWidth = optionalInt(width.text.toString())
                val parsedHeight = optionalInt(height.text.toString())
                val reasonValue = reason.text.toString().trim()
                if (label.text.toString().trim().isBlank() || tracking.text.toString().trim().isBlank() ||
                    listOf(parsedWeight, parsedLength, parsedWidth, parsedHeight).any { it != null && it <= 0 } ||
                    reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.addShipmentPackages(
                    orderId,
                    listOf(
                        com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft(
                            packageLabel = label.text.toString(),
                            trackingReference = tracking.text.toString(),
                            weightGrams = parsedWeight,
                            lengthMm = parsedLength,
                            widthMm = parsedWidth,
                            heightMm = parsedHeight
                        )
                    ),
                    reasonValue
                )
            }.show()
    }

    private fun requestDestinationAmendment(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        packageItem: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackage
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val eventType = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("in_transit", "out_for_delivery", "delivery_failed", "delivery_exception",
                    "delivered", "returned_to_origin", "other")
            )
        }
        val location = EditText(context).apply { hint = context.getString(R.string.own_order_detail_tracking_location_hint) }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
        }
        panel.addView(eventType)
        panel.addView(location)
        panel.addView(description)
        AlertDialog.Builder(context).setTitle(
            context.getString(R.string.own_order_detail_package_tracking_update) + " • " + packageItem.packageLabel
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val text = description.text.toString().trim()
                if (text.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                } else actions.recordPackageTrackingEvent(
                    orderId, packageItem.packageId, packageItem.version,
                    eventType.selectedItem?.toString().orEmpty(), location.text.toString(),
                    text, java.time.Instant.now().toString()
                )
            }.show()
    }

    private fun requestAddShipmentPackage(expectedVersion: Long) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val label = field(R.string.own_order_detail_package_label_hint)
        val tracking = field(R.string.own_order_detail_package_tracking_hint)
        val weight = field(R.string.own_order_detail_package_weight_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val length = field(R.string.own_order_detail_package_length_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val width = field(R.string.own_order_detail_package_width_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val height = field(R.string.own_order_detail_package_height_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val reason = field(R.string.own_order_detail_package_reason_hint).apply {
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(label, tracking, weight, length, width, height, reason).forEach { panel.addView(it) }
        fun optionalInt(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_add_package)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedWeight = optionalInt(weight.text.toString())
                val parsedLength = optionalInt(length.text.toString())
                val parsedWidth = optionalInt(width.text.toString())
                val parsedHeight = optionalInt(height.text.toString())
                val reasonValue = reason.text.toString().trim()
                if (label.text.toString().trim().isBlank() || tracking.text.toString().trim().isBlank() ||
                    listOf(parsedWeight, parsedLength, parsedWidth, parsedHeight).any { it != null && it <= 0 } ||
                    reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.addShipmentPackages(
                    orderId,
                    listOf(
                        com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft(
                            packageLabel = label.text.toString(),
                            trackingReference = tracking.text.toString(),
                            weightGrams = parsedWeight,
                            lengthMm = parsedLength,
                            widthMm = parsedWidth,
                            heightMm = parsedHeight
                        )
                    ),
                    reasonValue
                )
            }.show()
    }

    private fun requestDestinationAmendment(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int) = EditText(context).apply { this.hint = context.getString(hint) }
        val label = field(R.string.own_order_detail_package_label_hint)
        val tracking = field(R.string.own_order_detail_package_tracking_hint)
        val weight = field(R.string.own_order_detail_package_weight_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val length = field(R.string.own_order_detail_package_length_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val width = field(R.string.own_order_detail_package_width_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val height = field(R.string.own_order_detail_package_height_hint).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val reason = field(R.string.own_order_detail_package_reason_hint).apply {
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(label, tracking, weight, length, width, height, reason).forEach { panel.addView(it) }
        fun optionalInt(value: String): Int? = value.trim().takeIf { it.isNotEmpty() }?.toIntOrNull()
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_add_package)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedWeight = optionalInt(weight.text.toString())
                val parsedLength = optionalInt(length.text.toString())
                val parsedWidth = optionalInt(width.text.toString())
                val parsedHeight = optionalInt(height.text.toString())
                val reasonValue = reason.text.toString().trim()
                if (label.text.toString().trim().isBlank() || tracking.text.toString().trim().isBlank() ||
                    listOf(parsedWeight, parsedLength, parsedWidth, parsedHeight).any { it != null && it <= 0 } ||
                    reasonValue.length !in 3..2000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_package_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.addShipmentPackages(
                    orderId,
                    listOf(
                        com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderShipmentPackageDraft(
                            packageLabel = label.text.toString(),
                            trackingReference = tracking.text.toString(),
                            weightGrams = parsedWeight,
                            lengthMm = parsedLength,
                            widthMm = parsedWidth,
                            heightMm = parsedHeight
                        )
                    ),
                    reasonValue
                )
            }.show()
    }

    private fun requestDestinationAmendment(detail: OwnOrderDetail) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun field(hint: Int, value: String) = EditText(context).apply {
            this.hint = context.getString(hint)
            setText(value)
        }
        val district = field(R.string.own_order_intake_delivery_district, detail.deliveryDistrict)
        val area = field(R.string.own_order_intake_delivery_area, detail.deliveryArea)
        val postal = field(R.string.own_order_intake_delivery_postal_code, detail.deliveryPostalCode)
        val reason = field(R.string.own_order_detail_destination_reason_hint, "")
        reason.minLines = 2
        reason.inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        listOf(district, area, postal, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_amend_destination)
            .setMessage(R.string.own_order_detail_destination_amendment_policy)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val districtValue = district.text.toString().trim()
                val areaValue = area.text.toString().trim()
                val postalValue = postal.text.toString().trim()
                val reasonValue = reason.text.toString().trim()
                if (districtValue.length !in 2..100 || areaValue.length > 120 ||
                    postalValue.length > 20 || reasonValue.length !in 3..1000) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_destination_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.updateDeliveryDestination(
                    orderId, districtValue, areaValue, postalValue, reasonValue
                )
            }.show()
    }

    private fun requestCourierClaim(detail: OwnOrderDetail, state: OwnOrdersState) {
        val shipment = detail.shipment.shipment ?: return
        val attachments = state.orderAttachments[orderId].orEmpty()
        if (attachments.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_claim_evidence_required)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val coverage = runCatching { org.json.JSONObject(shipment.courierCoverageSnapshot) }.getOrNull()
        val currency = coverage?.optString("currency_code").orEmpty()
        if (currency.isBlank()) {
            AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_currency_missing)
                .setPositiveButton(R.string.common_ok, null).show()
            return
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("lost_parcel", "damaged_parcel")
            )
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_reason_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        val evidenceChecks = attachments.map { attachment ->
            android.widget.CheckBox(context).apply {
                text = attachment.fileName + " • " + attachment.mimeType
                tag = attachment.id
            }
        }
        listOf(
            text(context.getString(R.string.own_order_detail_claim_type), 12f, MUTED),
            type, amount, reason,
            text(context.getString(R.string.own_order_detail_claim_evidence), 12f, MUTED)
        ).forEach { panel.addView(it) }
        evidenceChecks.forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_claim_create)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsedAmount = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                val selectedEvidence = evidenceChecks.filter { it.isChecked }.mapNotNull { it.tag as? String }
                if (parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO ||
                    reason.text.toString().trim().length !in 3..2000 || selectedEvidence.isEmpty()) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else {
                    actions.createCourierClaim(
                        orderId, type.selectedItem?.toString().orEmpty(), parsedAmount,
                        currency, reason.text.toString(), selectedEvidence
                    )
                }
            }.show()
    }

    private fun requestCourierClaimDecision(
        claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim,
        targetStatus: String
    ) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        val amount = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_approved_amount_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            visibility = if (targetStatus == "approved") View.VISIBLE else View.GONE
        }
        val note = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_claim_decision_note_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        panel.addView(amount)
        panel.addView(note)
        AlertDialog.Builder(context).setTitle(
            if (targetStatus == "under_review") R.string.own_order_detail_claim_review
            else if (targetStatus == "approved") R.string.own_order_detail_claim_approve
            else R.string.own_order_detail_claim_reject
        ).setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val approved = if (targetStatus == "approved") {
                    runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                } else null
                val decision = note.text.toString().trim()
                if (decision.length !in 3..2000 ||
                    (targetStatus == "approved" && (approved == null || approved <= java.math.BigDecimal.ZERO ||
                        approved > claim.requestedAmount))) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_decision_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.transitionCourierClaim(orderId, claim.id, targetStatus, approved, decision)
            }.show()
    }

    private fun requestCourierClaimRecovery(claim: com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnCourierClaim) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(4))
        }
        fun input(hint: Int, type: Int = android.text.InputType.TYPE_CLASS_TEXT) =
            EditText(context).apply { this.hint = context.getString(hint); inputType = type }
        val amount = input(R.string.own_order_detail_claim_recovery_amount_hint,
            android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL)
        val reference = input(R.string.own_order_detail_claim_recovery_reference_hint)
        val reason = input(R.string.own_order_detail_claim_recovery_reason_hint,
            android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE)
        reason.minLines = 2
        listOf(amount, reference, reason).forEach { panel.addView(it) }
        AlertDialog.Builder(context).setTitle(R.string.own_order_detail_claim_record_recovery)
            .setView(panel).setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val parsed = runCatching { java.math.BigDecimal(amount.text.toString().trim()) }.getOrNull()
                if (parsed == null || parsed <= java.math.BigDecimal.ZERO ||
                    reference.text.toString().trim().isBlank() || reason.text.toString().trim().length !in 3..2000 ||
                    claim.approvedAmount == null || parsed > claim.approvedAmount.subtract(claim.recoveredAmount)) {
                    AlertDialog.Builder(context).setMessage(R.string.own_order_detail_claim_recovery_validation)
                        .setPositiveButton(R.string.common_ok, null).show()
                } else actions.recordCourierClaimRecovery(
                    orderId, claim.id, parsed, reference.text.toString(), reason.text.toString()
                )
            }.show()
    }

    private fun requestTrackingEvent() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val types = listOf(
            "label_created", "pickup_scheduled", "picked_up", "in_transit",
            "out_for_delivery", "delivery_failed", "delivery_exception", "delivered",
            "returned_to_origin", "other"
        )
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item, types)
        }
        val location = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_location_hint)
            minHeight = dp(48)
        }
        val description = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_tracking_description_hint)
            minLines = 2
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
        }
        listOf(type, location, description).forEach { panel.addView(it) }
        AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_record_tracking_event)
            .setView(panel)
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.common_save) { _, _ ->
                val detailText = description.text?.toString().orEmpty().trim()
                if (detailText.isBlank()) {
                    description.error = context.getString(R.string.own_order_detail_tracking_description_required)
                    return@setPositiveButton
                }
                actions.recordTrackingEvent(
                    orderId, type.selectedItem?.toString().orEmpty(),
                    location.text?.toString().orEmpty(), detailText
                )
            }.show()
    }

    private fun requestShipmentDraft(detail: OwnOrderDetail) {
        val existing = detail.shipment.shipment
        val destinationDistrict = detail.deliveryDistrict.trim()
        val destinationArea = detail.deliveryArea.trim()
        val destinationPostalCode = detail.deliveryPostalCode.trim()
        fun matchesDestination(coverage: OwnCourierCoverage): Boolean =
            destinationDistrict.isNotBlank() &&
                coverage.district.trim().equals(destinationDistrict, ignoreCase = true) &&
                (coverage.area.isBlank() || coverage.area.trim().equals(destinationArea, ignoreCase = true)) &&
                (coverage.postalCode.isBlank() || coverage.postalCode.trim() == destinationPostalCode)
        val activeCouriers = courierDirectory().filter { courier ->
            courier.status == "active" && courier.coverage.any {
                it.status == "active" && matchesDestination(it)
            }
        }
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val type = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item, listOf("manual", "courier")
            )
            setSelection(if (existing?.carrierType == "courier") 1 else 0)
        }
        val courierSpinner = android.widget.Spinner(context)
        courierSpinner.adapter = android.widget.ArrayAdapter(
            context, android.R.layout.simple_spinner_dropdown_item,
            activeCouriers.map { it.name + " • " + it.code }
        )
        val coverageSpinner = android.widget.Spinner(context)
        val quotePreview = text("", 11f, MUTED)
        fun availableCoverage(): List<OwnCourierCoverage> =
            activeCouriers.getOrNull(courierSpinner.selectedItemPosition)?.coverage?.filter {
                it.status == "active" && matchesDestination(it)
            }.orEmpty()
        fun updateQuotePreview() {
            val selected = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
            quotePreview.text = if (selected == null) "" else context.getString(
                R.string.own_order_detail_customer_delivery_quote_preview,
                selected.deliveryFee.toPlainString(), selected.remoteAreaSurcharge.toPlainString(),
                selected.deliveryFee.add(selected.remoteAreaSurcharge).toPlainString(), selected.currencyCode
            )
        }
        fun updateCoverageSelection(preferredId: String = "") {
            val options = availableCoverage()
            coverageSpinner.adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                options.map {
                    it.locationLabel + " • Delivery " + it.deliveryFee.toPlainString() + " " + it.currencyCode +
                        " • Remote " + it.remoteAreaSurcharge.toPlainString() +
                        " • COD " + it.codFixedFee.toPlainString() + " + " + it.codPercentage.toPlainString() + "%" +
                        " • SLA " + it.minimumSlaDays + "–" + it.maximumSlaDays + "d"
                }
            )
            val selected = options.indexOfFirst { it.id == preferredId }
            if (selected >= 0) coverageSpinner.setSelection(selected)
            updateQuotePreview()
        }
        val existingCourierIndex = activeCouriers.indexOfFirst { it.id == existing?.courierId }
        if (existingCourierIndex >= 0) courierSpinner.setSelection(existingCourierIndex)
        updateCoverageSelection(existing?.courierCoverageId.orEmpty())
        val courierLabel = text(context.getString(R.string.own_order_detail_select_courier), 12f, MUTED)
        val coverageLabel = text(context.getString(R.string.own_order_detail_select_courier_coverage), 12f, MUTED)
        fun field(hintText: String, value: String = "") = EditText(context).apply {
            hint = hintText
            setText(value)
            minHeight = dp(48)
        }
        val selectedCourier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
        val name = field(context.getString(R.string.own_order_detail_carrier_name),
            if (existing?.carrierType == "courier") selectedCourier?.name.orEmpty() else existing?.carrierName.orEmpty())
        val contact = field(context.getString(R.string.own_order_detail_carrier_contact),
            if (existing?.carrierType == "courier") selectedCourier?.contactPhone.orEmpty() else existing?.carrierContact.orEmpty())
        val tracking = field(context.getString(R.string.own_order_detail_tracking_reference), existing?.trackingReference.orEmpty())
        val url = field(context.getString(R.string.own_order_detail_tracking_url), existing?.trackingUrl.orEmpty())
        val note = field(context.getString(R.string.own_order_detail_dispatch_note), existing?.dispatchNote.orEmpty())
        val consentChannel = android.widget.Spinner(context).apply {
            adapter = android.widget.ArrayAdapter(
                context, android.R.layout.simple_spinner_dropdown_item,
                listOf("phone", "sms", "whatsapp", "in_person", "other")
            )
            val existingIndex = listOf("phone", "sms", "whatsapp", "in_person", "other")
                .indexOf(existing?.customerConsentChannel)
            if (existingIndex >= 0) setSelection(existingIndex)
        }
        val consentChannelLabel = text(context.getString(R.string.own_order_detail_customer_consent_channel), 12f, MUTED)
        val consentReference = field(
            context.getString(R.string.own_order_detail_customer_consent_reference),
            existing?.customerConsentReference.orEmpty()
        )
        panel.addView(text(context.getString(R.string.own_order_detail_courier_destination,
            destinationDistrict.ifBlank { "—" }, destinationArea.ifBlank { "—" }, destinationPostalCode.ifBlank { "—" }), 11f, MUTED))
        listOf(text(context.getString(R.string.own_order_detail_carrier_type), 12f, MUTED), type,
            courierLabel, courierSpinner, coverageLabel, coverageSpinner, quotePreview, name, contact, tracking, url, note,
            consentChannelLabel, consentChannel, consentReference
        ).forEach { panel.addView(it) }
        fun renderCarrierSelection() {
            val isCourier = type.selectedItem?.toString() == "courier"
            courierLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            courierSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            coverageSpinner.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannelLabel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentChannel.visibility = if (isCourier) View.VISIBLE else View.GONE
            consentReference.visibility = if (isCourier) View.VISIBLE else View.GONE
            if (isCourier) {
                val selected = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                if (selected != null) {
                    name.setText(selected.name)
                    contact.setText(selected.contactPhone)
                    name.isEnabled = false
                } else {
                    name.setText("")
                    contact.setText("")
                    name.isEnabled = false
                }
            } else {
                name.isEnabled = true
                if (existing?.carrierType == "courier") {
                    name.setText("")
                    contact.setText("")
                }
            }
        }
        coverageSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = updateQuotePreview()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                updateQuotePreview()
        }
        courierSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateCoverageSelection()
                renderCarrierSelection()
            }
        }
        type.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = renderCarrierSelection()
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) =
                renderCarrierSelection()
        }
        renderCarrierSelection()
        AlertDialog.Builder(context)
            .setTitle(context.getString(if (existing == null) R.string.own_order_detail_assign_shipment_title else R.string.own_order_detail_update_shipment_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_policy))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val isCourier = type.selectedItem?.toString() == "courier"
                val courier = activeCouriers.getOrNull(courierSpinner.selectedItemPosition)
                val coverage = availableCoverage().getOrNull(coverageSpinner.selectedItemPosition)
                if (isCourier && (courier == null || coverage == null)) {
                    AlertDialog.Builder(context)
                        .setMessage(if (destinationDistrict.isBlank()) R.string.own_order_detail_courier_destination_required else R.string.own_order_detail_courier_coverage_required)
                        .setPositiveButton(R.string.common_ok, null).show()
                    return@setPositiveButton
                }
                if (isCourier && consentReference.text?.toString().orEmpty().trim().isBlank()) {
                    consentReference.error = context.getString(R.string.own_order_detail_customer_consent_reference_required)
                    return@setPositiveButton
                }
                actions.saveShipment(
                    orderId,
                    OwnOrderShipmentDraft(
                        carrierType = if (isCourier) "courier" else "manual",
                        carrierName = if (isCourier) courier?.name.orEmpty() else name.text?.toString().orEmpty(),
                        carrierContact = if (isCourier) courier?.contactPhone.orEmpty() else contact.text?.toString().orEmpty(),
                        trackingReference = tracking.text?.toString().orEmpty(),
                        trackingUrl = url.text?.toString().orEmpty(),
                        dispatchNote = note.text?.toString().orEmpty(),
                        courierId = if (isCourier) courier?.id else null,
                        courierCoverageId = if (isCourier) coverage?.id else null,
                        customerConsentChannel = if (isCourier) consentChannel.selectedItem?.toString().orEmpty() else "",
                        customerConsentReference = if (isCourier) consentReference.text?.toString().orEmpty() else ""
                    )
                )
            }
            .show()
    }

    private fun showConsumeStockDialog(
        detail: OwnOrderDetail,
        activeBins: List<OwnActiveBinOption>
    ) {
        if (activeBins.isEmpty()) {
            AlertDialog.Builder(context)
                .setMessage(R.string.own_order_detail_bin_required)
                .setPositiveButton(R.string.common_ok, null)
                .show()
            return
        }
        val productGroups = detail.stock.reservations.filter { it.status == "active" }
            .groupBy { it.productId }.toList()
        if (productGroups.isEmpty()) return
        val selectedBins = mutableMapOf<String, String>()
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(4))
        }
        panel.addView(text(context.getString(R.string.own_order_detail_bin_consume_notice), 12f, MUTED))
        productGroups.forEach { (productId, lines) ->
            val productTitle = detail.items.firstOrNull { it.productId == productId }?.productTitle ?: productId
            val quantity = lines.sumOf { it.quantity }
            panel.addView(text(
                context.getString(R.string.own_order_detail_bin_product_quantity, productTitle, quantity),
                13f, INK, true
            ), spaced())
            val picker = TextView(context).apply {
                text = context.getString(R.string.own_order_detail_bin_select)
                textSize = 14f
                setTextColor(INK)
                setPadding(dp(10), dp(13), dp(10), dp(13))
                setBackground(android.graphics.drawable.GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(10).toFloat()
                    setStroke(dp(1), AdminDesignTokens.light.border)
                })
                setOnClickListener {
                    AlertDialog.Builder(context)
                        .setTitle(R.string.own_order_detail_bin_select)
                        .setSingleChoiceItems(activeBins.map { it.displayName }.toTypedArray(), -1) { dialog, which ->
                            selectedBins[productId] = activeBins[which].id
                            text = activeBins[which].displayName
                            dialog.dismiss()
                        }
                        .setNegativeButton(R.string.common_cancel, null)
                        .show()
                }
            }
            panel.addView(picker, spaced())
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.own_order_detail_confirm_deduction)
            .setMessage(R.string.own_order_detail_deduction_message)
            .setView(ScrollView(context).apply { addView(panel) })
            .setNegativeButton(R.string.common_cancel, null)
            .setPositiveButton(R.string.own_order_detail_consume, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                if (selectedBins.size != productGroups.size) {
                    AlertDialog.Builder(context)
                        .setMessage(R.string.own_order_detail_bin_required)
                        .setPositiveButton(R.string.common_ok, null)
                        .show()
                    return@setOnClickListener
                }
                val assignments = productGroups.map { (productId, lines) ->
                    OwnOrderBinAssignment(
                        productId = productId,
                        binId = requireNotNull(selectedBins[productId]),
                        quantity = lines.sumOf { it.quantity }
                    )
                }
                actions.consumeStock(orderId, assignments)
                dialog.dismiss()
            }
        }
        dialog.show()
        dialog.window?.setLayout((resources.displayMetrics.widthPixels * 0.92f).toInt(), -2)
    }

    private fun requestDispatch() {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_reason_hint)
            minLines = 2
        }
        val evidence = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_dispatch_evidence_hint)
        }
        panel.addView(reason)
        panel.addView(evidence)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_dispatch_title))
            .setMessage(context.getString(R.string.own_order_detail_dispatch_message))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.own_order_detail_dispatch)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) {
                    actions.dispatchShipment(
                        orderId, value, evidence.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_dispatch_reason))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun lineInline(label: String, value: String) {
        content.addView(text(context.getString(R.string.own_order_detail_label_value, label, value), 12f, MUTED), spaced())
    }

    private fun requestPickedQuantity(orderItemId: String, currentQuantity: Int) {
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(4), dp(8), dp(4))
        }
        val quantity = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_picked_quantity_hint)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText(currentQuantity.toString())
        }
        val reason = EditText(context).apply {
            hint = context.getString(R.string.own_order_detail_pick_note_hint)
            minLines = 2
        }
        panel.addView(quantity)
        panel.addView(reason)
        AlertDialog.Builder(context)
            .setTitle(context.getString(R.string.own_order_detail_picked_quantity_title))
            .setView(panel)
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_save)) { _, _ ->
                val value = quantity.text?.toString()?.toIntOrNull()
                if (value != null && value >= 0) {
                    actions.updatePickedQuantity(
                        orderId, orderItemId, value,
                        reason.text?.toString().orEmpty().trim()
                    )
                } else {
                    AlertDialog.Builder(context)
                        .setMessage(context.getString(R.string.own_order_detail_picked_quantity_validation))
                        .setPositiveButton(context.getString(R.string.common_ok), null)
                        .show()
                }
            }
            .show()
    }

    private fun requestQc(passed: Boolean) {
        requestReason(
            context.getString(if (passed) R.string.own_order_detail_qc_pass_title else R.string.own_order_detail_qc_fail_title),
            context.getString(if (passed) R.string.own_order_detail_qc_observation_hint else R.string.own_order_detail_qc_failure_reason_hint)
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
            .setNegativeButton(context.getString(R.string.common_cancel), null)
            .setPositiveButton(context.getString(R.string.common_confirm)) { _, _ ->
                val value = reason.text?.toString().orEmpty().trim()
                if (value.isNotBlank()) submit(value)
                else AlertDialog.Builder(context)
                    .setMessage(context.getString(R.string.own_order_detail_reason_required))
                    .setPositiveButton(context.getString(R.string.common_ok), null)
                    .show()
            }
            .show()
    }

    private fun showAttachmentPreview(download: OwnOrderAttachmentDownload) {
        if (download.bytes.isEmpty() || download.bytes.size > MAX_PREVIEW_BYTES) {
            showPreviewError(context.getString(R.string.own_order_pod_evidence_preview_too_large))
            return
        }
        Thread({
            val result = runCatching {
                val mimeType = download.mimeType.substringBefore(';').trim().lowercase(Locale.ROOT)
                when (mimeType) {
                    "image/jpeg", "image/png", "image/webp" -> decodePreviewImage(download.bytes)
                    "application/pdf" -> renderFirstPdfPage(download.bytes)
                    else -> throw IllegalArgumentException(
                        context.getString(R.string.own_order_pod_evidence_preview_unsupported)
                    )
                }
            }
            val posted = post {
                result.onSuccess { preview ->
                    if (isAttachedToWindow) showPreviewDialog(download, preview)
                    else {
                        preview.bitmap.recycle()
                        preview.cleanup?.invoke()
                    }
                }.onFailure {
                    if (isAttachedToWindow) {
                        showPreviewError(it.message ?: context.getString(R.string.own_order_pod_evidence_preview_failed))
                    }
                }
            }
            if (!posted) {
                result.getOrNull()?.let {
                    it.bitmap.recycle()
                    it.cleanup?.invoke()
                }
            }
        }, "own-pod-preview").start()
    }

    private fun showPreviewDialog(download: OwnOrderAttachmentDownload, preview: AttachmentPreview) {
        val image = ImageView(context).apply {
            setImageBitmap(preview.bitmap)
            scaleType = ImageView.ScaleType.FIT_CENTER
            adjustViewBounds = true
            maxHeight = dp(560)
            contentDescription = download.fileName
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }
        val container = ScrollView(context).apply {
            addView(image, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ))
            setBackgroundColor(AdminDesignTokens.light.surface)
        }
        val dialog = AlertDialog.Builder(context)
            .setTitle(
                if (preview.isPdf) context.getString(R.string.own_order_pod_evidence_pdf_preview_title, download.fileName)
                else context.getString(R.string.own_order_pod_evidence_image_preview_title, download.fileName)
            )
            .setView(container)
            .setPositiveButton(context.getString(R.string.common_close), null)
            .create()
        dialog.setOnDismissListener {
            preview.bitmap.recycle()
            preview.cleanup?.invoke()
        }
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.94f).toInt(),
            (resources.displayMetrics.heightPixels * 0.78f).toInt()
        )
    }

    private fun decodePreviewImage(bytes: ByteArray): AttachmentPreview {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            context.getString(R.string.own_order_pod_evidence_preview_failed)
        }
        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_PREVIEW_EDGE ||
            bounds.outHeight / sampleSize > MAX_PREVIEW_EDGE
        ) {
            sampleSize *= 2
        }
        val bitmap = BitmapFactory.decodeByteArray(
            bytes, 0, bytes.size,
            BitmapFactory.Options().apply { inSampleSize = sampleSize; inPreferredConfig = Bitmap.Config.RGB_565 }
        ) ?: throw IllegalArgumentException(context.getString(R.string.own_order_pod_evidence_preview_failed))
        return AttachmentPreview(bitmap = bitmap, isPdf = false)
    }

    private fun renderFirstPdfPage(bytes: ByteArray): AttachmentPreview {
        val file = java.io.File.createTempFile("own-pod-preview-", ".pdf", context.cacheDir)
        try {
            file.outputStream().use { it.write(bytes) }
            val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            descriptor.use { parcelFile ->
                PdfRenderer(parcelFile).use { renderer ->
                    require(renderer.pageCount > 0) {
                        context.getString(R.string.own_order_pod_evidence_preview_failed)
                    }
                    renderer.openPage(0).use { page ->
                        val availableWidth = (resources.displayMetrics.widthPixels * 0.86f)
                            .toInt().coerceIn(320, MAX_PREVIEW_EDGE)
                        val scale = minOf(
                            availableWidth.toFloat() / page.width,
                            MAX_PREVIEW_EDGE.toFloat() / page.height
                        )
                        val width = (page.width * scale).toInt().coerceAtLeast(1)
                        val height = (page.height * scale).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        return AttachmentPreview(bitmap = bitmap, isPdf = true, cleanup = { file.delete() })
                    }
                }
            }
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }

    private fun showPreviewError(message: String) {
        AlertDialog.Builder(context)
            .setMessage(message)
            .setPositiveButton(context.getString(R.string.common_ok), null)
            .show()
    }

    private data class AttachmentPreview(
        val bitmap: Bitmap,
        val isPdf: Boolean,
        val cleanup: (() -> Unit)? = null
    )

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
        const val MAX_PREVIEW_BYTES = 8 * 1024 * 1024
        const val MAX_PREVIEW_EDGE = 1600
    }
}
