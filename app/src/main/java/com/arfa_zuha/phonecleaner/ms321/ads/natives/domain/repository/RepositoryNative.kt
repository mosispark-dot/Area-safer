package com.arfa_zuha.phonecleaner.ms321.ads.natives.domain.repository

import com.arfa_zuha.phonecleaner.ms321.ads.natives.data.entities.ItemNativeAd



interface RepositoryNative {
    fun fetchNativeAd(adKey: String, adId: String, callback: (ItemNativeAd?) -> Unit)
    fun destroyNative(adKey: String): Boolean
}