package com.example.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

private const val RC_TAG = "RemoteConfigManager"

data class RemoteFeatureFlags(
    val aiEnabled: Boolean = true,
    val cameraTranslatorEnabled: Boolean = true,
    val smartStudioEnabled: Boolean = true,
    val specialtyPacksEnabled: Boolean = true,
    val geminiModelName: String = "gemini-3.8-flash",
    val dailyBonusXpMultiplier: Double = 1.0,
    val bannerAnnouncementAr: String = ""
)

object RemoteConfigManager {

    private val _flags = MutableStateFlow(RemoteFeatureFlags())
    val flags: StateFlow<RemoteFeatureFlags> = _flags.asStateFlow()

    private var initialized = false

    private fun config(): FirebaseRemoteConfig = Firebase.remoteConfig

    suspend fun fetchAndActivate() {
        try {
            val rc = config()
            if (!initialized) {
                rc.setConfigSettingsAsync(
                    remoteConfigSettings {
                        minimumFetchIntervalInSeconds = 3600L
                    }
                ).await()
                rc.setDefaultsAsync(
                    mapOf(
                        "ai_enabled" to true,
                        "camera_translator_enabled" to true,
                        "smart_studio_enabled" to true,
                        "specialty_packs_enabled" to true,
                        "gemini_model_name" to "gemini-3.8-flash",
                        "daily_bonus_xp_multiplier" to 1.0,
                        "banner_announcement_ar" to ""
                    )
                ).await()
                initialized = true
            }
            rc.fetchAndActivate().await()
            _flags.value = RemoteFeatureFlags(
                aiEnabled = rc.getBoolean("ai_enabled"),
                cameraTranslatorEnabled = rc.getBoolean("camera_translator_enabled"),
                smartStudioEnabled = rc.getBoolean("smart_studio_enabled"),
                specialtyPacksEnabled = rc.getBoolean("specialty_packs_enabled"),
                geminiModelName = rc.getString("gemini_model_name").ifBlank { "gemini-3.8-flash" },
                dailyBonusXpMultiplier = rc.getDouble("daily_bonus_xp_multiplier").coerceIn(0.5, 5.0),
                bannerAnnouncementAr = rc.getString("banner_announcement_ar")
            )
        } catch (e: Exception) {
            Log.w(RC_TAG, "Remote Config fetch skipped/offline: ${e.message}")
        }
    }
}
