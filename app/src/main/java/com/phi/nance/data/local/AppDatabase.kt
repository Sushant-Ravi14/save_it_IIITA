package com.phi.nance.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.phi.nance.data.local.dao.AccountDao
import com.phi.nance.data.local.dao.BudgetDao
import com.phi.nance.data.local.dao.FriendDao
import com.phi.nance.data.local.dao.SavingsGoalDao
import com.phi.nance.data.local.dao.TransactionDao
import com.phi.nance.data.local.entity.AccountEntity
import com.phi.nance.data.local.entity.BudgetEntity
import com.phi.nance.data.local.entity.FriendEntity
import com.phi.nance.data.local.entity.SavingsContributionEntity
import com.phi.nance.data.local.entity.SavingsGoalEntity
import com.phi.nance.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        FriendEntity::class,
        AccountEntity::class,
        BudgetEntity::class,
        SavingsGoalEntity::class,
        SavingsContributionEntity::class
    ],
    version = 6,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun friendDao(): FriendDao
    abstract fun accountDao(): AccountDao
    abstract fun budgetDao(): BudgetDao
    abstract fun savingsGoalDao(): SavingsGoalDao
}
