package com.aarush.monofocus.flipclock

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.outlined.Lightbulb as LightbulbOffIcon
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.edit
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.aarush.monofocus.R
import com.aarush.monofocus.timer.PomodoroPhase
import com.aarush.monofocus.timer.TimerStateManager
import com.aarush.monofocus.util.AndroidUtilities.formatTime
import com.aarush.monofocus.util.prefs
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.util.Locale

private enum class FlipClockMode {
    DESK_CLOCK,
    FOCUS_TIMER
}

/**
 * Fullscreen, distraction-free Braun-inspired mechanical flip clock screen.
 *
 * Supports live Desk Clock mode (12h/24h, optional seconds) and live Focus Timer sync
 * (countdown, Pomodoro, and count-up), warm desk-lamp glow, OLED pixel-shift burn-in protection,
 * and tap-to-reveal monochrome controls.
 */
@Composable
fun FlipClockScreen(
    currentTimeLeft: String,
    currentTimerState: String,
    onBackPressed: () -> Unit,
    onPauseTimer: () -> Unit,
    onResumeTimer: () -> Unit,
    onOpenTimerSetup: () -> Unit
) {
    val context = LocalContext.current
    val timerState by TimerStateManager.state.collectAsState()
    val isTimerActive = timerState.isRunning || timerState.isPaused
    val isCountUpMode = timerState.isCountUpMode
    val isBreak = timerState.pomodoroPhase == PomodoroPhase.SHORT_BREAK ||
            timerState.pomodoroPhase == PomodoroPhase.LONG_BREAK ||
            timerState.pomodoroPhase == PomodoroPhase.COUNT_UP_BREAK

    val systemDark = isSystemInDarkTheme()
    var isDarkFace by remember {
        mutableStateOf(prefs.getBoolean("flip_clock_dark_face", systemDark))
    }
    var is24Hour by remember {
        mutableStateOf(prefs.getBoolean("flip_clock_24h", false))
    }
    var showSeconds by remember {
        mutableStateOf(prefs.getBoolean("flip_clock_show_seconds", false))
    }
    var hapticsEnabled by remember {
        mutableStateOf(prefs.getBoolean("flip_clock_haptics", true))
    }
    var lampIntensity by remember {
        mutableFloatStateOf(prefs.getFloat("flip_clock_lamp", 0f))
    }
    var mode by remember {
        mutableStateOf(if (isTimerActive) FlipClockMode.FOCUS_TIMER else FlipClockMode.DESK_CLOCK)
    }
    var showControls by remember { mutableStateOf(true) }
    var interactionNonce by remember { mutableIntStateOf(0) }

    // Live wall clock state
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(mode, showSeconds) {
        while (true) {
            now = LocalTime.now()
            val millisUntilNextSecond = 1000L - (System.currentTimeMillis() % 1000L)
            delay(millisUntilNextSecond.coerceAtLeast(100L))
        }
    }

    // Auto-hide floating controls after 5 seconds of inactivity
    LaunchedEffect(showControls, interactionNonce) {
        if (showControls) {
            delay(5_000L)
            showControls = false
        }
    }

    // Subtle OLED burn-in pixel shift every 5 minutes
    var burnInStep by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(300_000L)
            burnInStep = (burnInStep + 1) % 8
        }
    }
    val shiftCoords = remember(burnInStep) {
        when (burnInStep) {
            0 -> 0 to 0
            1 -> 4 to -3
            2 -> 6 to 2
            3 -> 2 to 5
            4 -> -3 to 4
            5 -> -6 to 0
            6 -> -4 to -4
            else -> 1 to -5
        }
    }
    val shiftX by animateDpAsState(targetValue = shiftCoords.first.dp, animationSpec = tween(1200), label = "oled_x")
    val shiftY by animateDpAsState(targetValue = shiftCoords.second.dp, animationSpec = tween(1200), label = "oled_y")

    // Keep screen awake and hide system bars while in fullscreen flip clock
    DisposableEffect(context, isDarkFace) {
        val activity = context.findActivity()
        val window = activity?.window
        if (window != null) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.isAppearanceLightStatusBars = !isDarkFace
            controller.isAppearanceLightNavigationBars = !isDarkFace
        }
        onDispose {
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Compute displayed card values
    val timerDisplayString = remember(isCountUpMode, isBreak, timerState.focusTimeElapsed, currentTimeLeft) {
        if (isCountUpMode && !isBreak) formatTime(timerState.focusTimeElapsed) else currentTimeLeft
    }

    val (firstVal, secondVal, thirdVal, amPmText, isDecreasing) = remember(
        mode, now, is24Hour, showSeconds, isTimerActive, timerDisplayString, isCountUpMode, isBreak
    ) {
        if (mode == FlipClockMode.FOCUS_TIMER && isTimerActive) {
            val parts = parseTimerDigits(timerDisplayString)
            FlipValues(
                first = parts.first,
                second = parts.second,
                third = parts.third,
                amPm = null,
                isDecreasing = !isCountUpMode || isBreak
            )
        } else {
            val hour24 = now.hour
            val hourDisplay = if (is24Hour) {
                String.format(Locale.US, "%02d", hour24)
            } else {
                val h12 = when {
                    hour24 == 0 -> 12
                    hour24 > 12 -> hour24 - 12
                    else -> hour24
                }
                String.format(Locale.US, "%02d", h12)
            }
            val minuteDisplay = String.format(Locale.US, "%02d", now.minute)
            val secondDisplay = if (showSeconds) String.format(Locale.US, "%02d", now.second) else null
            val period = if (is24Hour) null else if (hour24 < 12) "AM" else "PM"
            FlipValues(
                first = hourDisplay,
                second = minuteDisplay,
                third = secondDisplay,
                amPm = period,
                isDecreasing = false
            )
        }
    }

    val bgColor = if (isDarkFace) Color.Black else Color.White
    val pillContainer = if (isDarkFace) Color(0xE61C1C1E) else Color(0xE6F2F2F7)
    val pillContent = if (isDarkFace) Color(0xFFF5F5F7) else Color(0xFF1D1D1F)
    val pillMuted = if (isDarkFace) Color(0xFF8E8E93) else Color(0xFF6E6E73)
    val activeChipBg = if (isDarkFace) Color(0xFFF5F5F7) else Color(0xFF1D1D1F)
    val activeChipFg = if (isDarkFace) Color(0xFF000000) else Color(0xFFFFFFFF)

    var hasInitializedView by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                showControls = !showControls
                if (showControls) interactionNonce++
            }
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .offset(x = shiftX, y = shiftY),
            factory = { ctx ->
                MonoFlipClockView(ctx).apply {
                    setCompactMode(false)
                    setDarkTheme(isDarkFace, transparentBackground = false)
                    setHapticsEnabled(hapticsEnabled)
                    setLightIntensity(lampIntensity, animate = false)
                    setValues(firstVal, secondVal, thirdVal, amPmText, animate = false, isDecreasing = isDecreasing)
                    hasInitializedView = true
                }
            },
            update = { view ->
                view.setDarkTheme(isDarkFace, transparentBackground = false)
                view.setHapticsEnabled(hapticsEnabled)
                view.setLightIntensity(lampIntensity, animate = true)
                view.setValues(
                    first = firstVal,
                    second = secondVal,
                    third = thirdVal,
                    amPm = amPmText,
                    animate = hasInitializedView,
                    isDecreasing = isDecreasing
                )
            }
        )

        // Top subtle phase pill when in Focus Timer mode
        AnimatedVisibility(
            visible = showControls || (mode == FlipClockMode.FOCUS_TIMER && isTimerActive),
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mode == FlipClockMode.FOCUS_TIMER) {
                    val phaseLabel = when {
                        !isTimerActive -> stringResource(R.string.flip_clock_no_active_timer)
                        timerState.isPaused -> stringResource(R.string.paused_status)
                        currentTimerState == "SHORT_BREAK" ||
                            currentTimerState == "LONG_BREAK" ||
                            currentTimerState == "COUNT_UP_BREAK" -> stringResource(R.string.short_break_label)
                        else -> stringResource(R.string.focus_label)
                    }
                    Surface(
                        shape = CircleShape,
                        color = pillContainer,
                        onClick = {
                            if (!isTimerActive) {
                                onOpenTimerSetup()
                            } else {
                                showControls = true
                                interactionNonce++
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = pillContent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = phaseLabel.uppercase(Locale.getDefault()),
                                color = pillContent,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp
                                )
                            )
                        }
                    }
                }
            }
        }

        // Bottom floating Apple HIG monochrome control dock
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode switch pill (Desk Clock / Focus Timer)
                Surface(
                    shape = CircleShape,
                    color = pillContainer
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ModeChip(
                            label = stringResource(R.string.flip_clock_desk_mode),
                            icon = Icons.Rounded.Schedule,
                            selected = mode == FlipClockMode.DESK_CLOCK,
                            activeBg = activeChipBg,
                            activeFg = activeChipFg,
                            inactiveFg = pillMuted,
                            onClick = {
                                mode = FlipClockMode.DESK_CLOCK
                                interactionNonce++
                            }
                        )
                        ModeChip(
                            label = stringResource(R.string.flip_clock_timer_mode),
                            icon = Icons.Rounded.Timer,
                            selected = mode == FlipClockMode.FOCUS_TIMER,
                            activeBg = activeChipBg,
                            activeFg = activeChipFg,
                            inactiveFg = pillMuted,
                            onClick = {
                                mode = FlipClockMode.FOCUS_TIMER
                                interactionNonce++
                            }
                        )
                    }
                }

                // Utility controls dock
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = pillContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = onBackPressed) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = pillContent
                            )
                        }

                        if (mode == FlipClockMode.FOCUS_TIMER && isTimerActive) {
                            IconButton(
                                onClick = {
                                    if (timerState.isPaused) onResumeTimer() else onPauseTimer()
                                    interactionNonce++
                                }
                            ) {
                                Icon(
                                    imageVector = if (timerState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                                    contentDescription = if (timerState.isPaused) "Resume" else "Pause",
                                    tint = pillContent
                                )
                            }
                        } else if (mode == FlipClockMode.DESK_CLOCK) {
                            Surface(
                                shape = CircleShape,
                                color = if (is24Hour) activeChipBg else Color.Transparent,
                                onClick = {
                                    is24Hour = !is24Hour
                                    prefs.edit { putBoolean("flip_clock_24h", is24Hour) }
                                    interactionNonce++
                                }
                            ) {
                                Text(
                                    text = if (is24Hour) "24H" else "12H",
                                    color = if (is24Hour) activeChipFg else pillContent,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (showSeconds) activeChipBg else Color.Transparent,
                                onClick = {
                                    showSeconds = !showSeconds
                                    prefs.edit { putBoolean("flip_clock_show_seconds", showSeconds) }
                                    interactionNonce++
                                }
                            ) {
                                Text(
                                    text = "SEC",
                                    color = if (showSeconds) activeChipFg else pillContent,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        // Warm desk lamp glow cycle (0% -> 45% -> 85%)
                        IconButton(
                            onClick = {
                                lampIntensity = when {
                                    lampIntensity < 0.1f -> 0.45f
                                    lampIntensity < 0.7f -> 0.85f
                                    else -> 0f
                                }
                                prefs.edit { putFloat("flip_clock_lamp", lampIntensity) }
                                interactionNonce++
                            }
                        ) {
                            Icon(
                                imageVector = if (lampIntensity > 0f) Icons.Rounded.Lightbulb else Icons.Outlined.LightbulbOffIcon,
                                contentDescription = stringResource(R.string.flip_clock_lamp_glow),
                                tint = if (lampIntensity > 0f) Color(0xFFFFC850) else pillContent
                            )
                        }

                        // OLED Dark / Paper Light face toggle
                        IconButton(
                            onClick = {
                                isDarkFace = !isDarkFace
                                prefs.edit { putBoolean("flip_clock_dark_face", isDarkFace) }
                                interactionNonce++
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contrast,
                                contentDescription = stringResource(R.string.flip_clock_invert_theme),
                                tint = pillContent
                            )
                        }

                        // Mechanical click haptic toggle
                        IconButton(
                            onClick = {
                                hapticsEnabled = !hapticsEnabled
                                prefs.edit { putBoolean("flip_clock_haptics", hapticsEnabled) }
                                interactionNonce++
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Vibration,
                                contentDescription = stringResource(R.string.flip_clock_haptics),
                                tint = if (hapticsEnabled) pillContent else pillMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    activeBg: Color,
    activeFg: Color,
    inactiveFg: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (selected) activeBg else Color.Transparent,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) activeFg else inactiveFg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = if (selected) activeFg else inactiveFg,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
            )
        }
    }
}

internal data class ParsedTimerDigits(
    val first: String,
    val second: String,
    val third: String?
)

private data class FlipValues(
    val first: String,
    val second: String,
    val third: String?,
    val amPm: String?,
    val isDecreasing: Boolean
)

/**
 * Splits a formatted timer string ("MM:SS" or "HH:MM:SS") into 2 or 3 two-digit strings.
 */
internal fun parseTimerDigits(formatted: String): ParsedTimerDigits {
    val parts = formatted.split(":").map { it.trim().padStart(2, '0') }
    return when {
        parts.size >= 3 -> ParsedTimerDigits(parts[0], parts[1], parts[2])
        parts.size == 2 -> ParsedTimerDigits(parts[0], parts[1], null)
        else -> ParsedTimerDigits("00", "00", null)
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
