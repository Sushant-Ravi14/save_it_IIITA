package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow

class DeleteSavingsGoalUseCase(private val repository: SavingsGoalRepository) {
    /** Deletes the goal and cascades to all associated contributions. */
    suspend operator fun invoke(id: Long): Boolean = repository.deleteGoal(id)
}

class GetSavingsGoalsUseCase(private val repository: SavingsGoalRepository) {
    fun observeAll(): Flow<List<SavingsGoal>> = repository.observeGoals()

    fun observeById(id: Long): Flow<SavingsGoal?> = repository.observeGoal(id)

    suspend fun getById(id: Long): SavingsGoal? = repository.getGoal(id)
}
