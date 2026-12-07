package com.arfa_zuha.phonecleaner.ms321.ads.firebase

import android.content.Context
import android.util.Log
import com.arfa_zuha.phonecleaner.ms321.BuildConfig
import com.arfa_zuha.phonecleaner.ms321.ads.manager.InternetManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils

import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings




import org.json.JSONArray


class RemoteConfiguration(
    private val context: Context,
    private val internetManager: InternetManager,
    private val sharedPreferenceUtils: SharedPreferenceUtils
) {


    val TAG_REMOTE = "TAG_REMOTE"
    private val remoteConfig: FirebaseRemoteConfig by lazy { Firebase.remoteConfig }

    init {
        // Set minimum fetch interval to 0 for real-time updates
        val configSettings = remoteConfigSettings {
            fetchTimeoutInSeconds = 10
            minimumFetchIntervalInSeconds = 0L
        }
        remoteConfig.setConfigSettingsAsync(configSettings)
        val defaultInAppInterId = BuildConfig.ADMOB_INTER_INAPP
        val defaultAppOpenId = BuildConfig.ADMOB_APPOPEN_RESUME
        val defaults = mapOf<String, Any>(
            sharedPreferenceUtils.interInAppKey to true,
            sharedPreferenceUtils.interInAppAdIdKey to defaultInAppInterId,
            sharedPreferenceUtils.appOpenKey to true,
            sharedPreferenceUtils.resumeAppOpenAdIdKey to defaultAppOpenId
        )
        remoteConfig.setDefaultsAsync(defaults)
        // Immediately load initial defaults so ad flags are active
        updateRemoteValues()
    }

    fun checkRemoteConfig(fetchCallback: (Boolean) -> Unit) {
        var callback: ((Boolean) -> Unit)? = fetchCallback
        if (!internetManager.isInternetConnected) {
            Log.e(TAG_REMOTE, "RemoteConfiguration: checkRemoteConfig: No Internet Found")
            fetchCallback.invoke(false)
            callback = null
        }

        addLiveUpdateListener()
        fetchRemoteValues(callback)
    }

    private var listening = false

    private fun addLiveUpdateListener() {
        if (listening) return
        listening = true
        remoteConfig.addOnConfigUpdateListener(object : ConfigUpdateListener {
            override fun onUpdate(configUpdate: ConfigUpdate) {
                Log.d(
                    TAG_REMOTE,
                    "RemoteConfiguration: addLiveUpdateListener: onUpdate: Fetched Successfully"
                )
                remoteConfig.activate().addOnSuccessListener { isSuccessful ->
                    if (isSuccessful) updateRemoteValues()
                }
            }

            override fun onError(error: FirebaseRemoteConfigException) {
                Log.e(TAG_REMOTE, "RemoteConfiguration: addLiveUpdateListener: Error: ", error)
            }
        })
    }

    private fun fetchRemoteValues(callback: ((Boolean) -> Unit)?) {
        remoteConfig.fetchAndActivate().addOnCompleteListener { task ->
            when (task.isSuccessful) {
                true -> {
                    updateRemoteValues()
                }

                false -> Log.e(
                    TAG_REMOTE,
                    "RemoteConfiguration: fetchRemoteValues: Failure: ",
                    task.exception
                )
            }
            callback?.invoke(task.isSuccessful)
        }
    }

    private fun updateRemoteValues() {
        sharedPreferenceUtils.apply {
            try {
                var jsonString = when (BuildConfig.DEBUG) {
                    true -> {
                        val s = remoteConfig.getString("ads_debug")
                        if (s.isNotBlank()) s else remoteConfig.getString("ads_debug.json")
                    }
                    false -> {
                        val s = remoteConfig.getString("release_ads.json")
                        if (s.isNotBlank()) s else remoteConfig.getString("release_ads")
                    }
                }
                if (jsonString.isBlank()) {
                    val assetName = if (BuildConfig.DEBUG) "ads_debug.json" else "release_ads.json"
                    try {
                        jsonString = context.assets.open(assetName).bufferedReader().use { it.readText() }
                        Log.d(TAG_REMOTE, "RemoteConfiguration: Loaded fallback JSON from assets/$assetName")
                    } catch (e: Exception) {
                        Log.e(TAG_REMOTE, "RemoteConfiguration: Failed to load fallback from assets: ${e.message}")
                    }
                }
                Log.d("remote_ads_raw_json", jsonString)
                if (jsonString.isBlank()) return
                val jsonArray = JSONArray(jsonString)
                for (i in 0 until jsonArray.length()) {
                    val item = jsonArray.getJSONObject(i)

                    // ── App Open (Splash) ──
                    if (item.has(appOpenSplashAdIdKey)) splashOpenAdId = item.getString(appOpenSplashAdIdKey)
                    if (item.has(appOpenSplashKey)) appOpenSplashAd = item.getBoolean(appOpenSplashKey)

                    // ── App Open (Resume) ──
                    if (item.has(resumeAppOpenAdIdKey)) resumeAppOpenAdId = item.getString(resumeAppOpenAdIdKey)
                    if (item.has(appOpenKey)) appOpenResumeAd = item.getBoolean(appOpenKey)

                    // ── Interstitial (splash) ──
                    if (item.has(interSplashAdIdKey)) interSplashAdId = item.getString(interSplashAdIdKey)
                    if (item.has(interSplashKey)) interSplash = item.getBoolean(interSplashKey)

                    // ── Interstitial (onboarding / Get Started) ──
                    if (item.has(interOnboardingAdIdKey)) interOnboardingAdId = item.getString(interOnboardingAdIdKey)
                    if (item.has(interOnboardingKey)) interOnboarding = item.getBoolean(interOnboardingKey)

                    // ── Interstitial (home / every Nth tool-card tap) ──
                    if (item.has(interHomeAdIdKey)) interHomeAdId = item.getString(interHomeAdIdKey)
                    if (item.has(interHomeKey)) interHome = item.getBoolean(interHomeKey)
                    if (item.has(interHomeClickCountKey)) interHomeClickCount = item.getInt(interHomeClickCountKey)

                    // ── Interstitial (inapp cross button) ──
                    if (item.has(interInAppAdIdKey)) interInAppAdId = item.getString(interInAppAdIdKey)
                    if (item.has(interInAppKey)) interInApp = item.getBoolean(interInAppKey)

                    // ── Banner (splash) ──
                    if (item.has(bannerSplashAdIdKey)) bannerSplashAdId = item.getString(bannerSplashAdIdKey)
                    if (item.has(bannerSplashKey)) bannerSplash = item.getBoolean(bannerSplashKey)

                    // ── Banner (home) ──
                    if (item.has(bannerHomeAdIdKey)) bannerHomeAdId = item.getString(bannerHomeAdIdKey)
                    if (item.has(bannerHomeKey)) bannerHome = item.getBoolean(bannerHomeKey)
                    if (item.has(bannerHomeTypeKey)) bannerHomeType = item.getString(bannerHomeTypeKey)

                    // ── Banner (media remote) ──
                    if (item.has(bannerMediaAdIdKey)) bannerMediaAdId = item.getString(bannerMediaAdIdKey)
                    if (item.has(bannerMediaKey)) bannerMedia = item.getBoolean(bannerMediaKey)
                    if (item.has(bannerMediaTypeKey)) bannerMediaType = item.getString(bannerMediaTypeKey)

                    // ── Native ──
                    if (item.has(nativeSplashAdIdKey)) nativeSplashAdId = item.getString(nativeSplashAdIdKey)
                    if (item.has(nativeSplashKey)) nativeSplash = item.getBoolean(nativeSplashKey)
                    if (item.has(nativeHomeAdIdKey)) nativeHomeAdId = item.getString(nativeHomeAdIdKey)
                    if (item.has(nativeHomeKey)) nativeHome = item.getBoolean(nativeHomeKey)
                    if (item.has(nativeSettingsAdIdKey)) nativeSettingsAdId = item.getString(nativeSettingsAdIdKey)
                    if (item.has(nativeSettingsKey)) nativeSettings = item.getBoolean(nativeSettingsKey)
                    if (item.has(nativeOnboardingAdIdKey)) nativeOnboardingAdId = item.getString(nativeOnboardingAdIdKey)
                    if (item.has(nativeOnboardingKey)) nativeOnboarding = item.getBoolean(nativeOnboardingKey)
                    if (item.has(nativeOnboardingTypeKey)) nativeOnboardingType = item.getString(nativeOnboardingTypeKey)
                }

                // Also parse standalone Remote Config parameters (if configured individually in Firebase Console)
                val allKeys = remoteConfig.all.keys
                if (allKeys.contains(interInAppKey)) {
                    interInApp = remoteConfig.getBoolean(interInAppKey)
                }
                if (allKeys.contains(interInAppAdIdKey)) {
                    val id = remoteConfig.getString(interInAppAdIdKey)
                    if (id.isNotBlank()) interInAppAdId = id
                }
                if (allKeys.contains(appOpenKey)) {
                    appOpenResumeAd = remoteConfig.getBoolean(appOpenKey)
                }
                if (allKeys.contains(resumeAppOpenAdIdKey)) {
                    val id = remoteConfig.getString(resumeAppOpenAdIdKey)
                    if (id.isNotBlank()) resumeAppOpenAdId = id
                }
            } catch (ex: Exception) {
                Log.e(TAG_REMOTE, "RemoteConfiguration ERROR: $ex")
            }
        }
        Log.d(TAG_REMOTE, "RemoteConfiguration: updateRemoteValues: Fetched Successfully")
    }
}