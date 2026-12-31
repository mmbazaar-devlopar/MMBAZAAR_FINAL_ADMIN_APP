package com.mmbazaar.admin.feature.supplier.domain

data class SupplierSupportTicket(
    val id: String,
    val ticketNumber: String,
    val supplierId: String,
    val orderId: String,
    val category: String,
    val priority: String,
    val subject: String,
    val description: String,
    val status: String,
    val assignedTo: String?,
    val slaTargetAt: String?,
    val createdAt: String,
    val updatedAt: String
)

data class SupplierSupportTicketEvent(
    val id: String,
    val eventType: String,
    val previousStatus: String,
    val newStatus: String,
    val assignedTo: String?,
    val reason: String,
    val createdAt: String
)

data class SupplierSupportMessage(
    val id: String,
    val body: String,
    val createdBy: String,
    val createdAt: String
)

data class SupplierSupportAttachment(
    val id: String,
    val ticketId: String,
    val supplierId: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val storageObjectPath: String,
    val note: String,
    val uploadedBy: String,
    val createdAt: String
)

data class SupplierSupportTicketDetail(
    val ticket: SupplierSupportTicket,
    val events: List<SupplierSupportTicketEvent>,
    val messages: List<SupplierSupportMessage>,
    val attachments: List<SupplierSupportAttachment>,
    val slaState: String
)

data class SupplierSupportTicketPage(
    val rows: List<SupplierSupportTicket>,
    val hasMore: Boolean
)

interface SupplierSupportRepository {
    suspend fun fetchTickets(
        supplierId: String, status: String = "all", query: String = "",
        offset: Int = 0, limit: Int = 50
    ): SupplierSupportTicketPage
    suspend fun createTicket(
        supplierId: String, category: String, priority: String, subject: String,
        description: String, orderId: String, slaTargetAt: String?
    ): String
    suspend fun updateTicket(
        ticketId: String, status: String, assignedTo: String?,
        slaTargetAt: String?, reason: String
    )
    suspend fun fetchTicketDetail(ticketId: String): SupplierSupportTicketDetail
    suspend fun addInternalNote(ticketId: String, body: String): String
    suspend fun escalateTicket(ticketId: String, reason: String)
    suspend fun uploadAttachment(
        ticketId: String, supplierId: String, fileName: String, mimeType: String,
        bytes: ByteArray, note: String
    ): SupplierSupportAttachment
    suspend fun createAttachmentSignedUrl(objectPath: String): String
}
