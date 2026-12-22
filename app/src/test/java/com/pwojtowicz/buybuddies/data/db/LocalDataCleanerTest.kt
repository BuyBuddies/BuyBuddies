package com.pwojtowicz.buybuddies.data.db

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.entity.User
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class LocalDataCleanerTest {
    private lateinit var db: BuyBuddiesDatabase

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BuyBuddiesDatabase::class.java
        ).build()
    }

    @After
    fun tearDown() = db.close()

    private suspend fun addAccount(name: String, firebaseUid: String?) {
        db.userDao().insert(User(id = name, firebaseUid = firebaseUid, name = name))
        db.groceryListDao().insert(GroceryList(id = "$name-list", ownerId = name, name = name))
        db.groceryListItemDao().insert(GroceryListItem(listId = "$name-list", name = "milk"))
    }

    private suspend fun listIds() = db.groceryListDao().getAll().first().map { it.id }.toSet()

    @Test
    fun `clearAll removes users, lists and items`() = runTest {
        addAccount("anna", "uid-anna")

        LocalDataCleaner(db).clearAll()

        assertTrue(db.userDao().getAll().first().isEmpty())
        assertTrue(listIds().isEmpty())
        assertTrue(db.groceryListItemDao().getAll().first().isEmpty())
    }

    @Test
    fun `clearOtherAccounts keeps the current account and the guest`() = runTest {
        addAccount("anna", "uid-anna")
        addAccount("ben", "uid-ben")
        addAccount("guest", null)

        LocalDataCleaner(db).clearOtherAccounts("uid-ben")

        assertEquals(setOf("ben-list", "guest-list"), listIds())
        assertEquals(setOf("ben", "guest"), db.userDao().getAll().first().map { it.id }.toSet())
        assertEquals(2, db.groceryListItemDao().getAll().first().size)
    }
}
