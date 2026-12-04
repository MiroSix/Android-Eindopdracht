package be.vives.optijd.data.remote

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RateLimitInterceptorTest {

    private val server = MockWebServer()

    @Before
    fun setUp() = server.start()

    @After
    fun tearDown() = server.close()

    @Test
    fun threeQuickRequestsAfterAnother_eachWaitForTheInterval() {
        val client = OkHttpClient.Builder().addInterceptor(RateLimitInterceptor(minIntervalMillis = 200)).build()
        repeat(4) { server.enqueue(MockResponse.Builder().body("{}").build()) }
        fun call() = client.newCall(Request.Builder().url(server.url("/")).build()).execute().close()
        call() // warm-up: the first connection is slow by itself and would hide a missing pause

        val start = System.nanoTime()
        repeat(3) { call() }
        val elapsedMillis = (System.nanoTime() - start) / 1_000_000

        assertTrue("took only $elapsedMillis ms", elapsedMillis >= 400)
    }
}
