package com.example.geojournal

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.ktx.Firebase

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private val db = FirebaseFirestore.getInstance()
    private val auth = Firebase.auth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maps)

        // Load the map
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        val userId = auth.currentUser?.uid ?: return

        // Get all entries for this user
        db.collection("journalEntries")
            .whereEqualTo("userId", userId)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    Toast.makeText(this, "No entries found.", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                var lastLocation: LatLng? = null

                for (document in documents) {
                    val geoPoint = document.getGeoPoint("location")
                    val notes = document.getString("notes") ?: "Memory"

                    if (geoPoint != null) {
                        val latLng = LatLng(geoPoint.latitude, geoPoint.longitude)
                        mMap.addMarker(MarkerOptions().position(latLng).title(notes))
                        lastLocation = latLng
                    }
                }

                // Move camera to the last entry added
                if (lastLocation != null) {
                    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(lastLocation, 10f))
                }
            }
            .addOnFailureListener {
                Toast.makeText(this, "Error loading map data", Toast.LENGTH_SHORT).show()
            }
    }
}