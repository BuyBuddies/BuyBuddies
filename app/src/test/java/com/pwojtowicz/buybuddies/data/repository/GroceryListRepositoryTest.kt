package com.pwojtowicz.buybuddies.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.pwojtowicz.buybuddies.auth.AuthorizationClient
import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.auth.UserData
import com.pwojtowicz.buybuddies.data.api.GroceryListApiService
import com.pwojtowicz.buybuddies.data.db.BuyBuddiesDatabase
import com.pwojtowicz.buybuddies.data.entity.GroceryList
import com.pwojtowicz.buybuddies.data.entity.GroceryListItem
import com.pwojtowicz.buybuddies.data.entity.User
import com.pwojtowicz.buybuddies.data.network.sync.DataSyncManager
import com.pwojtowicz.buybuddies.data.network.sync.SyncLock
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class GroceryListRepositoryTest {
    private lateinit var db: BuyBuddiesDatabase
    private lateinit var guestModeManager: GuestModeManager
    private lateinit var repository: GroceryListRepository
    private lateinit var items: GroceryListItemRepository
    private val api = FakeGroceryListApi()
    private val itemApi = FakeGroceryListItemApi()
    private val dataSyncManager = mockk<DataSyncManager>(relaxed = true)
    private val syncLock = SyncLock()

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            BuyBuddiesDatabase::class.java
        ).build()
        guestModeManager = GuestModeManager(
            ApplicationProvider.getApplicationContext(), db.userDao(), db.groceryListDao()
        )
        repository = repositoryWith(api)
        items = GroceryListItemRepository(
            db.groceryListDao(), db.groceryListItemDao(), db.groceryListLabelDao(), guestModeManager, itemApi,
            dataSyncManager, syncLock
        )
    }

    @After
    fun tearDown() = db.close()

    private fun repositoryWith(api: GroceryListApiService): GroceryListRepository {
        val authClient = mockk<AuthorizationClient> {
            every { getSignedInUser() } returns UserData(UID, "Anna", null, null)
        }
        return GroceryListRepository(
            authClient, api, db.groceryListDao(), guestModeManager, dataSyncManager, syncLock
        )
    }

    private fun setOnline(isOnline: Boolean) {
        api.isOnline = isOnline
        itemApi.isOnline = isOnline
    }

    /** What the background sync does. */
    private suspend fun sync() {
        repository.fetchUserLists()
        items.syncAllItems()
    }

    private suspend fun create(name: String): String {
        val id = repository.createGroceryList(GroceryList(name = name, ownerId = UID))
        repository.sendNewList(id)
        return id
    }

    private suspend fun lists() = repository.getListsForCurrentUser(UID).first()
    private suspend fun listNames() = lists().map { it.name }
    private suspend fun itemNames(listId: String) = items.getAllGroceryItemsByListId(listId).first().map { it.name }
    private fun serverNames() = api.lists.values.map { it.name }

    @Test
    fun `lists of a signed-in user are stored under the Firebase UID`() = runBlocking {
        db.userDao().insert(User(firebaseUid = UID, name = "Anna"))
        api.add("Weekly", UID)

        repository.fetchUserLists()

        assertEquals(listOf("Weekly"), listNames())
    }

    @Test
    fun `refreshing lists keeps their items and drops lists deleted elsewhere`() = runBlocking {
        val weekly = api.add("Weekly", UID)
        val party = api.add("Party", UID)
        repository.fetchUserLists()
        db.groceryListItemDao().insert(GroceryListItem(listId = weekly, name = "Milk"))
        db.groceryListItemDao().insert(GroceryListItem(listId = party, name = "Cake"))

        api.updateListName(weekly, "Weekly shop")
        api.deleteGroceryList(party)
        repository.fetchUserLists()

        assertEquals(listOf("Weekly shop"), listNames())
        assertEquals(listOf("Milk"), db.groceryListItemDao().getAll().first().map { it.name })
    }

    @Test
    fun `list created offline is sent with its items and keeps its id`() = runBlocking {
        setOnline(false)
        val id = create("Weekly")
        items.createGroceryListItem(GroceryListItem(listId = id, name = "Milk"))
        assertEquals(listOf("Weekly"), listNames())
        verify { dataSyncManager.requestImmediateSync() }

        setOnline(true)
        sync()
        sync()

        assertEquals(listOf("Weekly"), serverNames())
        assertEquals(listOf(api.lists.keys.single() to "Milk"),
            itemApi.items.values.map { it.groceryListId to it.groceryItemName })
        assertEquals(listOf(id), lists().map { it.id })
        assertEquals(listOf("Milk"), itemNames(id))
        assertFalse(repository.hasUnsentLists() || items.hasUnsentItems())
    }

    @Test
    fun `list created online is sent at once and can get items`() = runBlocking {
        val id = create("Weekly")
        items.createGroceryListItem(GroceryListItem(listId = id, name = "Milk"))
        repository.updateListName(id, "Weekly shop")

        assertEquals(listOf("Weekly shop"), serverNames())
        assertEquals(1, itemApi.items.size)
        assertFalse(repository.hasUnsentLists() || items.hasUnsentItems())
    }

    @Test
    fun `list renamed offline keeps the new name and sends it later`() = runBlocking {
        val id = api.add("Weekly", UID)
        repository.fetchUserLists()
        setOnline(false)
        repository.updateListName(id, "Party")
        assertEquals(listOf("Party"), listNames())

        setOnline(true)
        sync()

        assertEquals(listOf("Party"), listNames())
        assertEquals(listOf("Party"), serverNames())
    }

    @Test
    fun `list deleted offline stays hidden and is deleted on the server later`() = runBlocking {
        val id = api.add("Weekly", UID)
        repository.fetchUserLists()
        setOnline(false)
        repository.deleteGroceryList(id)
        assertTrue(listNames().isEmpty())

        setOnline(true)
        sync()

        assertTrue(listNames().isEmpty())
        assertTrue(serverNames().isEmpty())
        assertFalse(repository.hasUnsentLists())
    }

    @Test
    fun `list created, renamed and deleted offline follows the last change`() = runBlocking {
        setOnline(false)
        repository.updateListName(create("Weekly"), "Weekly shop")
        repository.deleteGroceryList(create("Party"))

        setOnline(true)
        sync()

        assertEquals(listOf("Weekly shop"), serverNames())
        assertEquals(listOf("Weekly shop"), listNames())
    }

    @Test
    fun `list deleted offline can be created again under the same name`() = runBlocking {
        val oldId = api.add("Weekly", UID)
        repository.fetchUserLists()
        setOnline(false)
        repository.deleteGroceryList(oldId)
        create("Weekly")

        setOnline(true)
        sync()

        assertEquals(listOf("Weekly"), serverNames())
        assertFalse(oldId in api.lists)
        assertEquals(listOf("Weekly"), listNames())
    }

    @Test
    fun `list is not created twice when only the answer was lost`() = runBlocking {
        api.loseCreateAnswer = true
        val id = create("Weekly")
        api.loseCreateAnswer = false

        sync()

        assertEquals(listOf("Weekly"), serverNames())
        assertEquals(listOf(id), lists().map { it.id })
    }

    @Test
    fun `list renamed offline but deleted elsewhere is removed`() = runBlocking {
        val id = api.add("Weekly", UID)
        repository.fetchUserLists()
        setOnline(false)
        repository.updateListName(id, "Party")
        api.lists.clear()

        setOnline(true)
        sync()

        assertTrue(listNames().isEmpty())
        assertTrue(serverNames().isEmpty())
    }

    @Test
    fun `list comes back when the server refuses to delete it`() = runBlocking {
        val id = api.add("Weekly", UID)
        repository.fetchUserLists()
        api.errorCode = 403

        try {
            repository.deleteGroceryList(id)
            fail("Expected the refusal to be reported")
        } catch (e: IllegalStateException) {
            assertEquals(listOf("Weekly"), listNames())
        }
    }

    @Test
    fun `offline changes that the server refuses give way to its version`() = runBlocking {
        val renamed = api.add("Weekly", UID)
        val deleted = api.add("Party", UID)
        repository.fetchUserLists()
        setOnline(false)
        repository.updateListName(renamed, "Mine")
        repository.deleteGroceryList(deleted)

        setOnline(true)
        api.errorCode = 403
        sync()

        assertEquals(setOf("Weekly", "Party"), listNames().toSet())
        assertFalse(repository.hasUnsentLists())
    }

    @Test
    fun `offline changes survive a server fault and an expired sign-in`() = runBlocking {
        val id = api.add("Weekly", UID)
        repository.fetchUserLists()
        setOnline(false)
        repository.updateListName(id, "Party")
        setOnline(true)

        for (code in listOf(500, 401)) {
            api.errorCode = code
            sync()
            assertEquals(listOf("Party"), listNames())
        }
        api.errorCode = null
        sync()

        assertEquals(listOf("Party"), serverNames())
    }

    @Test
    fun `requests of a sync match what the server sends and expects`() = runBlocking {
        val server = MockWebServer()
        server.start()
        val http = repositoryWith(
            Retrofit.Builder().baseUrl(server.url("/")).addConverterFactory(GsonConverterFactory.create())
                .build().create(GroceryListApiService::class.java)
        )
        db.groceryListDao().insert(GroceryList(id = "new", ownerId = UID, name = "Weekly"))
        db.groceryListDao().insert(
            GroceryList(id = "old", remoteId = "7", ownerId = UID, name = "Party", deletedAt = 1L)
        )
        val created = """{"id":8,"name":"Weekly","description":"","ownerId":"$UID","status":"ACTIVE","memberIds":[]}"""
        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(MockResponse().setBody("[]"))
        server.enqueue(MockResponse().setResponseCode(201).setBody(created))
        server.enqueue(MockResponse().setBody("[$created]"))

        http.fetchUserLists()

        val requests = List(4) { server.takeRequest().requestLine.removeSuffix(" HTTP/1.1") }
        assertEquals(
            listOf(
                "DELETE /api/grocery-lists/7",
                "GET /api/grocery-lists",
                "POST /api/grocery-lists",
                "GET /api/grocery-lists"
            ),
            requests
        )
        assertEquals(listOf("new" to "8"), lists().map { it.id to it.remoteId })
        server.shutdown()
    }

    @Test
    fun `guest lists and items move to the account, even if the server is not reachable`() = runBlocking {
        guestModeManager.setGuestMode(true)
        val id = repository.createGroceryList(GroceryList(name = "Weekly"))
        items.createGroceryListItem(GroceryListItem(listId = id, name = "Milk"))
        repository.updateListName(id, "Weekly shop")
        assertEquals(0, api.requestCount + itemApi.requestCount)

        setOnline(false)
        repository.migrateGuestDataToAuthenticatedUser(UID)
        guestModeManager.clearGuestMode()
        assertEquals(listOf("Weekly shop"), listNames())

        setOnline(true)
        sync()

        assertEquals(listOf("Weekly shop"), serverNames())
        assertEquals(listOf("Milk"), itemApi.items.values.map { it.groceryItemName })
        assertEquals(listOf("Milk"), itemNames(id))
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
