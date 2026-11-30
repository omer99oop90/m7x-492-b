package com.example.gameformywords.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.example.gameformywords.R
import com.example.gameformywords.data.models.GameNavigationSettings
import com.example.gameformywords.data.models.GameOrderItem
import com.example.gameformywords.data.models.LearningPreferences
import com.example.gameformywords.data.models.LockScreenGamePreferences
import com.example.gameformywords.data.models.NotificationPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "game_settings")

class GameSettingsRepository(private val context: Context) {

    private object PreferencesKeys {
        val AUTO_CYCLE_ENABLED = booleanPreferencesKey("auto_cycle_enabled")
        val CUSTOM_ORDER_ENABLED = booleanPreferencesKey("custom_order_enabled")
        val GAME_ORDER_DATA = stringPreferencesKey("game_order_data")
        
        // Learning Preferences Keys
        val LEARNING_LANGUAGE = stringPreferencesKey("learning_language")
        val DIFFICULTY_LEVEL = stringPreferencesKey("difficulty_level")
        val PRONOUNCE_AFTER_CORRECT = booleanPreferencesKey("pronounce_after_correct")
        val PRONOUNCE_BEFORE_QUESTION = booleanPreferencesKey("pronounce_before_question")
        val ENABLE_SOUND_EFFECTS = booleanPreferencesKey("enable_sound_effects")
        val SOUND_VOLUME = floatPreferencesKey("sound_volume")
        
        // Notification Preferences Keys
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val REMINDER_TIME = stringPreferencesKey("reminder_time")
        val REMINDER_DAYS = stringSetPreferencesKey("reminder_days")
        val INACTIVITY_DAYS = intPreferencesKey("inactivity_days")
        val GOAL_REMINDER_ENABLED = booleanPreferencesKey("goal_reminder_enabled")
        val NOTIFICATION_SOUND_ENABLED = booleanPreferencesKey("notification_sound_enabled")
        val DARK_MODE_ENABLED = booleanPreferencesKey("dark_mode_enabled")

        // Lock Screen Game Preferences Keys
        val LOCK_SCREEN_GAME_ENABLED = booleanPreferencesKey("lock_screen_game_enabled")
        val LOCK_SCREEN_SELECTED_LIST = stringPreferencesKey("lock_screen_selected_list")
        val LOCK_SCREEN_GAME_TYPES = stringSetPreferencesKey("lock_screen_game_types")
        val LOCK_SCREEN_COOLDOWN_MINUTES = intPreferencesKey("lock_screen_cooldown_minutes")
        val LOCK_SCREEN_DAILY_MAX = intPreferencesKey("lock_screen_daily_max")
        val LOCK_SCREEN_QUIET_HOURS = booleanPreferencesKey("lock_screen_quiet_hours")
        val LOCK_SCREEN_AUTO_DISMISS_UNLOCK = booleanPreferencesKey("lock_screen_auto_dismiss_unlock")
        val LOCK_SCREEN_AUTO_CLOSE_CORRECT = booleanPreferencesKey("lock_screen_auto_close_correct")
        val LOCK_SCREEN_SMART_REVIEW = booleanPreferencesKey("lock_screen_smart_review")
    }

    val settingsFlow: Flow<GameNavigationSettings> = context.dataStore.data.map { preferences ->
        val autoCycle = preferences[PreferencesKeys.AUTO_CYCLE_ENABLED] ?: true
        val customOrder = preferences[PreferencesKeys.CUSTOM_ORDER_ENABLED] ?: false
        val gameOrderData = preferences[PreferencesKeys.GAME_ORDER_DATA] ?: ""
        
        GameNavigationSettings(
            autoCycleEnabled = autoCycle,
            customOrderEnabled = customOrder,
            gameOrder = deserializeGameOrder(gameOrderData)
        )
    }

