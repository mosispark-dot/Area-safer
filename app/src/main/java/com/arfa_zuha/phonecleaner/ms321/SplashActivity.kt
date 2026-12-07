package com.arfa_zuha.phonecleaner.ms321

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.arfa_zuha.phonecleaner.ms321.analytics.AnalyticsHelper
import com.arfa_zuha.phonecleaner.ms321.di.DIComponent
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.callbacks.AppOpenOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.callbacks.AppOpenOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.enums.AppOpenAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.cmp.ConsentController
import com.arfa_zuha.phonecleaner.ms321.ads.cmp.callback.ConsentCallback
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.enums.InterAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.enums.NativeAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.ui.AdNativeSmallView
import com.google.android.libraries.ads.mobile.sdk.banner.AdView

/**
 * Splash orchestration (AdMob Next-Gen SDK):
 *
 *   1. Fetch Firebase Remote Config (fills SharedPreferenceUtils).
 *   2. Gather UMP consent via [ConsentController] — no ad is requested first.
 *   3. In parallel, load the splash placements — App-Open, Interstitial,
 *      Native, Banner.
 *   4. Show the splash Interstitial if ready, else the splash App-Open, else
 *      navigate straight to [MainActivity].
 */
class SplashActivity : AppCompatActivity() {

    private companion object {
        const val TAG = "SplashActivity"
        const val REMOTE_TIMEOUT_MS = 6_000L
        const val CONSENT_TIMEOUT_MS = 25_000L
        // Fallback: if no full-screen ad loads within this cap, show whatever is ready or navigate.
        const val AD_TIMEOUT_MS = 8_000L
        // Delay after a native/banner impression before showing the full-screen ad so user sees it.
        const val IMPRESSION_DELAY_MS = 1_500L
        // Debug-only test-device hash for the UMP form (empty = auto on emulator).
        const val CONSENT_TEST_DEVICE = ""
    }

    private val diComponent by lazy { DIComponent() }
    private val handler = Handler(Looper.getMainLooper())
    private var consentController: ConsentController? = null
    private val bannerAdView by lazy { AdView(this) }

    private lateinit var nativeContainer: FrameLayout
    private lateinit var bannerContainer: FrameLayout

    /** Material3-themed context so the View-based native layout can inflate. */
    private val adThemedContext by lazy { ContextThemeWrapper(this, R.style.Theme_PhoneCleaner_Ads) }

    // One-shot guards & states
    private var consentStarted = false
    private var consentResolved = false
    private var adFlowStarted = false
    private var isFullScreenAdLoaded = false
    private var hasBottomAdRendered = false
    private var impressionScheduled = false
    private var impressionDelayPassed = false
    private var decisionMade = false
    private var navigated = false
    // Which full-screen splash ad was shown, for analytics: "interstitial", "app_open" or "none".
    private var splashAdShown = "none"

    // Placement requests still awaiting their first load callback.
    private var interPending = false
    private var appOpenPending = false
    private var nativePending = false
    private var bannerPending = false

