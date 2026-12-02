package com.aarush.monofocus

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.UserManager
import android.util.Log
import androidx.compose.material3.ColorScheme
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.aarush.monofocus.audio.FocusAudioManager
import com.aarush.monofocus.receivers.DailySummaryScheduler
import com.aarush.monofocus.services.routines.RoutineAlarmScheduler
import com.aarush.monofocus.services.routines.RoutineSessionManager
import com.aarush.monofocus.util.AppLimits
import com.aarush.monofocus.util.FocusStats
import com.aarush.monofocus.util.NotificationHelper
import com.aarush.monofocus.util.MonoFocusWorker
import com.aarush.monofocus.util.WebsiteBlocklist
import com.aarush.monofocus.util.Whitelist
import com.aarush.monofocus.util.prefs
import com.aarush.monofocus.vault.FocusVaultManager
import java.util.concurrent.TimeUnit

class App : Application(), Configuration.Provider {
    @Volatile
    private var initializedAfterUnlock = false

    @Volatile
    private var unlockReceiverRegistered = false

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()

        setupCrashHandler()

        val userManager = getSystemService(UserManager::class.java)
        if (userManager?.isUserUnlocked == false) {
            Log.i("MonoFocusApp", "Deferring initialization until the user is unlocked")
            registerUnlockReceiver()
            return
        }

        initializeAfterUnlock()
    }

    fun initializeAfterUnlock(): Boolean {
        if (initializedAfterUnlock) return true

        val userManager = getSystemService(UserManager::class.java)
        if (!userManager.isUserUnlocked) {
            Log.i("MonoFocusApp", "Deferring initialization until the user is unlocked")
            registerUnlockReceiver()
            return false
        }

        synchronized(this) {
            if (initializedAfterUnlock) return true

            setupSafePreferences()

            AppLimits.init(this)
            Whitelist.init(this)
            FocusAudioManager.init(this)
            FocusVaultManager.init(this)
            FocusStats.init(this)
            WebsiteBlocklist.init(this)

            scheduleWatcher(this)

            RoutineSessionManager.evaluateAndSync(this)
            NotificationHelper.syncRoutineNotification(this)
            RoutineAlarmScheduler.scheduleAll(this, com.aarush.monofocus.routine.Routines.getAll())

            if (prefs.getBoolean("daily_summary", false)) {
                DailySummaryScheduler.scheduleDailySummary(this)
            }

            initializedAfterUnlock = true
        }

        return true
    }

    private fun setupSafePreferences() {
        val deviceContext = createDeviceProtectedStorageContext()
        val userManager = getSystemService(UserManager::class.java)

        if (userManager?.isUserUnlocked == true) {
            try {
                deviceContext.moveSharedPreferencesFrom(this, "prefs")
            } catch (e: IllegalStateException) {
                Log.w(
                    "MonoFocusApp",
                    "Credential-protected prefs migration failed while unlocked; continuing with device-protected storage",
                    e
                )
            }
        }

        prefs = deviceContext.getSharedPreferences("prefs", MODE_PRIVATE)
    }

    private fun registerUnlockReceiver() {
        if (unlockReceiverRegistered) return

        unlockReceiverRegistered = true

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                if (intent?.action == Intent.ACTION_USER_UNLOCKED) {
                    unregisterReceiver(this)
                    unlockReceiverRegistered = false
                    initializeAfterUnlock()
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(
                receiver,
                IntentFilter(Intent.ACTION_USER_UNLOCKED),
                Context.RECEIVER_NOT_EXPORTED
            )
        } else {
            registerReceiver(receiver, IntentFilter(Intent.ACTION_USER_UNLOCKED))
        }
    }

    private fun setupCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val stackTrace = Log.getStackTraceString(throwable)
            Log.e("MonoFocusApp", "CRITICAL CRASH: $stackTrace")

            val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            val currentTime = System.currentTimeMillis()

            // Alarm to show DebugActivity with error message
            val debugIntent = Intent(this, DebugActivity::class.java).apply {
                putExtra("error", stackTrace)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            val debugPendingIntent = PendingIntent.getActivity(
                this,
                112,
                debugIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            alarmManager.set(AlarmManager.RTC_WAKEUP, currentTime + 1500, debugPendingIntent)

            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        lateinit var colorScheme: ColorScheme
    }
}


fun scheduleWatcher(context: Context) {
    val workRequest = PeriodicWorkRequestBuilder<MonoFocusWorker>(
        15, TimeUnit.MINUTES,
        5, TimeUnit.MINUTES
    ).setConstraints(Constraints.NONE).build()

    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
        "MonoFocusSafetyNet",
        ExistingPeriodicWorkPolicy.KEEP,
        workRequest
    )
}
