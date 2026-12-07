package com.arfa_zuha.phonecleaner.ms321.ads.interstitial.manager

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.utils.Constants.TAG_ADS
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback

abstract class InterstitialManager {

    private val mainHandler = Handler(Looper.getMainLooper())

    // AdMob variables
    private var mAdMobInterstitialAd: InterstitialAd? = null
    private var isAdMobInterLoading = false
    private val pendingLoadListeners = mutableListOf<InterstitialOnLoadCallBack>()

    protected fun loadInterstitial(
        context: Context?,
        adType: String,
        interId: String,
        adEnable: Boolean,
        isAppPurchased: Boolean,
        isInternetConnected: Boolean,
        listener: InterstitialOnLoadCallBack?,
    ) {
        loadAdMobInterstitial(
            context, adType, interId, adEnable, isAppPurchased, isInternetConnected, listener
        )
    }

    private fun loadAdMobInterstitial(
        context: Context?,
        adType: String,
        interId: String,
        adEnable: Boolean,
        isAppPurchased: Boolean,
        isInternetConnected: Boolean,
        listener: InterstitialOnLoadCallBack?,
    ) {
        if (isAdMobInterstitialLoaded()) {
            Log.i(TAG_ADS, "$adType -> loadAdMobInterstitial: Already loaded")
            mainHandler.post { listener?.onResponse(true) }
            return
        }

        if (isAppPurchased) {
            Log.e(TAG_ADS, "$adType -> loadAdMobInterstitial: Premium user")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (adEnable.not()) {
            Log.e(TAG_ADS, "$adType -> loadAdMobInterstitial: Remote config is off")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (isInternetConnected.not()) {
            Log.e(TAG_ADS, "$adType -> loadAdMobInterstitial: Internet is not connected")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (context == null) {
            Log.e(TAG_ADS, "$adType -> loadAdMobInterstitial: Context is null")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (interId.trim().isEmpty()) {
            Log.e(TAG_ADS, "$adType -> loadAdMobInterstitial: Ad id is empty")
            mainHandler.post { listener?.onResponse(false) }
            return
        }

        if (isAdMobInterLoading) {
            Log.d(TAG_ADS, "$adType -> loadAdMobInterstitial: Ad is already loading, queuing listener...")
            listener?.let { pendingLoadListeners.add(it) }
            return
        }

        if (!com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp.mobileAdsInitialized.get()) {
            Log.d(TAG_ADS, "$adType -> loadAdMobInterstitial: MobileAds not initialized, initializing...")
            listener?.let { pendingLoadListeners.add(it) }
            val app = context.applicationContext as? com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp
            if (app == null) {
                mainHandler.post { failPendingLoadListeners() }
                return
            }
            app.initializeMobileAdsSdk(
                onUnavailable = {
                    // No consent or init failed: no ad can load, so answer the waiters now.
                    Log.e(TAG_ADS, "$adType -> loadAdMobInterstitial: MobileAds unavailable")
                    mainHandler.post { if (!isAdMobInterLoading) failPendingLoadListeners() }
                }
            ) {
                mainHandler.post {
                    loadAdMobInterstitial(context, adType, interId, adEnable, isAppPurchased, isInternetConnected, null)
                }
            }
            return
        }

        Log.d(TAG_ADS, "$adType -> loadAdMobInterstitial: Requesting admob server for ad...")
        isAdMobInterLoading = true
        listener?.let { pendingLoadListeners.add(it) }

        try {
            val adRequest = AdRequest.Builder(interId.trim()).build()
            InterstitialAd.load(
                adRequest,
                object : AdLoadCallback<InterstitialAd> {
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        mainHandler.post {
                            Log.e(TAG_ADS, "$adType -> loadAdMobInterstitial: onAdFailedToLoad: $adError")
                            isAdMobInterLoading = false
                            mAdMobInterstitialAd = null
                            val callbacks = pendingLoadListeners.toList()
                            pendingLoadListeners.clear()
                            callbacks.forEach { it.onResponse(false) }
                        }
                    }

                    override fun onAdLoaded(interstitialAd: InterstitialAd) {
                        mainHandler.post {
                            Log.i(TAG_ADS, "$adType -> loadAdMobInterstitial: onAdLoaded")
                            isAdMobInterLoading = false
                            mAdMobInterstitialAd = interstitialAd
                            val callbacks = pendingLoadListeners.toList()
                            pendingLoadListeners.clear()
                            callbacks.forEach { it.onResponse(true) }
                        }
                    }
                }
            )
        } catch (e: Exception) {
            Log.e(TAG_ADS, "$adType -> loadAdMobInterstitial: Exception calling InterstitialAd.load", e)
            isAdMobInterLoading = false
            mAdMobInterstitialAd = null
            val callbacks = pendingLoadListeners.toList()
            pendingLoadListeners.clear()
            callbacks.forEach { it.onResponse(false) }
        }
    }

    /** Answers every queued load listener with "not loaded" (main thread only). */
    private fun failPendingLoadListeners() {
        val callbacks = pendingLoadListeners.toList()
        pendingLoadListeners.clear()
        callbacks.forEach { it.onResponse(false) }
    }

    protected fun showInterstitial(
        activity: Activity?,
        adType: String,
        isAppPurchased: Boolean,
        listener: InterstitialOnShowCallBack?
    ) {
        showAdMobInterstitial(activity, adType, isAppPurchased, listener)
    }

    private fun showAdMobInterstitial(
        activity: Activity?,
        adType: String,
        isAppPurchased: Boolean,
        listener: InterstitialOnShowCallBack?
    ) {
        if (isAdMobInterstitialLoaded().not()) {
            Log.e(TAG_ADS, "$adType -> showAdMobInterstitial: Interstitial is not loaded yet")
            mainHandler.post { listener?.onAdFailedToShow() }
            return
        }

        if (isAppPurchased) {
            Log.e(TAG_ADS, "$adType -> showAdMobInterstitial: Premium user")
            if (isAdMobInterstitialLoaded()) {
                Log.d(TAG_ADS, "$adType -> Destroying loaded admob inter ad due to Premium user")
                mAdMobInterstitialAd = null
            }
            mainHandler.post { listener?.onAdFailedToShow() }
            return
        }

        if (activity == null) {
            Log.e(TAG_ADS, "$adType -> showAdMobInterstitial: activity reference is null")
            mainHandler.post { listener?.onAdFailedToShow() }
            return
        }

        if (activity.isFinishing || activity.isDestroyed) {
            Log.e(TAG_ADS, "$adType -> showAdMobInterstitial: activity is finishing or destroyed")
            mainHandler.post { listener?.onAdFailedToShow() }
            return
        }

        Log.d(TAG_ADS, "$adType -> showAdMobInterstitial: showing ad")

        mAdMobInterstitialAd?.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                mainHandler.post {
                    Log.d(TAG_ADS, "$adType -> showAdMobInterstitial: onAdDismissedFullScreenContent: called")
                    listener?.onAdDismissedFullScreenContent()
                }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                mainHandler.post {
                    Log.e(TAG_ADS, "$adType -> showAdMobInterstitial: onAdFailedToShowFullScreenContent: ${fullScreenContentError.message}")
                    mAdMobInterstitialAd = null
                    listener?.onAdFailedToShow()
                }
            }

            override fun onAdClicked() {
                mainHandler.post {
                    listener?.onAdClicked()
                }
            }

            override fun onAdShowedFullScreenContent() {
                mainHandler.post {
                    Log.d(TAG_ADS, "$adType -> showAdMobInterstitial: onAdShowedFullScreenContent: called")
                    listener?.onAdShowedFullScreenContent()
                }
            }

            override fun onAdImpression() {
                mainHandler.post {
                    Log.v(TAG_ADS, "$adType -> showAdMobInterstitial: onAdImpression: called")
                    mAdMobInterstitialAd = null
                    listener?.onAdImpression()
                    mainHandler.postDelayed({ listener?.onAdImpressionDelayed() }, 300)
                }
            }
        }

        activity.runOnUiThread {
            mAdMobInterstitialAd?.show(activity)
        }
    }

    private fun isAdMobInterstitialLoaded(): Boolean {
        return mAdMobInterstitialAd != null
    }

    /** Public: whether an interstitial is loaded and ready to show. */
    fun isInterstitialLoaded(): Boolean = isAdMobInterstitialLoaded()

    fun destroyAds() {
        mAdMobInterstitialAd = null
        pendingLoadListeners.clear()
        isAdMobInterLoading = false
    }
}