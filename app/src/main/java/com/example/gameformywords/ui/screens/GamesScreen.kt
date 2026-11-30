package com.example.gameformywords.ui.screens

import android.content.Context
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.platform.LocalContext
import com.example.gameformywords.R
import com.example.gameformywords.data.repository.GameSettingsRepository
import com.example.gameformywords.ui.theme.*
import com.example.gameformywords.ui.utils.LevelStorageHelper
import com.example.gameformywords.ui.viewmodels.GameNavigationViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class GameItem(
    val id: String,
    val title: String,
    val description: String,
    val iconType: String,
    val level: Int? = null,
    val stars: Int = 0,
    val progress: Float = 0f,
    val isNew: Boolean = false,
    val isLocked: Boolean = false
)

@Composable
fun GamesScreen(
    listName: String,
    onGameSelected: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val navViewModel = remember { GameNavigationViewModel.create(context) }
    var showSettings by remember { mutableStateOf(false) }

    val games = remember {
        mutableStateListOf(
            GameItem("spelling", "استمع واكتب الكلمة", "استمع للكلمة ثم رتب الحروف لتكتبها", "headphones", level = 1, progress = 0f, isNew = true),
            GameItem("word_search", "البحث عن الكلمات", "ابحث عن الكلمات المخفية في الشبكة", "word_search", level = 1, progress = 0f),
            GameItem("definition", "تخمين الكلمة من التعريف", "اقرأ التعريف واختر الكلمة الصحيحة", "definition", level = 1, progress = 0f),
            GameItem("matching", "مطابقة الكلمة مع المعنى", "صل الكلمات بمعانيها الصحيحة", "matching", level = 1, progress = 0f),
            GameItem("choice", "اختر الترجمة الصحيحة", "اختر الترجمة الصحيحة للكلمة", "translation", level = 1, progress = 0f),
            GameItem("audio_choice", "استمع واختر المعنى", "استمع للكلمة بالإنجليزية واختر معناها العربي", "headphones", level = 1, progress = 0f, isNew = true)
        )
    }

    var totalTrophies by remember { mutableIntStateOf(0) }
    var totalCoins by remember { mutableIntStateOf(0) }
    var showTrophyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(listName) {
        withContext(Dispatchers.IO) {
            val prefs = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)
            val savedTrophies = prefs.getInt("total_trophies_${listName.hashCode()}", 0)
            
            val currencyManager = com.example.gameformywords.ui.utils.CurrencyManager(context)
            val currentCoins = currencyManager.getCoins()
            val difficulty = GameSettingsRepository(context).difficultyLevelFlow.first()

            var currentTotalTrophies = 0
            val loadedGames = games.map { game ->
                val progressMap = LevelStorageHelper.loadProgressMap(context, listName, game.id)
                val totalLevels = LevelStorageHelper.getTotalLevels(context, listName, game.id, difficulty)
                if (progressMap.isNotEmpty()) {
                    val totalStars = progressMap.values.sum()
                    val maxLevel = progressMap.keys.maxOrNull() ?: 1

                    // حساب الكؤوس: كأس لكل 5 مراحل متتالية بـ 3 نجوم
                    val levelsList = progressMap.entries.sortedBy { it.key }
                    var gameTrophies = 0
                    var currentStreak = 0
                    for (lvl in levelsList) {
                        if (lvl.value == 3) {
                            currentStreak++
                            if (currentStreak == 5) {
                                gameTrophies++
                                currentStreak = 0
                            }
                        } else {
                            currentStreak = 0
                        }
                    }
                    currentTotalTrophies += gameTrophies

                    val progressValue = if (totalLevels > 0) {
                        (progressMap.size.toFloat() / totalLevels.toFloat()).coerceIn(0f, 1f)
                    } else 0f

                    game.copy(level = maxLevel, stars = totalStars, progress = progressValue)
                } else {
                    game.copy(level = 1, stars = 0, progress = 0f)
                }
            }
            withContext(Dispatchers.Main) {
                if (currentTotalTrophies > savedTrophies) {
                    showTrophyDialog = true
                    prefs.edit().putInt("total_trophies_${listName.hashCode()}", currentTotalTrophies).apply()
                }
                totalTrophies = currentTotalTrophies
                totalCoins = currentCoins
                games.clear()
                games.addAll(loadedGames)
            }
        }
    }

    val totalStars by remember { derivedStateOf { games.sumOf { it.stars } } }

    if (showSettings) {
        GameNavigationSettingsSheet(
            viewModel = navViewModel,
            onDismiss = { showSettings = false },
            onStartPlaying = { gameId ->
                onGameSelected(gameId)
                showSettings = false
            }
        )
    }

    if (showTrophyDialog) {
        TrophyRewardDialog(onDismiss = { showTrophyDialog = false })
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = padding.calculateBottomPadding())
        ) {
            item(span = { GridItemSpan(2) }) {
                GamesTopBar(
                    totalStars = totalStars,
                    totalTrophies = totalTrophies,
                    totalCoins = totalCoins,
                    onBack = onBack,
                    onSettingsClick = { showSettings = true },
                    onTrophyClick = { showTrophyDialog = true }
                )
            }

            item(span = { GridItemSpan(2) }) {
                Spacer(modifier = Modifier.height(12.dp))
            }

            itemsIndexed(games) { index, game ->
                val isLeft = index % 2 == 0
                Box(
                    modifier = Modifier.padding(
                        start = if (isLeft) 20.dp else 10.dp,
                        end = if (isLeft) 10.dp else 20.dp,
                        bottom = 20.dp
                    )
                ) {
                GridGameCard(
                    game = game,
                    onClick = { if (!game.isLocked) onGameSelected(game.id) }
                )
                }
            }

            item(span = { GridItemSpan(2) }) {
                Box(modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
                    ComingSoonCard()
                }
            }

            item(span = { GridItemSpan(2) }) {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
fun GamesTopBar(
    totalStars: Int,
    totalTrophies: Int,
    totalCoins: Int,
    onBack: () -> Unit,
    onSettingsClick: () -> Unit,
    onTrophyClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF5E27FD), Color(0xFF8B5CF6))
                    ),
                    shape = RoundedCornerShape(bottomStart = 40.dp, bottomEnd = 40.dp)
                )
                .statusBarsPadding()
                .padding(bottom = 16.dp, top = 8.dp)
        ) {
            // Background Decorative Elements
            Box(modifier = Modifier.matchParentSize()) {
                // Stars and circles
                SparkleIcon(
                    modifier = Modifier.align(Alignment.TopStart).offset(x = 60.dp, y = 20.dp)
                )
                
                SparkleIcon(
                    modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-20).dp, y = (-30).dp).size(12.dp)
                )

                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(0xFFFF4B91), CircleShape)
                        .align(Alignment.TopStart)
                        .offset(x = 100.dp, y = 60.dp)
                )

                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Color(0xFF00D1FF), CircleShape)
                        .align(Alignment.TopStart)
                        .offset(x = 40.dp, y = 110.dp)
                )

                // Large Controller Decoration
                Icon(
                    painter = painterResource(id = R.drawable.game),
                    contentDescription = null,
                    modifier = Modifier
                        .size(100.dp)
                        .align(Alignment.CenterStart)
                        .offset(x = (-30).dp, y = 10.dp)
                        .graphicsLayer(rotationZ = -15f),
                    tint = Color.White.copy(alpha = 0.15f)
                )
                

            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Navigation Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack
                    ) {
                        BackIcon(color = Color.White, modifier = Modifier.size(24.dp))
                    }

                    IconButton(
                        onClick = onSettingsClick
                    ) {
                        MenuIcon(color = Color.White, modifier = Modifier.size(24.dp))
                    }
                }

                // Logo Container
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(60.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.game),
                            contentDescription = null,
                            modifier = Modifier.size(42.dp),
                            tint = Color.Unspecified
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.games_title),
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Black,
                        color = Color.White,
                        fontSize = 42.sp
                    ),
                    maxLines = 1,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(2.dp))

                // Stats Bar
                StatsBar(
                    totalStars = totalStars,
                    totalTrophies = totalTrophies,
                    totalCoins = totalCoins,
                    onTrophyClick = onTrophyClick
                )
            }
        }
    }
}

