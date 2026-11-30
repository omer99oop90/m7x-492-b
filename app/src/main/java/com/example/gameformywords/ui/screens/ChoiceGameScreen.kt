package com.example.gameformywords.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.*
import org.json.JSONArray
import java.io.File

@Composable
fun ChoiceGameScreen(
    listName: String,
    levelIndex: Int,
    sessionId: Long = 0L,
    onBack: () -> Unit = {},
    onGameComplete: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    
    val keys = remember(listName) {
        try {
            val listsFile = File(context.filesDir, "user_lists.json")
            if (listsFile.exists()) {
                val jsonArray = JSONArray(listsFile.readText())
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    if (obj.getString("name") == listName) {
                        return@remember Triple(
                            obj.optString("englishKey", "en"),
                            obj.optString("arabicKey", "ar"),
                            obj.optString("definitionKey", "definition")
                        )
                    }
                }
            }
        } catch (_: Exception) {}
        Triple("en", "ar", "definition")
    }

    val viewModel: ChoiceGameViewModel = viewModel(
        key = "choice-${listName}-$levelIndex-$sessionId",
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                val app = context.applicationContext as android.app.Application
                return ChoiceGameViewModel(
                    app, 
                    listName, 
                    levelIndex, 
                    keys.first, 
                    keys.second,
                    keys.third
                ) as T
            }
        }
    )

    val uiState by viewModel.uiState.collectAsState()
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(uiState.isCorrect) {
        if (uiState.isCorrect == false) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    LaunchedEffect(uiState.isLevelComplete) {
        if (uiState.isLevelComplete) {
            onGameComplete(uiState.starsEarned)
        }
    }

    ChoiceGameContent(
        uiState = uiState,
        levelIndex = levelIndex,
        onOptionSelected = { viewModel.onOptionSelected(it) },
        onToggleMode = { viewModel.toggleMode() },
        onPlaySound = { viewModel.playQuestionSound() },
        onRemoveOptions = { viewModel.removeTwoOptions() },
        onRevealAnswer = { viewModel.revealAnswer() }
    )
}

