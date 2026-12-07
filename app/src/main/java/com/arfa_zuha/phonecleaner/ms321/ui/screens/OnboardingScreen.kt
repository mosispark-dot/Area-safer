package com.arfa_zuha.phonecleaner.ms321.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arfa_zuha.phonecleaner.ms321.ads.AdLoadingDialog
import com.arfa_zuha.phonecleaner.ms321.ads.NativeAdCard
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.enums.InterAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.natives.presentation.enums.NativeAdKey
import com.arfa_zuha.phonecleaner.ms321.di.DIComponent
import com.arfa_zuha.phonecleaner.ms321.analytics.AnalyticsHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class OnboardingPageData(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val badgeTag: String,
    val highlightChip: String,
    val primaryColor: Color,
    val secondaryColor: Color,
    val lightBgColor: Color
)

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun OnboardingScreen(
    onOnboardingFinished: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val diComponent = remember { DIComponent() }

    var currentPage by remember { mutableIntStateOf(0) }

    // Interstitial on "Get Started" guards (same orchestration as AirDeck)
    var isFinishing by remember { mutableStateOf(false) }
    var isAdLoadingDialogVisible by remember { mutableStateOf(false) }
    var hasNavigated by remember { mutableStateOf(false) }
    var timeoutJob by remember { mutableStateOf<Job?>(null) }

    fun finishOnboarding() {
        if (isFinishing) return
        isFinishing = true
        AnalyticsHelper.logOnboardingComplete(skipped = false)

        val isPremium = diComponent.sharedPreferenceUtils.isAppPurchased || diComponent.billingManager.isPremium.value
        val interEnabled = diComponent.sharedPreferenceUtils.interOnboarding
        // No consent -> no ad can load; don't make the user sit through the loading dialog.
        val canRequestAds = com.google.android.ump.UserMessagingPlatform
            .getConsentInformation(context).canRequestAds()

        if (activity == null || isPremium || !interEnabled || !canRequestAds) {
            onOnboardingFinished()
            return
        }

        isAdLoadingDialogVisible = true

        fun dismissDialogOnly() {
            isAdLoadingDialogVisible = false
            timeoutJob?.cancel()
        }

        fun navigateOnce() {
            if (hasNavigated) return
            hasNavigated = true
            dismissDialogOnly()
            onOnboardingFinished()
        }

        timeoutJob = scope.launch {
            delay(8_000L)
            navigateOnce()
        }

        diComponent.interstitialAdsConfig.loadInterstitialAd(
            InterAdKey.OnboardingInter,
            object : InterstitialOnLoadCallBack {
                override fun onResponse(successfullyLoaded: Boolean) {
                    if (hasNavigated) return

                    if (successfullyLoaded) {
                        diComponent.interstitialAdsConfig.showInterstitialAd(
                            activity,
                            InterAdKey.OnboardingInter,
                            object : InterstitialOnShowCallBack {
                                override fun onAdShowedFullScreenContent() = dismissDialogOnly()
                                override fun onAdImpression() = dismissDialogOnly()
                                override fun onAdDismissedFullScreenContent() = navigateOnce()
                                override fun onAdFailedToShow() = navigateOnce()
                            }
                        )
                    } else {
                        navigateOnce()
                    }
                }
            }
        )
    }

    val pages = listOf(
        OnboardingPageData(
            title = "Deep Storage Clean",
            description = "Effortlessly scan and clear junk files, app cache, and residual system data to speed up your phone.",
            icon = Icons.Default.CleaningServices,
            badgeTag = "🧹 Smart Junk Cleaner",
            highlightChip = "100% Safe Clean",
            primaryColor = Color(0xFF10B981), // Emerald
            secondaryColor = Color(0xFF38BDF8), // Light Cyan
            lightBgColor = Color(0xFFF0FDF4)
        ),
        OnboardingPageData(
            title = "Photo & Video Compression",
            description = "Reduce large media files without losing visual clarity to reclaim gigabytes of valuable storage.",
            icon = Icons.Default.FolderZip,
            badgeTag = "🗜️ Lossless Compressor",
            highlightChip = "Save Up to 80% Space",
            primaryColor = Color(0xFF3B82F6), // Vibrant Blue
            secondaryColor = Color(0xFF6366F1), // Indigo
            lightBgColor = Color(0xFFEFF6FF)
        ),
        OnboardingPageData(
            title = "Detect Unused Apps",
            description = "Easily find hidden, heavy applications you haven't opened in months and optimize your phone storage.",
            icon = Icons.Default.PhoneAndroid,
            badgeTag = "📱 App Insights",
            highlightChip = "App Manager",
            primaryColor = Color(0xFF8B5CF6), // Purple
            secondaryColor = Color(0xFF06B6D4), // Cyan
            lightBgColor = Color(0xFFF5F3FF)
        ),
        OnboardingPageData(
            title = "Duplicate & File Manager",
            description = "Identify identical photos, duplicate videos, and large archives to free up disk space with zero hassle.",
            icon = Icons.Default.CopyAll,
            badgeTag = "📁 Duplicate Finder",
            highlightChip = "Smart Auto-Select",
            primaryColor = Color(0xFF10B981), // Emerald
            secondaryColor = Color(0xFF3B82F6), // Blue
            lightBgColor = Color(0xFFECFDF5)
        )
    )

    // One event per onboarding page actually shown (1-based), to see where users stop.
    LaunchedEffect(currentPage) {
        AnalyticsHelper.logOnboardingStepView(step = currentPage + 1, totalSteps = pages.size)
    }

    // Infinite rotating transition matching Dashboard hero visual
    val infiniteTransition = rememberInfiniteTransition(label = "OnboardingOrbit")
    val orbitRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbitRotation"
    )
    val counterOrbitRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counterOrbitRotation"
    )
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.93f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatOffset"
    )
    val bubbleProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubbleProgress"
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFFAFAFC)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Header Row with Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981))
                    )
                    Text(
                        text = "Phone Cleaner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                }

                if (currentPage < pages.size - 1) {
                    Surface(
                        onClick = {
                            AnalyticsHelper.logOnboardingSkip(step = currentPage + 1)
                            AnalyticsHelper.logOnboardingComplete(skipped = true)
                            onOnboardingFinished()
                        },
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFF1F5F9),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Text(
                            text = "Skip",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF475569),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // 2. Middle Slide with Content
            AnimatedContent(
                targetState = currentPage,
                transitionSpec = {
                    if (targetState > initialState) {
                        (slideInHorizontally { width -> (width * 0.8f).toInt() } + fadeIn(tween(250))) togetherWith
                                (slideOutHorizontally { width -> -(width * 0.8f).toInt() } + fadeOut(tween(250)))
                    } else {
                        (slideInHorizontally { width -> -(width * 0.8f).toInt() } + fadeIn(tween(250))) togetherWith
                                (slideOutHorizontally { width -> (width * 0.8f).toInt() } + fadeOut(tween(250)))
                    }
                },
                label = "OnboardingSlide",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val page = pages[pageIndex]

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Floating Animated Hero Visual
                    Box(
                        modifier = Modifier
                            .size(165.dp)
                            .padding(bottom = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // 1. Soft Breathing Radial Aura
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                    alpha = pulseAlpha
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            page.primaryColor.copy(alpha = 0.40f),
                                            page.secondaryColor.copy(alpha = 0.20f),
                                            Color.Transparent
                                        )
                                    )
                                )
                        )

                        // 2. High-Tech Precision Radar Tracks & Comets
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val outerRadius = size.minDimension / 2f - 6.dp.toPx()
                            val innerRadius = outerRadius - 10.dp.toPx()

                            drawCircle(
                                color = Color(0xFFCBD5E1).copy(alpha = 0.55f),
                                radius = outerRadius,
                                center = center,
                                style = Stroke(
                                    width = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
                                )
                            )

                            drawCircle(
                                color = page.primaryColor.copy(alpha = 0.18f),
                                radius = innerRadius,
                                center = center,
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 6f), 0f)
                                )
                            )

                            drawArc(
                                brush = Brush.sweepGradient(
                                    0.0f to Color.Transparent,
                                    0.35f to page.secondaryColor.copy(alpha = 0.25f),
                                    0.70f to page.secondaryColor,
                                    1.0f to page.primaryColor
                                ),
                                startAngle = orbitRotation,
                                sweepAngle = 135f,
                                useCenter = false,
                                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                                size = Size(outerRadius * 2f, outerRadius * 2f),
                                style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            )

                            val leadingAngleRad = Math.toRadians((orbitRotation + 135f).toDouble())
                            val cometX = center.x + outerRadius * Math.cos(leadingAngleRad).toFloat()
                            val cometY = center.y + outerRadius * Math.sin(leadingAngleRad).toFloat()

                            drawCircle(
                                color = page.primaryColor.copy(alpha = 0.40f),
                                radius = 6.dp.toPx(),
                                center = Offset(cometX, cometY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 2.8.dp.toPx(),
                                center = Offset(cometX, cometY)
                            )

                            drawArc(
                                brush = Brush.sweepGradient(
                                    0.0f to Color.Transparent,
                                    0.5f to page.primaryColor.copy(alpha = 0.25f),
                                    1.0f to page.secondaryColor
                                ),
                                startAngle = counterOrbitRotation,
                                sweepAngle = 105f,
                                useCenter = false,
                                topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                                size = Size(innerRadius * 2f, innerRadius * 2f),
                                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                            )

                            val counterAngleRad = Math.toRadians((counterOrbitRotation + 105f).toDouble())
                            val counterX = center.x + innerRadius * Math.cos(counterAngleRad).toFloat()
                            val counterY = center.y + innerRadius * Math.sin(counterAngleRad).toFloat()

                            drawCircle(
                                color = page.secondaryColor.copy(alpha = 0.35f),
                                radius = 4.8.dp.toPx(),
                                center = Offset(counterX, counterY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 2.2.dp.toPx(),
                                center = Offset(counterX, counterY)
                            )
                        }

                        // 3. Central 3D Glassmorphic Crystal Hub
                        Box(
                            modifier = Modifier
                                .size(112.dp)
                                .shadow(
                                    elevation = 8.dp,
                                    shape = CircleShape,
                                    spotColor = page.primaryColor.copy(alpha = 0.28f),
                                    ambientColor = Color(0x140F172A)
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color.White,
                                            page.lightBgColor.copy(alpha = 0.95f),
                                            Color.White
                                        )
                                    )
                                )
                                .border(
                                    width = 1.4.dp,
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            page.primaryColor.copy(alpha = 0.50f),
                                            page.secondaryColor.copy(alpha = 0.45f),
                                            page.primaryColor.copy(alpha = 0.50f)
                                        )
                                    ),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = page.title,
                                tint = page.primaryColor,
                                modifier = Modifier
                                    .size(46.dp)
                                    .graphicsLayer { translationY = floatOffset }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Feature Tag Badge
                    Surface(
                        color = page.lightBgColor,
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, page.primaryColor.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = page.badgeTag,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = page.primaryColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Title Text
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        color = Color(0xFF0F172A)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Description Text
                    Text(
                        text = page.description,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                        color = Color(0xFF64748B),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Highlight Chip
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB))
                    ) {
                        Text(
                            text = "✓ ${page.highlightChip}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // 3. Bottom Navigation & Action Section + Native Ad (same as AirDeck)
            val isLastPage = currentPage == pages.size - 1
            val nextInteraction = remember { MutableInteractionSource() }
            val isNextPressed by nextInteraction.collectIsPressedAsState()
            val buttonScale by androidx.compose.animation.core.animateFloatAsState(
                targetValue = if (isNextPressed) 0.94f else 1.0f,
                animationSpec = tween(120),
                label = "buttonScale"
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Smooth Animated Page Indicator Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (i in pages.indices) {
                            val isSelected = i == currentPage
                            val dotWidth by animateDpAsState(
                                targetValue = if (isSelected) 28.dp else 8.dp,
                                animationSpec = tween(300, easing = FastOutSlowInEasing),
                                label = "dotWidth"
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else Color(0xFFE2E8F0)
                                    )
                            )
                        }
                    }

                    // Next / Get Started Button
                    Surface(
                        onClick = {
                            if (!isLastPage) {
                                currentPage++
                            } else {
                                finishOnboarding()
                            }
                        },
                        interactionSource = nextInteraction,
                        shape = RoundedCornerShape(26.dp),
                        shadowElevation = 8.dp,
                        color = Color.Transparent,
                        modifier = Modifier
                            .scale(buttonScale)
                            .height(50.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        if (isLastPage) listOf(Color(0xFF10B981), Color(0xFF059669))
                                        else listOf(Color(0xFF2563EB), Color(0xFF3B82F6))
                                    )
                                )
                                .padding(
                                    start = if (isLastPage) 22.dp else 18.dp,
                                    end = if (isLastPage) 16.dp else 14.dp,
                                    top = 10.dp,
                                    bottom = 10.dp
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isLastPage) "Get Started" else "Next",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 15.sp
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isLastPage) {
                                            Icons.Default.RocketLaunch
                                        } else {
                                            Icons.AutoMirrored.Filled.ArrowForward
                                        },
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Native ad — size (small/large) is remote-configured per NativeAdKey.ONBOARDING
                NativeAdCard(
                    nativeAdKey = NativeAdKey.ONBOARDING,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                )
            }
        }
    }

    if (isAdLoadingDialogVisible) {
        AdLoadingDialog()
    }
}
