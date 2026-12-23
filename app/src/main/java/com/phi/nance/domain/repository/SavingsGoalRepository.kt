package com.phi.nance.domain.repository

import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import kotlinx.coroutines.flow.Flow

interface SavingsGoalRepository {
    fun observeGoals(): Flow<List<SavingsGoal>>

    fun observeGoal(id: Long): Flow<SavingsGoal?>

    suspend fun getGoal(id: Long): SavingsGoal?

    suspend fun createGoal(goal: SavingsGoal): Long

    suspend fun updateGoal(goal: SavingsGoal): Boolean

    suspend fun deleteGoal(id: Long): Boolean

    fun observeContributionsForGoal(goalId: Long): Flow<List<SavingsContribution>>

    fun observeAllContributions(): Flow<List<SavingsContribution>>

    suspend fun getContribution(id: Long): SavingsContribution?

    /**
     * @return the new contribution's id.
     * @throws SavingsGoalNotFoundException if the referenced [SavingsGoal] does not exist.
     */
    suspend fun addContribution(contribution: SavingsContribution): Long

    /**
     * @return false if there is no contribution with that id.
     * @throws SavingsGoalNotFoundException if the referenced [SavingsGoal] does not exist.
     */
    suspend fun updateContribution(contribution: SavingsContribution): Boolean

    suspend fun deleteContribution(id: Long): Boolean
}

/** The target savings goal referenced by a contribution does not exist. */
class SavingsGoalNotFoundException(cause: Throwable? = null) : Exception(cause)
