package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.AmountInput
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal

sealed interface SavingsGoalResult {
    data class Saved(val goal: SavingsGoal) : SavingsGoalResult
    data class Rejected(val error: SavingsGoalError) : SavingsGoalResult
}

sealed class SavingsGoalError(val message: String) {
    data object InvalidName : SavingsGoalError("Goal name cannot be blank")
    data object InvalidAmount : SavingsGoalError(
        "Target amount must be more than zero and at most ${AmountInput.MAX_TOTAL.toPlainString()}"
    )
    data object NotFound : SavingsGoalError("That savings goal doesn't exist anymore")
    data object SaveFailed : SavingsGoalError("Couldn't save the savings goal, please try again")
}

sealed interface SavingsContributionResult {
    data class Saved(val contribution: SavingsContribution) : SavingsContributionResult
    data class Rejected(val error: SavingsContributionError) : SavingsContributionResult
}

sealed class SavingsContributionError(val message: String) {
    data object InvalidAmount : SavingsContributionError(
        "Contribution amount must be more than zero and at most ${AmountInput.MAX_TOTAL.toPlainString()}"
    )
    data object GoalNotFound : SavingsContributionError("Target savings goal doesn't exist")
    data object NotFound : SavingsContributionError("That contribution doesn't exist anymore")
    data object SaveFailed : SavingsContributionError("Couldn't save the contribution, please try again")
}

internal object SavingsRules {
    val MAX_AMOUNT: Money = Money.of(AmountInput.MAX_TOTAL)

    fun checkGoal(goal: SavingsGoal): SavingsGoalError? = when {
        goal.name.isBlank() -> SavingsGoalError.InvalidName
        goal.targetAmount <= Money.ZERO || goal.targetAmount > MAX_AMOUNT -> SavingsGoalError.InvalidAmount
        else -> null
    }

    fun checkContribution(contribution: SavingsContribution): SavingsContributionError? = when {
        contribution.amount <= Money.ZERO || contribution.amount > MAX_AMOUNT ->
            SavingsContributionError.InvalidAmount
        else -> null
    }
}
