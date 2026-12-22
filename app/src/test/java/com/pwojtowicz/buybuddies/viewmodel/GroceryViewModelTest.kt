package com.pwojtowicz.buybuddies.viewmodel

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.data.db.BuyBuddiesDatabase
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.network.sync.DataSyncManager
import com.pwojtowicz.buybuddies.data.network.sync.SyncLock
import com.pwojtowicz.buybuddies.data.repository.FakeGroceryListItemApi
import com.pwojtowicz.buybuddies.data.repository.GroceryListItemRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class GroceryViewModelTest {
    private lateinit var db: BuyBuddiesDatabase
    private lateinit var viewModel: GroceryViewModel
    private val api = FakeGroceryListItemApi().apply { isOnline = false }
    private var isGuest = true

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BuyBuddiesDatabase::class.java
        ).allowMainThreadQueries().build()
        val guestModeManager = mockk<GuestModeManager> { every { isGuestMode() } answers { isGuest } }
        val items = GroceryListItemRepository(
            db.groceryListDao(), db.groceryListItemDao(), db.groceryListLabelDao(), guestModeManager, api,
            mockk<DataSyncManager>(relaxed = true), SyncLock()
        )
        viewModel = GroceryViewModel(mockk(), items, mockk(), guestModeManager)
        runBlocking { db.groceryListDao().insert(GroceryList(id = LIST, remoteId = "1", name = "Weekly")) }
    }

    @After
    fun tearDown() {
        viewModel.setActiveGroceryListId(null)
        db.close()
        Dispatchers.resetMain()
    }

    private fun awaitItems(vararg names: String) = runBlocking {
        withTimeout(5_000) {
            viewModel.groceryListItems.first { items -> items.map { it.name }.toSet() == names.toSet() }
        }
    }

    @Test
    fun `guest sees stored items and new ones`() {
        runBlocking { db.groceryListItemDao().insert(GroceryListItem(listId = LIST, name = "Milk")) }

        viewModel.setActiveGroceryListId(LIST)
        awaitItems("Milk")

        viewModel.createGroceryItem(LIST, "Eggs")
        awaitItems("Milk", "Eggs")
        assertEquals(0, api.requestCount)
    }

    @Test
    fun `signed-in user sees stored items and new ones while offline`() {
        isGuest = false
        runBlocking { db.groceryListItemDao().insert(GroceryListItem(listId = LIST, name = "Milk")) }

        viewModel.setActiveGroceryListId(LIST)
        awaitItems("Milk")

        viewModel.createGroceryItem(LIST, "Eggs")
        awaitItems("Milk", "Eggs")
    }

    private companion object {
        const val LIST = "list"
    }
}
