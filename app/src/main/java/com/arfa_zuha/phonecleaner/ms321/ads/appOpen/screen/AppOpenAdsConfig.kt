package com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen

import android.app.Activity
import android.content.Context
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.callbacks.AppOpenOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.callbacks.AppOpenOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.enums.AppOpenAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.manager.AppOpenManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.InternetManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils


class AppOpenAdsConfig(
    private val context: Context,
    private val sharedPreferenceUtils: SharedPreferenceUtils,
    private val internetManager: InternetManager
) : AppOpenManager() {

    fun loadAppOpenAd(adType: AppOpenAdKey, listener: AppOpenOnLoadCallBack? = null) {
        var interAdId = ""
        var isRemoteEnable = false

        when (adType) {
            AppOpenAdKey.SPLASH -> {
                interAdId = sharedPreferenceUtils.splashOpenAdId
                isRemoteEnable = sharedPreferenceUtils.appOpenSplashAd
            }
            AppOpenAdKey.RESUME -> {
                interAdId = sharedPreferenceUtils.resumeAppOpenAdId
                isRemoteEnable = sharedPreferenceUtils.appOpenResumeAd
            }
        }

        loadAppOpen(
            context = context,
            adType = adType.value,
            appOpenId = interAdId,
            adEnable = isRemoteEnable,
            isAppPurchased = sharedPreferenceUtils.isAppPurchased,
            isInternetConnected = internetManager.isInternetConnected,
            listener = listener
        )
    }

    fun showAppOpenAd(activity: Activity?, adType: AppOpenAdKey, listener: AppOpenOnShowCallBack? = null) {
        showAppOpen(
            activity = activity,
            adType = adType.value,
            isAppPurchased = sharedPreferenceUtils.isAppPurchased,
            listener
        )
    }
}