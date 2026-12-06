package com.example

import android.app.Application
import com.example.data.FirebaseService

/**
 * Application entry point responsible for eagerly initializing Firebase Auth and
 * Cloud Firestore from google-services.json before any UI or ViewModel runs.
 */
class AnrivonApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseService.initialize(this)
    }
}
