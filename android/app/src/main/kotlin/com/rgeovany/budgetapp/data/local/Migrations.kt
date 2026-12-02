package com.rgeovany.budgetapp.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Adds account visibility (isHidden) and a last-4-digits mask for telling apart same-named accounts. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE accounts ADD COLUMN isHidden INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE accounts ADD COLUMN mask TEXT")
    }
}

/**
 * Adds merchant_overrides: a remembered category correction (sticks across
 * syncs) and/or a display nickname (e.g. "Steam" instead of the bank's raw
 * merchant string) per merchant.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `merchant_overrides` (
                `merchantKey` TEXT NOT NULL,
                `categoryId` INTEGER,
                `nickname` TEXT,
                PRIMARY KEY(`merchantKey`),
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON DELETE SET NULL
            )
            """.trimIndent(),
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_merchant_overrides_categoryId` " +
                "ON `merchant_overrides` (`categoryId`)",
        )
    }
}
