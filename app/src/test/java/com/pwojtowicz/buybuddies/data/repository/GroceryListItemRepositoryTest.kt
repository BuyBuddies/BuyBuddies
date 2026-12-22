package com.pwojtowicz.buybuddies.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.data.db.BuyBuddiesDatabase
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.enums.PurchaseStatus
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class GroceryListItemRepositoryTest {
    private lateinit var db: BuyBuddiesDatabase
    private lateinit var repository: GroceryListItemRepository
    private val api = FakeGroceryListItemApi()
    private var isGuest = false

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BuyBuddiesDatabase::class.java
        ).build()
        val guestModeManager = mockk<GuestModeManager> { every { isGuestMode() } answers { isGuest } }
        repository = GroceryListItemRepository(
            db.groceryListDao(), db.groceryListItemDao(), db.groceryListLabelDao(), guestModeManager, api
        )
        runBlocking { db.groceryListDao().insert(GroceryList(id = LIST, name = "Weekly")) }
    }

    @After
    fun tearDown() = db.close()

    private suspend fun stored() = repository.getAllGroceryItemsByListId(LIST).first()
    private suspend fun storedNames() = stored().map { it.name }.toSet()
    private suspend fun add(name: String) =
        repository.createGroceryListItem(GroceryListItem(listId = LIST, name = name))
    private fun serverNames() = api.items.values.map { it.groceryItemName }.sorted()

    @Test
    fun `guest can add, edit and delete without any request`() = runBlocking {
        isGuest = true
        add("Milk")
        add("Eggs")
        repository.fetchGroceryItemsByListId(LIST)

        val milk = stored().first { it.name == "Milk" }
        repository.updateItem(milk.copy(quantity = 2.0))
        repository.deleteGroceryItem(stored().first { it.name == "Eggs" })

        assertEquals(listOf("Milk" to 2.0), stored().map { it.name to it.quantity })
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `item added offline is kept and sent once`() = runBlocking {
        api.isOnline = false
        add("Milk")
        assertEquals(setOf("Milk"), storedNames())

        api.isOnline = true
        repository.fetchGroceryItemsByListId(LIST)
        repository.fetchGroceryItemsByListId(LIST)

        assertEquals(listOf("Milk"), serverNames())
        assertEquals(api.items.keys.toList(), stored().map { it.id })
    }

    @Test
    fun `item added and edited offline reaches the server with the edit`() = runBlocking {
        api.isOnline = false
        add("Milk")
        repository.updateItem(stored().single().copy(name = "Oat milk", quantity = 3.0))

        api.isOnline = true
        repository.syncUnsentItems()

        assertEquals(listOf("Oat milk" to 3.0), api.items.values.map { it.groceryItemName to it.quantity })
        assertEquals(setOf("Oat milk"), storedNames())
    }

    @Test
    fun `edit made offline is not overwritten by the refresh`() = runBlocking {
        val id = api.add(LIST, "Milk")
        repository.fetchGroceryItemsByListId(LIST)
        api.isOnline = false
        repository.updateItem(stored().single().copy(purchaseStatus = PurchaseStatus.PURCHASED))

        api.isOnline = true
        repository.fetchGroceryItemsByListId(LIST)

        assertEquals(PurchaseStatus.PURCHASED, stored().single().purchaseStatus)
        assertEquals(PurchaseStatus.PURCHASED, api.items.getValue(id).status)
        assertTrue(db.groceryListItemDao().getUnsynced(LIST).isEmpty())
    }

    @Test
    fun `item deleted offline stays hidden and is deleted on the server later`() = runBlocking {
        api.add(LIST, "Milk")
        api.add(LIST, "Eggs")
        repository.fetchGroceryItemsByListId(LIST)
        api.isOnline = false
        repository.deleteGroceryItem(stored().first { it.name == "Milk" })
        assertEquals(setOf("Eggs"), storedNames())

        api.isOnline = true
        repository.fetchGroceryItemsByListId(LIST)

        assertEquals(setOf("Eggs"), storedNames())
        assertEquals(listOf("Eggs"), serverNames())
    }

    @Test
    fun `item is not duplicated when the server saved it but the answer was lost`() = runBlocking {
        api.isOnline = false
        add("Milk")
        val id = api.add(LIST, "Milk")

        api.isOnline = true
        repository.fetchGroceryItemsByListId(LIST)

        assertEquals(listOf("Milk"), serverNames())
        assertEquals(listOf(id), stored().map { it.id })
    }

    @Test
    fun `item can be deleted offline and added again`() = runBlocking {
        api.add(LIST, "Milk")
        repository.fetchGroceryItemsByListId(LIST)
        api.isOnline = false
        repository.deleteGroceryItem(stored().single())
        add("Milk")

        api.isOnline = true
        repository.fetchGroceryItemsByListId(LIST)

        assertEquals(listOf("Milk"), serverNames())
        assertEquals(setOf("Milk"), storedNames())
    }

    @Test
    fun `failed refresh keeps stored items`() = runBlocking {
        api.add(LIST, "Milk")
        repository.fetchGroceryItemsByListId(LIST)
        api.errorCode = 500

        try {
            repository.fetchGroceryItemsByListId(LIST)
            fail("Expected the server error to be reported")
        } catch (e: IllegalStateException) {
            assertEquals(setOf("Milk"), storedNames())
        }
    }

    @Test
    fun `item comes back when the server refuses to delete it`() = runBlocking {
        api.add(LIST, "Milk")
        repository.fetchGroceryItemsByListId(LIST)
        api.errorCode = 403

        try {
            repository.deleteGroceryItem(stored().single())
            fail("Expected the server error to be reported")
        } catch (e: IllegalStateException) {
            assertEquals(setOf("Milk"), storedNames())
        }
    }

    private companion object {
        const val LIST = "list"
    }
}
