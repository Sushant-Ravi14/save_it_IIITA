package com.phi.nance.domain.model

/**
 * A user-defined savings target tracked independently from regular income, expenses,
 * account balances, and monthly budgets.
 */
data class SavingsGoal(
    val id: Long = 0,
    val name: String,
    val targetAmount: Money,
    val createdAt: Long,
    val targetDate: Long? = null
)
