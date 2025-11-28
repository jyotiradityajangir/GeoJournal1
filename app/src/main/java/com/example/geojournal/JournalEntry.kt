package com.example.geojournal

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

// This class defines the data structure for your database
data class JournalEntry(
    val userId: String = "",
    val notes: String = "",
    val imageUrl: String = "",
    val location: GeoPoint? = null,
    val timestamp: Timestamp? = null
)