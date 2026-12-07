package com.arfa_zuha.phonecleaner.ms321.ads.banner.domain.repositories

import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.arfa_zuha.phonecleaner.ms321.ads.banner.data.entities.ItemBannerAd
import com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdType

/**
 * Created by: Sohaib Ahmed
 * Date: 1/17/2025
 *
 * Links:
 * - LinkedIn: https://linkedin.com/in/epegasus
 * - GitHub: https://github.com/epegasus
 */

interface RepositoryBanner {
    fun fetchBannerAd(adView: AdView, adKey: String, adId: String, bannerAdType: BannerAdType, callback: (ItemBannerAd?) -> Unit)
    fun destroyBanner(adKey: String): Boolean
}