package com.example.gameformywords.data.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class LearningPreferences(
    val selectedLanguage: String = "EN_TO_AR",
    val selectedDifficulty: String = "BEGINNER",
    val pronounceOnCorrect: Boolean = true,
    val pronounceOnStart: Boolean = false,
    val soundEnabled: Boolean = true,
    val volume: Float = 0.7f
) : Parcelable
