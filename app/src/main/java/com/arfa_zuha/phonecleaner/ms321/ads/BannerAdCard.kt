package com.arfa_zuha.phonecleaner.ms321.ads

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdKey
import com.arfa_zuha.phonecleaner.ms321.di.DIComponent
import com.google.android.libraries.ads.mobile.sdk.banner.AdView

/**
 * Compose wrapper for the View-based banner ad stack.
 *
 * Hosts a [FrameLayout] via [AndroidView] and loads into it through
 * [diComponent.useCaseBanner] (adaptive / collapsible / medium-rectangle per
 * [BannerAdKey]'s remote-configured [com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdType]).
 *
 * A single [BannerAdShimmer] (same shape regardless of banner type) is
 * overlaid from the moment the ad is requested until it reports an
 * impression, then crossfades out.
 *
 * Place it on a Compose screen, e.g. `BannerAdCard(BannerAdKey.SPLASH)`.
 */
@Composable
fun BannerAdCard(
    bannerAdKey: BannerAdKey,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val diComponent = remember { DIComponent() }
    val container = remember { FrameLayout(context).apply { visibility = View.GONE } }
    val adView = remember { AdView(context) }

    var isImpressed by remember(bannerAdKey) { mutableStateOf(false) }
    var isFailed by remember(bannerAdKey) { mutableStateOf(false) }

    if (!isFailed) {
        Box(modifier = modifier.fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { container },
            )

            // Shimmer overlay: visible from request until the ad impresses.
            AnimatedVisibility(
                visible = !isImpressed,
                enter = fadeIn(),
                exit = fadeOut(animationSpec = tween(300)),
            ) {
                BannerAdShimmer(modifier = Modifier.fillMaxWidth())
            }
        }
    }

    DisposableEffect(bannerAdKey) {
        isImpressed = false
        isFailed = false

        diComponent.useCaseBanner.loadBannerAd(adView, bannerAdKey) { item ->
            if (item != null) {
                (item.adView.parent as? ViewGroup)?.removeView(item.adView)
                container.removeAllViews()
                container.addView(
                    item.adView,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                        Gravity.CENTER,
                    ),
                )
                container.visibility = View.VISIBLE
                if (item.impressionReceived) {
                    isImpressed = true
                }
            } else {
                isFailed = true
            }
        }
        onDispose {
            diComponent.useCaseBanner.destroyBanner(bannerAdKey)
            adView.destroy()
        }
    }
}
