package com.arfa_zuha.phonecleaner.ms321.ads

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp

/**
 * Single generic shimmer placeholder for [BannerAdCard] — unlike
 * [NativeAdShimmer], it does not vary by [com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdType];
 * every banner placement (adaptive, collapsible, medium rectangle) shows the
 * same icon + headline + description skeleton while the ad is loading,
 * since the real ad's eventual width/height is only known once it loads.
 *
 * Kept barely-there transparent (lower alphas than [NativeAdShimmer]'s
 * glass card) rather than a solid frosted panel, so it reads as a faint
 * loading hint instead of a visible box.
 *
 * Shown from the moment a banner ad is requested until it reports an
 * impression, matching [NativeAdShimmer]'s lifecycle.
 */
@Composable
fun BannerAdShimmer(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(10.dp),
    ) {
        Spacer(
            modifier = Modifier
                .size(36.dp)
                .transparentShimmer(CircleShape)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth(0.45f)
                    .height(11.dp)
                    .transparentShimmer(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Spacer(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(9.dp)
                    .transparentShimmer(RoundedCornerShape(4.dp))
            )
        }
    }
}

/**
 * Faint, mostly-transparent shimmer block with a diagonal light-sweep —
 * lower alphas than [NativeAdShimmer]'s `glassShimmer` so it reads as a
 * subtle hint rather than a visible glass card.
 */
@Composable
private fun Modifier.transparentShimmer(shape: Shape): Modifier {
    var blockSize by remember { mutableStateOf(IntSize.Zero) }
    val transition = rememberInfiniteTransition(label = "bannerAdShimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = (blockSize.width + blockSize.height).toFloat().coerceAtLeast(1f),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerTranslate",
    )
    val sweepColors = listOf(
        Color.White.copy(alpha = 0.02f),
        Color.White.copy(alpha = 0.02f),
        Color.White.copy(alpha = 0.18f),
        Color.White.copy(alpha = 0.02f),
        Color.White.copy(alpha = 0.02f),
    )
    return this
        .background(Color.White.copy(alpha = 0.03f), shape)
        .background(
            brush = Brush.linearGradient(
                colors = sweepColors,
                start = Offset(translateAnim - blockSize.width, 0f),
                end = Offset(translateAnim, blockSize.height.toFloat()),
            ),
            shape = shape,
        )
        .onGloballyPositioned { blockSize = it.size }
}
