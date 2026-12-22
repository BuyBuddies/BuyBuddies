package com.pwojtowicz.buybuddies.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pwojtowicz.buybuddies.auth.AuthorizationClient
import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.auth.UserData
import com.pwojtowicz.buybuddies.data.api.GroceryListApiService
import com.pwojtowicz.buybuddies.data.db.BuyBuddiesDatabase
import com.pwojtowicz.buybuddies.data.dto.GroceryListDTO
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.entity.User
import com.pwojtowicz.buybuddies.utility.toIsoString
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
class GroceryListRepositoryTest {
    private lateinit var db: BuyBuddiesDatabase
    private lateinit var guestModeManager: GuestModeManager
    private lateinit var repository: GroceryListRepository
    private val api = mockk<GroceryListApiService>()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BuyBuddiesDatabase::class.java
        ).build()
        val authClient = mockk<AuthorizationClient> {
            every { getSignedInUser() } returns UserData(UID, "Anna", null, null)
        }
        guestModeManager = GuestModeManager(
            ApplicationProvider.getApplicationContext(), db.userDao(), db.groceryListDao()
        )
        repository = GroceryListRepository(
            authClient, api, db.groceryListDao(), db.groceryListItemDao(), guestModeManager
        )
    }

    @After
    fun tearDown() = db.close()

    private fun dto(id: String, name: String) = GroceryListDTO(
        id = id,
        name = name,
        description = "",
        ownerId = UID,
        homeId = null,
        status = "ACTIVE",
        createdAt = 0L.toIsoString(),
        updatedAt = 0L.toIsoString()
    )

    private suspend fun listNames() = repository.getListsForCurrentUser(UID).first().map { it.name }

    @Test
    fun `lists of a signed-in user are stored under the Firebase UID`() = runBlocking {
        db.userDao().insert(User(firebaseUid = UID, name = "Anna"))
        coEvery { api.getMyLists() } returns listOf(dto("1", "Weekly"))

        repository.fetchUserLists()

        assertEquals(listOf("Weekly"), listNames())
    }

    @Test
    fun `refreshing lists keeps their items and drops lists deleted elsewhere`() = runBlocking {
        coEvery { api.getMyLists() } returns listOf(dto("1", "Weekly"), dto("2", "Party"))
        repository.fetchUserLists()
        db.groceryListItemDao().insert(GroceryListItem(listId = "1", name = "Milk"))
        db.groceryListItemDao().insert(GroceryListItem(listId = "2", name = "Cake"))

        coEvery { api.getMyLists() } returns listOf(dto("1", "Weekly shop"))
        repository.fetchUserLists()

        assertEquals(listOf("Weekly shop"), listNames())
        assertEquals(listOf("Milk"), db.groceryListItemDao().getAll().first().map { it.name })
    }

    @Test
    fun `guest items move to the account with their list`() = runBlocking {
        guestModeManager.setGuestMode(true)
        val guestId = guestModeManager.getGuestUserId()
        db.groceryListDao().insert(GroceryList(id = "guest-list", ownerId = guestId, name = "Weekly"))
        db.groceryListItemDao().insert(GroceryListItem(listId = "guest-list", name = "Milk"))
        coEvery { api.createGroceryList(any()) } returns dto("server-list", "Weekly")

        repository.migrateGuestDataToAuthenticatedUser(UID)
        guestModeManager.clearGuestMode()

        assertEquals(listOf("Weekly"), listNames())
        val item = db.groceryListItemDao().getByListId("server-list").first().single()
        assertEquals("Milk", item.name)
        assertTrue(item.isLocalOnly())
    }

    @Test
    fun `leaving guest mode deletes the guest's lists`() = runBlocking {
        guestModeManager.setGuestMode(true)
        val guestId = guestModeManager.getGuestUserId()
        db.groceryListDao().insert(GroceryList(ownerId = guestId, name = "Weekly"))

        guestModeManager.clearGuestMode()

        assertTrue(db.groceryListDao().getAll().first().isEmpty())
    }

    private companion object {
        const val UID = "firebase-uid"
    }
}
