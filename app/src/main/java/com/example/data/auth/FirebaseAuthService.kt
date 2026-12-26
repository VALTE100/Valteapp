package com.example.data.auth

import com.example.data.firebase.FirebaseEnvironment
import com.example.domain.DEFAULT_BRANCH_NAME
import com.example.domain.DemoUser
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.tasks.await

/**
 * Firebase email/password authentication. Firebase Auth persists the signed-in
 * session securely; passwords and ID tokens are never written to Room or preferences.
 */
class FirebaseAuthService(
    private val firebaseAuth: FirebaseAuth = FirebaseAuth.getInstance()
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

    override suspend fun signInWithGoogle(): Result<AuthSession> =
        Result.failure(
            IllegalStateException(
                "Google sign-in is not ready yet. Add a Web OAuth client ID and enable Google provider in Firebase."
            )
        )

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
