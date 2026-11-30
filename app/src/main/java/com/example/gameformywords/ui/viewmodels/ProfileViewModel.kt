package com.example.gameformywords.ui.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gameformywords.data.models.LearningPreferences
import com.example.gameformywords.data.models.LockScreenGamePreferences
import com.example.gameformywords.data.models.NotificationPreferences
import com.example.gameformywords.data.notifications.NotificationScheduler
import com.example.gameformywords.data.repository.GameSettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: GameSettingsRepository,
    private val scheduler: NotificationScheduler
) : ViewModel() {

    val learningPreferences: StateFlow<LearningPreferences> = repository.learningPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LearningPreferences()
        )

    fun updateLearningPreferences(prefs: LearningPreferences) {
        viewModelScope.launch {
            repository.updateLearningPreferences(prefs)
        }
    }

    val notificationPreferences: StateFlow<NotificationPreferences> = repository.notificationPreferencesFlow
        .onEach { scheduler.scheduleDailyReminder(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = NotificationPreferences()
        )

    fun updateNotificationPreferences(prefs: NotificationPreferences) {
        viewModelScope.launch {
            repository.updateNotificationPreferences(prefs)
        }
    }

    val darkMode: StateFlow<Boolean> = repository.darkModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    fun updateDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateDarkMode(enabled)
        }
    }

    val lockScreenPreferences: StateFlow<LockScreenGamePreferences> = repository.lockScreenPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LockScreenGamePreferences()
        )

    fun updateLockScreenPreferences(prefs: LockScreenGamePreferences) {
        viewModelScope.launch {
            repository.updateLockScreenPreferences(prefs)
        }
    }

    companion object {
        fun create(context: Context): ProfileViewModel {
            return ProfileViewModel(
                GameSettingsRepository(context),
                NotificationScheduler(context)
            )
        }
    }
}
