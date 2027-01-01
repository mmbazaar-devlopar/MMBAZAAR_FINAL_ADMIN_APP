package com.mmbazaar.admin.feature.ownbusiness.customers.domain

import java.math.BigDecimal

data class OwnCustomerContact(
    val customerKey: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val orderCount: Long,
    val lastOrderAt: String
)

data class OwnCustomerAddress(
    val id: String, val label: String, val recipientName: String, val phone: String,
    val addressLine: String, val area: String, val city: String, val postalCode: String,
    val deliveryInstruction: String, val isDefault: Boolean
)

data class OwnCustomerConsent(
    val channel: String, val granted: Boolean, val source: String,
    val evidenceReference: String, val recordedAt: String
)

data class OwnCustomerProfile(
    val customerKey: String, val displayName: String, val email: String,
    val preferredLanguage: String, val notes: String,
    val phoneVerificationStatus: String, val emailVerificationStatus: String,
    val addresses: List<OwnCustomerAddress>, val consents: List<OwnCustomerConsent>,
    val orders: List<OwnCustomerOrderHistory>, val tickets: List<OwnSupportTicket> = emptyList()
)

data class OwnSupportTicket(
    val id: String, val ticketNumber: String, val customerKey: String,
    val orderId: String, val category: String, val priority: String,
    val subject: String, val description: String, val status: String,
    val assignedTo: String?, val slaTargetAt: String?, val createdAt: String
)

data class OwnSupportTicketEvent(
    val id: String, val eventType: String, val previousStatus: String,
    val newStatus: String, val reason: String, val createdAt: String
)

data class OwnSupportTicketMessage(
    val id: String, val visibility: String, val body: String,
    val deliveryStatus: String, val createdAt: String,
    val channel: String = "", val outboxId: String = "", val attempts: Int = 0,
    val lastErrorCode: String = "", val nextAttemptAt: String = ""
)
data class OwnSupportNotificationQueueItem(
    val outboxId: String, val ticketId: String, val messageId: String,
    val channel: String, val status: String, val attempts: Int, val maxAttempts: Int,
    val nextAttemptAt: String, val providerReference: String, val lastErrorCode: String,
    val createdAt: String, val ticketNumber: String, val customerKey: String
)
data class OwnSupportTicketCallAttempt(
    val id: String, val outcome: String, val contactChannel: String,
    val durationSeconds: Int, val followUpAt: String, val note: String,
    val actorId: String, val attemptedAt: String
)
data class OwnSupportTicketSatisfactionSurvey(
    val id: String, val channel: String, val status: String, val rating: Int?,
    val reasonCode: String, val comment: String, val expiresAt: String,
    val createdAt: String, val sentAt: String, val respondedAt: String
)
data class OwnSupportTicketRootCause(
    val id: String, val surveyId: String, val rootCauseCode: String, val severity: String,
    val description: String, val actionOwner: String, val dueAt: String, val status: String,
    val resolutionNote: String, val version: Long, val createdAt: String, val updatedAt: String
)
data class OwnSupportTicketDetail(
    val ticket: OwnSupportTicket, val events: List<OwnSupportTicketEvent>,
    val messages: List<OwnSupportTicketMessage> = emptyList(), val slaState: String = "not_configured",
    val callAttempts: List<OwnSupportTicketCallAttempt> = emptyList(),
    val callAttemptsTotalCount: Int = callAttempts.size,
    val callAttemptsTruncated: Boolean = false,
    val surveys: List<OwnSupportTicketSatisfactionSurvey> = emptyList(),
    val rootCauses: List<OwnSupportTicketRootCause> = emptyList()
)
data class OwnCustomerPrivacyRequest(
    val id: String, val requestNumber: String, val customerKey: String,
    val requestType: String, val status: String, val reason: String, val createdAt: String
)
data class OwnSupportResponseTemplate(
    val id: String, val code: String, val title: String, val category: String,
    val locale: String, val body: String, val status: String = "approved"
)

data class OwnKnowledgeArticleDraft(
    val articleType: String,
    val audience: String,
    val locale: String,
    val category: String,
    val title: String,
    val summary: String,
    val bodyMarkdown: String,
    val tags: List<String>,
    val changeReason: String
)

