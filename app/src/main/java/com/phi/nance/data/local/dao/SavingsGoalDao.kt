package com.phi.nance.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.phi.nance.data.local.entity.SavingsContributionEntity
import com.phi.nance.data.local.entity.SavingsGoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavingsGoalDao {

    @Query("SELECT * FROM savings_goals ORDER BY createdAt DESC, id DESC")
    fun observeAllGoals(): Flow<List<SavingsGoalEntity>>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    fun observeGoalById(id: Long): Flow<SavingsGoalEntity?>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun getGoalById(id: Long): SavingsGoalEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGoal(entity: SavingsGoalEntity): Long

    @Update
    suspend fun updateGoal(entity: SavingsGoalEntity): Int

    @Query("DELETE FROM savings_goals WHERE id = :id")
    suspend fun deleteGoalById(id: Long): Int

    @Query("SELECT * FROM savings_contributions WHERE goalId = :goalId ORDER BY timestamp DESC, id DESC")
    fun observeContributionsForGoal(goalId: Long): Flow<List<SavingsContributionEntity>>

    @Query("SELECT * FROM savings_contributions ORDER BY timestamp DESC, id DESC")
    fun observeAllContributions(): Flow<List<SavingsContributionEntity>>

    @Query("SELECT * FROM savings_contributions WHERE id = :id")
    suspend fun getContributionById(id: Long): SavingsContributionEntity?

    /**
     * ABORT ensures foreign-key violations fail loudly instead of silently replacing rows.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertContribution(entity: SavingsContributionEntity): Long

    @Update
    suspend fun updateContribution(entity: SavingsContributionEntity): Int

    @Query("DELETE FROM savings_contributions WHERE id = :id")
    suspend fun deleteContributionById(id: Long): Int
}
