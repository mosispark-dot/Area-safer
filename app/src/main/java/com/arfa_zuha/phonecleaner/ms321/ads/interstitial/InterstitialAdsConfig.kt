package com.arfa_zuha.phonecleaner.ms321.ads.interstitial

import android.app.Activity
import android.content.Context
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.application.AppOpenAdManager
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.enums.InterAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.manager.InterstitialManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.InternetManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils

class InterstitialAdsConfig(
    private val context: Context?,
    private val sharedPreferenceUtils: SharedPreferenceUtils,
    private val internetManager: InternetManager,
    private val appOpenAdManager: AppOpenAdManager
) : InterstitialManager() {


    // Load Ad with specified ad network type
    fun loadInterstitialAd(
        adType: InterAdKey,
        listener: InterstitialOnLoadCallBack? = null
    ) {
        var interAdId = ""
        var isRemoteEnable = false

        when (adType) {
            InterAdKey.SplashInter -> {
                interAdId = sharedPreferenceUtils.interSplashAdId
                isRemoteEnable = sharedPreferenceUtils.interSplash
            }
            InterAdKey.OnboardingInter -> {
                interAdId = sharedPreferenceUtils.interOnboardingAdId
                isRemoteEnable = sharedPreferenceUtils.interOnboarding
            }
            InterAdKey.HomeInter -> {
                interAdId = sharedPreferenceUtils.interHomeAdId
                isRemoteEnable = sharedPreferenceUtils.interHome
            }
            InterAdKey.InAppInter -> {
                interAdId = sharedPreferenceUtils.interInAppAdId
                isRemoteEnable = sharedPreferenceUtils.interInApp
            }
        }

        loadInterstitial(
            context = context,
            adType = adType.value,
            interId = interAdId,
            adEnable = isRemoteEnable,
            isAppPurchased = sharedPreferenceUtils.isAppPurchased,
            isInternetConnected = internetManager.isInternetConnected,
            listener = listener
        )
    }

    // Show Ad with AdMob (default behavior)
    fun showInterstitialAd(
        activity: Activity?,
        adType: InterAdKey,
        listener: InterstitialOnShowCallBack? = null
    ) {

        appOpenAdManager.setInterGoingToShow(true)

        showInterstitial(
            activity = activity,
            adType = adType.value,
            isAppPurchased = sharedPreferenceUtils.isAppPurchased,
            listener = object : InterstitialOnShowCallBack {
                override fun onAdFailedToShow() {
                    appOpenAdManager.setInterGoingToShow(false)
                    listener?.onAdFailedToShow()
                }

                override fun onAdDismissedFullScreenContent() {
                    appOpenAdManager.setInterGoingToShow(false)
                    listener?.onAdDismissedFullScreenContent()
                }

                override fun onAdShowedFullScreenContent() {
                    listener?.onAdShowedFullScreenContent()
                }

                override fun onAdImpression() {
                    listener?.onAdImpression()
                }

                override fun onAdClicked() {
                    listener?.onAdClicked()
                }

                override fun onAdImpressionDelayed() {
                    listener?.onAdImpressionDelayed()
                }
            }
        )
    }

    // Show Ad with specified ad network type


}