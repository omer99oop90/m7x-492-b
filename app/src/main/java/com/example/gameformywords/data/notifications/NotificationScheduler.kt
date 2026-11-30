package com.example.gameformywords.data.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.gameformywords.data.models.NotificationPreferences
import java.util.*

class NotificationScheduler(private val context: Context) {

    fun scheduleDailyReminder(prefs: NotificationPreferences) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, NotificationReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!prefs.enabled || prefs.reminderDays.isEmpty()) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val nextTime = getNextOccurrence(prefs)
        
        try {
            val canScheduleExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canScheduleExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextTime,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextTime,
                    pendingIntent
                )
            }
        } catch (e: SecurityException) {
            // Fallback for devices where exact alarm permission is denied
            alarmManager.set(
                AlarmManager.RTC_WAKEUP,
                nextTime,
                pendingIntent
            )
        }
    }

    private fun getNextOccurrence(prefs: NotificationPreferences): Long {
        val calendar = Calendar.getInstance()
        val now = calendar.timeInMillis

        // Parse time like "08:00 مساءً"
        val timeParts = prefs.reminderTime.trim().split(" ")
        if (timeParts.size >= 2) {
            val clockParts = timeParts[0].split(":")
            if (clockParts.size == 2) {
                var hour = clockParts[0].toIntOrNull() ?: 20
                val minute = (clockParts[1].toIntOrNull() ?: 0).coerceIn(0, 59)
                val isPm = timeParts[1].contains("مساءً")
                
                if (isPm && hour < 12) hour += 12
                if (!isPm && hour == 12) hour = 0
                hour = hour.coerceIn(0, 23)
                
                calendar.set(Calendar.HOUR_OF_DAY, hour)
                calendar.set(Calendar.MINUTE, minute)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
            }
        }

        val arabicToCalendarDays = mapOf(
            "الأحد" to Calendar.SUNDAY,
            "الاثنين" to Calendar.MONDAY,
            "الثلاثاء" to Calendar.TUESDAY,
            "الأربعاء" to Calendar.WEDNESDAY,
            "الخميس" to Calendar.THURSDAY,
            "الجمعة" to Calendar.FRIDAY,
            "السبت" to Calendar.SATURDAY
        )

        val targetDays = prefs.reminderDays.mapNotNull { arabicToCalendarDays[it] }.sorted()
        if (targetDays.isEmpty()) {
            if (calendar.timeInMillis <= now) {
                calendar.add(Calendar.DAY_OF_YEAR, 1)
            }
            return calendar.timeInMillis
        }

        // Check today and the next 7 days
        for (i in 0..7) {
            val currentDay = calendar.get(Calendar.DAY_OF_WEEK)
            if (targetDays.contains(currentDay) && calendar.timeInMillis > now) {
                return calendar.timeInMillis
            }
            calendar.add(Calendar.DAY_OF_YEAR, 1)
        }

        return calendar.timeInMillis
    }
}