@Composable
fun StatsBar(
    totalStars: Int,
    totalTrophies: Int,
    totalCoins: Int,
    onTrophyClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(20.dp),
        color = Color.Black.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            StatsItem(
                iconRes = R.drawable.trophy,
                value = totalTrophies.toString(),
                label = stringResource(R.string.trophy_label),
                color = Color.White,
                onClick = onTrophyClick
            )
            
            VerticalDivider(
                modifier = Modifier.height(32.dp),
                thickness = 1.dp,
                color = Color.White.copy(alpha = 0.1f)
            )

            StatsItem(
                iconRes = R.drawable.ic_coins,
                value = totalCoins.toString(),
                label = stringResource(R.string.points_label),
                color = Color.White
            )
            
            VerticalDivider(
                modifier = Modifier.height(32.dp),
                thickness = 1.dp,
                color = Color.White.copy(alpha = 0.1f)
            )
            
            StatsItem(iconRes = R.drawable.star, value = totalStars.toString(), label = stringResource(R.string.star_label), color = Color.White)
        }
    }
}

@Composable
fun StatsItem(
    icon: String? = null,
    iconRes: Int? = null,
    value: String,
    label: String,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = Color.Unspecified
            )
        } else if (icon != null) {
            Text(icon, fontSize = 24.sp)
        }
        Column(horizontalAlignment = Alignment.Start) {
            Text(
                text = value,
                color = color,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun CategoryFilterRow(selectedCategory: String, onCategorySelected: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            modifier = Modifier.size(44.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                FilterIcon(modifier = Modifier.size(24.dp), color = MaterialTheme.colorScheme.primary)
            }
        }

        CategoryChip(
            label = stringResource(R.string.category_all),
            isSelected = selectedCategory == "all",
            onClick = { onCategorySelected("all") },
            icon = { ControllerIconSmall(color = if (selectedCategory == "all") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary) }
        )
        CategoryChip(
            label = stringResource(R.string.category_sound),
            isSelected = selectedCategory == "sound",
            onClick = { onCategorySelected("sound") },
            icon = { SoundIconSmall(color = if (selectedCategory == "sound") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary) }
        )
        CategoryChip(
            label = stringResource(R.string.category_logic),
            isSelected = selectedCategory == "logic",
            onClick = { onCategorySelected("logic") },
            icon = { LogicIconSmall(color = if (selectedCategory == "logic") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary) }
        )
        CategoryChip(
            label = stringResource(R.string.category_classic),
            isSelected = selectedCategory == "classic",
            onClick = { onCategorySelected("classic") },
            icon = { ClassicIconSmall(color = if (selectedCategory == "classic") MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary) }
        )
    }
}

