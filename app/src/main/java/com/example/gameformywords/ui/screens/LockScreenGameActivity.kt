package com.example.gameformywords.ui.screens

import android.app.Application
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gameformywords.R
import com.example.gameformywords.data.repository.GameSettingsRepository
import com.example.gameformywords.ui.theme.BrandYellow
import com.example.gameformywords.ui.theme.GameForMyWordsTheme
import com.example.gameformywords.ui.utils.CurrencyManager
import com.example.gameformywords.ui.utils.LevelStorageHelper
import com.example.gameformywords.ui.utils.LockScreenManager
import com.example.gameformywords.ui.utils.SoundEffectsManager
import com.example.gameformywords.ui.utils.StreakManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.Locale

class LockScreenGameActivity : ComponentActivity() {

    private var reloadTrigger by mutableIntStateOf(0)
    private var isTestLaunch: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isTestLaunch = intent?.getBooleanExtra(EXTRA_IS_TEST_LAUNCH, false) == true
        activeInstance = WeakReference(this)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        enableEdgeToEdge()

        setContent {
            val repository = remember { GameSettingsRepository(applicationContext) }
            val darkMode by repository.darkModeFlow.collectAsStateWithLifecycle(initialValue = false)

            GameForMyWordsTheme(darkTheme = darkMode) {
                LockScreenGameRoot(
                    reloadTrigger = reloadTrigger,
                    isDark = darkMode,
                    onClose = { finish() }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        isVisible = true
        activeInstance = WeakReference(this)
    }

    override fun onStop() {
        isVisible = false
        super.onStop()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isTestLaunch = intent.getBooleanExtra(EXTRA_IS_TEST_LAUNCH, false)
        reloadTrigger++
    }

    override fun onDestroy() {
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_IS_TEST_LAUNCH = "extra_is_test_launch"

        @Volatile
        var isVisible: Boolean = false

        @Volatile
        private var activeInstance: WeakReference<LockScreenGameActivity>? = null

        fun dismissIfUnlocked() {
            val activity = activeInstance?.get() ?: return
            if (!activity.isTestLaunch && !activity.isFinishing && !activity.isDestroyed) {
                activity.finish()
            }
        }
    }
}

enum class LockGameMode(val id: String, val arabicTitle: String) {
    CHOICE("choice", "اختر المعنى الصحيح"),
    AUDIO_CHOICE("audio_choice", "استمع واختر المعنى"),
    DEFINITION("definition", "تخمين الكلمة"),
    SPELLING("spelling", "اسمع واكتب"),
    WORD_SEARCH("word_search", "البحث عن الكلمات"),
    MATCHING("matching", "مطابقة الكلمة مع المعنى")
}

data class LockScreenGameState(
    val isLoading: Boolean = true,
    val hasWord: Boolean = false,
    val mode: LockGameMode = LockGameMode.CHOICE,
    val listName: String = "",
    val rawEnglishWord: String = "",
    val englishWord: String = "",
    val arabicMeaning: String = "",
    val definition: String = "",
    val exampleSentence: String = "",
    val isHardWord: Boolean = false,
    val comboCount: Int = 0,
    val weeklyWordsCount: Int = 0,
    // Choice / AudioChoice
    val options: List<String> = emptyList(),
    val correctOption: String = "",
    val selectedOption: String? = null,
    // Spelling / Definition
    val wordLength: Int = 0,
    val userAnswer: List<String> = emptyList(),
    val shuffledLetters: List<LetterInfo> = emptyList(),
    val revealedIndices: Set<Int> = emptySet(),
    // Word Search
    val wordSearchGridSize: Int = 0,
    val wordSearchGrid: List<List<Char>> = emptyList(),
    val wordSearchTargetCells: Set<Pair<Int, Int>> = emptySet(),
    val wordSearchSelectedCells: List<Pair<Int, Int>> = emptyList(),
    // Matching
    val matchingLeftWords: List<Pair<String, String>> = emptyList(),
    val matchingRightMeanings: List<Pair<String, String>> = emptyList(),
    val matchingSelectedLeft: String? = null,
    val matchingSelectedRight: String? = null,
    val matchingMatchedIds: Set<String> = emptySet(),
    val matchingWrongPair: Pair<String, String>? = null,
    // Status
    val isAnswered: Boolean = false,
    val isCorrect: Boolean? = null,
    val coinsEarned: Int = 0,
    val coins: Int = 0,
    val feedbackMessage: String? = null
)

class LockScreenGameViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val repository = GameSettingsRepository(context)
    private val currencyManager = CurrencyManager(context)
    private val soundManager = SoundEffectsManager(context)

    private val _uiState = MutableStateFlow(LockScreenGameState(coins = currencyManager.getCoins()))
    val uiState: StateFlow<LockScreenGameState> = _uiState.asStateFlow()

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private var pendingAutoSpeakWord: String? = null
    private var autoCloseJob: Job? = null

    private var pronounceOnCorrect = true
    private var pronounceOnStart = false
    private var selectedDifficulty = "BEGINNER"
    private var autoCloseOnCorrect = false
    private var sessionCombo = 0

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                isTtsReady = true
                pendingAutoSpeakWord?.let { word ->
                    pendingAutoSpeakWord = null
                    speak(word)
                }
            }
        }
        loadRandomWordGame()
    }

    fun loadRandomWordGame() {
        autoCloseJob?.cancel()
        viewModelScope.launch {
            val lockPrefs = repository.lockScreenPreferencesFlow.first()
            val learnPrefs = repository.learningPreferencesFlow.first()

            pronounceOnCorrect = learnPrefs.pronounceOnCorrect
            pronounceOnStart = learnPrefs.pronounceOnStart
            selectedDifficulty = learnPrefs.selectedDifficulty
            autoCloseOnCorrect = lockPrefs.autoCloseOnCorrect
            soundManager.setSettings(learnPrefs.soundEnabled, learnPrefs.volume)

            val stats = LockScreenManager.getStats(context)

            val allLists = LevelStorageHelper.loadUserLists(context)
            val candidateLists = allLists.filter { list ->
                list.words.isNotEmpty() &&
                    (lockPrefs.selectedListName == "ALL" || list.name.trim() == lockPrefs.selectedListName.trim())
            }.ifEmpty { allLists.filter { it.words.isNotEmpty() } }

            val picked = LockScreenManager.pickWeightedWord(
                context = context,
                candidateLists = candidateLists,
                smartReviewEnabled = lockPrefs.smartReviewEnabled
            )

            if (picked == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        hasWord = false,
                        coins = currencyManager.getCoins(),
                        comboCount = sessionCombo,
                        weeklyWordsCount = stats.weeklyWordsCount
                    )
                }
                return@launch
            }

            val (chosenList, chosenWordData) = picked

            val english = (chosenWordData.data[chosenList.englishKey] ?: "").trim()
            val arabic = (chosenWordData.data[chosenList.arabicKey] ?: "").trim()
            val definition = (chosenWordData.data[chosenList.definitionKey] ?: "").trim()
            val example = (chosenWordData.data["example"] ?: chosenWordData.data["sentence"] ?: "").trim()
            val isHard = LockScreenManager.isHardWord(context, english)

            val cleanSpellingTarget = english.uppercase().filter { it.isLetter() }

            val allPoolWords = candidateLists.flatMap { list ->
                list.words.map { w ->
                    Triple(
                        (w.data[list.englishKey] ?: "").trim(),
                        (w.data[list.arabicKey] ?: "").trim(),
                        (w.data[list.definitionKey] ?: "").trim()
                    )
                }
            }

            val distinctMatchingPairs = allPoolWords
                .filter { it.first.isNotEmpty() && it.second.isNotEmpty() }
                .distinctBy { it.first.lowercase() }

            val validModes = buildList {
                if (english.isNotEmpty() && (arabic.isNotEmpty() || definition.isNotEmpty())) {
                    add(LockGameMode.CHOICE)
                }
                if (english.isNotEmpty() && arabic.isNotEmpty()) {
                    add(LockGameMode.AUDIO_CHOICE)
                }
                if (cleanSpellingTarget.length >= 2) {
                    add(LockGameMode.SPELLING)
                    if (definition.isNotEmpty()) {
                        add(LockGameMode.DEFINITION)
                    }
                }
                if (cleanSpellingTarget.length in 2..9) {
                    add(LockGameMode.WORD_SEARCH)
                }
                if (distinctMatchingPairs.size >= 2) {
                    add(LockGameMode.MATCHING)
                }
            }

            val filteredModes = validModes.filter { it.id in lockPrefs.allowedGameTypes }
            val chosenMode = (filteredModes.ifEmpty { validModes }).randomOrNull() ?: LockGameMode.CHOICE

            when (chosenMode) {
                LockGameMode.CHOICE, LockGameMode.AUDIO_CHOICE -> {
                    val useDef = chosenMode == LockGameMode.CHOICE && arabic.isEmpty() && definition.isNotEmpty()
                    val correct = if (useDef) definition else arabic.ifEmpty { english }
                    val distractors = allPoolWords
                        .filter { !it.first.equals(english, ignoreCase = true) }
                        .map { if (useDef) it.third else it.second }
                        .filter { it.isNotEmpty() && it != correct }
                        .distinct()
                        .shuffled()
                        .take(3)
                    val options = (distractors + correct).distinct().shuffled()

                    _uiState.value = LockScreenGameState(
                        isLoading = false,
                        hasWord = true,
                        mode = chosenMode,
                        listName = chosenList.name,
                        rawEnglishWord = english,
                        englishWord = english,
                        arabicMeaning = arabic,
                        definition = definition,
                        exampleSentence = example,
                        isHardWord = isHard,
                        comboCount = sessionCombo,
                        weeklyWordsCount = stats.weeklyWordsCount,
                        options = options,
                        correctOption = correct,
                        coins = currencyManager.getCoins()
                    )

                    if (chosenMode == LockGameMode.AUDIO_CHOICE || pronounceOnStart) {
                        speak(english)
                    }
                }

                LockGameMode.SPELLING, LockGameMode.DEFINITION -> {
                    val letters = cleanSpellingTarget.toList().map { it.toString() }.toMutableList()
                    if (chosenMode == LockGameMode.DEFINITION) {
                        val extraCount = when (selectedDifficulty) {
                            "BEGINNER" -> 1
                            "INTERMEDIATE" -> 3
                            "ADVANCED" -> 5
                            else -> 2
                        }
                        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
                        repeat(extraCount) {
                            letters.add(alphabet.random().toString())
                        }
                    }
                    val shuffled = letters.shuffled().mapIndexed { i, ch -> LetterInfo(ch, i) }

                    _uiState.value = LockScreenGameState(
                        isLoading = false,
                        hasWord = true,
                        mode = chosenMode,
                        listName = chosenList.name,
                        rawEnglishWord = english,
                        englishWord = cleanSpellingTarget,
                        arabicMeaning = arabic,
                        definition = definition,
                        exampleSentence = example,
                        isHardWord = isHard,
                        comboCount = sessionCombo,
                        weeklyWordsCount = stats.weeklyWordsCount,
                        wordLength = cleanSpellingTarget.length,
                        userAnswer = List(cleanSpellingTarget.length) { "" },
                        shuffledLetters = shuffled,
                        coins = currencyManager.getCoins()
                    )

                    if (chosenMode == LockGameMode.SPELLING || pronounceOnStart) {
                        speak(english)
                    }
                }

                LockGameMode.WORD_SEARCH -> {
                    val gridSize = maxOf(6, minOf(9, cleanSpellingTarget.length + 1))
                    val (grid, targetCells) = generateWordSearchGrid(cleanSpellingTarget, gridSize)
                    _uiState.value = LockScreenGameState(
                        isLoading = false,
                        hasWord = true,
                        mode = LockGameMode.WORD_SEARCH,
                        listName = chosenList.name,
                        rawEnglishWord = english,
                        englishWord = cleanSpellingTarget,
                        arabicMeaning = arabic,
                        definition = definition,
                        exampleSentence = example,
                        isHardWord = isHard,
                        comboCount = sessionCombo,
                        weeklyWordsCount = stats.weeklyWordsCount,
                        wordLength = cleanSpellingTarget.length,
                        wordSearchGridSize = gridSize,
                        wordSearchGrid = grid,
                        wordSearchTargetCells = targetCells,
                        coins = currencyManager.getCoins()
                    )
                    if (pronounceOnStart) {
                        speak(english)
                    }
                }

                LockGameMode.MATCHING -> {
                    val selectedPairs = distinctMatchingPairs.shuffled().take(4)
                    val leftList = selectedPairs.map { it.first to it.first }.shuffled()
                    val rightList = selectedPairs.map { it.first to it.second }.shuffled()
                    val leadEn = selectedPairs.firstOrNull()?.first.orEmpty()
                    val leadAr = selectedPairs.firstOrNull()?.second.orEmpty()
                    _uiState.value = LockScreenGameState(
                        isLoading = false,
                        hasWord = true,
                        mode = LockGameMode.MATCHING,
                        listName = chosenList.name,
                        rawEnglishWord = leadEn,
                        englishWord = leadEn,
                        arabicMeaning = leadAr,
                        isHardWord = LockScreenManager.isHardWord(context, leadEn),
                        comboCount = sessionCombo,
                        weeklyWordsCount = stats.weeklyWordsCount,
                        matchingLeftWords = leftList,
                        matchingRightMeanings = rightList,
                        coins = currencyManager.getCoins()
                    )
                }
            }
        }
    }

    fun toggleHardWord() {
        val state = _uiState.value
        val targetEn = state.rawEnglishWord.ifEmpty { state.englishWord }
        if (targetEn.isEmpty()) return
        val nowHard = LockScreenManager.toggleHardWord(
            context = context,
            englishWord = targetEn,
            arabicMeaning = state.arabicMeaning,
            definition = state.definition,
            example = state.exampleSentence
        )
        _uiState.update {
            it.copy(
                isHardWord = nowHard,
                feedbackMessage = if (nowHard) "تمت الإضافة إلى كلمات صعبة ★" else "تمت الإزالة من كلمات صعبة"
            )
        }
    }

    private fun generateWordSearchGrid(target: String, size: Int): Pair<List<List<Char>>, Set<Pair<Int, Int>>> {
        val grid = Array(size) { CharArray(size) { ' ' } }
        val directions = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        val candidates = mutableListOf<List<Pair<Int, Int>>>()

        for ((dr, dc) in directions) {
            for (r in 0 until size) {
                for (c in 0 until size) {
                    val endR = r + dr * (target.length - 1)
                    val endC = c + dc * (target.length - 1)
                    if (endR in 0 until size && endC in 0 until size) {
                        candidates.add((0 until target.length).map { i -> (r + dr * i) to (c + dc * i) })
                    }
                }
            }
        }

        val chosenPath = candidates.randomOrNull()
            ?: (0 until minOf(size, target.length)).map { i -> 0 to i }

        chosenPath.forEachIndexed { idx, (r, c) ->
            if (idx < target.length) {
                grid[r][c] = target[idx]
            }
        }

        val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (grid[r][c] == ' ') {
                    grid[r][c] = alphabet.random()
                }
            }
        }

        return grid.map { it.toList() } to chosenPath.toSet()
    }

    fun onWordSearchCellClick(row: Int, col: Int, onAutoClose: () -> Unit) {
        val state = _uiState.value
        if (state.isAnswered) return
        val cell = row to col
        val current = state.wordSearchSelectedCells.toMutableList()
        if (cell in current) {
            current.remove(cell)
            _uiState.update { it.copy(wordSearchSelectedCells = current, feedbackMessage = null) }
            return
        }

        current.add(cell)
        val formed = current.joinToString("") { (r, c) -> state.wordSearchGrid[r][c].toString() }

        if (current.toSet() == state.wordSearchTargetCells || formed == state.englishWord) {
            val reward = handleCorrectAnswer(state.listName, state.rawEnglishWord.ifEmpty { state.englishWord }, onAutoClose)
            _uiState.update {
                it.copy(
                    wordSearchSelectedCells = current,
                    isAnswered = true,
                    isCorrect = true,
                    coinsEarned = reward.first,
                    coins = currencyManager.getCoins(),
                    comboCount = sessionCombo,
                    weeklyWordsCount = reward.second,
                    feedbackMessage = reward.third
                )
            }
        } else if (current.size >= state.englishWord.length) {
            recordWrongAttempt(state.rawEnglishWord.ifEmpty { state.englishWord })
            _uiState.update {
                it.copy(
                    wordSearchSelectedCells = emptyList(),
                    comboCount = 0,
                    feedbackMessage = "ليست الكلمة المطلوبة، حاول مجدداً"
                )
            }
        } else {
            _uiState.update { it.copy(wordSearchSelectedCells = current, feedbackMessage = null) }
        }
    }

    fun resetWordSearchSelection() {
        val state = _uiState.value
        if (state.isAnswered) return
        _uiState.update { it.copy(wordSearchSelectedCells = emptyList(), feedbackMessage = null) }
    }

    fun onMatchingLeftClick(id: String, onAutoClose: () -> Unit) {
        val state = _uiState.value
        if (state.isAnswered || id in state.matchingMatchedIds) return
        val nextLeft = if (state.matchingSelectedLeft == id) null else id
        val right = state.matchingSelectedRight
        if (nextLeft != null && right != null) {
            evaluateMatchingPair(nextLeft, right, onAutoClose)
        } else {
            _uiState.update {
                it.copy(matchingSelectedLeft = nextLeft, matchingWrongPair = null, feedbackMessage = null)
            }
        }
    }

    fun onMatchingRightClick(id: String, onAutoClose: () -> Unit) {
        val state = _uiState.value
        if (state.isAnswered || id in state.matchingMatchedIds) return
        val nextRight = if (state.matchingSelectedRight == id) null else id
        val left = state.matchingSelectedLeft
        if (left != null && nextRight != null) {
            evaluateMatchingPair(left, nextRight, onAutoClose)
        } else {
            _uiState.update {
                it.copy(matchingSelectedRight = nextRight, matchingWrongPair = null, feedbackMessage = null)
            }
        }
    }

    private fun evaluateMatchingPair(leftId: String, rightId: String, onAutoClose: () -> Unit) {
        val state = _uiState.value
        if (leftId == rightId) {
            val newMatched = state.matchingMatchedIds + leftId
            speak(leftId)
            if (newMatched.size == state.matchingLeftWords.size) {
                val reward = handleCorrectAnswer(state.listName, leftId, onAutoClose)
                _uiState.update {
                    it.copy(
                        matchingMatchedIds = newMatched,
                        matchingSelectedLeft = null,
                        matchingSelectedRight = null,
                        matchingWrongPair = null,
                        isAnswered = true,
                        isCorrect = true,
                        coinsEarned = reward.first,
                        coins = currencyManager.getCoins(),
                        comboCount = sessionCombo,
                        weeklyWordsCount = reward.second,
                        feedbackMessage = reward.third
                    )
                }
            } else {
                soundManager.playCorrect()
                _uiState.update {
                    it.copy(
                        matchingMatchedIds = newMatched,
                        matchingSelectedLeft = null,
                        matchingSelectedRight = null,
                        matchingWrongPair = null,
                        feedbackMessage = null
                    )
                }
            }
        } else {
            recordWrongAttempt(leftId)
            _uiState.update {
                it.copy(
                    matchingSelectedLeft = null,
                    matchingSelectedRight = null,
                    matchingWrongPair = leftId to rightId,
                    comboCount = 0,
                    feedbackMessage = "غير متطابق، حاول مجدداً"
                )
            }
        }
    }

    fun speakCurrentWord() {
        val word = _uiState.value.englishWord
        if (word.isNotEmpty()) {
            speak(word)
        }
    }

    private fun speak(word: String) {
        if (isTtsReady) {
            try {
                tts?.speak(word, TextToSpeech.QUEUE_FLUSH, null, null)
            } catch (_: Exception) {}
        } else {
            pendingAutoSpeakWord = word
        }
    }

    fun onOptionSelected(option: String, onAutoClose: () -> Unit) {
        val state = _uiState.value
        if (state.isAnswered) return

        val correct = option == state.correctOption
        val targetWord = state.rawEnglishWord.ifEmpty { state.englishWord }
        if (correct) {
            val reward = handleCorrectAnswer(state.listName, targetWord, onAutoClose)
            _uiState.update {
                it.copy(
                    selectedOption = option,
                    isAnswered = true,
                    isCorrect = true,
                    coinsEarned = reward.first,
                    coins = currencyManager.getCoins(),
                    comboCount = sessionCombo,
                    weeklyWordsCount = reward.second,
                    feedbackMessage = reward.third
                )
            }
        } else {
            recordWrongAttempt(targetWord)
            _uiState.update {
                it.copy(
                    selectedOption = option,
                    isAnswered = true,
                    isCorrect = false,
                    comboCount = 0,
                    feedbackMessage = "الإجابة الصحيحة: ${state.correctOption}"
                )
            }
        }
    }

    fun onLetterClick(letterInfo: LetterInfo, onAutoClose: () -> Unit) {
        val state = _uiState.value
        if (letterInfo.isUsed || state.isAnswered) return

        val emptyIndex = state.userAnswer.indexOfFirst { it.isEmpty() }
        if (emptyIndex == -1) return

        val newAnswer = state.userAnswer.toMutableList()
        newAnswer[emptyIndex] = letterInfo.char

        val newShuffled = state.shuffledLetters.map {
            if (it.id == letterInfo.id) it.copy(isUsed = true) else it
        }

        _uiState.update { it.copy(userAnswer = newAnswer, shuffledLetters = newShuffled, feedbackMessage = null) }

        if (newAnswer.none { it.isEmpty() }) {
            checkSpellingAnswer(newAnswer, onAutoClose)
        }
    }

    fun onAnswerLetterClick(index: Int) {
        val state = _uiState.value
        if (state.isAnswered || index !in state.userAnswer.indices || index in state.revealedIndices) return

        val charToRemove = state.userAnswer[index]
        if (charToRemove.isEmpty()) return

        val newAnswer = state.userAnswer.toMutableList()
        newAnswer[index] = ""

        var restored = false
        val newShuffled = state.shuffledLetters.map {
            if (!restored && it.char == charToRemove && it.isUsed) {
                restored = true
                it.copy(isUsed = false)
            } else it
        }

        _uiState.update { it.copy(userAnswer = newAnswer, shuffledLetters = newShuffled, feedbackMessage = null) }
    }

    fun resetWordInput() {
        val state = _uiState.value
        if (state.isAnswered) return
        state.userAnswer.forEachIndexed { idx, ch ->
            if (ch.isNotEmpty() && idx !in state.revealedIndices) {
                onAnswerLetterClick(idx)
            }
        }
    }

    fun useHint(onAutoClose: () -> Unit) {
        val state = _uiState.value
        if (state.isAnswered) return
        if (state.coins < 5) {
            _uiState.update { it.copy(feedbackMessage = "لا توجد عملات كافية (5 عملات)") }
            return
        }

        val correct = state.englishWord
        val unrevealed = (0 until correct.length).filter { index ->
            index !in state.revealedIndices &&
                (state.userAnswer.getOrNull(index).isNullOrEmpty() || state.userAnswer[index] != correct[index].toString())
        }
        if (unrevealed.isEmpty()) return

        val indexToReveal = unrevealed.random()
        val charToReveal = correct[indexToReveal].toString()

        val newAnswer = state.userAnswer.toMutableList()
        val oldChar = newAnswer[indexToReveal]
        var newShuffled = state.shuffledLetters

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

        newAnswer[indexToReveal] = charToReveal
        if (currencyManager.spendCoins(5)) {
            soundManager.playCoinReward()
        }

        _uiState.update {
            it.copy(
                userAnswer = newAnswer,
                revealedIndices = it.revealedIndices + indexToReveal,
                shuffledLetters = newShuffled,
                coins = currencyManager.getCoins(),
                feedbackMessage = null
            )
        }

        if (newAnswer.none { it.isEmpty() }) {
            checkSpellingAnswer(newAnswer, onAutoClose)
        }
    }

    private fun checkSpellingAnswer(answerList: List<String>, onAutoClose: () -> Unit) {
        val state = _uiState.value
        val typed = answerList.joinToString("")
        val targetWord = state.rawEnglishWord.ifEmpty { state.englishWord }
        if (typed == state.englishWord) {
            val reward = handleCorrectAnswer(state.listName, targetWord, onAutoClose)
            _uiState.update {
                it.copy(
                    isAnswered = true,
                    isCorrect = true,
                    coinsEarned = reward.first,
                    coins = currencyManager.getCoins(),
                    comboCount = sessionCombo,
                    weeklyWordsCount = reward.second,
                    feedbackMessage = reward.third
                )
            }
        } else {
            recordWrongAttempt(targetWord)
            _uiState.update {
                it.copy(
                    isCorrect = false,
                    comboCount = 0,
                    feedbackMessage = "حاول مرة أخرى!"
                )
            }
        }
    }

    private fun recordWrongAttempt(word: String) {
        soundManager.playWrong()
        sessionCombo = 0
        LockScreenManager.recordWordAttempt(context, word, isCorrect = false)
    }

    private fun handleCorrectAnswer(
        listName: String,
        word: String,
        onAutoClose: () -> Unit
    ): Triple<Int, Int, String> {
        soundManager.playCorrect()
        sessionCombo++
        val hasComboBonus = sessionCombo >= 3 && sessionCombo % 3 == 0
        val coinsEarned = if (hasComboBonus) 15 else 5
        currencyManager.addCoins(coinsEarned)
        soundManager.playCoinReward()
        updateListLastAccess(context, listName)
        StreakManager.recordLearningActivity(context)
        LockScreenManager.recordWordAttempt(context, word, isCorrect = true)
        val stats = LockScreenManager.recordCorrectLearned(context, sessionCombo)

        if (pronounceOnCorrect && word.isNotEmpty()) {
            speak(word)
        }

        autoCloseJob?.cancel()
        if (autoCloseOnCorrect) {
            autoCloseJob = viewModelScope.launch {
                delay(1800)
                onAutoClose()
            }
        }

        val message = if (hasComboBonus) {
            "سلسلة ×$sessionCombo! +$coinsEarned عملة 🔥"
        } else {
            "أحسنت! +$coinsEarned عملات"
        }
        return Triple(coinsEarned, stats.weeklyWordsCount, message)
    }

    fun cancelAutoClose() {
        autoCloseJob?.cancel()
    }

    override fun onCleared() {
        autoCloseJob?.cancel()
        tts?.stop()
        tts?.shutdown()
        soundManager.release()
        super.onCleared()
    }
}

