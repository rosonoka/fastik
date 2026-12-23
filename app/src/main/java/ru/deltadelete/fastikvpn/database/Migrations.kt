package ru.deltadelete.fastikvpn.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * v1 -> v2: добавляются подписки и подключения.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `subscriptions` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `url` TEXT NOT NULL,
                `updatedAt` INTEGER,
                `usedBytes` INTEGER,
                `totalBytes` INTEGER,
                `expireAt` INTEGER
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `connections` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `subscriptionId` INTEGER,
                `name` TEXT NOT NULL,
                `host` TEXT,
                `port` INTEGER,
                `link` TEXT,
                `position` INTEGER NOT NULL,
                `outbound` TEXT NOT NULL,
                FOREIGN KEY(`subscriptionId`) REFERENCES `subscriptions`(`id`)
                    ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_connections_subscriptionId` ON `connections` (`subscriptionId`)"
        )
    }
}