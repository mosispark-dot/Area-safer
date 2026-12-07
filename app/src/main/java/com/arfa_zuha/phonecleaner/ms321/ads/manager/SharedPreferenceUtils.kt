package com.arfa_zuha.phonecleaner.ms321.ads.manager

import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.arfa_zuha.phonecleaner.ms321.BuildConfig

/**
 * Persisted ad configuration, populated by [com.arfa_zuha.phonecleaner.ms321.ads.firebase.RemoteConfiguration].
 *
 * Only the placements AirDeck actually uses are kept:
 *   - App-Open: splash + resume
 *   - Interstitial: splash + onboarding
 *   - Banner: splash
 *   - Native: splash + home + settings + onboarding (size is remote-configurable)
 *
 * The app is AdMob-only, so there is no ad-network ("adType") key. Every id
 * falls back to the matching `BuildConfig.ADMOB_*` unit (test on debug,
 * production on release); every on/off flag defaults to off until Remote
 * Config turns it on.
 */
class SharedPreferenceUtils(
    val sharedPreferences: SharedPreferences
) {

    // ── Non-ad app state ──
    private val billingRequireKey = "isAppPurchased"
    private val firstLaunchKey = "showFirstScreen"
    private val languageCodeKey = "language_code"
    private val onboardingShownKey = "isOnboardingShown"

    var isOnboardingShown: Boolean
        get() = sharedPreferences.getBoolean(onboardingShownKey, false)
        set(value) = sharedPreferences.edit().putBoolean(onboardingShownKey, value).apply()

    // Single source of truth for premium status — persisted in prefs AND
    // Compose-observable. Backing state is seeded from the persisted value so
    // it's correct app-wide on cold start (before the billing client
    // reconnects); the setter (called by AirDeckBilling.syncPremiumStatus)
    // writes both the pref and the state. Imperative ad-gating callers get a
    // plain Boolean; any @Composable reading it recomposes when it flips
    // (e.g. the crown icon hides the instant a purchase completes).
    private var isAppPurchasedState by mutableStateOf(
        sharedPreferences.getBoolean(billingRequireKey, false)
    )

    var isAppPurchased: Boolean
        get() = isAppPurchasedState
        set(value) {
            isAppPurchasedState = value
            sharedPreferences.edit().putBoolean(billingRequireKey, value).apply()
        }

    var appLanguage: String
        get() = sharedPreferences.getString(languageCodeKey, "en") ?: "en"
        set(value) = sharedPreferences.edit().putString(languageCodeKey, value).apply()

    var firstLaunch: Boolean
        get() = sharedPreferences.getBoolean(firstLaunchKey, true)
        set(value) = sharedPreferences.edit().putBoolean(firstLaunchKey, value).apply()

    // ── Remote Config key names (must match the console JSON) ──
    // App Open
    val appOpenKey = "isAppOpenOn"
    val resumeAppOpenAdIdKey = "appopen_onresume"
    val appOpenSplashKey = "isSplashAppOpenOn"
    val appOpenSplashAdIdKey = "appopen_splash"
    // Interstitial
    val interSplashKey = "isSplashInterOn"
    val interSplashAdIdKey = "splash_inter"
    val interOnboardingKey = "isOnboardingInterOn"
    val interOnboardingAdIdKey = "onboarding_inter"
    val interHomeKey = "isHomeInterOn"
    val interHomeAdIdKey = "home_inter"
    val interHomeClickCountKey = "home_inter_click_count"
    val interInAppKey = "isInAppInterOn"
    val interInAppAdIdKey = "inapp_inter"
    // Banner
    val bannerSplashKey = "isbannerSplashOn"
    val bannerSplashAdIdKey = "splash_banner"
    val bannerHomeKey = "isHomeBannerOn"
    val bannerHomeAdIdKey = "home_banner"
    val bannerHomeTypeKey = "home_banner_type"
    val bannerMediaKey = "isMediaBannerOn"
    val bannerMediaAdIdKey = "media_banner"
    val bannerMediaTypeKey = "media_banner_type"
    // Native
    val nativeSplashKey = "isSplashNativeOn"
    val nativeSplashAdIdKey = "splash_native"
    val nativeHomeKey = "isHomeNativeOn"
    val nativeHomeAdIdKey = "home_native"
    val nativeSettingsKey = "isSettingsNativeOn"
    val nativeSettingsAdIdKey = "settings_native"
    val nativeOnboardingKey = "isOnboardingNativeOn"
    val nativeOnboardingAdIdKey = "onboarding_native"
    val nativeOnboardingTypeKey = "onboarding_native_type"

    // ── App Open ──
    var appOpenResumeAd: Boolean
        get() = sharedPreferences.getBoolean(appOpenKey, false)
        set(value) = sharedPreferences.edit().putBoolean(appOpenKey, value).apply()

    var resumeAppOpenAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_APPOPEN_RESUME else sharedPreferences.getString(resumeAppOpenAdIdKey, BuildConfig.ADMOB_APPOPEN_RESUME).orEmpty().ifBlank { BuildConfig.ADMOB_APPOPEN_RESUME }
        set(value) = sharedPreferences.edit().putString(resumeAppOpenAdIdKey, value).apply()

    var appOpenSplashAd: Boolean
        get() = sharedPreferences.getBoolean(appOpenSplashKey, false)
        set(value) = sharedPreferences.edit().putBoolean(appOpenSplashKey, value).apply()

    var splashOpenAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_APPOPEN_SPLASH else sharedPreferences.getString(appOpenSplashAdIdKey, BuildConfig.ADMOB_APPOPEN_SPLASH).orEmpty().ifBlank { BuildConfig.ADMOB_APPOPEN_SPLASH }
        set(value) = sharedPreferences.edit().putString(appOpenSplashAdIdKey, value).apply()

    // ── Interstitial (splash) ──
    var interSplash: Boolean
        get() = sharedPreferences.getBoolean(interSplashKey, false)
        set(value) = sharedPreferences.edit().putBoolean(interSplashKey, value).apply()

    var interSplashAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_INTER_SPLASH else sharedPreferences.getString(interSplashAdIdKey, BuildConfig.ADMOB_INTER_SPLASH).orEmpty().ifBlank { BuildConfig.ADMOB_INTER_SPLASH }
        set(value) = sharedPreferences.edit().putString(interSplashAdIdKey, value).apply()

    // ── Interstitial (onboarding / Get Started) ──
    var interOnboarding: Boolean
        get() = sharedPreferences.getBoolean(interOnboardingKey, false)
        set(value) = sharedPreferences.edit().putBoolean(interOnboardingKey, value).apply()

    var interOnboardingAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_INTER_ONBOARDING else sharedPreferences.getString(interOnboardingAdIdKey, BuildConfig.ADMOB_INTER_ONBOARDING).orEmpty().ifBlank { BuildConfig.ADMOB_INTER_ONBOARDING }
        set(value) = sharedPreferences.edit().putString(interOnboardingAdIdKey, value).apply()

    // ── Interstitial (home — every Nth tool-card tap) ──
    var interHome: Boolean
        get() = sharedPreferences.getBoolean(interHomeKey, false)
        set(value) = sharedPreferences.edit().putBoolean(interHomeKey, value).apply()

    var interHomeAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_INTER_HOME else sharedPreferences.getString(interHomeAdIdKey, BuildConfig.ADMOB_INTER_HOME).orEmpty().ifBlank { BuildConfig.ADMOB_INTER_HOME }
        set(value) = sharedPreferences.edit().putString(interHomeAdIdKey, value).apply()

    /** Show the ad on every Nth tool-card tap; remote-configured, defaults to 3, floored at 1. */
    var interHomeClickCount: Int
        get() = sharedPreferences.getInt(interHomeClickCountKey, 3).coerceAtLeast(1)
        set(value) = sharedPreferences.edit().putInt(interHomeClickCountKey, value).apply()

    /** Local running tally of tool-card taps (not remote-configured) — persisted so the Nth-click cadence survives process restarts. */
    var interHomeClickTally: Int
        get() = sharedPreferences.getInt("home_inter_click_tally", 0)
        set(value) = sharedPreferences.edit().putInt("home_inter_click_tally", value).apply()

    // ── Interstitial (inapp cross button) ──
    var interInApp: Boolean
        get() = sharedPreferences.getBoolean(interInAppKey, false)
        set(value) = sharedPreferences.edit().putBoolean(interInAppKey, value).apply()

    var interInAppAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_INTER_INAPP else sharedPreferences.getString(interInAppAdIdKey, BuildConfig.ADMOB_INTER_INAPP).orEmpty().ifBlank { BuildConfig.ADMOB_INTER_INAPP }
        set(value) = sharedPreferences.edit().putString(interInAppAdIdKey, value).apply()

    // ── Banner (splash) ──
    var bannerSplash: Boolean
        get() = sharedPreferences.getBoolean(bannerSplashKey, false)
        set(value) = sharedPreferences.edit().putBoolean(bannerSplashKey, value).apply()

    var bannerSplashAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_BANNER_SPLASH else sharedPreferences.getString(bannerSplashAdIdKey, BuildConfig.ADMOB_BANNER_SPLASH).orEmpty().ifBlank { BuildConfig.ADMOB_BANNER_SPLASH }
        set(value) = sharedPreferences.edit().putString(bannerSplashAdIdKey, value).apply()

    // ── Banner (home) ──
    var bannerHome: Boolean
        get() = sharedPreferences.getBoolean(bannerHomeKey, false)
        set(value) = sharedPreferences.edit().putBoolean(bannerHomeKey, value).apply()

    var bannerHomeAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_BANNER_HOME else sharedPreferences.getString(bannerHomeAdIdKey, BuildConfig.ADMOB_BANNER_HOME).orEmpty().ifBlank { BuildConfig.ADMOB_BANNER_HOME }
        set(value) = sharedPreferences.edit().putString(bannerHomeAdIdKey, value).apply()

    /** "ADAPTIVE", "COLLAPSIBLE_TOP", "COLLAPSIBLE_BOTTOM" or "MEDIUM_RECTANGLE" (case-insensitive); defaults to ADAPTIVE when unset. */
    var bannerHomeType: String
        get() = sharedPreferences.getString(bannerHomeTypeKey, "ADAPTIVE") ?: "ADAPTIVE"
        set(value) = sharedPreferences.edit().putString(bannerHomeTypeKey, value).apply()

    // ── Banner (media remote) ──
    var bannerMedia: Boolean
        get() = sharedPreferences.getBoolean(bannerMediaKey, false)
        set(value) = sharedPreferences.edit().putBoolean(bannerMediaKey, value).apply()

    var bannerMediaAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_BANNER_MEDIA else sharedPreferences.getString(bannerMediaAdIdKey, BuildConfig.ADMOB_BANNER_MEDIA).orEmpty().ifBlank { BuildConfig.ADMOB_BANNER_MEDIA }
        set(value) = sharedPreferences.edit().putString(bannerMediaAdIdKey, value).apply()

    /** "ADAPTIVE", "COLLAPSIBLE_TOP", "COLLAPSIBLE_BOTTOM" or "MEDIUM_RECTANGLE" (case-insensitive); defaults to ADAPTIVE when unset. */
    var bannerMediaType: String
        get() = sharedPreferences.getString(bannerMediaTypeKey, "ADAPTIVE") ?: "ADAPTIVE"
        set(value) = sharedPreferences.edit().putString(bannerMediaTypeKey, value).apply()

    // ── Native ──
    var nativeSplash: Boolean
        get() = sharedPreferences.getBoolean(nativeSplashKey, false)
        set(value) = sharedPreferences.edit().putBoolean(nativeSplashKey, value).apply()

    var nativeSplashAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_NATIVE_SPLASH else sharedPreferences.getString(nativeSplashAdIdKey, BuildConfig.ADMOB_NATIVE_SPLASH).orEmpty().ifBlank { BuildConfig.ADMOB_NATIVE_SPLASH }
        set(value) = sharedPreferences.edit().putString(nativeSplashAdIdKey, value).apply()

    var nativeHome: Boolean
        get() = sharedPreferences.getBoolean(nativeHomeKey, false)
        set(value) = sharedPreferences.edit().putBoolean(nativeHomeKey, value).apply()

    var nativeHomeAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_NATIVE_HOME else sharedPreferences.getString(nativeHomeAdIdKey, BuildConfig.ADMOB_NATIVE_HOME).orEmpty().ifBlank { BuildConfig.ADMOB_NATIVE_HOME }
        set(value) = sharedPreferences.edit().putString(nativeHomeAdIdKey, value).apply()

    var nativeSettings: Boolean
        get() = sharedPreferences.getBoolean(nativeSettingsKey, false)
        set(value) = sharedPreferences.edit().putBoolean(nativeSettingsKey, value).apply()

    var nativeSettingsAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_NATIVE_SETTINGS else sharedPreferences.getString(nativeSettingsAdIdKey, BuildConfig.ADMOB_NATIVE_SETTINGS).orEmpty().ifBlank { BuildConfig.ADMOB_NATIVE_SETTINGS }
        set(value) = sharedPreferences.edit().putString(nativeSettingsAdIdKey, value).apply()

    var nativeOnboarding: Boolean
        get() = sharedPreferences.getBoolean(nativeOnboardingKey, false)
        set(value) = sharedPreferences.edit().putBoolean(nativeOnboardingKey, value).apply()

    var nativeOnboardingAdId: String
        get() = if (BuildConfig.DEBUG) BuildConfig.ADMOB_NATIVE_ONBOARDING else sharedPreferences.getString(nativeOnboardingAdIdKey, BuildConfig.ADMOB_NATIVE_ONBOARDING).orEmpty().ifBlank { BuildConfig.ADMOB_NATIVE_ONBOARDING }
        set(value) = sharedPreferences.edit().putString(nativeOnboardingAdIdKey, value).apply()

    /** "SMALL" or "LARGE" (case-insensitive); defaults to SMALL when unset. */
    var nativeOnboardingType: String
        get() = sharedPreferences.getString(nativeOnboardingTypeKey, "SMALL") ?: "SMALL"
        set(value) = sharedPreferences.edit().putString(nativeOnboardingTypeKey, value).apply()
}