@Composable
fun CategoryChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        shadowElevation = if (isSelected) 4.dp else 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            icon()
            Text(
                text = label,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun GridGameCard(
    game: GameItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp
    ) {
        Box(modifier = Modifier.padding(16.dp)) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                // Icon Background with Gradient
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(getIconGradient(game.iconType)),
                    contentAlignment = Alignment.Center
                ) {
                    GameIcon(game.iconType, modifier = Modifier.size(50.dp))
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    ),
                    maxLines = 2,
                    minLines = 2
                )

                Text(
                    text = game.description,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    ),
                    maxLines = 2,
                    modifier = Modifier.height(34.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Bottom Stats / Progress
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (game.isLocked) {
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(R.string.locked),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        LockIcon(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    } else {
                        Column(modifier = Modifier.weight(1f)) {
                            LinearProgressIndicator(
                                progress = { game.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))
                        
                        Text(
                            text = "نجمة ${game.stars}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ComingSoonCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            SparkleIcon(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.coming_soon_header),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    fontSize = 18.sp
                )
            )
            Spacer(modifier = Modifier.width(12.dp))
            SparkleIcon(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        }
    }
}

fun getIconBackground(type: String): Color {
    return when (type) {
        "headphones" -> Color(0xFFF7F6FF)
        "word_search" -> Color(0xFFF0F7FF)
        "microphone" -> Color(0xFFF0FDF4)
        "definition" -> Color(0xFFFFF7ED)
        "matching" -> Color(0xFFFDF2F8)
        "translation" -> Color(0xFFF0F9FF)
        "spelling" -> Color(0xFFFFFBEB)
        "memory" -> Color(0xFFFEF2F2)
        "waveform" -> Color(0xFFF5F3FF)
        "rocket" -> Color(0xFFF8FAFC)
        else -> Color(0xFFF3E8FF)
    }
}

fun getIconGradient(type: String): Brush {
    val baseColor = getIconBackground(type)
    val isDark = false // Defaulting to light as these colors are mostly light pastels
    
    return Brush.verticalGradient(
        colors = if (isDark) {
            listOf(baseColor.copy(alpha = 0.3f), baseColor.copy(alpha = 0.1f))
        } else {
            listOf(baseColor, baseColor.copy(alpha = 0.6f))
        }
    )
}

@Composable
fun GameIcon(type: String, modifier: Modifier = Modifier) {
    when (type) {
        "headphones" -> HeadphonesIllustration(modifier)
        "word_search" -> WordSearchIllustration(modifier)
        "microphone" -> MicrophoneIllustration(modifier)
        "definition" -> DefinitionIllustration(modifier)
        "matching" -> MatchingIllustration(modifier)
        "translation" -> TranslationIllustration(modifier)
        "spelling" -> SpellingIllustration(modifier)
        "memory" -> MemoryIllustration(modifier)
        "waveform" -> WaveformIllustration(modifier)
        "rocket" -> RocketIllustration(modifier)
    }
}



@Composable
fun MenuIcon(color: Color = BrandPurple, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        drawLine(color, Offset(0f, h * 0.3f), Offset(w, h * 0.3f), strokeWidth = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(color, Offset(0f, h * 0.7f), Offset(w, h * 0.7f), strokeWidth = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(color, radius = 3.dp.toPx(), center = Offset(w * 0.3f, h * 0.3f))
        drawCircle(color, radius = 3.dp.toPx(), center = Offset(w * 0.7f, h * 0.7f))
    }
}

@Composable
fun FilterIcon(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier = modifier) {
        val h = size.height
        val w = size.width
        drawLine(color, Offset(0f, h * 0.3f), Offset(w, h * 0.3f), strokeWidth = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(color, Offset(0f, h * 0.7f), Offset(w, h * 0.7f), strokeWidth = 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawCircle(color, radius = 3.dp.toPx(), center = Offset(w * 0.3f, h * 0.3f))
        drawCircle(color, radius = 3.dp.toPx(), center = Offset(w * 0.7f, h * 0.7f))
    }
}

@Composable
fun LockIcon(modifier: Modifier = Modifier, color: Color = Color.Gray) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(color, topLeft = Offset(0f, h * 0.4f), size = androidx.compose.ui.geometry.Size(w, h * 0.6f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
        drawArc(
            color = color,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.2f, h * 0.1f),
            size = androidx.compose.ui.geometry.Size(w * 0.6f, h * 0.6f),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

@Composable
fun ControllerIconSmall(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(24.dp)) {
        val w = size.width
        val h = size.height
        
        // PlayStation Controller Shape (distinct long handles)
        val path = Path().apply {
            // Main body top
            moveTo(w * 0.35f, h * 0.35f)
            quadraticTo(w * 0.5f, h * 0.3f, w * 0.65f, h * 0.35f)
            
            // Right wing/handle (longer)
            quadraticTo(w * 0.9f, h * 0.35f, w * 0.95f, h * 0.6f)
            quadraticTo(w * 0.98f, h * 0.9f, w * 0.85f, h * 0.95f)
            quadraticTo(w * 0.75f, h * 0.95f, w * 0.65f, h * 0.75f)
            
            // Bottom bridge
            quadraticTo(w * 0.5f, h * 0.8f, w * 0.35f, h * 0.75f)
            
            // Left wing/handle (longer)
            quadraticTo(w * 0.25f, h * 0.95f, w * 0.15f, h * 0.95f)
            quadraticTo(w * 0.02f, h * 0.9f, w * 0.05f, h * 0.6f)
            quadraticTo(w * 0.1f, h * 0.35f, w * 0.35f, h * 0.35f)
            close()
        }
        drawPath(path, color)
        
        // Buttons
        val buttonColor = Color.White.copy(alpha = 0.95f)
        
        // D-pad (Left)
        drawCircle(buttonColor, radius = w * 0.04f, center = Offset(w * 0.25f, h * 0.55f))
        
        // Action Buttons (Right)
        drawCircle(buttonColor, radius = w * 0.04f, center = Offset(w * 0.75f, h * 0.55f))
        
        // Analog Sticks (Center)
        drawCircle(Color.White.copy(alpha = 0.6f), radius = w * 0.06f, center = Offset(w * 0.43f, h * 0.68f))
        drawCircle(Color.White.copy(alpha = 0.6f), radius = w * 0.06f, center = Offset(w * 0.57f, h * 0.68f))
    }
}

@Composable
fun SoundIconSmall(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.4f)
            lineTo(size.width * 0.4f, size.height * 0.4f)
            lineTo(size.width * 0.6f, size.height * 0.2f)
            lineTo(size.width * 0.6f, size.height * 0.8f)
            lineTo(size.width * 0.4f, size.height * 0.6f)
            lineTo(size.width * 0.2f, size.height * 0.6f)
            close()
        }
        drawPath(path, color)
        drawArc(color, -45f, 90f, false, topLeft = Offset(size.width * 0.5f, size.height * 0.3f), size = androidx.compose.ui.geometry.Size(size.width * 0.4f, size.height * 0.4f), style = Stroke(width = 1.5.dp.toPx()))
    }
}

@Composable
fun LogicIconSmall(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        drawCircle(color, radius = 3.dp.toPx(), center = Offset(size.width * 0.3f, size.height * 0.3f))
        drawCircle(color, radius = 3.dp.toPx(), center = Offset(size.width * 0.7f, size.height * 0.7f))
        drawLine(color, Offset(size.width * 0.3f, size.height * 0.3f), Offset(size.width * 0.7f, size.height * 0.7f), strokeWidth = 1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(4f, 4f)))
    }
}