@Composable
fun LockScreenGameRoot(
    reloadTrigger: Int,
    isDark: Boolean,
    onClose: () -> Unit,
    viewModel: LockScreenGameViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(reloadTrigger) {
        if (reloadTrigger > 0) {
            viewModel.loadRandomWordGame()
        }
    }

    LockScreenGameContent(
        uiState = uiState,
        isDark = isDark,
        onClose = onClose,
        onNextRandomWord = {
            viewModel.cancelAutoClose()
            viewModel.loadRandomWordGame()
        },
        onPlaySound = { viewModel.speakCurrentWord() },
        onOptionSelected = { option -> viewModel.onOptionSelected(option, onClose) },
        onLetterClick = { letter -> viewModel.onLetterClick(letter, onClose) },
        onAnswerLetterClick = { idx -> viewModel.onAnswerLetterClick(idx) },
        onUseHint = { viewModel.useHint(onClose) },
        onResetWord = { viewModel.resetWordInput() },
        onWordSearchCellClick = { r, c -> viewModel.onWordSearchCellClick(r, c, onClose) },
        onResetWordSearch = { viewModel.resetWordSearchSelection() },
        onMatchingLeftClick = { id -> viewModel.onMatchingLeftClick(id, onClose) },
        onMatchingRightClick = { id -> viewModel.onMatchingRightClick(id, onClose) },
        onToggleHardWord = { viewModel.toggleHardWord() }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockScreenGameContent(
    uiState: LockScreenGameState,
    isDark: Boolean,
    onClose: () -> Unit,
    onNextRandomWord: () -> Unit,
    onPlaySound: () -> Unit,
    onOptionSelected: (String) -> Unit,
    onLetterClick: (LetterInfo) -> Unit,
    onAnswerLetterClick: (Int) -> Unit,
    onUseHint: () -> Unit,
    onResetWord: () -> Unit,
    onWordSearchCellClick: (Int, Int) -> Unit,
    onResetWordSearch: () -> Unit,
    onMatchingLeftClick: (String) -> Unit,
    onMatchingRightClick: (String) -> Unit,
    onToggleHardWord: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val bgBrush = Brush.verticalGradient(
        colors = if (isDark) {
            listOf(Color(0xFF0D0F14), Color(0xFF171C28), Color(0xFF0D0F14))
        } else {
            listOf(primary.copy(alpha = 0.14f), MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
        }
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush)
                .systemBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onClose,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "إغلاق",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = primary.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "شاشة القفل • ${uiState.mode.arabicTitle}",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = primary,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    CoinsBox(coins = uiState.coins.toString())
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Stats & Combo Mini Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f))
                    ) {
                        Text(
                            text = "هذا الأسبوع: ${uiState.weeklyWordsCount} كلمة",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (uiState.comboCount >= 1) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFFF9800).copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, Color(0xFFFF9800).copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "🔥 سلسلة ×${uiState.comboCount}",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFE65100),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (uiState.isLoading) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = primary)
                    }
                } else if (!uiState.hasWord) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "لا توجد كلمات متاحة حالياً",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = onClose, shape = RoundedCornerShape(14.dp)) {
                                Text("إغلاق")
                            }
                        }
                    }
                } else {
                    var totalDragX by remember(uiState.rawEnglishWord, uiState.mode) { mutableFloatStateOf(0f) }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .pointerInput(uiState.rawEnglishWord, uiState.mode) {
                                detectHorizontalDragGestures(
                                    onDragStart = { totalDragX = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        totalDragX += dragAmount
                                    },
                                    onDragEnd = {
                                        if (kotlin.math.abs(totalDragX) > 120f) {
                                            onNextRandomWord()
                                        }
                                        totalDragX = 0f
                                    }
                                )
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.listName.isNotEmpty()) "من قائمة: ${uiState.listName}" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "← اسحب للتبديل →",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        // Question Card
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(28.dp),
                            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                when (uiState.mode) {
                                    LockGameMode.CHOICE -> {
                                        Text(
                                            text = "اختر المعنى الصحيح لهذه الكلمة",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(18.dp))
                                        Text(
                                            text = uiState.englishWord,
                                            style = MaterialTheme.typography.displaySmall.copy(
                                                fontWeight = FontWeight.Black,
                                                color = primary
                                            ),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(18.dp))
                                        SoundMiniButton(onClick = onPlaySound)
                                    }

                                    LockGameMode.AUDIO_CHOICE -> {
                                        Text(
                                            text = "استمع للكلمة واختر معناها",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(24.dp))
                                        SpellingBigSoundButton(onClick = onPlaySound)
                                        Spacer(modifier = Modifier.height(12.dp))
                                        if (uiState.isAnswered) {
                                            Text(
                                                text = uiState.englishWord,
                                                style = MaterialTheme.typography.titleLarge.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = primary
                                                )
                                            )
                                        }
                                    }

                                    LockGameMode.DEFINITION -> {
                                        Text(
                                            text = "خمّن الكلمة من التعريف",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(14.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = uiState.definition,
                                                style = MaterialTheme.typography.bodyLarge.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    lineHeight = 24.sp
                                                ),
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(18.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            LockScreenWordSlots(
                                                wordLength = uiState.wordLength,
                                                userAnswer = uiState.userAnswer,
                                                revealedIndices = uiState.revealedIndices,
                                                onSlotClick = onAnswerLetterClick
                                            )
                                        }
                                    }

                                    LockGameMode.SPELLING -> {
                                        Text(
                                            text = "استمع للكلمة واكتب حروفها",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(18.dp))
                                        SpellingBigSoundButton(onClick = onPlaySound)
                                        Spacer(modifier = Modifier.height(18.dp))
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            LockScreenWordSlots(
                                                wordLength = uiState.wordLength,
                                                userAnswer = uiState.userAnswer,
                                                revealedIndices = uiState.revealedIndices,
                                                onSlotClick = onAnswerLetterClick
                                            )
                                        }
                                    }

                                    LockGameMode.WORD_SEARCH -> {
                                        Text(
                                            text = "ابحث عن حروف الكلمة داخل الشبكة",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        if (uiState.arabicMeaning.isNotEmpty()) {
                                            Text(
                                                text = uiState.arabicMeaning,
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontWeight = FontWeight.Black,
                                                    color = primary
                                                ),
                                                textAlign = TextAlign.Center
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                        }
                                        Text(
                                            text = "${uiState.wordLength} حروف",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    LockGameMode.MATCHING -> {
                                        Text(
                                            text = "طابق كل كلمة إنجليزية بمعناها العربي",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "${uiState.matchingMatchedIds.size} / ${uiState.matchingLeftWords.size}",
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                color = primary
                                            )
                                        )
                                    }
                                }
                            }
                                // Star / Hard-Word Toggle
                                if (uiState.mode != LockGameMode.MATCHING) {
                                    IconButton(
                                        onClick = onToggleHardWord,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                    ) {
                                        if (uiState.isHardWord) {
                                            Icon(
                                                imageVector = Icons.Filled.Star,
                                                contentDescription = "حفظ في كلمات صعبة",
                                                tint = BrandYellow
                                            )
                                        } else {
                                            Icon(
                                                painter = painterResource(id = R.drawable.ic_star_outline),
                                                contentDescription = "حفظ في كلمات صعبة",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Interaction Area
                        when (uiState.mode) {
                            LockGameMode.CHOICE, LockGameMode.AUDIO_CHOICE -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    uiState.options.forEachIndexed { index, option ->
                                        val letter = ('A' + index).toString()
                                        NewOptionButton(
                                            letter = letter,
                                            text = option,
                                            isSelected = uiState.selectedOption == option,
                                            isCorrect = uiState.correctOption == option,
                                            showResult = uiState.isAnswered,
                                            onClick = { onOptionSelected(option) }
                                        )
                                    }
                                }
                            }

                            LockGameMode.DEFINITION, LockGameMode.SPELLING -> {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        maxItemsInEachRow = 6
                                    ) {
                                        uiState.shuffledLetters.forEach { letterInfo ->
                                            val used = letterInfo.isUsed
                                            Surface(
                                                modifier = Modifier
                                                    .padding(4.dp)
                                                    .size(48.dp)
                                                    .clickable(enabled = !used && !uiState.isAnswered) {
                                                        onLetterClick(letterInfo)
                                                    },
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (used) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                                else MaterialTheme.colorScheme.surface,
                                                shadowElevation = if (used) 0.dp else 2.dp,
                                                border = BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline.copy(alpha = if (used) 0.05f else 0.18f)
                                                )
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = letterInfo.char,
                                                        style = MaterialTheme.typography.titleMedium.copy(
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (used) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
                                                            else primary
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!uiState.isAnswered) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        BottomActionButtonSmall(
                                            text = "إعادة",
                                            icon = { RestartIconSmall(color = primary) },
                                            onClick = onResetWord,
                                            modifier = Modifier.weight(1f)
                                        )
                                        BottomActionButtonSmall(
                                            text = "تلميح (5)",
                                            icon = { HintIconSmall(color = primary) },
                                            onClick = onUseHint,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            LockGameMode.WORD_SEARCH -> {
                                val cellSize = when {
                                    uiState.wordSearchGridSize <= 6 -> 44.dp
                                    uiState.wordSearchGridSize == 7 -> 38.dp
                                    uiState.wordSearchGridSize == 8 -> 34.dp
                                    else -> 30.dp
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        uiState.wordSearchGrid.forEachIndexed { r, rowChars ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                rowChars.forEachIndexed { c, ch ->
                                                    val pos = r to c
                                                    val isSelected = pos in uiState.wordSearchSelectedCells
                                                    val isSolvedTarget = uiState.isAnswered && pos in uiState.wordSearchTargetCells
                                                    Surface(
                                                        modifier = Modifier
                                                            .size(cellSize)
                                                            .clickable(enabled = !uiState.isAnswered) {
                                                                onWordSearchCellClick(r, c)
                                                            },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = when {
                                                            isSolvedTarget -> Color(0xFF4CAF50)
                                                            isSelected -> primary
                                                            else -> MaterialTheme.colorScheme.surface
                                                        },
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (isSelected || isSolvedTarget) Color.Transparent
                                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                                        )
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = ch.toString(),
                                                                style = MaterialTheme.typography.titleSmall.copy(
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isSelected || isSolvedTarget) Color.White
                                                                    else MaterialTheme.colorScheme.onSurface
                                                                )
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (!uiState.isAnswered) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    BottomActionButtonSmall(
                                        text = "إعادة التحديد",
                                        icon = { RestartIconSmall(color = primary) },
                                        onClick = onResetWordSearch,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            LockGameMode.MATCHING -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // English column
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        uiState.matchingLeftWords.forEach { (id, label) ->
                                            val matched = id in uiState.matchingMatchedIds
                                            val selected = uiState.matchingSelectedLeft == id
                                            val isWrong = uiState.matchingWrongPair?.first == id
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .clickable(enabled = !matched && !uiState.isAnswered) {
                                                        onMatchingLeftClick(id)
                                                    },
                                                shape = RoundedCornerShape(14.dp),
                                                color = when {
                                                    matched -> Color(0xFF4CAF50).copy(alpha = 0.16f)
                                                    isWrong -> Color(0xFFF44336).copy(alpha = 0.16f)
                                                    selected -> primary.copy(alpha = 0.18f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                },
                                                border = BorderStroke(
                                                    1.5.dp,
                                                    when {
                                                        matched -> Color(0xFF4CAF50)
                                                        isWrong -> Color(0xFFF44336)
                                                        selected -> primary
                                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                                    }
                                                )
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Arabic column
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        uiState.matchingRightMeanings.forEach { (id, label) ->
                                            val matched = id in uiState.matchingMatchedIds
                                            val selected = uiState.matchingSelectedRight == id
                                            val isWrong = uiState.matchingWrongPair?.second == id
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 52.dp)
                                                    .clickable(enabled = !matched && !uiState.isAnswered) {
                                                        onMatchingRightClick(id)
                                                    },
                                                shape = RoundedCornerShape(14.dp),
                                                color = when {
                                                    matched -> Color(0xFF4CAF50).copy(alpha = 0.16f)
                                                    isWrong -> Color(0xFFF44336).copy(alpha = 0.16f)
                                                    selected -> primary.copy(alpha = 0.18f)
                                                    else -> MaterialTheme.colorScheme.surface
                                                },
                                                border = BorderStroke(
                                                    1.5.dp,
                                                    when {
                                                        matched -> Color(0xFF4CAF50)
                                                        isWrong -> Color(0xFFF44336)
                                                        selected -> primary
                                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                                    }
                                                )
                                            ) {
                                                Box(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                        textAlign = TextAlign.Center,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        AnimatedVisibility(
                            visible = uiState.feedbackMessage != null,
                            enter = fadeIn(),
                            exit = fadeOut()
                        ) {
                            val isNeutralInfo = uiState.isCorrect == null && !uiState.isAnswered
                            val isWin = uiState.isCorrect == true
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = when {
                                    isNeutralInfo -> primary.copy(alpha = 0.12f)
                                    isWin -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                                    else -> Color(0xFFF44336).copy(alpha = 0.15f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    when {
                                        isNeutralInfo -> primary
                                        isWin -> Color(0xFF4CAF50)
                                        else -> Color(0xFFF44336)
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.feedbackMessage.orEmpty(),
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    color = when {
                                        isNeutralInfo -> primary
                                        isWin -> Color(0xFF2E7D32)
                                        else -> Color(0xFFC62828)
                                    },
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Context Example / Definition Box shown after answering
                        val contextText = uiState.exampleSentence.ifEmpty {
                            if (uiState.mode != LockGameMode.DEFINITION) uiState.definition else ""
                        }
                        if (uiState.isAnswered && contextText.isNotEmpty() && uiState.mode != LockGameMode.MATCHING) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = if (uiState.exampleSentence.isNotEmpty()) "مثال في جملة:" else "توضيح:",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = contextText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Bottom Controls
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onClose,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Text(
                                text = if (uiState.isAnswered) "إغلاق" else "تخطي وإغلاق",
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onNextRandomWord,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = primary)
                        ) {
                            Text(
                                text = if (uiState.isAnswered) "كلمة إضافية (+5)" else "كلمة أخرى",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SoundMiniButton(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(56.dp),
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(id = R.drawable.ic_speaker),
                contentDescription = "نطق الكلمة",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LockScreenWordSlots(
    wordLength: Int,
    userAnswer: List<String>,
    revealedIndices: Set<Int>,
    onSlotClick: (Int) -> Unit
) {
    val slotSize = when {
        wordLength <= 6 -> 46.dp
        wordLength <= 10 -> 38.dp
        else -> 32.dp
    }
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(wordLength) { index ->
            val ch = userAnswer.getOrNull(index) ?: ""
            Box(
                modifier = Modifier
                    .padding(2.dp)
                    .size(slotSize)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = 1.5.dp,
                        color = if (index in revealedIndices) BrandYellow else MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(10.dp)
                    )
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable { onSlotClick(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = if (index in revealedIndices) BrandYellow else MaterialTheme.colorScheme.primary
                    )
                )
            }
        }
    }
}