    private var consentTimeoutRunnable: Runnable? = null
    private var adTimeoutRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
        )
        setContentView(R.layout.activity_splash)
        AnalyticsHelper.logSplashStart()

        nativeContainer = findViewById(R.id.nativeContainer)
        bannerContainer = findViewById(R.id.bannerContainer)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        // Billing is bound to MainActivity only. The splash needs just the premium flag, which
        // FunsolBillingManager.isPremium seeds from the persisted SharedPreferenceUtils value.

        // 1) Remote config, then consent (with a safety net if fetch hangs).
        val remoteTimeout = Runnable {
            Log.d(TAG, "Remote config timeout fired -> starting consent")
            startConsent()
        }
        handler.postDelayed(remoteTimeout, REMOTE_TIMEOUT_MS)
        diComponent.remoteConfiguration.checkRemoteConfig {
            handler.removeCallbacks(remoteTimeout)
            startConsent()
        }
    }

    // 2) Consent
    private fun startConsent() {
        if (consentStarted || isFinishing || isDestroyed) return
        consentStarted = true

        val timeoutRunnable = Runnable {
            Log.w(TAG, "Consent timeout fallback fired")
            onConsentResolved(canRequestAdsFallback(), timedOut = true)
        }
        consentTimeoutRunnable = timeoutRunnable
        handler.postDelayed(timeoutRunnable, CONSENT_TIMEOUT_MS)

        consentController = ConsentController(this).also { controller ->
            controller.initConsent(CONSENT_TEST_DEVICE, object : ConsentCallback {
                override fun onConsentFormLoaded() {
                    // Consent form is loaded/showing: cancel timeout so user can interact!
                    Log.d(TAG, "Consent form loaded/showing -> cancelling consent timeout")
                    consentTimeoutRunnable?.let { handler.removeCallbacks(it) }
                }

                override fun onAdsLoad(canRequestAd: Boolean) {
                    Log.d(TAG, "Consent onAdsLoad: canRequestAd = $canRequestAd")
                    consentTimeoutRunnable?.let { handler.removeCallbacks(it) }
                    onConsentResolved(canRequestAd)
                }
            })
        }
    }

    private fun canRequestAdsFallback(): Boolean = consentController?.canRequestAds ?: false

    private fun onConsentResolved(canRequestAds: Boolean, timedOut: Boolean = false) {
        if (consentResolved || isFinishing || isDestroyed) return
        consentResolved = true
        AnalyticsHelper.logConsentResult(canRequestAds, timedOut)
        consentTimeoutRunnable?.let { handler.removeCallbacks(it) }

        if (canRequestAds) {
            (application as? PhoneCleanerApp)?.initializeMobileAdsSdk()
        }
        startAdFlow(canRequestAds)
    }

    // 3) Load splash ads
    private fun startAdFlow(canRequestAds: Boolean) {
        if (adFlowStarted || isFinishing || isDestroyed) return
        adFlowStarted = true

        val isPremium = diComponent.sharedPreferenceUtils.isAppPurchased || diComponent.billingManager.isPremium.value
        if (!canRequestAds || isPremium) {
            Log.d(TAG, "Cannot request ads ($canRequestAds) or premium user ($isPremium) -> navigating")
            navigate()
            return
        }

        val prefs = diComponent.sharedPreferenceUtils
        if (!prefs.interSplash && !prefs.appOpenSplashAd && !prefs.nativeSplash && !prefs.bannerSplash) {
            Log.d(TAG, "No splash ad placements enabled -> navigating immediately")
            // Still warm up the resume App-Open for later backgrounding.
            diComponent.appOpenAdManager.loadAppOpen()
            navigate()
            return
        }

        // Safety-net timeout armed before loads, since a load may resolve synchronously.
        val adTimeout = Runnable {
            Log.d(TAG, "Splash ad timeout ($AD_TIMEOUT_MS ms) reached")
            tryShowFullScreenOrNavigate()
        }
        adTimeoutRunnable = adTimeout
        handler.postDelayed(adTimeout, AD_TIMEOUT_MS)

        loadAds()
    }

    private fun loadAds() {
        val prefs = diComponent.sharedPreferenceUtils

        // Mark every enabled placement pending BEFORE any request, so an early (synchronous)
        // failure can't conclude "nothing left to wait for" while later loads are unstarted.
        interPending = prefs.interSplash
        appOpenPending = prefs.appOpenSplashAd
        nativePending = prefs.nativeSplash
        bannerPending = prefs.bannerSplash

        // 1. Interstitial (splash)
        if (prefs.interSplash) {
            Log.d(TAG, "Requesting Splash Interstitial ad...")
            diComponent.interstitialAdsConfig.loadInterstitialAd(
                InterAdKey.SplashInter,
                object : InterstitialOnLoadCallBack {
                    override fun onResponse(successfullyLoaded: Boolean) {
                        Log.d(TAG, "Splash Interstitial load callback: $successfullyLoaded")
                        interPending = false
                        if (successfullyLoaded) isFullScreenAdLoaded = true
                        checkShowConditions()
                    }
                }
            )
        }

        // 2. App-Open (splash)
        if (prefs.appOpenSplashAd) {
            Log.d(TAG, "Requesting Splash AppOpen ad...")
            diComponent.appOpenAdsConfig.loadAppOpenAd(
                AppOpenAdKey.SPLASH,
                object : AppOpenOnLoadCallBack {
                    override fun onResponse(successfullyLoaded: Boolean, errorMessage: String?) {
                        Log.d(TAG, "Splash AppOpen load callback: $successfullyLoaded ($errorMessage)")
                        appOpenPending = false
                        if (successfullyLoaded) isFullScreenAdLoaded = true
                        checkShowConditions()
                    }
                }
            )
        }

        // 3. Native (splash)
        if (prefs.nativeSplash) {
            Log.d(TAG, "Requesting Splash Native ad...")
            diComponent.useCaseNative.loadNativeAd(NativeAdKey.SPLASH) { item ->
                nativePending = false
                if (item != null) {
                    if (nativeContainer.childCount == 0) {
                        hasBottomAdRendered = true
                        val nativeView = AdNativeSmallView(adThemedContext)
                        nativeView.setNativeAd(item.nativeAd)
                        nativeContainer.removeAllViews()
                        nativeContainer.addView(nativeView)
                        nativeContainer.visibility = View.VISIBLE
                    }
                    if (item.impressionReceived) scheduleShowAfterImpression()
                } else {
                    nativeContainer.visibility = View.GONE
                    checkShowConditions()
                }
            }
        }

        // 4. Banner (splash)
        if (prefs.bannerSplash) {
            Log.d(TAG, "Requesting Splash Banner ad...")
            diComponent.useCaseBanner.loadBannerAd(bannerAdView, BannerAdKey.SPLASH) { item ->
                bannerPending = false
                if (item != null) {
                    if (bannerContainer.childCount == 0) {
                        hasBottomAdRendered = true
                        (item.adView.parent as? ViewGroup)?.removeView(item.adView)
                        bannerContainer.removeAllViews()
                        bannerContainer.addView(item.adView)
                        bannerContainer.visibility = View.VISIBLE
                    }
                    if (item.impressionReceived) scheduleShowAfterImpression()
                } else {
                    bannerContainer.visibility = View.GONE
                    checkShowConditions()
                }
            }
        }

        // Preload Resume AppOpen for when app is backgrounded later
        diComponent.appOpenAdManager.loadAppOpen()
    }

    private fun scheduleShowAfterImpression() {
        if (impressionScheduled || decisionMade) return
        impressionScheduled = true
        Log.d(TAG, "Bottom ad impression received -> waiting ${IMPRESSION_DELAY_MS}ms before full-screen check")
        handler.postDelayed({
            impressionDelayPassed = true
            checkShowConditions()
        }, IMPRESSION_DELAY_MS)
    }

    private fun checkShowConditions() {
        if (decisionMade || isFinishing || isDestroyed) return

        // If a bottom ad is visible and rendered, wait until impression delay has elapsed
        if (hasBottomAdRendered && !impressionDelayPassed) {
            return
        }

        if (isFullScreenAdLoaded || diComponent.interstitialAdsConfig.isInterstitialLoaded() || diComponent.appOpenAdsConfig.isAppOpenLoaded()) {
            showFullScreenAd()
            return
        }

        // A full-screen ad is still loading: wait for it (AD_TIMEOUT_MS caps the wait).
        if (interPending || appOpenPending) return

        // No full-screen ad will show. Leave as soon as nothing more is worth waiting for:
        //  - a bottom ad is on screen and has had its impression time (checked above), or
        //  - no bottom ad rendered and none is still loading.
        if (hasBottomAdRendered || (!nativePending && !bannerPending)) {
            Log.d(TAG, "No full-screen ad available and nothing pending -> navigating early")
            navigate()
        }
    }

    private fun tryShowFullScreenOrNavigate() {
        if (decisionMade || isFinishing || isDestroyed) return

        val prefs = diComponent.sharedPreferenceUtils
        if (prefs.interSplash && diComponent.interstitialAdsConfig.isInterstitialLoaded()) {
            showFullScreenAd()
        } else if (prefs.appOpenSplashAd && diComponent.appOpenAdsConfig.isAppOpenLoaded()) {
            showFullScreenAd()
        } else {
            Log.d(TAG, "No full-screen ad available to show -> navigating")
            navigate()
        }
    }

    private fun showFullScreenAd() {
        if (decisionMade) return
        decisionMade = true
        adTimeoutRunnable?.let { handler.removeCallbacks(it) }

        if (isFinishing || isDestroyed) return

        val isPremium = diComponent.sharedPreferenceUtils.isAppPurchased || diComponent.billingManager.isPremium.value
        if (isPremium) {
            navigate()
            return
        }

        val prefs = diComponent.sharedPreferenceUtils

        if (prefs.interSplash && diComponent.interstitialAdsConfig.isInterstitialLoaded()) {
            Log.i(TAG, "Showing Splash Interstitial ad")
            splashAdShown = "interstitial"
            diComponent.interstitialAdsConfig.showInterstitialAd(
                this,
                InterAdKey.SplashInter,
                object : InterstitialOnShowCallBack {
                    override fun onAdFailedToShow() = navigate()
                    override fun onAdDismissedFullScreenContent() = navigate()
                }
            )
            return
        }

        if (prefs.appOpenSplashAd && diComponent.appOpenAdsConfig.isAppOpenLoaded()) {
            Log.i(TAG, "Showing Splash AppOpen ad")
            splashAdShown = "app_open"
            diComponent.appOpenAdsConfig.showAppOpenAd(
                this,
                AppOpenAdKey.SPLASH,
                object : AppOpenOnShowCallBack {
                    override fun onAdFailedToShow() = navigate()
                    override fun onAdDismissedFullScreenContent() = navigate()
                }
            )
            return
        }

        navigate()
    }

    private fun navigate() {
        if (navigated) return
        navigated = true
        AnalyticsHelper.logSplashAdResult(splashAdShown)
        AnalyticsHelper.logSplashComplete()
        // Arm the resume App-Open now that the splash is done.
        diComponent.appOpenAdManager.isSplash = false
        if (isFinishing || isDestroyed) return
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    override fun onDestroy() {
        consentTimeoutRunnable?.let { handler.removeCallbacks(it) }
        adTimeoutRunnable?.let { handler.removeCallbacks(it) }
        handler.removeCallbacksAndMessages(null)
        diComponent.appOpenAdManager.isSplash = false
        try {
            diComponent.useCaseNative.destroyNative(NativeAdKey.SPLASH)
            diComponent.useCaseBanner.destroyBanner(BannerAdKey.SPLASH)
            bannerAdView.destroy()
        } catch (_: Exception) {}
        super.onDestroy()
    }
}
