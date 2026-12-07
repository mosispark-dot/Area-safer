package com.arfa_zuha.phonecleaner.ms321.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arfa_zuha.phonecleaner.ms321.R
import com.arfa_zuha.phonecleaner.ms321.data.AppUsageRepository
import com.arfa_zuha.phonecleaner.ms321.data.MediaType
import com.arfa_zuha.phonecleaner.ms321.viewmodel.CleanerUiState
import com.arfa_zuha.phonecleaner.ms321.viewmodel.CleanerViewModel

@Composable
fun DashboardScreen(
    uiState: CleanerUiState,
    viewModel: CleanerViewModel,
    onNavigateToCleaner: () -> Unit,
    onNavigateToApps: () -> Unit,
    onNavigateToCompression: () -> Unit = {},
    onNavigateToBattery: () -> Unit = {},
    onNavigateToDuplicates: () -> Unit = {},
    onNavigateToAppUsage: () -> Unit = {},
    onNavigateToFileManager: () -> Unit = {},
    onNavigateToMediaCategory: (MediaType) -> Unit = {},
    onNavigateToPaywall: () -> Unit = {},
    onOpenDrawer: () -> Unit = {}
) {
    val storage = uiState.storageInfo

    // Ultra-smooth orbital, pulse & levitation animations for hero cleaner
    val infiniteTransition = rememberInfiniteTransition(label = "hero_anim")

    val orbitRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_rot"
    )

    val counterOrbitRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_orbit_rot"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val pulseGlowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.60f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_glow"
    )

    val floatingOffset by infiniteTransition.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floating_offset"
    )

    val bubbleFloat by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bubble_float"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Clean Top Header with Hamburger Menu + Branding Logo + VIP PRO Button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Left Navigation Drawer Menu Toggle
                Surface(
                    onClick = onOpenDrawer,
                    shape = CircleShape,
                    color = Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Open Navigation Menu",
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.2.dp, Color(0xFF10B981), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ai_cleaner_icon),
                        contentDescription = "Phone Cleaner Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column {
                    Text(
                        text = "Phone Cleaner",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A)
                    )
                    Text(
                        text = "Storage & Memory Optimizer",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B)
                    )
                }
            }

            // Circular VIP Premium Crown Icon Button (Directly opens Paywall)
            val proInteraction = remember { MutableInteractionSource() }
            val isProPressed by proInteraction.collectIsPressedAsState()
            val proScale by animateFloatAsState(
                targetValue = if (isProPressed) 0.88f else 1.0f,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "pro_scale"
            )

            Box(
                modifier = Modifier
                    .graphicsLayer { scaleX = proScale; scaleY = proScale }
                    .size(38.dp)
                    .shadow(elevation = 2.dp, shape = CircleShape, spotColor = Color(0xFFFFB300))
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFFFFE082),
                                Color(0xFFFFB300),
                                Color(0xFFFF8F00)
                            )
                        )
                    )
                    .clickable(
                        interactionSource = proInteraction,
                        indication = null,
                        onClick = onNavigateToPaywall
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WorkspacePremium,
                    contentDescription = "VIP Premium",
                    tint = Color(0xFF261C02),
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Smart Clean Hero Animation Widget with Left (Total Space) and Right (Free Space) Pure Text
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 0.dp, bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                // LEFT: Total Space (Compact, Small & Smart Typography)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Text(
                        text = "Total Space",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        letterSpacing = 0.1.sp
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = if (storage != null && storage.totalBytes > 0) viewModel.formatBytes(storage.totalBytes) else "--",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(0.8.dp, Color(0xFFBFDBFE))
                    ) {
                        Text(
                            text = if (storage != null && storage.totalBytes > 0) "${storage.usedPercentage.toInt()}% Used" else "Storage",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF2563EB),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }

                // CENTER: Hero Dial Animation (Spacious ~152dp)
                Box(
                    modifier = Modifier.size(152.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // 1. Ambient Breathing Radial Energy Aura
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .graphicsLayer {
                                scaleX = pulseScale
                                scaleY = pulseScale
                                alpha = pulseGlowAlpha
                            }
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF10B981).copy(alpha = 0.55f),
                                        Color(0xFF06B6D4).copy(alpha = 0.30f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )

                    // 2. High-Tech Precision Radar Track & Orbiting Glowing Arcs
                    Canvas(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val outerRadius = size.minDimension / 2f - 6.dp.toPx()
                        val innerRadius = outerRadius - 8.dp.toPx()

                        // (a) Circular dashed tech instrument track
                        drawCircle(
                            color = Color(0xFFCBD5E1).copy(alpha = 0.6f),
                            radius = outerRadius,
                            center = center,
                            style = Stroke(
                                width = 1.2.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
                            )
                        )

                        // (b) Primary Glowing Clockwise Arc with Neon Cyan/Emerald Sweep
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.35f to Color(0xFF06B6D4).copy(alpha = 0.25f),
                                0.70f to Color(0xFF06B6D4),
                                1.0f to Color(0xFF10B981)
                            ),
                            startAngle = orbitRotation,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                            size = Size(outerRadius * 2f, outerRadius * 2f),
                            style = Stroke(width = 3.6.dp.toPx(), cap = StrokeCap.Round)
                        )

                        // (c) Leading Comet Head Glowing Node
                        val leadingAngleRad = Math.toRadians((orbitRotation + 140f).toDouble())
                        val cometX = center.x + outerRadius * Math.cos(leadingAngleRad).toFloat()
                        val cometY = center.y + outerRadius * Math.sin(leadingAngleRad).toFloat()

                        drawCircle(
                            color = Color(0xFF10B981).copy(alpha = 0.35f),
                            radius = 7.dp.toPx(),
                            center = Offset(cometX, cometY)
                        )
                        drawCircle(
                            color = Color(0xFFE0F2FE),
                            radius = 3.dp.toPx(),
                            center = Offset(cometX, cometY)
                        )

                        // (d) Secondary Counter-Rotating Energy Arc
                        drawArc(
                            brush = Brush.sweepGradient(
                                0.0f to Color.Transparent,
                                0.5f to Color(0xFF10B981).copy(alpha = 0.25f),
                                1.0f to Color(0xFF38BDF8)
                            ),
                            startAngle = counterOrbitRotation,
                            sweepAngle = 100f,
                            useCenter = false,
                            topLeft = Offset(center.x - innerRadius, center.y - innerRadius),
                            size = Size(innerRadius * 2f, innerRadius * 2f),
                            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // 3. Central Glassmorphic Hub (Elevated 3D core with tactile button)
                    Box(
                        modifier = Modifier
                            .size(108.dp)
                            .shadow(
                                elevation = 5.dp,
                                shape = CircleShape,
                                spotColor = Color(0x3310B981),
                                ambientColor = Color(0x140F172A)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.White,
                                        Color(0xFFF8FAFC),
                                        Color(0xFFF0FDF4)
                                    )
                                )
                            )
                            .border(
                                width = 1.2.dp,
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        Color(0xFF10B981).copy(alpha = 0.40f),
                                        Color(0xFF38BDF8).copy(alpha = 0.35f),
                                        Color(0xFF10B981).copy(alpha = 0.40f)
                                    )
                                ),
                                shape = CircleShape
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onNavigateToCleaner
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Floating animated Broom Icon with soft levitation
                            Icon(
                                imageVector = Icons.Default.CleaningServices,
                                contentDescription = "Quick Phone Cleaner",
                                tint = Color(0xFF10B981),
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer { translationY = floatingOffset }
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            // Dynamic Junk / Cache Size or Title
                            val junkDisplay = if (storage != null && storage.cacheBytes > 0) {
                                viewModel.formatBytes(storage.cacheBytes)
                            } else {
                                "Junk Files"
                            }

                            Text(
                                text = junkDisplay,
                                fontSize = if (storage != null && storage.cacheBytes > 0) 12.5.sp else 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                letterSpacing = 0.2.sp
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            // Handsome & Smart Action Button (Rich gradient + spring press)
                            val cleanInteraction = remember { MutableInteractionSource() }
                            val isCleanPressed by cleanInteraction.collectIsPressedAsState()
                            val cleanScale by animateFloatAsState(
                                targetValue = if (isCleanPressed) 0.90f else 1.0f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "inner_clean_scale"
                            )

                            Surface(
                                onClick = onNavigateToCleaner,
                                interactionSource = cleanInteraction,
                                shape = RoundedCornerShape(13.dp),
                                shadowElevation = 2.5.dp,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .width(76.dp)
                                    .height(26.dp)
                                    .graphicsLayer { scaleX = cleanScale; scaleY = cleanScale }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                colors = listOf(
                                                    Color(0xFF10B981),
                                                    Color(0xFF059669)
                                                )
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                             imageVector = Icons.Default.Bolt,
                                             contentDescription = null,
                                             tint = Color.White,
                                             modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                             text = "Clean",
                                             fontSize = 11.sp,
                                             fontWeight = FontWeight.ExtraBold,
                                             color = Color.White,
                                             letterSpacing = 0.2.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // RIGHT: Free Space (Compact, Small & Smart Typography)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(top = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top
                ) {
                    Text(
                        text = "Free Space",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        letterSpacing = 0.1.sp
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = if (storage != null && storage.freeBytes > 0) viewModel.formatBytes(storage.freeBytes) else "--",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF0F172A)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(0.8.dp, Color(0xFFA7F3D0))
                    ) {
                        Text(
                            text = if (storage != null && storage.totalBytes > 0) "${(100 - storage.usedPercentage).toInt()}% Free" else "Available",
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF059669),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                        )
                    }
                }
            }

            // Ambient Floating Light Bubbles underneath the hero animation (Decent, calm, very light)
            LightBubblesUnderDial(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(30.dp)
                    .padding(top = 2.dp),
                progress = bubbleFloat
            )

            // High-Tech Decent Status Capsule Underneath Dial
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFF1F5F9).copy(alpha = 0.85f))
                    .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .graphicsLayer { alpha = pulseGlowAlpha }
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
                Text(
                    text = "Quick Optimizer • Tap clean to boost phone",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF64748B)
                )
            }
        }

        val sixMonthsAgo = remember { System.currentTimeMillis() - (180L * 24L * 60L * 60L * 1000L) }
        val context = LocalContext.current
        val hasUsagePermission = remember(context) { AppUsageRepository.hasUsagePermission(context) }
        val unusedAppsCount = remember(uiState.installedApps, sixMonthsAgo, hasUsagePermission) {
            if (!hasUsagePermission) 0
            else uiState.installedApps.count { app ->
                !app.isSystemApp &&
                        app.lastTimeUsed != -1L &&
                        (app.firstInstallTime <= 0L || app.firstInstallTime < sixMonthsAgo) &&
                        (app.lastTimeUsed <= 0L || app.lastTimeUsed < sixMonthsAgo)
            }
        }

        // Section 1: Cleaner & Optimizer Tools
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Cleaner & Performance Tools",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )

            // Row 1: Junk Cleaner & Duplicate Files
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InteractiveFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "Junk Cleaner",
                    icon = Icons.Default.CleaningServices,
                    accentColor = Color(0xFFEA580C), // Soft Warm Coral
                    onClick = onNavigateToCleaner
                )

                InteractiveFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "Duplicate Files",
                    icon = Icons.Default.CopyAll,
                    accentColor = Color(0xFF2563EB), // Clean Royal Blue
                    onClick = onNavigateToDuplicates
                )
            }

            // Row 2: Photo/Media Compressor & Battery Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InteractiveFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "Compressions",
                    icon = Icons.Default.FolderZip,
                    accentColor = Color(0xFF7C3AED), // Soft Modern Purple
                    onClick = onNavigateToCompression
                )

                InteractiveFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "Battery Info",
                    icon = Icons.Default.BatteryChargingFull,
                    accentColor = Color(0xFF0891B2), // Clean Cyan
                    onClick = onNavigateToBattery
                )
            }
        }

        // Section 2: Management & Storage Tools
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Management & Storage",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A)
            )

            // Row 3: App Usage & File Manager
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InteractiveFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "App Usage",
                    icon = Icons.Default.BarChart,
                    accentColor = Color(0xFF059669), // Soft Emerald Green
                    onClick = onNavigateToAppUsage
                )

                InteractiveFeatureCard(
                    modifier = Modifier.weight(1f),
                    title = "File Manager",
                    icon = Icons.Default.FolderSpecial,
                    accentColor = Color(0xFFD97706), // Soft Amber Gold
                    onClick = onNavigateToFileManager
                )
            }

            // Row 4: Unused Apps Manager
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InteractiveFeatureCard(
                    modifier = Modifier.fillMaxWidth(),
                    title = "Unused Apps Manager",
                    icon = Icons.Default.PhoneAndroid,
                    accentColor = Color(0xFF0D9488), // Soft Teal Mint
                    onClick = onNavigateToApps
                )
            }
        }

        // Section 3: Storage Breakdown in ONE Unified Light Color
        if (storage != null) {
            val unifiedLightColor = Color(0xFF60A5FA) // Completely light pastel blue

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Storage Breakdown",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Icon(
                            imageVector = Icons.Default.DonutLarge,
                            contentDescription = null,
                            tint = unifiedLightColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    CategoryProgressRow(
                        label = "Images & Photos",
                        size = viewModel.formatBytes(storage.imagesBytes),
                        fraction = 0.25f,
                        icon = Icons.Default.PhotoLibrary,
                        accentColor = unifiedLightColor,
                        onClick = { onNavigateToMediaCategory(MediaType.IMAGE) }
                    )
                    CategoryProgressRow(
                        label = "Videos & Media",
                        size = viewModel.formatBytes(storage.videosBytes),
                        fraction = 0.35f,
                        icon = Icons.Default.VideoLibrary,
                        accentColor = unifiedLightColor,
                        onClick = { onNavigateToMediaCategory(MediaType.VIDEO) }
                    )
                    CategoryProgressRow(
                        label = "Audio & Music",
                        size = viewModel.formatBytes(storage.audioBytes),
                        fraction = 0.10f,
                        icon = Icons.Default.LibraryMusic,
                        accentColor = unifiedLightColor,
                        onClick = { onNavigateToMediaCategory(MediaType.AUDIO) }
                    )
                    CategoryProgressRow(
                        label = "Documents",
                        size = viewModel.formatBytes(storage.documentsBytes),
                        fraction = 0.10f,
                        icon = Icons.Default.Description,
                        accentColor = unifiedLightColor,
                        onClick = { onNavigateToMediaCategory(MediaType.DOCUMENT) }
                    )
                    CategoryProgressRow(
                        label = "Junk & Temp Files",
                        size = viewModel.formatBytes(storage.cacheBytes),
                        fraction = 0.05f,
                        icon = Icons.Default.DeleteSweep,
                        accentColor = unifiedLightColor,
                        onClick = onNavigateToCleaner
                    )
                }
            }
        }
    }
}

