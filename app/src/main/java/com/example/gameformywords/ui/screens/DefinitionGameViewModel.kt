package com.example.gameformywords.ui.screens

import android.app.Application
import android.speech.tts.TextToSpeech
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
import java.util.Locale

data class GameState(
    val currentWordIndex: Int = 0,
    val totalWordsInLevel: Int = 0,
    val definition: String = "",
    val wordLength: Int = 0,
    val revealedIndices: Set<Int> = emptySet(),
    val userAnswer: List<String> = emptyList(),
    val shuffledLetters: List<LetterInfo> = emptyList(),
    val hintsLeft: Int = 3,
    val score: Int = 0,
    val coins: Int = 0,
    val isGameOver: Boolean = false,
    val isLevelComplete: Boolean = false,
    val showSuccess: Boolean = false,
    val errorMessage: String? = null,
    val errors: Int = 0,
    val timeTakenSeconds: Int = 0,
    val starsEarned: Int = 0
)


data class LetterInfo(
    val char: String,
    val id: Int,
    val isUsed: Boolean = false
)

class DefinitionGameViewModel(
    application: Application,
    private val listName: String,
    private val levelIndex: Int,
    private val englishKey: String,
    private val definitionKey: String
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(GameState())
    val uiState: StateFlow<GameState> = _uiState.asStateFlow()

    private var levelWords: List<WordData> = emptyList()
    private var tts: TextToSpeech? = null
    private var timerJob: Job? = null
    
    private val context = getApplication<Application>().applicationContext
    private val currencyManager = CurrencyManager(context)
    private val soundManager = SoundEffectsManager(context)
    private val repository = GameSettingsRepository(context)
    private var pronounceOnCorrect = true
    private var selectedDifficulty = "BEGINNER"

    private val scoreFile = File(context.filesDir, "user_score.json")
    private val sessionFile = File(context.filesDir, "session_progress_definition_${listName.hashCode()}.json")

    init {
        _uiState.update { it.copy(coins = currencyManager.getCoins()) }
        loadScore()
        setupTTS()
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
                    loadLevelData()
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


    private fun setupTTS() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
            }
        }
    }

    private fun loadLevelData() {
        try {
            val planJson = LevelStorageHelper.getOrCreateLevelPlan(context, listName, "definition", selectedDifficulty)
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
                val savedIndex = loadSessionIndex()
                startWord(savedIndex)
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Error loading level") }
        }
    }

    private fun startWord(index: Int) {
        if (index >= levelWords.size) {
            completeLevel()
            return
        }

        saveSessionIndex(index)
        
        val word = levelWords[index].data[englishKey]?.uppercase() ?: ""
        val definition = levelWords[index].data[definitionKey] ?: ""
        
        val letters = word.toList().map { it.toString() }.toMutableList()
        val extraCount = when (selectedDifficulty) {
            "BEGINNER" -> 1
            "INTERMEDIATE" -> 3
            "ADVANCED" -> 5
            else -> 3
        }
        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        repeat(extraCount) {
            letters.add(alphabet.random().toString())
        }
        
        val shuffled = letters.shuffled().mapIndexed { i, char -> LetterInfo(char, i) }

        _uiState.update { 
            it.copy(
                currentWordIndex = index,
                totalWordsInLevel = levelWords.size,
                definition = definition,
                wordLength = word.length,
                revealedIndices = emptySet(),
                userAnswer = List(word.length) { "" },
                shuffledLetters = shuffled,
                showSuccess = false
            )
        }
    }

    fun onLetterClick(letterInfo: LetterInfo) {
        val currentState = _uiState.value
        if (letterInfo.isUsed || currentState.showSuccess || currentState.isLevelComplete) return

        val emptyIndex = currentState.userAnswer.indexOfFirst { it.isEmpty() }
        
        if (emptyIndex != -1) {
            val newUserAnswer = currentState.userAnswer.toMutableList()
            newUserAnswer[emptyIndex] = letterInfo.char
            
            val newShuffled = currentState.shuffledLetters.map {
                if (it.id == letterInfo.id) it.copy(isUsed = true) else it
            }
            
            _uiState.update { it.copy(userAnswer = newUserAnswer, shuffledLetters = newShuffled) }

            if (newUserAnswer.none { it.isEmpty() }) {
                checkAnswer(newUserAnswer)
            }
        }
    }

    fun onAnswerLetterClick(index: Int) {
        val currentState = _uiState.value
        if (currentState.showSuccess || currentState.isLevelComplete || index !in currentState.userAnswer.indices) return
        val charToRemove = currentState.userAnswer[index]
        
        if (charToRemove.isNotEmpty() && index !in currentState.revealedIndices) {
            val newUserAnswer = currentState.userAnswer.toMutableList()
            newUserAnswer[index] = ""
            
            var found = false
            val newShuffled = currentState.shuffledLetters.map {
                if (!found && it.char == charToRemove && it.isUsed) {
                    found = true
                    it.copy(isUsed = false)
                } else it
            }
            
            _uiState.update { it.copy(userAnswer = newUserAnswer, shuffledLetters = newShuffled) }
        }
    }

    fun checkAnswer(currentAnswer: List<String>? = null) {
        val currentState = _uiState.value
        if (currentState.showSuccess || currentState.isLevelComplete) return
        val currentWord = levelWords.getOrNull(currentState.currentWordIndex) ?: return
        val answer = (currentAnswer ?: currentState.userAnswer).joinToString("")
        val correct = currentWord.data[englishKey]?.uppercase() ?: ""

        if (answer == correct) {
            if (pronounceOnCorrect) {
                speakWord(correct)
            }
            soundManager.playCorrect()
            currencyManager.addCoins(5)
            soundManager.playCoinReward() // Play coin reward sound
            _uiState.update { it.copy(showSuccess = true, score = it.score + 10, coins = currencyManager.getCoins()) }
            saveScore(_uiState.value.score)
            
            // Update last access
            updateListLastAccess(context, listName)

            viewModelScope.launch {
                delay(2000)
                startWord(currentState.currentWordIndex + 1)
            }
        } else {
            soundManager.playWrong()
            _uiState.update { it.copy(errorMessage = "Incorrect answer", errors = it.errors + 1) }
            viewModelScope.launch {
                delay(1500)
                _uiState.update { it.copy(errorMessage = null) }
            }
        }
    }


    fun useHint() {
        val currentState = _uiState.value
        if (currentState.showSuccess || currentState.isLevelComplete) return
        val currentWord = levelWords.getOrNull(currentState.currentWordIndex) ?: return
        if (currentState.coins < 5) {
            _uiState.update { it.copy(errorMessage = "Not enough coins") }
            viewModelScope.launch { delay(1000); _uiState.update { it.copy(errorMessage = null) } }
            return
        }

        val correct = currentWord.data[englishKey]?.uppercase() ?: ""
        val unrevealed = (0 until correct.length).filter { index ->
            index !in currentState.revealedIndices &&
                (currentState.userAnswer.getOrNull(index).isNullOrEmpty() || currentState.userAnswer[index] != correct[index].toString())
        }
        
        if (unrevealed.isNotEmpty()) {
            val indexToReveal = unrevealed.random()
            val charToReveal = correct[indexToReveal].toString()
            
            val newUserAnswer = currentState.userAnswer.toMutableList()
            
            val oldChar = newUserAnswer[indexToReveal]
            var newShuffled = currentState.shuffledLetters
            if (oldChar.isNotEmpty()) {
                var foundBack = false
                newShuffled = newShuffled.map {
                    if (!foundBack && it.char == oldChar && it.isUsed) {
                        foundBack = true
                        it.copy(isUsed = false)
                    } else it
                }
            }

            var foundTake = false
            newShuffled = newShuffled.map {
                if (!foundTake && it.char == charToReveal && !it.isUsed) {
                    foundTake = true
                    it.copy(isUsed = true)
                } else it
            }

            newUserAnswer[indexToReveal] = charToReveal
            if (currencyManager.spendCoins(5)) {
                soundManager.playCoinReward() // Play coin sound when spending
            }
            
            _uiState.update { 
                it.copy(
                    userAnswer = newUserAnswer,
                    revealedIndices = it.revealedIndices + indexToReveal,
                    shuffledLetters = newShuffled,
                    coins = currencyManager.getCoins()
                )
            }

            if (newUserAnswer.none { it.isEmpty() }) {
                checkAnswer(newUserAnswer)
            }
        }
    }

    private fun speakWord(word: String) {
        tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, null)
    }

    private fun loadSessionIndex(): Int {
        if (sessionFile.exists()) {
            try {
                val obj = JSONObject(sessionFile.readText())
                return obj.optInt(levelIndex.toString(), 0)
            } catch (e: Exception) {}
        }
        return 0
    }

    private fun saveSessionIndex(index: Int) {
        try {
            val obj = if (sessionFile.exists()) JSONObject(sessionFile.readText()) else JSONObject()
            obj.put(levelIndex.toString(), index)
            sessionFile.writeText(obj.toString())
        } catch (e: Exception) {}
    }

    private fun completeLevel() {
        timerJob?.cancel()
        val stars = StarRatingCalculator.calculateStars(
            gameType = StarRatingCalculator.GameType.DEFINITION,
            numberOfWords = levelWords.size,
            errors = _uiState.value.errors,
            timeTakenSeconds = _uiState.value.timeTakenSeconds,
            difficulty = selectedDifficulty
        )
        currencyManager.rewardLevelCompletion(listName, levelIndex, stars, selectedDifficulty, gameType = "definition")
        _uiState.update { it.copy(starsEarned = stars, isLevelComplete = true, coins = currencyManager.getCoins()) }
        
        // Play level complete sounds
        if (stars == 3) {
            soundManager.playThreeStars()
        } else {
            soundManager.playLevelComplete()
        }

        LevelStorageHelper.saveProgress(context, listName, "definition", levelIndex, stars)
        saveSessionIndex(0)
    }


    private fun loadScore() {
        if (scoreFile.exists()) {
            try {
                val obj = JSONObject(scoreFile.readText())
                _uiState.update { it.copy(score = obj.optInt("total", 0)) }
            } catch (e: Exception) {}
        }
    }

    private fun saveScore(total: Int) {
        try {
            val obj = JSONObject()
            obj.put("total", total)
            scoreFile.writeText(obj.toString())
        } catch (e: Exception) {}
    }

    fun addBonusCoins(amount: Int) {
        currencyManager.addCoins(amount)
        _uiState.update { it.copy(coins = currencyManager.getCoins()) }
    }

    override fun onCleared() {
        tts?.stop()
        tts?.shutdown()
        soundManager.release()
        super.onCleared()
    }
}
