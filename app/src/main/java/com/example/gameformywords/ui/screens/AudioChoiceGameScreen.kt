package com.example.gameformywords.ui.screens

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
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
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
fun AudioChoiceGameScreen(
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
                        return@remember Pair(
                            obj.optString("englishKey", "en"),
                            obj.optString("arabicKey", "ar")
                        )
                    }
                }
            }
        } catch (_: Exception) {}
        Pair("en", "ar")
    }

    val viewModel: AudioChoiceGameViewModel = viewModel(
        key = "audio-choice-${listName}-$levelIndex-$sessionId",
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                val app = context.applicationContext as android.app.Application
                return AudioChoiceGameViewModel(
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

    AudioChoiceGameContent(
        uiState = uiState,
        levelIndex = levelIndex,
        onOptionSelected = { viewModel.onOptionSelected(it) },
        onPlaySound = { viewModel.playSound() },
        onRemoveOptions = { viewModel.removeTwoOptions() },
        onRevealAnswer = { viewModel.revealAnswer() },
        onBack = onBack
    )
}

@Composable
fun AudioChoiceGameContent(
    uiState: AudioChoiceGameState,
    levelIndex: Int,
    onOptionSelected: (String) -> Unit,
    onPlaySound: () -> Unit,
    onRemoveOptions: () -> Unit,
    onRevealAnswer: () -> Unit,
    onBack: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .statusBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.background(MaterialTheme.colorScheme.surface, CircleShape).size(40.dp)
                ) {
                    BackIcon(
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                ) {
                    Text(
                        text = "المستوى $levelIndex",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    GameCoinIcon(modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = uiState.coins.toString(),
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Progress Bar
            val progress = if (uiState.totalQuestions > 0) 
                (uiState.currentQuestionIndex.toFloat() / uiState.totalQuestions.toFloat()) 
                else 0f
            
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = BrandYellow,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Audio Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(32.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "استمع للكلمة واختر معناها",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    
                    Spacer(modifier = Modifier.height(40.dp))

                    // Animated Sound Button
                    BigSoundButton(onClick = onPlaySound)

                    Spacer(modifier = Modifier.height(40.dp))
                    
                    Text(
                        text = "اضغط على الزر للاستماع",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Options List (Single Column)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                uiState.options.forEach { option ->
                    AudioOptionButton(
                        text = option,
                        isSelected = uiState.selectedOption == option,
                        isCorrect = uiState.correctAnswer == option,
                        showResult = uiState.selectedOption != null || uiState.isAnswerRevealed,
                        isRemoved = uiState.removedOptions.contains(option),
                        onClick = { onOptionSelected(option) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Helpers Row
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
    }
}

@Composable
fun BigSoundButton(onClick: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Box(contentAlignment = Alignment.Center) {
        // Pulse circles
        Box(
            modifier = Modifier
                .size(120.dp)
                .graphicsLayer(scaleX = scale, scaleY = scale)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape)
        )
        Box(
            modifier = Modifier
                .size(150.dp)
                .graphicsLayer(scaleX = scale * 0.9f, scaleY = scale * 0.9f)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.05f), CircleShape)
        )

        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(100.dp),
            shadowElevation = 8.dp
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_headphones),
                    contentDescription = "Play Sound",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(48.dp)
                )
            }
        }
    }
}

@Composable
fun AudioOptionButton(
    text: String,
    isSelected: Boolean,
    isCorrect: Boolean,
    showResult: Boolean,
    isRemoved: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isRemoved) {
        Spacer(modifier = modifier.height(70.dp))
        return
    }

    val backgroundColor = when {
        showResult && isCorrect -> Color(0xFFE8F5E9).copy(alpha = if (isSystemInDarkTheme()) 0.2f else 1.0f)
        showResult && isSelected -> Color(0xFFFFEBEE).copy(alpha = if (isSystemInDarkTheme()) 0.2f else 1.0f)
        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
        else -> MaterialTheme.colorScheme.surface
    }

    val borderColor = when {
        showResult && isCorrect -> Color(0xFF4CAF50)
        showResult && isSelected -> Color(0xFFF44336)
        isSelected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
    }

    Surface(
        onClick = onClick,
        modifier = modifier.height(70.dp),
        shape = RoundedCornerShape(20.dp),
        color = backgroundColor,
        border = BorderStroke(if (isSelected || showResult) 2.dp else 1.dp, borderColor),
        shadowElevation = if (isSelected) 0.dp else 2.dp
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (showResult && isCorrect) Color(0xFF2E7D32) 
                        else if (showResult && isSelected) Color(0xFFC62828)
                        else MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun AudioChoiceGamePreview() {
    AudioChoiceGameContent(
        uiState = AudioChoiceGameState(
            options = listOf("تفاح", "موز", "برتقال", "عنب"),
            correctAnswer = "تفاح",
            totalQuestions = 10,
            currentQuestionIndex = 3,
            coins = 150
        ),
        levelIndex = 1,
        onOptionSelected = {},
        onPlaySound = {},
        onRemoveOptions = {},
        onRevealAnswer = {},
        onBack = {}
    )
}
