package com.phi.nance.di

import com.phi.nance.data.datastore.PreferencesDataStore
import com.phi.nance.data.repository.AccountRepositoryImpl
import com.phi.nance.data.repository.BudgetRepositoryImpl
import com.phi.nance.data.repository.FriendRepositoryImpl
import com.phi.nance.data.repository.SavingsGoalRepositoryImpl
import com.phi.nance.data.repository.TransactionRepositoryImpl
import com.phi.nance.domain.repository.AccountRepository
import com.phi.nance.domain.repository.BudgetRepository
import com.phi.nance.domain.repository.FriendRepository
import com.phi.nance.domain.repository.SavingsGoalRepository
import com.phi.nance.domain.repository.TransactionRepository
import com.phi.nance.domain.usecase.AddAccountUseCase
import com.phi.nance.domain.usecase.AddBudgetUseCase
import com.phi.nance.domain.usecase.AddFriendUseCase
import com.phi.nance.domain.usecase.AddSavingsContributionUseCase
import com.phi.nance.domain.usecase.AddTransactionUseCase
import com.phi.nance.domain.usecase.CreateSavingsGoalUseCase
import com.phi.nance.domain.usecase.DeleteAccountUseCase
import com.phi.nance.domain.usecase.DeleteBudgetUseCase
import com.phi.nance.domain.usecase.DeleteSavingsContributionUseCase
import com.phi.nance.domain.usecase.DeleteSavingsGoalUseCase
import com.phi.nance.domain.usecase.DeleteTransactionUseCase
import com.phi.nance.domain.usecase.FilterTransactionsUseCase
import com.phi.nance.domain.usecase.GetAccountsUseCase
import com.phi.nance.domain.usecase.GetBudgetsForMonthUseCase
import com.phi.nance.domain.usecase.GetFriendsUseCase
import com.phi.nance.domain.usecase.GetMonthlyBudgetProgressUseCase
import com.phi.nance.domain.usecase.GetSavingsGoalContributionsUseCase
import com.phi.nance.domain.usecase.GetSavingsGoalProgressUseCase
import com.phi.nance.domain.usecase.GetSavingsGoalsUseCase
import com.phi.nance.domain.usecase.GetTransactionsUseCase
import com.phi.nance.domain.usecase.ParseQuickEntryUseCase
import com.phi.nance.domain.usecase.SettleFriendDebtUseCase
import com.phi.nance.domain.usecase.SubmitQuickEntryUseCase
import com.phi.nance.domain.usecase.UpdateBudgetUseCase
import com.phi.nance.domain.usecase.UpdateSavingsContributionUseCase
import com.phi.nance.domain.usecase.UpdateSavingsGoalUseCase
import com.phi.nance.domain.usecase.UpdateTransactionUseCase
import com.phi.nance.ui.screens.add.AddTransactionViewModel
import com.phi.nance.ui.screens.analytics.AnalyticsViewModel
import com.phi.nance.ui.screens.boarding.BoardingViewModel
import com.phi.nance.ui.screens.friends.FriendsViewModel
import com.phi.nance.ui.screens.home.HomeViewModel
import com.phi.nance.ui.screens.settings.SettingsViewModel
import com.phi.nance.ui.screens.transactions.TransactionsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    // DataStore
    single { PreferencesDataStore(androidContext()) }

    // Repositories
    single<TransactionRepository> { TransactionRepositoryImpl(get()) }
    single<FriendRepository>      { FriendRepositoryImpl(get()) }
    single<AccountRepository>     { AccountRepositoryImpl(get()) }
    single<BudgetRepository>      { BudgetRepositoryImpl(get()) }
    single<SavingsGoalRepository> { SavingsGoalRepositoryImpl(get()) }

    // Use cases
    factory { ParseQuickEntryUseCase() }
    factory { FilterTransactionsUseCase() }
    factory { AddTransactionUseCase(get()) }
    factory { SubmitQuickEntryUseCase(get(), get()) }
    factory { DeleteTransactionUseCase(get()) }
    factory { UpdateTransactionUseCase(get()) }
    factory { GetTransactionsUseCase(get()) }
    factory { AddFriendUseCase(get()) }
    factory { GetFriendsUseCase(get()) }
    factory { SettleFriendDebtUseCase(get()) }
    factory { GetAccountsUseCase(get()) }
    factory { AddAccountUseCase(get()) }
    factory { DeleteAccountUseCase(get()) }
    factory { AddBudgetUseCase(get()) }
    factory { UpdateBudgetUseCase(get()) }
    factory { DeleteBudgetUseCase(get()) }
    factory { GetBudgetsForMonthUseCase(get()) }
    factory { GetMonthlyBudgetProgressUseCase(get(), get()) }
    factory { CreateSavingsGoalUseCase(get()) }
    factory { UpdateSavingsGoalUseCase(get()) }
    factory { DeleteSavingsGoalUseCase(get()) }
    factory { GetSavingsGoalsUseCase(get()) }
    factory { AddSavingsContributionUseCase(get()) }
    factory { UpdateSavingsContributionUseCase(get()) }
    factory { DeleteSavingsContributionUseCase(get()) }
    factory { GetSavingsGoalContributionsUseCase(get()) }
    factory { GetSavingsGoalProgressUseCase(get()) }

    // ViewModels
    viewModel { HomeViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { TransactionsViewModel(get(), get(), get(), get()) }
    viewModel { AnalyticsViewModel(get(), get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { AddTransactionViewModel(get(), get(), get()) }
    viewModel { FriendsViewModel(get(), get(), get()) }
    viewModel { BoardingViewModel(get(), get()) }
}