@Composable
fun ClassicIconSmall(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.5f, 0f)
            lineTo(size.width * 0.65f, size.height * 0.35f)
            lineTo(size.width, size.height * 0.35f)
            lineTo(size.width * 0.75f, size.height * 0.6f)
            lineTo(size.width * 0.85f, size.height)
            lineTo(size.width * 0.5f, size.height * 0.75f)
            lineTo(size.width * 0.15f, size.height)
            lineTo(size.width * 0.25f, size.height * 0.6f)
            lineTo(0f, size.height * 0.35f)
            lineTo(size.width * 0.35f, size.height * 0.35f)
            close()
        }
        drawPath(path, color, style = Stroke(width = 1.5.dp.toPx()))
    }
}



@Composable
fun HeadphonesIllustration(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_headphones),
        contentDescription = null,
        modifier = modifier,
        tint = Color.Unspecified
    )
}

@Composable
fun MicrophoneIllustration(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_microphone),
        contentDescription = null,
        modifier = modifier,
        tint = Color.Unspecified
    )
}

@Composable
fun TranslationIllustration(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_translation),
        contentDescription = null,
        modifier = modifier,
        tint = Color.Unspecified
    )
}

@Composable
fun SpellingIllustration(modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Box(modifier = Modifier.size(15.dp).background(BrandYellow, RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
            Text("C", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
        }
        Box(modifier = Modifier.size(15.dp).background(BrandYellow, RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
            Text("A", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
        }
        Box(modifier = Modifier.size(15.dp).background(BrandYellow, RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
            Text("T", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
        }
    }
}

@Composable
fun MemoryIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val color = Color(0xFFF472B6)
        val w = size.width
        val h = size.height
        drawRoundRect(color.copy(alpha = 0.5f), topLeft = Offset(w * 0.1f, h * 0.1f), size = androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.5f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
        drawRoundRect(color, topLeft = Offset(w * 0.3f, h * 0.2f), size = androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.5f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
        drawRoundRect(color.copy(alpha = 0.5f), topLeft = Offset(w * 0.5f, h * 0.3f), size = androidx.compose.ui.geometry.Size(w * 0.35f, h * 0.5f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
    }
}

@Composable
fun WaveformIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val color = BrandPurple
        val w = size.width
        val h = size.height
        for (i in 0 until 5) {
            val x = w * (0.2f + i * 0.15f)
            val barH = h * (0.3f + 0.4f)
            drawLine(color, Offset(x, h/2 - barH/2), Offset(x, h/2 + barH/2), strokeWidth = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}

@Composable
fun RocketIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val color = Color(0xFFF97316)
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.1f)
            quadraticTo(w * 0.8f, h * 0.4f, w * 0.7f, h * 0.8f)
            lineTo(w * 0.3f, h * 0.8f)
            quadraticTo(w * 0.2f, h * 0.4f, w * 0.5f, h * 0.1f)
        }
        drawPath(path, color)
    }
}

@Composable
fun WordSearchIllustration(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_word_search),
        contentDescription = null,
        modifier = modifier,
        tint = Color.Unspecified
    )
}

@Composable
fun DefinitionIllustration(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_definition),
        contentDescription = null,
        modifier = modifier,
        tint = BrandPurple
    )
}