    suspend fun updateSettings(settings: GameNavigationSettings) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.AUTO_CYCLE_ENABLED] = settings.autoCycleEnabled
            preferences[PreferencesKeys.CUSTOM_ORDER_ENABLED] = settings.customOrderEnabled
            preferences[PreferencesKeys.GAME_ORDER_DATA] = serializeGameOrder(settings.gameOrder)
        }
    }

    // Individual Flows for each setting
    val learningLanguageFlow: Flow<String> = context.dataStore.data.map { 
        it[PreferencesKeys.LEARNING_LANGUAGE] ?: "EN_TO_AR" 
    }
    
    val difficultyLevelFlow: Flow<String> = context.dataStore.data.map { 
        it[PreferencesKeys.DIFFICULTY_LEVEL] ?: "BEGINNER" 
    }
    
    val pronounceAfterCorrectFlow: Flow<Boolean> = context.dataStore.data.map { 
        it[PreferencesKeys.PRONOUNCE_AFTER_CORRECT] ?: true 
    }
    
    val pronounceBeforeQuestionFlow: Flow<Boolean> = context.dataStore.data.map { 
        it[PreferencesKeys.PRONOUNCE_BEFORE_QUESTION] ?: false 
    }
    
    val enableSoundEffectsFlow: Flow<Boolean> = context.dataStore.data.map { 
        it[PreferencesKeys.ENABLE_SOUND_EFFECTS] ?: true 
    }
    
    val soundVolumeFlow: Flow<Float> = context.dataStore.data.map { 
        it[PreferencesKeys.SOUND_VOLUME] ?: 0.7f 
    }

    val learningPreferencesFlow: Flow<LearningPreferences> = context.dataStore.data.map { preferences ->
        LearningPreferences(
            selectedLanguage = preferences[PreferencesKeys.LEARNING_LANGUAGE] ?: "EN_TO_AR",
            selectedDifficulty = preferences[PreferencesKeys.DIFFICULTY_LEVEL] ?: "BEGINNER",
            pronounceOnCorrect = preferences[PreferencesKeys.PRONOUNCE_AFTER_CORRECT] ?: true,
            pronounceOnStart = preferences[PreferencesKeys.PRONOUNCE_BEFORE_QUESTION] ?: false,
            soundEnabled = preferences[PreferencesKeys.ENABLE_SOUND_EFFECTS] ?: true,
            volume = preferences[PreferencesKeys.SOUND_VOLUME] ?: 0.7f
        )
    }

    suspend fun updateLearningPreferences(prefs: LearningPreferences) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LEARNING_LANGUAGE] = prefs.selectedLanguage
            preferences[PreferencesKeys.DIFFICULTY_LEVEL] = prefs.selectedDifficulty
            preferences[PreferencesKeys.PRONOUNCE_AFTER_CORRECT] = prefs.pronounceOnCorrect
            preferences[PreferencesKeys.PRONOUNCE_BEFORE_QUESTION] = prefs.pronounceOnStart
            preferences[PreferencesKeys.ENABLE_SOUND_EFFECTS] = prefs.soundEnabled
            preferences[PreferencesKeys.SOUND_VOLUME] = prefs.volume
        }
    }

    val notificationPreferencesFlow: Flow<NotificationPreferences> = context.dataStore.data.map { preferences ->
        NotificationPreferences(
            enabled = preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] ?: true,
            reminderTime = preferences[PreferencesKeys.REMINDER_TIME] ?: "08:00 مساءً",
            reminderDays = preferences[PreferencesKeys.REMINDER_DAYS]?.toList() ?: listOf("السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة"),
            inactivityDays = preferences[PreferencesKeys.INACTIVITY_DAYS] ?: 3,
            goalReminderEnabled = preferences[PreferencesKeys.GOAL_REMINDER_ENABLED] ?: true,
            soundEnabled = preferences[PreferencesKeys.NOTIFICATION_SOUND_ENABLED] ?: true
        )
    }

    suspend fun updateNotificationPreferences(prefs: NotificationPreferences) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.NOTIFICATIONS_ENABLED] = prefs.enabled
            preferences[PreferencesKeys.REMINDER_TIME] = prefs.reminderTime
            preferences[PreferencesKeys.REMINDER_DAYS] = prefs.reminderDays.toSet()
            preferences[PreferencesKeys.INACTIVITY_DAYS] = prefs.inactivityDays
            preferences[PreferencesKeys.GOAL_REMINDER_ENABLED] = prefs.goalReminderEnabled
            preferences[PreferencesKeys.NOTIFICATION_SOUND_ENABLED] = prefs.soundEnabled
        }
    }

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { 
        it[PreferencesKeys.DARK_MODE_ENABLED] ?: false 
    }

    suspend fun updateDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.DARK_MODE_ENABLED] = enabled }
    }

    val lockScreenPreferencesFlow: Flow<LockScreenGamePreferences> = context.dataStore.data.map { preferences ->
        val defaultTypes = setOf("choice", "audio_choice", "spelling", "definition", "word_search", "matching")
        val storedTypes = preferences[PreferencesKeys.LOCK_SCREEN_GAME_TYPES]
        LockScreenGamePreferences(
            enabled = preferences[PreferencesKeys.LOCK_SCREEN_GAME_ENABLED] ?: false,
            selectedListName = preferences[PreferencesKeys.LOCK_SCREEN_SELECTED_LIST] ?: "ALL",
            allowedGameTypes = if (storedTypes.isNullOrEmpty()) defaultTypes else storedTypes,
            cooldownMinutes = preferences[PreferencesKeys.LOCK_SCREEN_COOLDOWN_MINUTES] ?: 0,
            dailyMaxCount = preferences[PreferencesKeys.LOCK_SCREEN_DAILY_MAX] ?: 0,
            quietHoursEnabled = preferences[PreferencesKeys.LOCK_SCREEN_QUIET_HOURS] ?: false,
            autoDismissOnUnlock = preferences[PreferencesKeys.LOCK_SCREEN_AUTO_DISMISS_UNLOCK] ?: true,
            autoCloseOnCorrect = preferences[PreferencesKeys.LOCK_SCREEN_AUTO_CLOSE_CORRECT] ?: false,
            smartReviewEnabled = preferences[PreferencesKeys.LOCK_SCREEN_SMART_REVIEW] ?: true
        )
    }

    suspend fun updateLockScreenPreferences(prefs: LockScreenGamePreferences) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LOCK_SCREEN_GAME_ENABLED] = prefs.enabled
            preferences[PreferencesKeys.LOCK_SCREEN_SELECTED_LIST] = prefs.selectedListName
            preferences[PreferencesKeys.LOCK_SCREEN_GAME_TYPES] = prefs.allowedGameTypes
            preferences[PreferencesKeys.LOCK_SCREEN_COOLDOWN_MINUTES] = prefs.cooldownMinutes
            preferences[PreferencesKeys.LOCK_SCREEN_DAILY_MAX] = prefs.dailyMaxCount
            preferences[PreferencesKeys.LOCK_SCREEN_QUIET_HOURS] = prefs.quietHoursEnabled
            preferences[PreferencesKeys.LOCK_SCREEN_AUTO_DISMISS_UNLOCK] = prefs.autoDismissOnUnlock
            preferences[PreferencesKeys.LOCK_SCREEN_AUTO_CLOSE_CORRECT] = prefs.autoCloseOnCorrect
            preferences[PreferencesKeys.LOCK_SCREEN_SMART_REVIEW] = prefs.smartReviewEnabled
        }
    }

    // Individual update functions
    suspend fun updateLearningLanguage(language: String) {
        context.dataStore.edit { it[PreferencesKeys.LEARNING_LANGUAGE] = language }
    }

    suspend fun updateDifficultyLevel(level: String) {
        context.dataStore.edit { it[PreferencesKeys.DIFFICULTY_LEVEL] = level }
    }

    suspend fun updatePronounceAfterCorrect(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.PRONOUNCE_AFTER_CORRECT] = enabled }
    }

    suspend fun updatePronounceBeforeQuestion(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.PRONOUNCE_BEFORE_QUESTION] = enabled }
    }

    suspend fun updateEnableSoundEffects(enabled: Boolean) {
        context.dataStore.edit { it[PreferencesKeys.ENABLE_SOUND_EFFECTS] = enabled }
    }

    suspend fun updateSoundVolume(volume: Float) {
        context.dataStore.edit { it[PreferencesKeys.SOUND_VOLUME] = volume }
    }

    private fun serializeGameOrder(order: List<GameOrderItem>): String {
        return order.joinToString(";") { "${it.gameId},${it.enabled},${it.order}" }
    }

    private fun deserializeGameOrder(data: String): List<GameOrderItem> {
        if (data.isEmpty()) return getDefaultGameOrder()
        return data.split(";").mapNotNull {
            val parts = it.split(",")
            if (parts.size == 3) {
                // Migration logic for old IDs
                val id = when (val originalId = parts[0]) {
                    "microphone" -> "audio_choice"
                    "translation" -> "choice"
                    else -> originalId
                }
                
                val gameInfo = getGameInfo(id)
                GameOrderItem(
                    gameId = id,
                    title = gameInfo.first,
                    iconRes = gameInfo.second,
                    enabled = parts[1].toBoolean(),
                    order = parts[2].toInt()
                )
            } else null
        }.sortedBy { it.order }
    }

    private fun getGameInfo(id: String): Pair<String, Int> {
        return when (id) {
            "spelling" -> "استمع واكتب" to R.drawable.ic_headphones
            "word_search" -> "البحث عن الكلمات" to R.drawable.ic_word_search
            "audio_choice" -> "استمع واختر المعنى" to R.drawable.ic_microphone
            "definition" -> "تخمين الكلمة" to R.drawable.ic_definition
            "matching" -> "وصل الكلمة بمعناها" to R.drawable.ic_matching
            "choice" -> "اختر الكلمة الصحيحة" to R.drawable.ic_translation
            else -> "لعبة" to R.drawable.game
        }
    }

    fun getDefaultGameOrder(): List<GameOrderItem> {
        return listOf(
            GameOrderItem("spelling", "استمع واكتب", R.drawable.ic_headphones, true, 1),
            GameOrderItem("word_search", "البحث عن الكلمات", R.drawable.ic_word_search, true, 2),
            GameOrderItem("audio_choice", "استمع واختر المعنى", R.drawable.ic_microphone, true, 3),
            GameOrderItem("definition", "تخمين الكلمة", R.drawable.ic_definition, true, 4),
            GameOrderItem("matching", "وصل الكلمة بمعناها", R.drawable.ic_matching, true, 5),
            GameOrderItem("choice", "اختر الكلمة الصحيحة", R.drawable.ic_translation, true, 6)
        )
    }
}
