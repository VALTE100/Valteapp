package com.example.data.auth

import com.example.data.repository.LocalValteRepository
import com.example.data.repository.ValteRepository
import com.example.domain.DemoUser
import kotlinx.coroutines.delay

/**
 * Toggle to hide all demo indicators ("Demo mode" pill & "Use demo account" button)
 * when preparing a production build.
 */
const val DEMO_MODE: Boolean = false

sealed class AuthFailure(override val message: String) : Exception(message) {
    data class InvalidCredentials(val reason: String) : AuthFailure(reason)
    data object Cancelled : AuthFailure("Google sign-in was cancelled. Try again.")
    data object NoNetwork : AuthFailure("No network connection. Check your internet and try again.")
}

/**
 * Holds authenticated user profile and optional OAuth token strictly in memory.
 * Tokens are never persisted to SharedPreferences, Room, or plain-text local storage.
 */
data class AuthSession(
    val user: DemoUser,
    val idTokenInMemory: String? = null,
    val firebaseUid: String? = null
)

/**
 * Authentication boundary structured so Firebase Authentication (GoogleAuthProvider)
 * or Jetpack Credential Manager / Google Identity Services can replace the default mock
 * by swapping this implementation in a single place with a client ID injected via BuildConfig.
 */
interface AuthService {
    suspend fun signInWithEmail(username: String, password: String): Result<AuthSession>
    suspend fun signInWithGoogle(): Result<AuthSession>
    suspend fun registerWithEmail(fullName: String, email: String, password: String): Result<AuthSession> =
        Result.failure(UnsupportedOperationException("Firebase registration is not configured."))
    suspend fun currentSession(): AuthSession? = null
    fun signOut() {}
}

class DefaultAuthService(
    private val repository: ValteRepository
) : AuthService {

    override suspend fun signInWithEmail(username: String, password: String): Result<AuthSession> {
        return repository.loginDemo(username, password)
            .map { user -> AuthSession(user = user, idTokenInMemory = null) }
            .recoverCatching { err ->
                throw AuthFailure.InvalidCredentials(
                    err.message ?: "Unable to sign in. Check your credentials."
                )
            }
    }

    /**
     * Prototype mock for Google Sign-In: waits 1.2s and signs in the demo branch user.
     *
     * To swap with real Google Identity Services / Firebase Auth later:
     * 1. Configure your OAuth Web Client ID via the Secrets / environment config (never hardcoded).
     * 2. Request a Google ID token via Credential Manager or Firebase GoogleAuthProvider.
     * 3. Return AuthSession(user = mappedProfile, idTokenInMemory = idToken) without persisting the token.
     */
    override suspend fun registerWithEmail(fullName: String, email: String, password: String): Result<AuthSession> =
        repository.registerDemo(fullName, email, password).map { AuthSession(user = it) }

    override suspend fun signInWithGoogle(): Result<AuthSession> {
        delay(1200L)
        return repository.loginDemo(
            LocalValteRepository.DEMO_USERNAME,
            LocalValteRepository.DEMO_PASSWORD
        ).map { user ->
            AuthSession(
                user = user,
                idTokenInMemory = null
            )
        }.recoverCatching { err ->
            val msg = err.message.orEmpty()
            if (msg.contains("network", ignoreCase = true)) {
                throw AuthFailure.NoNetwork
            } else {
                throw AuthFailure.Cancelled
            }
        }
    }
}
