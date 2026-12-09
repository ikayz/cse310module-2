package dev.ikayz.budgetnest.data.remote

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Lightweight authenticated user representation decoupled from Firebase SDK types
 * so ViewModels and tests remain pure Kotlin.
 */
data class AuthUser(
    val uid: String,
    val email: String
)

/**
 * Contract for user authentication operations.
 */
interface AuthRepository {
    val currentUser: Flow<AuthUser?>

    /**
     * Signs in an existing user with [email] and [password].
     */
    suspend fun signIn(email: String, password: String): Result<AuthUser>

    /**
     * Registers a new user account with [email] and [password].
     */
    suspend fun signUp(email: String, password: String): Result<AuthUser>

    /**
     * Signs out the currently authenticated user.
     */
    fun signOut()
}

/**
 * Firebase Authentication implementation backed by Email/Password sign-in.
 */
class FirebaseAuthRepository(
    private val firebaseAuth: FirebaseAuth = Firebase.auth
) : AuthRepository {

    override val currentUser: Flow<AuthUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val user = auth.currentUser
            trySend(user?.let { AuthUser(uid = it.uid, email = it.email.orEmpty()) })
        }
        firebaseAuth.addAuthStateListener(listener)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
    }

    /**
     * Signs in an existing Firebase user with [email] and [password].
     */
    override suspend fun signIn(email: String, password: String): Result<AuthUser> {
        return runCatching {
            val result = firebaseAuth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = checkNotNull(result.user) { "Authentication succeeded without a user." }
            AuthUser(uid = user.uid, email = user.email.orEmpty())
        }
    }

    /**
     * Creates a new Firebase user account with [email] and [password].
     */
    override suspend fun signUp(email: String, password: String): Result<AuthUser> {
        return runCatching {
            val result = firebaseAuth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = checkNotNull(result.user) { "Account creation succeeded without a user." }
            AuthUser(uid = user.uid, email = user.email.orEmpty())
        }
    }

    /**
     * Signs out the active Firebase user session.
     */
    override fun signOut() {
        firebaseAuth.signOut()
    }
}
