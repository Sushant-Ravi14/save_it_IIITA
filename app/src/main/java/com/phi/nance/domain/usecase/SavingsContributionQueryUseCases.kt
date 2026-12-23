package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow

class DeleteSavingsContributionUseCase(private val repository: SavingsGoalRepository) {
    /** @return false if there was no contribution with that id. */
    suspend operator fun invoke(id: Long): Boolean = repository.deleteContribution(id)
}

class GetSavingsGoalContributionsUseCase(private val repository: SavingsGoalRepository) {
    operator fun invoke(goalId: Long): Flow<List<SavingsContribution>> =
        repository.observeContributionsForGoal(goalId)
}
