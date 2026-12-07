package com.arfa_zuha.phonecleaner.ms321

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arfa_zuha.phonecleaner.ms321.ads.AdLoadingDialog
import com.arfa_zuha.phonecleaner.ms321.ads.BannerAdCard
import com.arfa_zuha.phonecleaner.ms321.analytics.AnalyticsHelper
import com.arfa_zuha.phonecleaner.ms321.ads.banner.presentation.enums.BannerAdKey
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnLoadCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.callbacks.InterstitialOnShowCallBack
import com.arfa_zuha.phonecleaner.ms321.ads.interstitial.enums.InterAdKey
import com.arfa_zuha.phonecleaner.ms321.billing.FunsolBillingManager
import com.arfa_zuha.phonecleaner.ms321.di.DIComponent
import org.koin.android.ext.android.inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.arfa_zuha.phonecleaner.ms321.ui.components.AppNavigationDrawer
import com.arfa_zuha.phonecleaner.ms321.ui.screens.AppManagerScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.AppUsageScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.BatteryOptimizerScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.CacheCleanerScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.CompressionScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.DashboardScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.DuplicateScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.FileManagerDashboard
import com.arfa_zuha.phonecleaner.ms321.ui.screens.MediaCategoryScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.OnboardingScreen
import com.arfa_zuha.phonecleaner.ms321.ui.screens.SplashScreen
import com.arfa_zuha.phonecleaner.ms321.ui.theme.PhoneCleanerTheme
import com.arfa_zuha.phonecleaner.ms321.viewmodel.AppUsageViewModel
import com.arfa_zuha.phonecleaner.ms321.viewmodel.CleanerViewModel
import com.arfa_zuha.phonecleaner.ms321.viewmodel.DuplicateViewModel
import com.arfa_zuha.phonecleaner.ms321.viewmodel.FileManagerViewModel
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object Dashboard : Screen("dashboard", "Cleaner", Icons.Default.CleaningServices)
    object Cleaner : Screen("cleaner", "Clean Junk", Icons.Default.CleaningServices)
    object Compression : Screen("compression", "Compress", Icons.Default.FolderZip)
    object Battery : Screen("battery", "Battery", Icons.Default.BatteryChargingFull)
    object Duplicates : Screen("duplicates", "Duplicates", Icons.Default.CopyAll)
    object Apps : Screen("apps", "Unused Apps", Icons.Default.PhoneAndroid)
    object AppUsage : Screen("app_usage", "App Usage", Icons.Default.BarChart)
    object FileManager : Screen("file_manager", "Files", Icons.Default.Folder)
    object MediaCategory : Screen("media_category", "Media", Icons.Default.Folder)
}

class MainActivity : ComponentActivity() {
    private val billingManager: FunsolBillingManager by inject()
    private val viewModel: CleanerViewModel by viewModels()
    private val duplicateViewModel: DuplicateViewModel by viewModels()
    private val appUsageViewModel: AppUsageViewModel by viewModels()
    private val fileManagerViewModel: FileManagerViewModel by viewModels()

    override fun onResume() {
        super.onResume()
        // Permissions are granted in system Settings; detect grants when the user comes back.
        AnalyticsHelper.checkPermissionChanges(this)
    }

