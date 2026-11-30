package com.example.gameformywords.ui.screens

import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.*
import com.example.gameformywords.ui.utils.CurrencyManager
import com.example.gameformywords.ui.utils.LevelStorageHelper
import com.example.gameformywords.ui.utils.SoundEffectsManager
import com.example.gameformywords.ui.utils.StarRatingCalculator
import com.example.gameformywords.data.repository.GameSettingsRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale
import kotlin.math.*

@Composable
fun GameScreen2(
    listName: String,
    levelIndex: Int,
    modifier: Modifier = Modifier,
    onGameComplete: (Int) -> Unit = {},
    onBack: () -> Unit = {},
) {

    val context = LocalContext.current
    val isInspectionMode = LocalInspectionMode.current
    val currencyManager = remember { CurrencyManager(context) }
    var currentCoins by remember { mutableIntStateOf(currencyManager.getCoins()) }
    val soundManager = remember { SoundEffectsManager(context) }
    val repository = remember { GameSettingsRepository(context) }
    var pronounceOnCorrect by remember { mutableStateOf(true) }
    var selectedDifficulty by remember { mutableStateOf("BEGINNER") }

    LaunchedEffect(Unit) {
        repository.learningPreferencesFlow.collect { prefs ->
            pronounceOnCorrect = prefs.pronounceOnCorrect
            selectedDifficulty = prefs.selectedDifficulty
            soundManager.setSettings(prefs.soundEnabled, prefs.volume)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            soundManager.release()
        }
    }

    val listsFile = remember { File(context.filesDir, "user_lists.json") }

    var gameData by remember { mutableStateOf<GameSession?>(null) }
    val foundWords = remember { mutableStateListOf<String>() }
    var selectedWord by remember { mutableStateOf<Selection?>(null) }
    var showSuccessPopup by remember { mutableStateOf(value = false) }
    var score by remember { mutableIntStateOf(0) }
    var errors by remember { mutableIntStateOf(0) }
    var starsEarned by remember { mutableIntStateOf(0) }
    var isLevelCompleted by remember { mutableStateOf(false) }
    val hintedCells = remember { mutableStateListOf<Pair<Int, Int>>() }
    var timeTakenSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(isLevelCompleted) {
        while (!isLevelCompleted) {
            kotlinx.coroutines.delay(1000)
            timeTakenSeconds++
        }
    }

    var translationMode by remember { mutableIntStateOf(1) } // 0: English, 1: Arabic
    var wordPairsForLevel by remember { mutableStateOf<List<WordPair>>(emptyList()) }

    // TTS Setup
    var tts by remember { mutableStateOf<Any?>(null) }
    if (!isInspectionMode) {
        DisposableEffect(context) {
            val ttsInstance = TextToSpeech(context) { _ -> }
            tts = ttsInstance
            onDispose {
                ttsInstance.stop()
                ttsInstance.shutdown()
            }
        }
    }

    fun playWordPronunciation(word: String) {
        if (isInspectionMode) return
        (tts as? TextToSpeech)?.let { speech ->
            val result = speech.setLanguage(Locale.US)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                speech.setSpeechRate(0.8f)
                speech.speak(word, TextToSpeech.QUEUE_FLUSH, null, null)
            }
        }
    }

    // Load Level Data
    LaunchedEffect(listName, levelIndex, selectedDifficulty) {
        try {
            val planJson = LevelStorageHelper.getOrCreateLevelPlan(context, listName, "word_search", selectedDifficulty)
            if (levelIndex > 0 && levelIndex <= planJson.length()) {
                val levelWordsJson = planJson.getJSONArray(levelIndex - 1)
                val allLists = loadUserLists(listsFile)
                val selectedList = allLists.find { it.name.trim() == listName.trim() }
                val enKey = selectedList?.englishKey ?: "en"
                val arKey = selectedList?.arabicKey ?: "ar"
                val defKey = selectedList?.definitionKey ?: "definition"

                val words = mutableListOf<WordPair>()
                for (i in 0 until levelWordsJson.length()) {
                    val obj = levelWordsJson.getJSONObject(i)
                    words.add(
                        WordPair(
                            english = obj.optString(enKey),
                            arabic = obj.optString(arKey),
                            definition = obj.optString(defKey)
                        )
                    )
                }

                wordPairsForLevel = words
                val wordsToPlace = wordPairsForLevel.map { it.english.uppercase().replace(" ", "") }
                gameData = generateGrid(wordsToPlace, selectedDifficulty)
                foundWords.clear()
                score = 0
                errors = 0
                timeTakenSeconds = 0
                isLevelCompleted = false
                hintedCells.clear()
            }
        } catch (_: Exception) {}
    }

    // Completion check
    LaunchedEffect(foundWords.size) {
        val currentData = gameData
        if (!isLevelCompleted && currentData != null && foundWords.size == currentData.placedWords.size && currentData.placedWords.isNotEmpty()) {
            isLevelCompleted = true
            val stars = StarRatingCalculator.calculateStars(
                gameType = StarRatingCalculator.GameType.WORD_SEARCH,
                numberOfWords = wordPairsForLevel.size,
                errors = errors,
                timeTakenSeconds = timeTakenSeconds,
                difficulty = selectedDifficulty
            )
            starsEarned = stars
            currencyManager.rewardLevelCompletion(listName, levelIndex, stars, selectedDifficulty, gameType = "word_search")
            currentCoins = currencyManager.getCoins()

            if (stars == 3) {
                soundManager.playThreeStars()
            } else {
                soundManager.playLevelComplete()
            }
            LevelStorageHelper.saveProgress(context, listName, "word_search", levelIndex, stars)

            kotlinx.coroutines.delay(1000)
            onGameComplete(stars)
        }
    }


    var lastTapTime by remember { mutableLongStateOf(0L) }
    var tapCount by remember { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        GameHeader(
            listName = "${stringResource(R.string.title_levels)} $levelIndex",
            coins = currentCoins,
            onBack = onBack,
            onCoinsClick = {
                val currentTime = System.currentTimeMillis()
                if (currentTime - lastTapTime < 500) {
                    tapCount++
                } else {
                    tapCount = 1
                }
                lastTapTime = currentTime
                
                if (tapCount >= 10) {
                    currencyManager.addCoins(1000)
                    currentCoins = currencyManager.getCoins()
                    tapCount = 0
                }
            }
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        RemainingWordsSection(
            placedWords = gameData?.placedWords?.map { it.word } ?: emptyList(),
            foundWords = foundWords,
            wordPairs = wordPairsForLevel,
            translationMode = translationMode,
            onToggleTranslation = { 
                translationMode = (translationMode + 1) % 2 
            },
            onWordClick = { playWordPronunciation(it) }
        )
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Box(modifier = Modifier.weight(1f)) {
            val currentData = gameData
            if (currentData != null) {
                WordSearchGrid(
                    grid = currentData.grid,
                    placedWords = currentData.placedWords,
                    foundWords = foundWords,
                    selection = selectedWord,
                    hintedCells = hintedCells,
                    onSelectionChange = { selectedWord = it },
                    onSelectionEnd = { sel ->
                        val word = checkSelection(sel, currentData)
                        if (word != null) {
                            if (word !in foundWords) {
                                val originalWord = wordPairsForLevel.find { it.english.uppercase().replace(" ", "") == word }?.english ?: word
                                if (pronounceOnCorrect) {
                                    playWordPronunciation(originalWord)
                                }
                                soundManager.playCorrect()
                                foundWords.add(word)
                                currencyManager.addCoins(1)
                                soundManager.playCoinReward() // Play coin sound when gaining coins
                                currentCoins = currencyManager.getCoins()
                                score += 50
                                showSuccessPopup = true
                                updateListLastAccess(context, listName)
                            }
                        } else {
                            soundManager.playWrong()
                            errors++
                        }
                        selectedWord = null
                    }
                )

            }
            
            if (showSuccessPopup) {
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1500)
                    showSuccessPopup = false
                }
                FoundWordPopup(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 20.dp)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        FooterActions(
            coins = currentCoins,
            onHint = {
                if (currentCoins >= 10) {
                    gameData?.placedWords?.find { it.word !in foundWords }?.let { hintWord ->
                        val firstCharCell = hintWord.start
                        if (firstCharCell !in hintedCells) {
                            hintedCells.add(firstCharCell)
                            if (currencyManager.spendCoins(10)) {
                                soundManager.playCoinReward() // Play coin sound when spending
                            }
                            currentCoins = currencyManager.getCoins()
                            score += 10
                        }
                    }
                }
            }, onRestart = {
                foundWords.clear()
                score = 0
                errors = 0
                timeTakenSeconds = 0
                hintedCells.clear()
            }
        )
    }
}