/**
 * Smart, Light & Professional Feature Card
 * Features:
 * - Centered 52dp soft-tint pastel squircle badge with crisp 26dp colored icon
 * - Clean subtle border (no harsh neons)
 * - Centered bold, legible title with neutral subtitle
 * - Tactile spring bounce feedback
 */
@Composable
fun InteractiveFeatureCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "feature_card_scale"
    )

    Card(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp, pressedElevation = 0.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Centered Soft Pastel Circle Pod with Crisp Colored Icon
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Centered Title
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Optional Subtitle (if provided)
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Backward compatibility overload
 */
@Composable
fun InteractiveFeatureCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    gradientColors: List<Color>,
    onClick: () -> Unit
) {
    InteractiveFeatureCard(
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        icon = icon,
        accentColor = gradientColors.firstOrNull() ?: MaterialTheme.colorScheme.primary,
        onClick = onClick
    )
}

/**
 * Backward compatibility overload
 */
@Composable
fun InteractiveFeatureCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    onClick: () -> Unit
) {
    InteractiveFeatureCard(
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        icon = icon,
        accentColor = MaterialTheme.colorScheme.primary,
        onClick = onClick
    )
}

/**
 * Backward compatibility overload for InteractiveFeatureCardWithDrawable
 */
@Composable
fun InteractiveFeatureCardWithDrawable(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String? = null,
    drawableRes: Int,
    onClick: () -> Unit
) {
    InteractiveFeatureCard(
        modifier = modifier,
        title = title,
        subtitle = subtitle,
        icon = Icons.Default.CleaningServices,
        accentColor = Color(0xFFEA580C),
        onClick = onClick
    )
}

