package com.arfa_zuha.phonecleaner.ms321.ads.appOpen.application

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.arfa_zuha.phonecleaner.ms321.ads.manager.InternetManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils
import com.arfa_zuha.phonecleaner.ms321.utils.Constants.TAG_ADS
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAd
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import java.util.Date

class AppOpenAdManager(private val application: Application, private val internetManager: InternetManager, private val sharedPreferenceUtils: SharedPreferenceUtils) : Application.ActivityLifecycleCallbacks {

    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentActivity: Activity? = null
    private var appOpenAd: AppOpenAd? = null

    private var loadTime = 0L

    private var isInterGoingToShow = false
    private var isLoadingAd = false
    private var isShowingAd = false
    var isSplash = true

    /* --------------------------------------- Manage --------------------------------------- */

    private val defaultLifecycleObserver = object : DefaultLifecycleObserver {
        override fun onStart(owner: LifecycleOwner) {
            super.onStart(owner)
            Log.d(TAG_ADS, "AppOpen -> defaultLifecycleObserver: onStart: Called")
            mainHandler.post { showAppOpen() }
        }
    }

    init {
        Log.d(TAG_ADS, "AppOpen -> init: initializing")
        application.registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(defaultLifecycleObserver)
    }

    /* --------------------------------------- Activity LifeCycle --------------------------------------- */

    override fun onActivityStarted(activity: Activity) {
        Log.d(TAG_ADS, "AppOpen -> onActivityStarted: called")
        currentActivity = activity
    }

