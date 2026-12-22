package com.pwojtowicz.buybuddies.auth

import com.google.android.gms.auth.api.identity.SignInClient
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class AuthorizationClientTest {
    @Test
    fun `sign-out ends the Firebase session even if Google sign-out fails`() = runTest {
        val oneTap = mockk<SignInClient>()
        val auth = mockk<FirebaseAuth>(relaxed = true)
        every { oneTap.signOut() } returns Tasks.forException(RuntimeException("Play services unavailable"))

        AuthorizationClient(mockk(), oneTap, auth).signOut()

        verify { auth.signOut() }
    }
}
