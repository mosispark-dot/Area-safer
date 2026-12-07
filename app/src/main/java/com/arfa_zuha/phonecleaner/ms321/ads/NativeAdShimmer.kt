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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.enums.NativeAdSize

/**
 * Shimmer loading placeholder for native ads (AirDeck's Compose replacement
 * for the IMEI-branch "Loading Advertisement…" text placeholder).
 *
 * Lives in the ads package so every native ad surface — regardless of
 * screen — gets the same effect automatically. [NativeAdCard] shows this
 * from the moment a native ad is requested until it receives an impression,
 * then crossfades it out.
 *
 * Styled barely-there transparent (matching [BannerAdShimmer]'s alphas):
 * faint white placeholder blocks with a subtle light sweep, no visible
 * card background or border, so it reads as a light loading hint rather
 * than a solid box over AirDeck's dark background.
 *
 * Shape mirrors the real layouts: [NativeAdSize.SMALL] approximates
 * `layout_native_small.xml` (icon + two text lines); [NativeAdSize.LARGE]
 * approximates `layout_native_large.xml` (icon + two lines, media block,
 * CTA button).
 */
@Composable
fun NativeAdShimmer(
    size: NativeAdSize,
    modifier: Modifier = Modifier,
) {
    val glassModifier = modifier.clip(RoundedCornerShape(16.dp))

    when (size) {
        NativeAdSize.SMALL -> SmallShimmer(glassModifier)
        NativeAdSize.LARGE -> LargeShimmer(glassModifier)
    }
}

@Composable
private fun SmallShimmer(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
    ) {
        Spacer(
            modifier = Modifier
                .size(40.dp)
                .glassShimmer(CircleShape)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(12.dp)
                    .glassShimmer(RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Spacer(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(10.dp)
                    .glassShimmer(RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
private fun LargeShimmer(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Spacer(
                modifier = Modifier
                    .size(40.dp)
                    .glassShimmer(RoundedCornerShape(6.dp))
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
            ) {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(12.dp)
                        .glassShimmer(RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(10.dp)
                        .glassShimmer(RoundedCornerShape(4.dp))
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .glassShimmer(RoundedCornerShape(8.dp))
        )
        Spacer(modifier = Modifier.height(10.dp))
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .glassShimmer(RoundedCornerShape(8.dp))
        )
    }
}

/**
 * Faint, mostly-transparent block with a diagonal light-sweep shimmer,
 * implemented directly in Compose (no external shimmer library) so it stays
 * self-contained inside the ads package. Same low alphas as
 * [BannerAdShimmer]'s `transparentShimmer`.
 */
@Composable
private fun Modifier.glassShimmer(shape: Shape): Modifier {
    var blockSize by remember { mutableStateOf(IntSize.Zero) }
    val transition = rememberInfiniteTransition(label = "nativeAdShimmer")
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = (blockSize.width + blockSize.height).toFloat().coerceAtLeast(1f),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmerTranslate",
    )
    val glassColors = listOf(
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
                colors = glassColors,
                start = Offset(translateAnim - blockSize.width, 0f),
                end = Offset(translateAnim, blockSize.height.toFloat()),
            ),
            shape = shape,
        )
        .onGloballyPositioned { blockSize = it.size }
}