@Composable
fun CategoryProgressRow(
    label: String,
    size: String,
    fraction: Float,
    icon: ImageVector = Icons.Default.Folder,
    accentColor: Color = Color(0xFF60A5FA),
    onClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(vertical = 2.dp, horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E293B)
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "View Section",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = size,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = accentColor,
            trackColor = accentColor.copy(alpha = 0.12f)
        )
    }
}

/**
 * Ambient light, delicate bubbles floating gently underneath the hero cleaner animation.
 * Soft translucent pastel spheres with subtle specular highlight glints.
 */
@Composable
private fun LightBubblesUnderDial(
    modifier: Modifier = Modifier,
    progress: Float
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val bubbleConfigs = listOf(
            Triple(0.18f, 10.dp.toPx(), Color(0xFF10B981)),
            Triple(0.28f, 7.dp.toPx(), Color(0xFF38BDF8)),
            Triple(0.40f, 13.dp.toPx(), Color(0xFF06B6D4)),
            Triple(0.52f, 8.dp.toPx(), Color(0xFF10B981)),
            Triple(0.63f, 12.dp.toPx(), Color(0xFF38BDF8)),
            Triple(0.74f, 6.5.dp.toPx(), Color(0xFF10B981)),
            Triple(0.85f, 11.dp.toPx(), Color(0xFF06B6D4))
        )

        bubbleConfigs.forEachIndexed { index, (xRatio, radius, color) ->
            val phase = (progress + index * 0.14f) % 1.0f
            val currentY = height * (1.0f - phase)
            val lateralDrift = kotlin.math.sin((phase * 2 * kotlin.math.PI + index).toDouble()).toFloat() * 10.dp.toPx()
            val currentX = (width * xRatio) + lateralDrift

            // Bilkul light alpha (0.08 to 0.18 max)
            val alpha = (kotlin.math.sin(phase * kotlin.math.PI).toFloat() * 0.16f).coerceIn(0f, 0.20f)

            if (alpha > 0.015f) {
                // Soft translucent body gradient
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            color.copy(alpha = alpha * 0.5f),
                            color.copy(alpha = alpha * 0.9f),
                            color.copy(alpha = 0f)
                        ),
                        center = Offset(currentX, currentY),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(currentX, currentY)
                )

                // Delicate outer bubble rim stroke
                drawCircle(
                    color = color.copy(alpha = alpha * 0.95f),
                    radius = radius * 0.92f,
                    center = Offset(currentX, currentY),
                    style = Stroke(width = 0.9.dp.toPx())
                )

                // Tiny specular highlight glint
                val glintX = currentX - radius * 0.32f
                val glintY = currentY - radius * 0.32f
                drawCircle(
                    color = Color.White.copy(alpha = alpha * 1.6f),
                    radius = radius * 0.22f,
                    center = Offset(glintX, glintY)
                )
            }
        }
    }
}
