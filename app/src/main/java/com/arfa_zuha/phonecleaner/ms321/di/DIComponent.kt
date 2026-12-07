package com.arfa_zuha.phonecleaner.ms321.di

import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.application.AppOpenAdManager
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.AppOpenAdsConfig
import com.arfa_zuha.phonecleaner.ms321.ads.banner.domain.useCases.UseCaseBanner
import com.arfa_zuha.phonecleaner.ms321.ads.firebase.RemoteConfiguration
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.InterstitialAdsConfig
import com.arfa_zuha.phonecleaner.ms321.ads.manager.InternetManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils
import com.arfa_zuha.phonecleaner.ms321.ads.natives.domain.useCases.UseCaseNative
import com.arfa_zuha.phonecleaner.ms321.billing.FunsolBillingManager
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

/**
 * Lazy accessor into the Koin graph declared in [KoinModules] — the same
 * technique the ImeiTracker reference app uses (`di/DIComponent.kt`).
 *
 * Construct one wherever the ads layer is needed (Activities, the object
 * singletons, or `remember { DIComponent() }` inside a Composable). Every
 * `inject` resolves the shared Koin singleton, so multiple `DIComponent`
 * instances are cheap and all point at the same objects.
 */
class DIComponent : KoinComponent {

    val sharedPreferenceUtils by inject<SharedPreferenceUtils>()
    val internetManager by inject<InternetManager>()
    val remoteConfiguration by inject<RemoteConfiguration>()

    val appOpenAdManager by inject<AppOpenAdManager>()
    val appOpenAdsConfig by inject<AppOpenAdsConfig>()
    val interstitialAdsConfig by inject<InterstitialAdsConfig>()

    val useCaseNative by inject<UseCaseNative>()
    val useCaseBanner by inject<UseCaseBanner>()
    val billingManager by inject<FunsolBillingManager>()
}
