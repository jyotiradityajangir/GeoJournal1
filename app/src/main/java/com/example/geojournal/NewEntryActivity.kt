package com.example.geojournal

import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.geojournal.databinding.ActivityNewEntryBinding
import com.google.android.gms.location.LocationServices
import com.google.firebase.auth.ktx.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.ktx.Firebase
import com.google.firebase.storage.ktx.storage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NewEntryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityNewEntryBinding

    // Firebase Tools
    private val auth = Firebase.auth
    private val db = FirebaseFirestore.getInstance()
    private val storage = Firebase.storage

    // Data Holders
    private var imageUri: Uri? = null
    private var currentLocation: Location? = null

    // Location Client
    private val locationClient by lazy {
        LocationServices.getFusedLocationProviderClient(this)
    }

    // --- PERMISSION LAUNCHERS ---

    // 1. Camera Permission
    private val requestCameraPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) launchCamera()
            else Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show()
        }

    // 2. Location Permission
    private val requestLocationPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { permissions ->
            if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
                getCurrentLocation()
            } else {
                binding.textViewLocationStatus.text = "Location: Permission Denied"
            }
        }

    // 3. Take Picture Result
    private val takePicture =
        registerForActivityResult(ActivityResultContracts.TakePicture()) { success ->
            if (success) {
                binding.imageViewPreview.setImageURI(imageUri)
                checkDataReady()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityNewEntryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Try to get location immediately
        requestLocation()

        binding.buttonTakePhoto.setOnClickListener { requestCamera() }

        binding.buttonSaveEntry.setOnClickListener {
            // Run save in background
            lifecycleScope.launch { saveEntry() }
        }
    }

    private fun requestCamera() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            launchCamera()
        } else {
            requestCameraPermission.launch(Manifest.permission.CAMERA)
        }
    }

    private fun requestLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocation()
        } else {
            requestLocationPermission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
    }

    private fun launchCamera() {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "GeoJournal_$timeStamp")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/GeoJournal")
        }
        imageUri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        takePicture.launch(imageUri)
    }

    private fun getCurrentLocation() {
        try {
            locationClient.lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    currentLocation = location
                    binding.textViewLocationStatus.text = "Location: Acquired"
                    checkDataReady()
                } else {
                    binding.textViewLocationStatus.text = "Location: Not Found (Try opening Maps first)"
                }
            }
        } catch (e: SecurityException) {
            // Permission denied
        }
    }

    private fun checkDataReady() {
        binding.buttonSaveEntry.isEnabled = (imageUri != null && currentLocation != null)
    }

    private suspend fun saveEntry() {
        binding.progressBar.visibility = View.VISIBLE
        binding.buttonSaveEntry.isEnabled = false

        try {
            val userId = auth.currentUser!!.uid

            // 1. Upload Image
            val fileName = "journal_${System.currentTimeMillis()}.jpg"
            val imageRef = storage.reference.child("images/$userId/$fileName")
            imageRef.putFile(imageUri!!).await()
            val downloadUrl = imageRef.downloadUrl.await().toString()

            // 2. Save Data to Firestore
            val entry = hashMapOf(
                "userId" to userId,
                "notes" to binding.editTextNotes.text.toString(),
                "imageUrl" to downloadUrl,
                "location" to GeoPoint(currentLocation!!.latitude, currentLocation!!.longitude),
                "timestamp" to com.google.firebase.Timestamp.now()
            )
            db.collection("journalEntries").add(entry).await()

            Toast.makeText(this, "Entry Saved!", Toast.LENGTH_SHORT).show()
            finish()

        } catch (e: Exception) {
            Log.e("NewEntry", "Error", e)
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            binding.progressBar.visibility = View.GONE
            binding.buttonSaveEntry.isEnabled = true
        }
    }
}