package com.example.gameformywords.data.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.gameformywords.data.repository.GameSettingsRepository
import com.example.gameformywords.ui.utils.LearningTimeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import kotlin.random.Random

class NotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val repository = GameSettingsRepository(appContext)
        val scheduler = NotificationScheduler(appContext)
        val helper = NotificationHelper(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = repository.notificationPreferencesFlow.first()

                if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
                    // Reschedule reminders and restore lock screen game service on boot
                    scheduler.scheduleDailyReminder(prefs)
                    val lockPrefs = repository.lockScreenPreferencesFlow.first()
                    LockScreenGameService.syncServiceState(appContext, lockPrefs.enabled)
                    return@launch
                }

                if (prefs.enabled) {
                    val lastStudyDate = LearningTimeManager.getLastStudyDate(appContext).first()
                    val daysInactive = if (lastStudyDate == 0L) 0 else {
                        val diff = System.currentTimeMillis() - lastStudyDate
                        TimeUnit.MILLISECONDS.toDays(diff).toInt()
                    }

                    if (daysInactive >= prefs.inactivityDays && daysInactive > 0) {
                        val messagePair = NotificationHelper.inactivityMessages[Random.nextInt(NotificationHelper.inactivityMessages.size)]
                        helper.showNotification(
                            title = messagePair.first,
                            message = messagePair.second,
                            soundEnabled = prefs.soundEnabled
                        )
                    } else {
                        val messagePair = NotificationHelper.dailyMotivationalMessages[Random.nextInt(NotificationHelper.dailyMotivationalMessages.size)]
                        helper.showNotification(
                            title = messagePair.first,
                            message = messagePair.second,
                            soundEnabled = prefs.soundEnabled
                        )
                    }
                }

                // Reschedule for next occurrence
                scheduler.scheduleDailyReminder(prefs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
