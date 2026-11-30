package com.example.gameformywords.data.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class NotificationPreferences(
    val enabled: Boolean = true,
    val reminderTime: String = "08:00 مساءً",
    val reminderDays: List<String> = listOf("السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة"),
    val inactivityDays: Int = 3,
    val goalReminderEnabled: Boolean = true,
    val soundEnabled: Boolean = true
) : Parcelable
