package com.arfa_zuha.phonecleaner.ms321.analytics

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.SystemClock
import android.util.Log
import androidx.core.content.ContextCompat
import com.arfa_zuha.phonecleaner.ms321.data.AppUsageRepository
import com.google.firebase.analytics.FirebaseAnalytics

/**
 * Single entry point for all Google Analytics (Firebase) tracking.
 *
 * Funnel the events below describe, in order:
 *   first_open (auto) -> splash_start -> consent_result -> splash_ad_result -> splash_complete
 *   -> onboarding_step_view (xN) / onboarding_skip -> onboarding_complete
 *   -> paywall_view -> paywall_cta_tap -> subscription_purchase_success | _cancel | _fail
 *      (or paywall_close)
 *   -> screen_view (dashboard, features) -> permission_request -> permission_granted
 *   -> duplicate_scan_complete -> clean_action_completed  (the core "value" moment)
 *
 * Names and parameter keys are constants so every call site stays consistent with the
 * GA4 custom definitions (see the tracking plan in docs/analytics-tracking-plan.md).
 */
object AnalyticsHelper {
    private const val TAG = "AnalyticsHelper"
    private const val STATE_PREFS = "analytics_state"

    // ── Event names (GA4: snake_case, <= 40 chars) ─────────────────────────────
    object Event {
        const val SPLASH_START = "splash_start"
        const val CONSENT_RESULT = "consent_result"
        const val SPLASH_AD_RESULT = "splash_ad_result"
        const val SPLASH_COMPLETE = "splash_complete"
        const val ONBOARDING_STEP_VIEW = "onboarding_step_view"
        const val ONBOARDING_SKIP = "onboarding_skip"
        const val ONBOARDING_COMPLETE = "onboarding_complete"
        const val PAYWALL_VIEW = "paywall_view"
        const val PAYWALL_CTA_TAP = "paywall_cta_tap"
        const val PAYWALL_RESTORE_TAP = "paywall_restore_tap"
        const val PAYWALL_CLOSE = "paywall_close"
        const val SUBSCRIPTION_SUCCESS = "subscription_purchase_success"
        const val SUBSCRIPTION_CANCEL = "subscription_purchase_cancel"
        const val SUBSCRIPTION_FAIL = "subscription_purchase_fail"
        const val PERMISSION_REQUEST = "permission_request"
        const val PERMISSION_GRANTED = "permission_granted"
        const val DUPLICATE_SCAN_COMPLETE = "duplicate_scan_complete"
        const val CLEAN_ACTION_COMPLETED = "clean_action_completed"
    }

    // ── Parameter keys (register these as GA4 custom dimensions / metrics) ────
    object Param {
        const val CAN_REQUEST_ADS = "can_request_ads"
        const val TIMED_OUT = "timed_out"
        const val AD_SHOWN = "ad_shown"
        const val DURATION_MS = "duration_ms"
        const val STEP = "step"
        const val TOTAL_STEPS = "total_steps"
        const val SKIPPED = "skipped"
        const val SOURCE = "source"
        const val HAS_TRIAL = "has_trial"
        const val PRICE_LOADED = "price_loaded"
        const val PLAN_ID = "plan_id"
        const val SECONDS_ON_SCREEN = "seconds_on_screen"
        const val ERROR = "error"
        const val PERMISSION = "permission"
        const val CATEGORY = "category"
        const val GROUPS_FOUND = "groups_found"
        const val ACTION_TYPE = "action_type"
        const val SIZE_FREED_BYTES = "size_freed_bytes"
        const val ITEM_COUNT = "item_count"
    }

    // ── User properties (register as user-scoped custom dimensions) ───────────
    object UserProp {
        const val IS_PREMIUM = "is_premium"
        const val STORAGE_ACCESS = "storage_access"
        const val USAGE_ACCESS = "usage_access"
    }

    // ── Values ─────────────────────────────────────────────────────────────────
    object Source {
        const val ONBOARDING = "onboarding"
        const val DRAWER = "drawer"
        const val DASHBOARD = "dashboard"
    }

    object Permission {
        const val ALL_FILES = "all_files_access"
        const val USAGE = "usage_access"
    }

    private var firebaseAnalytics: FirebaseAnalytics? = null
    private var appContext: Context? = null