    override fun onDestroy() {
        // Free the billing client bound to this Activity (re-bound on recreation in onCreate).
        billingManager.releaseIfHost(this)
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Sole owner of the billing connection (InAppScreen runs inside this Activity and reuses it).
        billingManager.initialize(this)
        val appDi = DIComponent()
        appDi.appOpenAdManager.isSplash = false
        appDi.appOpenAdManager.loadAppOpen()
        enableEdgeToEdge()
        setContent {
            PhoneCleanerTheme {
                val uiState by viewModel.uiState.collectAsState()
                val compressionState by viewModel.compressionState.collectAsState()
                val batteryState by viewModel.batteryState.collectAsState()
                var currentScreen by remember { mutableStateOf<Screen>(Screen.Dashboard) }

                val context = LocalContext.current
                val activity = context as? Activity
                val diComponent = remember { DIComponent() }
                val prefs = remember { context.getSharedPreferences("sky_clean_prefs", Context.MODE_PRIVATE) }
                var isOnboardingCompleted by remember { mutableStateOf(prefs.getBoolean("onboarding_completed", false)) }
                var showSplash by remember { mutableStateOf(false) }
                var showPaywall by remember { mutableStateOf(false) }
                // Analytics: which entry point opened the paywall.
                var paywallSource by remember { mutableStateOf(AnalyticsHelper.Source.DASHBOARD) }

                val isUserPremium by billingManager.isPremium.collectAsState()
                val isPremium = isUserPremium || diComponent.sharedPreferenceUtils.isAppPurchased

                var isHomeBannerOn by remember { mutableStateOf(diComponent.sharedPreferenceUtils.bannerHome) }
                DisposableEffect(Unit) {
                    val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                        if (key == diComponent.sharedPreferenceUtils.bannerHomeKey) {
                            isHomeBannerOn = diComponent.sharedPreferenceUtils.bannerHome
                        }
                    }
                    diComponent.sharedPreferenceUtils.sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
                    onDispose {
                        diComponent.sharedPreferenceUtils.sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener)
                    }
                }

                val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
                val coroutineScope = rememberCoroutineScope()

                var isHomeAdInFlight by remember { mutableStateOf(false) }
                var isHomeAdLoadingDialogVisible by remember { mutableStateOf(false) }
                var homeAdTimeoutJob by remember { mutableStateOf<Job?>(null) }
                // Latest user intent received while an ad was in flight; runs when the ad finishes.
                var pendingHomeAction by remember { mutableStateOf<(() -> Unit)?>(null) }

                fun navigateWithHomeAd(action: () -> Unit) {
                    if (isHomeAdInFlight) {
                        // Don't drop the tap: remember it (latest wins) and run it after the ad.
                        pendingHomeAction = action
                        return
                    }

                    val adPrefs = diComponent.sharedPreferenceUtils
                    val isPremium = billingManager.isPremium.value || adPrefs.isAppPurchased

                    // No consent -> no ad can load; don't make the user sit through the 8 s timeout.
                    val canRequestAds = com.google.android.ump.UserMessagingPlatform
                        .getConsentInformation(context).canRequestAds()

                    if (activity == null || isPremium || !adPrefs.interHome || !canRequestAds) {
                        action()
                        return
                    }

                    val nth = adPrefs.interHomeClickCount
                    val tally = adPrefs.interHomeClickTally + 1
                    adPrefs.interHomeClickTally = tally

                    // Show ad on first click, and then on counter (every Nth click from remote config)
                    val shouldShowAd = tally == 1 || (nth > 0 && (tally - 1) % nth == 0)
                    if (!shouldShowAd) {
                        action()
                        return
                    }

                    isHomeAdInFlight = true
                    isHomeAdLoadingDialogVisible = true
                    var hasNavigated = false

                    fun dismissDialogOnly() {
                        isHomeAdLoadingDialogVisible = false
                        homeAdTimeoutJob?.cancel()
                    }

                    fun navigateOnce() {
                        if (hasNavigated) return
                        hasNavigated = true
                        isHomeAdInFlight = false
                        dismissDialogOnly()
                        val toRun = pendingHomeAction ?: action
                        pendingHomeAction = null
                        toRun()
                    }

                    homeAdTimeoutJob = coroutineScope.launch {
                        delay(8_000L)
                        navigateOnce()
                    }

                    diComponent.interstitialAdsConfig.loadInterstitialAd(
                        InterAdKey.HomeInter,
                        object : InterstitialOnLoadCallBack {
                            override fun onResponse(successfullyLoaded: Boolean) {
                                if (hasNavigated) return

                                if (successfullyLoaded) {
                                    diComponent.interstitialAdsConfig.showInterstitialAd(
                                        activity,
                                        InterAdKey.HomeInter,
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

                if (showSplash) {
                    SplashScreen(
                        onSplashFinished = { showSplash = false }
                    )
                } else if (!isOnboardingCompleted) {
                    OnboardingScreen(
                        onOnboardingFinished = {
                            prefs.edit().putBoolean("onboarding_completed", true).apply()
                            isOnboardingCompleted = true
                            paywallSource = AnalyticsHelper.Source.ONBOARDING
                            showPaywall = true // Show paywall right after onboarding
                        }
                    )
                } else if (showPaywall && !billingManager.isPremium.collectAsState().value && !diComponent.sharedPreferenceUtils.isAppPurchased) {
                    com.arfa_zuha.phonecleaner.ms321.ui.screens.InAppScreen(
                        onBack = { showPaywall = false },
                        billingManager = billingManager,
                        source = paywallSource
                    )
                } else {
                    BackHandler(enabled = currentScreen != Screen.Dashboard) {
                        if (currentScreen == Screen.MediaCategory) {
                            currentScreen = Screen.FileManager
                        } else {
                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                        }
                    }

                    // Automatic Screen View Tracking in Google Analytics
                    LaunchedEffect(currentScreen) {
                        com.arfa_zuha.phonecleaner.ms321.analytics.AnalyticsHelper.logScreenView(currentScreen.route)
                    }

                    ModalNavigationDrawer(
                        drawerState = drawerState,
                        gesturesEnabled = currentScreen == Screen.Dashboard,
                        drawerContent = {
                            ModalDrawerSheet(
                                drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp),
                                drawerContainerColor = Color.White
                            ) {
                                AppNavigationDrawer(
                                    currentScreen = currentScreen,
                                    onNavigate = { screen ->
                                        coroutineScope.launch { drawerState.close() }
                                        currentScreen = screen
                                    },
                                    onOpenPaywall = {
                                        coroutineScope.launch { drawerState.close() }
                                        paywallSource = AnalyticsHelper.Source.DRAWER
                                        showPaywall = true
                                    },
                                    onRateUs = {
                                        coroutineScope.launch { drawerState.close() }
                                        openPlayStore(context)
                                    },
                                    onShareApp = {
                                        coroutineScope.launch { drawerState.close() }
                                        shareApp(context)
                                    },
                                    onPrivacyPolicy = {
                                        coroutineScope.launch { drawerState.close() }
                                        openPrivacyPolicy(context)
                                    },
                                    onFeedback = {
                                        coroutineScope.launch { drawerState.close() }
                                        sendFeedback(context)
                                    }
                                )
                            }
                        }
                    ) {
                        Scaffold(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding(),
                            bottomBar = {
                                // Duplicates has its own Delete/Share bar that must sit at the very bottom.
                                if (currentScreen != Screen.MediaCategory && currentScreen != Screen.Duplicates) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.White)
                                            .navigationBarsPadding()
                                    ) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                                            color = Color.White,
                                            shadowElevation = 14.dp,
                                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(76.dp)
                                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceAround,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // 1. HOME BUTTON (Large, highly visible round button + Home text)
                                                RoundBottomNavItem(
                                                    title = "Home",
                                                    icon = Icons.Default.Home,
                                                    selected = currentScreen == Screen.Dashboard,
                                                    accentColor = Color(0xFF2563EB),
                                                    onClick = {
                                                        if (currentScreen != Screen.Dashboard) {
                                                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                                                        }
                                                    }
                                                )

                                                // 2. JUNK BUTTON (Large, highly visible round button + Junk text)
                                                RoundBottomNavItem(
                                                    title = "Junk",
                                                    icon = Icons.Default.CleaningServices,
                                                    selected = currentScreen == Screen.Cleaner,
                                                    accentColor = Color(0xFF10B981),
                                                    onClick = {
                                                        if (currentScreen != Screen.Cleaner) {
                                                            navigateWithHomeAd { currentScreen = Screen.Cleaner }
                                                        }
                                                    }
                                                )

                                                // 3. FILES BUTTON (Large, highly visible round button + Files text)
                                                RoundBottomNavItem(
                                                    title = "Files",
                                                    icon = Icons.Default.Folder,
                                                    selected = currentScreen == Screen.FileManager,
                                                    accentColor = Color(0xFF2563EB),
                                                    onClick = {
                                                        if (currentScreen != Screen.FileManager) {
                                                            navigateWithHomeAd { currentScreen = Screen.FileManager }
                                                        }
                                                    }
                                                )
                                            }
                                        }

                                        // Adaptive Banner Ad below the navigation bar on all three tabs
                                        if (!isPremium && isHomeBannerOn) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(Color.White)
                                                    .padding(horizontal = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                BannerAdCard(
                                                    bannerAdKey = BannerAdKey.HOME,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when (currentScreen) {
                                    Screen.Dashboard -> {
                                        DashboardScreen(
                                            uiState = uiState,
                                            viewModel = viewModel,
                                            onNavigateToCleaner = {
                                                navigateWithHomeAd { currentScreen = Screen.Cleaner }
                                            },
                                            onNavigateToApps = {
                                                navigateWithHomeAd { currentScreen = Screen.Apps }
                                            },
                                            onNavigateToCompression = {
                                                navigateWithHomeAd { currentScreen = Screen.Compression }
                                            },
                                            onNavigateToBattery = {
                                                navigateWithHomeAd { currentScreen = Screen.Battery }
                                            },
                                            onNavigateToDuplicates = {
                                                navigateWithHomeAd { currentScreen = Screen.Duplicates }
                                            },
                                            onNavigateToAppUsage = {
                                                navigateWithHomeAd { currentScreen = Screen.AppUsage }
                                            },
                                            onNavigateToFileManager = {
                                                navigateWithHomeAd { currentScreen = Screen.FileManager }
                                            },
                                            onNavigateToMediaCategory = { mediaType ->
                                                navigateWithHomeAd {
                                                    fileManagerViewModel.setMediaType(mediaType)
                                                    currentScreen = Screen.MediaCategory
                                                }
                                            },
                                            onNavigateToPaywall = {
                                                paywallSource = AnalyticsHelper.Source.DASHBOARD
                                                showPaywall = true
                                            },
                                            onOpenDrawer = { coroutineScope.launch { drawerState.open() } }
                                        )
                                    }
                                    Screen.Cleaner -> CacheCleanerScreen(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        onBackClick = {
                                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                                        },
                                        // Clean is the core action: run it immediately, never
                                        // behind an interstitial. Ads stay on navigation only.
                                        onCleanClick = { action -> action() }
                                    )
                                    Screen.Compression -> CompressionScreen(
                                        compressionState = compressionState,
                                        viewModel = viewModel,
                                        onBackClick = {
                                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                                        }
                                    )
                                    Screen.Battery -> BatteryOptimizerScreen(
                                        batteryState = batteryState,
                                        viewModel = viewModel,
                                        onBackClick = {
                                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                                        }
                                    )
                                    Screen.Duplicates -> DuplicateScreen(
                                        viewModel = duplicateViewModel,
                                        onBackClick = {
                                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                                        }
                                    )
                                    Screen.Apps -> AppManagerScreen(
                                        uiState = uiState,
                                        viewModel = viewModel,
                                        onBackClick = {
                                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                                        }
                                    )
                                    Screen.AppUsage -> AppUsageScreen(
                                        viewModel = appUsageViewModel,
                                        onBackClick = {
                                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                                        }
                                    )
                                    Screen.FileManager -> FileManagerDashboard(
                                        viewModel = fileManagerViewModel,
                                        onNavigateBack = {
                                            navigateWithHomeAd { currentScreen = Screen.Dashboard }
                                        },
                                        onCategoryClick = { mediaType ->
                                            navigateWithHomeAd {
                                                fileManagerViewModel.setMediaType(mediaType)
                                                currentScreen = Screen.MediaCategory
                                            }
                                        }
                                    )
                                    Screen.MediaCategory -> MediaCategoryScreen(
                                        viewModel = fileManagerViewModel,
                                        onNavigateBack = { currentScreen = Screen.FileManager }
                                    )
                                }
                            }
                        }
                    }
                }

                if (isHomeAdLoadingDialogVisible) {
                    AdLoadingDialog()
                }
            }
        }
    }

    private fun openPlayStore(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${context.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        }
    }

    private fun shareApp(context: Context) {
        try {
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, "Free up storage and clean junk files with Phone Cleaner: https://play.google.com/store/apps/details?id=${context.packageName}")
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, "Share Phone Cleaner").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(shareIntent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun openPrivacyPolicy(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://policies.google.com/privacy")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun sendFeedback(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:support@phonecleaner.app")
                putExtra(Intent.EXTRA_SUBJECT, "Phone Cleaner Feedback & Support")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

/**
 * Reusable Round Circular Bottom Navigation Item
 * Matches the exact styling of the top Navigation Menu Button (CircleShape, soft border, clean centered icon)
 * with a clean simple title text placed underneath (Home, Junk, Files).
 */
@Composable
private fun RowScope.RoundBottomNavItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color = Color(0xFF2563EB),
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1.0f,
        animationSpec = tween(120),
        label = "round_item_scale"
    )

    val activeBg = if (accentColor == Color(0xFF10B981)) Color(0xFFD1FAE5) else Color(0xFFDBEAFE)

    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Round Circular Button Container with high-visibility border & badge
        Surface(
            shape = CircleShape,
            color = if (selected) activeBg else Color(0xFFF8FAFC),
            border = BorderStroke(
                if (selected) 1.8.dp else 1.dp,
                if (selected) accentColor else Color(0xFFCBD5E1)
            ),
            shadowElevation = if (selected) 3.dp else 0.dp,
            modifier = Modifier
                .scale(scale)
                .size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (selected) accentColor else Color(0xFF475569),
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(3.dp))

        // Large, crisp, bold title text fully visible
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
            color = if (selected) accentColor else Color(0xFF334155),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
