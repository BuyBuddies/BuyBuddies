package com.pwojtowicz.buybuddies.auth

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class TokenInterceptorTest {
    private val server = MockWebServer()
    private val authClient = mockk<AuthorizationClient>()
    private val client = OkHttpClient.Builder().addInterceptor(TokenInterceptor(authClient)).build()

    @After
    fun tearDown() = server.shutdown()

    private fun call(): Int =
        client.newCall(Request.Builder().url(server.url("/")).build()).execute().use { it.code }

    @Test
    fun `sends the token of the signed-in user`() {
        coEvery { authClient.getIdToken(any()) } returns "abc"
        server.enqueue(MockResponse())

        assertEquals(200, call())
        assertEquals("Bearer abc", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `refreshes the token once after a 401`() {
        coEvery { authClient.getIdToken(false) } returns "old"
        coEvery { authClient.getIdToken(true) } returns "new"
        server.enqueue(MockResponse().setResponseCode(401))
        server.enqueue(MockResponse())

        assertEquals(200, call())
        assertEquals("Bearer old", server.takeRequest().getHeader("Authorization"))
        assertEquals("Bearer new", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun `does not retry a 401 without a user`() {
        coEvery { authClient.getIdToken(any()) } returns null
        server.enqueue(MockResponse().setResponseCode(401))

        assertEquals(401, call())
        assertNull(server.takeRequest().getHeader("Authorization"))
        coVerify(exactly = 0) { authClient.getIdToken(true) }
    }
}
