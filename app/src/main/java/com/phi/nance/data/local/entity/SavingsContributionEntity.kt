package com.phi.nance.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsContribution

/**
 * Individual contribution toward a [SavingsGoalEntity].
 * [ForeignKey.CASCADE] ensures deleting a goal deletes its contributions with no orphans.
 */
@Entity(
    tableName = "savings_contributions",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["goalId"])]
)
data class SavingsContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    /** Contribution amount in minor units, see [Money]. */
    val amountMinor: Long,
    val timestamp: Long,
    val note: String? = null
) {
    fun toDomain() = SavingsContribution(
        id = id,
        goalId = goalId,
        amount = Money(amountMinor),
        timestamp = timestamp,
        note = note
    )

    companion object {
        fun fromDomain(contribution: SavingsContribution) = SavingsContributionEntity(
            id = contribution.id,
            goalId = contribution.goalId,
            amountMinor = contribution.amount.minorUnits,
            timestamp = contribution.timestamp,
            note = contribution.note
        )
    }
}
