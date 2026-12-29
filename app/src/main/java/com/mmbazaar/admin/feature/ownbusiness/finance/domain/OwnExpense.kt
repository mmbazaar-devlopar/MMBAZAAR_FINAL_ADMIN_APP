package com.mmbazaar.admin.feature.ownbusiness.finance.domain

import java.math.BigDecimal

data class OwnExpense(val id: String, val title: String, val amount: BigDecimal, val by: String, val createdAt: String)
data class OwnCustomerCollection(val id: String, val orderId: String, val amount: BigDecimal, val method: String, val transactionRef: String, val receivedAt: String, val note: String)
data class OwnExpenseCursor(val createdAt: String, val id: String)

interface OwnExpenseRepository {
    suspend fun fetchExpensesPage(after: OwnExpenseCursor?, limit: Int): List<OwnExpense>
    suspend fun addExpense(title: String, amount: BigDecimal)
    suspend fun fetchCustomerCollections(offset: Int, limit: Int): List<OwnCustomerCollection>
    suspend fun recordCustomerCollection(orderId: String, amount: BigDecimal, method: String, transactionRef: String, note: String)
}
