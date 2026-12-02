package com.aarush.monofocus.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aarush.monofocus.services.routines.RoutineSessionManager
import com.aarush.monofocus.util.NotificationHelper
import com.aarush.monofocus.util.isPrefsInitialized
import com.aarush.monofocus.util.prefs

class RoutineAlarmReceiver: BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val safeContext = context.createDeviceProtectedStorageContext()
        if (!isPrefsInitialized) {
            prefs = safeContext.getSharedPreferences("prefs", Context.MODE_PRIVATE)
        }
        RoutineSessionManager.evaluateAndSync(safeContext)
        NotificationHelper.syncRoutineNotification(safeContext)
    }
}
