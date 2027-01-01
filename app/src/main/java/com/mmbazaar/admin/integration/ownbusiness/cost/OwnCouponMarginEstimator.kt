package com.mmbazaar.admin.integration.ownbusiness.cost

import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponMarginLine
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreview
import com.mmbazaar.admin.feature.ownbusiness.marketing.domain.OwnCouponPreviewLine
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.CancellationException

class OwnCouponMarginEstimator(
    private val costEvidenceProvider: OwnProductCostEvidenceProvider
) {
    suspend fun enrich(
        preview: OwnCouponPreview,
        cart: List<OwnCouponPreviewLine>
    ): OwnCouponPreview {
        if (!preview.eligible) {
            return preview.copy(
                marginStatus = "quote_blocked",
                marginNote = "Coupon quote is blocked; product margin was not calculated."
            )
        }
        val evidence = try {
            costEvidenceProvider.fetchCostEvidence(cart.map { it.productId })
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            return unavailable(preview, emptyList(), "Cost evidence could not be loaded; quote is unchanged and margin remains unavailable.")
        }
        val byId = evidence.associateBy { it.productId }
        if (byId.size != cart.size || cart.any { it.productId !in byId }) {
            return unavailable(preview, emptyList(), "Cost evidence is incomplete for one or more Own products.")
        }
        val sourceLines = cart.map { line -> line to byId.getValue(line.productId) }
        if (sourceLines.any { (_, item) -> !item.isActive }) {
            return unavailable(preview, emptyList(), "Inactive Own products cannot be used for a margin estimate.")
        }

        val evidenceSubtotal = sourceLines.fold(BigDecimal.ZERO) { total, (line, item) ->
            total.add(item.sellingPrice.multiply(BigDecimal.valueOf(line.quantity.toLong())))
        }.setScale(2, RoundingMode.HALF_UP)
        if (evidenceSubtotal.compareTo(preview.subtotal.setScale(2, RoundingMode.HALF_UP)) != 0) {
            return unavailable(preview, emptyList(), "Product price changed between quote and cost evidence reads; refresh the quote.")
        }

        val discountAllocations = allocateDiscount(sourceLines.map { (line, item) ->
            item.sellingPrice.multiply(BigDecimal.valueOf(line.quantity.toLong())).setScale(2, RoundingMode.HALF_UP)
        }, preview.discountAmount)
        val lines = sourceLines.mapIndexed { index, (cartLine, item) ->
            val lineSubtotal = item.sellingPrice.multiply(BigDecimal.valueOf(cartLine.quantity.toLong()))
                .setScale(2, RoundingMode.HALF_UP)
            val discount = discountAllocations[index]
            val eligible = item.marginEligible && item.verifiedUnitCost != null &&
                item.currentStock >= cartLine.quantity && item.openingBalanceVerified
            if (!eligible) {
                OwnCouponMarginLine(
                    productId = item.productId,
                    productTitle = item.productTitle,
                    quantity = cartLine.quantity,
                    lineSubtotal = lineSubtotal,
                    allocatedDiscount = discount,
                    verifiedUnitCost = null,
                    estimatedCost = null,
                    estimatedMargin = null,
                    status = if (item.currentStock < cartLine.quantity) "insufficient_current_stock" else item.costStatus
                )
            } else {
                val cost = item.verifiedUnitCost!!.multiply(BigDecimal.valueOf(cartLine.quantity.toLong()))
                    .setScale(2, RoundingMode.HALF_UP)
                OwnCouponMarginLine(
                    productId = item.productId,
                    productTitle = item.productTitle,
                    quantity = cartLine.quantity,
                    lineSubtotal = lineSubtotal,
                    allocatedDiscount = discount,
                    verifiedUnitCost = item.verifiedUnitCost,
                    estimatedCost = cost,
                    estimatedMargin = lineSubtotal.subtract(discount).subtract(cost).setScale(2, RoundingMode.HALF_UP),
                    status = "verified"
                )
            }
        }

        if (lines.any { it.status != "verified" }) {
            return unavailable(
                preview, lines,
                "Margin total is unavailable because at least one cart line has missing, stale, unapproved or insufficient-stock cost evidence."
            )
        }
        val totalCost = lines.fold(BigDecimal.ZERO) { total, line -> total.add(line.estimatedCost ?: BigDecimal.ZERO) }
            .setScale(2, RoundingMode.HALF_UP)
        val margin = lines.fold(BigDecimal.ZERO) { total, line -> total.add(line.estimatedMargin ?: BigDecimal.ZERO) }
            .setScale(2, RoundingMode.HALF_UP)
        return preview.copy(
            marginStatus = "verified_cost_snapshot",
            marginNote = "Estimated product margin after coupon discount; excludes delivery, payment fees, tax, returns and operating overhead.",
            marginLines = lines,
            estimatedCostTotal = totalCost,
            estimatedMarginAfterDiscount = margin
        )
    }

    private fun allocateDiscount(subtotals: List<BigDecimal>, discount: BigDecimal): List<BigDecimal> {
        if (subtotals.isEmpty()) return emptyList()
        val total = subtotals.fold(BigDecimal.ZERO, BigDecimal::add)
        if (total <= BigDecimal.ZERO || discount <= BigDecimal.ZERO) return subtotals.map { BigDecimal.ZERO.setScale(2) }
        var allocated = BigDecimal.ZERO.setScale(2)
        return subtotals.mapIndexed { index, subtotal ->
            val amount = if (index == subtotals.lastIndex) {
                discount.subtract(allocated).setScale(2, RoundingMode.HALF_UP)
            } else {
                discount.multiply(subtotal).divide(total, 2, RoundingMode.HALF_UP)
            }
            allocated = allocated.add(amount)
            amount
        }
    }

    private fun unavailable(
        preview: OwnCouponPreview,
        lines: List<OwnCouponMarginLine>,
        reason: String
    ) = preview.copy(
        marginStatus = "unavailable",
        marginNote = reason,
        marginLines = lines,
        estimatedCostTotal = null,
        estimatedMarginAfterDiscount = null
    )
}
