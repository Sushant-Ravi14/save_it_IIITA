package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.CancellationException

class UpdateSavingsGoalUseCase(private val repository: SavingsGoalRepository) {

    suspend operator fun invoke(goal: SavingsGoal): SavingsGoalResult {
        val normalized = goal.copy(name = goal.name.trim())
        SavingsRules.checkGoal(normalized)?.let { return SavingsGoalResult.Rejected(it) }
        if (normalized.id <= 0L) return SavingsGoalResult.Rejected(SavingsGoalError.NotFound)

        return try {
            if (repository.updateGoal(normalized)) SavingsGoalResult.Saved(normalized)
            else SavingsGoalResult.Rejected(SavingsGoalError.NotFound)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SavingsGoalResult.Rejected(SavingsGoalError.SaveFailed)
        }
    }
}
