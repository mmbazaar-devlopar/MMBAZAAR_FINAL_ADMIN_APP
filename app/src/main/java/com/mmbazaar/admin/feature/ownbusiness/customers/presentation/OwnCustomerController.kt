package com.mmbazaar.admin.feature.ownbusiness.customers.presentation

import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.OwnCustomerContact
import com.mmbazaar.admin.feature.ownbusiness.customers.domain.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OwnCustomerState(
    val loading: Boolean = false,
    val customers: List<OwnCustomerContact> = emptyList(),
    val query: String = "",
    val hasMore: Boolean = true,
    val error: String? = null,
    val permissionDenied: Boolean = false,
    val saving: Boolean = false,
    val profile: OwnCustomerProfile? = null,
    val supportTickets: List<OwnSupportTicket> = emptyList(),
    val ticketDetail: OwnSupportTicketDetail? = null,
    val crmError: String? = null,
    val crmNotice: String? = null,
    val privacyRequests: List<OwnCustomerPrivacyRequest> = emptyList(),
    val responseTemplates: List<OwnSupportResponseTemplate> = emptyList(),
    val responseTemplateQueue: List<OwnSupportResponseTemplate> = emptyList(),
    val exportReady: Boolean = false,
    val feedback: List<OwnCustomerFeedback> = emptyList(),
    val mergeRequests: List<OwnCustomerMergeRequest> = emptyList(),
    val supportNotificationQueue: List<OwnSupportNotificationQueueItem> = emptyList(),
    val supportNotificationQueueLoading: Boolean = false
)

