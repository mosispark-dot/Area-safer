package com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.ui


import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import androidx.core.view.isVisible
import com.arfa_zuha.phonecleaner.ms321.databinding.LayoutNativeMediumBinding
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd

class AdNativeMediumView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private lateinit var binding: LayoutNativeMediumBinding

    init {
        initView()
    }

    private fun initView() {
        binding = LayoutNativeMediumBinding.inflate(LayoutInflater.from(context), this, true)
        clearView() // Initialize in loading state
    }

    fun setNativeAd(nativeAd: NativeAd) {
        // Hide loading state

        // Show ad components
        binding.adAttribute.visibility = VISIBLE
        binding.adCallToAction.visibility = VISIBLE
        binding.mtvLoadingAds.visibility = GONE


        // Assign views to NativeAdView for proper ad tracking
        binding.nativeAdView.apply {
            iconView = binding.adAppIcon
            headlineView = binding.adHeadline
            bodyView = binding.adBody
            callToActionView = binding.adCallToAction
        }

        // Populate views with native ad data
        binding.adHeadline.text = nativeAd.headline
        binding.adBody.text = nativeAd.body
        binding.adCallToAction.text = nativeAd.callToAction

        // Set app icon if available
        nativeAd.icon?.drawable?.let { iconDrawable ->
            binding.adAppIcon.setImageDrawable(iconDrawable)
        }

        // Handle view visibility based on available data
        binding.adAppIcon.isVisible = nativeAd.icon?.drawable != null
        binding.adHeadline.isVisible = !nativeAd.headline.isNullOrEmpty()
        binding.adBody.isVisible = !nativeAd.body.isNullOrEmpty()
        binding.adCallToAction.isVisible = !nativeAd.callToAction.isNullOrEmpty()

        // Show the entire ad view
        visibility = VISIBLE

        // Register the populated native ad with the view
        binding.nativeAdView.registerNativeAd(nativeAd, binding.adMediaView)
    }

    fun clearView() {
        // Show loading state
        binding.mtvLoadingAds.visibility = VISIBLE

        // Hide ad components
        binding.adAttribute.visibility = GONE
        binding.adCallToAction.visibility = GONE

        // Hide the main view
        visibility = GONE
    }

    fun showLoadingState() {
        clearView()
    }

    fun hideAd() {
        visibility = GONE
    }

    fun showAd() {
        visibility = VISIBLE
    }
}