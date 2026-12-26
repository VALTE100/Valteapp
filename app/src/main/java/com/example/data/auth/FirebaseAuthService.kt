package com.example.data.auth

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.firebase.FirebaseEnvironment
import com.example.domain.DEFAULT_BRANCH_NAME
import com.example.domain.DemoUser
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.tasks.await

/**
 * Firebase email/password and Google authentication for the staging app.
 * Google ID tokens are exchanged directly with Firebase and are not persisted.
 */
class FirebaseAuthService(
    private val activity: Activity,
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val credentialManager: CredentialManager = CredentialManager.create(activity)
) : AuthService {

    override suspend fun signInWithEmail(username: String, password: String): Result<AuthSession> =
        runCatching {
            FirebaseEnvironment.requireStagingProject()
            val email = username.trim()
            require(email.contains("@")) { "Use the email address registered to your VALTE account." }
            require(password.isNotEmpty()) { "Enter your password." }
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            val user = result.user ?: error("Firebase did not return an authenticated user.")
            user.toAuthSession()
        }

    override suspend fun registerWithEmail(
        fullName: String,
        email: String,
        password: String
    ): Result<AuthSession> = runCatching {
        FirebaseEnvironment.requireStagingProject()
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        require(cleanName.length >= 2) { "Enter your full name." }
        require(cleanEmail.contains("@")) { "Enter a valid email address." }
        require(password.length >= 6) { "Password must contain at least 6 characters." }
        val result = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val user = result.user ?: error("Firebase did not return the new account.")
        user.updateProfile(userProfileChangeRequest { displayName = cleanName }).await()
        user.toAuthSession(cleanName)
    }

    override suspend fun signInWithGoogle(): Result<AuthSession> = runCatching {
        FirebaseEnvironment.requireStagingProject()
        val googleIdOption = GetGoogleIdOption.Builder()
            .setServerClientId(activity.getString(R.string.default_web_client_id))
            .setFilterByAuthorizedAccounts(false)
            .setAutoSelectEnabled(false)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        val response = credentialManager.getCredential(
            context = activity,
            request = request
        )
        val credential = response.credential
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            error("Google did not return a supported sign-in credential. Please try again.")
        }

        val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential = GoogleAuthProvider.getCredential(
            googleCredential.idToken,
            null
        )
        val result = firebaseAuth.signInWithCredential(firebaseCredential).await()
        val user = result.user ?: error("Firebase did not return a Google account.")
        user.toAuthSession()
    }.recoverCatching { error ->
        when (error) {
            is GetCredentialCancellationException -> throw AuthFailure.Cancelled
            else -> throw error
        }
    }

    override suspend fun currentSession(): AuthSession? =
        if (FirebaseEnvironment.isStagingProject()) firebaseAuth.currentUser?.toAuthSession() else null

    override fun signOut() {
        if (FirebaseEnvironment.isStagingProject()) firebaseAuth.signOut()
    }

    private fun com.google.firebase.auth.FirebaseUser.toAuthSession(
        nameOverride: String? = null
    ): AuthSession {
        val emailAddress = email ?: ""
        val fullName = nameOverride ?: displayName ?: emailAddress.substringBefore("@")
        return AuthSession(
            user = DemoUser(
                username = emailAddress,
                fullName = fullName,
                branchName = DEFAULT_BRANCH_NAME
            ),
            firebaseUid = uid
        )
    }
}
