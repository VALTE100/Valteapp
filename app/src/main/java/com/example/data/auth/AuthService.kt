package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.domain.DEFAULT_BRANCH_NAME
import com.example.domain.ValteUser
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val AUTH_LOG_TAG = "ValteAuth"

private val EMAIL_REGEX = Regex(
    "^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$"
)

fun isValidEmailAddress(raw: String): Boolean =
    EMAIL_REGEX.matches(raw.trim())

sealed class AuthFailure(override val message: String) : Exception(message) {
    data class NotConfigured(
        val reason: String = "Firebase is not configured in this build yet. Add google-services.json and rebuild."
    ) : AuthFailure(reason)

    data class InvalidCredentials(val reason: String) : AuthFailure(reason)
    data class EmailAlreadyInUse(
        val reason: String = "An account with this email already exists. Try signing in instead."
    ) : AuthFailure(reason)

    data class WeakPassword(
        val reason: String = "Choose a stronger password with at least 6 characters."
    ) : AuthFailure(reason)

    data class ProviderDisabled(
        val reason: String = "This sign-in method is not enabled in Firebase Authentication yet."
    ) : AuthFailure(reason)

    data object Cancelled : AuthFailure("Google sign-in was cancelled. Select a Google account to continue.")
    data object NoGoogleAccount : AuthFailure("No Google account found on this device. Add a Google account in device Settings.")
    data object NoNetwork : AuthFailure("No internet connection. Check your network and try again.")
    data class Generic(val reason: String) : AuthFailure(reason)
}

/**
 * Holds authenticated Firebase user profile and optional ID token strictly in memory.
 * Tokens are never persisted to SharedPreferences, Room, or plain-text local storage.
 */
data class AuthSession(
    val user: ValteUser,
    val idTokenInMemory: String? = null
)

interface AuthService {
    fun currentUser(): ValteUser?
    suspend fun signInWithEmail(email: String, password: String): Result<AuthSession>
    suspend fun registerWithEmail(
        fullName: String,
        email: String,
        password: String
    ): Result<AuthSession>

    suspend fun signInWithGoogle(activityContext: Context): Result<AuthSession>
    suspend fun sendPasswordResetEmail(email: String): Result<Unit>
    suspend fun signOut()
}

/**
 * Production Firebase Authentication implementation supporting:
 * - Real Email/Password sign-in, account creation, email verification & password reset
 * - Real Google Sign-In via Jetpack Credential Manager (GetSignInWithGoogleOption)
 *
 * No demo accounts, mock fallbacks, or hardcoded credentials are ever permitted.
 */
