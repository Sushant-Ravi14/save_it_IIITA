package com.phi.nance.domain.usecase

import com.phi.nance.domain.model.Money
import com.phi.nance.domain.model.SavingsContribution
import com.phi.nance.domain.model.SavingsGoal
import com.phi.nance.domain.model.SavingsGoalProgress
import com.phi.nance.domain.model.SavingsGoalStatus
import com.phi.nance.domain.repository.SavingsGoalNotFoundException
import com.phi.nance.domain.repository.SavingsGoalRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.math.BigDecimal

class SavingsGoalUseCasesTest {

    private lateinit var repository: FakeSavingsGoalRepository
    private lateinit var createGoal: CreateSavingsGoalUseCase
    private lateinit var updateGoal: UpdateSavingsGoalUseCase
    private lateinit var deleteGoal: DeleteSavingsGoalUseCase
    private lateinit var getGoals: GetSavingsGoalsUseCase
    private lateinit var addContribution: AddSavingsContributionUseCase
    private lateinit var updateContribution: UpdateSavingsContributionUseCase
    private lateinit var deleteContribution: DeleteSavingsContributionUseCase
    private lateinit var getContributions: GetSavingsGoalContributionsUseCase
    private lateinit var getProgress: GetSavingsGoalProgressUseCase

    @Before
    fun setUp() {
        repository = FakeSavingsGoalRepository()
        createGoal = CreateSavingsGoalUseCase(repository)
        updateGoal = UpdateSavingsGoalUseCase(repository)
        deleteGoal = DeleteSavingsGoalUseCase(repository)
        getGoals = GetSavingsGoalsUseCase(repository)
        addContribution = AddSavingsContributionUseCase(repository)
        updateContribution = UpdateSavingsContributionUseCase(repository)
        deleteContribution = DeleteSavingsContributionUseCase(repository)
        getContributions = GetSavingsGoalContributionsUseCase(repository)
        getProgress = GetSavingsGoalProgressUseCase(repository)
    }

