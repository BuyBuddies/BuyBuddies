package com.pwojtowicz.buybuddies.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Drops the foreign key from grocery_lists.ownerId to users.id. Signed-in users own lists by
 * Firebase UID, so the key rejected every list they had. SQLite can only do this by copying the table.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE `grocery_lists_new` (
                `id` TEXT NOT NULL, `ownerId` TEXT, `homeId` TEXT, `name` TEXT NOT NULL,
                `description` TEXT NOT NULL, `listStatus` TEXT NOT NULL, `sortOrder` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, `syncedAt` INTEGER NOT NULL,
                `syncStatus` TEXT NOT NULL, `deletedAt` INTEGER, `version` INTEGER NOT NULL,
                PRIMARY KEY(`id`),
                FOREIGN KEY(`homeId`) REFERENCES `homes`(`id`)
                    ON UPDATE NO ACTION ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED
            )
            """.trimIndent()
        )
        val columns = "id, ownerId, homeId, name, description, listStatus, sortOrder, " +
            "createdAt, updatedAt, syncedAt, syncStatus, deletedAt, version"
        db.execSQL("INSERT INTO grocery_lists_new ($columns) SELECT $columns FROM grocery_lists")
        db.execSQL("DROP TABLE grocery_lists")
        db.execSQL("ALTER TABLE grocery_lists_new RENAME TO grocery_lists")
        db.execSQL("CREATE INDEX `index_grocery_lists_homeId` ON `grocery_lists` (`homeId`)")
        db.execSQL("CREATE INDEX `index_grocery_lists_ownerId` ON `grocery_lists` (`ownerId`)")
    }
}

/** Adds the server's id of a list. Until now, synced lists used it as their local id. */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE grocery_lists ADD COLUMN remoteId TEXT")
        db.execSQL("UPDATE grocery_lists SET remoteId = id WHERE syncStatus = 'SYNCED'")
    }
}