class FirebaseAuthService(
    context: Context
) : AuthService {

    private val appContext = context.applicationContext

    private fun getFirebaseAuth(): FirebaseAuth? {
        return try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                null
            } else {
                Firebase.auth
            }
        } catch (e: Exception) {
            Log.w(AUTH_LOG_TAG, "Firebase initialization unavailable: ${e.message}")
            null
        }
    }

    private fun resolveDefaultWebClientId(): String? {
        return runCatching {
            appContext.getString(R.string.default_web_client_id)
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    override fun currentUser(): ValteUser? {
        val fbUser = getFirebaseAuth()?.currentUser ?: return null
        val email = fbUser.email.orEmpty()
        if (email.isBlank()) return null
        return fbUser.toValteUser()
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AuthSession> {
        val cleanEmail = email.trim()
        if (!isValidEmailAddress(cleanEmail)) {
            return Result.failure(AuthFailure.InvalidCredentials("Enter a valid email address."))
        }
        if (password.isEmpty()) {
            return Result.failure(AuthFailure.InvalidCredentials("Enter your password."))
        }
        val auth = getFirebaseAuth() ?: return Result.failure(AuthFailure.NotConfigured())

        return try {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).awaitResult()
            val fbUser = result.user
                ?: return Result.failure(AuthFailure.Generic("Unable to retrieve signed-in account."))
            val idToken = runCatching { fbUser.getIdToken(false).awaitResult().token }.getOrNull()
            Result.success(AuthSession(user = fbUser.toValteUser(), idTokenInMemory = idToken))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapFirebaseException(e, isGoogle = false))
        }
    }

    override suspend fun registerWithEmail(
        fullName: String,
        email: String,
        password: String
    ): Result<AuthSession> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        if (cleanName.length < 2) {
            return Result.failure(AuthFailure.InvalidCredentials("Enter your full name."))
        }
        if (!isValidEmailAddress(cleanEmail)) {
            return Result.failure(AuthFailure.InvalidCredentials("Enter a valid email address."))
        }
        if (password.length < 6) {
            return Result.failure(AuthFailure.WeakPassword())
        }
        val auth = getFirebaseAuth() ?: return Result.failure(AuthFailure.NotConfigured())

        return try {
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).awaitResult()
            val fbUser = result.user
                ?: return Result.failure(AuthFailure.Generic("Unable to create account. Try again."))

            runCatching {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                fbUser.updateProfile(profileUpdate).awaitResult()
            }
            runCatching {
                fbUser.sendEmailVerification().awaitResult()
            }

            val idToken = runCatching { fbUser.getIdToken(false).awaitResult().token }.getOrNull()
            val user = fbUser.toValteUser().copy(fullName = cleanName)
            Result.success(AuthSession(user = user, idTokenInMemory = idToken))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapFirebaseException(e, isGoogle = false))
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AuthSession> {
        val auth = getFirebaseAuth() ?: return Result.failure(AuthFailure.NotConfigured())
        val serverClientId = resolveDefaultWebClientId()
            ?: return Result.failure(
                AuthFailure.NotConfigured(
                    "Google Sign-In is missing its Web Client ID. Check your Firebase google-services.json configuration."
                )
            )
        val activity = activityContext.findActivity()
            ?: return Result.failure(
                AuthFailure.Generic("Could not open Google account picker. Try again.")
            )

        return try {
            val activityCredentialManager = CredentialManager.create(activity)
            val googleOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleOption)
                .build()

            val response = activityCredentialManager.getCredential(
                context = activity,
                request = request
            )
            val credential = response.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCredential = GoogleAuthProvider.getCredential(
                    googleIdTokenCredential.idToken,
                    null
                )
                val authResult = auth.signInWithCredential(firebaseCredential).awaitResult()
                val fbUser = authResult.user
                    ?: return Result.failure(AuthFailure.Generic("Google sign-in did not return an account."))
                Result.success(
                    AuthSession(
                        user = fbUser.toValteUser().copy(provider = "google"),
                        idTokenInMemory = googleIdTokenCredential.idToken
                    )
                )
            } else {
                Result.failure(
                    AuthFailure.Generic("Unsupported Google credential returned. Please try again.")
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: GetCredentialCancellationException) {
            val detail = "${e.errorMessage ?: ""} ${e.message ?: ""}".lowercase()
            Log.w(AUTH_LOG_TAG, "Google sign-in cancelled/rejected: type=${e.type} msg=${e.errorMessage ?: e.message}", e)
            val isConfigError = detail.contains("28444") ||
                detail.contains("developer console") ||
                detail.contains("not set up") ||
                detail.contains("reauth") ||
                detail.contains("sha") ||
                detail.contains("mismatch") ||
                detail.contains("cannot find") ||
                detail.contains("10:")
            if (isConfigError) {
                Result.failure(
                    AuthFailure.NotConfigured(
                        "Google Sign-In needs this app's SHA-1 registered in Firebase Console for com.aistudio.valte.kpxmrz. Download the updated google-services.json after adding it."
                    )
                )
            } else {
                Result.failure(AuthFailure.Cancelled)
            }
        } catch (e: NoCredentialException) {
            Log.w(AUTH_LOG_TAG, "No Google credential available", e)
            Result.failure(AuthFailure.NoGoogleAccount)
        } catch (e: GoogleIdTokenParsingException) {
            Log.w(AUTH_LOG_TAG, "Invalid Google ID token", e)
            Result.failure(AuthFailure.Generic("Invalid Google sign-in token. Please try again."))
        } catch (e: GetCredentialException) {
            val detail = "${e.errorMessage ?: ""} ${e.message ?: ""}".trim()
            Log.w(AUTH_LOG_TAG, "Credential Manager error: ${e.type} - $detail", e)
            val lower = detail.lowercase()
            val message = when {
                lower.contains("28444") || lower.contains("developer console") || lower.contains("sha") || lower.contains("not set up") ->
                    "Google Sign-In needs this app's SHA-1 registered in Firebase Console for com.aistudio.valte.kpxmrz."
                lower.contains("network") || lower.contains("offline") ->
                    AuthFailure.NoNetwork.message
                detail.isNotBlank() ->
                    "Google Sign-In failed: $detail"
                else ->
                    "Google Sign-In could not start. Check the Firebase Google provider and Android SHA-1."
            }
            Result.failure(AuthFailure.NotConfigured(message))
        } catch (e: Exception) {
            Result.failure(mapFirebaseException(e, isGoogle = true))
        }
    }

    override suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (!isValidEmailAddress(cleanEmail)) {
            return Result.failure(AuthFailure.InvalidCredentials("Enter a valid email address."))
        }
        val auth = getFirebaseAuth() ?: return Result.failure(AuthFailure.NotConfigured())

        return try {
            auth.sendPasswordResetEmail(cleanEmail).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(mapFirebaseException(e, isGoogle = false))
        }
    }

    override suspend fun signOut() {
        withContext(NonCancellable) {
            runCatching {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            }
            runCatching {
                getFirebaseAuth()?.signOut()
            }
        }
    }

    private fun mapFirebaseException(e: Exception, isGoogle: Boolean): AuthFailure {
        return when (e) {
            is FirebaseNetworkException -> AuthFailure.NoNetwork
            is FirebaseAuthWeakPasswordException -> AuthFailure.WeakPassword()
            is FirebaseAuthUserCollisionException -> AuthFailure.EmailAlreadyInUse()
            is FirebaseAuthInvalidUserException -> AuthFailure.InvalidCredentials(
                "No account found for this email address."
            )
            is FirebaseAuthInvalidCredentialsException -> AuthFailure.InvalidCredentials(
                "Incorrect email or password."
            )
            is FirebaseAuthException -> when (e.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" -> AuthFailure.ProviderDisabled(
                    if (isGoogle) {
                        "Google Sign-In is disabled in Firebase Console. Enable it under Authentication → Sign-in method."
                    } else {
                        "Email/Password sign-in is disabled in Firebase Console. Enable it under Authentication → Sign-in method."
                    }
                )
                "ERROR_INVALID_EMAIL" -> AuthFailure.InvalidCredentials("Enter a valid email address.")
                "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" -> AuthFailure.InvalidCredentials(
                    "Incorrect email or password."
                )
                "ERROR_USER_DISABLED" -> AuthFailure.InvalidCredentials(
                    "This account has been disabled. Contact your administrator."
                )
                "ERROR_TOO_MANY_REQUESTS" -> AuthFailure.Generic(
                    "Too many attempts. Please wait a moment and try again."
                )
                else -> AuthFailure.Generic(
                    e.localizedMessage ?: "Authentication failed. Please try again."
                )
            }
            else -> AuthFailure.Generic(
                e.localizedMessage ?: "Authentication failed. Please try again."
            )
        }
    }

    private fun FirebaseUser.toValteUser(): ValteUser {
        val emailValue = email.orEmpty()
        val display = displayName?.takeIf { it.isNotBlank() }
            ?: emailValue.substringBefore('@').replaceFirstChar { it.uppercase() }
        val providerId = providerData
            .map { it.providerId }
            .firstOrNull { it != "firebase" }
            ?: "email"
        return ValteUser(
            uid = uid,
            email = emailValue,
            fullName = display,
            branchName = DEFAULT_BRANCH_NAME,
            isEmailVerified = isEmailVerified,
            provider = if (providerId.contains("google")) "google" else "email"
        )
    }
}

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

private suspend fun <T> Task<T>.awaitResult(): T =
    suspendCancellableCoroutine { continuation ->
        addOnCompleteListener { task ->
            val exception = task.exception
            if (exception != null) {
                continuation.resumeWithException(exception)
            } else if (task.isCanceled) {
                continuation.cancel()
            } else {
                continuation.resume(task.result)
            }
        }
    }
