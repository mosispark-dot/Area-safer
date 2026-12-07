package com.arfa_zuha.phonecleaner.ms321.di

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.application.AppOpenAdManager
import com.arfa_zuha.phonecleaner.ms321.ads.appOpen.screen.AppOpenAdsConfig
import com.arfa_zuha.phonecleaner.ms321.ads.banner.data.dataSources.local.DataSourceLocalBanner
import com.arfa_zuha.phonecleaner.ms321.ads.banner.data.dataSources.remote.DataSourceRemoteBanner
import com.arfa_zuha.phonecleaner.ms321.ads.banner.data.repositories.RepositoryBannerImpl
import com.arfa_zuha.phonecleaner.ms321.ads.banner.domain.useCases.UseCaseBanner
import com.arfa_zuha.phonecleaner.ms321.ads.firebase.RemoteConfiguration
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.InterstitialAdsConfig
import com.arfa_zuha.phonecleaner.ms321.ads.manager.InternetManager
import com.arfa_zuha.phonecleaner.ms321.ads.manager.SharedPreferenceUtils
import com.arfa_zuha.phonecleaner.ms321.ads.natives.data.dataSources.local.DataSourceLocalNative
import com.arfa_zuha.phonecleaner.ms321.ads.natives.data.dataSources.remote.DataSourceRemoteNative
import com.arfa_zuha.phonecleaner.ms321.ads.natives.data.repositories.RepositoryNativeImpl
import com.arfa_zuha.phonecleaner.ms321.ads.natives.domain.useCases.UseCaseNative
import com.arfa_zuha.phonecleaner.ms321.billing.FunsolBillingManager
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/**
 * Koin dependency graph for the ads layer — the same technique the
 * ImeiTracker reference app uses (`di/KoinModules.kt`). Started once in
 * the application entry point and consumed through
 * [DIComponent].
 *
 * Every ad singleton is declared once here; Koin resolves the wiring via
 * `get()` so the graph isn't hand-assembled (and duplicated) at each site.
 */
class KoinModules {

    private val utilsModule = module {
        single {
            SharedPreferenceUtils(
                androidContext().getSharedPreferences("app_preferences", Context.MODE_PRIVATE)
            )
        }
    }

    private val managerModule = module {
        single {
            InternetManager(
                androidContext().getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            )
        }
    }

    private val firebaseModule = module {
        single { RemoteConfiguration(androidContext(), get(), get()) }
    }

    /* -------------------------------------- Ads -------------------------------------- */

    private val appOpenAdModule = module {
        // Resume App-Open (self-registers with ProcessLifecycleOwner in its init).
        single { AppOpenAdManager(androidApplication(), get(), get()) }
        // Splash App-Open (on-demand load/show).
        single { AppOpenAdsConfig(androidApplication(), get(), get()) }
    }

    private val interAdModule = module {
        single { InterstitialAdsConfig(androidApplication(), get(), get(), get()) }
    }

    private val nativeAdModule = module {
        single { DataSourceLocalNative() }
        single { DataSourceRemoteNative(androidContext()) }
        single { RepositoryNativeImpl(get(), get()) }
        single { UseCaseNative(get(), get(), get(), androidContext()) }
    }

    private val bannerAdModule = module {
        single { DataSourceLocalBanner() }
        single { DataSourceRemoteBanner(androidContext()) }
        single { RepositoryBannerImpl(get(), get()) }
        single { UseCaseBanner(get(), get(), get(), androidContext()) }
    }

    private val billingModule = module {
        single { FunsolBillingManager.getInstance(get()) }
    }

    val modulesList = listOf(
        utilsModule,
        managerModule,
        firebaseModule,
        appOpenAdModule,
        interAdModule,
        nativeAdModule,
        bannerAdModule,
        billingModule,
    )
}
