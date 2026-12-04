package be.vives.optijd.fake

import be.vives.optijd.data.auth.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory [AuthRepository]. Calls succeed and sign the user in, unless [error] is set,
 * in which case every suspend call throws it. The last arguments are recorded for assertions.
 */
class FakeAuthRepository(userId: String? = null) : AuthRepository {
    override val currentUserId = MutableStateFlow(userId)
    override var currentEmail: String? = null

    var error: Exception? = null
    var lastSignIn: Pair<String, String>? = null
    var lastRegister: Pair<String, String>? = null
    var lastPasswordResetEmail: String? = null

    override suspend fun signIn(email: String, password: String) {
        error?.let { throw it }
        lastSignIn = email to password
        signInAs(email)
    }

    override suspend fun register(email: String, password: String) {
        error?.let { throw it }
        lastRegister = email to password
        signInAs(email)
    }

    override suspend fun sendPasswordReset(email: String) {
        error?.let { throw it }
        lastPasswordResetEmail = email
    }

    override fun signOut() {
        currentUserId.value = null
        currentEmail = null
    }

    private fun signInAs(email: String) {
        currentUserId.value = "uid-$email"
        currentEmail = email
    }
}