    override fun onActivityPaused(activity: Activity) {}
    override fun onActivityResumed(activity: Activity) {
        currentActivity = activity
    }
    override fun onActivityStopped(activity: Activity) {}
    override fun onActivityDestroyed(activity: Activity) {
        if (currentActivity == activity) {
            currentActivity = null
        }
    }
    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}

    /* --------------------------------------- Load & Show --------------------------------------- */

    private val appOpenId: String
        get() = sharedPreferenceUtils.resumeAppOpenAdId

    fun loadAppOpen() {

        if (isAdAvailable()) {
            Log.e(TAG_ADS, "AppOpen -> loadAppOpen: Ad already available")
            return
        }

        if (sharedPreferenceUtils.isAppPurchased) {
            Log.e(TAG_ADS, "AppOpen -> loadAppOpen: User has premium access")
            return
        }

        if (isLoadingAd) {
            Log.e(TAG_ADS, "AppOpen -> loadAppOpen: Ad is already getting load")
            return
        }

        if (appOpenId.trim().isEmpty()) {
            Log.e(TAG_ADS, "AppOpen -> loadAppOpen: Ad Id should not be empty: $appOpenId")
            return
        }

        if (sharedPreferenceUtils.appOpenResumeAd.not()) {
            Log.e(TAG_ADS, "AppOpen -> loadAppOpen: Remote Configuration: Ad is off")
            return
        }

        if (internetManager.isInternetConnected.not()) {
            Log.e(TAG_ADS, "AppOpen -> loadAppOpen: No Internet connection")
            return
        }

        if (!com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp.mobileAdsInitialized.get()) {
            Log.d(TAG_ADS, "AppOpen -> loadAppOpen: SDK not initialized yet, waiting for SDK init...")
            (application as? com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp)?.initializeMobileAdsSdk {
                mainHandler.post { loadAppOpen() }
            }
            return
        }

        isLoadingAd = true

        try {
            val request = AdRequest.Builder(appOpenId.trim()).build()
            AppOpenAd.load(request, object : AdLoadCallback<AppOpenAd> {
                override fun onAdLoaded(ad: AppOpenAd) {
                    mainHandler.post {
                        Log.i(TAG_ADS, "AppOpen -> loadAppOpen: onAdLoaded: loaded")
                        appOpenAd = ad
                        loadTime = Date().time
                        isLoadingAd = false
                    }
                }

                override fun onAdFailedToLoad(loadAppOpenError: LoadAdError) {
                    mainHandler.post {
                        Log.e(TAG_ADS, "AppOpen -> loadAppOpen: onAdFailedToLoad: ${loadAppOpenError.message}")
                        isLoadingAd = false
                    }
                }
            })
        } catch (e: Exception) {
            Log.e(TAG_ADS, "AppOpen -> loadAppOpen: Exception calling AppOpenAd.load", e)
            isLoadingAd = false
        }
    }

    fun showAppOpen() {
        Log.d(TAG_ADS, "AppOpen -> showAppOpen: called")
        // If the app open ad is already showing, do not show the ad again.
        if (isShowingAd) {
            Log.e(TAG_ADS, "AppOpen -> showAppOpen: Ad is already showing")
            return
        }

        if (isInterGoingToShow) {
            Log.e(TAG_ADS, "AppOpen -> showAppOpen: Can't show ad, interstitial is about to show")
            return
        }

        if (sharedPreferenceUtils.isAppPurchased) {
            Log.e(TAG_ADS, "AppOpen -> showAppOpen: Premium User")
            return
        }

        if (sharedPreferenceUtils.appOpenResumeAd.not()) {
            Log.e(TAG_ADS, "AppOpen -> showAppOpen: Remote Configuration: Ad is off")
            return
        }

        val activity = currentActivity
        if (activity == null) {
            Log.e(TAG_ADS, "AppOpen -> showAppOpen: CurrentActivity is Null")
            return
        }

        if (isAdActivity(activity)) {
            Log.e(TAG_ADS, "AppOpen -> showAppOpen: Another Ad is showing")
            return
        }

        if (isSplash) {
            Log.e(TAG_ADS, "AppOpen -> showAppOpen: Cannot show on Splash")
            return
        }

        if (!isAdAvailable()) {
            Log.e(TAG_ADS, "AppOpen -> showAppOpen: Ad is not available")
            appOpenAd = null
            loadAppOpen()
            return
        }

        appOpenAd?.adEventCallback = object : AppOpenAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                mainHandler.post {
                    Log.d(TAG_ADS, "AppOpen -> showAppOpen: onAdDismissedFullScreenContent: dismissed")
                    isShowingAd = false
                }
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                mainHandler.post {
                    Log.e(TAG_ADS, "AppOpen -> showAppOpen: onAdFailedToShowFullScreenContent: ${fullScreenContentError.message}")
                    isShowingAd = false
                }
            }

            override fun onAdShowedFullScreenContent() {
                mainHandler.post {
                    Log.d(TAG_ADS, "AppOpen -> showAppOpen: onAdShowedFullScreenContent: shown")
                }
            }

            override fun onAdImpression() {
                mainHandler.post {
                    Log.v(TAG_ADS, "AppOpen -> showAppOpen: onAdImpression: called")
                    appOpenAd = null
                    loadAppOpen()
                }
            }
        }
        isShowingAd = true
        activity.runOnUiThread {
            appOpenAd?.show(activity)
        }
    }

    private fun isAdAvailable() = appOpenAd != null && !wasAdExpired()

    private fun wasAdExpired(): Boolean {
        val dateDifference: Long = Date().time - loadTime
        val numMilliSecondsPerHour: Long = 3600000
        val isExpired = dateDifference > numMilliSecondsPerHour * 4
        if (isExpired) {
            Log.e(TAG_ADS, "AppOpen -> isAdAvailable: wasAdExpired: Ad is expired!")
            appOpenAd = null
        }
        return isExpired
    }

    private fun isAdActivity(currentActivity: Activity?): Boolean {
        if (currentActivity == null) return false
        val className = currentActivity.javaClass.name
        return className.contains("AdActivity") || isPangleAdActivity(currentActivity) || isMintegralAdActivity(currentActivity)
    }

    /**
     *  Uncomment following method for `Pangle Mediation`
     */
    private fun isPangleAdActivity(currentActivity: Activity?): Boolean {
        return false
    }

    /**
     *  Uncomment following method for `Mintegral Mediation`
     */
    private fun isMintegralAdActivity(currentActivity: Activity?): Boolean {
        return false
    }

    fun resetAppOpen() {
        currentActivity = null
        isSplash = true
    }

    fun destroyAppOpen() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(defaultLifecycleObserver)
        application.unregisterActivityLifecycleCallbacks(this)
        currentActivity = null
        appOpenAd = null
        isSplash = true
        Log.e(TAG_ADS, "AppOpen -> destroyed ad")
    }

    // Expose a control to block App Open when an interstitial is about to show
    fun setInterGoingToShow(isAboutToShow: Boolean) {
        isInterGoingToShow = isAboutToShow
    }
}