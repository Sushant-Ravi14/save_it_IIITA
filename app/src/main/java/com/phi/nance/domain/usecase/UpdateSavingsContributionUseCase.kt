package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.repository.SavingsGoalNotFoundException
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.CancellationException

class UpdateSavingsContributionUseCase(private val repository: SavingsGoalRepository) {

    suspend operator fun invoke(contribution: SavingsContribution): SavingsContributionResult {
        val normalized = contribution.copy(
            note = contribution.note?.trim()?.takeIf { it.isNotEmpty() }
        )
        SavingsRules.checkContribution(normalized)?.let {
            return SavingsContributionResult.Rejected(it)
        }
        if (normalized.id <= 0L) {
            return SavingsContributionResult.Rejected(SavingsContributionError.NotFound)
        }
        if (normalized.goalId <= 0L) {
            return SavingsContributionResult.Rejected(SavingsContributionError.GoalNotFound)
        }

        return try {
            if (repository.getGoal(normalized.goalId) == null) {
                return SavingsContributionResult.Rejected(SavingsContributionError.GoalNotFound)
            }
            if (repository.updateContribution(normalized)) {
                SavingsContributionResult.Saved(normalized)
            } else {
                SavingsContributionResult.Rejected(SavingsContributionError.NotFound)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: SavingsGoalNotFoundException) {
            SavingsContributionResult.Rejected(SavingsContributionError.GoalNotFound)
        } catch (e: Exception) {
            SavingsContributionResult.Rejected(SavingsContributionError.SaveFailed)
        }
    }
}