@Composable
fun ChoiceGameContent(
    uiState: ChoiceGameState,
    levelIndex: Int,
    onOptionSelected: (String) -> Unit,
    onToggleMode: () -> Unit,
    onPlaySound: () -> Unit,
    onRemoveOptions: () -> Unit,
    onRevealAnswer: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ChoiceTopBar(
                levelIndex = levelIndex,
                coins = uiState.coins,
                timeText = formatTime(uiState.timeTakenSeconds)
            )

            Spacer(modifier = Modifier.height(16.dp))

            ChoiceQuestionCard(
                questionText = uiState.questionText,
                isDefinitionMode = uiState.isDefinitionMode,
                onToggleMode = onToggleMode,
                onPlaySound = onPlaySound,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.options.forEachIndexed { index, option ->
                    val letter = ('A' + index).toString()
                    val isRemoved = uiState.removedOptions.contains(option)
                    
                    if (!isRemoved) {
                        NewOptionButton(
                            letter = letter,
                            text = option,
                            isSelected = uiState.selectedOption == option,
                            isCorrect = uiState.correctAnswer == option,
                            showResult = uiState.selectedOption != null || uiState.isAnswerRevealed,
                            onClick = { onOptionSelected(option) }
                        )
                    } else {
                        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            ChoiceUtilityRow(
                onRemoveOptions = onRemoveOptions,
                onRevealAnswer = onRevealAnswer
            )
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ChoiceTopBar(
    levelIndex: Int,
    coins: Int,
    timeText: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = stringResource(R.string.level_label, levelIndex),
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp
        )

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.height(40.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameCoinIcon(modifier = Modifier.size(24.dp))
                Text(
                    text = coins.toString(),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }
    }
}

@Composable
fun ChoiceQuestionCard(
    questionText: String,
    isDefinitionMode: Boolean,
    onToggleMode: () -> Unit,
    onPlaySound: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier.height(56.dp).fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
            ) {
                Row(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (!isDefinitionMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { if (isDefinitionMode) onToggleMode() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp), 
                                color = if (!isDefinitionMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary, 
                                modifier = Modifier.size(24.dp),
                                border = if (isDefinitionMode) BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("A", color = if (!isDefinitionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Text(
                                text = stringResource(R.string.meaning_label),
                                color = if (!isDefinitionMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .background(if (isDefinitionMode) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .clickable { if (!isDefinitionMode) onToggleMode() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isDefinitionMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                                border = if (!isDefinitionMode) BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary) else null
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    ChoiceBookIcon(
                                        color = if (isDefinitionMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.definition_label),
                                color = if (isDefinitionMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.choose_correct_meaning),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = questionText,
                style = MaterialTheme.typography.displayMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    fontSize = 64.sp
                )
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(64.dp).clickable { onPlaySound() },
                shadowElevation = 4.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
                    Canvas(modifier = Modifier.size(32.dp)) {
                        val path = Path().apply {
                            moveTo(size.width * 0.2f, size.height * 0.4f)
                            lineTo(size.width * 0.4f, size.height * 0.4f)
                            lineTo(size.width * 0.6f, size.height * 0.2f)
                            lineTo(size.width * 0.6f, size.height * 0.8f)
                            lineTo(size.width * 0.4f, size.height * 0.6f)
                            lineTo(size.width * 0.2f, size.height * 0.6f)
                            close()
                        }
                        drawPath(path, color = onPrimaryColor)
                        
                        drawArc(
                            color = onPrimaryColor,
                            startAngle = -45f,
                            sweepAngle = 90f,
                            useCenter = false,
                            topLeft = Offset(size.width * 0.4f, size.height * 0.2f),
                            size = Size(size.width * 0.6f, size.height * 0.6f),
                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NewOptionButton(
    letter: String,
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    showResult: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = when {
        showResult && isCorrect -> Color(0xFFE8F5E9).copy(alpha = if (isSystemInDarkTheme()) 0.2f else 1.0f)
        showResult && isSelected -> Color(0xFFFFEBEE).copy(alpha = if (isSystemInDarkTheme()) 0.2f else 1.0f)
        else -> MaterialTheme.colorScheme.surface
    }
    
    val borderColor = when {
        showResult && isCorrect -> Color(0xFF4CAF50)
        showResult && isSelected -> Color(0xFFF44336)
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
    }

    val circleColor = when {
        showResult && isCorrect -> Color(0xFF4CAF50)
        showResult && isSelected -> Color(0xFFF44336)
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp),
        shape = RoundedCornerShape(24.dp),
        color = backgroundColor,
        border = BorderStroke(if (showResult && (isCorrect || isSelected)) 3.dp else 1.dp, borderColor),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = circleColor,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(letter, color = Color.White, fontWeight = FontWeight.Black, fontSize = 22.sp)
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = if (showResult && isCorrect) Color(0xFF2E7D32) else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (text.length > 40) 14.sp else if (text.length > 20) 16.sp else 18.sp,
                    lineHeight = 20.sp
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ChoiceUtilityRow(
    onRemoveOptions: () -> Unit,
    onRevealAnswer: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        HelperButton(
            icon = { HintIconSmall(color = MaterialTheme.colorScheme.primary) },
            label = "حذف إجابتين",
            onClick = onRemoveOptions,
            modifier = Modifier.weight(1f)
        )
        HelperButton(
            icon = { SearchIcon(color = MaterialTheme.colorScheme.primary) },
            label = "كشف الإجابة",
            onClick = onRevealAnswer,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun ChoiceBookIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.dp.toPx()
        val path = Path().apply {
            // Left page
            moveTo(size.width * 0.5f, size.height * 0.25f)
            quadraticTo(size.width * 0.35f, size.height * 0.15f, size.width * 0.15f, size.height * 0.25f)
            lineTo(size.width * 0.15f, size.height * 0.75f)
            quadraticTo(size.width * 0.35f, size.height * 0.65f, size.width * 0.5f, size.height * 0.75f)
            
            // Right page
            quadraticTo(size.width * 0.65f, size.height * 0.65f, size.width * 0.85f, size.height * 0.75f)
            lineTo(size.width * 0.85f, size.height * 0.25f)
            quadraticTo(size.width * 0.65f, size.height * 0.15f, size.width * 0.5f, size.height * 0.25f)
            close()
        }
        drawPath(path, color = color, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        
        // Middle spine
        drawLine(
            color = color,
            start = Offset(size.width * 0.5f, size.height * 0.25f),
            end = Offset(size.width * 0.5f, size.height * 0.75f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ChoiceCoinIcon(modifier: Modifier = Modifier) {
    GameCoinIcon(modifier = modifier)
}

private fun formatTime(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(java.util.Locale.US, "%02d:%02d", mins, secs)
}

@Preview(showBackground = true, device = "id:pixel_5")
@Composable
fun ChoiceGameScreenPreview() {
    GameForMyWordsTheme {
        ChoiceGameContent(
            uiState = ChoiceGameState(
                questionText = "Apple",
                options = listOf("تفاح", "سيارة", "كتاب", "ماء"),
                correctAnswer = "تفاح",
                selectedOption = "تفاح",
                isCorrect = true,
                totalQuestions = 10,
                currentQuestionIndex = 3,
                coins = 1250,
                canToggleDefinition = true,
                isDefinitionMode = false
            ),
            levelIndex = 3,
            onOptionSelected = { _ -> },
            onToggleMode = {},
            onPlaySound = {},
            onRemoveOptions = {},
            onRevealAnswer = {}
        )
    }
}

@Preview(showBackground = true, device = "id:pixel_5", name = "Choice Game - Exact Replica")
@Composable
fun ChoiceGameScreenExactReplicaPreview() {
    GameForMyWordsTheme {
        DesignChoiceGameContent(
            uiState = ChoiceGameState(
                questionText = "Which word is a synonym for 'Vibrant'?",
                options = listOf("Energetic", "Dull", "Quiet", "Heavy"),
                correctAnswer = "Energetic",
                selectedOption = "Energetic",
                isCorrect = true,
                totalQuestions = 10,
                currentQuestionIndex = 8,
                coins = 2450,
                canToggleDefinition = false,
                isDefinitionMode = false,
                timeTakenSeconds = 0
            ),
            levelIndex = 12,
            onOptionSelected = { _ -> },
            onToggleMode = {},
            onPlaySound = {},
            onRemoveOptions = {},
            onRevealAnswer = {}
        )
    }
}

// =========================================================================================
// DESIGN PROTOTYPE SECTION (NEW NEON STYLE)
// =========================================================================================

// Define custom colors as literals
val DesignDeepPurple = Color(0xFF1A0B2E)
val DesignElectricBlue = Color(0xFF0D1B3E)
val DesignLightGreen = Color(0xFF00FFCC)
val DesignWhiteTransparent = Color(0xFFFFFFFF).copy(alpha = 0.15f)
val DesignDarkBlueTransparent = Color(0xFF0D1B3E).copy(alpha = 0.7f)
val DesignGold = Color(0xFFFFD700)
val DesignRedHeart = Color(0xFFE91E63)

@Composable
fun DesignChoiceGameContent(
    uiState: ChoiceGameState,
    levelIndex: Int,
    onOptionSelected: (String) -> Unit,
    onToggleMode: () -> Unit,
    onPlaySound: () -> Unit,
    onRemoveOptions: () -> Unit,
    onRevealAnswer: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(DesignDeepPurple, DesignElectricBlue)
                )
            )
            .statusBarsPadding()
    ) {
        // Abstract geometric shapes (floating orbs/crystals)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(alpha = 0.2f)
        ) {
            Box(modifier = Modifier
                .size(200.dp)
                .offset(x = (-50).dp, y = 100.dp)
                .clip(RoundedCornerShape(48.dp))
                .background(Color.Cyan.copy(alpha = 0.3f))
                .blur(20.dp)
            )
            Box(modifier = Modifier
                .size(150.dp)
                .offset(x = 240.dp, y = 400.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(Color.Magenta.copy(alpha = 0.3f))
                .blur(15.dp)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DesignStatusBadge(iconType = "star", text = "Level $levelIndex", iconTint = DesignGold)
                DesignStatusBadge(iconType = "coin", text = uiState.coins.toString().let { if (it.length > 3) it.take(1) + "," + it.drop(1) else it }, iconTint = DesignGold)
                DesignStatusBadge(iconType = "heart", text = "5", iconTint = DesignRedHeart)
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Neon Progress Bar
            LinearProgressIndicator(
                progress = { 0.8f },
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .shadow(8.dp, RoundedCornerShape(5.dp), spotColor = DesignLightGreen, ambientColor = DesignLightGreen),
                color = DesignLightGreen,
                trackColor = DesignWhiteTransparent
            )
            Text(
                "80%", 
                color = DesignLightGreen, 
                fontSize = 12.sp, 
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.End).padding(top = 4.dp, end = 24.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            DesignChoiceQuestionCard(
                questionText = uiState.questionText,
                modifier = Modifier.weight(1.2f)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                uiState.options.forEachIndexed { index, option ->
                    val letter = ('A' + index).toString()
                    DesignNewOptionButton(
                        letter = letter,
                        text = option,
                        isSelected = uiState.selectedOption == option,
                        isCorrect = uiState.correctAnswer == option,
                        showResult = uiState.selectedOption != null || uiState.isAnswerRevealed,
                        onClick = { onOptionSelected(option) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))

            // Bottom Navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DesignBottomNavItem(iconType = "lightbulb", text = "Hint", onClick = onRemoveOptions)
                DesignBottomNavItem(iconType = "skip", text = "Skip", onClick = onRevealAnswer)
                DesignBottomNavItem(iconType = "settings", text = "Settings", onClick = {})
            }
            
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun DesignStatusBadge(iconType: String, text: String, iconTint: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .background(DesignWhiteTransparent)
            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(24.dp))
            .blur(5.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
                when (iconType) {
                    "star" -> DesignStarIcon(iconTint)
                    "coin" -> DesignCoinIcon(iconTint)
                    "heart" -> DesignHeartIcon(iconTint)
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun DesignChoiceQuestionCard(
    questionText: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 32.dp)
                .clip(RoundedCornerShape(32.dp))
                .background(DesignWhiteTransparent)
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(32.dp))
                .blur(10.dp)
        )
        
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = CircleShape,
                color = DesignDeepPurple.copy(alpha = 0.7f),
                modifier = Modifier.size(56.dp),
                shadowElevation = 8.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("?", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                text = questionText,
                modifier = Modifier.padding(horizontal = 32.dp),
                style = MaterialTheme.typography.headlineSmall.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    lineHeight = 34.sp
                )
            )
        }
    }
}

@Composable
fun DesignNewOptionButton(
    letter: String,
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    showResult: Boolean,
    onClick: () -> Unit
) {
    val backgroundColor = if (isSelected) DesignLightGreen.copy(alpha = 0.2f) else DesignDarkBlueTransparent
    val textColor = if (isSelected) DesignLightGreen else Color.White

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(backgroundColor)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                brush = if (isSelected) SolidColor(DesignLightGreen) else SolidColor(Color.White.copy(alpha = 0.1f)),
                shape = RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .blur(if (isSelected) 5.dp else 0.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = DesignDeepPurple.copy(alpha = 0.7f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        letter, 
                        color = textColor, 
                        fontWeight = FontWeight.Bold, 
                        fontSize = 18.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = textColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                ),
                textAlign = TextAlign.Center
            )

            if (isSelected && isCorrect) {
                Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                    DesignCheckIcon(DesignLightGreen)
                }
            }
        }
    }
}

@Composable
fun DesignBottomNavItem(iconType: String, text: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.clickable { onClick() }
    ) {
        Surface(
            shape = CircleShape,
            color = DesignDeepPurple.copy(alpha = 0.7f),
            modifier = Modifier
                .size(64.dp)
                .shadow(12.dp, CircleShape, spotColor = DesignLightGreen, ambientColor = DesignLightGreen),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                when (iconType) {
                    "lightbulb" -> Text("💡", fontSize = 28.sp)
                    "skip" -> Text("⏩", fontSize = 28.sp)
                    "settings" -> Text("⚙️", fontSize = 28.sp)
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

// Custom Icons drawn with Canvas to match visuals
@Composable
fun DesignStarIcon(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val path = Path().apply {
            moveTo(size.width * 0.5f, 0f)
            lineTo(size.width * 0.618f, size.height * 0.382f)
            lineTo(size.width, size.height * 0.382f)
            lineTo(size.width * 0.691f, size.height * 0.618f)
            lineTo(size.width * 0.809f, size.height)
            lineTo(size.width * 0.5f, size.height * 0.764f)
            lineTo(size.width * 0.191f, size.height)
            lineTo(size.width * 0.309f, size.height * 0.618f)
            lineTo(0f, size.height * 0.382f)
            lineTo(size.width * 0.382f, size.height * 0.382f)
            close()
        }
        drawPath(path, color)
    }
}

@Composable
fun DesignCoinIcon(color: Color) {
    GameCoinIcon(modifier = Modifier.fillMaxSize())
}

@Composable
fun DesignHeartIcon(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val path = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.25f)
            cubicTo(size.width * 0.25f, 0f, 0f, size.height * 0.25f, size.width * 0.5f, size.height * 0.9f)
            cubicTo(size.width, size.height * 0.25f, size.width * 0.75f, 0f, size.width * 0.5f, size.height * 0.25f)
        }
        drawPath(path, color)
    }
}

@Composable
fun DesignCheckIcon(color: Color) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.5f)
            lineTo(size.width * 0.45f, size.height * 0.75f)
            lineTo(size.width * 0.85f, size.height * 0.25f)
        }
        drawPath(path, color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}
