package com.example.gameformywords.data.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class LockScreenGamePreferences(
    val enabled: Boolean = false,
    val selectedListName: String = "ALL",
    val allowedGameTypes: Set<String> = setOf("choice", "audio_choice", "spelling", "definition", "word_search", "matching"),
    val cooldownMinutes: Int = 0,
    val dailyMaxCount: Int = 0,
    val quietHoursEnabled: Boolean = false,
    val autoDismissOnUnlock: Boolean = true,
    val autoCloseOnCorrect: Boolean = false,
    val smartReviewEnabled: Boolean = true
) : Parcelable
