package com.phi.nance.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsGoal

@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Target amount in minor units, see [Money]. */
    val targetAmountMinor: Long,
    val createdAt: Long,
    val targetDate: Long? = null
) {
    fun toDomain() = SavingsGoal(
        id = id,
        name = name,
        targetAmount = Money(targetAmountMinor),
        createdAt = createdAt,
        targetDate = targetDate
    )

    companion object {
        fun fromDomain(goal: SavingsGoal) = SavingsGoalEntity(
            id = goal.id,
            name = goal.name,
            targetAmountMinor = goal.targetAmount.minorUnits,
            createdAt = goal.createdAt,
            targetDate = goal.targetDate
        )
    }
}