@Composable
fun GameHeader(listName: String, coins: Int, modifier: Modifier = Modifier, onBack: () -> Unit = {}, onCoinsClick: () -> Unit = {}) {
    Row(
        modifier = modifier.fillMaxWidth().height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = onBack,
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
                shadowElevation = 1.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BackIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }
            
            Text(
                text = listName,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f)
                )
            )
        }

        CoinsBox(
            coins = String.format("%,d", coins),
            modifier = Modifier.clickable { onCoinsClick() }
        )
    }
}


@Composable
fun CoinsBox(coins: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.height(38.dp),
        shape = RoundedCornerShape(19.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GameCoinIcon(modifier = Modifier.size(24.dp))
            Text(
                text = coins,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 14.sp
                )
            )
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun RemainingWordsSection(
    placedWords: List<String>,
    foundWords: List<String>,
    wordPairs: List<WordPair>,
    translationMode: Int,
    onToggleTranslation: () -> Unit,
    modifier: Modifier = Modifier,
    onWordClick: (String) -> Unit = {},
) {
    val clipboardManager = LocalClipboardManager.current
    val context = LocalContext.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.remaining_words),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            if (translationMode > 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent,
                            CircleShape
                        )
                        .clickable { onToggleTranslation() },
                    contentAlignment = Alignment.Center
                ) {
                    val color = if (translationMode > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    LanguageIcon(color = color)
                }
                
                if (translationMode > 0) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = when(translationMode) {
                            1 -> "عربي"
                            else -> ""
                        },
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary)
                    )
                }
            }
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "${foundWords.size} / ${placedWords.size}",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onPrimary)
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 120.dp)
        ) {
            FlowRow(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                placedWords.forEach { word ->
                    val isFound = word in foundWords
                    val wordPair = wordPairs.find { it.english.uppercase().replace(" ", "") == word }
                    val displayText = when(translationMode) {
                        1 -> wordPair?.arabic ?: word
                        else -> wordPair?.english ?: word.lowercase().replaceFirstChar { it.uppercase() }
                    }
                    
                    WordChip(
                        text = displayText,
                        isFound = isFound,
                        color = if (isFound) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
                        iconColor = if (isFound) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { onWordClick(wordPair?.english ?: word) },
                        onLongClick = {
                            clipboardManager.setText(AnnotatedString(displayText))
                            Toast.makeText(context, context.getString(R.string.copied_to_clipboard), Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WordChip(
    text: String,
    isFound: Boolean,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.surface,
    iconColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick
        ),
        shape = RoundedCornerShape(12.dp),
        color = color,
        border = if (!isFound) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(1.dp, if (isFound) iconColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), CircleShape)
                    .background(if (isFound) iconColor else Color.Transparent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isFound) {
                    Canvas(modifier = Modifier.size(8.dp)) {
                        val path = Path().apply {
                            moveTo(1.dp.toPx(), 4.dp.toPx())
                            lineTo(3.dp.toPx(), 6.dp.toPx())
                            lineTo(7.dp.toPx(), 2.dp.toPx())
                        }
                        drawPath(path, color = Color.White, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
                    }
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            )
        }
    }
}

@Composable
fun WordSearchGrid(
    grid: List<List<Char>>,
    placedWords: List<PlacedWord>,
    foundWords: List<String>,
    selection: Selection?,
    modifier: Modifier = Modifier,
    hintedCells: List<Pair<Int, Int>> = emptyList(),
    onSelectionChange: (Selection?) -> Unit,
    onSelectionEnd: (Selection) -> Unit,
) {
    val currentSelection by rememberUpdatedState(selection)
    val currentOnSelectionChange by rememberUpdatedState(onSelectionChange)
    val currentOnSelectionEnd by rememberUpdatedState(onSelectionEnd)
    
    val rowsCount = grid.size
    val colsCount = if (rowsCount > 0) grid[0].size else 1

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Card(
            modifier = modifier
                .fillMaxWidth()
                .fillMaxHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxSize()
                    .pointerInput(grid) {
                        var startCell: Pair<Int, Int>? = null
                        detectDragGestures(
                            onDragStart = { offset ->
                                val cell = getCellFromOffset(offset, size.width, size.height, colsCount, rowsCount)
                                startCell = cell
                                val nextColorIndex = (foundWords.size / 2) % highlightColors.size
                                currentOnSelectionChange(Selection(cell, cell, highlightColors[nextColorIndex]))
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val cell = getCellFromOffset(change.position, size.width, size.height, colsCount, rowsCount)
                                startCell?.let { start ->
                                    val rowDiff = cell.first - start.first
                                    val colDiff = cell.second - start.second
                                    val isHorizontal = rowDiff == 0
                                    val isVertical = colDiff == 0
                                    val isDiagonal = abs(rowDiff) == abs(colDiff)
                                    if (isHorizontal || isVertical || isDiagonal) {
                                        val nextColorIndex = (foundWords.size / 2) % highlightColors.size
                                        currentOnSelectionChange(Selection(start, cell, highlightColors[nextColorIndex]))
                                    }
                                }
                            },
                            onDragEnd = {
                                startCell = null
                                currentSelection?.let { currentOnSelectionEnd(it) }
                            },
                            onDragCancel = {
                                startCell = null
                                currentOnSelectionChange(null)
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cellWidth = size.width / colsCount
                    val cellHeight = size.height / rowsCount
                    placedWords.filter { it.word in foundWords }.forEach { word ->
                        drawHighlight(word.start, word.end, word.color.copy(alpha = 0.2f), cellWidth, cellHeight)
                    }
                    hintedCells.forEach { cell ->
                        val centerX = (cell.second + 0.5f) * cellWidth
                        val centerY = (cell.first + 0.5f) * cellHeight
                        drawCircle(
                            color = Color(0xFFFFD700).copy(alpha = 0.4f),
                            radius = min(cellWidth, cellHeight) * 0.4f,
                            center = Offset(centerX, centerY)
                        )
                    }
                    selection?.let {
                        drawHighlight(it.start, it.end, it.color.copy(alpha = 0.3f), cellWidth, cellHeight)
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    grid.forEach { row ->
                        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            row.forEach { char ->
                                Box(modifier = Modifier.fillMaxHeight().weight(1f), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = char.toString(),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHighlight(
    start: Pair<Int, Int>,
    end: Pair<Int, Int>,
    color: Color,
    cellWidth: Float,
    cellHeight: Float
) {
    val startX = (start.second + 0.5f) * cellWidth
    val startY = (start.first + 0.5f) * cellHeight
    val endX = (end.second + 0.5f) * cellWidth
    val endY = (end.first + 0.5f) * cellHeight
    drawLine(
        color = color,
        start = Offset(startX, startY),
        end = Offset(endX, endY),
        strokeWidth = cellHeight * 0.8f,
        cap = StrokeCap.Round
    )
}

private fun getCellFromOffset(offset: Offset, width: Int, height: Int, cols: Int, rows: Int): Pair<Int, Int> {
    val cellW = width.toFloat() / cols
    val cellH = height.toFloat() / rows
    val col = (offset.x / cellW).toInt().coerceIn(0, cols - 1)
    val row = (offset.y / cellH).toInt().coerceIn(0, rows - 1)
    return row to col
}

@Composable
fun FoundWordPopup(modifier: Modifier = Modifier) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 4.dp,
        border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.1f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val colors = listOf(BrandYellow, primaryColor, secondaryColor, Color(0xFFFF4081))
                if (size.width > 0 && size.height > 0) {
                    repeat(12) { i ->
                        val x = (i * 30f + 20f) % size.width
                        val y = (i * 15f + 10f) % size.height
                        val color = colors[i % colors.size]
                        val shapeSize = 4.dp.toPx()
                        when (i % 3) {
                            0 -> drawRect(color = color, topLeft = Offset(x, y), size = Size(shapeSize, shapeSize))
                            1 -> drawCircle(color = color, radius = shapeSize / 2, center = Offset(x, y))
                            2 -> {
                                val path = Path().apply {
                                    moveTo(x, y)
                                    lineTo(x + shapeSize, y)
                                    lineTo(x + shapeSize / 2, y - shapeSize)
                                    close()
                                }
                                drawPath(path, color = color)
                            }
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "${stringResource(R.string.excellent_label)} \uD83C\uDF89",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Text(
                    text = stringResource(R.string.word_found_msg),
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }
}

@Composable
fun FooterActions(
    coins: Int,
    onHint: () -> Unit,
    modifier: Modifier = Modifier,
    onRestart: () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GameActionButton(
            text = stringResource(R.string.hint_label),
            count = "10",
            icon = { HintIcon(color = if (coins >= 10) BrandYellow else MaterialTheme.colorScheme.onSurfaceVariant) },
            containerColor = if (coins >= 10) BrandYellow.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            contentColor = if (coins >= 10) BrandYellow else MaterialTheme.colorScheme.onSurfaceVariant,
            border = if (coins >= 10) BorderStroke(1.5.dp, BrandYellow.copy(alpha = 0.3f)) else null,
            modifier = Modifier.weight(1f),
            onClick = onHint
        )
        GameActionButton(
            text = stringResource(R.string.restart_game_label),
            icon = { RestartIcon(color = MaterialTheme.colorScheme.primary) },
            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
            contentColor = MaterialTheme.colorScheme.primary,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
            modifier = Modifier.weight(1.2f),
            onClick = onRestart
        )
    }
}

@Composable
fun GameActionButton(
    text: String,
    icon: @Composable () -> Unit,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    count: String? = null,
    border: BorderStroke? = null,
    onClick: () -> Unit = {}
) {
    Surface(
        modifier = modifier.height(60.dp),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = border,
        onClick = onClick,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(contentColor.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(modifier = Modifier.size(18.dp)) {
                    icon()
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = contentColor
                    )
                )
                if (count != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GameCoinIcon(modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = count,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = BrandYellow
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HintIcon(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val path = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.15f)
            cubicTo(size.width * 0.2f, size.height * 0.15f, size.width * 0.2f, size.height * 0.6f, size.width * 0.5f, size.height * 0.8f)
            moveTo(size.width * 0.5f, size.height * 0.15f)
            cubicTo(size.width * 0.8f, size.height * 0.15f, size.width * 0.8f, size.height * 0.6f, size.width * 0.5f, size.height * 0.8f)
        }
        drawPath(path, color = color, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
        drawLine(color = color, start = Offset(size.width * 0.35f, size.height * 0.85f), end = Offset(size.width * 0.65f, size.height * 0.85f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color = color, start = Offset(size.width * 0.4f, size.height * 0.95f), end = Offset(size.width * 0.6f, size.height * 0.95f), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun RestartIcon(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 270f,
            useCenter = false,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
        )
        val arrowPath = Path().apply {
            moveTo(size.width * 0.8f, size.height * 0.3f)
            lineTo(size.width, size.height * 0.5f)
            lineTo(size.width * 0.6f, size.height * 0.5f)
        }
        drawPath(arrowPath, color = color)
    }
}

@Composable
fun RandomIcon(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(color = color, radius = 6.dp.toPx(), center = Offset(7.dp.toPx(), 7.dp.toPx()), style = Stroke(width = 1.5.dp.toPx()))
        drawLine(color = color, start = Offset(11.dp.toPx(), 11.dp.toPx()), end = Offset(16.dp.toPx(), 16.dp.toPx()), strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun LanguageIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(18.dp)) {
        val strokeWidth = 1.2.dp.toPx()
        drawCircle(color = color, style = Stroke(width = strokeWidth))
        
        drawOval(
            color = color,
            style = Stroke(width = strokeWidth),
            topLeft = Offset(size.width * 0.3f, 0f),
            size = Size(size.width * 0.4f, size.height)
        )
        
        drawLine(
            color = color,
            start = Offset(0f, size.height * 0.5f),
            end = Offset(size.width, size.height * 0.5f),
            strokeWidth = strokeWidth
        )
        
        val path = Path().apply {
            moveTo(size.width * 0.1f, size.height * 0.28f)
            quadraticTo(size.width * 0.5f, size.height * 0.35f, size.width * 0.9f, size.height * 0.28f)
            moveTo(size.width * 0.1f, size.height * 0.72f)
            quadraticTo(size.width * 0.5f, size.height * 0.65f, size.width * 0.9f, size.height * 0.72f)
        }
        drawPath(path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round))
    }
}

data class WordPair(val english: String, val arabic: String, val definition: String = "")
data class PlacedWord(val word: String, val start: Pair<Int, Int>, val end: Pair<Int, Int>, val color: Color)
data class GameSession(val grid: List<List<Char>>, val placedWords: List<PlacedWord>)
data class Selection(val start: Pair<Int, Int>, val end: Pair<Int, Int>, val color: Color = BrandPurple)

private val highlightColors = listOf(
    BrandPurple, BrandYellow, BrandPurpleLight, BrandYellowLight, Color(0xFFFF4081)
)

private fun loadUserLists(file: File): List<WordList> {
    if (!file.exists()) return emptyList()
    return try {
        val lists = mutableListOf<WordList>()
        val jsonArray = JSONArray(file.readText())
        for (i in 0 until jsonArray.length()) {
            val listObj = jsonArray.getJSONObject(i)
            val name = listObj.getString("name")
            val progress = listObj.optDouble("progress", 0.0).toFloat()
            val isFav = listObj.optBoolean("isFavorite", false)
            val enKey = listObj.optString("englishKey", "en")
            val arKey = listObj.optString("arabicKey", "ar")
            val defKey = listObj.optString("definitionKey", "definition")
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
            lists.add(WordList(name, words, progress, isFav, enKey, arKey, defKey))
        }
        lists
    } catch (_: Exception) { emptyList() }
}

private fun generateGrid(words: List<String>, difficulty: String = "BEGINNER"): GameSession {
    val maxWordLength = words.maxOfOrNull { it.length } ?: 0
    val baseSize = when (difficulty) {
        "BEGINNER" -> 8
        "INTERMEDIATE" -> 10
        "ADVANCED" -> 12
        else -> 10
    }
    val rows = maxOf(baseSize, maxWordLength)
    val cols = rows
    val grid = MutableList(rows) { MutableList(cols) { ' ' } }
    val placedWords = mutableListOf<PlacedWord>()
    val directions = listOf(0 to 1, 1 to 0, 1 to 1, -1 to 1)
    
    words.forEach { word ->
        var placed = false
        var attempts = 0
        while (!placed && attempts < 100) {
            val dir = directions.random()
            val startRow = (0 until rows).random()
            val startCol = (0 until cols).random()
            val endRow = startRow + dir.first * (word.length - 1)
            val endCol = startCol + dir.second * (word.length - 1)
            
            if (endRow in 0 until rows && endCol in 0 until cols) {
                var canPlace = true
                var intersections = 0
                for (i in word.indices) {
                    val r = startRow + dir.first * i
                    val c = startCol + dir.second * i
                    if (grid[r][c] != ' ') {
                        if (grid[r][c] == word[i]) {
                            intersections++
                        } else {
                            canPlace = false
                            break
                        }
                    }
                }
                
                // Difficulty-based intersection rules
                if (canPlace) {
                    val acceptPlacement = when (difficulty) {
                        "BEGINNER" -> intersections <= 1
                        "INTERMEDIATE" -> true // Allow any
                        "ADVANCED" -> {
                            // Try to find a spot with intersections if possible (first 50 attempts)
                            if (attempts < 50) intersections >= 1 else true
                        }
                        else -> true
                    }
                    
                    if (acceptPlacement) {
                        for (i in word.indices) grid[startRow + dir.first * i][startCol + dir.second * i] = word[i]
                        val colorIndex = placedWords.size % highlightColors.size
                        placedWords.add(PlacedWord(word, startRow to startCol, endRow to endCol, highlightColors[colorIndex]))
                        placed = true
                    }
                }
            }
            attempts++
        }
    }
    
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    val fillerPool = if (difficulty == "ADVANCED") {
        // High density of random letters that might look like words
        words.joinToString("").uppercase() + alphabet
    } else {
        alphabet
    }
    
    for (r in 0 until rows) {
        for (c in 0 until cols) {
            if (grid[r][c] == ' ') {
                grid[r][c] = fillerPool.random()
            }
        }
    }
    return GameSession(grid, placedWords)
}

private fun checkSelection(sel: Selection, session: GameSession): String? {
    val startR = sel.start.first; val startC = sel.start.second; val endR = sel.end.first; val endC = sel.end.second
    val dR = (endR - startR).sign; val dC = (endC - startC).sign
    if (dR == 0 && dC == 0) return null
    val length = max(abs(endR - startR), abs(endC - startC)) + 1
    val selectedChars = StringBuilder()
    for (i in 0 until length) {
        val r = startR + i * dR; val c = startC + i * dC
        if (r in session.grid.indices && c in session.grid[0].indices) selectedChars.append(session.grid[r][c])
    }
    val s = selectedChars.toString().uppercase()
    return session.placedWords.find { it.word == s || it.word == s.reversed() }?.word
}

@Preview(showBackground = true)
@Composable
fun GameScreenPreview() {
    GameForMyWordsTheme {
        // Use a wrapper to ensure initialization
        Box(modifier = Modifier.fillMaxSize()) {
            GameScreen2(listName = "Study Words", levelIndex = 1)
        }
    }
}
