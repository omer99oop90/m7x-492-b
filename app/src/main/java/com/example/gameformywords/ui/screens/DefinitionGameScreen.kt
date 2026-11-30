package com.example.gameformywords.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gameformywords.ui.theme.*
import org.json.JSONArray
import java.io.File

@Composable
fun DefinitionGameScreen(
    listName: String,
    levelIndex: Int,
    sessionId: Long = 0L,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onGameComplete: (Int) -> Unit = {}
) {

    val context = LocalContext.current
    val listsFile = remember { File(context.filesDir, "user_lists.json") }
    
    // Find list keys
    val keys = remember(listName) {
        if (listsFile.exists()) {
            try {
                val jsonArray = JSONArray(listsFile.readText())
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    if (obj.getString("name") == listName) {
                        return@remember Pair(
                            obj.optString("englishKey", "en"),
                            obj.optString("definitionKey", "definition")
                        )
                    }
                }
            } catch (_: Exception) {}
        }
        Pair("en", "definition")
    }

    val viewModel: DefinitionGameViewModel = viewModel(
        key = "$listName-$levelIndex-$sessionId",
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                val app = context.applicationContext as android.app.Application
                return DefinitionGameViewModel(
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


    var lastTapTime by remember { mutableLongStateOf(0L) }
    var tapCount by remember { mutableIntStateOf(0) }

    DefinitionGameContent(
        uiState = uiState,
        levelIndex = levelIndex,
        modifier = modifier,
        onBack = onBack,
        onLetterClick = { viewModel.onLetterClick(it) },
        onAnswerLetterClick = { viewModel.onAnswerLetterClick(it) },
        onCheckAnswer = { viewModel.checkAnswer() },
        onUseHint = { viewModel.useHint() },
        onResetWord = {
            uiState.userAnswer.forEachIndexed { index, s ->
                if (s.isNotEmpty()) viewModel.onAnswerLetterClick(index)
            }
        },
        onCoinsClick = {
            val currentTime = System.currentTimeMillis()
            if (currentTime - lastTapTime < 500) {
                tapCount++
            } else {
                tapCount = 1
            }
            lastTapTime = currentTime
            
            if (tapCount >= 10) {
                viewModel.addBonusCoins(1000)
                tapCount = 0
            }
        }
    )
}

@Composable
fun DefinitionGameContent(
    uiState: GameState,
    levelIndex: Int,
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onLetterClick: (LetterInfo) -> Unit = {},
    onAnswerLetterClick: (Int) -> Unit = {},
    onCheckAnswer: () -> Unit = {},
    onUseHint: () -> Unit = {},
    onResetWord: () -> Unit = {},
    onCoinsClick: () -> Unit = {}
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
                    Column {
                        Text(
                            text = "تخمين الكلمة",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp
                            )
                        )
                        Text(
                            text = "المرحلة $levelIndex",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    // Coin Display
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = primaryColor.copy(alpha = 0.6f),
                        modifier = Modifier
                            .height(40.dp)
                            .clickable { onCoinsClick() }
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

                // Main Content Card
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    shape = RoundedCornerShape(32.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Progress Section
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier.size(28.dp).background(primaryColor, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                StarIcon(color = Color.White, modifier = Modifier.size(14.dp))
                            }
                            
                            val progress = if (uiState.totalWordsInLevel > 0) {
                                (uiState.currentWordIndex).toFloat() / uiState.totalWordsInLevel
                            } else 0f
                            
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.weight(1f).height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = BrandYellow,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = BrandYellow,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Search Icon
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                SearchIcon(color = primaryColor, modifier = Modifier.size(20.dp))
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Definition Text
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = uiState.definition,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    fontSize = 17.sp,
                                    lineHeight = 24.sp
                                ),
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Diamond Divider
                        DiamondDivider(color = MaterialTheme.colorScheme.outline)

                        Spacer(modifier = Modifier.height(12.dp))

                        // Word Slots
                        WordDisplay(
                            wordLength = uiState.wordLength,
                            userAnswer = uiState.userAnswer,
                            revealedIndices = uiState.revealedIndices,
                            onLetterClick = onAnswerLetterClick
                        )
                        
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Letter Grid
                LetterGrid(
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
                        icon = { RestartIconSmall(color = primaryColor) },
                        onClick = onResetWord
                    )
                    
                    BottomActionButtonSmall(
                        text = "تلميح",
                        icon = { HintIconSmall(color = primaryColor) },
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
    modifier: Modifier = Modifier
) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        maxItemsInEachRow = 5
    ) {
        repeat(wordLength) { index ->
            val char = userAnswer.getOrNull(index) ?: ""
            Box(
                modifier = Modifier
                    .padding(4.dp)
                    .size(52.dp)
                    .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .clickable { onLetterClick(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = char,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
fun LetterGrid(
    letters: List<LetterInfo>,
    onLetterClick: (LetterInfo) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        letters.chunked(5).forEach { rowLetters ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                rowLetters.forEach { letterInfo ->
                    val isUsed = letterInfo.isUsed
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.25f)
                            .clickable(enabled = !isUsed) { onLetterClick(letterInfo) },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = if (isUsed) 0.dp else 2.dp,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = letterInfo.char,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = if (isUsed) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f) else MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
                if (rowLetters.size < 5) {
                    repeat(5 - rowLetters.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun DiamondIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(16.dp)) {
        val path = Path().apply {
            moveTo(size.width / 2, 0f)
            lineTo(size.width, size.height / 2)
            lineTo(size.width / 2, size.height)
            lineTo(0f, size.height / 2)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun DiamondDivider(color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 32.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.weight(1f).height(0.8.dp).background(color.copy(alpha = 0.4f)))
        Spacer(modifier = Modifier.width(12.dp))
        DiamondIcon(color = color.copy(alpha = 0.4f), modifier = Modifier.size(8.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Box(modifier = Modifier.weight(1f).height(0.8.dp).background(color.copy(alpha = 0.4f)))
    }
}


@Composable
fun StarIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val path = Path().apply {
            val center = Offset(size.width / 2, size.height / 2)
            val outerRadius = size.width / 2
            val innerRadius = outerRadius / 2.5f
            for (i in 0 until 10) {
                val angle = Math.toRadians((i * 36 - 90).toDouble())
                val radius = if (i % 2 == 0) outerRadius else innerRadius
                val x = center.x + radius * Math.cos(angle).toFloat()
                val y = center.y + radius * Math.sin(angle).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun CoinIcon(modifier: Modifier = Modifier) {
    GameCoinIcon(modifier = modifier)
}

@Composable
fun BottomActionButtonSmall(
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)),
        modifier = modifier.height(52.dp).width(150.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            icon()
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DefinitionGameScreenPreview() {
    GameForMyWordsTheme {
        DefinitionGameContent(
            uiState = GameState(
                definition = "A common domestic animal kept as a pet or for catching mice.",
                wordLength = 3,
                userAnswer = listOf("C", "", ""),
                shuffledLetters = listOf(
                    LetterInfo("C", 0),
                    LetterInfo("A", 1),
                    LetterInfo("T", 2),
                    LetterInfo("X", 3),
                    LetterInfo("Y", 4)
                )
            ),
            levelIndex = 1
        )
    }
}

@Preview(showBackground = true, name = "Long Word and many letters")
@Composable
fun DefinitionGameScreenLongPreview() {
    GameForMyWordsTheme {
        DefinitionGameContent(
            uiState = GameState(
                definition = "A very long definition that might take multiple lines to see how it affects the layout and the card size.",
                wordLength = 12,
                userAnswer = List(12) { if (it < 3) "A" else "" },
                shuffledLetters = (0 until 18).map { LetterInfo(('A' + (it % 26)).toString(), it, it < 3) }
            ),
            levelIndex = 5
        )
    }
}
