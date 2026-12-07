package com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.manager

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.callbacks.AppOpenOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.callbacks.AppOpenOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.utils.Constants.TAG_ADS
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError

abstract class AppOpenManager {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var mAppOpenAd: AppOpenAd? = null
    private var isAppOpenLoading = false

    protected fun loadAppOpen(
        context: Context?,
        adType: String,
        appOpenId: String,
        adEnable: Boolean,
        isAppPurchased: Boolean,
        isInternetConnected: Boolean,
        listener: AppOpenOnLoadCallBack?,
    ) {

        if (isAppOpenLoaded()) {
            Log.i(TAG_ADS, "$adType -> loadAppOpen: Already loaded")
            mainHandler.post { listener?.onResponse(true) }
            return
        }

        if (isAppOpenLoading) {
            Log.d(TAG_ADS, "$adType -> loadAppOpen: Ad is already loading...")
            return
        }

        if (isAppPurchased) {
            Log.e(TAG_ADS, "$adType -> loadAppOpen: Premium user")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (adEnable.not()) {
            Log.e(TAG_ADS, "$adType -> loadAppOpen: Remote config is off")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (isInternetConnected.not()) {
            Log.e(TAG_ADS, "$adType -> loadAppOpen: Internet is not connected")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (context == null) {
            Log.e(TAG_ADS, "$adType -> loadAppOpen: Context is null")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (appOpenId.trim().isEmpty()) {
            Log.e(TAG_ADS, "$adType -> loadAppOpen: Ad id is empty")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (!com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp.mobileAdsInitialized.get()) {
            Log.d(TAG_ADS, "$adType -> loadAppOpen: MobileAds not initialized, initializing...")
            val app = context.applicationContext as? com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp
            if (app == null) {
                mainHandler.post { listener?.onResponse(false, "MobileAds unavailable") }
                return
            }
            app.initializeMobileAdsSdk(
                onUnavailable = {
                    Log.e(TAG_ADS, "$adType -> loadAppOpen: MobileAds unavailable (no consent or init failed)")
                    mainHandler.post { listener?.onResponse(false, "MobileAds unavailable") }
                }
            ) {
                mainHandler.post {
                    loadAppOpen(context, adType, appOpenId, adEnable, isAppPurchased, isInternetConnected, listener)
                }
            }
            return
        }

        Log.d(TAG_ADS, "$adType -> loadAppOpen: Requesting admob server for ad...")
        isAppOpenLoading = true

        try {
            val request = AdRequest.Builder(appOpenId.trim()).build()
            AppOpenAd.load(
                request,
                object : AdLoadCallback<AppOpenAd> {
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        mainHandler.post {
                            Log.e(TAG_ADS, "$adType -> loadAppOpen: onAdFailedToLoad: ${adError.message}")
                            isAppOpenLoading = false
                            mAppOpenAd = null
                            listener?.onResponse(false, "Error: ${adError.message}")
                        }
                    }

                    override fun onAdLoaded(appOpenAd: AppOpenAd) {
                        mainHandler.post {
                            Log.i(TAG_ADS, "$adType -> loadAppOpen: onAdLoaded")
                            isAppOpenLoading = false
                            mAppOpenAd = appOpenAd
                            listener?.onResponse(true)
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG_ADS, "$adType -> loadAppOpen: Exception calling AppOpenAd.load", e)
            isAppOpenLoading = false
            mAppOpenAd = null
            mainHandler.post { listener?.onResponse(false, "Error: ${e.message}") }
        }
    }

    protected fun showAppOpen(
        activity: Activity?,
        adType: String,
        isAppPurchased: Boolean,
        listener: AppOpenOnShowCallBack?
    ) {
        if (isAppOpenLoaded().not()) {
            Log.e(TAG_ADS, "$adType -> showAppOpen: AppOpen is not loaded yet")
            mainHandler.post { listener?.onAdFailedToShow() }
            return
        }

        if (isAppPurchased) {
            Log.e(TAG_ADS, "$adType -> showAppOpen: Premium user")
            if (isAppOpenLoaded()) {
                Log.d(TAG_ADS, "$adType -> Destroying loaded appOpen ad due to Premium user")
                mAppOpenAd = null
            }
            mainHandler.post { listener?.onAdFailedToShow() }
            return
        }

        if (activity == null) {
            Log.e(TAG_ADS, "$adType -> showAppOpen: activity reference is null")
            mainHandler.post { listener?.onAdFailedToShow() }
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            Log.e(TAG_ADS, "$adType -> showAppOpen: activity is finishing or destroyed")
            mainHandler.post { listener?.onAdFailedToShow() }
            return
        }

        Log.d(TAG_ADS, "$adType -> showAppOpen: showing ad")
        mAppOpenAd?.adEventCallback = object : AppOpenAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                mainHandler.post {
                    Log.d(TAG_ADS, "$adType -> showAppOpen: onAdDismissedFullScreenContent: called")
                    listener?.onAdDismissedFullScreenContent()
                }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                mainHandler.post {
                    Log.e(TAG_ADS, "$adType -> showAppOpen: onAdFailedToShowFullScreenContent: ${fullScreenContentError.message}")
                    mAppOpenAd = null
                    listener?.onAdFailedToShow()
                }
            }

            override fun onAdClicked() {
                mainHandler.post {
                    Log.d(TAG_ADS, "$adType -> showAppOpen: onAdClicked: called")
                    listener?.onAdClicked()
                }
            }

            override fun onAdShowedFullScreenContent() {
                mainHandler.post {
                    Log.d(TAG_ADS, "$adType -> showAppOpen: onAdShowedFullScreenContent: called")
                    listener?.onAdShowedFullScreenContent()
                }
            }

            override fun onAdImpression() {
                mainHandler.post {
                    Log.v(TAG_ADS, "$adType -> showAppOpen: onAdImpression: called")
                    mAppOpenAd = null
                    listener?.onAdImpression()
                    mainHandler.postDelayed({ listener?.onAdImpressionDelayed() }, 300)
                }
            }
        }

        activity.runOnUiThread {
            mAppOpenAd?.show(activity)
        }
    }

    fun isAppOpenLoaded(): Boolean {
        return mAppOpenAd != null
    }

    fun getAd(): AppOpenAd? {
        return mAppOpenAd
    }
}