data class OwnKnowledgeArticleRevision(
    val version: Long,
    val title: String,
    val summary: String,
    val category: String,
    val locale: String,
    val articleType: String,
    val audience: String,
    val changeReason: String,
    val createdBy: String,
    val createdAt: String
)

data class OwnKnowledgeArticleEvent(
    val eventType: String,
    val fromStatus: String,
    val toStatus: String,
    val version: Long,
    val reason: String,
    val actorId: String,
    val createdAt: String
)

data class OwnKnowledgeArticlePublishedSnapshot(
    val version: Long,
    val title: String,
    val summary: String,
    val category: String,
    val bodyMarkdown: String,
    val tags: List<String>
)

data class OwnKnowledgeArticle(
    val id: String,
    val articleType: String,
    val audience: String,
    val locale: String,
    val category: String,
    val title: String,
    val summary: String,
    val bodyMarkdown: String,
    val tags: List<String>,
    val status: String,
    val version: Long,
    val contentVersion: Long,
    val publishedVersion: Long?,
    val createdBy: String,
    val updatedBy: String,
    val publishedBy: String,
    val createdAt: String,
    val updatedAt: String,
    val publishedAt: String,
    val publishedSnapshot: OwnKnowledgeArticlePublishedSnapshot? = null,
    val revisionCount: Int = 0,
    val events: List<OwnKnowledgeArticleEvent> = emptyList(),
    val revisions: List<OwnKnowledgeArticleRevision> = emptyList(),
    val eventTotalCount: Int = events.size,
    val eventHistoryTruncated: Boolean = false,
    val revisionTotalCount: Int = revisions.size,
    val revisionHistoryTruncated: Boolean = false
)

data class OwnKnowledgeArticlePage(
    val items: List<OwnKnowledgeArticle>,
    val totalCount: Int,
    val hasMore: Boolean
)

interface OwnCustomerRepository {
    suspend fun fetchCustomersPage(offset: Int, limit: Int, query: String): List<OwnCustomerContact>
    suspend fun fetchCustomerProfile(customerKey: String): OwnCustomerProfile
    suspend fun saveCustomerProfile(customerKey: String, displayName: String, email: String, language: String, notes: String)
    suspend fun saveCustomerAddress(customerKey: String, address: OwnCustomerAddressDraft): String
    suspend fun archiveCustomerAddress(addressId: String, reason: String)
    suspend fun recordCustomerConsent(requestId: String, customerKey: String, channel: String, granted: Boolean, source: String, evidenceReference: String): String
    suspend fun fetchSupportTickets(status: String, query: String, offset: Int, limit: Int): List<OwnSupportTicket>
    suspend fun createSupportTicket(customerKey: String, category: String, priority: String, subject: String, description: String, orderId: String, slaTargetAt: String?): String
    suspend fun updateSupportTicket(id: String, status: String, assignedTo: String?, slaTargetAt: String?, reason: String)
    suspend fun fetchSupportTicketDetail(id: String): OwnSupportTicketDetail
    suspend fun recordSupportTicketCallAttempt(
        ticketId: String, outcome: String, durationSeconds: Int, followUpAt: String?, note: String
    )
    suspend fun addSupportTicketMessage(
        ticketId: String, visibility: String, body: String, templateId: String?, channel: String
    ): String
    suspend fun fetchSupportNotificationQueue(status: String = "all"): List<OwnSupportNotificationQueueItem>
    suspend fun retrySupportNotification(outboxId: String, reason: String)
    suspend fun createSupportTicketSatisfactionSurvey(ticketId: String, templateId: String, channel: String): String
    suspend fun createSupportTicketRootCause(
        ticketId: String, surveyId: String?, rootCauseCode: String, severity: String,
        description: String, actionOwner: String?, dueAt: String?
    ): String
    suspend fun updateSupportTicketRootCause(
        rootCauseId: String, expectedVersion: Long, status: String, actionOwner: String?,
        dueAt: String?, resolutionNote: String
    )
    suspend fun escalateSupportTicket(id: String, reason: String)
    suspend fun addSupportTicketMessage(id: String, visibility: String, body: String, templateId: String?): String
    suspend fun createResponseTemplate(code: String, title: String, category: String, locale: String, body: String): String
    suspend fun reviewResponseTemplate(id: String, approve: Boolean, reason: String)
    suspend fun fetchApprovedResponseTemplates(locale: String = "all"): List<OwnSupportResponseTemplate>
    suspend fun fetchResponseTemplateQueue(): List<OwnSupportResponseTemplate>
    suspend fun createPrivacyRequest(customerKey: String, type: String, reason: String): String
    suspend fun reviewPrivacyRequest(id: String, decision: String, reason: String)
    suspend fun fetchPrivacyRequests(status: String = "all"): List<OwnCustomerPrivacyRequest>
    suspend fun exportCustomerData(requestId: String): OwnCustomerProfile
    suspend fun recordCustomerFeedback(customerKey: String, rating: Int, comment: String, source: String, orderId: String, productId: String): String
    suspend fun reviewCustomerFeedback(id: String, approve: Boolean, reason: String)
    suspend fun fetchCustomerFeedback(status: String = "all"): List<OwnCustomerFeedback>
    suspend fun fetchCustomerExperienceReport(fromDate: String, toDate: String): OwnCustomerExperienceReport
    suspend fun fetchCustomerReturnReport(fromDate: String, toDate: String): OwnCustomerReturnReport
    suspend fun requestCustomerMerge(sourceKey: String, targetKey: String, reason: String): String
    suspend fun reviewCustomerMerge(
        id: String, expectedVersion: Long, approve: Boolean, reason: String, resolutionJson: String = "{}"
    )
    suspend fun fetchCustomerMergeRequests(status: String = "all"): List<OwnCustomerMergeRequest>
    suspend fun searchOwnKnowledgeArticles(
        query: String, articleType: String, audience: String, locale: String,
        status: String, offset: Int, limit: Int
    ): OwnKnowledgeArticlePage
    suspend fun getOwnKnowledgeArticle(articleId: String): OwnKnowledgeArticle
    suspend fun saveOwnKnowledgeArticle(
        articleId: String?, expectedVersion: Long?, draft: OwnKnowledgeArticleDraft
    ): OwnKnowledgeArticle
    suspend fun transitionOwnKnowledgeArticle(
        articleId: String, expectedVersion: Long, action: String, reason: String
    ): OwnKnowledgeArticle
}

