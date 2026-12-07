package com.arfa_zuha.phonecleaner.ms321.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arfa_zuha.phonecleaner.ms321.R
import com.arfa_zuha.phonecleaner.ms321.analytics.AnalyticsHelper
import com.arfa_zuha.phonecleaner.ms321.ads.AdLoadingDialog
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.enums.InterAdKey
import com.arfa_zuha.phonecleaner.ms321.billing.FunsolBillingManager
import com.arfa_zuha.phonecleaner.ms321.di.DIComponent
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val AccentBlue = Color(0xFF4A80F0)
private val TextDark = Color(0xFF0F172A)
private val TextSubtitle = Color(0xFF64748B)
private val TextHeaderGrey = Color(0xFF94A3B8)
private val TextPriceGrey = Color(0xFF475569)

@Composable
fun InAppScreen(
    onBack: () -> Unit,
    billingManager: FunsolBillingManager = remember { DIComponent().billingManager },
    // Where the paywall was opened from (AnalyticsHelper.Source), for funnel attribution.
    source: String = AnalyticsHelper.Source.DASHBOARD
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val isPremium by billingManager.isPremium.collectAsState()
    val trialInfo by billingManager.trialInfo.collectAsState()
    // Drop any error from before this paywall opened, so it isn't toasted again here.
    remember { billingManager.clearLastError() }
    val lastError by billingManager.lastError.collectAsState()

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showCloseButton by remember { mutableStateOf(false) }

    val diComponent = remember { DIComponent() }
    val scope = rememberCoroutineScope()
    var isAdFlowInFlight by remember { mutableStateOf(false) }
    var isAdLoadingDialogVisible by remember { mutableStateOf(false) }
    var timeoutJob by remember { mutableStateOf<Job?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            timeoutJob?.cancel()
            isAdLoadingDialogVisible = false
            billingManager.endPurchaseFlow()
        }
    }

    fun dismissWithAd() {
        if (isAdFlowInFlight) return
        if (!isPremium) AnalyticsHelper.logPaywallClose()

        val prefs = diComponent.sharedPreferenceUtils
        val isUserPremium = isPremium || prefs.isAppPurchased
        // No consent -> no ad can load; close right away instead of showing the loading dialog.
        val canRequestAds = com.google.android.ump.UserMessagingPlatform
            .getConsentInformation(context).canRequestAds()

        if (activity == null || isUserPremium || !prefs.interInApp || !canRequestAds) {
            onBack()
            return
        }

        isAdFlowInFlight = true
        isAdLoadingDialogVisible = true
        var hasDismissed = false

        fun dismissDialogOnly() {
            isAdLoadingDialogVisible = false
            timeoutJob?.cancel()
        }

        fun navigateOnce() {
            if (hasDismissed) return
            hasDismissed = true
            isAdFlowInFlight = false
            dismissDialogOnly()
            onBack()
        }

        timeoutJob = scope.launch {
            delay(8_000L)
            navigateOnce()
        }

        diComponent.interstitialAdsConfig.loadInterstitialAd(
            InterAdKey.InAppInter,
            object : InterstitialOnLoadCallBack {
                override fun onResponse(successfullyLoaded: Boolean) {
                    if (hasDismissed) return

                    if (successfullyLoaded) {
                        diComponent.interstitialAdsConfig.showInterstitialAd(
                            activity,
                            InterAdKey.InAppInter,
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

    // Intercept hardware/gesture back press during initial 3-second delay
    BackHandler {
        if (showCloseButton || isPremium) {
            dismissWithAd()
        }
    }

    LaunchedEffect(Unit) {
        delay(3000L)
        showCloseButton = true
    }

    LaunchedEffect(isPremium) {
        if (isPremium) {
            showCloseButton = true
        }
    }

    LaunchedEffect(Unit) {
        if (activity != null) {
            billingManager.initialize(activity)
        }
        billingManager.refreshPrices()
        billingManager.updateTrialInfo()

        // Paywall impression (once per opening), logged after the refresh above so has_trial
        // and price_loaded match what the user sees. price_loaded=false means Play hadn't
        // returned a price yet, so the purchase button started disabled.
        if (!billingManager.isPremium.value) {
            val info = billingManager.trialInfo.value
            AnalyticsHelper.logPaywallView(
                source = source,
                hasTrial = info.hasFreeTrial,
                priceLoaded = info.weeklyPriceFormatted.isNotBlank()
            )
        }
    }

    LaunchedEffect(lastError) {
        lastError?.let { error ->
            val msg = when (error.name) {
                "USER_CANCELED" -> null
                "ITEM_ALREADY_OWNED" -> "You already own this subscription."
                "ITEM_UNAVAILABLE" -> "This subscription is currently unavailable in your region."
                "SERVICE_UNAVAILABLE", "BILLING_UNAVAILABLE" -> "Google Play Billing service is currently unavailable. Please try again."
                "OFFER_NOT_EXIST" -> context.getString(R.string.trial_unavailable)
                else -> "Billing error: ${error.name}"
            }
            if (msg != null) {
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
            // Consumed: reset so the same error later is shown again, not swallowed by StateFlow.
            billingManager.clearLastError()
        }
    }

    if (showPrivacyDialog) {
        PrivacyPolicyDialog(onDismiss = { showPrivacyDialog = false })
    }

    if (showTermsDialog) {
        TermsOfServiceDialog(onDismiss = { showTermsDialog = false })
    }

    // Price comes only from Google Play. No hardcoded fallback: until Play returns a price,
    // the purchase button stays disabled so nobody buys without seeing the real amount.
    val priceKnown = trialInfo.weeklyPriceFormatted.isNotBlank()
    val trialPriceFormatted = when {
        !priceKnown -> stringResource(R.string.price_loading)
        trialInfo.hasFreeTrial -> stringResource(R.string.trial_price_format, trialInfo.weeklyPriceFormatted)
        else -> stringResource(R.string.subscribe_price_format, trialInfo.weeklyPriceFormatted)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // ── 1. Top Bar (Close Button "X" on Top-Left) ─────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 4.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = showCloseButton || isPremium,
                    enter = fadeIn(animationSpec = tween(300)),
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    IconButton(
                        onClick = { dismissWithAd() },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF374151),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // ── 2. Scrollable Middle Section (Hero, Badge & Comparison) ──────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(4.dp))

                // Blue Ribbon Medal Badge with White Star (Matching Screenshot)
                RibbonMedalBadge(
                    modifier = Modifier.size(width = 62.dp, height = 76.dp),
                    color = AccentBlue
                )

                Spacer(Modifier.height(18.dp))

                // Main Heading: "START LIKE A PRO"
                Text(
                    text = if (isPremium) "VIP UNLOCKED" else "START LIKE A PRO",
                    color = TextDark,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    letterSpacing = 0.8.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(6.dp))

                // Subtitle: "Unlock All Features"
                Text(
                    text = if (isPremium)
                        "Your VIP membership is active. Enjoy all features!"
                    else
                        "Unlock All Features",
                    color = TextSubtitle,
                    fontWeight = FontWeight.Normal,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(30.dp))

                // ── Features Comparison Table (Exact Screenshot Structure) ─────
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Column Headers: "PREMIUM   BASIC"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Spacer(Modifier.weight(1f))

                        Text(
                            text = "PREMIUM",
                            color = TextHeaderGrey,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(62.dp)
                        )

                        Spacer(Modifier.width(8.dp))

                        Text(
                            text = "BASIC",
                            color = TextHeaderGrey,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            softWrap = false,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(62.dp)
                        )
                    }

                    Spacer(Modifier.height(14.dp))

                    // Row 1: Deep junk & cache cleaner (✓, ✓)
                    ScreenshotComparisonRow(
                        icon = Icons.Default.CleaningServices,
                        title = "Deep junk & cache\ncleaner",
                        isPremiumChecked = true,
                        isBasicChecked = true
                    )

                    Spacer(Modifier.height(16.dp))

                    // Row 2: Duplicate file remover (✓, ✓)
                    ScreenshotComparisonRow(
                        icon = Icons.Default.CopyAll,
                        title = "Duplicate file\nremover",
                        isPremiumChecked = true,
                        isBasicChecked = true
                    )

                    Spacer(Modifier.height(16.dp))

                    // Row 3: High-speed media compression (✓, ✓)
                    ScreenshotComparisonRow(
                        icon = Icons.Default.FolderZip,
                        title = "High-speed media\ncompression",
                        isPremiumChecked = true,
                        isBasicChecked = true
                    )

                    Spacer(Modifier.height(16.dp))

                    // Row 4: VIP Customer support (✓, —)
                    ScreenshotComparisonRow(
                        icon = Icons.Default.HeadsetMic,
                        title = "VIP Customer\nsupport",
                        isPremiumChecked = true,
                        isBasicChecked = false
                    )

                    Spacer(Modifier.height(16.dp))

                    // Row 5: Remove Ads (✓, —)
                    ScreenshotComparisonRow(
                        icon = Icons.Default.Block,
                        title = "Remove Ads",
                        isPremiumChecked = true,
                        isBasicChecked = false
                    )
                }

                Spacer(Modifier.height(20.dp))
            }

            // ── 3. Bottom Fixed Section (Price, Button & Disclaimers) ────────
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 22.dp, end = 22.dp, top = 4.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Price text (e.g., "Rs 1,400.00/week after FREE 3-day trial")
                Text(
                    text = trialPriceFormatted,
                    color = TextPriceGrey,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.5.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // Large Blue Button: "START FREE TRIAL"
                Button(
                    onClick = {
                        if (activity != null) {
                            if (isPremium) {
                                billingManager.unsubscribe(activity)
                            } else {
                                AnalyticsHelper.logPaywallCtaTap(
                                    hasTrial = trialInfo.hasFreeTrial,
                                    planId = trialInfo.basePlanId
                                )
                                billingManager.subscribeWithTrial(activity)
                            }
                        } else {
                            Toast.makeText(context, "Activity not available", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = isPremium || priceKnown,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AccentBlue,
                        contentColor = Color.White,
                        disabledContainerColor = AccentBlue.copy(alpha = 0.4f),
                        disabledContentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = when {
                            isPremium -> "MANAGE SUBSCRIPTION"
                            trialInfo.hasFreeTrial -> stringResource(R.string.start_free_trial)
                            else -> stringResource(R.string.subscribe)
                        },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        letterSpacing = 0.5.sp
                    )
                }

                Spacer(Modifier.height(12.dp))

                // Exact disclaimer text from screenshot
                Text(
                    text = stringResource(
                        if (trialInfo.hasFreeTrial) R.string.splash_inapp_disclaimer else R.string.subscribe_disclaimer
                    ),
                    color = TextHeaderGrey,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                )

                Spacer(Modifier.height(8.dp))

                // Subtle Policy & Restore Links (Google Play Developer requirement)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Terms of Service",
                        color = TextHeaderGrey,
                        fontSize = 11.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable { showTermsDialog = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )

                    Text(
                        text = " • ",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp
                    )

                    Text(
                        text = "Privacy Policy",
                        color = TextHeaderGrey,
                        fontSize = 11.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable { showPrivacyDialog = true }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )

                    Text(
                        text = " • ",
                        color = Color(0xFFCBD5E1),
                        fontSize = 11.sp
                    )

                    Text(
                        text = "Restore",
                        color = TextHeaderGrey,
                        fontSize = 11.sp,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clickable {
                                AnalyticsHelper.logPaywallRestoreTap()
                                billingManager.restorePurchases()
                                Toast.makeText(context, "Checking for purchases…", Toast.LENGTH_SHORT).show()
                            }
                            .padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }

    if (isAdLoadingDialogVisible) {
        AdLoadingDialog()
    }
}

/**
 * Drop-in wrapper for backwards compatibility with PaywallScreen callers.
 */
@Composable
fun PaywallScreen(
    onDismiss: () -> Unit
) {
    InAppScreen(onBack = onDismiss)
}

/**
 * Custom Canvas drawing for the exact blue ribbon medal badge with a white star.
 */
@Composable
private fun RibbonMedalBadge(
    modifier: Modifier = Modifier,
    color: Color = AccentBlue
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val circleRadius = width * 0.38f
            val circleCenterX = width / 2f
            val circleCenterY = circleRadius + 2.dp.toPx()

            // Left ribbon tail with bottom notch
            val leftRibbon = Path().apply {
                val startX = circleCenterX - circleRadius * 0.50f
                val startY = circleCenterY + circleRadius * 0.35f
                moveTo(startX, startY)
                val endX = circleCenterX - circleRadius * 0.85f
                val endY = height - 1.dp.toPx()
                lineTo(endX, endY)
                lineTo(circleCenterX - circleRadius * 0.35f, endY - 6.dp.toPx()) // Swallowtail notch
                lineTo(circleCenterX - 1.dp.toPx(), endY)
                lineTo(circleCenterX - 1.dp.toPx(), circleCenterY + circleRadius * 0.65f)
                close()
            }
            drawPath(leftRibbon, color)

            // Right ribbon tail with bottom notch
            val rightRibbon = Path().apply {
                val startX = circleCenterX + circleRadius * 0.50f
                val startY = circleCenterY + circleRadius * 0.35f
                moveTo(startX, startY)
                val endX = circleCenterX + circleRadius * 0.85f
                val endY = height - 1.dp.toPx()
                lineTo(endX, endY)
                lineTo(circleCenterX + circleRadius * 0.35f, endY - 6.dp.toPx()) // Swallowtail notch
                lineTo(circleCenterX + 1.dp.toPx(), endY)
                lineTo(circleCenterX + 1.dp.toPx(), circleCenterY + circleRadius * 0.65f)
                close()
            }
            drawPath(rightRibbon, color)

            // Center round medal disc
            drawCircle(
                color = color,
                radius = circleRadius,
                center = Offset(circleCenterX, circleCenterY)
            )

            // 5-point white star inside the medal
            val starPath = Path().apply {
                val outerRadius = circleRadius * 0.48f
                val innerRadius = outerRadius * 0.40f
                val numPoints = 5
                val angleStep = Math.PI / numPoints
                var angle = -Math.PI / 2 // Point pointing straight up

                for (i in 0 until numPoints * 2) {
                    val r = if (i % 2 == 0) outerRadius else innerRadius
                    val x = circleCenterX + (r * Math.cos(angle)).toFloat()
                    val y = circleCenterY + (r * Math.sin(angle)).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                    angle += angleStep
                }
                close()
            }
            drawPath(starPath, Color.White)
        }
    }
}

/**
 * Feature row matching the screenshot with left blue icon, title, and blue checkmark / dash.
 */
@Composable
private fun ScreenshotComparisonRow(
    icon: ImageVector,
    title: String,
    isPremiumChecked: Boolean,
    isBasicChecked: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Line-style Blue Icon
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AccentBlue,
            modifier = Modifier.size(24.dp)
        )

        Spacer(Modifier.width(14.dp))

        // Feature Title Text (Dark black/charcoal)
        Text(
            text = title,
            color = TextDark,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 19.sp,
            modifier = Modifier.weight(1f)
        )

        // PREMIUM Column Mark
        Box(
            modifier = Modifier.width(62.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isPremiumChecked) {
                BlueCheckMark()
            } else {
                BlueDashMark()
            }
        }

        Spacer(Modifier.width(8.dp))

        // BASIC Column Mark
        Box(
            modifier = Modifier.width(62.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isBasicChecked) {
                BlueCheckMark()
            } else {
                BlueDashMark()
            }
        }
    }
}

@Composable
private fun BlueCheckMark() {
    Icon(
        imageVector = Icons.Default.Check,
        contentDescription = "Included",
        tint = AccentBlue,
        modifier = Modifier.size(22.dp)
    )
}

@Composable
private fun BlueDashMark() {
    Box(
        modifier = Modifier
            .size(width = 14.dp, height = 2.8.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(AccentBlue)
    )
}

@Composable
private fun TermsOfServiceDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                "Terms of Service",
                color = TextDark,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column {
                Text(
                    text = "• VIP subscriptions provide full access to premium features including ad-free experience, unlimited tools, and VIP customer support.\n\n" +
                            "• The 3-day free trial allows full access to all VIP features at zero cost. Unless cancelled at least 24 hours before the 3-day trial ends, the subscription automatically converts to a weekly recurring plan.\n\n" +
                            "• Subscriptions automatically renew unless auto-renew is cancelled at least 24 hours prior to the end of the current billing cycle.\n\n" +
                            "• You can manage or cancel your subscription at any time via your Google Play account settings.",
                    color = TextPriceGrey,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", color = AccentBlue, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun PrivacyPolicyDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = {
            Text(
                "Privacy Policy",
                color = TextDark,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column {
                Text(
                    text = "• We respect your privacy. All scans, file operations, and detection are performed locally on your device and are never uploaded to external servers.\n\n" +
                            "• Billing is processed securely through Google Play In-App Billing services. We do not store or process your credit card or financial credentials.\n\n" +
                            "• Subscriptions and purchase tokens are verified with Google Play to provide uninterrupted VIP entitlement.",
                    color = TextPriceGrey,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("I UNDERSTAND", color = AccentBlue, fontWeight = FontWeight.Bold)
            }
        }
    )
}