    // Funnel timers (elapsedRealtime, survives clock changes)
    private var splashStartedAt = 0L
    private var paywallOpenedAt = 0L

    fun init(context: Context) {
        try {
            appContext = context.applicationContext
            firebaseAnalytics = FirebaseAnalytics.getInstance(context).apply {
                setAnalyticsCollectionEnabled(true)
            }
            Log.d(TAG, "Google Firebase Analytics initialized successfully!")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize Firebase Analytics: ${e.message}")
        }
    }

    fun logEvent(eventName: String, params: Bundle? = null) {
        try {
            firebaseAnalytics?.logEvent(eventName, params)
            Log.d(TAG, "Event logged: $eventName ${params ?: ""}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to log event '$eventName': ${e.message}")
        }
    }

    private fun setUserProperty(name: String, value: String) {
        try {
            firebaseAnalytics?.setUserProperty(name, value)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set user property '$name': ${e.message}")
        }
    }

    /** Booleans are sent as "true"/"false" strings so they read cleanly as GA4 dimensions. */
    private fun Boolean.asParam() = if (this) "true" else "false"

    fun logScreenView(screenName: String) {
        val bundle = Bundle().apply {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, screenName)
        }
        logEvent(FirebaseAnalytics.Event.SCREEN_VIEW, bundle)
    }

    // ── 1. Splash & consent ───────────────────────────────────────────────────

    fun logSplashStart() {
        splashStartedAt = SystemClock.elapsedRealtime()
        logScreenView("splash")
        logEvent(Event.SPLASH_START)
    }

    fun logConsentResult(canRequestAds: Boolean, timedOut: Boolean) {
        logEvent(Event.CONSENT_RESULT, Bundle().apply {
            putString(Param.CAN_REQUEST_ADS, canRequestAds.asParam())
            putString(Param.TIMED_OUT, timedOut.asParam())
        })
    }

    /** [adShown]: "interstitial", "app_open" or "none". */
    fun logSplashAdResult(adShown: String) {
        logEvent(Event.SPLASH_AD_RESULT, Bundle().apply {
            putString(Param.AD_SHOWN, adShown)
        })
    }

    fun logSplashComplete() {
        val duration = if (splashStartedAt > 0) SystemClock.elapsedRealtime() - splashStartedAt else 0L
        logEvent(Event.SPLASH_COMPLETE, Bundle().apply {
            putLong(Param.DURATION_MS, duration)
        })
    }

    // ── 2. Onboarding ─────────────────────────────────────────────────────────

    /** [step] is 1-based. */
    fun logOnboardingStepView(step: Int, totalSteps: Int) {
        if (step == 1) logScreenView("onboarding")
        logEvent(Event.ONBOARDING_STEP_VIEW, Bundle().apply {
            putLong(Param.STEP, step.toLong())
            putLong(Param.TOTAL_STEPS, totalSteps.toLong())
        })
    }

    fun logOnboardingSkip(step: Int) {
        logEvent(Event.ONBOARDING_SKIP, Bundle().apply {
            putLong(Param.STEP, step.toLong())
        })
    }

    fun logOnboardingComplete(skipped: Boolean) {
        logEvent(Event.ONBOARDING_COMPLETE, Bundle().apply {
            putString(Param.SKIPPED, skipped.asParam())
        })
    }

    // ── 3. Paywall & subscription ─────────────────────────────────────────────

    // Where the current paywall was opened from; attached to purchase results too.
    private var paywallSource: String = Source.DASHBOARD

    fun logPaywallView(source: String, hasTrial: Boolean, priceLoaded: Boolean) {
        paywallSource = source
        paywallOpenedAt = SystemClock.elapsedRealtime()
        logScreenView("paywall")
        logEvent(Event.PAYWALL_VIEW, Bundle().apply {
            putString(Param.SOURCE, source)
            putString(Param.HAS_TRIAL, hasTrial.asParam())
            putString(Param.PRICE_LOADED, priceLoaded.asParam())
        })
    }

    fun logPaywallCtaTap(hasTrial: Boolean, planId: String) {
        logEvent(Event.PAYWALL_CTA_TAP, Bundle().apply {
            putString(Param.SOURCE, paywallSource)
            putString(Param.HAS_TRIAL, hasTrial.asParam())
            putString(Param.PLAN_ID, planId)
        })
    }

    fun logPaywallRestoreTap() {
        logEvent(Event.PAYWALL_RESTORE_TAP, Bundle().apply {
            putString(Param.SOURCE, paywallSource)
        })
    }

    fun logPaywallClose() {
        val seconds = if (paywallOpenedAt > 0) (SystemClock.elapsedRealtime() - paywallOpenedAt) / 1000 else 0L
        logEvent(Event.PAYWALL_CLOSE, Bundle().apply {
            putString(Param.SOURCE, paywallSource)
            putLong(Param.SECONDS_ON_SCREEN, seconds)
        })
    }

    fun logSubscriptionSuccess(planId: String, hasTrial: Boolean) {
        logEvent(Event.SUBSCRIPTION_SUCCESS, Bundle().apply {
            putString(Param.SOURCE, paywallSource)
            putString(Param.PLAN_ID, planId)
            putString(Param.HAS_TRIAL, hasTrial.asParam())
        })
    }

    fun logSubscriptionCancel() {
        logEvent(Event.SUBSCRIPTION_CANCEL, Bundle().apply {
            putString(Param.SOURCE, paywallSource)
        })
    }

    fun logSubscriptionFail(error: String) {
        logEvent(Event.SUBSCRIPTION_FAIL, Bundle().apply {
            putString(Param.SOURCE, paywallSource)
            putString(Param.ERROR, error)
        })
    }

    fun setPremium(isPremium: Boolean) = setUserProperty(UserProp.IS_PREMIUM, isPremium.asParam())

    // ── 4. Permissions ────────────────────────────────────────────────────────

    /** Call when the user is sent to a system settings screen to grant [permission]. */
    fun logPermissionRequest(permission: String, source: String) {
        logEvent(Event.PERMISSION_REQUEST, Bundle().apply {
            putString(Param.PERMISSION, permission)
            putString(Param.SOURCE, source)
        })
    }

    /**
     * Call from the host Activity's onResume. Permissions are granted in system Settings, so
     * the only reliable signal is a state change on return: logs permission_granted once per
     * newly granted permission and keeps the user properties current.
     */
    fun checkPermissionChanges(context: Context) {
        val prefs = context.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)
        val current = mapOf(
            Permission.ALL_FILES to hasAllFilesAccess(context),
            Permission.USAGE to AppUsageRepository.hasUsagePermission(context)
        )
        val editor = prefs.edit()
        current.forEach { (permission, granted) ->
            val key = "perm_$permission"
            val firstCheck = !prefs.contains(key)
            val wasGranted = prefs.getBoolean(key, false)
            // On the very first check we only record the baseline (it may predate tracking).
            if (granted && !wasGranted && !firstCheck) {
                logEvent(Event.PERMISSION_GRANTED, Bundle().apply {
                    putString(Param.PERMISSION, permission)
                })
            }
            editor.putBoolean(key, granted)
        }
        editor.apply()
        setUserProperty(UserProp.STORAGE_ACCESS, (current[Permission.ALL_FILES] == true).asParam())
        setUserProperty(UserProp.USAGE_ACCESS, (current[Permission.USAGE] == true).asParam())
    }

    private fun hasAllFilesAccess(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) ==
                PackageManager.PERMISSION_GRANTED
        }

    // ── 5. Core value actions ─────────────────────────────────────────────────

    fun logDuplicateScanComplete(category: String, groupsFound: Int, durationMs: Long) {
        logEvent(Event.DUPLICATE_SCAN_COMPLETE, Bundle().apply {
            putString(Param.CATEGORY, category)
            putLong(Param.GROUPS_FOUND, groupsFound.toLong())
            putLong(Param.DURATION_MS, durationMs)
        })
    }

    /**
     * The "value delivered" moment. [actionType]: "junk_clean", "duplicate_delete",
     * "compress_picture" / "compress_video" / "compress_audio" / "compress_file".
     */
    fun logCleanAction(actionType: String, sizeFreedBytes: Long = 0, itemCount: Int = 0) {
        logEvent(Event.CLEAN_ACTION_COMPLETED, Bundle().apply {
            putString(Param.ACTION_TYPE, actionType)
            putLong(Param.SIZE_FREED_BYTES, sizeFreedBytes)
            putLong(Param.ITEM_COUNT, itemCount.toLong())
        })
    }
}
