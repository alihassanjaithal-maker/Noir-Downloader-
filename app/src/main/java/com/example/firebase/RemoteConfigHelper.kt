package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class UpdateType {
    NONE,
    RECOMMENDED,
    FORCE
}

data class UpdateStatus(
    val updateType: UpdateType = UpdateType.NONE,
    val latestVersionCode: Int = 1,
    val latestVersionName: String = "1.0",
    val updateUrl: String = "https://play.google.com/store/apps"
)

class RemoteConfigHelper(private val context: Context) {
    private var remoteConfig: FirebaseRemoteConfig? = null
    
    private val _updateState = MutableStateFlow(UpdateStatus())
    val updateState: StateFlow<UpdateStatus> = _updateState

    private val _isRemoteConfigActive = MutableStateFlow(false)
    val isRemoteConfigActive: StateFlow<Boolean> = _isRemoteConfigActive

    init {
        try {
            if (FirebaseApp.getApps(context).isNotEmpty()) {
                remoteConfig = FirebaseRemoteConfig.getInstance()
                
                // Set configuration intervals
                val configSettings = FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(3600) // 1 Hour caching
                    .build()
                remoteConfig!!.setConfigSettingsAsync(configSettings)

                // Define in-memory defaults
                val defaultMap = mapOf(
                    "latest_version_code" to 1L,
                    "latest_version_name" to "1.0",
                    "force_update" to false,
                    "update_url" to "https://play.google.com/store/apps"
                )
                remoteConfig!!.setDefaultsAsync(defaultMap)
                _isRemoteConfigActive.value = true
                
                fetchAndEvaluate()
            } else {
                Log.w("RemoteConfigHelper", "Firebase not initialized. Remote Config bypassed gracefully.")
            }
        } catch (e: Exception) {
            Log.e("RemoteConfigHelper", "Remote Config init error: ${e.localizedMessage}")
        }
    }

    private fun fetchAndEvaluate() {
        val config = remoteConfig ?: return

        config.fetchAndActivate()
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val updated = task.result
                    Log.d("RemoteConfigHelper", "Fetched Remote Config update: $updated")
                    evaluateVersions()
                } else {
                    Log.e("RemoteConfigHelper", "Failed to fetch Remote Config.")
                    // Fall back to local defaults evaluation
                    evaluateVersions()
                }
            }
    }

    fun evaluateVersions() {
        val config = remoteConfig
        val currentVersionCode = BuildConfig.VERSION_CODE

        val latestVersionCode = config?.getLong("latest_version_code")?.toInt() ?: 1
        val latestVersionName = config?.getString("latest_version_name") ?: "1.0"
        val forceUpdate = config?.getBoolean("force_update") ?: false
        val updateUrl = config?.getString("update_url") ?: "https://play.google.com/store/apps"

        val type = when {
            latestVersionCode > currentVersionCode && forceUpdate -> UpdateType.FORCE
            latestVersionCode > currentVersionCode -> UpdateType.RECOMMENDED
            else -> UpdateType.NONE
        }

        _updateState.value = UpdateStatus(
            updateType = type,
            latestVersionCode = latestVersionCode,
            latestVersionName = latestVersionName,
            updateUrl = updateUrl
        )
    }

    /**
     * Simulation mode for emulator presentation and design validation.
     * Allows testing forced update overlays without physical Firebase config connections!
     */
    fun simulateUpdate(type: UpdateType) {
        val currentCode = BuildConfig.VERSION_CODE
        _updateState.value = UpdateStatus(
            updateType = type,
            latestVersionCode = currentCode + 1,
            latestVersionName = "2.0 (Simulated)",
            updateUrl = "https://github.com/google/ai-studio"
        )
    }

    fun resetSimulation() {
        evaluateVersions()
    }
}
