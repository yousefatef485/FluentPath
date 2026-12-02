package com.example

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp

/**
 * Custom Application class that initializes Firebase safely inside [runCatching]
 * so the process never crashes if Firebase or google-services.json is absent/mismatched
 * (e.g., offline builds, tests, or Guest Mode).
 */
class FluentPathApp : Application() {

    override fun onCreate() {
        super.onCreate()
        runCatching {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
        }.onFailure { err ->
            Log.w("FluentPathApp", "FirebaseApp safe initialization skipped: ${err.message}")
        }
    }
}
