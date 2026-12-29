package com.mmbazaar.admin.feature.ownbusiness.finance.domain

import java.math.BigDecimal

data class OwnExpense(
    val id: String,
    val title: String,
    val amount: BigDecimal,
    val by: String,
    val createdAt: String
)

interface OwnExpenseRepository {
    suspend fun fetchExpensesPage(offset: Int, limit: Int): List<OwnExpense>
    suspend fun addExpense(title: String, amount: BigDecimal)
}
