package com.phi.nance.domain.model

/**
 * A manual contribution recorded against a specific [SavingsGoal].
 */
data class SavingsContribution(
    val id: Long = 0,
    val goalId: Long,
    val amount: Money,
    val timestamp: Long,
    val note: String? = null
)
