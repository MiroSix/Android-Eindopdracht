package be.vives.optijd.data.auth

import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * [AuthRepository] backed by Firebase Authentication. Firebase stores the session on the device,
 * so a returning user stays signed in, also offline.
 */
class FirebaseAuthRepository(private val auth: FirebaseAuth) : AuthRepository {

    // The listener is called once right after it is added (with the current user) and then on
    // every sign-in and sign-out, so collectors always start with the current state.
    override val currentUserId: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override val currentEmail: String?
        get() = auth.currentUser?.email

    // await() suspends until the Firebase Task finishes and rethrows its exception on failure.
    override suspend fun signIn(email: String, password: String) {
        auth.signInWithEmailAndPassword(email, password).await()
    }

    override suspend fun register(email: String, password: String) {
        auth.createUserWithEmailAndPassword(email, password).await()
    }

    override suspend fun sendPasswordReset(email: String) {
        auth.sendPasswordResetEmail(email).await()
    }

    override fun signOut() {
        auth.signOut()
    }
}
