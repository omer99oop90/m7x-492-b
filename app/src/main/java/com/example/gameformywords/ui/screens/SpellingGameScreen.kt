package com.example.gameformywords.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.example.gameformywords.R
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gameformywords.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SpellingGameScreen(
    listName: String,
    levelIndex: Int,
    sessionId: Long = 0L,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onGameComplete: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val listsFile = remember { File(context.filesDir, "user_lists.json") }
    
    val keys = remember(listName) {
        if (listsFile.exists()) {
            try {
                val jsonArray = JSONArray(listsFile.readText())
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    if (obj.getString("name") == listName) {
                        return@remember Pair(
                            obj.optString("englishKey", "en"),
                            obj.optString("arabicKey", "ar")
                        )
                    }
                }
            } catch (_: Exception) {}
        }
        Pair("en", "ar")
    }

    val viewModel: SpellingGameViewModel = viewModel(
        key = "spelling-$listName-$levelIndex-$sessionId",
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                val app = context.applicationContext as android.app.Application
                return SpellingGameViewModel(
                    app, 
                    listName, 
                    levelIndex, 
                    keys.first, 
                    keys.second
                ) as T
            }
        }
    )

    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isLevelComplete) {
        if (uiState.isLevelComplete) {
            onGameComplete(uiState.starsEarned)
        }
    }

    // Positions for flying animation
    val answerSlotsPositions = remember { mutableStateMapOf<Int, androidx.compose.ui.geometry.Offset>() }
    var flyingLetter by remember { mutableStateOf<FlyingLetterInfo?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        SpellingGameContent(
            uiState = uiState,
            levelIndex = levelIndex,
            modifier = modifier,
            onBack = onBack,
            onLetterClick = { letter, startPos ->
                val emptyIndex = uiState.userAnswer.indexOfFirst { it.isEmpty() }
                if (emptyIndex != -1 && flyingLetter == null) {
                    val targetPos = answerSlotsPositions[emptyIndex]
                    if (targetPos != null) {
                        flyingLetter = FlyingLetterInfo(letter.char, startPos, targetPos)
                    }
                    viewModel.onLetterClick(letter)
                }
            },
            onAnswerLetterClick = { viewModel.onAnswerLetterClick(it) },
            onPlaySound = { viewModel.speakCurrentWord() },
            onUseHint = { viewModel.useHint() },
            onResetWord = {
                uiState.userAnswer.forEachIndexed { index, s ->
                    if (s.isNotEmpty()) viewModel.onAnswerLetterClick(index)
                }
            },
            onSlotPositioned = { index, pos ->
                answerSlotsPositions[index] = pos
            }
        )

        // Overlay for flying letter animation
        flyingLetter?.let { info ->
            val animatableX = remember { Animatable(info.startPos.x) }
            val animatableY = remember { Animatable(info.startPos.y) }
            val animatableScale = remember { Animatable(1.2f) }
            val animatableAlpha = remember { Animatable(1f) }

            LaunchedEffect(info) {
                launch {
                    animatableX.animateTo(
                        targetValue = info.targetPos.x,
                        animationSpec = tween(500, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    animatableY.animateTo(
                        targetValue = info.targetPos.y,
                        animationSpec = tween(500, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    animatableScale.animateTo(
                        targetValue = 0.8f,
                        animationSpec = tween(500)
                    )
                }
                launch {
                    delay(400)
                    animatableAlpha.animateTo(0f, tween(100))
                    flyingLetter = null
                }
            }

            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            animatableX.value.roundToInt(),
                            animatableY.value.roundToInt()
                        )
                    }
                    .graphicsLayer(
                        scaleX = animatableScale.value,
                        scaleY = animatableScale.value,
                        alpha = animatableAlpha.value
                    )
                    .size(56.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = info.char,
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}

data class FlyingLetterInfo(
    val char: String,
    val startPos: androidx.compose.ui.geometry.Offset,
    val targetPos: androidx.compose.ui.geometry.Offset
)

@Composable
fun SpellingGameContent(
    uiState: GameState,
    levelIndex: Int,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onLetterClick: (LetterInfo, androidx.compose.ui.geometry.Offset) -> Unit = { _, _ -> },
    onAnswerLetterClick: (Int) -> Unit = {},
    onPlaySound: () -> Unit = {},
    onUseHint: () -> Unit = {},
    onResetWord: () -> Unit = {},
    onSlotPositioned: (Int, androidx.compose.ui.geometry.Offset) -> Unit = { _, _ -> }
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to primaryColor,
                        0.25f to primaryColor,
                        0.35f to backgroundColor,
                        1f to backgroundColor
                    )
                )
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 24.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.2f), CircleShape).size(40.dp)
                    ) {
                        BackIcon(color = Color.White, modifier = Modifier.size(20.dp))
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.spelling_game_title),
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.2f),
                            modifier = Modifier.height(28.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_game_edu),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.level_label, levelIndex),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }

                    // Coin Display
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primaryColor.copy(alpha = 0.6f),
                        modifier = Modifier.height(40.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GameCoinIcon(modifier = Modifier.size(20.dp))
                            Text(
                                text = uiState.coins.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Progress Section
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                ) {
                    val progress = if (uiState.totalWordsInLevel > 0) {
                        (uiState.currentWordIndex).toFloat() / uiState.totalWordsInLevel
                    } else 0f
                    
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = BrandYellow,
                        trackColor = Color.White.copy(alpha = 0.2f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Main Content Card
                ElevatedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp)
                        .weight(1f),
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        // Audio Section
                        SpellingBigSoundButton(onClick = onPlaySound)

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = stringResource(R.string.spelling_game_instruction),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Word Slots
                        WordDisplay(
                            wordLength = uiState.wordLength,
                            userAnswer = uiState.userAnswer,
                            revealedIndices = uiState.revealedIndices,
                            onLetterClick = onAnswerLetterClick,
                            onSlotPositioned = onSlotPositioned
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Letter Grid
                ScatteredLetterGrid(
                    letters = uiState.shuffledLetters,
                    onLetterClick = onLetterClick
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Buttons
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomActionButtonSmall(
                        text = "إعادة",
                        icon = { RestartIconSmall(color = MaterialTheme.colorScheme.primary) },
                        onClick = onResetWord
                    )
                    
                    BottomActionButtonSmall(
                        text = "تلميح",
                        icon = { HintIconSmall(color = MaterialTheme.colorScheme.primary) },
                        onClick = onUseHint
                    )
                }
                
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordDisplay(
    wordLength: Int,
    userAnswer: List<String>,
    revealedIndices: Set<Int>,
    onLetterClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onSlotPositioned: (Int, androidx.compose.ui.geometry.Offset) -> Unit = { _, _ -> }
) {
    // Dynamically adjust size based on word length
    val slotSize = when {
        wordLength <= 6 -> 56.dp
        wordLength <= 10 -> 48.dp
        wordLength <= 14 -> 40.dp
        else -> 36.dp
    }
    
    val fontSize = when {
        wordLength <= 10 -> 24.sp
        wordLength <= 14 -> 18.sp
        else -> 14.sp
    }

    val maxItemsPerRow = if (wordLength > 10) (wordLength + 1) / 2 else wordLength

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        maxItemsInEachRow = maxItemsPerRow
    ) {
        repeat(wordLength) { index ->
            val char = userAnswer.getOrNull(index) ?: ""
            Box(
                modifier = Modifier
                    .padding(2.dp)
                    .size(slotSize)
                    .onGloballyPositioned { onSlotPositioned(index, it.positionInWindow()) }
                    .border(
                        width = 1.5.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                    .clickable { onLetterClick(index) },
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = char.isNotEmpty(),
                    enter = fadeIn(tween(300)) + scaleIn(tween(300)),
                    exit = fadeOut(tween(200))
                ) {
                    Text(
                        text = char,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = if (index in revealedIndices) BrandYellow else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = fontSize
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScatteredLetterGrid(
    letters: List<LetterInfo>,
    onLetterClick: (LetterInfo, androidx.compose.ui.geometry.Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = 4
    ) {
        letters.forEach { letterInfo ->
            var currentPos by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
            val rotation = remember(letterInfo.id) { ((letterInfo.id * 43) % 20 - 10).toFloat() }
            
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .onGloballyPositioned { currentPos = it.positionInWindow() }
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = !letterInfo.isUsed,
                    enter = scaleIn() + fadeIn(),
                    exit = scaleOut(tween(300)) + fadeOut(tween(300))
                ) {
                    Surface(
                        modifier = Modifier
                            .size(64.dp)
                            .rotate(rotation)
                            .clickable { onLetterClick(letterInfo, currentPos) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letterInfo.char,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 28.sp
                                )
                            )
                        }
                    }
                }
                
                // Placeholder to maintain grid spacing when letter is hidden
                if (letterInfo.isUsed) {
                    Spacer(modifier = Modifier.size(64.dp))
                }
            }
        }
    }
}

@Composable
fun SpellingBigSoundButton(onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .graphicsLayer(scaleX = scale, scaleY = scale)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
        )
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(80.dp),
            shadowElevation = 6.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_headphones),
                    contentDescription = "Play Sound",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun SpellingGameScreenPreview() {
    GameForMyWordsTheme {
        SpellingGameContent(
            uiState = GameState(
                wordLength = 5,
                userAnswer = listOf("A", "P", "", "", ""),
                shuffledLetters = listOf(
                    LetterInfo("A", 0, true),
                    LetterInfo("P", 1, true),
                    LetterInfo("P", 2),
                    LetterInfo("L", 3),
                    LetterInfo("E", 4)
                ),
                totalWordsInLevel = 10,
                currentWordIndex = 2,
                coins = 120
            ),
            levelIndex = 1
        )
    }
}

@Preview(showBackground = true, name = "Long Word Preview")
@Composable
fun SpellingGameLongWordPreview() {
    GameForMyWordsTheme {
        SpellingGameContent(
            uiState = GameState(
                wordLength = 15,
                userAnswer = List(15) { if (it < 5) "A" else "" },
                shuffledLetters = (0 until 20).map { LetterInfo(('A' + it).toString(), it, it < 5) },
                totalWordsInLevel = 10,
                currentWordIndex = 5,
                coins = 250
            ),
            levelIndex = 3
        )
    }
}
