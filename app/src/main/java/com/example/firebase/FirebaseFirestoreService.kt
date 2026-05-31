package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.data.DownloadEntity
import com.example.downloader.MediaStream
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await

data class DeviceSettings(
    val selectedFormat: String = "MP4",
    val selectedQuality: String = "1080p",
    val forceBackgroundDownload: Boolean = false,
    val darkTheme: Boolean = true
)

class FirebaseFirestoreService(private val context: Context) {
    private var firestore: FirebaseFirestore? = null
    private var isFirestoreAvailable = false

    init {
        try {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                firestore = FirebaseFirestore.getInstance()
                isFirestoreAvailable = true
                Log.d("FirebaseFirestore", "Firestore initialized successfully.")
            }
        } catch (e: Exception) {
            Log.e("FirebaseFirestore", "Firestore initialization failed: ${e.localizedMessage}")
        }
    }

    /**
     * Uploads the latest download item to Firestore.
     * Keeps cloud downloads in sync with the Room DB.
     */
    suspend fun syncDownloadToCloud(userId: String, download: DownloadEntity) {
        if (!isFirestoreAvailable || firestore == null) {
            Log.d("FirebaseFirestore", "Firestore offline/unavailable. Offline history cache retained in Room DB.")
            return
        }

        try {
            val downloadMap = hashMapOf(
                "id" to download.id,
                "url" to download.url,
                "title" to download.title,
                "format" to download.format,
                "quality" to download.quality,
                "status" to download.status,
                "progress" to download.progress,
                "filePath" to download.filePath,
                "timestamp" to download.timestamp,
                "fileSize" to download.fileSize
            )

            firestore!!.collection("users")
                .document(userId)
                .collection("downloads")
                .document(download.id.toString())
                .set(downloadMap, SetOptions.merge())
                .await()

            Log.d("FirebaseFirestore", "Successfully synced download #${download.id} to Firestore.")
        } catch (e: Exception) {
            Log.e("FirebaseFirestore", "Failed to sync download to cloud: ${e.localizedMessage}")
        }
    }

    /**
     * Store App / Downloader global preferences in Firestore.
     */
    suspend fun savePreferences(userId: String, settings: DeviceSettings) {
        if (!isFirestoreAvailable || firestore == null) {
            Log.d("FirebaseFirestore", "Preference sync ignored. Stored locally.")
            return
        }

        try {
            firestore!!.collection("users")
                .document(userId)
                .collection("config")
                .document("preferences")
                .set(settings, SetOptions.merge())
                .await()
            Log.d("FirebaseFirestore", "Saved preferences to Firestore.")
        } catch (e: Exception) {
            Log.e("FirebaseFirestore", "Failed to upload preferences: ${e.localizedMessage}")
        }
    }

    /**
     * Fetch preferences from Firestore.
     */
    suspend fun getPreferences(userId: String): DeviceSettings? {
        if (!isFirestoreAvailable || firestore == null) return null

        return try {
            val snapshot = firestore!!.collection("users")
                .document(userId)
                .collection("config")
                .document("preferences")
                .get()
                .await()

            snapshot.toObject(DeviceSettings::class.java)
        } catch (e: Exception) {
            Log.e("FirebaseFirestore", "Failed to load preferences from Firestore: ${e.localizedMessage}")
            null
        }
    }
}
