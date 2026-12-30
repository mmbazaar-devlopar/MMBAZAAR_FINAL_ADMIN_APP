package com.mmbazaar.admin.feature.ownbusiness.customers.domain

data class OwnCustomerContact(
    val customerKey: String,
    val customerName: String,
    val phone: String,
    val address: String,
    val orderCount: Long,
    val lastOrderAt: String,
    val firstOrderAt: String? = null
)

interface OwnCustomerRepository {
    suspend fun fetchCustomersPage(offset: Int, limit: Int, query: String): List<OwnCustomerContact>
}
