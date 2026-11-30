package com.example.gameformywords.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gameformywords.ui.utils.CurrencyManager
import com.example.gameformywords.ui.utils.LevelStorageHelper
import com.example.gameformywords.ui.utils.SoundEffectsManager
import com.example.gameformywords.ui.utils.StarRatingCalculator
import com.example.gameformywords.data.repository.GameSettingsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class AudioChoiceGameState(
    val currentQuestionIndex: Int = 0,
    val totalQuestions: Int = 0,
    val questionText: String = "",
    val options: List<String> = emptyList(),
    val correctAnswer: String = "",
    val selectedOption: String? = null,
    val isCorrect: Boolean? = null,
    val score: Int = 0,
    val coins: Int = 0,
    val isLevelComplete: Boolean = false,
    val errors: Int = 0,
    val timeTakenSeconds: Int = 0,
    val starsEarned: Int = 0,
    val removedOptions: List<String> = emptyList(),
    val isAnswerRevealed: Boolean = false,
    val errorMessage: String? = null
)

class AudioChoiceGameViewModel(
    application: Application,
    private val listName: String,
    private val levelIndex: Int,
    private val englishKey: String,
    private val arabicKey: String
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(AudioChoiceGameState())
    val uiState: StateFlow<AudioChoiceGameState> = _uiState.asStateFlow()

    private var levelWords: List<WordData> = emptyList()
    private var allWords: List<WordData> = emptyList()
    private var timerJob: Job? = null
    
    private val context = getApplication<Application>().applicationContext
    private val currencyManager = CurrencyManager(context)
    private val soundManager = SoundEffectsManager(context)
    private val repository = GameSettingsRepository(context)
    private var pronounceOnCorrect = true
    private var pronounceOnStart = true
    private var selectedDifficulty = "BEGINNER"

    private val listsFile = File(context.filesDir, "user_lists.json")

    init {
        _uiState.update { it.copy(coins = currencyManager.getCoins()) }
        startTimer()
        observeSettings()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            repository.learningPreferencesFlow.collect { prefs ->
                val diffChanged = selectedDifficulty != prefs.selectedDifficulty
                pronounceOnCorrect = prefs.pronounceOnCorrect
                pronounceOnStart = prefs.pronounceOnStart
                selectedDifficulty = prefs.selectedDifficulty
                soundManager.setSettings(prefs.soundEnabled, prefs.volume)
                
                if (diffChanged || levelWords.isEmpty()) {
                    loadData()
                }
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000)
                _uiState.update { it.copy(timeTakenSeconds = it.timeTakenSeconds + 1) }
            }
        }
    }

    private fun loadData() {
        viewModelScope.launch {
            try {
                if (listsFile.exists()) {
                    val jsonArray = JSONArray(listsFile.readText())
                    val allListWords = mutableListOf<WordData>()
                    for (i in 0 until jsonArray.length()) {
                        val listObj = jsonArray.getJSONObject(i)
                        if (listObj.getString("name").trim() == listName.trim()) {
                            val wordsArr = listObj.getJSONArray("words")
                            for (j in 0 until wordsArr.length()) {
                                val wordObj = wordsArr.getJSONObject(j)
                                val data = mutableMapOf<String, String>()
                                wordObj.keys().forEach { key ->
                                    data[key] = wordObj.getString(key)
                                }
                                allListWords.add(WordData(data))
                            }
                        }
                    }
                    allWords = allListWords
                }

                val planJson = LevelStorageHelper.getOrCreateLevelPlan(context, listName, "audio_choice", selectedDifficulty)
                if (levelIndex > 0 && levelIndex <= planJson.length()) {
                    val wordsJson = planJson.getJSONArray(levelIndex - 1)
                    val words = mutableListOf<WordData>()
                    for (i in 0 until wordsJson.length()) {
                        val obj = wordsJson.getJSONObject(i)
                        val data = mutableMapOf<String, String>()
                        obj.keys().forEach { key ->
                            data[key] = obj.getString(key)
                        }
                        words.add(WordData(data))
                    }
                    levelWords = words
                    _uiState.update { it.copy(totalQuestions = levelWords.size) }
                    generateQuestion(0)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Error loading data") }
            }
        }
    }

    private fun generateQuestion(index: Int) {
        if (index >= levelWords.size) {
            completeLevel()
            return
        }

        val wordData = levelWords[index]
        val questionText = wordData.data[englishKey] ?: ""
        val correctAnswer = wordData.data[arabicKey] ?: ""

        val distractors = allWords
            .filter { it.data[englishKey] != wordData.data[englishKey] }
            .mapNotNull { it.data[arabicKey] }
            .filter { it.isNotEmpty() }
            .shuffled()
            .take(3)

        val options = (distractors + correctAnswer).shuffled()

        _uiState.update {
            it.copy(
                currentQuestionIndex = index,
                questionText = questionText,
                correctAnswer = correctAnswer,
                options = options,
                selectedOption = null,
                isCorrect = null,
                removedOptions = emptyList(),
                isAnswerRevealed = false
            )
        }
        
        // Auto play sound for the new question if enabled
        if (pronounceOnStart) {
            playSound()
        }
    }

    fun onOptionSelected(option: String) {
        if (_uiState.value.selectedOption != null || _uiState.value.isLevelComplete) return

        val isCorrect = option == _uiState.value.correctAnswer
        _uiState.update { it.copy(selectedOption = option, isCorrect = isCorrect) }

        if (isCorrect) {
            _uiState.update { it.copy(score = it.score + 10) }
            soundManager.playCorrect()
            
            // Speak the word on correct answer if enabled
            if (pronounceOnCorrect) {
                playSound()
            }
            
            // Update last access
            updateListLastAccess(context, listName)
        } else {
            _uiState.update { it.copy(errors = it.errors + 1) }
            soundManager.playWrong()
        }

        viewModelScope.launch {
            delay(1500)
            generateQuestion(_uiState.value.currentQuestionIndex + 1)
        }
    }

    fun playSound() {
        val state = _uiState.value
        val textToSpeak = state.questionText
        if (textToSpeak.isNotEmpty()) {
            soundManager.speak(textToSpeak)
        }
    }

    fun removeTwoOptions() {
        val currentState = _uiState.value
        if (currentState.selectedOption != null || currentState.removedOptions.isNotEmpty()) return
        
        if (currencyManager.spendCoins(20)) {
            soundManager.playHint()
            val distractors = currentState.options.filter { it != currentState.correctAnswer }
            val toRemove = distractors.shuffled().take(2)
            
            _uiState.update { it.copy(removedOptions = toRemove, coins = currencyManager.getCoins()) }
        }
    }

    fun revealAnswer() {
        val currentState = _uiState.value
        if (currentState.selectedOption != null || currentState.isAnswerRevealed) return
        
        if (currencyManager.spendCoins(30)) {
            soundManager.playHint()
            _uiState.update { it.copy(isAnswerRevealed = true, coins = currencyManager.getCoins()) }
        }
    }

    private fun completeLevel() {
        timerJob?.cancel()
        val stars = StarRatingCalculator.calculateStars(
            gameType = StarRatingCalculator.GameType.CHOICE,
            numberOfWords = levelWords.size,
            errors = _uiState.value.errors,
            timeTakenSeconds = _uiState.value.timeTakenSeconds,
            difficulty = selectedDifficulty
        )
        currencyManager.rewardLevelCompletion(listName, levelIndex, stars, selectedDifficulty, gameType = "audio_choice")
        _uiState.update { it.copy(starsEarned = stars, isLevelComplete = true, coins = currencyManager.getCoins()) }
        
        if (stars == 3) {
            soundManager.playThreeStars()
        } else {
            soundManager.playLevelComplete()
        }

        LevelStorageHelper.saveProgress(context, listName, "audio_choice", levelIndex, stars)
    }

    override fun onCleared() {
        soundManager.release()
        super.onCleared()
    }
}
