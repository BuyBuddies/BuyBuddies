package com.pwojtowicz.buybuddies.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.entity.User
import com.pwojtowicz.buybuddies.data.enums.SyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class MigrationsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun open() = Room.databaseBuilder(context, BuyBuddiesDatabase::class.java, NAME)
        .addMigrations(MIGRATION_6_7, MIGRATION_7_8)
        .build()

    /** Version 6 has a foreign key on grocery_lists.ownerId, and neither 6 nor 7 has remoteId. */
    private fun turnIntoVersion6() {
        SQLiteDatabase.openDatabase(context.getDatabasePath(NAME).path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
            db.setForeignKeyConstraintsEnabled(false)
            val createTable = db.rawQuery("SELECT sql FROM sqlite_master WHERE name = 'grocery_lists'", null)
                .use { it.moveToFirst(); it.getString(0) }
                .replace("`remoteId` TEXT, ", "")
            val ownerKey = ", FOREIGN KEY(`ownerId`) REFERENCES `users`(`id`) " +
                "ON UPDATE NO ACTION ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED)"
            val columns = "id, ownerId, homeId, name, description, listStatus, sortOrder, " +
                "createdAt, updatedAt, syncedAt, syncStatus, deletedAt, version"
            db.execSQL("CREATE TEMP TABLE backup AS SELECT $columns FROM grocery_lists")
            db.execSQL("DROP TABLE grocery_lists")
            db.execSQL(createTable.trimEnd().removeSuffix(")") + ownerKey)
            db.execSQL("INSERT INTO grocery_lists ($columns) SELECT $columns FROM backup")
            db.execSQL("CREATE INDEX `index_grocery_lists_homeId` ON `grocery_lists` (`homeId`)")
            db.execSQL("CREATE INDEX `index_grocery_lists_ownerId` ON `grocery_lists` (`ownerId`)")
            db.version = 6
        }
    }

    @Test
    fun `migration keeps guest lists and items and accepts a Firebase UID as owner`() = runBlocking {
        open().apply {
            userDao().insert(User(id = "guest", name = "Guest"))
            groceryListDao().insert(GroceryList(id = "1", ownerId = "guest", name = "Weekly"))
            groceryListItemDao().insert(GroceryListItem(listId = "1", name = "Milk"))
            close()
        }
        turnIntoVersion6()

        val db = open()
        db.groceryListDao().insert(GroceryList(id = "2", ownerId = "firebase-uid", name = "Party"))

        assertEquals(setOf("Weekly", "Party"), db.groceryListDao().getAll().first().map { it.name }.toSet())
        assertEquals(listOf("Milk"), db.groceryListItemDao().getByListId("1").first().map { it.name })
        db.close()
    }

    @Test
    fun `migration keeps the server id of synced lists`() = runBlocking {
        open().apply {
            groceryListDao().insert(GroceryList(id = "42", name = "Weekly", syncStatus = SyncStatus.SYNCED))
            groceryListDao().insert(GroceryList(id = "uuid", name = "Guest list"))
            close()
        }
        turnIntoVersion6()

        val db = open()
        assertEquals("42", db.groceryListDao().getById("42")?.remoteId)
        assertNull(db.groceryListDao().getById("uuid")?.remoteId)
        db.close()
    }

    private companion object {
        const val NAME = "migration-test"
    }
}
