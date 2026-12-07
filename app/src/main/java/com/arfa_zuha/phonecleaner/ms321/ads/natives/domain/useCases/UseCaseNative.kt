package com.arfa_zuha.phonecleaner.ms321.ads.natives.domain.useCases

import android.content.Context
import android.util.Log
import com.arfa_zuha.phonecleaner.ms321.ads.manager.InternetManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils
import com.arfa_zuha.phonecleaner.ms321.ads.natives.data.entities.ItemNativeAd
import com.arfa_zuha.phonecleaner.ms321.ads.natives.data.repositories.RepositoryNativeImpl
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.enums.NativeAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.enums.NativeAdSize
import com.arfa_zuha.phonecleaner.ms321.utils.Constants.TAG_ADS


class UseCaseNative(
    private val repositoryNativeImpl: RepositoryNativeImpl,
    private val sharedPreferenceUtils: SharedPreferenceUtils,
    private val internetManager: InternetManager,
    private val context: Context
) {

    @Volatile
    private var isAdLoading = false

    private fun checkRemoteConfig(nativeAdKey: NativeAdKey): Boolean {
        return when (nativeAdKey) {
            NativeAdKey.SPLASH -> sharedPreferenceUtils.nativeSplash
            NativeAdKey.HOME -> sharedPreferenceUtils.nativeHome
            NativeAdKey.SETTINGS -> sharedPreferenceUtils.nativeSettings
            NativeAdKey.ONBOARDING -> sharedPreferenceUtils.nativeOnboarding
        }
    }

    private fun getAdId(nativeAdKey: NativeAdKey): String {
        return when (nativeAdKey) {
            NativeAdKey.SPLASH -> sharedPreferenceUtils.nativeSplashAdId
            NativeAdKey.HOME -> sharedPreferenceUtils.nativeHomeAdId
            NativeAdKey.SETTINGS -> sharedPreferenceUtils.nativeSettingsAdId
            NativeAdKey.ONBOARDING -> sharedPreferenceUtils.nativeOnboardingAdId
        }
    }

    /** Remote-configured layout size for a placement; defaults to LARGE where not configurable. */
    fun getAdSize(nativeAdKey: NativeAdKey): NativeAdSize {
        return when (nativeAdKey) {
            NativeAdKey.ONBOARDING ->
                if (sharedPreferenceUtils.nativeOnboardingType.equals("SMALL", ignoreCase = true))
                    NativeAdSize.SMALL
                else
                    NativeAdSize.LARGE
            else -> NativeAdSize.LARGE
        }
    }

    fun loadNativeAd(nativeAdKey: NativeAdKey, callback: (ItemNativeAd?) -> Unit) {
        validateAndLoadAd(nativeAdKey, callback) { adId ->
            isAdLoading = true
            repositoryNativeImpl.fetchNativeAd(adKey = nativeAdKey.value, adId = adId) {
                isAdLoading = false
                callback.invoke(it)
            }
        }
    }

    private fun validateAndLoadAd(nativeAdKey: NativeAdKey, callback: (ItemNativeAd?) -> Unit, loadAdAction: (adId: String) -> Unit) {
        val isRemoteEnable = checkRemoteConfig(nativeAdKey)
        val adId = getAdId(nativeAdKey)

        when {
            sharedPreferenceUtils.isAppPurchased -> {
                Log.e(TAG_ADS, "${nativeAdKey.value} -> loadNative: Premium user")
                callback.invoke(null)
            }

            isRemoteEnable.not() -> {
                Log.e(TAG_ADS, "${nativeAdKey.value} -> loadNative: Remote config is off")
                callback.invoke(null)
            }

            internetManager.isInternetConnected.not() -> {
                Log.e(TAG_ADS, "${nativeAdKey.value} -> loadNative: Internet is not connected")
                callback.invoke(null)
            }

            adId.isEmpty() -> {
                Log.e(TAG_ADS, "${nativeAdKey.value} -> loadNative: Ad id is empty")
                callback.invoke(null)
            }

            isAdLoading -> {
                Log.e(TAG_ADS, "${nativeAdKey.value} -> loadNative: Ad is already loading")
                //callback.invoke(null)
            }

            else -> {
                loadAdAction(adId)
            }
        }
    }

    fun destroyNative(nativeAdKey: NativeAdKey): Boolean {
        val isDestroyed = repositoryNativeImpl.destroyNative(nativeAdKey.value)
        if (isDestroyed)
            Log.e(TAG_ADS, "${nativeAdKey.value} -> destroyNative: destroyed")
        return isDestroyed
    }
}


