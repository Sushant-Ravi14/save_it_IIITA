package com.phi.nance.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.phi.nance.data.local.dao.SavingsGoalDao
import com.phi.nance.data.local.entity.SavingsContributionEntity
import com.phi.nance.data.local.entity.SavingsGoalEntity
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.repository.SavingsGoalNotFoundException
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed repository for savings goals and contributions.
 * Kept strictly isolated from transactions, accounts, and budgets to prevent double counting.
 */
class SavingsGoalRepositoryImpl(
    private val dao: SavingsGoalDao
) : SavingsGoalRepository {

    override fun observeGoals(): Flow<List<SavingsGoal>> =
        dao.observeAllGoals().map { list -> list.map { it.toDomain() } }

    override fun observeGoal(id: Long): Flow<SavingsGoal?> =
        dao.observeGoalById(id).map { it?.toDomain() }

    override suspend fun getGoal(id: Long): SavingsGoal? =
        dao.getGoalById(id)?.toDomain()

    override suspend fun createGoal(goal: SavingsGoal): Long =
        dao.insertGoal(SavingsGoalEntity.fromDomain(goal))

    override suspend fun updateGoal(goal: SavingsGoal): Boolean =
        dao.updateGoal(SavingsGoalEntity.fromDomain(goal)) > 0

    override suspend fun deleteGoal(id: Long): Boolean =
        dao.deleteGoalById(id) > 0

    override fun observeContributionsForGoal(goalId: Long): Flow<List<SavingsContribution>> =
        dao.observeContributionsForGoal(goalId).map { list -> list.map { it.toDomain() } }

    override fun observeAllContributions(): Flow<List<SavingsContribution>> =
        dao.observeAllContributions().map { list -> list.map { it.toDomain() } }

    override suspend fun getContribution(id: Long): SavingsContribution? =
        dao.getContributionById(id)?.toDomain()

    override suspend fun addContribution(contribution: SavingsContribution): Long = try {
        dao.insertContribution(SavingsContributionEntity.fromDomain(contribution))
    } catch (e: SQLiteConstraintException) {
        throw SavingsGoalNotFoundException(e)
    }

    override suspend fun updateContribution(contribution: SavingsContribution): Boolean = try {
        dao.updateContribution(SavingsContributionEntity.fromDomain(contribution)) > 0
    } catch (e: SQLiteConstraintException) {
        throw SavingsGoalNotFoundException(e)
    }

    override suspend fun deleteContribution(id: Long): Boolean =
        dao.deleteContributionById(id) > 0
}
