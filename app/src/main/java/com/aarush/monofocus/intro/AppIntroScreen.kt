package com.aarush.monofocus.intro

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import com.aarush.monofocus.R
import com.aarush.monofocus.accessibility.BlockerService
import com.aarush.monofocus.appintro.AppIntro
import com.aarush.monofocus.appintro.IntroPage
import com.aarush.monofocus.routine.Routines
import com.aarush.monofocus.ui.MonoFocusTheme
import com.aarush.monofocus.util.hasDndPermission
import com.aarush.monofocus.util.hasUsageStatsPermission
import com.aarush.monofocus.util.isAccessibilityServiceEnabledForBlocker
import com.aarush.monofocus.util.prefs

class AppIntroActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MonoFocusTheme {
                AppIntroScreen()
            }
            BackHandler {}
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("BatteryLife")
@Composable
fun AppIntroScreen() {
    val ctx = LocalContext.current
    val activity = ctx as? ComponentActivity
    val powerManager = remember { ctx.getSystemService(Context.POWER_SERVICE) as PowerManager }
    val blockerConnected by BlockerService.connectionState.collectAsState()

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {}

    val onFinish = {
        prefs.edit { putBoolean("first_run", false) }
        activity?.finish()
        Unit
    }

    var showAccessibilityDialog by remember { mutableStateOf(false) }
    var showUsageDialog by remember { mutableStateOf(false) }

    LaunchedEffect(blockerConnected) {
        if (blockerConnected) showAccessibilityDialog = false
    }

    val surfaceBg = MaterialTheme.colorScheme.background
    val surfaceAlt = MaterialTheme.colorScheme.surfaceContainerLow
    val contentFg = MaterialTheme.colorScheme.onBackground

    val pages = listOfNotNull(
        IntroPage(
            title = stringResource(R.string.app_name),
            description = stringResource(R.string.app_description),
            icon = Icons.Rounded.CenterFocusStrong,
            backgroundColor = surfaceBg,
            contentColor = contentFg,
            onNext = { true }
        ),
        IntroPage(
            title = stringResource(R.string.accessibility_service),
            description = stringResource(R.string.accessibility_service_description),
            icon = Icons.Rounded.AccessibilityNew,
            backgroundColor = surfaceAlt,
            contentColor = contentFg,
            onNext = {
                if (!ctx.isAccessibilityServiceEnabledForBlocker() || !blockerConnected) {
                    showAccessibilityDialog = true
                    false
                } else true
            }
        ),
        IntroPage(
            title = stringResource(R.string.app_usage_statistics),
            description = stringResource(R.string.app_usage_statistics_description),
            icon = Icons.Rounded.QueryStats,
            backgroundColor = surfaceBg,
            contentColor = contentFg,
            onNext = {
                if (!ctx.hasUsageStatsPermission()) {
                    showUsageDialog = true
                    false
                } else true
            }
        ),
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            IntroPage(
                title = stringResource(R.string.notification_permission),
                description = stringResource(R.string.notification_permission_description),
                icon = Icons.Rounded.NotificationsActive,
                backgroundColor = surfaceAlt,
                contentColor = contentFg,
                onNext = {
                    val granted = ContextCompat.checkSelfPermission(
                        ctx, Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        false
                    } else true
                }
            )
        } else null,
        IntroPage(
            title = stringResource(R.string.battery_optimization_exception),
            description = stringResource(R.string.battery_optimization_exception_description),
            icon = Icons.Rounded.BatteryChargingFull,
            backgroundColor = surfaceBg,
            contentColor = contentFg,
            onNext = {
                if (!powerManager.isIgnoringBatteryOptimizations(ctx.packageName)) {
                    ctx.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                            data = "package:${ctx.packageName}".toUri()
                        }
                    )
                    false
                } else {
                    Routines.saveAll(Routines.createDefaults(), ctx)
                    prefs.edit { putBoolean("first_run", false) }
                    true
                }
            }
        ),
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !ctx.hasDndPermission()) {
            IntroPage(
                title = stringResource(R.string.do_not_disturb_permission),
                description = stringResource(R.string.do_not_disturb_permission_description),
                icon = Icons.Rounded.DoNotDisturbOn,
                backgroundColor = surfaceAlt,
                contentColor = contentFg,
                onNext = {
                    if (!ctx.hasDndPermission()) {
                        ctx.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
                        false
                    } else true
                }
            )
        } else null
    )

    AppIntro(
        pages = pages,
        onFinish = onFinish,
        onSkip = { activity?.finishAffinity() },
        showSkipButton = false,
        useAnimatedPager = true,
        nextButtonText = stringResource(R.string.next),
        finishButtonText = stringResource(R.string.get_started)
    )

    if (showAccessibilityDialog) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDialog = false },
            title = { Text(stringResource(R.string.accessibility_service)) },
            text = {
                Text(
                    stringResource(
                        if (ctx.isAccessibilityServiceEnabledForBlocker()) {
                            R.string.accessibility_service_not_running_description
                        } else {
                            R.string.accessibility_service_description
                        }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAccessibilityDialog = false
                        ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.open_accessibility_settings))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAccessibilityDialog = false },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showUsageDialog) {
        AlertDialog(
            onDismissRequest = { showUsageDialog = false },
            title = { Text(stringResource(R.string.usage_access)) },
            text = { Text(stringResource(R.string.usage_access_description)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUsageDialog = false
                        ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.agree))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUsageDialog = false },
                    shapes = ButtonDefaults.shapes()
                ) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
