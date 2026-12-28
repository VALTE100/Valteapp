package com.example.data.auth

import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import com.example.R
import com.example.data.repository.ValteRepository
import com.example.domain.DemoUser
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

const val DEMO_MODE: Boolean = true

sealed class AuthFailure(override val message: String) : Exception(message) {
    data class InvalidCredentials(val reason: String) : AuthFailure(reason)
    data object Cancelled : AuthFailure("Google sign-in was cancelled. Try again.")
    data object NoNetwork : AuthFailure("No network connection. Check your internet and try again.")
}

data class AuthSession(
    val user: DemoUser,
    val idTokenInMemory: String? = null
)

interface AuthService {
    suspend fun signInWithEmail(username: String, password: String): Result<AuthSession>
    suspend fun signInWithGoogle(): Result<AuthSession>
    fun signOut()
}

class DefaultAuthService(
    private val repository: ValteRepository,
    private val context: Context? = null
) : AuthService {

    private val credentialManager by lazy { context?.let { CredentialManager.create(it.applicationContext) } }
    private val firebaseAuth by lazy { FirebaseAuth.getInstance() }

    override suspend fun signInWithEmail(username: String, password: String): Result<AuthSession> {
        return repository.loginDemo(username, password)
            .map { user -> AuthSession(user = user, idTokenInMemory = null) }
            .recoverCatching { err ->
                throw AuthFailure.InvalidCredentials(
                    err.message ?: "Unable to sign in. Check your credentials."
                )
            }
    }

    override suspend fun signInWithGoogle(): Result<AuthSession> = try {
        val appContext = context ?: return Result.failure(IllegalStateException("Google sign-in is not configured for this app."))
        val manager = credentialManager ?: return Result.failure(IllegalStateException("Google sign-in is not configured for this app."))
        val googleOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(appContext.getString(R.string.default_web_client_id))
            .setAutoSelectEnabled(false)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleOption)
            .build()

        val response = manager.getCredential(
            context = appContext,
            request = request
        )
        val credential = response.credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw AuthFailure.Cancelled
        }

        val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(googleToken.idToken, null)
        val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
        val firebaseUser = authResult.user
            ?: throw IllegalStateException("Google sign-in did not return a Firebase user.")
        val email = firebaseUser.email
            ?: throw IllegalStateException("Your Google account did not provide an email address.")

        val localUser = repository.loginGoogleUser(
            email = email,
            fullName = firebaseUser.displayName?.takeIf { it.isNotBlank() } ?: email.substringBefore("@")
        ).getOrThrow()

        Result.success(AuthSession(user = localUser))
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: GetCredentialException) {
        if (error.javaClass.simpleName.contains("Cancellation", ignoreCase = true)) {
            Result.failure(AuthFailure.Cancelled)
        } else {
            Result.failure(
                IllegalStateException(
                    "Google account sign-in could not start. Check the Firebase Google provider and Android SHA-1 setup, then try again.",
                    error
                )
            )
        }
    } catch (error: Exception) {
        val message = error.message.orEmpty()
        if (message.contains("network", ignoreCase = true)) {
            Result.failure(AuthFailure.NoNetwork)
        } else {
            Result.failure(
                IllegalStateException(
                    message.ifBlank { "Google sign-in failed. Please try again." },
                    error
                )
            )
        }
    }

    override fun signOut() {
        firebaseAuth.signOut()
        repository.setActiveUsername(null)
    }
}
