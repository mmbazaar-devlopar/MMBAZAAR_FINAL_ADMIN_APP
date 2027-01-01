package com.mmbazaar.admin.feature.ownbusiness.orders.presentation

import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnManualOrderRequest
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnManualOrderResult
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderIntakeLine
import com.mmbazaar.admin.feature.ownbusiness.orders.domain.OwnOrderRepository
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProduct
import com.mmbazaar.admin.feature.ownbusiness.products.domain.OwnProductDirectory
import java.math.BigDecimal
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnOrderIntakeState(
    val productsLoading: Boolean = false,
    val products: List<OwnProduct> = emptyList(),
    val lines: List<OwnOrderIntakeLine> = emptyList(),
    val submitting: Boolean = false,
    val error: String? = null,
    val productError: String? = null,
    val result: OwnManualOrderResult? = null,
    val retryRequest: OwnManualOrderRequest? = null
) {
    val subtotalPreview: BigDecimal
        get() = lines.fold(BigDecimal.ZERO) { total, line ->
            val price = products.firstOrNull { it.id == line.productId }?.sellingPrice
                ?: BigDecimal.ZERO
            total + price.multiply(BigDecimal.valueOf(line.quantity.toLong()))
        }
}

class OwnOrderIntakeController(
    private val products: OwnProductDirectory,
    private val orders: OwnOrderRepository,
    private val scope: CoroutineScope
) {
    private val mutableState = MutableStateFlow(OwnOrderIntakeState())
    val state: StateFlow<OwnOrderIntakeState> = mutableState.asStateFlow()

    fun loadProducts() {
        if (mutableState.value.productsLoading || mutableState.value.products.isNotEmpty()) return
        mutableState.value = mutableState.value.copy(productsLoading = true, productError = null)
        scope.launch {
            try {
                val result = products.fetchProducts()
                    .filter { it.isActive && it.id.isNotBlank() }
                    .sortedBy { it.title.lowercase() }
                mutableState.value = mutableState.value.copy(
                    productsLoading = false,
                    products = result,
                    productError = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(productsLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    productsLoading = false,
                    productError = failure.message ?: "নিজস্ব পণ্য ক্যাটালগ লোড করা যায়নি।"
                )
            }
        }
    }

    fun addLine(productId: String, rawQuantity: String) {
        val current = mutableState.value
        if (current.submitting || current.result != null) return
        val product = current.products.firstOrNull { it.id == productId && it.isActive }
            ?: run {
                mutableState.value = current.copy(error = "সক্রিয় Own Business পণ্য নির্বাচন করুন।")
                return
            }
        val quantity = rawQuantity.trim().toIntOrNull()
        if (quantity == null || quantity !in 1..9999) {
            mutableState.value = current.copy(error = "Quantity ১ থেকে ৯৯৯৯-এর মধ্যে হতে হবে।")
            return
        }
        if (current.lines.any { it.productId == product.id }) {
            mutableState.value = current.copy(error = "এই পণ্যটি ইতিমধ্যে তালিকায় আছে। Quantity সম্পাদনা করে পুনরায় যোগ করুন।")
            return
        }
        mutableState.value = current.copy(
            lines = current.lines + OwnOrderIntakeLine(product.id, quantity),
            error = null,
            retryRequest = null
        )
    }

    fun removeLine(productId: String) {
        val current = mutableState.value
        if (current.submitting || current.result != null) return
        mutableState.value = current.copy(
            lines = current.lines.filterNot { it.productId == productId },
            error = null,
            retryRequest = null
        )
    }

    fun submit(
        customerName: String,
        phone: String,
        address: String,
        deliveryDistrict: String,
        deliveryArea: String,
        deliveryPostalCode: String,
        notes: String,
        paymentMethod: String
    ) {
        val current = mutableState.value
        if (current.submitting || current.result != null) return
        val name = customerName.trim()
        val normalizedPhone = phone.trim()
        val normalizedAddress = address.trim()
        val normalizedDistrict = deliveryDistrict.trim()
        val normalizedArea = deliveryArea.trim()
        val normalizedPostalCode = deliveryPostalCode.trim()
        val normalizedNotes = notes.trim()
        val method = paymentMethod.trim()
        if (name.length !in 1..150) return fail("গ্রাহকের নাম ১–১৫০ অক্ষরের মধ্যে লিখুন।")
        if (normalizedPhone.length !in 5..32) return fail("সঠিক ফোন নম্বর লিখুন।")
        if (normalizedAddress.length !in 5..1000) return fail("কমপক্ষে ৫ অক্ষরের ঠিকানা লিখুন।")
        if (normalizedDistrict.length !in 2..100) return fail("ডেলিভারি জেলা ২–১০০ অক্ষরের মধ্যে লিখুন।")
        if (normalizedArea.length > 120 || normalizedPostalCode.length > 20) return fail("এলাকা বা পোস্টাল কোডের দৈর্ঘ্য সঠিক নয়।")
        if (normalizedNotes.length > 2000) return fail("নোট ২০০০ অক্ষরের বেশি হতে পারবে না।")
        if (method.isBlank() || method.length > 40) return fail("পেমেন্ট মাধ্যম নির্বাচন করুন।")
        if (current.lines.isEmpty()) return fail("অর্ডারে অন্তত একটি Own পণ্য যোগ করুন।")

        val previousRequest = current.retryRequest
        val requestMatchesPrevious = previousRequest != null &&
            previousRequest.customerName == name &&
            previousRequest.phone == normalizedPhone &&
            previousRequest.address == normalizedAddress &&
            previousRequest.deliveryDistrict == normalizedDistrict &&
            previousRequest.deliveryArea == normalizedArea &&
            previousRequest.deliveryPostalCode == normalizedPostalCode &&
            previousRequest.notes == normalizedNotes &&
            previousRequest.paymentMethod == method &&
            previousRequest.items == current.lines
        val request = if (requestMatchesPrevious) {
            requireNotNull(previousRequest)
        } else {
            OwnManualOrderRequest(
                idempotencyKey = UUID.randomUUID().toString(),
                customerName = name,
                phone = normalizedPhone,
                address = normalizedAddress,
                deliveryDistrict = normalizedDistrict,
                deliveryArea = normalizedArea,
                deliveryPostalCode = normalizedPostalCode,
                notes = normalizedNotes,
                paymentMethod = method,
                items = current.lines.toList()
            )
        }

        mutableState.value = current.copy(submitting = true, error = null, retryRequest = request)
        scope.launch {
            try {
                val result = orders.createManualOrder(request)
                mutableState.value = mutableState.value.copy(
                    submitting = false,
                    result = result,
                    error = null,
                    retryRequest = null
                )
            } catch (cancelled: CancellationException) {
                mutableState.value = mutableState.value.copy(submitting = false)
                throw cancelled
            } catch (failure: Exception) {
                mutableState.value = mutableState.value.copy(
                    submitting = false,
                    error = failure.message ?: "অর্ডার তৈরি নিশ্চিত করা যায়নি। একই তথ্য দিয়ে নিরাপদ retry করুন।"
                )
            }
        }
    }

    fun clearResult() {
        mutableState.value = OwnOrderIntakeState()
    }

    private fun fail(message: String) {
        mutableState.value = mutableState.value.copy(error = message)
    }
}
