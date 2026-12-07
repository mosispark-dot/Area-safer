package com.arfa_zuha.phonecleaner.ms321.ads.banner.data.entities

import com.google.android.libraries.ads.mobile.sdk.banner.AdView



data class ItemBannerAd(
    val adId: String,
    val adView: AdView,
    val impressionReceived: Boolean = false
)