data class OwnCustomerAddressDraft(
    val id: String? = null, val label: String = "", val recipientName: String,
    val phone: String = "", val addressLine: String, val area: String = "",
    val city: String = "", val postalCode: String = "",
    val deliveryInstruction: String = "", val isDefault: Boolean = false
)

data class OwnCustomerOrderHistory(
    val orderId: String, val status: String, val createdAt: String,
    val phone: String, val address: String
)

data class OwnCustomerFeedback(
    val id: String, val customerKey: String, val orderId: String,
    val productId: String, val rating: Int, val comment: String,
    val source: String, val status: String, val createdAt: String
)

data class OwnCustomerExperienceReport(
    val supportTicketCount: Int,
    val openSupportTicketCount: Int,
    val resolvedSupportTicketCount: Int,
    val overdueSupportTicketCount: Int,
    val supportStatusCounts: Map<String, Int>,
    val feedbackCount: Int,
    val approvedFeedbackCount: Int,
    val pendingFeedbackCount: Int,
    val averageApprovedRating: BigDecimal?
)

data class OwnCustomerReturnReport(
    val returnCount: Int,
    val returnItemCount: Int,
    val returnedUnits: Long,
    val pendingQcUnitsForPeriodReturns: Long,
    val qcItemCount: Int,
    val acceptedQcUnits: Long,
    val rejectedQcUnits: Long,
    val refundCount: Int,
    val actualRefundAmount: BigDecimal,
    val restockReceiptCount: Int,
    val restockedUnits: Long
)

data class OwnCustomerMergeRequest(
    val id: String, val sourceKey: String, val targetKey: String,
    val status: String, val reason: String, val requestedBy: String, val createdAt: String,
    val conflictSnapshot: String = "{}", val resolution: String = "{}", val version: Long = 1,
    val reviewedBy: String = "", val reviewReason: String = "", val mergedAt: String = ""
)
