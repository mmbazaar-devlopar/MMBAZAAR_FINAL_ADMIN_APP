package com.mmbazaar.admin.feature.supplier.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.supplier.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SupplierOnboardingState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val snapshot: SupplierOnboardingSnapshot? = null,
    val paymentDestinations: List<SupplierPaymentDestination> = emptyList(),
    val integrationSyncRuns: List<SupplierIntegrationSyncRun> = emptyList(),
    val integrationHistoryError: String? = null,
    val error: String? = null,
    val financeError: String? = null,
    val notice: String? = null
)

class SupplierOnboardingController(
    private val supplierId: String,
    private val repository: SupplierOnboardingRepository,
    private val scope: CoroutineScope
) {
    private var financeEnabled = false
    private val mutable = MutableStateFlow(SupplierOnboardingState())
    val state: StateFlow<SupplierOnboardingState> = mutable.asStateFlow()

    fun load() {
        if (mutable.value.loading || mutable.value.saving) return
        mutable.value = mutable.value.copy(loading = true, error = null, notice = null)
        scope.launch {
            try {
                val snapshot = repository.fetchOnboarding(supplierId)
                val history = runCatching { repository.fetchIntegrationSyncRuns(supplierId) }
                mutable.value = mutable.value.copy(
                    loading = false,
                    snapshot = snapshot,
                    integrationSyncRuns = history.getOrDefault(emptyList()),
                    integrationHistoryError = history.exceptionOrNull()?.message,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    error = failure.message ?: "Supplier onboarding data লোড হয়নি।"
                )
            }
        }
    }

    fun saveBusinessProfile(
        legalName: String, registration: String, taxId: String, contact: String,
        email: String, capabilities: String, leadDays: String, workingHoursJson: String, nextReviewAt: String
    ) = mutate("Supplier business profile সংরক্ষিত হয়েছে।") {
        val current = mutable.value.snapshot?.business ?: SupplierBusinessProfile(
            supplierId, "", "", "", "", "", emptyList(), null, "{}", emptyList(), "applicant", null, ""
        )
        val lead = leadDays.trim().takeIf(String::isNotBlank)?.toInt()
        repository.saveBusinessProfile(current.copy(
            legalName = legalName.trim(), registrationNumber = registration.trim(),
            taxIdentifier = taxId.trim(), contactPerson = contact.trim(), email = email.trim(),
            serviceCapabilities = capabilities.split(',').map(String::trim).filter(String::isNotBlank).distinct(),
            deliveryLeadTimeDays = lead, workingHoursJson = workingHoursJson.ifBlank { "{}" },
            nextReviewAt = nextReviewAt.trim().ifBlank { null }
        ))
    }

    fun saveServiceArea(code: String, name: String, coverage: String, leadDays: String, capabilities: String) =
        mutate("Supplier service area সংরক্ষিত হয়েছে।") {
            repository.saveServiceArea(SupplierServiceArea(
                id = "", supplierId = supplierId, areaCode = code.trim(), areaName = name.trim(),
                coverageType = coverage, leadTimeDays = leadDays.trim().takeIf(String::isNotBlank)?.toInt(),
                capabilities = capabilities.split(',').map(String::trim).filter(String::isNotBlank).distinct(),
                status = "active"
            ))
        }

    fun uploadDocument(documentType: String, fileName: String, mimeType: String, bytes: ByteArray, expiryDate: String?) =
        mutate("KYC document private storage-এ upload ও register হয়েছে।") {
            repository.uploadKycDocument(supplierId, documentType, fileName, mimeType, bytes, expiryDate)
        }

    fun reviewDocument(id: String, decision: String, reason: String) =
        mutate("KYC document review সংরক্ষিত হয়েছে।") {
            repository.reviewKycDocument(id, decision, reason)
        }

    fun createAgreement(code: String, version: String, termsJson: String, documentReference: String, from: String, to: String) =
        mutate("Supplier agreement draft তৈরি হয়েছে।") {
            repository.createAgreement(supplierId, code, version, termsJson, documentReference,
                from.trim().ifBlank { null }, to.trim().ifBlank { null })
        }

    fun acceptAgreement(id: String, evidenceReason: String) =
        mutate("Supplier agreement acceptance record হয়েছে।") {
            repository.acceptAgreement(id, evidenceReason)
        }

    fun setLifecycleStatus(status: String, reason: String, nextReviewAt: String) =
        mutate("Supplier lifecycle status update হয়েছে।") {
            repository.setLifecycleStatus(supplierId, status, reason, nextReviewAt.trim().ifBlank { null })
        }

    fun saveIntegration(provider: String, endpoint: String, authMode: String, secretReference: String, enabled: Boolean, interval: String) =
        mutate("Supplier integration configuration সংরক্ষিত হয়েছে; sync চালু হয়নি।") {
            repository.saveIntegration(supplierId, provider, endpoint, authMode, secretReference, enabled,
                interval.toInt())
        }

    fun enableFinanceAccess() { financeEnabled = true; loadPaymentDestinations() }

    fun loadPaymentDestinations() {
        scope.launch {
            try {
                mutable.value = mutable.value.copy(
                    paymentDestinations = repository.fetchPaymentDestinations(supplierId),
                    financeError = null
                )
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(financeError = failure.message ?: "Payment destination লোড হয়নি।")
            }
        }
    }

    fun reviewPaymentDestination(id: String, decision: String, reason: String) =
        mutate("Supplier payment destination review সংরক্ষিত হয়েছে।") {
            repository.reviewPaymentDestination(id, decision, reason)
        }

    fun savePaymentDestination(provider: String, beneficiary: String, masked: String, secretReference: String) =
        mutate("Supplier payment destination secret reference সংরক্ষিত হয়েছে।") {
            repository.savePaymentDestination(supplierId, provider, beneficiary, masked, secretReference)
        }

    fun signedDocumentUrl(path: String, onResult: (String) -> Unit) {
        scope.launch {
            try {
                onResult(repository.createKycDocumentSignedUrl(path))
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(error = failure.message ?: "KYC document preview unavailable.")
            }
        }
    }

    private fun mutate(message: String, operation: suspend () -> Any?) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, error = null, notice = null)
        scope.launch {
            try {
                operation()
                mutable.value = mutable.value.copy(saving = false, notice = message)
                load()
                if (financeEnabled) loadPaymentDestinations()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    saving = false,
                    error = failure.message ?: "Supplier onboarding operation failed."
                )
            }
        }
    }
}
