package com.arfa_zuha.phonecleaner.ms321.ads

import android.view.ContextThemeWrapper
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
import com.arfa_zuha.phonecleaner.ms321.R
import com.arfa_zuha.phonecleaner.ms321.di.DIComponent
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.enums.NativeAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.enums.NativeAdSize
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.ui.AdNativeLargeView
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.ui.AdNativeSmallView

/**
 * Compose wrapper for the View-based native ad stack.
 *
 * Hosts an [AdNativeSmallView] / [AdNativeLargeView] via [AndroidView] and
 * drives it through [diComponent.useCaseNative]. Consent is assumed resolved
 * by the splash before any Compose screen renders; the use case still gates
 * on remote-config / internet / premium.
 *
 * A [NativeAdShimmer] (matching the resolved size) is overlaid from the
 * moment the ad is requested until it reports an impression, then
 * crossfades out — the real native view is bound and attached underneath
 * as soon as it loads so impression tracking isn't delayed by the shimmer.
 *
 * Place it on a Compose screen and pass the matching [NativeAdKey], e.g.
 * `NativeAdCard(NativeAdKey.HOME)`.
 *
 * @param large Force a size; leave `null` (default) to use the size Remote
 *   Config assigned this placement via [com.arfa_zuha.phonecleaner.ms321.ads.natives.domain.useCases.UseCaseNative.getAdSize].
 */
@Composable
fun NativeAdCard(
    nativeAdKey: NativeAdKey,
    modifier: Modifier = Modifier,
    large: Boolean? = null,
) {
    val context = LocalContext.current
    val diComponent = remember { DIComponent() }
    val themedContext = remember(context) { ContextThemeWrapper(context, R.style.Theme_PhoneCleaner_Ads) }
    val isLarge = remember(nativeAdKey, large) {
        large ?: (diComponent.useCaseNative.getAdSize(nativeAdKey) == NativeAdSize.LARGE)
    }
    val adView = remember(isLarge) {
        if (isLarge) AdNativeLargeView(themedContext) else AdNativeSmallView(themedContext)
    }

    var isImpressed by remember(nativeAdKey, isLarge) { mutableStateOf(false) }
    var isFailed by remember(nativeAdKey, isLarge) { mutableStateOf(false) }

    if (!isFailed) {
        Box(modifier = modifier.fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxWidth(),
                factory = { adView },
            )

            // Shimmer overlay: visible from request until the ad impresses.
            AnimatedVisibility(
                visible = !isImpressed,
                enter = fadeIn(),
                exit = fadeOut(animationSpec = tween(300)),
            ) {
                NativeAdShimmer(
                    size = if (isLarge) NativeAdSize.LARGE else NativeAdSize.SMALL,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    DisposableEffect(nativeAdKey, isLarge) {
        isImpressed = false
        isFailed = false

        diComponent.useCaseNative.loadNativeAd(nativeAdKey) { item ->
            if (item != null) {
                when (adView) {
                    is AdNativeLargeView -> adView.setNativeAd(item.nativeAd)
                    is AdNativeSmallView -> adView.setNativeAd(item.nativeAd)
                }
                if (item.impressionReceived) {
                    isImpressed = true
                }
            } else {
                isFailed = true
            }
        }
        onDispose {
            diComponent.useCaseNative.destroyNative(nativeAdKey)
        }
    }
}
