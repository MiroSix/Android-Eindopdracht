package be.vives.optijd.data.auth

import kotlinx.coroutines.flow.Flow

/**
 * Email/password account of the user. The uid it exposes scopes all local data (spec 05):
 * ViewModels pass it to the Route and Trip Observation repositories.
 *
 * The suspend functions throw the Firebase exceptions unchanged; the LoginViewModel turns them
 * into Dutch messages.
 */
interface AuthRepository {
    /** The uid of the signed-in user, or null when nobody is signed in. Emits on every change. */
    val currentUserId: Flow<String?>

    /** Email of the signed-in user, or null. */
    val currentEmail: String?

    suspend fun signIn(email: String, password: String)

    /** Creates the account; Firebase signs the new user in right away. */
    suspend fun register(email: String, password: String)

    suspend fun sendPasswordReset(email: String)

    fun signOut()
}
