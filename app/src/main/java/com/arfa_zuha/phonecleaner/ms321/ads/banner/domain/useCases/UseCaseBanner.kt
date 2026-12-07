package com.arfa_zuha.phonecleaner.ms321.ads.banner.domain.useCases

import android.content.Context
import android.util.Log
import com.arfa_zuha.phonecleaner.ms321.ads.banner.data.entities.ItemBannerAd
import com.arfa_zuha.phonecleaner.ms321.ads.banner.data.repositories.RepositoryBannerImpl
import com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdType
import com.arfa_zuha.phonecleaner.ms321.ads.manager.InternetManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils
import com.arfa_zuha.phonecleaner.ms321.utils.Constants.TAG_ADS
import com.google.android.libraries.ads.mobile.sdk.banner.AdView


class UseCaseBanner(
    private val repositoryBannerImpl: RepositoryBannerImpl,
    private val sharedPreferenceUtils: SharedPreferenceUtils,
    private val internetManager: InternetManager,
    private val context: Context
) {

    @Volatile
    private var isAdLoading = false

    private fun checkRemoteConfig(bannerAdKey: BannerAdKey): Boolean {
        return when (bannerAdKey) {
            BannerAdKey.SPLASH -> sharedPreferenceUtils.bannerSplash
            BannerAdKey.HOME -> sharedPreferenceUtils.bannerHome
            BannerAdKey.MEDIA -> sharedPreferenceUtils.bannerMedia
        }
    }

    private fun getAdId(bannerAdKey: BannerAdKey): String {
        return when (bannerAdKey) {
            BannerAdKey.SPLASH -> sharedPreferenceUtils.bannerSplashAdId.trim()
            BannerAdKey.HOME -> sharedPreferenceUtils.bannerHomeAdId.trim()
            BannerAdKey.MEDIA -> sharedPreferenceUtils.bannerMediaAdId.trim()
        }
    }

    private fun getAdType(bannerAdKey: BannerAdKey): BannerAdType {
        return when (bannerAdKey) {
            BannerAdKey.SPLASH -> BannerAdType.ADAPTIVE
            BannerAdKey.HOME -> runCatching {
                BannerAdType.valueOf(sharedPreferenceUtils.bannerHomeType.trim().uppercase())
            }.getOrDefault(BannerAdType.ADAPTIVE)
            BannerAdKey.MEDIA -> runCatching {
                BannerAdType.valueOf(sharedPreferenceUtils.bannerMediaType.trim().uppercase())
            }.getOrDefault(BannerAdType.ADAPTIVE)
        }
    }

    fun loadBannerAd(adView: AdView, bannerAdKey: BannerAdKey, callback: (ItemBannerAd?) -> Unit) {
        val bannerAdType = getAdType(bannerAdKey)
        validateAndLoadAd(bannerAdKey, callback) { adId ->
            isAdLoading = true
            repositoryBannerImpl.fetchBannerAd(adKey = bannerAdKey.value, adId = adId, bannerAdType = bannerAdType, adView = adView) {
                isAdLoading = false
                callback.invoke(it)
            }
        }
    }

    private fun validateAndLoadAd(bannerAdKey: BannerAdKey, callback: (ItemBannerAd?) -> Unit, loadAdAction: (adId: String) -> Unit) {
        val isRemoteEnable = checkRemoteConfig(bannerAdKey)
        val adId = getAdId(bannerAdKey)

        when {
            sharedPreferenceUtils.isAppPurchased -> {
                Log.e(TAG_ADS, "${bannerAdKey.value} -> loadBanner: Premium user")
                callback.invoke(null)
            }

            isRemoteEnable.not() -> {
                Log.e(TAG_ADS, "${bannerAdKey.value} -> loadBanner: Remote config is off")
                callback.invoke(null)
            }

            internetManager.isInternetConnected.not() -> {
                Log.e(TAG_ADS, "${bannerAdKey.value} -> loadBanner: Internet is not connected")
                callback.invoke(null)
            }

            adId.isEmpty() -> {
                Log.e(TAG_ADS, "${bannerAdKey.value} -> loadBanner: Ad id is empty")
                callback.invoke(null)
            }

            isAdLoading -> {
                Log.e(TAG_ADS, "${bannerAdKey.value} -> loadBanner: Ad is already loading")
                //callback.invoke(null)
            }

            else -> {
                loadAdAction(adId)
            }
        }
    }

    fun destroyBanner(bannerAdKey: BannerAdKey): Boolean {
        val isDestroyed = repositoryBannerImpl.destroyBanner(bannerAdKey.value)
        if (isDestroyed)
            Log.e(TAG_ADS, "${bannerAdKey.value} -> destroyBanner: destroyed")
        return isDestroyed
    }
}