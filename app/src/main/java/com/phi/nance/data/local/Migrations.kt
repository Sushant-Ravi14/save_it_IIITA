package com.phi.nance.data.local

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/**
 * 4 → 5: adds the `budgets` table and its unique index. Existing tables are not touched.
 * The SQL is the same as Room generates in `schemas/.../5.json`, so Room's schema check passes.
 *
 * Written against [SQLiteConnection] (Room's current migration API), which covers both the
 * app's database and the driver-based MigrationTestHelper used in the tests.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `budgets` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "`year` INTEGER NOT NULL, " +
                "`month` INTEGER NOT NULL, " +
                "`category` TEXT NOT NULL)"
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_budgets_year_month_category` " +
                "ON `budgets` (`year`, `month`, `category`)"
        )
    }
}

/**
 * 5 → 6: adds `savings_goals` and `savings_contributions` tables with foreign-key cascade
 * deletion and an index on `goalId`. Existing tables are left untouched.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `savings_goals` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`name` TEXT NOT NULL, " +
                "`targetAmountMinor` INTEGER NOT NULL, " +
                "`createdAt` INTEGER NOT NULL, " +
                "`targetDate` INTEGER)"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS `savings_contributions` (" +
                "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                "`goalId` INTEGER NOT NULL, " +
                "`amountMinor` INTEGER NOT NULL, " +
                "`timestamp` INTEGER NOT NULL, " +
                "`note` TEXT, " +
                "FOREIGN KEY(`goalId`) REFERENCES `savings_goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )"
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_savings_contributions_goalId` " +
                "ON `savings_contributions` (`goalId`)"
        )
    }
}

/** Every migration, in order. Used by the app's database builder and by the migration tests. */
val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_4_5, MIGRATION_5_6)
