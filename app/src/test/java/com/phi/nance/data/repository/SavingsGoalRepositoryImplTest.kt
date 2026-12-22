package com.phi.nance.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.phi.nance.data.local.AppDatabase
import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.repository.SavingsGoalNotFoundException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SavingsGoalRepositoryImplTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: SavingsGoalRepositoryImpl

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).build()
        repository = SavingsGoalRepositoryImpl(db.savingsGoalDao())
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `goal CRUD persists and emits updates`() = runBlocking {
        val goalId = repository.createGoal(
            SavingsGoal(
                name = "Laptop",
                targetAmount = Money(5_000_000),
                createdAt = 1_000L,
                targetDate = 10_000L
            )
        )
        val created = repository.getGoal(goalId)!!
        assertEquals("Laptop", created.name)
        assertEquals(Money(5_000_000), created.targetAmount)
        assertEquals(listOf(created), repository.observeGoals().first())

        val updated = created.copy(name = "Workstation", targetAmount = Money(6_000_000), targetDate = null)
        assertTrue(repository.updateGoal(updated))
        assertEquals(updated, repository.observeGoal(goalId).first())

        assertTrue(repository.deleteGoal(goalId))
        assertNull(repository.getGoal(goalId))
        assertTrue(repository.observeGoals().first().isEmpty())
    }

    @Test
    fun `deleting a goal cascades to its contributions leaving no orphans`() = runBlocking {
        val laptopId = repository.createGoal(
            SavingsGoal(name = "Laptop", targetAmount = Money(5_000_000), createdAt = 1_000L)
        )
        val bikeId = repository.createGoal(
            SavingsGoal(name = "Bike", targetAmount = Money(2_000_000), createdAt = 2_000L)
        )

        repository.addContribution(SavingsContribution(goalId = laptopId, amount = Money(100_000), timestamp = 3_000L))
        repository.addContribution(SavingsContribution(goalId = laptopId, amount = Money(200_000), timestamp = 4_000L))
        val bikeContributionId = repository.addContribution(
            SavingsContribution(goalId = bikeId, amount = Money(50_000), timestamp = 5_000L)
        )

        assertTrue(repository.deleteGoal(laptopId))

        assertTrue(repository.observeContributionsForGoal(laptopId).first().isEmpty())
        val remaining = repository.observeAllContributions().first()
        assertEquals(1, remaining.size)
        assertEquals(bikeContributionId, remaining.single().id)
    }

    @Test(expected = SavingsGoalNotFoundException::class)
    fun `adding contribution to nonexistent goal fails via foreign key`() = runBlocking<Unit> {
        repository.addContribution(
            SavingsContribution(goalId = 999L, amount = Money(10_000), timestamp = 1_000L)
        )
    }

    @Test
    fun `contributions can be added, updated, deleted, and isolated from transactions`() = runBlocking {
        val goalId = repository.createGoal(
            SavingsGoal(name = "Emergency Fund", targetAmount = Money(1_000_000), createdAt = 1_000L)
        )
        val contributionId = repository.addContribution(
            SavingsContribution(goalId = goalId, amount = Money(250_000), timestamp = 2_000L, note = "Bonus")
        )

        val edited = SavingsContribution(
            id = contributionId,
            goalId = goalId,
            amount = Money(300_000),
            timestamp = 2_500L,
            note = "Updated bonus"
        )
        assertTrue(repository.updateContribution(edited))
        assertEquals(edited, repository.getContribution(contributionId))
        assertEquals(listOf(edited), repository.observeContributionsForGoal(goalId).first())

        assertTrue(db.transactionDao().getAllTransactions().first().isEmpty())

        assertTrue(repository.deleteContribution(contributionId))
        assertFalse(repository.deleteContribution(contributionId))
        assertTrue(repository.observeContributionsForGoal(goalId).first().isEmpty())
    }

    @Test
    fun `savings goals and contributions persist across database reopen`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val dbName = "savings-persistence-test.db"
        context.deleteDatabase(dbName)

        val db1 = Room.databaseBuilder(context, AppDatabase::class.java, dbName).build()
        val repo1 = SavingsGoalRepositoryImpl(db1.savingsGoalDao())
        val goalId = repo1.createGoal(
            SavingsGoal(name = "Trip", targetAmount = Money(2_500_000), createdAt = 1_000L, targetDate = 9_000L)
        )
        repo1.addContribution(
            SavingsContribution(goalId = goalId, amount = Money(750_000), timestamp = 2_000L, note = "Month 1")
        )
        db1.close()

        val db2 = Room.databaseBuilder(context, AppDatabase::class.java, dbName).build()
        try {
            val repo2 = SavingsGoalRepositoryImpl(db2.savingsGoalDao())
            val restoredGoal = repo2.getGoal(goalId)
            val restoredContributions = repo2.observeContributionsForGoal(goalId).first()
            assertEquals("Trip", restoredGoal?.name)
            assertEquals(Money(2_500_000), restoredGoal?.targetAmount)
            assertEquals(1, restoredContributions.size)
            assertEquals(Money(750_000), restoredContributions.single().amount)
            assertEquals("Month 1", restoredContributions.single().note)
        } finally {
            db2.close()
            context.deleteDatabase(dbName)
        }
    }
}
