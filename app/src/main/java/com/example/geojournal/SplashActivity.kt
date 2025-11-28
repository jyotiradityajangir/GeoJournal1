package com.example.geojournal

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.ktx.auth
import com.google.firebase.ktx.Firebase

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Check if user is already logged in
        if (Firebase.auth.currentUser != null) {
            // User is logged in -> Go to Main App
            startActivity(Intent(this, MainActivity::class.java))
        } else {
            // User is NOT logged in -> Go to Login Screen
            startActivity(Intent(this, LoginActivity::class.java))
        }
        finish() // Close splash screen so user can't go back
    }
}