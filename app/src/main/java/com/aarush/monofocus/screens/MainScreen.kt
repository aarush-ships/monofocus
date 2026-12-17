package com.aarush.monofocus.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassEmpty
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aarush.monofocus.R
import com.aarush.monofocus.accessibility.BlockerService
import com.aarush.monofocus.timer.TimerStateManager
import com.aarush.monofocus.ui.Typography
import com.aarush.monofocus.util.isAccessibilityServiceEnabledForBlocker
import com.aarush.monofocus.util.isBlockerServiceOperational
import com.aarush.monofocus.util.prefs
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeContent(
    onNavigateToTimer: () -> Unit,
    onNavigateToUsage: () -> Unit,
    onNavigateToRoutines: () -> Unit,
    onNavigateToWhitelist: () -> Unit,
    onNavigateToWebsiteBlocklist: () -> Unit,
    onNavigateToMindfulLaunch: () -> Unit,
    onNavigateToFlipClock: () -> Unit = {},
    onNavigateToIntro: () -> Unit,
    onRequestAccessibility: () -> Unit,
    @Suppress("UNUSED_PARAMETER") slideProgress: Float = 0f,
    onSlideProgressChange: (Float) -> Unit = {},
    currentTimeLeft: String = "00:00",
    currentTimerState: String = "FOCUS",
    whitelistedAppsCount: Int = 0,
    mindfulAppsCount: Int = 0,
    isMindfulLaunchEnabled: Boolean = false,
    dailyUsageText: String = "0m today"
) {
    val ctx = LocalContext.current
    val timerState by TimerStateManager.state.collectAsState()
    val blockerConnected by BlockerService.connectionState.collectAsState()
    var showServiceWarning by remember { mutableStateOf(false) }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )

    LaunchedEffect(Unit) {
        if (prefs.getBoolean("first_run", true)) {
            onNavigateToIntro()
        }
    }

    LaunchedEffect(blockerConnected) {
        if (blockerConnected) {
            showServiceWarning = false
        } else {
            delay(1_500)
            showServiceWarning = ctx.isAccessibilityServiceEnabledForBlocker() && !BlockerService.isConnected
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0),
        topBar = {
            LargeTopAppBar(
                title = {
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1).sp
                        )
                    )
                },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.surface
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Spacer(Modifier.height(2.dp))

            if (showServiceWarning) {
                Card(
                    onClick = onRequestAccessibility,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.accessibility_service_not_running),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = stringResource(R.string.accessibility_service_not_running_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            FocusHeader(
                onSlideProgress = onSlideProgressChange,
                onClick = {
                    if (ctx.isBlockerServiceOperational()) onNavigateToTimer()
                    else onRequestAccessibility()
                }
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToUsage)
                            .padding(vertical = 18.dp, horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.app_usage),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = dailyUsageText,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 14.dp)
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onNavigateToWhitelist)
                            .padding(vertical = 18.dp, horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = stringResource(R.string.whitelist_apps),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = LocalResources.current.getQuantityString(
                                    R.plurals.whitelisted_apps,
                                    whitelistedAppsCount,
                                    whitelistedAppsCount
                                ),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Text(
                text = "Controls & Limits",
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp)
            )

            val isTimerActive = timerState.isRunning || timerState.isPaused
            val stateText = when (currentTimerState) {
                "SHORT_BREAK" -> stringResource(R.string.short_break_label)
                "LONG_BREAK" -> stringResource(R.string.long_break_label)
                else -> stringResource(R.string.focus_label)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                HomeNavigationRow(
                    title = stringResource(R.string.routines),
                    subtitle = stringResource(R.string.sample_routine),
                    icon = Icons.AutoMirrored.Rounded.EventNote,
                    index = 0,
                    totalItems = 5,
                    onClick = onNavigateToRoutines
                )

                HomeNavigationRow(
                    title = stringResource(R.string.website_blocklist),
                    subtitle = stringResource(R.string.website_blocklist_desc),
                    icon = Icons.Rounded.Public,
                    index = 1,
                    totalItems = 5,
                    onClick = onNavigateToWebsiteBlocklist
                )

                HomeNavigationRow(
                    title = stringResource(R.string.mindful_launch),
                    subtitle = if (!isMindfulLaunchEnabled) {
                        stringResource(R.string.disabled)
                    } else {
                        LocalResources.current.getQuantityString(
                            R.plurals.mindful_apps_count,
                            mindfulAppsCount,
                            mindfulAppsCount
                        )
                    },
                    icon = Icons.Rounded.HourglassEmpty,
                    index = 2,
                    totalItems = 5,
                    iconTint = if (isMindfulLaunchEnabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    onClick = onNavigateToMindfulLaunch
                )

                HomeNavigationRow(
                    title = if (isTimerActive) stateText else stringResource(R.string.pomodoro),
                    subtitle = when {
                        !isTimerActive -> stringResource(R.string.start_focus_session)
                        timerState.isPaused -> stringResource(R.string.paused_focus_session, currentTimeLeft)
                        else -> stringResource(R.string.in_progress_focus_session, currentTimeLeft)
                    },
                    icon = when {
                        timerState.isPaused -> Icons.Rounded.Pause
                        timerState.isRunning -> Icons.Rounded.PlayArrow
                        else -> Icons.Rounded.Timer
                    },
                    index = 3,
                    totalItems = 5,
                    titleColor = if (isTimerActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    iconTint = if (isTimerActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                    trailingTint = if (isTimerActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = onNavigateToTimer
                )

                HomeNavigationRow(
                    title = stringResource(R.string.flip_clock_title),
                    subtitle = stringResource(R.string.flip_clock_subtitle),
                    icon = Icons.Rounded.Schedule,
                    index = 4,
                    totalItems = 5,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onNavigateToFlipClock
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
fun FocusHeader(
    onSlideProgress: (Float) -> Unit,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        HoldToFocusAnchor(onProgressChanged = onSlideProgress, onTrigger = onClick)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.focus_mode),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontFamily = Typography.DMSerif
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Hold the ring to start a focus session",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun HoldToFocusAnchor(
    onProgressChanged: (Float) -> Unit,
    onTrigger: () -> Unit
) {
    var isPressing by remember { mutableStateOf(false) }
    val progressAnim = remember { Animatable(0f) }

    val activeColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val coreColor by animateColorAsState(
        targetValue = if (isPressing) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        animationSpec = tween(durationMillis = 120),
        label = "core_color"
    )

    LaunchedEffect(progressAnim.value) {
        onProgressChanged(progressAnim.value)
        if (progressAnim.value >= 1f) {
            isPressing = false
            onTrigger()
            progressAnim.snapTo(0f)
        }
    }

    LaunchedEffect(isPressing) {
        if (isPressing) {
            progressAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(900, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))
            )
        } else if (progressAnim.value < 1f) {
            progressAnim.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessHigh
                )
            )
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(160.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        try {
                            isPressing = true
                            awaitRelease()
                        } finally {
                            isPressing = false
                        }
                    }
                )
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.5.dp.toPx()
            drawCircle(color = trackColor, style = Stroke(width = stroke))
            drawArc(
                color = activeColor,
                startAngle = -90f,
                sweepAngle = progressAnim.value * 360f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }

        Surface(
            modifier = Modifier.size(144.dp),
            shape = CircleShape,
            color = coreColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Rounded.CenterFocusStrong,
                    contentDescription = null,
                    modifier = Modifier.size(26.dp),
                    tint = if (isPressing) activeColor else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isPressing) "FOCUSING..." else "START FOCUS",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    ),
                    color = if (isPressing) activeColor else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HomeNavigationRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    index: Int,
    totalItems: Int,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    trailingTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit
) {
    val shape = when {
        totalItems == 1 -> RoundedCornerShape(20.dp)
        index == 0 -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
        index == totalItems - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
        else -> RoundedCornerShape(6.dp)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        ListItem(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(4.dp),
            headlineContent = {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = titleColor)
            },
            supportingContent = {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
            },
            leadingContent = {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = iconTint
                )
            },
            trailingContent = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null,
                    tint = trailingTint
                )
            },
            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
        )
    }
}
