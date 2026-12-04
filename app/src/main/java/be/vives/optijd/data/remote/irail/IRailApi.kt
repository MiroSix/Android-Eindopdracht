package be.vives.optijd.data.remote.irail

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit interface for iRail (https://docs.irail.be). Uses the `v1/` paths directly: the old
 * `stations/` and `connections/` paths answer with a redirect, which would cost a second request
 * against iRail's limit of 3 requests per second.
 */
interface IRailApi {

    @GET("v1/stations")
    suspend fun stations(
        @Query("format") format: String = "json",
        @Query("lang") lang: String = "nl",
    ): StationsDto

    @GET("v1/connections")
    suspend fun connections(
        @Query("from") fromId: String,
        @Query("to") toId: String,
        /** ddMMyy */
        @Query("date") date: String,
        /** HHmm */
        @Query("time") time: String,
        @Query("timesel") timesel: String = "departure",
        @Query("results") results: Int = 6,
        @Query("format") format: String = "json",
        @Query("lang") lang: String = "nl",
    ): ConnectionsDto
}
