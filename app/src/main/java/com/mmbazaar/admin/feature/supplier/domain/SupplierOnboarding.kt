package com.mmbazaar.admin.feature.supplier.domain

data class SupplierBusinessProfile(
    val supplierId: String,
    val legalName: String,
    val registrationNumber: String,
    val taxIdentifier: String,
    val contactPerson: String,
    val email: String,
    val serviceCapabilities: List<String>,
    val deliveryLeadTimeDays: Int?,
    val workingHoursJson: String,
    val riskFlags: List<String>,
    val verificationStatus: String,
    val nextReviewAt: String?,
    val reviewReason: String
)

data class SupplierServiceArea(
    val id: String,
    val supplierId: String,
    val areaCode: String,
    val areaName: String,
    val coverageType: String,
    val leadTimeDays: Int?,
    val capabilities: List<String>,
    val status: String
)

data class SupplierKycDocument(
    val id: String,
    val supplierId: String,
    val documentType: String,
    val fileName: String,
    val mimeType: String,
    val byteSize: Long,
    val sha256: String,
    val storageObjectPath: String,
    val status: String,
    val expiryDate: String?,
    val reviewReason: String,
    val uploadedBy: String,
    val createdAt: String
)

data class SupplierAgreement(
    val id: String,
    val supplierId: String,
    val agreementCode: String,
    val version: String,
    val status: String,
    val termsSnapshotJson: String,
    val documentReference: String,
    val effectiveFrom: String?,
    val effectiveTo: String?,
    val acceptedAt: String?
)

data class SupplierIntegrationConfig(
    val id: String,
    val supplierId: String,
    val providerKey: String,
    val endpointUrl: String,
    val authMode: String,
    val syncEnabled: Boolean,
    val syncIntervalMinutes: Int,
    val status: String,
    val lastSyncAt: String?,
    val lastError: String
)

data class SupplierIntegrationSyncRun(
    val id: String,
    val supplierId: String,
    val providerKey: String,
    val operation: String,
    val status: String,
    val fetchedCount: Int,
    val importedCount: Int,
    val skippedCount: Int,
    val errorCode: String,
    val errorMessage: String,
    val startedAt: String,
    val finishedAt: String?
)

data class SupplierPaymentDestination(
    val id: String,
    val supplierId: String,
    val providerKey: String,
    val beneficiaryName: String,
    val maskedIdentifier: String,
    val status: String,
    val verifiedAt: String?,
    val reviewReason: String = ""
)

data class SupplierOnboardingSnapshot(
    val supplier: SupplierProfile,
    val business: SupplierBusinessProfile,
    val serviceAreas: List<SupplierServiceArea>,
    val documents: List<SupplierKycDocument>,
    val agreements: List<SupplierAgreement>,
    val integrations: List<SupplierIntegrationConfig>,
    val events: List<String>
)

interface SupplierOnboardingRepository {
    suspend fun fetchOnboarding(supplierId: String): SupplierOnboardingSnapshot
    suspend fun saveBusinessProfile(profile: SupplierBusinessProfile)
    suspend fun saveServiceArea(area: SupplierServiceArea)
    suspend fun uploadKycDocument(
        supplierId: String, documentType: String, fileName: String, mimeType: String,
        bytes: ByteArray, expiryDate: String?
    ): SupplierKycDocument
    suspend fun createKycDocumentSignedUrl(objectPath: String): String
    suspend fun reviewKycDocument(documentId: String, decision: String, reason: String)
    suspend fun createAgreement(
        supplierId: String, agreementCode: String, version: String,
        termsSnapshotJson: String, documentReference: String,
        effectiveFrom: String?, effectiveTo: String?
    ): String
    suspend fun acceptAgreement(agreementId: String, evidenceReason: String)
    suspend fun setLifecycleStatus(supplierId: String, status: String, reason: String, nextReviewAt: String?)
    suspend fun saveIntegration(
        supplierId: String, providerKey: String, endpointUrl: String,
        authMode: String, secretReference: String, syncEnabled: Boolean, intervalMinutes: Int
    )
    suspend fun fetchIntegrationSyncRuns(supplierId: String): List<SupplierIntegrationSyncRun>
    suspend fun fetchPaymentDestinations(supplierId: String): List<SupplierPaymentDestination>
    suspend fun reviewPaymentDestination(id: String, decision: String, reason: String)
    suspend fun savePaymentDestination(
        supplierId: String, providerKey: String, beneficiaryName: String,
        maskedIdentifier: String, secretReference: String
    ): String
}
