package com.phi.nance.domain.model

/**
 * Lifecycle status of a [SavingsGoal] based on saved progress and optional deadline.
 */
enum class SavingsGoalStatus {
    NOT_STARTED,
    IN_PROGRESS,
    COMPLETED,
    OVERDUE
}

/**
 * Dynamically calculated progress metrics for a [SavingsGoal].
 * All monetary fields use minor-unit [Money] arithmetic.
 */
data class SavingsGoalProgress(
    val goal: SavingsGoal,
    val targetAmount: Money,
    val savedAmount: Money,
    val remainingAmount: Money,
    val excessAmount: Money,
    val completionPercent: Double,
    val status: SavingsGoalStatus,
    val contributions: List<SavingsContribution> = emptyList()
)
