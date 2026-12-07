package com.arfa_zuha.phonecleaner.ms321.ads.natives.data.dataSources.remote

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.arfa_zuha.phonecleaner.ms321.ads.natives.data.entities.ItemNativeAd
import com.arfa_zuha.phonecleaner.ms321.utils.Constants.TAG_ADS
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest

class DataSourceRemoteNative(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun fetchNativeAd(adKey: String, adId: String, callback: (ItemNativeAd?) -> Unit) {
        if (!com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp.mobileAdsInitialized.get()) {
            Log.d(TAG_ADS, "$adKey -> fetchNativeAd: MobileAds not initialized, initializing...")
            val app = context.applicationContext as? com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp
            if (app == null) {
                mainHandler.post { callback.invoke(null) }
                return
            }
            app.initializeMobileAdsSdk(
                onUnavailable = {
                    Log.e(TAG_ADS, "$adKey -> fetchNativeAd: MobileAds unavailable (no consent or init failed)")
                    mainHandler.post { callback.invoke(null) }
                }
            ) {
                mainHandler.post { fetchNativeAd(adKey, adId, callback) }
            }
            return
        }

        try {
            val adRequest = NativeAdRequest.Builder(adId, listOf(NativeAd.NativeAdType.NATIVE)).build()

            NativeAdLoader.load(
                adRequest,
                object : NativeAdLoaderCallback {
                    override fun onNativeAdLoaded(nativeAd: NativeAd) {
                        mainHandler.post {
                            Log.i(TAG_ADS, "$adKey -> loadNative: onNativeAdLoaded")
                            nativeAd.adEventCallback = object : NativeAdEventCallback {
                                override fun onAdImpression() {
                                    mainHandler.post {
                                        Log.v(TAG_ADS, "$adKey -> loadNative: onAdImpression")
                                        callback.invoke(ItemNativeAd(adId, nativeAd, true))
                                    }
                                }

                                override fun onAdClicked() {
                                    mainHandler.post {
                                        Log.d(TAG_ADS, "$adKey -> loadNative: onAdClicked")
                                    }
                                }

                                override fun onAdShowedFullScreenContent() {}
                                override fun onAdDismissedFullScreenContent() {}
                                override fun onAdFailedToShowFullScreenContent(error: FullScreenContentError) {}
                            }
                            callback.invoke(ItemNativeAd(adId, nativeAd))
                        }
                    }

                    override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                        mainHandler.post {
                            Log.e(TAG_ADS, "$adKey -> loadNative: onAdFailedToLoad: ${loadAdError.message}")
                            callback.invoke(null)
                        }
                    }
                }
            )
            Log.d(TAG_ADS, "$adKey -> loadNative: Requesting admob server for ad...")
        } catch (e: Exception) {
            Log.e(TAG_ADS, "$adKey -> loadNative: Exception calling NativeAdLoader.load", e)
            mainHandler.post { callback.invoke(null) }
        }
    }
}
