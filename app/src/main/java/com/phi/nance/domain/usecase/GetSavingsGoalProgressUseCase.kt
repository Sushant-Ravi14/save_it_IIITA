package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.model.SavingsGoalProgress
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.domain.model.sumOfMoney
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.isActive
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Observes savings goals and contributions to emit reactive, minor-unit-precise
 * [SavingsGoalProgress] updates whenever goals, contributions, or passed deadlines change.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GetSavingsGoalProgressUseCase(
    private val repository: SavingsGoalRepository
) {

    fun observeGoalProgress(
        goalId: Long,
        clock: () -> Long = { System.currentTimeMillis() },
        tickIntervalMs: Long = DEFAULT_TICK_INTERVAL_MS,
        ticker: Flow<Unit>? = null
    ): Flow<SavingsGoalProgress?> {
        val dbFlow = combine(
            repository.observeGoal(goalId),
            repository.observeContributionsForGoal(goalId)
        ) { goal, contributions -> goal to contributions }

        return observeWithDeadlineRecheck(
            source = dbFlow,
            clock = clock,
            tickIntervalMs = tickIntervalMs,
            ticker = ticker,
            compute = { (goal, contributions), now ->
                goal?.let {
                    calculateProgress(
                        goal = it,
                        contributions = contributions,
                        currentTimeMillis = now
                    )
                }
            },
            nextPendingDeadline = { progress ->
                if (progress != null &&
                    (progress.status == SavingsGoalStatus.NOT_STARTED ||
                        progress.status == SavingsGoalStatus.IN_PROGRESS)
                ) {
                    progress.goal.targetDate
                } else {
                    null
                }
            }
        )
    }

    fun observeAllGoalsProgress(
        clock: () -> Long = { System.currentTimeMillis() },
        tickIntervalMs: Long = DEFAULT_TICK_INTERVAL_MS,
        ticker: Flow<Unit>? = null
    ): Flow<List<SavingsGoalProgress>> {
        val dbFlow = combine(
            repository.observeGoals(),
            repository.observeAllContributions()
        ) { goals, allContributions -> goals to allContributions }

        return observeWithDeadlineRecheck(
            source = dbFlow,
            clock = clock,
            tickIntervalMs = tickIntervalMs,
            ticker = ticker,
            compute = { (goals, allContributions), now ->
                val byGoalId = allContributions.groupBy { it.goalId }
                goals.map { goal ->
                    calculateProgress(
                        goal = goal,
                        contributions = byGoalId[goal.id].orEmpty(),
                        currentTimeMillis = now
                    )
                }
            },
            nextPendingDeadline = { progressList ->
                progressList
                    .asSequence()
                    .filter {
                        it.status == SavingsGoalStatus.NOT_STARTED ||
                            it.status == SavingsGoalStatus.IN_PROGRESS
                    }
                    .mapNotNull { it.goal.targetDate }
                    .minOrNull()
            }
        )
    }

    private fun <S, T> observeWithDeadlineRecheck(
        source: Flow<S>,
        clock: () -> Long,
        tickIntervalMs: Long,
        ticker: Flow<Unit>?,
        compute: (S, Long) -> T,
        nextPendingDeadline: (T) -> Long?
    ): Flow<T> {
        require(tickIntervalMs > 0L) { "tickIntervalMs must be positive" }

        val evaluated = if (ticker != null) {
            combine(source, ticker.onStart { emit(Unit) }) { snapshot, _ ->
                compute(snapshot, clock())
            }
        } else {
            source.transformLatest { snapshot ->
                while (currentCoroutineContext().isActive) {
                    val now = clock()
                    val result = compute(snapshot, now)
                    emit(result)

                    val nextDeadline = nextPendingDeadline(result) ?: break
                    val remainingMs = (nextDeadline - now) + 1L
                    val delayMs = if (remainingMs > 0L) minOf(remainingMs, tickIntervalMs) else tickIntervalMs
                    delay(delayMs)
                }
            }
        }

        return evaluated.distinctUntilChanged()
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
        const val DEFAULT_TICK_INTERVAL_MS = 60_000L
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
