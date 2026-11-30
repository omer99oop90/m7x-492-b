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

enum class ChoiceQuestionType {
    EN_TO_AR,
    HINT_TO_EN
}

data class ChoiceGameState(
    val currentQuestionIndex: Int = 0,
    val totalQuestions: Int = 0,
    val questionText: String = "",
    val questionType: ChoiceQuestionType = ChoiceQuestionType.EN_TO_AR,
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
    val canToggleDefinition: Boolean = false,
    val isDefinitionMode: Boolean = false,
    val removedOptions: List<String> = emptyList(),
    val isAnswerRevealed: Boolean = false,
    val errorMessage: String? = null
)

class ChoiceGameViewModel(
    application: Application,
    private val listName: String,
    private val levelIndex: Int,
    private val englishKey: String,
    private val arabicKey: String,
    private val hintKey: String
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(ChoiceGameState())
    val uiState: StateFlow<ChoiceGameState> = _uiState.asStateFlow()

    private var levelWords: List<WordData> = emptyList()
    private var allWords: List<WordData> = emptyList()
    private var timerJob: Job? = null
    
    private val context = getApplication<Application>().applicationContext
    private val currencyManager = CurrencyManager(context)
    private val soundManager = SoundEffectsManager(context)
    private val repository = GameSettingsRepository(context)
    private var pronounceOnCorrect = true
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
                // Load all words for distractors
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

                // Load or generate level plan
                val planJson = LevelStorageHelper.getOrCreateLevelPlan(context, listName, "choice", selectedDifficulty)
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
                    
                    val hasHints = levelWords.any { it.data[hintKey]?.isNotEmpty() == true }
                    _uiState.update { it.copy(canToggleDefinition = hasHints, totalQuestions = levelWords.size) }
                    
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
        val isDefMode = _uiState.value.isDefinitionMode
        
        // The main question word is always the English word now
        val questionText = wordData.data[englishKey] ?: ""
        
        // The question type and options depend on the mode
        val type = if (isDefMode) {
            ChoiceQuestionType.HINT_TO_EN // This now means "EN word -> Select Definition"
        } else {
            ChoiceQuestionType.EN_TO_AR // This means "EN word -> Select Arabic"
        }

        val correctAnswer: String
        val distractorKey: String

        when (type) {
            ChoiceQuestionType.HINT_TO_EN -> {
                correctAnswer = wordData.data[hintKey] ?: wordData.data[arabicKey] ?: ""
                distractorKey = hintKey
            }
            else -> {
                correctAnswer = wordData.data[arabicKey] ?: ""
                distractorKey = arabicKey
            }
        }

        // --- نظام اختيار المشتتات الذكي لجعل اللعبة أصعب ---
        val distractors = allWords
            .filter { it.data[englishKey] != wordData.data[englishKey] }
            .mapNotNull { otherWord ->
                val otherText = otherWord.data[distractorKey] ?: ""
                if (otherText.isEmpty()) return@mapNotNull null
                
                // حساب درجة التشابه (Similarity Score)
                // 1. تشابه في الطول
                val lengthDiff = kotlin.math.abs(otherText.length - correctAnswer.length)
                val lengthScore = if (lengthDiff <= 2) 20 else 0
                
                // 2. تشابه في الحروف الأولى (مهم جداً للتعريفات)
                val firstCharScore = if (otherText.take(2).lowercase() == correctAnswer.take(2).lowercase()) 30 else 0
                
                // 3. تشابه في الكلمات المشتركة (خاص بالتعريفات الطويلة)
                val commonWordsScore = if (isDefMode) {
                    val currentWords = correctAnswer.lowercase().split(" ").toSet()
                    val otherWords = otherText.lowercase().split(" ").toSet()
                    val commonCount = currentWords.intersect(otherWords).size
                    commonCount * 15
                } else 0
                
                // درجة عشوائية بسيطة لكسر الرتابة
                val randomFactor = (0..10).random()
                
                val totalScore = lengthScore + firstCharScore + commonWordsScore + randomFactor
                otherText to totalScore
            }
            .sortedByDescending { it.second } // ترتيب حسب الأعلى تشابهاً
            .map { it.first }
            .distinct()
            .take(10) // نأخذ أفضل 10 كلمات متشابهة
            .shuffled() // ثم نختار 3 عشوائياً منها
            .take(3)

        val options = (distractors + correctAnswer).shuffled()

        _uiState.update {
            it.copy(
                currentQuestionIndex = index,
                questionText = questionText,
                questionType = type,
                correctAnswer = correctAnswer,
                options = options,
                selectedOption = null,
                isCorrect = null,
                removedOptions = emptyList(),
                isAnswerRevealed = false
            )
        }
    }

    fun onOptionSelected(option: String) {
        if (_uiState.value.selectedOption != null || _uiState.value.isLevelComplete) return

        val isCorrect = option == _uiState.value.correctAnswer
        _uiState.update { it.copy(selectedOption = option, isCorrect = isCorrect) }

        if (isCorrect) {
            _uiState.update { it.copy(score = it.score + 10) }
            soundManager.playCorrect()
            
            // Update last access
            updateListLastAccess(context, listName)

            // Speak the English word on correct answer if enabled
            if (pronounceOnCorrect) {
                val englishWord = _uiState.value.questionText
                if (englishWord.isNotEmpty()) {
                    soundManager.speak(englishWord)
                }
            }
        } else {
            _uiState.update { it.copy(errors = it.errors + 1) }
            soundManager.playWrong()
        }

        viewModelScope.launch {
            delay(1000)
            generateQuestion(_uiState.value.currentQuestionIndex + 1)
        }
    }

    fun toggleMode() {
        if (!_uiState.value.canToggleDefinition) return
        _uiState.update { it.copy(isDefinitionMode = !it.isDefinitionMode, removedOptions = emptyList(), isAnswerRevealed = false) }
        generateQuestion(_uiState.value.currentQuestionIndex)
    }

    fun removeTwoOptions() {
        val currentState = _uiState.value
        if (currentState.selectedOption != null || currentState.removedOptions.isNotEmpty()) return
        
        if (currencyManager.spendCoins(20)) {
            soundManager.playHint() // Use the new hint sound
            val distractors = currentState.options.filter { it != currentState.correctAnswer }
            val toRemove = distractors.shuffled().take(2)
            
            _uiState.update { it.copy(removedOptions = toRemove, coins = currencyManager.getCoins()) }
        }
    }

    fun revealAnswer() {
        val currentState = _uiState.value
        if (currentState.selectedOption != null || currentState.isAnswerRevealed) return
        
        if (currencyManager.spendCoins(30)) {
            soundManager.playHint() // Use the new hint sound
            _uiState.update { it.copy(isAnswerRevealed = true, coins = currencyManager.getCoins()) }
        }
    }

    fun playQuestionSound() {
        val state = _uiState.value
        val textToSpeak = state.questionText
        if (textToSpeak.isNotEmpty()) {
            soundManager.speak(textToSpeak)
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
        currencyManager.rewardLevelCompletion(listName, levelIndex, stars, selectedDifficulty, gameType = "choice")
        _uiState.update { it.copy(starsEarned = stars, isLevelComplete = true, coins = currencyManager.getCoins()) }
        
        // Play level complete sounds
        if (stars == 3) {
            soundManager.playThreeStars()
        } else {
            soundManager.playLevelComplete()
        }

        LevelStorageHelper.saveProgress(context, listName, "choice", levelIndex, stars)
    }

    override fun onCleared() {
        soundManager.release()
        super.onCleared()
    }
}
