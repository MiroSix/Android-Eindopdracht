package be.vives.optijd.data.remote

import com.squareup.moshi.Moshi
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/** Builds a Retrofit API like AppContainer does, but pointed at a local [MockWebServer]. */
inline fun <reified T> MockWebServer.createApi(): T = Retrofit.Builder()
    .baseUrl(url("/"))
    .client(OkHttpClient.Builder().addInterceptor(UserAgentInterceptor()).build())
    .addConverterFactory(MoshiConverterFactory.create(Moshi.Builder().build()))
    .build()
    .create(T::class.java)

/** Queues a 200 response with the JSON fixture at `src/test/resources/[path]`. */
fun MockWebServer.enqueueFixture(path: String) {
    val json = requireNotNull(object {}.javaClass.classLoader!!.getResource(path)) { "Missing fixture $path" }.readText()
    enqueue(MockResponse.Builder().body(json).build())
}
