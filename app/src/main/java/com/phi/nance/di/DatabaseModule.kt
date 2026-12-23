package com.phi.nance.di

import androidx.room.Room
import com.phi.nance.data.local.ALL_MIGRATIONS
import com.phi.nance.data.local.AppDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val databaseModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            AppDatabase::class.java,
            "phinance.db"
        )
        // Real migrations only: a missing one should fail loudly, not wipe the user's data.
        .addMigrations(*ALL_MIGRATIONS)
        .build()
    }

    single { get<AppDatabase>().transactionDao() }
    single { get<AppDatabase>().friendDao() }
    single { get<AppDatabase>().accountDao() }
    single { get<AppDatabase>().budgetDao() }
    single { get<AppDatabase>().savingsGoalDao() }
}