@Composable
fun MatchingIllustration(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_matching),
        contentDescription = null,
        modifier = modifier,
        tint = BrandPurple
    )
}

@Composable
fun SparkleIcon(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier.size(20.dp)) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w / 2, 0f)
            quadraticTo(w / 2, h / 2, w, h / 2)
            quadraticTo(w / 2, h / 2, w / 2, h)
            quadraticTo(w / 2, h / 2, 0f, h / 2)
            quadraticTo(w / 2, h / 2, w / 2, 0f)
            close()
        }
        drawPath(path, color)
    }
}

class WavyBottomShape : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: androidx.compose.ui.unit.Density
    ): androidx.compose.ui.graphics.Outline {
        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height - 80.dp.toPx(density))
            
            quadraticTo(
                size.width / 2, size.height + 40.dp.toPx(density),
                0f, size.height - 80.dp.toPx(density)
            )
            close()
        }
        return androidx.compose.ui.graphics.Outline.Generic(path)
    }
}

private fun Dp.toPx(density: androidx.compose.ui.unit.Density): Float = with(density) { toPx() }

@Composable
fun GameSettingsDialog(onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        GameSettingsDialogContent(onDismiss = onDismiss)
    }
}

@Composable
fun GameSettingsDialogContent(onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .wrapContentHeight()
            .padding(vertical = 24.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), CircleShape)
                        .size(32.dp)
                ) {
                    Text("✕", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "الإعدادات",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.primary
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        painter = painterResource(id = R.drawable.game),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Mode Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "وضع التنقل بين الألعاب",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurface)
                    )
                    Text(
                        text = "اختر الطريقة التي ترغب بها في التنقل بين الألعاب بعد الفوز.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                        textAlign = TextAlign.End
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(painter = painterResource(id = R.drawable.ic_matching), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Mode 1: Auto All
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.1f)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                            Text(
                                text = "التنقل التلقائي بين جميع الألعاب",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary),
                                textAlign = TextAlign.End
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(modifier = Modifier.size(20.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = true,
                            onCheckedChange = {},
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = MaterialTheme.colorScheme.primary)
                        )
                    }
                    Text(
                        text = "عند الفوز في أي لعبة، ستنتقل تلقائياً إلى آخر مرحلة مفتوحة في لعبة أخرى. عند المرور بجميع الألعاب، ستبدأ الدورة من جديد.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp),
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "سيتم تخطي الألعاب المكتملة بالكامل.",
                                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                textAlign = TextAlign.End,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.size(14.dp).background(MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                                Text("i", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Mode 2: Custom
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                            Text(
                                text = "تخصيص التنقل بين الألعاب",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface),
                                textAlign = TextAlign.End
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = false,
                            onCheckedChange = {},
                            colors = SwitchDefaults.colors(uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant, uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant)
                        )
                    }
                    Text(
                        text = "حدد الألعاب والترتيب الذي ترغب في الانتقال به بعد الفوز.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp),
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Text(
                        text = "ترتيب الانتقال",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant),
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))

                    // Games List
                    val settingsGames = remember {
                        mutableStateListOf(
                            Triple("استمع واكتب", R.drawable.ic_headphones, 1),
                            Triple("البحث عن الكلمات", R.drawable.ic_word_search, 2),
                            Triple("استمع واختر المعنى", R.drawable.ic_microphone, 3),
                            Triple("تخمين الكلمة", R.drawable.ic_definition, 4),
                            Triple("وصل الكلمة بمعناها", R.drawable.ic_matching, 5),
                            Triple("اختر الكلمة الصحيحة", R.drawable.ic_translation, 6)
                        )
                    }
                    var draggingIndex by remember { mutableStateOf<Int?>(null) }
                    var dragOffset by remember { mutableStateOf(0f) }

                    settingsGames.forEachIndexed { index, game ->
                        val (title, icon, _) = game
                        val isDragging = draggingIndex == index
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .offset { IntOffset(0, if (isDragging) dragOffset.roundToInt() else 0) }
                                .zIndex(if (isDragging) 1f else 0f)
                                .graphicsLayer {
                                    val scale = if (isDragging) 1.04f else 1f
                                    scaleX = scale
                                    scaleY = scale
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(8.dp)
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = { draggingIndex = index },
                                            onDragEnd = { 
                                                draggingIndex = null
                                                dragOffset = 0f
                                            },
                                            onDragCancel = {
                                                draggingIndex = null
                                                dragOffset = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                dragOffset += dragAmount.y
                                                val threshold = 120f
                                                
                                                val currentDraggingIndex = draggingIndex
                                                if (currentDraggingIndex != null) {
                                                    var currentIdx = currentDraggingIndex
                                                    
                                                    // Move down
                                                    while (dragOffset > threshold && currentIdx < settingsGames.size - 1) {
                                                        val movedItem = settingsGames.removeAt(currentIdx)
                                                        settingsGames.add(currentIdx + 1, movedItem)
                                                        currentIdx++
                                                        draggingIndex = currentIdx
                                                        dragOffset -= threshold
                                                    }
                                                    
                                                    // Move up
                                                    while (dragOffset < -threshold && currentIdx > 0) {
                                                        val movedItem = settingsGames.removeAt(currentIdx)
                                                        settingsGames.add(currentIdx - 1, movedItem)
                                                        currentIdx--
                                                        draggingIndex = currentIdx
                                                        dragOffset += threshold
                                                    }
                                                }
                                            }
                                        )
                                    }
                            ) {
                                MenuIcon(color = MaterialTheme.colorScheme.outline, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(text = title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(painter = painterResource(id = icon), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier.size(20.dp).background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = (index + 1).toString(), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Checkbox(
                                checked = true,
                                onCheckedChange = {},
                                modifier = Modifier.size(20.dp),
                                colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                            )
                        }
                        if (index < settingsGames.size - 1 && !isDragging && draggingIndex != index + 1) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    OutlinedButton(
                        onClick = {},
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Text("+", color = MaterialTheme.colorScheme.primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "إضافة لعبة", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer Note
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = BrandYellow.copy(alpha = 0.1f)
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سيتم الانتقال دائماً إلى آخر مرحلة مفتوحة في اللعبة التالية في الترتيب.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 9.sp),
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(painter = painterResource(id = R.drawable.ic_definition), contentDescription = null, tint = BrandYellow, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

@Composable
fun TrophyRewardDialog(onDismiss: () -> Unit) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        TrophyRewardDialogContent(onDismiss = onDismiss)
    }
}

@Composable
fun TrophyRewardDialogContent(onDismiss: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .wrapContentHeight()
            .padding(vertical = 24.dp),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                    )
                )
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
// ... existing sparkle logic ...
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Trophy with Glow
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        modifier = Modifier.size(140.dp),
                        shape = CircleShape,
                        color = BrandYellow.copy(alpha = 0.1f)
                    ) {}
                    
                    Icon(
                        painter = painterResource(id = R.drawable.trophy),
                        contentDescription = null,
                        modifier = Modifier
                            .size(100.dp)
                            .graphicsLayer {
                                rotationZ = 0f
                            },
                        tint = Color.Unspecified
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = stringResource(R.string.trophy_reward_title),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Black,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        fontSize = 24.sp
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = stringResource(R.string.trophy_reward_description),
                    style = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(32.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.trophy_reward_button),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun TrophyRewardDialogPreview() {
    GameForMyWordsTheme {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Gray),
            contentAlignment = Alignment.Center
        ) {
            TrophyRewardDialogContent(onDismiss = {})
        }
    }
}

@Preview(showBackground = true, apiLevel = 34)
@Composable
fun GameSettingsDialogPreview() {
    GameForMyWordsTheme {
        Box(
            modifier = Modifier.fillMaxSize().background(Color.Gray),
            contentAlignment = Alignment.Center
        ) {
            GameSettingsDialogContent(onDismiss = {})
        }
    }
}

@Preview(showBackground = true)
@Composable
fun GamesScreenPreview() {
    GameForMyWordsTheme {
        GamesScreen(listName = "قائمة الحيوانات", onGameSelected = {}, onBack = {})
    }
}