    @Test
    fun `expected progress and status examples for 10000 target`() = runBlocking {
        val target = Money.of(BigDecimal("10000"))
        val goal = (createGoal(SavingsGoal(name = "Camera", targetAmount = target, createdAt = 100L, targetDate = 5000L))
            as SavingsGoalResult.Saved).goal

        // ₹0 -> 0%, NOT_STARTED
        var progress = getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!
        assertEquals(Money.ZERO, progress.savedAmount)
        assertEquals(target, progress.remainingAmount)
        assertEquals(Money.ZERO, progress.excessAmount)
        assertEquals(0.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.NOT_STARTED, progress.status)

        // ₹2,500 -> 25%, IN_PROGRESS
        val c1 = (addContribution(
            SavingsContribution(goalId = goal.id, amount = Money.of(BigDecimal("2500")), timestamp = 200L)
        ) as SavingsContributionResult.Saved).contribution
        progress = getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!
        assertEquals(Money.of(BigDecimal("2500")), progress.savedAmount)
        assertEquals(Money.of(BigDecimal("7500")), progress.remainingAmount)
        assertEquals(Money.ZERO, progress.excessAmount)
        assertEquals(25.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, progress.status)

        // +₹5,000 = ₹7,500 -> 75%, IN_PROGRESS
        addContribution(SavingsContribution(goalId = goal.id, amount = Money.of(BigDecimal("5000")), timestamp = 300L))
        progress = getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!
        assertEquals(Money.of(BigDecimal("7500")), progress.savedAmount)
        assertEquals(Money.of(BigDecimal("2500")), progress.remainingAmount)
        assertEquals(75.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, progress.status)

        // +₹2,500 = ₹10,000 -> 100%, COMPLETED
        addContribution(SavingsContribution(goalId = goal.id, amount = Money.of(BigDecimal("2500")), timestamp = 400L))
        progress = getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!
        assertEquals(Money.of(BigDecimal("10000")), progress.savedAmount)
        assertEquals(Money.ZERO, progress.remainingAmount)
        assertEquals(Money.ZERO, progress.excessAmount)
        assertEquals(100.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.COMPLETED, progress.status)

        // +₹2,000 = ₹12,000 -> 120%, COMPLETED with ₹2,000 excess
        addContribution(SavingsContribution(goalId = goal.id, amount = Money.of(BigDecimal("2000")), timestamp = 500L))
        progress = getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!
        assertEquals(Money.of(BigDecimal("12000")), progress.savedAmount)
        assertEquals(Money.ZERO, progress.remainingAmount)
        assertEquals(Money.of(BigDecimal("2000")), progress.excessAmount)
        assertEquals(120.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.COMPLETED, progress.status)

        // Editing c1 down so total drops to ₹9,500 transitions back to IN_PROGRESS
        updateContribution(c1.copy(amount = Money.of(BigDecimal("1")), note = "Edited"))
        progress = getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!
        assertEquals(Money.of(BigDecimal("9501")), progress.savedAmount)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, progress.status)
    }

    @Test
    fun `invalid goal names, zero or negative targets, and missing goal are rejected`() = runBlocking {
        assertEquals(
            SavingsGoalResult.Rejected(SavingsGoalError.InvalidName),
            createGoal(SavingsGoal(name = "   ", targetAmount = Money(1000), createdAt = 1L))
        )
        assertEquals(
            SavingsGoalResult.Rejected(SavingsGoalError.InvalidAmount),
            createGoal(SavingsGoal(name = "Phone", targetAmount = Money.ZERO, createdAt = 1L))
        )
        assertEquals(
            SavingsGoalResult.Rejected(SavingsGoalError.InvalidAmount),
            createGoal(SavingsGoal(name = "Phone", targetAmount = Money(-500), createdAt = 1L))
        )
        assertEquals(
            SavingsGoalResult.Rejected(SavingsGoalError.NotFound),
            updateGoal(SavingsGoal(id = 404L, name = "Phone", targetAmount = Money(1000), createdAt = 1L))
        )
    }

    @Test
    fun `zero, negative, and nonexistent goal contributions are rejected`() = runBlocking {
        val goal = (createGoal(SavingsGoal(name = "Trip", targetAmount = Money(100_000), createdAt = 1L))
            as SavingsGoalResult.Saved).goal

        assertEquals(
            SavingsContributionResult.Rejected(SavingsContributionError.InvalidAmount),
            addContribution(SavingsContribution(goalId = goal.id, amount = Money.ZERO, timestamp = 2L))
        )
        assertEquals(
            SavingsContributionResult.Rejected(SavingsContributionError.InvalidAmount),
            addContribution(SavingsContribution(goalId = goal.id, amount = Money(-100), timestamp = 2L))
        )
        assertEquals(
            SavingsContributionResult.Rejected(SavingsContributionError.GoalNotFound),
            addContribution(SavingsContribution(goalId = 999L, amount = Money(1000), timestamp = 2L))
        )
        assertEquals(
            SavingsContributionResult.Rejected(SavingsContributionError.NotFound),
            updateContribution(SavingsContribution(id = 999L, goalId = goal.id, amount = Money(1000), timestamp = 2L))
        )
    }

    @Test
    fun `deadline overdue and completed retention and undated goal behavior`() = runBlocking {
        val overdueGoal = (createGoal(
            SavingsGoal(name = "Overdue", targetAmount = Money(100_000), createdAt = 100L, targetDate = 1000L)
        ) as SavingsGoalResult.Saved).goal
        val completedPastDeadline = (createGoal(
            SavingsGoal(name = "Completed", targetAmount = Money(100_000), createdAt = 100L, targetDate = 1000L)
        ) as SavingsGoalResult.Saved).goal
        val undatedGoal = (createGoal(
            SavingsGoal(name = "Undated", targetAmount = Money(100_000), createdAt = 100L, targetDate = null)
        ) as SavingsGoalResult.Saved).goal

        addContribution(SavingsContribution(goalId = overdueGoal.id, amount = Money(40_000), timestamp = 200L))
        addContribution(SavingsContribution(goalId = completedPastDeadline.id, amount = Money(100_000), timestamp = 200L))

        val nowAfterDeadline = 2000L
        val allProgress = getProgress.observeAllGoalsProgress(clock = { nowAfterDeadline }).first()
            .associateBy { it.goal.id }

        assertEquals(SavingsGoalStatus.OVERDUE, allProgress.getValue(overdueGoal.id).status)
        assertEquals(SavingsGoalStatus.COMPLETED, allProgress.getValue(completedPastDeadline.id).status)
        assertEquals(SavingsGoalStatus.NOT_STARTED, allProgress.getValue(undatedGoal.id).status)
    }

    @Test
    fun `deleting contribution from completed goal recalculates status and modifying target updates progress`() = runBlocking {
        val goal = (createGoal(
            SavingsGoal(name = "Laptop", targetAmount = Money(100_000), createdAt = 100L, targetDate = 5000L)
        ) as SavingsGoalResult.Saved).goal

        val c1 = (addContribution(
            SavingsContribution(goalId = goal.id, amount = Money(60_000), timestamp = 200L)
        ) as SavingsContributionResult.Saved).contribution
        val c2 = (addContribution(
            SavingsContribution(goalId = goal.id, amount = Money(40_000), timestamp = 300L)
        ) as SavingsContributionResult.Saved).contribution

        assertEquals(
            SavingsGoalStatus.COMPLETED,
            getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!.status
        )

        // Delete c2 -> ₹600 saved out of ₹1,000 -> IN_PROGRESS
        assertTrue(deleteContribution(c2.id))
        var progress = getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!
        assertEquals(Money(60_000), progress.savedAmount)
        assertEquals(Money(40_000), progress.remainingAmount)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, progress.status)

        // Lower target to ₹500 after contributions -> COMPLETED with ₹100 excess
        updateGoal(goal.copy(targetAmount = Money(50_000)))
        progress = getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!
        assertEquals(Money(50_000), progress.targetAmount)
        assertEquals(Money.ZERO, progress.remainingAmount)
        assertEquals(Money(10_000), progress.excessAmount)
        assertEquals(120.0, progress.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.COMPLETED, progress.status)

        // Delete c1 -> NOT_STARTED
        assertTrue(deleteContribution(c1.id))
        assertEquals(
            SavingsGoalStatus.NOT_STARTED,
            getProgress.observeGoalProgress(goal.id, clock = { 1000L }).first()!!.status
        )
    }

    @Test
    fun `multiple goals stay independent and decimal precision avoids float drift`() = runBlocking {
        val g1 = (createGoal(
            SavingsGoal(name = "  Emergency  ", targetAmount = Money.of(BigDecimal("100.00")), createdAt = 1L)
        ) as SavingsGoalResult.Saved).goal
        val g2 = (createGoal(
            SavingsGoal(name = "Books", targetAmount = Money.of(BigDecimal("500.00")), createdAt = 2L)
        ) as SavingsGoalResult.Saved).goal

        assertEquals("Emergency", g1.name)

        addContribution(
            SavingsContribution(goalId = g1.id, amount = Money.fromDouble(0.10), timestamp = 10L, note = "  coins ")
        )
        addContribution(
            SavingsContribution(goalId = g1.id, amount = Money.fromDouble(0.20), timestamp = 11L, note = "   ")
        )
        addContribution(
            SavingsContribution(goalId = g1.id, amount = Money.of(BigDecimal("33.03")), timestamp = 12L)
        )
        addContribution(
            SavingsContribution(goalId = g2.id, amount = Money.of(BigDecimal("250.00")), timestamp = 13L)
        )

        val g1History = getContributions(g1.id).first()
        assertEquals(3, g1History.size)
        assertEquals("coins", g1History.first { it.timestamp == 10L }.note)
        assertNull(g1History.first { it.timestamp == 11L }.note)

        val progressMap = getProgress.observeAllGoalsProgress(clock = { 100L }).first().associateBy { it.goal.id }
        val p1 = progressMap.getValue(g1.id)
        val p2 = progressMap.getValue(g2.id)

        assertEquals(Money.of(BigDecimal("33.33")), p1.savedAmount)
        assertEquals(Money.of(BigDecimal("66.67")), p1.remainingAmount)
        assertEquals(33.33, p1.completionPercent, 0.001)
        assertEquals(Money.of(BigDecimal("250.00")), p2.savedAmount)
        assertEquals(50.0, p2.completionPercent, 0.001)

        assertTrue(deleteGoal(g1.id))
        assertFalse(deleteGoal(g1.id))
        assertNull(getGoals.getById(g1.id))
        assertEquals(listOf(g2), getGoals.observeAll().first())
    }

    @Test
    fun `progress flow emits reactive updates when contributions change`() = runBlocking {
        val goal = (createGoal(SavingsGoal(name = "Car", targetAmount = Money(100_000), createdAt = 1L))
            as SavingsGoalResult.Saved).goal

        val channel = Channel<SavingsGoalProgress?>(Channel.UNLIMITED)
        val job = launch {
            getProgress.observeGoalProgress(goal.id, clock = { 500L }).collect {
                channel.send(it)
            }
        }

        val first = withTimeout(5_000) { channel.receive() }
        assertEquals(0.0, first!!.completionPercent, 0.001)

        val c1 = (addContribution(SavingsContribution(goalId = goal.id, amount = Money(50_000), timestamp = 2L))
            as SavingsContributionResult.Saved).contribution
        val second = withTimeout(5_000) { channel.receive() }
        assertEquals(50.0, second!!.completionPercent, 0.001)

        updateContribution(c1.copy(amount = Money(100_000)))
        val third = withTimeout(5_000) { channel.receive() }
        assertEquals(100.0, third!!.completionPercent, 0.001)
        assertEquals(SavingsGoalStatus.COMPLETED, third.status)

        job.cancel()
    }

    @Test
    fun `deadline passing triggers automatic transition from IN_PROGRESS to OVERDUE without DB edits or restarting collection`() = runBlocking {
        val goal = (createGoal(
            SavingsGoal(name = "Laptop", targetAmount = Money(100_000), createdAt = 100L, targetDate = 1_500L)
        ) as SavingsGoalResult.Saved).goal
        addContribution(SavingsContribution(goalId = goal.id, amount = Money(40_000), timestamp = 200L))

        var currentNow = 1_000L
        val ticker = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val singleGoalEmissions = Channel<SavingsGoalProgress?>(Channel.UNLIMITED)
        val allGoalsEmissions = Channel<List<SavingsGoalProgress>>(Channel.UNLIMITED)

        val singleJob = launch {
            getProgress.observeGoalProgress(goal.id, clock = { currentNow }, ticker = ticker).collect {
                singleGoalEmissions.send(it)
            }
        }
        val allJob = launch {
            getProgress.observeAllGoalsProgress(clock = { currentNow }, ticker = ticker).collect {
                allGoalsEmissions.send(it)
            }
        }

        val initialSingle = withTimeout(5_000) { singleGoalEmissions.receive() }!!
        val initialAll = withTimeout(5_000) { allGoalsEmissions.receive() }.single()
        assertEquals(SavingsGoalStatus.IN_PROGRESS, initialSingle.status)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, initialAll.status)

        // Advance time past targetDate without touching the database or restarting flow collection.
        currentNow = 1_501L
        assertTrue(ticker.tryEmit(Unit))

        val overdueSingle = withTimeout(5_000) { singleGoalEmissions.receive() }!!
        val overdueAll = withTimeout(5_000) { allGoalsEmissions.receive() }.single()
        assertEquals(SavingsGoalStatus.OVERDUE, overdueSingle.status)
        assertEquals(SavingsGoalStatus.OVERDUE, overdueAll.status)

        singleJob.cancel()
        allJob.cancel()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `built-in deadline scheduler transitions IN_PROGRESS to OVERDUE using virtual time without DB changes`() = runTest {
        val goal = (createGoal(
            SavingsGoal(name = "Phone", targetAmount = Money(50_000), createdAt = 100L, targetDate = 1_000L)
        ) as SavingsGoalResult.Saved).goal
        addContribution(SavingsContribution(goalId = goal.id, amount = Money(10_000), timestamp = 200L))

        val emissions = mutableListOf<SavingsGoalProgress?>()
        val job = launch {
            getProgress.observeGoalProgress(
                goal.id,
                clock = { testScheduler.currentTime }
            ).collect {
                emissions.add(it)
            }
        }

        runCurrent()
        assertEquals(1, emissions.size)
        assertEquals(SavingsGoalStatus.IN_PROGRESS, emissions[0]!!.status)

        // Advance up to the deadline boundary: still IN_PROGRESS.
        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(1, emissions.size)

        // Advance 1 ms past targetDate: scheduler wakes up and emits OVERDUE.
        advanceTimeBy(1L)
        runCurrent()
        assertEquals(2, emissions.size)
        assertEquals(SavingsGoalStatus.OVERDUE, emissions[1]!!.status)

        job.cancel()
    }

    @Test
    fun `add and update contribution map getGoal errors to SaveFailed while preserving CancellationException`() = runBlocking {
        var failureToThrow: Throwable = IllegalStateException("DB read error")
        val failingRepo = object : SavingsGoalRepository by repository {
            override suspend fun getGoal(id: Long): SavingsGoal? = throw failureToThrow
        }
        val addWithError = AddSavingsContributionUseCase(failingRepo)
        val updateWithError = UpdateSavingsContributionUseCase(failingRepo)

        val contribution = SavingsContribution(id = 1L, goalId = 1L, amount = Money(5_000), timestamp = 100L)
        assertEquals(
            SavingsContributionResult.Rejected(SavingsContributionError.SaveFailed),
            addWithError(contribution)
        )
        assertEquals(
            SavingsContributionResult.Rejected(SavingsContributionError.SaveFailed),
            updateWithError(contribution)
        )

        failureToThrow = CancellationException("Coroutine cancelled")
        var addCancelled = false
        try {
            addWithError(contribution)
        } catch (_: CancellationException) {
            addCancelled = true
        }
        assertTrue(addCancelled)

        var updateCancelled = false
        try {
            updateWithError(contribution)
        } catch (_: CancellationException) {
            updateCancelled = true
        }
        assertTrue(updateCancelled)
    }

    private class FakeSavingsGoalRepository : SavingsGoalRepository {
        private var nextGoalId = 1L
        private var nextContributionId = 1L
        private val goals = MutableStateFlow<List<SavingsGoal>>(emptyList())
        private val contributions = MutableStateFlow<List<SavingsContribution>>(emptyList())

        override fun observeGoals(): Flow<List<SavingsGoal>> = goals

        override fun observeGoal(id: Long): Flow<SavingsGoal?> =
            goals.map { list -> list.firstOrNull { it.id == id } }

        override suspend fun getGoal(id: Long): SavingsGoal? =
            goals.value.firstOrNull { it.id == id }

        override suspend fun createGoal(goal: SavingsGoal): Long {
            val id = nextGoalId++
            goals.value = listOf(goal.copy(id = id)) + goals.value
            return id
        }

        override suspend fun updateGoal(goal: SavingsGoal): Boolean {
            if (goals.value.none { it.id == goal.id }) return false
            goals.value = goals.value.map { if (it.id == goal.id) goal else it }
            return true
        }

        override suspend fun deleteGoal(id: Long): Boolean {
            if (goals.value.none { it.id == id }) return false
            goals.value = goals.value.filterNot { it.id == id }
            contributions.value = contributions.value.filterNot { it.goalId == id }
            return true
        }

        override fun observeContributionsForGoal(goalId: Long): Flow<List<SavingsContribution>> =
            contributions.map { list -> list.filter { it.goalId == goalId } }

        override fun observeAllContributions(): Flow<List<SavingsContribution>> = contributions

        override suspend fun getContribution(id: Long): SavingsContribution? =
            contributions.value.firstOrNull { it.id == id }

        override suspend fun addContribution(contribution: SavingsContribution): Long {
            if (goals.value.none { it.id == contribution.goalId }) {
                throw SavingsGoalNotFoundException()
            }
            val id = nextContributionId++
            contributions.value = listOf(contribution.copy(id = id)) + contributions.value
            return id
        }

        override suspend fun updateContribution(contribution: SavingsContribution): Boolean {
            if (goals.value.none { it.id == contribution.goalId }) {
                throw SavingsGoalNotFoundException()
            }
            if (contributions.value.none { it.id == contribution.id }) return false
            contributions.value = contributions.value.map { if (it.id == contribution.id) contribution else it }
            return true
        }

        override suspend fun deleteContribution(id: Long): Boolean {
            if (contributions.value.none { it.id == id }) return false
            contributions.value = contributions.value.filterNot { it.id == id }
            return true
        }
    }
}
