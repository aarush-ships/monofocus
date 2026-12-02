package com.aarush.monofocus.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.edit
import com.aarush.monofocus.App
import com.aarush.monofocus.accessibility.FocusModeService
import com.aarush.monofocus.services.routines.RoutineAlarmScheduler
import com.aarush.monofocus.services.routines.RoutineSessionManager
import com.aarush.monofocus.util.NotificationHelper
import com.aarush.monofocus.util.isPrefsInitialized
import com.aarush.monofocus.util.prefs

class BootReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!(context.applicationContext as App).initializeAfterUnlock()) {
            Log.w("BootReceiver", "Ignoring ${intent.action} before user unlock")
            return
        }

        val safeContext =
            context.createDeviceProtectedStorageContext()

        if (!isPrefsInitialized) {
            prefs = safeContext.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        }

        Log.d("BootReceiver", "Action received: ${intent.action}")

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                restoreFocusMode(safeContext)

                RoutineSessionManager.evaluateAndSync(safeContext)
                NotificationHelper.syncRoutineNotification(safeContext)
                RoutineAlarmScheduler.scheduleAll(
                    safeContext,
                    com.aarush.monofocus.routine.Routines.getAll()
                )

                if (prefs.getBoolean("daily_summary", false)) {
                    DailySummaryScheduler.scheduleDailySummary(safeContext)
                }

                if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
                    prefs.edit { putBoolean("show_dialog", true) }
                }
            }
        }
    }

    private fun restoreFocusMode(context: Context) {
        if (prefs.getBoolean("focus_mode", false)) {
            val serviceIntent = Intent(context, FocusModeService::class.java)
            context.startForegroundService(serviceIntent)
        }
    }
}
