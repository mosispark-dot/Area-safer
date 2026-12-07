package com.arfa_zuha.phonecleaner.ms321.ads.cmp

import android.app.Activity
import android.util.Log
import com.google.android.ump.ConsentDebugSettings
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentInformation.ConsentStatus
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.arfa_zuha.phonecleaner.ms321.BuildConfig
import com.arfa_zuha.phonecleaner.ms321.ads.cmp.callback.ConsentCallback
import com.arfa_zuha.phonecleaner.ms321.utils.Constants.TAG

class ConsentController(private val activity: Activity) {

    private var consentInformation: ConsentInformation? = null
    private var consentCallback: ConsentCallback? = null

    val canRequestAds: Boolean get() = consentInformation?.canRequestAds() == true

    fun initConsent(@Debug("Device Id is only use for DEBUG") deviceId: String, callback: ConsentCallback?) {
        this.consentCallback = callback

        val isDebug = BuildConfig.DEBUG

        val debugSettingsBuilder = ConsentDebugSettings.Builder(activity)
            .setDebugGeography(ConsentDebugSettings.DebugGeography.DEBUG_GEOGRAPHY_EEA)
        if (deviceId.isNotBlank()) {
            debugSettingsBuilder.addTestDeviceHashedId(deviceId)
        }
        val debugSettings = debugSettingsBuilder.build()

        val params = when (isDebug) {
            true -> ConsentRequestParameters.Builder().setConsentDebugSettings(debugSettings).build()
            false -> ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(false).build()
        }

        consentInformation = UserMessagingPlatform.getConsentInformation(activity).also { info ->
            if (isDebug) {
                Log.d(TAG, "Consent Form reset() in Debug")
                info.reset()
            }

            Log.d(TAG, "Consent ready for initialization")
            info.requestConsentInfoUpdate(activity, params, {
                Log.d(TAG, "Consent successfully initialized \n Is Consent Form Available: ${info.isConsentFormAvailable}")

                // Show Consent Logs
                when (info.consentStatus) {
                    ConsentStatus.REQUIRED -> Log.d(TAG, "consentStatus: REQUIRED")
                    ConsentStatus.NOT_REQUIRED -> Log.d(TAG, "consentStatus: NOT_REQUIRED")
                    ConsentStatus.OBTAINED -> Log.d(TAG, "consentStatus: OBTAINED")
                    ConsentStatus.UNKNOWN -> Log.d(TAG, "consentStatus: UNKNOWN")
                }

                // Show Policy Logs
                when (info.privacyOptionsRequirementStatus) {
                    ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED -> Log.d(TAG, "privacyOptionsRequirementStatus: REQUIRED")
                    ConsentInformation.PrivacyOptionsRequirementStatus.NOT_REQUIRED -> Log.d(TAG, "privacyOptionsRequirementStatus: NOT_REQUIRED")
                    ConsentInformation.PrivacyOptionsRequirementStatus.UNKNOWN -> Log.d(TAG, "privacyOptionsRequirementStatus: UNKNOWN")
                    null -> Log.d(TAG, "Consent Information is null")
                }

                val isPolicyRequired = info.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
                consentCallback?.onPolicyStatus(isPolicyRequired)

                if (activity.isFinishing || activity.isDestroyed) {
                    Log.w(TAG, "Activity finished before consent form could be displayed")
                    return@requestConsentInfoUpdate
                }

                if (info.consentStatus == ConsentStatus.REQUIRED) {
                    consentCallback?.onConsentFormLoaded()
                }

                Log.d(TAG, "Loading and showing consent form if required...")
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
                    if (formError != null) {
                        Log.e(TAG, "Consent Form Show/Load to fail: ${formError.message}")
                    } else {
                        Log.i(TAG, "Consent form dismissed or not required")
                    }
                    checkConsentAndPrivacyStatus()
                    consentCallback?.onConsentFormDismissed()
                    consentCallback?.onAdsLoad(canRequestAds)
                }
            }, { error ->
                Log.e(TAG, "initializationError: ${error.message}")
                consentCallback?.onAdsLoad(canRequestAds)
            })
        }
    }

    fun showConsentForm() {
        if (activity.isFinishing || activity.isDestroyed) return
        Log.i(TAG, "Consent form is showing")
        UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { formError ->
            if (formError != null) {
                Log.e(TAG, "Consent Form Show to fail: ${formError.message}")
            }
            checkConsentAndPrivacyStatus()
            consentCallback?.onConsentFormDismissed()
            consentCallback?.onAdsLoad(canRequestAds)
        }
    }

    private fun checkConsentAndPrivacyStatus() {
        Log.d(TAG, "Check Consent And Privacy Status After Form Dismissed")

        when (consentInformation?.consentStatus) {
            ConsentStatus.REQUIRED -> Log.d(TAG, "consentStatus: REQUIRED")
            ConsentStatus.NOT_REQUIRED -> Log.d(TAG, "consentStatus: NOT_REQUIRED")
            ConsentStatus.OBTAINED -> Log.d(TAG, "consentStatus: OBTAINED")
            ConsentStatus.UNKNOWN -> Log.d(TAG, "consentStatus: UNKNOWN")
            null -> Log.d(TAG, "Consent Information is null")
        }
        when (consentInformation?.privacyOptionsRequirementStatus) {
            ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED -> Log.d(TAG, "privacyOptionsRequirementStatus: REQUIRED")
            ConsentInformation.PrivacyOptionsRequirementStatus.NOT_REQUIRED -> Log.d(TAG, "privacyOptionsRequirementStatus: NOT_REQUIRED")
            ConsentInformation.PrivacyOptionsRequirementStatus.UNKNOWN -> Log.d(TAG, "privacyOptionsRequirementStatus: UNKNOWN")
            null -> Log.d(TAG, "Consent Information is null")
        }
    }

    annotation class Debug(val message: String = "For Debug Feature")
}
