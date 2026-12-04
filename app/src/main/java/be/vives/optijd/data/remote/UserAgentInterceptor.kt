package be.vives.optijd.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Adds the generic `User-Agent: OpTijd/1.0 (Android)` header to every request, as iRail asks
 * clients to identify themselves. It never contains personal data.
 */
class UserAgentInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())

    companion object {
        const val USER_AGENT = "OpTijd/1.0 (Android)"
    }
}