class OwnCustomerController(
    private val repository: OwnCustomerRepository,
    private val scope: CoroutineScope
) {
    private val mutable = MutableStateFlow(OwnCustomerState())
    val state: StateFlow<OwnCustomerState> = mutable.asStateFlow()
    private val pageSize = 50
    private var nextOffset = 0
    private var searchJob: Job? = null

    fun load(refresh: Boolean = true) {
        val current = mutable.value
        if (current.loading || (!refresh && !current.hasMore)) return
        val offset = if (refresh) 0 else nextOffset
        mutable.value = current.copy(
            loading = true,
            error = null,
            permissionDenied = false,
            customers = if (refresh) emptyList() else current.customers
        )
        scope.launch {
            try {
                val page = repository.fetchCustomersPage(offset, pageSize, current.query.trim())
                nextOffset = offset + page.size
                mutable.value = mutable.value.copy(
                    loading = false,
                    customers = if (refresh) page else mutable.value.customers + page,
                    hasMore = page.size == pageSize,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(loading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    loading = false,
                    permissionDenied = failure is SupabaseHttpException &&
                        (failure.statusCode == 401 || failure.statusCode == 403),
                    error = failure.message ?: "নিজস্ব গ্রাহকের তালিকা লোড করা যায়নি।"
                )
            }
        }
    }

    fun search(value: String) {
        mutable.value = mutable.value.copy(query = value)
        searchJob?.cancel()
        searchJob = scope.launch {
            delay(300)
            while (mutable.value.loading) delay(50)
            load(refresh = true)
        }
    }

    fun openProfile(customerKey: String) {
        scope.launch {
            try {
                val profile = repository.fetchCustomerProfile(customerKey)
                mutable.value = mutable.value.copy(profile = profile, crmError = null, crmNotice = null)
                loadSupportTickets(customerKey)
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(crmError = failure.message ?: "Customer profile লোড হয়নি।")
            }
        }
    }

    fun saveProfile(customerKey: String, name: String, email: String, language: String, notes: String) =
        mutateCrm("Customer profile সংরক্ষিত হয়েছে।") {
            repository.saveCustomerProfile(customerKey, name, email, language, notes)
            customerKey
        }

    fun saveAddress(customerKey: String, draft: OwnCustomerAddressDraft) =
        mutateCrm("Customer address সংরক্ষিত হয়েছে।") {
            require(draft.recipientName.isNotBlank() && draft.addressLine.isNotBlank())
            repository.saveCustomerAddress(customerKey, draft)
        }

    fun archiveAddress(addressId: String, reason: String) =
        mutateCrm("Customer address archive হয়েছে।") {
            repository.archiveCustomerAddress(addressId, reason)
            addressId
        }

    fun recordConsent(customerKey: String, channel: String, granted: Boolean, source: String, evidence: String) =
        mutateCrm(if (granted) "Communication consent recorded হয়েছে।" else "Communication consent revoked হয়েছে।") {
            require(source.isNotBlank()) { "Consent source আবশ্যক।" }
            repository.recordCustomerConsent(
                java.util.UUID.randomUUID().toString(), customerKey, channel, granted, source, evidence
            )
        }

    fun loadSupportTickets(customerKey: String = "") {
        scope.launch {
            try {
                mutable.value = mutable.value.copy(
                    supportTickets = repository.fetchSupportTickets("all", customerKey, 0, 100),
                    crmError = null
                )
                loadSupportNotificationQueue()
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(crmError = failure.message ?: "Support tickets লোড হয়নি।")
            }
        }
    }

    fun createSupportTicket(
        customerKey: String, category: String, priority: String, subject: String,
        description: String, orderId: String, slaTargetAt: String?
    ) = mutateCrm("Support ticket তৈরি হয়েছে।") {
        repository.createSupportTicket(customerKey, category, priority, subject, description, orderId, slaTargetAt)
    }

    fun updateSupportTicket(id: String, status: String, assignedTo: String?, slaTargetAt: String?, reason: String) =
        mutateCrm("Support ticket update হয়েছে।") {
            repository.updateSupportTicket(id, status, assignedTo, slaTargetAt, reason)
            id
        }

    fun openTicket(id: String) {
        scope.launch {
            try {
                mutable.value = mutable.value.copy(ticketDetail = repository.fetchSupportTicketDetail(id), crmError = null)
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(crmError = failure.message ?: "Ticket detail লোড হয়নি।")
            }
        }
    }

    fun createSupportTicketSatisfactionSurvey(ticketId: String, templateId: String, channel: String) {
        mutateTicketDetail(ticketId, "Consent-checked satisfaction survey invitation queued.") {
            repository.createSupportTicketSatisfactionSurvey(ticketId, templateId, channel)
        }
    }

    fun createSupportTicketRootCause(
        ticketId: String, surveyId: String?, code: String, severity: String,
        description: String, owner: String?, dueAt: String?
    ) {
        mutateTicketDetail(ticketId, "Complaint root cause created and assigned.") {
            repository.createSupportTicketRootCause(ticketId, surveyId, code, severity, description, owner, dueAt)
        }
    }

    fun updateSupportTicketRootCause(
        ticketId: String, rootCauseId: String, expectedVersion: Long, status: String,
        owner: String?, dueAt: String?, resolutionNote: String
    ) {
        mutateTicketDetail(ticketId, "Complaint root cause updated.") {
            repository.updateSupportTicketRootCause(rootCauseId, expectedVersion, status, owner, dueAt, resolutionNote)
        }
    }

    private fun mutateTicketDetail(ticketId: String, successMessage: String, action: suspend () -> Unit) {
        if (mutable.value.crmMutationLoading || ticketId.isBlank()) return
        mutable.value = mutable.value.copy(crmMutationLoading = true, crmError = null)
        scope.launch {
            try {
                action()
                val detail = repository.fetchSupportTicketDetail(ticketId)
                val queue = repository.fetchSupportNotificationQueue()
                mutable.value = mutable.value.copy(
                    crmMutationLoading = false, ticketDetail = detail,
                    supportNotificationQueue = queue, crmNotice = successMessage, crmError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(crmMutationLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    crmMutationLoading = false,
                    crmError = failure.message ?: "Support ticket operation could not be saved."
                )
            }
        }
    }

    fun recordSupportTicketCallAttempt(
        ticketId: String,
        outcome: String,
        durationSeconds: Int,
        followUpAt: String?,
        note: String
    ) {
        if (mutable.value.crmMutationLoading || ticketId.isBlank()) return
        mutable.value = mutable.value.copy(crmMutationLoading = true, crmError = null)
        scope.launch {
            try {
                repository.recordSupportTicketCallAttempt(ticketId, outcome, durationSeconds, followUpAt, note)
                val detail = repository.fetchSupportTicketDetail(ticketId)
                mutable.value = mutable.value.copy(
                    crmMutationLoading = false,
                    ticketDetail = detail,
                    crmError = null
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(crmMutationLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    crmMutationLoading = false,
                    crmError = failure.message ?: "Support call attempt could not be recorded."
                )
            }
        }
    }

    fun loadMergeRequests() {
        scope.launch {
            try {
                mutable.value = mutable.value.copy(mergeRequests = repository.fetchCustomerMergeRequests(), crmError = null)
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(crmError = failure.message ?: "Customer merge queue লোড হয়নি।")
            }
        }
    }

    fun requestCustomerMerge(sourceKey: String, targetKey: String, reason: String) =
        mutateCrm("Customer merge request জমা হয়েছে।") {
            repository.requestCustomerMerge(sourceKey, targetKey, reason)
        }

    fun reviewCustomerMerge(
        id: String, expectedVersion: Long, approve: Boolean, reason: String, resolutionJson: String = "{}"
    ) = mutateCrm("Customer merge review সম্পন্ন হয়েছে।") {
        repository.reviewCustomerMerge(id, expectedVersion, approve, reason, resolutionJson)
        id
    }

    fun loadFeedback(status: String = "all") {
        scope.launch {
            try {
                mutable.value = mutable.value.copy(feedback = repository.fetchCustomerFeedback(status), crmError = null)
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(crmError = failure.message ?: "Customer feedback লোড হয়নি।")
            }
        }
    }

    fun recordFeedback(customerKey: String, rating: Int, comment: String, source: String, orderId: String, productId: String) =
        mutateCrm("Customer feedback moderation queue-তে জমা হয়েছে।") {
            repository.recordCustomerFeedback(customerKey, rating, comment, source, orderId, productId)
        }

    fun reviewFeedback(id: String, approve: Boolean, reason: String) =
        mutateCrm("Customer feedback review সম্পন্ন হয়েছে।") {
            repository.reviewCustomerFeedback(id, approve, reason)
            id
        }

    fun loadPrivacyRequests() {
        scope.launch {
            try {
                mutable.value = mutable.value.copy(privacyRequests = repository.fetchPrivacyRequests(), crmError = null)
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(crmError = failure.message ?: "Privacy request queue লোড হয়নি।")
            }
        }
    }

    fun createPrivacyRequest(customerKey: String, type: String, reason: String) =
        mutateCrm("Privacy request জমা হয়েছে।") {
            repository.createPrivacyRequest(customerKey, type, reason)
        }

    fun reviewPrivacyRequest(id: String, decision: String, reason: String) =
        mutateCrm("Privacy request review হয়েছে।") {
            repository.reviewPrivacyRequest(id, decision, reason)
            id
        }

    fun exportCustomerData(requestId: String) {
        scope.launch {
            try {
                val profile = repository.exportCustomerData(requestId)
                mutable.value = mutable.value.copy(profile = profile, exportReady = true, crmNotice = "Approved customer data export তৈরি হয়েছে।")
                loadPrivacyRequests()
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(crmError = failure.message ?: "Customer export তৈরি হয়নি।")
            }
        }
    }

    fun loadResponseTemplates(locale: String = "all") {
        scope.launch {
            try {
                val approved = repository.fetchApprovedResponseTemplates(locale)
                val queue = repository.fetchResponseTemplateQueue()
                mutable.value = mutable.value.copy(
                    responseTemplates = approved, responseTemplateQueue = queue, crmError = null
                )
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(crmError = failure.message ?: "Response templates লোড হয়নি।")
            }
        }
    }

    fun createResponseTemplate(code: String, title: String, category: String, locale: String, body: String) =
        mutateCrm("Response template review queue-তে জমা হয়েছে।") {
            repository.createResponseTemplate(code, title, category, locale, body)
        }

    fun reviewResponseTemplate(id: String, approve: Boolean, reason: String) =
        mutateCrm("Response template review সম্পন্ন হয়েছে।") {
            repository.reviewResponseTemplate(id, approve, reason)
            id
        }

    fun addTicketMessage(
        id: String, visibility: String, body: String, templateId: String?, channel: String
    ) = mutateCrm(
        if (visibility == "customer") "Customer message consent-gated outbox-এ queue হয়েছে; provider worker delivery পরিচালনা করবে।"
        else "Internal ticket note সংরক্ষিত হয়েছে।"
    ) {
        repository.addSupportTicketMessage(id, visibility, body, templateId, channel)
    }

    fun loadSupportNotificationQueue(status: String = "all") {
        if (mutable.value.supportNotificationQueueLoading) return
        mutable.value = mutable.value.copy(supportNotificationQueueLoading = true)
        scope.launch {
            try {
                val queue = repository.fetchSupportNotificationQueue(status)
                mutable.value = mutable.value.copy(
                    supportNotificationQueueLoading = false,
                    supportNotificationQueue = queue
                )
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(supportNotificationQueueLoading = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(
                    supportNotificationQueueLoading = false,
                    crmError = failure.message ?: "Support notification queue could not be loaded."
                )
            }
        }
    }

    fun retrySupportNotification(outboxId: String, reason: String) =
        mutateCrm("Notification retry queue-তে ফেরত পাঠানো হয়েছে।") {
            repository.retrySupportNotification(outboxId, reason)
            outboxId
        }

    fun escalateTicket(id: String, reason: String) =
        mutateCrm("Support ticket priority escalate হয়েছে।") {
            repository.escalateSupportTicket(id, reason)
            id
        }

    private fun mutateCrm(message: String, operation: suspend () -> String) {
        if (mutable.value.saving) return
        mutable.value = mutable.value.copy(saving = true, crmError = null, crmNotice = null)
        scope.launch {
            try {
                val result = operation()
                val key = mutable.value.profile?.customerKey ?: result
                mutable.value = mutable.value.copy(saving = false, crmNotice = message)
                if (key.startsWith("user:") || key.startsWith("phone:") || key.startsWith("order:")) {
                    openProfile(key)
                }
                loadSupportTickets()
                loadSupportNotificationQueue()
                loadPrivacyRequests()
                loadResponseTemplates()
                loadFeedback()
                loadMergeRequests()
            } catch (cancelled: CancellationException) {
                mutable.value = mutable.value.copy(saving = false)
                throw cancelled
            } catch (failure: Exception) {
                mutable.value = mutable.value.copy(saving = false, crmError = failure.message ?: "CRM operation সম্পন্ন হয়নি।")
            }
        }
    }

    fun loadMore() = load(refresh = false)
}
