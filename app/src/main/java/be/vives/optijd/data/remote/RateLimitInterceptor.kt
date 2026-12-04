package be.vives.optijd.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Keeps at least [minIntervalMillis] between two requests, to respect iRail's limit of
 * 3 requests per second. A request that comes too soon waits. This runs on OkHttp's own
 * background threads, so the short sleep never blocks the UI.
 */
class RateLimitInterceptor(private val minIntervalMillis: Long) : Interceptor {

    private var lastRequestMillis = 0L

    override fun intercept(chain: Interceptor.Chain): Response {
        // synchronized: parallel calls queue up here one by one.
        synchronized(this) {
            val wait = lastRequestMillis + minIntervalMillis - nowMillis()
            if (wait > 0) Thread.sleep(wait)
            lastRequestMillis = nowMillis()
        }
        return chain.proceed(chain.request())
    }

    // nanoTime instead of currentTimeMillis: not affected when the user changes the clock.
    private fun nowMillis() = System.nanoTime() / 1_000_000
}
