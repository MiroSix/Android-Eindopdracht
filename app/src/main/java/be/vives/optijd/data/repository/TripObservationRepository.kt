package be.vives.optijd.data.repository

import be.vives.optijd.domain.model.TripObservation
import kotlinx.coroutines.flow.Flow

/**
 * CRUD for Trip Observations. They belong to a user through their Route, so every method
 * takes the Firebase uid and only touches that user's data.
 */
interface TripObservationRepository {
    /** The Log of [userId], newest first; [routeId] null = all Routes. */
    fun observeForUser(userId: String, routeId: Long?): Flow<List<TripObservation>>
    fun observeForRoute(userId: String, routeId: Long): Flow<List<TripObservation>>

    /** One-shot read for calculations. */
    suspend fun getForRoute(userId: String, routeId: Long): List<TripObservation>
    suspend fun getById(userId: String, id: Long): TripObservation?

    /**
     * Editor: inserts a new observation (id 0) or updates an existing one. Returns false when the
     * Route already has an observation of the same Train and scheduled departure.
     */
    suspend fun save(observation: TripObservation): Boolean

    /** Worker: adds observations, skipping those that already exist (manual edits are kept). */
    suspend fun insertAll(observations: List<TripObservation>)

    suspend fun delete(userId: String, id: Long)
}
