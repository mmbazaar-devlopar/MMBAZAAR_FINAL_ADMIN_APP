package com.mmbazaar.admin.feature.ownbusiness.finance.domain

import java.math.BigDecimal
import java.time.Instant

data class OwnExpense(
    val id: String,
    val title: String,
    val amount: BigDecimal,
    val by: String,
    val createdAt: Instant
)

interface OwnExpenseRepository {
    suspend fun fetchExpensesPage(offset: Int, limit: Int): List<OwnExpense>
    suspend fun addExpense(title: String, amount: BigDecimal)
}
