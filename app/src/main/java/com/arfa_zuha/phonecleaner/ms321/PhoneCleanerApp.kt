package com.arfa_zuha.phonecleaner.ms321

import android.app.Application
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.arfa_zuha.phonecleaner.ms321.di.DIComponent
import com.arfa_zuha.phonecleaner.ms321.di.KoinModules
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.ump.UserMessagingPlatform
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin
import java.util.concurrent.atomic.AtomicBoolean

class PhoneCleanerApp : Application(), DefaultLifecycleObserver {

    companion object {
        private const val TAG = "PhoneCleanerApp"
        val mobileAdsInitialized = AtomicBoolean(false)
        private val isInitializing = AtomicBoolean(false)
        // Callers that asked for init while it was in flight; run on completion.
        private val pendingCallbacks = mutableListOf<() -> Unit>()
    }

    /**
     * Single gate for starting the Mobile Ads SDK. Every ad loader routes through here, so
     * refusing when UMP says ads can't be requested keeps any ad request from going out before
     * consent. canRequestAds() persists across launches; the splash refreshes it each start.
     */
    fun initializeMobileAdsSdk(onComplete: (() -> Unit)? = null) {
        if (mobileAdsInitialized.get()) {
            onComplete?.invoke()
            return
        }

        if (!UserMessagingPlatform.getConsentInformation(this).canRequestAds()) {
            Log.d(TAG, "UMP consent not obtained yet -> not initializing MobileAds")
            return
        }

        // Queue the caller; every queued callback runs once, when init really completes.
        synchronized(pendingCallbacks) {
            if (mobileAdsInitialized.get()) {
                // Completed between the first check and taking the lock.
                onComplete?.invoke()
                return
            }
            onComplete?.let { pendingCallbacks.add(it) }
            if (!isInitializing.compareAndSet(false, true)) {
                return // init already in flight; our callback is queued
            }
        }

        Thread({
            try {
                Log.d(TAG, "Initializing Google Mobile Ads Next-Gen SDK...")
                val initConfig = InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID).build()
                MobileAds.initialize(this, initConfig) {
                    // Only here is the SDK ready: mark it and release everyone waiting.
                    Log.i(TAG, "Google Mobile Ads SDK initialization complete")
                    finishInit(success = true)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error initializing MobileAds SDK", e)
                finishInit(success = false)
            }
        }, "MobileAdsInit").start()
    }

    private fun finishInit(success: Boolean) {
        val callbacks: List<() -> Unit>
        synchronized(pendingCallbacks) {
            mobileAdsInitialized.set(success)
            isInitializing.set(false)
            callbacks = if (success) pendingCallbacks.toList() else emptyList()
            // On failure drop the waiters: their next load attempt retries init.
            pendingCallbacks.clear()
        }
        callbacks.forEach { cb ->
            try { cb() } catch (e: Exception) { Log.e(TAG, "MobileAds init callback failed", e) }
        }
    }

    override fun onCreate() {
        super<Application>.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)

        startKoin {
            androidContext(this@PhoneCleanerApp)
            modules(KoinModules().modulesList)
        }

        // MobileAds is NOT started here: SplashActivity starts it once UMP consent allows ads.

        // Eagerly resolve the resume App-Open manager so it self-registers
        // with ProcessLifecycleOwner
        DIComponent().appOpenAdManager

        // Initialize Google Analytics (Firebase)
        try {
            com.arfa_zuha.phonecleaner.ms321.analytics.AnalyticsHelper.init(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Initialize FunSol Billing
        try {
            DIComponent().billingManager
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        super<DefaultLifecycleObserver>.onStart(owner)
        // Only resumes the SDK if consent was already given (gated inside the call).
        initializeMobileAdsSdk()
    }
}
