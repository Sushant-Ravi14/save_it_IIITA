package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.CancellationException

class CreateSavingsGoalUseCase(private val repository: SavingsGoalRepository) {

    suspend operator fun invoke(goal: SavingsGoal): SavingsGoalResult {
        val normalized = goal.copy(id = 0, name = goal.name.trim())
        SavingsRules.checkGoal(normalized)?.let { return SavingsGoalResult.Rejected(it) }

        return try {
            val id = repository.createGoal(normalized)
            SavingsGoalResult.Saved(normalized.copy(id = id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            SavingsGoalResult.Rejected(SavingsGoalError.SaveFailed)
        }
    }
}
