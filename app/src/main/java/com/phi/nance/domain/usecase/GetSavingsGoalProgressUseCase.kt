package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.model.SavingsGoalProgress
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.domain.model.sumOfMoney
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Observes savings goals and contributions to emit reactive, minor-unit-precise
 * [SavingsGoalProgress] updates whenever goals or contributions change.
 */
class GetSavingsGoalProgressUseCase(
    private val repository: SavingsGoalRepository
) {

    fun observeGoalProgress(
        goalId: Long,
        clock: () -> Long = { System.currentTimeMillis() }
    ): Flow<SavingsGoalProgress?> = combine(
        repository.observeGoal(goalId),
        repository.observeContributionsForGoal(goalId)
    ) { goal, contributions ->
        goal?.let {
            calculateProgress(
                goal = it,
                contributions = contributions,
                currentTimeMillis = clock()
            )
        }
    }

    fun observeAllGoalsProgress(
        clock: () -> Long = { System.currentTimeMillis() }
    ): Flow<List<SavingsGoalProgress>> = combine(
        repository.observeGoals(),
        repository.observeAllContributions()
    ) { goals, allContributions ->
        val byGoalId = allContributions.groupBy { it.goalId }
        val now = clock()
        goals.map { goal ->
            calculateProgress(
                goal = goal,
                contributions = byGoalId[goal.id].orEmpty(),
                currentTimeMillis = now
            )
        }
    }

    fun calculateProgress(
        goal: SavingsGoal,
        contributions: List<SavingsContribution>,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): SavingsGoalProgress {
        val matchingContributions = contributions.filter { it.goalId == goal.id }
        val savedAmount = matchingContributions.sumOfMoney { it.amount }
        val targetAmount = goal.targetAmount

        val remainingAmount = if (savedAmount < targetAmount) targetAmount - savedAmount else Money.ZERO
        val excessAmount = if (savedAmount > targetAmount) savedAmount - targetAmount else Money.ZERO
        val completionPercent = calculateCompletionPercent(targetAmount, savedAmount)
        val status = determineStatus(
            targetAmount = targetAmount,
            savedAmount = savedAmount,
            targetDate = goal.targetDate,
            currentTimeMillis = currentTimeMillis
        )

        return SavingsGoalProgress(
            goal = goal,
            targetAmount = targetAmount,
            savedAmount = savedAmount,
            remainingAmount = remainingAmount,
            excessAmount = excessAmount,
            completionPercent = completionPercent,
            status = status,
            contributions = matchingContributions
        )
    }

    companion object {
        private val ONE_HUNDRED = BigDecimal.valueOf(100)

        internal fun calculateCompletionPercent(target: Money, saved: Money): Double {
            if (target.minorUnits <= 0L) {
                return if (saved.minorUnits > 0L) 100.0 else 0.0
            }
            return BigDecimal.valueOf(saved.minorUnits)
                .multiply(ONE_HUNDRED)
                .divide(BigDecimal.valueOf(target.minorUnits), 2, RoundingMode.HALF_UP)
                .toDouble()
        }

        /**
         * Determines goal status cleanly:
         * 1. Completed goals stay COMPLETED even after their deadline passes.
         * 2. Incomplete goals past [targetDate] are OVERDUE.
         * 3. Zero-saved goals (within deadline or undated) are NOT_STARTED; otherwise IN_PROGRESS.
         */
        internal fun determineStatus(
            targetAmount: Money,
            savedAmount: Money,
            targetDate: Long?,
            currentTimeMillis: Long
        ): SavingsGoalStatus {
            if (targetAmount > Money.ZERO && savedAmount >= targetAmount) {
                return SavingsGoalStatus.COMPLETED
            }
            if (targetDate != null && currentTimeMillis > targetDate) {
                return SavingsGoalStatus.OVERDUE
            }
            if (savedAmount <= Money.ZERO) {
                return SavingsGoalStatus.NOT_STARTED
            }
            return SavingsGoalStatus.IN_PROGRESS
        }
    }
}
