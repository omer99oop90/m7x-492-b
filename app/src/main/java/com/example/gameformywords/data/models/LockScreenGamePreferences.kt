package com.example.gameformywords.data.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class LockScreenGamePreferences(
    val enabled: Boolean = false,
    val selectedListName: String = "ALL",
    val allowedGameTypes: Set<String> = setOf("choice", "audio_choice", "spelling", "definition", "word_search", "matching")
) : Parcelable
