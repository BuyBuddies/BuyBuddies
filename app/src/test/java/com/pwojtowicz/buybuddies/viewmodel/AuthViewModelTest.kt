package com.pwojtowicz.buybuddies.viewmodel

import com.pwojtowicz.buybuddies.auth.GuestModeManager
import com.pwojtowicz.buybuddies.data.repository.GroceryListItemRepository
import com.pwojtowicz.buybuddies.data.repository.GroceryListRepository
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class AuthViewModelTest {
    private val lists = mockk<GroceryListRepository>(relaxed = true)
    private val items = mockk<GroceryListItemRepository>(relaxed = true)
    private var hasUnsent = true

    @Before
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        coEvery { lists.hasUnsentLists() } returns false
        coEvery { items.hasUnsentItems() } answers { hasUnsent }
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(): AuthViewModel {
        val guestModeManager = mockk<GuestModeManager>(relaxed = true) { every { isGuestMode() } returns false }
        return AuthViewModel(
            authClient = mockk(relaxed = true),
            preferencesManager = mockk(relaxed = true),
            installManager = mockk(relaxed = true),
            guestModeManager = guestModeManager,
            userRepository = mockk(relaxed = true),
            groceryListRepository = lists,
            groceryListItemRepository = items,
            messageHandler = mockk(relaxed = true),
            authApiService = mockk(relaxed = true),
            dataSyncManager = mockk(relaxed = true),
            localDataCleaner = mockk(relaxed = true)
        )
    }

    @Test
    fun `unsent changes are sent before sign-out`() = runTest {
        coEvery { items.syncAllItems() } answers { hasUnsent = false }

        assertTrue(viewModel().sendUnsentChanges())
    }

    @Test
    fun `sign-out is held back when changes can't be sent`() = runTest {
        coEvery { lists.fetchUserLists() } throws IOException("offline")

        assertFalse(viewModel().sendUnsentChanges())
    }

    @Test
    fun `sign-out doesn't wait for a server that never answers`() = runTest {
        coEvery { lists.fetchUserLists() } coAnswers { delay(60_000) }

        assertFalse(viewModel().sendUnsentChanges())
        assertTrue(testScheduler.currentTime < 60_000)
    }
}
