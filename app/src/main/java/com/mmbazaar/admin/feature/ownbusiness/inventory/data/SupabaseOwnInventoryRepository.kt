package com.mmbazaar.admin.feature.ownbusiness.inventory.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryProduct
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinOption
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnActiveBinDirectory
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryReconciliation
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryReconciliationRow
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryReconciliationStatus
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryMovement
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryRepository
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnGrnPurchaseBinReconciliation
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnGrnPurchaseBinReconciliationRow
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySnapshot
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventorySummary
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryVariantReference
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnInventoryMovementExport
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeLine
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeLineStatus
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeSession
import com.mmbazaar.admin.feature.ownbusiness.inventory.domain.OwnStocktakeStartResult
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.util.UUID

/**
 * Inventory reads the guarded admin_get_own_products projection and uses the
 * verified SECURITY DEFINER stock-adjustment RPC. Catalogue metadata writes
 * remain owned by Own Products; purchase-cost updates remain owned by Purchases.
 */
class SupabaseOwnInventoryRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : OwnInventoryRepository, OwnActiveBinDirectory {

    override suspend fun fetchSnapshot(): OwnInventorySnapshot {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = OWN_INVENTORY_SNAPSHOT_RPC_PATH,
                body = "{}"
            )
        )
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        val productsJson = payload.optJSONArray("products") ?: JSONArray()
        val products = buildList {
            for (index in 0 until productsJson.length()) {
                val row = productsJson.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                val title = row.optString("title").trim()
                if (id.isNotBlank() && title.isNotBlank()) {
                    add(
                        OwnInventoryProduct(
                            id = id,
                            title = title,
                            stock = row.optInt("stock", 0),
                            purchaseUnitCost = decimalOrZero(row, "purchase_price")
                        )
                    )
                }
            }
        }
        val summary = OwnInventorySummary(
            productCount = payload.optInt("product_count", products.size),
            stockUnits = payload.optLong("stock_units", products.sumOf { it.stock.toLong() }),
            stockValue = decimalOrZero(payload, "stock_value")
        )
        return OwnInventorySnapshot(products = products, summary = summary, movements = emptyList())
    }

    override suspend fun fetchActiveBins(): List<OwnActiveBinOption> {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = ACTIVE_BINS_RPC,
                body = "{}"
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("bins") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                if (id.isNotBlank()) add(
                    OwnActiveBinOption(
                        id = id,
                        warehouseId = row.optString("warehouse_id"),
                        warehouseName = row.optString("warehouse_name"),
                        warehouseCode = row.optString("warehouse_code"),
                        locationCode = row.optString("location_code"),
                        name = row.optString("name"),
                        locationPath = row.optString("location_path")
                    )
                )
            }
        }
    }

    override suspend fun fetchStocktakeApplicationReconciliation(limit: Int, offset: Int): OwnStocktakeApplicationReconciliation {
        require(limit in 1..500 && offset >= 0)
        val payload = stocktakeRpc("/rest/v1/rpc/admin_get_own_stocktake_application_reconciliation",
            JSONObject().put("p_limit", limit).put("p_offset", offset))
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val lineId = row.optString("line_id").trim()
                if (lineId.isBlank()) continue
                add(OwnStocktakeApplicationReconciliationRow(
                    lineId = lineId, sessionId = row.optString("session_id"),
                    productId = row.optString("product_id"), productTitle = row.optString("product_title"),
                    revision = row.optInt("revision"), status = row.optString("status"),
                    binSnapshot = row.optLong("bin_snapshot"), aggregateSnapshot = row.optLong("aggregate_snapshot"),
                    approvedCount = if (row.isNull("approved_count")) null else row.optLong("approved_count"),
                    delta = row.optLong("delta"),
                    appliedEventId = row.optString("applied_event_id").takeIf { it.isNotBlank() && it != "null" },
                    issue = row.optString("issue")
                ))
            }
        }
        return OwnStocktakeApplicationReconciliation(
            appliedLineCount = payload.optInt("applied_line_count"),
            approvedPendingApplicationCount = payload.optInt("approved_pending_application_count"),
            staleLineCount = payload.optInt("stale_line_count"),
            supersededLineCount = payload.optInt("superseded_line_count"),
            missingBinEventCount = payload.optInt("missing_bin_event_count"),
            mismatchedBinEventCount = payload.optInt("mismatched_bin_event_count"),
            rows = items
        )
    }

    override suspend fun fetchGrnPurchaseBinReconciliation(limit: Int, offset: Int): OwnGrnPurchaseBinReconciliation {
        require(limit in 1..500 && offset >= 0)
        val payload = stocktakeRpc(
            "/rest/v1/rpc/admin_get_own_grn_purchase_bin_reconciliation",
            JSONObject().put("p_limit", limit).put("p_offset", offset)
        )
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val receiptItemId = row.optString("receipt_item_id").trim()
                val productId = row.optString("product_id").trim()
                if (receiptItemId.isBlank() || productId.isBlank()) continue
                add(OwnGrnPurchaseBinReconciliationRow(
                    receiptItemId = receiptItemId,
                    receiptId = row.optString("receipt_id"),
                    receiptNumber = row.optString("receipt_number"),
                    purchaseOrderId = row.optString("purchase_order_id"),
                    purchaseOrderNumber = row.optString("po_number"),
                    productId = productId,
                    productTitle = row.optString("product_title"),
                    receivedQuantity = row.optLong("received_quantity"),
                    acceptedQuantity = row.optLong("accepted_quantity"),
                    purchaseQuantity = if (row.isNull("purchase_quantity")) null else row.optLong("purchase_quantity"),
                    binQuantity = if (row.isNull("bin_quantity")) null else row.optLong("bin_quantity"),
                    destinationBinId = row.optString("destination_bin_id").takeIf { it.isNotBlank() && it != "null" },
                    destinationBinCode = row.optString("destination_bin_code").takeIf { it.isNotBlank() && it != "null" },
                    missingPurchase = row.optBoolean("missing_purchase"),
                    purchaseMismatch = row.optBoolean("purchase_mismatch"),
                    missingBin = row.optBoolean("missing_bin"),
                    binMismatch = row.optBoolean("bin_mismatch"),
                    sourceReplacementShipmentId = row.optString("source_replacement_shipment_id")
                        .takeIf { it.isNotBlank() && it != "null" },
                    replacementShipmentNumber = row.optString("replacement_shipment_number")
                        .takeIf { it.isNotBlank() && it != "null" },
                    supplierShipmentReference = row.optString("supplier_shipment_reference")
                        .takeIf { it.isNotBlank() && it != "null" },
                    replacementShipmentStatus = row.optString("replacement_shipment_status")
                        .takeIf { it.isNotBlank() && it != "null" },
                    replacementPostedAt = row.optString("replacement_posted_at")
                        .takeIf { it.isNotBlank() && it != "null" }
                ))
            }
        }
        return OwnGrnPurchaseBinReconciliation(
            acceptedLineCount = payload.optInt("accepted_line_count"),
            mismatchLineCount = payload.optInt("mismatch_line_count"),
            missingPurchaseLineCount = payload.optInt("missing_purchase_line_count"),
            purchaseQuantityMismatchLineCount = payload.optInt("purchase_quantity_mismatch_line_count"),
            missingBinAllocationLineCount = payload.optInt("missing_bin_allocation_line_count"),
            binAllocationQuantityMismatchLineCount = payload.optInt("bin_allocation_quantity_mismatch_line_count"),
            acceptedQuantityTotal = payload.optLong("accepted_quantity_total"),
            purchaseQuantityTotal = payload.optLong("purchase_quantity_total"),
            binAllocationQuantityTotal = payload.optLong("bin_allocation_quantity_total"),
            rows = items,
            hasMore = payload.optBoolean("has_more", false)
        )
    }

    override suspend fun fetchOrderStockConsumptionReconciliation(limit: Int, offset: Int): OwnOrderStockConsumptionReconciliation {
        require(limit in 1..500 && offset >= 0)
        val payload = stocktakeRpc("/rest/v1/rpc/admin_get_own_order_stock_consumption_reconciliation",
            JSONObject().put("p_limit", limit).put("p_offset", offset))
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val orderId = row.optString("order_id").trim()
                val productId = row.optString("product_id").trim()
                if (orderId.isBlank() || productId.isBlank()) continue
                add(OwnOrderStockConsumptionReconciliationRow(
                    orderId = orderId, productId = productId, productTitle = row.optString("product_title"),
                    consumedQuantity = row.optLong("consumed_quantity"), linkedQuantity = row.optLong("linked_quantity"),
                    adjustmentQuantity = row.optLong("adjustment_quantity"), binReleaseQuantity = row.optLong("bin_release_quantity"),
                    reservationLinkMismatch = row.optBoolean("reservation_link_mismatch"),
                    adjustmentLinkMismatch = row.optBoolean("adjustment_link_mismatch"),
                    binReleaseMismatch = row.optBoolean("bin_release_mismatch")
                ))
            }
        }
        return OwnOrderStockConsumptionReconciliation(
            mismatchCount = payload.optInt("mismatch_count"),
            consumedQuantity = payload.optLong("consumed_quantity"),
            linkedQuantity = payload.optLong("linked_quantity"),
            adjustmentQuantity = payload.optLong("adjustment_quantity"),
            binReleaseQuantity = payload.optLong("bin_release_quantity"),
            reservationLinkGapUnits = payload.optLong("reservation_link_gap_units"),
            adjustmentLinkGapUnits = payload.optLong("adjustment_link_gap_units"),
            binReleaseGapUnits = payload.optLong("bin_release_gap_units"),
            rows = items,
            hasMore = payload.optBoolean("has_more", false)
        )
    }

    override suspend fun fetchBinTransferReconciliation(limit: Int, offset: Int): OwnBinTransferReconciliation {
        require(limit in 1..500 && offset >= 0)
        val payload = stocktakeRpc("/rest/v1/rpc/admin_get_own_bin_transfer_reconciliation",
            JSONObject().put("p_limit", limit).put("p_offset", offset))
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val productId = row.optString("product_id").trim()
                if (productId.isBlank()) continue
                add(OwnBinTransferReconciliationRow(
                    productId = productId, productTitle = row.optString("product_title"),
                    transferCount = row.optLong("transfer_count"), transferredUnits = row.optLong("transferred_units"),
                    inconsistentEventCount = row.optLong("inconsistent_event_count"),
                    allocationLedgerTotal = row.optLong("allocation_ledger_total"),
                    binBalanceTotal = row.optLong("bin_balance_total"), balanceDifference = row.optLong("balance_difference")
                ))
            }
        }
        return OwnBinTransferReconciliation(
            productCount = payload.optInt("product_count"),
            transferEventCount = payload.optLong("transfer_event_count"),
            transferredUnits = payload.optLong("transferred_units"),
            inconsistentTransferEventCount = payload.optLong("inconsistent_transfer_event_count"),
            binBalanceMismatchCount = payload.optInt("bin_balance_mismatch_count"),
            binBalanceDifferenceUnits = payload.optLong("bin_balance_difference_units"),
            rows = items
        )
    }

    override suspend fun fetchReturnRecoveryReconciliation(limit: Int, offset: Int): OwnReturnRecoveryReconciliation {
        require(limit in 1..500 && offset >= 0)
        val payload = stocktakeRpc("/rest/v1/rpc/admin_get_own_return_stock_recovery_reconciliation",
            JSONObject().put("p_limit", limit).put("p_offset", offset))
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val items = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val productId = row.optString("product_id").trim()
                if (productId.isBlank()) continue
                add(OwnReturnRecoveryReconciliationRow(
                    productId = productId,
                    productTitle = row.optString("product_title"),
                    acceptedQuantity = row.optLong("accepted_quantity"),
                    recoveredQuantity = row.optLong("recovered_quantity"),
                    pendingQuantity = row.optLong("pending_quantity"),
                    unassignedQuantity = row.optLong("unassigned_quantity"),
                    overRecoveredQuantity = row.optLong("over_recovered_quantity"),
                    assignmentOverage = row.optLong("assignment_overage")
                ))
            }
        }
        return OwnReturnRecoveryReconciliation(
            productCount = payload.optInt("product_count"),
            acceptedQuantity = payload.optLong("accepted_quantity"),
            recoveredQuantity = payload.optLong("recovered_quantity"),
            pendingQuantity = payload.optLong("pending_quantity"),
            unassignedQuantity = payload.optLong("unassigned_quantity"),
            overRecoveredQuantity = payload.optLong("over_recovered_quantity"),
            assignmentOverage = payload.optLong("assignment_overage"),
            rows = items
        )
    }

    override suspend fun fetchReconciliation(): OwnInventoryReconciliation {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = OWN_INVENTORY_RECONCILIATION_RPC_PATH,
                body = "{}"
            )
        )
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("products") ?: JSONArray()
        val products = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val productId = row.optString("product_id").trim()
                if (productId.isBlank()) continue
                val status = when (row.optString("reconciliation_status")) {
                    "anchored_match" -> OwnInventoryReconciliationStatus.ANCHORED_MATCH
                    "stock_mismatch" -> OwnInventoryReconciliationStatus.STOCK_MISMATCH
                    "purchase_after_anchor" -> OwnInventoryReconciliationStatus.PURCHASE_AFTER_ANCHOR
                    "unlinked_grn_ledger" -> OwnInventoryReconciliationStatus.UNLINKED_GRN_LEDGER
                    else -> OwnInventoryReconciliationStatus.NO_ADJUSTMENT_ANCHOR
                }
                add(OwnInventoryReconciliationRow(
                    productId = productId,
                    productTitle = row.optString("product_title").trim(),
                    currentStock = row.optInt("current_stock"),
                    adjustmentCount = row.optLong("adjustment_count"),
                    latestAdjustmentStockAfter = if (row.isNull("latest_adjustment_stock_after")) null
                        else row.optInt("latest_adjustment_stock_after"),
                    latestAdjustmentAt = row.optString("latest_adjustment_at").takeIf { it.isNotBlank() && it != "null" },
                    purchaseCount = row.optLong("purchase_count"),
                    latestPurchaseAt = row.optString("latest_purchase_at").takeIf { it.isNotBlank() && it != "null" },
                    acceptedReceiptLineCount = row.optLong("accepted_receipt_line_count"),
                    unlinkedAcceptedReceiptLineCount = row.optLong("unlinked_accepted_receipt_line_count"),
                    allocatedBinQuantity = row.optInt("allocated_bin_quantity"),
                    binAllocationOverage = row.optInt("bin_allocation_overage"),
                    status = status,
                    openingBalanceVerified = row.optBoolean("opening_balance_verified", false)
                ))
            }
        }
        return OwnInventoryReconciliation(
            productCount = payload.optInt("product_count", products.size),
            anchoredMatchCount = payload.optInt("anchored_match_count"),
            stockMismatchCount = payload.optInt("stock_mismatch_count"),
            noAdjustmentAnchorCount = payload.optInt("no_adjustment_anchor_count"),
            purchaseAfterAnchorCount = payload.optInt("purchase_after_anchor_count"),
            unlinkedGrnLedgerCount = payload.optInt("unlinked_grn_ledger_count"),
            unlinkedAcceptedReceiptLineCount = payload.optInt("unlinked_accepted_receipt_line_count"),
            openingBalanceUnverifiedCount = payload.optInt("opening_balance_unverified_count", products.size),
            binAllocationOverageCount = payload.optInt("bin_allocation_overage_count"),
            binAllocationOverageUnits = payload.optInt("bin_allocation_overage_units"),
            products = products
        )
    }

    override suspend fun fetchMovementsPage(offset: Int, limit: Int, query: String, type: String, fromDate: String, toDate: String): List<OwnInventoryMovement> {
        require(offset >= 0 && limit in 1..100) { "Invalid inventory movement page request" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = OWN_INVENTORY_MOVEMENTS_FILTERED_RPC_PATH,
                body = JSONObject()
                    .put("p_offset", offset)
                    .put("p_limit", limit)
                    .put("p_query", query.trim())
                    .put("p_movement_type", type)
                    .put("p_from_date", fromDate.takeIf { it.isNotBlank() }?.let { it } ?: JSONObject.NULL)
                    .put("p_to_date", toDate.takeIf { it.isNotBlank() }?.let { it } ?: JSONObject.NULL)
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        val rows = JSONArray(response.body)
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                val productId = row.optString("product_id").trim()
                if (id.isBlank() || productId.isBlank()) continue
                add(
                    OwnInventoryMovement(
                        id = id,
                        productId = productId,
                        productTitle = row.optString("product_title").trim().ifBlank { "নামহীন পণ্য" },
                        type = row.optString("movement_type").trim(),
                        quantity = row.optInt("quantity", 0),
                        unitCost = decimalOrZero(row, "unit_cost"),
                        totalCost = if (row.isNull("total_cost")) null else decimalOrZero(row, "total_cost"),
                        stockBefore = if (row.isNull("stock_before")) null else row.optInt("stock_before"),
                        stockAfter = if (row.isNull("stock_after")) null else row.optInt("stock_after"),
                        vendorName = row.optString("vendor_name").trim(),
                        invoiceRef = row.optString("invoice_ref").trim(),
                        reason = row.optString("reason").trim(),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
    }

    override suspend fun fetchProductVariantReferences(productId: String): List<OwnInventoryVariantReference> {
        require(productId.isNotBlank())
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = OWN_INVENTORY_PRODUCT_VARIANTS_RPC_PATH,
            body = JSONObject().put("p_product_id", productId).toString()
        ))
        requireSuccess(response.statusCode)
        val rows = JSONObject(response.body).optJSONArray("variants") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val optionValues = row.optJSONObject("option_values") ?: JSONObject()
                val options = buildMap {
                    val keys = optionValues.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        put(key, optionValues.optString(key))
                    }
                }
                add(OwnInventoryVariantReference(
                    variantId = row.optString("variant_id"), productId = row.optString("product_id"),
                    sku = row.optString("sku"), barcode = row.optString("barcode").takeIf { it.isNotBlank() && it != "null" },
                    optionValues = options, unit = row.optString("unit"),
                    isActive = row.optBoolean("is_active"), version = row.optInt("version"),
                    updatedAt = row.optString("updated_at")
                ))
            }
        }
    }

    override suspend fun exportMovementsCsv(query: String, type: String, fromDate: String, toDate: String, reason: String): OwnInventoryMovementExport {
        require(query.length <= 120 && reason.trim().length in 3..500)
        val response = gateway.executeAuthenticated(AuthenticatedSupabaseRequest(
            method = "POST", pathAndQuery = OWN_INVENTORY_EXPORT_FILTERED_RPC_PATH,
            body = JSONObject().put("p_query", query.trim())
                .put("p_limit", 1000).put("p_reason", reason.trim())
                .put("p_movement_type", type)
                .put("p_from_date", fromDate.takeIf { it.isNotBlank() }?.let { it } ?: JSONObject.NULL)
                .put("p_to_date", toDate.takeIf { it.isNotBlank() }?.let { it } ?: JSONObject.NULL)
                .toString()
        ))
        requireSuccess(response.statusCode)
        val payload = JSONObject(response.body)
        val rows = payload.optJSONArray("rows") ?: JSONArray()
        val headers = listOf(
            "id", "product_id", "product_title", "movement_type", "quantity",
            "unit_cost", "total_cost", "stock_before", "stock_after",
            "vendor_name", "invoice_ref", "reason", "created_at"
        )
        val lines = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                add(headers.joinToString(",") { key ->
                    val value = if (row.isNull(key)) "" else row.opt(key)?.toString().orEmpty()
                    csvCell(value)
                })
            }
        }
        val csv = buildString {
            appendLine(headers.joinToString(",") { csvCell(it) })
            lines.forEach(::appendLine)
        }
        return OwnInventoryMovementExport(
            csv = csv,
            exportedRowCount = payload.optInt("row_count", rows.length()),
            totalRowCount = payload.optInt("total_count", rows.length()),
            truncated = payload.optBoolean("truncated", false)
        )
    }

    override suspend fun startStocktake(binId: String, purpose: String): OwnStocktakeStartResult {
        require(UUID.fromString(binId).toString() == binId.lowercase())
        require(purpose.trim().length in 3..500)
        val payload = stocktakeRpc("/rest/v1/rpc/admin_start_own_stocktake",
            JSONObject().put("p_bin_id", binId).put("p_purpose", purpose.trim()))
        return OwnStocktakeStartResult(payload.getString("session_id"), payload.optInt("line_count"))
    }

    override suspend fun fetchStocktake(sessionId: String): OwnStocktakeSession {
        require(UUID.fromString(sessionId).toString() == sessionId.lowercase())
        val payload = stocktakeRpc("/rest/v1/rpc/admin_get_own_stocktake", JSONObject().put("p_session_id", sessionId))
        val session = payload.getJSONObject("session")
        val rows = payload.optJSONArray("lines") ?: JSONArray()
        val lines = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("line_id").trim()
                if (id.isBlank()) continue
                val status = when (row.optString("status")) {
                    "recount" -> OwnStocktakeLineStatus.RECOUNT
                    "investigation" -> OwnStocktakeLineStatus.INVESTIGATION
                    "approval" -> OwnStocktakeLineStatus.APPROVAL
                    "approved" -> OwnStocktakeLineStatus.APPROVED
                    "applied" -> OwnStocktakeLineStatus.APPLIED
                    "stale" -> OwnStocktakeLineStatus.STALE
                    else -> OwnStocktakeLineStatus.PENDING
                }
                add(OwnStocktakeLine(
                    id = id,
                    productId = row.optString("product_id"),
                    productTitle = row.optString("product_title"),
                    status = status,
                    firstCount = if (row.isNull("first_count")) null else row.optInt("first_count"),
                    recount = if (row.isNull("recount")) null else row.optInt("recount"),
                    finalCount = if (row.isNull("final_count")) null else row.optInt("final_count"),
                    approvedCount = if (row.isNull("approved_count")) null else row.optInt("approved_count")
                ))
            }
        }
        return OwnStocktakeSession(
            id = session.optString("id"),
            binId = session.optString("bin_id"),
            status = session.optString("status"),
            purpose = session.optString("purpose"),
            lines = lines
        )
    }

    override suspend fun fetchStocktakeSessions(limit: Int, offset: Int): List<OwnStocktakeSessionSummary> {
        require(limit in 1..100 && offset >= 0)
        val payload = stocktakeRpc("/rest/v1/rpc/admin_list_own_stocktake_sessions",
            JSONObject().put("p_limit", limit).put("p_offset", offset))
        val rows = payload.optJSONArray("sessions") ?: JSONArray()
        return buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnStocktakeSessionSummary(
                    id = id, binId = row.optString("bin_id"), binName = row.optString("bin_name"),
                    warehouseName = row.optString("warehouse_name"), purpose = row.optString("purpose"),
                    status = row.optString("status"), startedAt = row.optString("started_at"),
                    lineCount = row.optInt("line_count"), pendingCount = row.optInt("pending_count"),
                    recountCount = row.optInt("recount_count"), investigationCount = row.optInt("investigation_count"),
                    approvalCount = row.optInt("approval_count"), approvedCount = row.optInt("approved_count"),
                    appliedCount = row.optInt("applied_count")
                ))
            }
        }
    }

    override suspend fun fetchStocktakeEvents(sessionId: String, limit: Int, offset: Int): OwnStocktakeEventPage {
        require(UUID.fromString(sessionId).toString() == sessionId.lowercase())
        require(limit in 1..200 && offset >= 0)
        val payload = stocktakeRpc("/rest/v1/rpc/admin_get_own_stocktake_events",
            JSONObject().put("p_session_id", sessionId).put("p_limit", limit).put("p_offset", offset))
        val rows = payload.optJSONArray("events") ?: JSONArray()
        val events = buildList {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = row.optString("id").trim()
                if (id.isBlank()) continue
                add(OwnStocktakeEvent(
                    id = id,
                    lineId = row.optString("line_id").takeIf { it.isNotBlank() && it != "null" },
                    eventType = row.optString("event_type"),
                    actorId = row.optString("actor_id"),
                    quantity = if (row.isNull("quantity")) null else row.optInt("quantity"),
                    reason = row.optString("reason").takeIf { it.isNotBlank() && it != "null" },
                    createdAt = row.optString("created_at")
                ))
            }
        }
        return OwnStocktakeEventPage(events, payload.optInt("total_count", events.size), payload.optBoolean("has_more"))
    }

    override suspend fun fetchStocktakeActorLabels(actorIds: Set<String>): Map<String, String> {
        if (actorIds.isEmpty()) return emptyMap()
        require(actorIds.size <= 200)
        actorIds.forEach { require(UUID.fromString(it).toString() == it.lowercase()) }
        val payload = stocktakeRpc("/rest/v1/rpc/admin_get_own_stocktake_actor_labels",
            JSONObject().put("p_actor_ids", JSONArray(actorIds.toList())))
        val rows = payload.optJSONArray("actors") ?: JSONArray()
        return buildMap {
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val actorId = row.optString("actor_id").trim()
                val name = row.optString("display_name").trim()
                if (actorId.isNotBlank() && name.isNotBlank()) put(actorId, name)
            }
        }
    }

    override suspend fun cancelStocktakeSession(sessionId: String, reason: String) {
        require(UUID.fromString(sessionId).toString() == sessionId.lowercase())
        require(reason.trim().length in 10..1000)
        stocktakeRpc("/rest/v1/rpc/admin_cancel_own_stocktake_session",
            JSONObject().put("p_session_id", sessionId).put("p_reason", reason.trim()))
    }

    override suspend fun submitBlindCount(lineId: String, quantity: Int) {
        require(quantity >= 0)
        stocktakeRpc("/rest/v1/rpc/admin_submit_own_stocktake_count",
            JSONObject().put("p_line_id", lineId).put("p_quantity", quantity))
    }

    override suspend fun submitIndependentRecount(lineId: String, quantity: Int) {
        require(quantity >= 0)
        stocktakeRpc("/rest/v1/rpc/admin_submit_own_stocktake_recount",
            JSONObject().put("p_line_id", lineId).put("p_quantity", quantity))
    }

    override suspend fun resolveInvestigation(lineId: String, finalQuantity: Int, reason: String) {
        require(finalQuantity >= 0 && reason.trim().length in 10..1000)
        stocktakeRpc("/rest/v1/rpc/admin_resolve_own_stocktake_investigation",
            JSONObject().put("p_line_id", lineId).put("p_final_quantity", finalQuantity).put("p_reason", reason.trim()))
    }

    override suspend fun approveStocktakeLine(lineId: String, reason: String) {
        require(reason.trim().length in 10..1000)
        stocktakeRpc("/rest/v1/rpc/admin_approve_own_stocktake_line",
            JSONObject().put("p_line_id", lineId).put("p_reason", reason.trim()))
    }

    override suspend fun applyStocktakeLine(lineId: String): String {
        val payload = stocktakeRpc("/rest/v1/rpc/admin_apply_own_stocktake_line", JSONObject().put("p_line_id", lineId))
        return payload.optString("status")
    }

    override suspend fun refreshStaleStocktakeLine(lineId: String) {
        stocktakeRpc("/rest/v1/rpc/admin_refresh_stale_own_stocktake_line", JSONObject().put("p_line_id", lineId))
    }

    private suspend fun stocktakeRpc(path: String, body: JSONObject): JSONObject {
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(method = "POST", pathAndQuery = path, body = body.toString())
        )
        requireSuccess(response.statusCode)
        return JSONObject(response.body)
    }

    private fun csvCell(value: String): String =
        "\"" + value.replace("\"", "\"\"").replace("\r", " ").replace("\n", " ") + "\""

    override suspend fun adjustStock(
        productId: String,
        binId: String,
        quantityDelta: Int,
        reason: String,
        requestId: String
    ): String {
        require(productId.isNotBlank()) { "পণ্য নির্বাচন করুন।" }
        require(UUID.fromString(binId).toString() == binId.lowercase())
        require(UUID.fromString(requestId).toString() == requestId.lowercase())
        require(quantityDelta != 0) { "স্টক পরিবর্তনের পরিমাণ শূন্য হতে পারবে না।" }
        require(reason.trim().length in 3..500) { "স্টক পরিবর্তনের কারণ ৩–৫০০ অক্ষরের হতে হবে।" }
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "POST",
                pathAndQuery = ADJUST_STOCK_RPC,
                body = JSONObject()
                    .put("p_request_id", requestId)
                    .put("p_product_id", productId)
                    .put("p_bin_id", binId)
                    .put("p_quantity_delta", quantityDelta)
                    .put("p_reason", reason.trim())
                    .toString()
            )
        )
        requireSuccess(response.statusCode)
        return response.body.trim().trim('"').also { require(it.isNotBlank()) }
    }

    private fun decimalOrZero(row: JSONObject, key: String): BigDecimal =
        if (row.isNull(key)) BigDecimal.ZERO else BigDecimal(row.get(key).toString())

    private fun requireSuccess(statusCode: Int) {
        if (statusCode !in 200..299) throw SupabaseHttpException(statusCode)
    }

    private companion object {
        const val OWN_INVENTORY_SNAPSHOT_RPC_PATH = "/rest/v1/rpc/admin_get_own_inventory_snapshot"
        const val OWN_INVENTORY_MOVEMENTS_RPC_PATH = "/rest/v1/rpc/admin_get_own_inventory_movements"
        const val OWN_INVENTORY_PRODUCT_VARIANTS_RPC_PATH = "/rest/v1/rpc/admin_get_own_inventory_product_variant_refs"
        const val OWN_INVENTORY_EXPORT_MOVEMENTS_RPC_PATH = "/rest/v1/rpc/admin_export_own_inventory_movements"
        const val OWN_INVENTORY_RECONCILIATION_RPC_PATH = "/rest/v1/rpc/admin_get_own_inventory_reconciliation"
        const val OWN_INVENTORY_MOVEMENTS_FILTERED_RPC_PATH = OWN_INVENTORY_MOVEMENTS_RPC_PATH
        const val OWN_INVENTORY_EXPORT_FILTERED_RPC_PATH = OWN_INVENTORY_EXPORT_MOVEMENTS_RPC_PATH
        const val PAGE_SIZE = 500
        const val ACTIVE_BINS_RPC = "/rest/v1/rpc/admin_list_own_active_bins"
        const val ADJUST_STOCK_RPC = "/rest/v1/rpc/admin_adjust_own_product_stock_with_bin"
    }
}
