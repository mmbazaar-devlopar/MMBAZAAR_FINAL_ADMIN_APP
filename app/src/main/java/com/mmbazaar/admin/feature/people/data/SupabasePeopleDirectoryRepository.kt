package com.mmbazaar.admin.feature.people.data

import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRequest
import com.mmbazaar.admin.core.auth.AuthenticatedSupabaseRestGateway
import com.mmbazaar.admin.core.auth.SupabaseHttpException
import com.mmbazaar.admin.feature.people.domain.CustomerAccount
import com.mmbazaar.admin.feature.people.domain.GuestOrderContact
import com.mmbazaar.admin.feature.people.domain.PeopleDirectoryRepository
import com.mmbazaar.admin.feature.people.domain.PeoplePage
import com.mmbazaar.admin.feature.people.domain.StaffAccount
import org.json.JSONArray

/** Admin-only directory reads. No customer block or staff identity mutation is exposed. */
class SupabasePeopleDirectoryRepository(
    private val gateway: AuthenticatedSupabaseRestGateway
) : PeopleDirectoryRepository {

    override suspend fun fetchStaffIds(): Set<String> {
        val ids = linkedSetOf<String>()
        var offset = 0
        while (true) {
            val response = gateway.executeAuthenticated(
                AuthenticatedSupabaseRequest(
                    method = "GET",
                    pathAndQuery = STAFF_IDS_PATH,
                    headers = rangeHeaders(offset, STAFF_PAGE_SIZE)
                )
            )
            requireSuccess(response.statusCode, "স্টাফ পরিচিতি")
            val page = JSONArray(response.body)
            for (index in 0 until page.length()) {
                page.optJSONObject(index)?.let { row ->
                    listOf(row.optString("id"), row.optString("uid"))
                        .map(String::trim).filter(String::isNotEmpty).forEach(ids::add)
                }
            }
            if (page.length() < STAFF_PAGE_SIZE) break
            offset += STAFF_PAGE_SIZE
        }
        return ids
    }

    override suspend fun fetchCustomers(
        offset: Int,
        limit: Int,
        staffIds: Set<String>
    ): PeoplePage<CustomerAccount> {
        require(offset >= 0 && limit in 1..MAX_PAGE_SIZE)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = CUSTOMER_PATH,
                headers = rangeHeaders(offset, limit)
            )
        )
        requireSuccess(response.statusCode, "কাস্টমার তালিকা")
        val page = JSONArray(response.body)
        val rows = buildList {
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                val id = row.optString("id").trim()
                if (id.isBlank() || id in staffIds) continue
                if (row.optString("role") != "customer") continue
                add(
                    CustomerAccount(
                        id = id,
                        name = row.optString("name"),
                        email = row.optString("email"),
                        phone = row.optString("phone"),
                        address = row.optString("address"),
                        loyaltyPoints = row.optInt("loyalty_points", 0),
                        blocked = row.optBoolean("is_blocked", false),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
        return PeoplePage(rows, page.length() == limit)
    }

    override suspend fun fetchStaff(offset: Int, limit: Int): PeoplePage<StaffAccount> {
        require(offset >= 0 && limit in 1..MAX_PAGE_SIZE)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = STAFF_PATH,
                headers = rangeHeaders(offset, limit)
            )
        )
        requireSuccess(response.statusCode, "স্টাফ তালিকা")
        val page = JSONArray(response.body)
        val rows = buildList {
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                val uid = row.optString("uid").trim()
                if (uid.isBlank()) continue
                add(
                    StaffAccount(
                        id = row.optString("id"),
                        uid = uid,
                        name = row.optString("name"),
                        email = row.optString("email"),
                        role = row.optString("role"),
                        active = row.optBoolean("is_active", false),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
        return PeoplePage(rows, page.length() == limit)
    }

    override suspend fun fetchGuestOrders(offset: Int, limit: Int): PeoplePage<GuestOrderContact> {
        require(offset >= 0 && limit in 1..MAX_PAGE_SIZE)
        val response = gateway.executeAuthenticated(
            AuthenticatedSupabaseRequest(
                method = "GET",
                pathAndQuery = GUEST_ORDERS_PATH,
                headers = rangeHeaders(offset, limit)
            )
        )
        requireSuccess(response.statusCode, "গেস্ট অর্ডার")
        val page = JSONArray(response.body)
        val rows = buildList {
            for (index in 0 until page.length()) {
                val row = page.getJSONObject(index)
                add(
                    GuestOrderContact(
                        orderId = row.optString("id"),
                        name = row.optString("customer_name"),
                        phone = row.optString("phone"),
                        address = row.optString("address"),
                        createdAt = row.optString("created_at")
                    )
                )
            }
        }
        return PeoplePage(rows, page.length() == limit)
    }

    private fun rangeHeaders(offset: Int, limit: Int) = mapOf(
        "Range-Unit" to "items",
        "Range" to "$offset-${offset + limit - 1}"
    )

    private fun requireSuccess(status: Int, label: String) {
        if (status !in 200..299) {
            throw SupabaseHttpException(
                status,
                if (status == 401 || status == 403) "এই পরিচিতি দেখার অনুমতি নেই।"
                else "$label লোড করা যায়নি (HTTP $status)।"
            )
        }
    }

    private companion object {
        const val STAFF_PAGE_SIZE = 500
        const val MAX_PAGE_SIZE = 100
        const val STAFF_IDS_PATH = "/rest/v1/staff?select=id,uid&order=created_at.desc"
        const val STAFF_PATH = "/rest/v1/staff?select=id,uid,name,email,role,is_active,created_at&order=created_at.desc"
        const val CUSTOMER_PATH = "/rest/v1/users?select=id,name,email,phone,address,role,loyalty_points,is_blocked,created_at&role=eq.customer&order=created_at.desc"
        const val GUEST_ORDERS_PATH = "/rest/v1/orders?select=id,customer_name,phone,address,created_at&user_id=eq.guest&order=created_at.desc"
    }
}
