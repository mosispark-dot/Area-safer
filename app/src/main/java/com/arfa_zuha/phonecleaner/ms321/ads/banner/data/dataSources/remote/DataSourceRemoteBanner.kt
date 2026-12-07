package com.arfa_zuha.phonecleaner.ms321.ads.banner.data.dataSources.remote

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.Log
import android.view.Display
import android.view.WindowManager
import androidx.core.content.getSystemService
import com.arfa_zuha.phonecleaner.ms321.ads.banner.data.entities.ItemBannerAd
import com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdType
import com.arfa_zuha.phonecleaner.ms321.utils.Constants.TAG_ADS
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError

class DataSourceRemoteBanner(private val context: Context) {

    private val mainHandler = Handler(Looper.getMainLooper())

    fun fetchBannerAd(adView: AdView, adKey: String, adId: String, bannerAdType: BannerAdType, callback: (ItemBannerAd?) -> Unit) {
        if (!com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp.mobileAdsInitialized.get()) {
            Log.d(TAG_ADS, "$adKey -> fetchBannerAd: MobileAds not initialized, initializing...")
            val app = context.applicationContext as? com.arfa_zuha.phonecleaner.ms321.PhoneCleanerApp
            if (app == null) {
                mainHandler.post { callback.invoke(null) }
                return
            }
            app.initializeMobileAdsSdk(
                onUnavailable = {
                    Log.e(TAG_ADS, "$adKey -> fetchBannerAd: MobileAds unavailable (no consent or init failed)")
                    mainHandler.post { callback.invoke(null) }
                }
            ) {
                mainHandler.post { fetchBannerAd(adView, adKey, adId, bannerAdType, callback) }
            }
            return
        }

        try {
            val adSize = if (bannerAdType == BannerAdType.MEDIUM_RECTANGLE) {
                AdSize.MEDIUM_RECTANGLE
            } else {
                getAdSize() ?: AdSize.BANNER
            }

            val requestBuilder = BannerAdRequest.Builder(adId, adSize)
            when (bannerAdType) {
                BannerAdType.COLLAPSIBLE_TOP -> {
                    val extras = Bundle().apply { putString("collapsible", "top") }
                    requestBuilder.setGoogleExtrasBundle(extras)
                }
                BannerAdType.COLLAPSIBLE_BOTTOM -> {
                    val extras = Bundle().apply { putString("collapsible", "bottom") }
                    requestBuilder.setGoogleExtrasBundle(extras)
                }
                else -> {}
            }
            val adRequest = requestBuilder.build()

            adView.loadAd(
                adRequest,
                object : AdLoadCallback<BannerAd> {
                    override fun onAdLoaded(ad: BannerAd) {
                        mainHandler.post {
                            Log.i(TAG_ADS, "$adKey -> loadBanner: onAdLoaded")
                            callback.invoke(ItemBannerAd(adId = adId, adView = adView))
                        }

                        ad.adEventCallback = object : BannerAdEventCallback {
                            override fun onAdImpression() {
                                mainHandler.post {
                                    Log.v(TAG_ADS, "$adKey -> loadBanner: onAdImpression")
                                    callback.invoke(ItemBannerAd(adId = adId, adView = adView, impressionReceived = true))
                                }
                            }

                            override fun onAdClicked() {
                                mainHandler.post {
                                    Log.d(TAG_ADS, "$adKey -> loadBanner: onAdClicked")
                                }
                            }

                            override fun onAdShowedFullScreenContent() {
                                mainHandler.post {
                                    Log.d(TAG_ADS, "$adKey -> loadBanner: onAdShowedFullScreenContent")
                                }
                            }

                            override fun onAdDismissedFullScreenContent() {
                                mainHandler.post {
                                    Log.d(TAG_ADS, "$adKey -> loadBanner: onAdDismissedFullScreenContent")
                                }
                            }

                            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                                mainHandler.post {
                                    Log.w(TAG_ADS, "$adKey -> loadBanner: onAdFailedToShowFullScreenContent: ${fullScreenContentError.message}")
                                }
                            }
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        mainHandler.post {
                            Log.e(TAG_ADS, "$adKey -> loadBanner: onAdFailedToLoad: $adError")
                            callback.invoke(null)
                        }
                    }
                }
            )
            Log.d(TAG_ADS, "$adKey -> loadBanner: Requesting admob server for ad...")
        } catch (e: Exception) {
            Log.e(TAG_ADS, "$adKey -> fetchBannerAd exception: ${e.message}", e)
            mainHandler.post { callback.invoke(null) }
        }
    }

    @Suppress("DEPRECATION")
    private fun getAdSize(): AdSize? {
        val density = context.resources.displayMetrics.density

        val adWidthPixels = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val windowManager = context.getSystemService<WindowManager>()
            val bounds = windowManager?.currentWindowMetrics?.bounds
            bounds?.width()?.toFloat()
        } else {
            val display: Display? = context.getSystemService<DisplayManager>()?.getDisplay(Display.DEFAULT_DISPLAY)
            val outMetrics = DisplayMetrics()
            display?.getMetrics(outMetrics)
            outMetrics.widthPixels.toFloat()
        }
        if (adWidthPixels == null) {
            return null
        }
        val adWidth = (adWidthPixels / density).toInt()
        return try {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidth)
        } catch (_: Exception) {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, adWidth)
        }
    }
}