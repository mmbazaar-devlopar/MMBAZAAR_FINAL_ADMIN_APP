package com.mmbazaar.admin.feature.people.domain

data class PeoplePage<T>(
    val items: List<T>,
    val hasMore: Boolean
)

data class CustomerAccount(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val address: String,
    val loyaltyPoints: Int,
    val blocked: Boolean,
    val createdAt: String
)

data class GuestOrderContact(
    val orderId: String,
    val name: String,
    val phone: String,
    val address: String,
    val createdAt: String
)

data class StaffAccount(
    val id: String,
    val uid: String,
    val name: String,
    val email: String,
    val role: String,
    val active: Boolean,
    val createdAt: String
)

interface PeopleDirectoryRepository {
    suspend fun fetchStaffIds(): Set<String>
    suspend fun fetchCustomers(offset: Int, limit: Int, staffIds: Set<String>): PeoplePage<CustomerAccount>
    suspend fun fetchStaff(offset: Int, limit: Int): PeoplePage<StaffAccount>
    suspend fun fetchGuestOrders(offset: Int, limit: Int): PeoplePage<GuestOrderContact>
}
