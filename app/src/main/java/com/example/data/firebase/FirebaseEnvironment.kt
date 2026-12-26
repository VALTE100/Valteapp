package com.example.data.firebase

import com.google.firebase.FirebaseApp

/**
 * The existing valte-9a369 project is treated as production.
 * Test builds must use a separate Firebase staging project so test logins,
 * backup writes, and deletions can never touch production data.
 */
object FirebaseEnvironment {
    private const val PRODUCTION_PROJECT_ID = "valte-9a369"

    fun requireStagingProject() {
        val projectId = FirebaseApp.getInstance().options.projectId
        check(projectId != PRODUCTION_PROJECT_ID) {
            "VALTE test build is connected to the production Firebase project. " +
                "Register this app in a separate Firebase staging project before signing in."
        }
    }

    fun isStagingProject(): Boolean =
        FirebaseApp.getInstance().options.projectId != PRODUCTION_PROJECT_ID
}
