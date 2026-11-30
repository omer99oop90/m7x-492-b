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

data class MatchingGameState(
    val words: List<MatchingItem> = emptyList(),
    val meanings: List<MatchingItem> = emptyList(),
    val connections: List<MatchingConnection> = emptyList(),
    val currentDrag: DragInfo? = null,
    val coins: Int = 100,
    val isLevelComplete: Boolean = false,
    val errorMessage: String? = null,
    val wrongConnectionIds: Set<Int> = emptySet(),
    val errors: Int = 0,
    val timeTakenSeconds: Int = 0,
    val starsEarned: Int = 0
)

data class MatchingItem(
    val id: Int,
    val pairId: Int,
    val text: String,
    val isMatched: Boolean = false
)

data class MatchingConnection(
    val wordId: Int,
    val meaningId: Int,
    val colorIndex: Int
)

data class DragInfo(
    val fromId: Int,
    val isFromWord: Boolean,
    val currentX: Float,
    val currentY: Float
)

class MatchingGameViewModel(
    application: Application,
    private val listName: String,
    private val levelIndex: Int,
    private val englishKey: String,
    private val arabicKey: String
) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MatchingGameState())
    val uiState: StateFlow<MatchingGameState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    
    private val context = getApplication<Application>().applicationContext
    private val currencyManager = CurrencyManager(context)
    private val soundManager = SoundEffectsManager(context)
    private val repository = GameSettingsRepository(context)
    private var pronounceOnCorrect = true
    private var selectedDifficulty = "BEGINNER"

    private val listsFile = File(context.filesDir, "user_lists.json")
    private fun getSessionFile(): File = File(context.filesDir, "matching_session_${listName.hashCode()}_${selectedDifficulty}_$levelIndex.json")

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
                
                if (diffChanged || _uiState.value.words.isEmpty()) {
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

    private fun loadLevelData() {
        try {
            val planJson = LevelStorageHelper.getOrCreateLevelPlan(context, listName, "matching", selectedDifficulty)
            if (levelIndex > 0 && levelIndex <= planJson.length()) {
                val wordsJson = planJson.getJSONArray(levelIndex - 1)
                val wordsList = mutableListOf<MatchingItem>()
                val meaningsList = mutableListOf<MatchingItem>()

                val correctLimit = when (selectedDifficulty) {
                    "BEGINNER" -> minOf(wordsJson.length(), 5)
                    "INTERMEDIATE" -> minOf(wordsJson.length(), 6)
                    "ADVANCED" -> minOf(wordsJson.length(), 8)
                    else -> minOf(wordsJson.length(), 6)
                }
                
                // Track IDs for elements (both correct and distractors)
                var nextId = 0
                
                // Add Correct Pairs
                for (i in 0 until correctLimit) {
                    val obj = wordsJson.getJSONObject(i)
                    val word = obj.optString(englishKey, "")
                    val meaning = obj.optString(arabicKey, "")
                    
                    wordsList.add(MatchingItem(id = nextId, pairId = i, text = word))
                    meaningsList.add(MatchingItem(id = nextId, pairId = i, text = meaning))
                    nextId++
                }
                
                // Add Distractors (Arabic Meanings in the column that should have more elements)
                if (selectedDifficulty != "BEGINNER" && listsFile.exists()) {
                    val allLists = loadUserLists(listsFile)
                    val currentList = allLists.find { it.name.trim() == listName.trim() }
                    if (currentList != null) {
                        val stageMeaningsTexts = meaningsList.map { it.text }.toSet()
                        
                        val availableDistractors = currentList.words.filter { wordData ->
                            val ar = wordData.data[arabicKey] ?: ""
                            ar.isNotEmpty() && ar !in stageMeaningsTexts
                        }.shuffled()
                        
                        val distractorCount = when (selectedDifficulty) {
                            "INTERMEDIATE" -> 1
                            "ADVANCED" -> 2
                            else -> 0
                        }
                        
                        // Add distractors specifically to the Arabic meanings column (should be more than English words)
                        repeat(distractorCount) { idx ->
                            if (idx < availableDistractors.size) {
                                val distractorData = availableDistractors[idx]
                                meaningsList.add(MatchingItem(id = nextId++, pairId = -1, text = distractorData.data[arabicKey] ?: ""))
                            }
                        }
                    }
                }

                _uiState.update { 
                    it.copy(
                        words = wordsList.shuffled(),
                        meanings = meaningsList.shuffled()
                    ) 
                }
                
                loadSession()
            }
        } catch (e: Exception) {
            _uiState.update { it.copy(errorMessage = "Error loading level") }
        }
    }
    
    private fun loadUserLists(file: File): List<WordList> {
        if (!file.exists()) return emptyList()
        return try {
            val lists = mutableListOf<WordList>()
            val jsonArray = JSONArray(file.readText())
            for (i in 0 until jsonArray.length()) {
                val listObj = jsonArray.getJSONObject(i)
                val name = listObj.getString("name")
                val wordsArray = listObj.getJSONArray("words")
                val words = mutableListOf<WordData>()
                for (j in 0 until wordsArray.length()) {
                    val wordObj = wordsArray.getJSONObject(j)
                    val wordMap = mutableMapOf<String, String>()
                    wordObj.keys().forEach { key ->
                        wordMap[key] = wordObj.getString(key)
                    }
                    words.add(WordData(wordMap))
                }
                lists.add(WordList(name, words))
            }
            lists
        } catch (_: Exception) { emptyList() }
    }

    fun onDragStart(id: Int, isFromWord: Boolean, x: Float, y: Float) {
        val item = if (isFromWord) {
            _uiState.value.words.find { it.id == id }
        } else {
            _uiState.value.meanings.find { it.id == id }
        }

        if (item == null) return

        _uiState.update {
            it.copy(currentDrag = DragInfo(id, isFromWord, x, y))
        }
    }

    fun onDragUpdate(x: Float, y: Float) {
        _uiState.update { state ->
            state.currentDrag?.let {
                state.copy(currentDrag = it.copy(currentX = x, currentY = y))
            } ?: state
        }
    }

    fun onDragEnd(targetId: Int?, isTargetWord: Boolean) {
        val drag = _uiState.value.currentDrag ?: return
        
        if (targetId != null && isTargetWord != drag.isFromWord) {
            val wordId = if (drag.isFromWord) drag.fromId else targetId
            val meaningId = if (drag.isFromWord) targetId else drag.fromId

            val filteredConnections = _uiState.value.connections.filter { 
                it.wordId != wordId && it.meaningId != meaningId 
            }

            val colorIndex = when (selectedDifficulty) {
                "BEGINNER" -> (wordId + meaningId) % 10
                "INTERMEDIATE" -> (wordId + meaningId) % 3
                "ADVANCED" -> 0
                else -> (wordId + meaningId) % 10
            }

            val newConnections = filteredConnections + MatchingConnection(
                wordId = wordId,
                meaningId = meaningId,
                colorIndex = colorIndex
            )

            val matchedWordIds = newConnections.map { it.wordId }.toSet()
            val matchedMeaningIds = newConnections.map { it.meaningId }.toSet()

            _uiState.update { state ->
                state.copy(
                    words = state.words.map { it.copy(isMatched = it.id in matchedWordIds) },
                    meanings = state.meanings.map { it.copy(isMatched = it.id in matchedMeaningIds) },
                    connections = newConnections,
                    currentDrag = null,
                    wrongConnectionIds = emptySet()
                )
            }
            
            saveSession()
            if (newConnections.size == _uiState.value.words.size) {
                checkWin() 
            }
            
            // Update last access if the connection is correct
            val word = _uiState.value.words.find { it.id == wordId }
            val meaning = _uiState.value.meanings.find { it.id == meaningId }
            if (word != null && meaning != null && word.pairId == meaning.pairId) {
                if (pronounceOnCorrect) {
                    soundManager.speak(word.text)
                }
                updateListLastAccess(context, listName)
            }
            return
        } else if (targetId == null) {
            val filteredConnections = _uiState.value.connections.filter { 
                if (drag.isFromWord) it.wordId != drag.fromId else it.meaningId != drag.fromId 
            }
            
            if (filteredConnections.size != _uiState.value.connections.size) {
                val matchedWordIds = filteredConnections.map { it.wordId }.toSet()
                val matchedMeaningIds = filteredConnections.map { it.meaningId }.toSet()

                _uiState.update { state ->
                    state.copy(
                        words = state.words.map { it.copy(isMatched = it.id in matchedWordIds) },
                        meanings = state.meanings.map { it.copy(isMatched = it.id in matchedMeaningIds) },
                        connections = filteredConnections,
                        currentDrag = null,
                        wrongConnectionIds = emptySet()
                    )
                }
                saveSession()
                return
            }
        }
        
        _uiState.update { it.copy(currentDrag = null) }
    }

    fun useHint() {
        if (_uiState.value.coins < 10) {
            _uiState.update { it.copy(errorMessage = "Not enough coins") }
            viewModelScope.launch { delay(1000); _uiState.update { it.copy(errorMessage = null) } }
            return
        }

        val state = _uiState.value
        
        val correctlyMatchedWordIds = state.connections.filter { conn ->
            val word = state.words.find { it.id == conn.wordId }
            val meaning = state.meanings.find { it.id == conn.meaningId }
            word != null && meaning != null && word.pairId == meaning.pairId
        }.map { it.wordId }.toSet()

        val availableWordsForHint = state.words.filter { it.id !in correctlyMatchedWordIds }
        
        if (availableWordsForHint.isEmpty()) return

        val hintWord = availableWordsForHint.random()
        val hintMeaning = state.meanings.find { it.pairId == hintWord.pairId } ?: return

        val wordId = hintWord.id
        val meaningId = hintMeaning.id

        val filteredConnections = state.connections.filter { 
            it.wordId != wordId && it.meaningId != meaningId 
        }

        val colorIndex = when (selectedDifficulty) {
            "BEGINNER" -> (wordId + meaningId) % 10
            "INTERMEDIATE" -> (wordId + meaningId) % 3
            "ADVANCED" -> 0
            else -> (wordId + meaningId) % 10
        }

        val newConnections = filteredConnections + MatchingConnection(
            wordId = wordId,
            meaningId = meaningId,
            colorIndex = colorIndex
        )

        val matchedWordIds = newConnections.map { it.wordId }.toSet()
        val matchedMeaningIds = newConnections.map { it.meaningId }.toSet()

        _uiState.update { currentState ->
            if (currencyManager.spendCoins(10)) {
                soundManager.playCoinReward() // Play coin sound when spending
            }
            
            // Speak the hint word if enabled
            if (pronounceOnCorrect) {
                soundManager.speak(hintWord.text)
            }

            currentState.copy(
                words = currentState.words.map { it.copy(isMatched = it.id in matchedWordIds) },
                meanings = currentState.meanings.map { it.copy(isMatched = it.id in matchedMeaningIds) },
                connections = newConnections,
                coins = currencyManager.getCoins(),
                wrongConnectionIds = emptySet()
            )
        }
        
        saveSession()
        if (newConnections.size == _uiState.value.words.size) {
            checkWin()
        }
    }

    private fun checkWin() {
        // Winning condition: All correct pairs are connected. Distractors are ignored.
        val correctPairsCount = _uiState.value.words.count { it.pairId != -1 }
        
        val wrongIds = mutableSetOf<Int>()
        var correctConnectionsCount = 0
        
        _uiState.value.connections.forEach { conn ->
            val word = _uiState.value.words.find { it.id == conn.wordId }
            val meaning = _uiState.value.meanings.find { it.id == conn.meaningId }
            if (word != null && meaning != null) {
                if (word.pairId == meaning.pairId && word.pairId != -1) {
                    correctConnectionsCount++
                } else {
                    wrongIds.add(word.id)
                    wrongIds.add(meaning.id)
                }
            }
        }

        if (correctConnectionsCount == correctPairsCount && wrongIds.isEmpty()) {
            soundManager.playCorrect()
            timerJob?.cancel()
            val stars = StarRatingCalculator.calculateStars(
                gameType = StarRatingCalculator.GameType.MATCHING,
                numberOfWords = _uiState.value.words.size,
                errors = _uiState.value.errors,
                timeTakenSeconds = _uiState.value.timeTakenSeconds,
                difficulty = selectedDifficulty
            )
            currencyManager.rewardLevelCompletion(listName, levelIndex, stars, selectedDifficulty, gameType = "matching")
            _uiState.update { it.copy(isLevelComplete = true, starsEarned = stars, wrongConnectionIds = emptySet(), coins = currencyManager.getCoins()) }
            
            // Play level complete sounds
            if (stars == 3) {
                soundManager.playThreeStars()
            } else {
                soundManager.playLevelComplete()
            }

            LevelStorageHelper.saveProgress(context, listName, "matching", levelIndex, stars)
            val sessionFile = getSessionFile()
            if (sessionFile.exists()) sessionFile.delete()
        } else {
            soundManager.playWrong()
            _uiState.update { it.copy(wrongConnectionIds = wrongIds, errors = it.errors + wrongIds.size / 2) }
        }
    }

    fun resetConnections() {
        _uiState.update { state ->
            state.copy(
                connections = emptyList(),
                words = state.words.map { it.copy(isMatched = false) },
                meanings = state.meanings.map { it.copy(isMatched = false) },
                wrongConnectionIds = emptySet(),
                currentDrag = null
            )
        }
        val sessionFile = getSessionFile()
        if (sessionFile.exists()) sessionFile.delete()
    }

    fun addBonusCoins(amount: Int) {
        currencyManager.addCoins(amount)
        _uiState.update { it.copy(coins = currencyManager.getCoins()) }
    }

    private fun saveSession() {
        try {
            val obj = JSONObject()
            val connArray = JSONArray()
            _uiState.value.connections.forEach { conn ->
                val c = JSONObject()
                c.put("wordId", conn.wordId)
                c.put("meaningId", conn.meaningId)
                c.put("colorIndex", conn.colorIndex)
                connArray.put(c)
            }
            obj.put("connections", connArray)
            getSessionFile().writeText(obj.toString())
        } catch (e: Exception) {}
    }

    private fun loadSession() {
        val sessionFile = getSessionFile()
        if (!sessionFile.exists()) return
        try {
            val obj = JSONObject(sessionFile.readText())
            val connArray = obj.getJSONArray("connections")
            val validWordIds = _uiState.value.words.map { it.id }.toSet()
            val validMeaningIds = _uiState.value.meanings.map { it.id }.toSet()
            val newConnections = mutableListOf<MatchingConnection>()
            val matchedWordIds = mutableSetOf<Int>()
            val matchedMeaningIds = mutableSetOf<Int>()
            
            for (i in 0 until connArray.length()) {
                val c = connArray.getJSONObject(i)
                val wordId = c.getInt("wordId")
                val meaningId = c.getInt("meaningId")
                val colorIndex = c.getInt("colorIndex")
                if (wordId in validWordIds && meaningId in validMeaningIds) {
                    newConnections.add(MatchingConnection(wordId, meaningId, colorIndex))
                    matchedWordIds.add(wordId)
                    matchedMeaningIds.add(meaningId)
                }
            }

            _uiState.update { state ->
                state.copy(
                    connections = newConnections,
                    words = state.words.map { if (it.id in matchedWordIds) it.copy(isMatched = true) else it },
                    meanings = state.meanings.map { if (it.id in matchedMeaningIds) it.copy(isMatched = true) else it }
                )
            }
        } catch (e: Exception) {}
    }

    override fun onCleared() {
        soundManager.release()
        super.onCleared()
    }
}
