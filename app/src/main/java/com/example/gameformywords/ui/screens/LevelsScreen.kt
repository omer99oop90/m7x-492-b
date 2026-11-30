package com.example.gameformywords.ui.screens

import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

import com.example.gameformywords.data.repository.GameSettingsRepository
import com.example.gameformywords.ui.utils.LevelStorageHelper

@Composable
fun LevelsScreen(
    listName: String,
    gameType: String = "word_search",
    onBack: () -> Unit = {},
    onLevelSelect: (Int, Int) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val repository = remember { GameSettingsRepository(context) }
    
    var numberOfLevels by remember { mutableIntStateOf(0) }
    var levelStars by remember { mutableStateOf(mapOf<Int, Int>()) }

    LaunchedEffect(listName, gameType) {
        repository.difficultyLevelFlow.collect { difficulty ->
            val (levelsCount, starsMap) = withContext(Dispatchers.IO) {
                val planJson = LevelStorageHelper.getOrCreateLevelPlan(context, listName, gameType, difficulty)
                val progressMap = LevelStorageHelper.loadProgressMap(context, listName, gameType)
                planJson.length() to progressMap
            }
            numberOfLevels = levelsCount
            levelStars = starsMap
        }
    }

    LevelsContent(
        numberOfLevels = numberOfLevels,
        completedLevels = levelStars,
        onBack = onBack,
        onLevelSelect = onLevelSelect
    )
}

@Composable
fun LevelsContent(
    numberOfLevels: Int,
    completedLevels: Map<Int, Int>,
    onBack: () -> Unit,
    onLevelSelect: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            LevelsHeader(onBack = onBack)

            if (numberOfLevels > 0) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(numberOfLevels) { index ->
                        val level = index + 1
                        val stars = completedLevels[level] ?: 0
                        val isLocked = level > 1 && !completedLevels.containsKey(level - 1)
                        LevelItem(
                            level = level,
                            stars = stars,
                            isLocked = isLocked,
                            onClick = { if (!isLocked) onLevelSelect(level, numberOfLevels) }
                        )
                    }
                }
            } else {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(text = "No words in this list", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            LevelsBottomBar(
                currentPage = 1,
                totalPages = numberOfLevels,
                onBack = onBack
            )
        }
    }
}


@Composable
fun LevelsHeader(onBack: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .size(40.dp)
                .align(Alignment.CenterStart)
                .clickable { onBack() }
        ) {
            Box(contentAlignment = Alignment.Center) {
                BackIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center) {
                StarIcon(color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f), size = 8.dp, modifier = Modifier.offset(x = (-75).dp, y = (-12).dp))
                StarIcon(color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f), size = 6.dp, modifier = Modifier.offset(x = (75).dp, y = 8.dp))
                StarIcon(color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f), size = 4.dp, modifier = Modifier.offset(x = (-65).dp, y = 18.dp))

                Text(
                    text = stringResource(R.string.title_levels),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 22.sp
                    )
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StarIcon(color = BrandYellow, size = 12.dp)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.subtitle_levels_new),
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .size(40.dp)
                .align(Alignment.CenterEnd)
        ) {
            Box(contentAlignment = Alignment.Center) {
                DoubleArrowIcon(color = MaterialTheme.colorScheme.primary, iconSize = 20.dp)
            }
        }
    }
}


@Composable
fun LevelItem(
    level: Int,
    stars: Int,
    isLocked: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    val isMastered = stars == 3
    val isSoon = !isLocked && stars == 0
    
    val animatedBgColor by animateColorAsState(
        targetValue = if (isMastered) Color.Transparent else MaterialTheme.colorScheme.surface,
        animationSpec = tween(durationMillis = 500)
    )
    
    val animatedElevation by animateDpAsState(
        targetValue = if (isMastered) 6.dp else 2.dp,
        animationSpec = tween(durationMillis = 500)
    )
    
    val goldColor = Color(0xFFFFB800)
    val animatedBorderColor by animateColorAsState(
        targetValue = when {
            isMastered -> goldColor
            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        },
        animationSpec = tween(durationMillis = 500)
    )
    
    val borderStroke = if (isMastered) {
        BorderStroke(1.5.dp, animatedBorderColor)
    } else {
        BorderStroke(1.dp, animatedBorderColor)
    }
    
    val labelText = when {
        isMastered -> stringResource(R.string.level_excellent)
        isSoon -> stringResource(R.string.level_soon)
        isLocked -> stringResource(R.string.level_locked)
        else -> stringResource(R.string.level_available)
    }
    
    Card(
        modifier = modifier
            .height(110.dp)
            .clickable(enabled = !isLocked) { onClick() },
        shape = RoundedCornerShape(14.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = animatedElevation),
        colors = CardDefaults.cardColors(containerColor = animatedBgColor),
        border = borderStroke
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (isMastered) {
                        Modifier.background(
                            brush = Brush.verticalGradient(
                                colors = listOf(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.primary)
                            )
                        )
                    } else Modifier
                )
        ) {
            if (isMastered) {
                RadiantPattern(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = (-4).dp)
                        .size(60.dp)
                )
                
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawBehind {
                            val strokeWidth = 1.dp.toPx()
                            drawRect(
                                color = goldColor.copy(alpha = 0.1f),
                                style = Stroke(width = strokeWidth)
                            )
                        }
                )
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                
                Box(modifier = Modifier.height(18.dp), contentAlignment = Alignment.Center) {
                    if (isMastered) {
                        CrownIcon(color = goldColor, modifier = Modifier.size(18.dp))
                    }
                }
                
                LevelNumberCircle(
                    level = level,
                    stars = stars,
                    isLocked = isLocked,
                    isMastered = isMastered
                )
                
                if (!isLocked) {
                     StarsRating(
                        stars = stars,
                        starColor = if (stars > 0) goldColor else Color(0xFFE0E0E0),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }
                
                val footerBgColor by animateColorAsState(
                    targetValue = if (isMastered) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    animationSpec = tween(durationMillis = 500)
                )
                
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                    color = footerBgColor
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (isMastered) Color.White else if (isLocked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                fontSize = 9.sp,
                                fontWeight = if (isMastered) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RadiantPattern(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val rayCount = 12
        val center = Offset(size.width / 2, size.height / 2)
        val rayLength = size.width * 0.5f
        
        for (i in 0 until rayCount) {
            rotate(degrees = i * (360f / rayCount), pivot = center) {
                drawLine(
                    color = Color.White.copy(alpha = 0.15f),
                    start = center,
                    end = Offset(center.x, center.y - rayLength),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun LevelNumberCircle(
    level: Int,
    stars: Int,
    isLocked: Boolean,
    isMastered: Boolean
) {
    val circleBgColor by animateColorAsState(
        targetValue = when {
            isMastered -> MaterialTheme.colorScheme.surface
            isLocked || stars == 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            stars == 1 -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.primaryContainer // stars == 2
        },
        animationSpec = tween(durationMillis = 500)
    )
    
    val numberColor by animateColorAsState(
        targetValue = when {
            isMastered -> MaterialTheme.colorScheme.primary
            isLocked || stars == 0 -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 500)
    )

    val circleBorder = if (stars == 2) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null

    Box(
        modifier = Modifier
            .size(38.dp)
            .background(color = circleBgColor, shape = CircleShape)
            .then(if (circleBorder != null) Modifier.border(circleBorder, CircleShape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (isLocked) {
            LockIcon(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f), iconSize = 16.dp)
        } else {
            Text(
                text = level.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = numberColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            )
        }
    }
}

@Composable
fun LevelsBottomBar(
    currentPage: Int,
    totalPages: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .navigationBarsPadding(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = onBack,
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    BackIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
            }
            
            Text(
                text = "$currentPage / $totalPages",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            )
            
            Surface(
                onClick = { },
                modifier = Modifier.size(40.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    ForwardChevronIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun StarsRating(stars: Int, modifier: Modifier = Modifier, starColor: Color = BrandYellow) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        repeat(3) { index ->
            StarIcon(
                color = if (index < stars) starColor else Color(0xFFE0E0E0),
                size = 10.dp
            )
        }
    }
}


@Composable
fun StarIcon(color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val outerRadius = size.toPx() * 0.45f
        val innerRadius = size.toPx() * 0.22f
        val centerX = size.toPx() / 2
        val centerY = size.toPx() / 2
        
        val path = Path().apply {
            for (i in 0 until 5) {
                val angle = (i * 72 - 90) * (PI / 180).toFloat()
                val nextAngle = (i * 72 - 90 + 36) * (PI / 180).toFloat()
                
                if (i == 0) {
                    moveTo(
                        centerX + outerRadius * cos(angle),
                        centerY + outerRadius * sin(angle)
                    )
                } else {
                    lineTo(
                        centerX + outerRadius * cos(angle),
                        centerY + outerRadius * sin(angle)
                    )
                }
                
                lineTo(
                    centerX + innerRadius * cos(nextAngle),
                    centerY + innerRadius * sin(nextAngle)
                )
            }
            close()
        }
        
        drawPath(
            path = path,
            color = color,
            style = androidx.compose.ui.graphics.drawscope.Fill
        )
    }
}


@Composable
fun DoubleArrowIcon(color: Color, iconSize: Dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val path1 = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.35f)
            lineTo(size.width * 0.45f, size.height * 0.5f)
            lineTo(size.width * 0.2f, size.height * 0.65f)
        }
        val path2 = Path().apply {
            moveTo(size.width * 0.5f, size.height * 0.35f)
            lineTo(size.width * 0.75f, size.height * 0.5f)
            lineTo(size.width * 0.5f, size.height * 0.65f)
        }
        drawPath(path1, color = color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        drawPath(path2, color = color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

@Composable
fun ForwardChevronIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(24.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.35f, size.height * 0.35f)
            lineTo(size.width * 0.65f, size.height * 0.5f)
            lineTo(size.width * 0.35f, size.height * 0.65f)
        }
        drawPath(path, color = color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

@Composable
fun LockIcon(color: Color, iconSize: Dp) {
    Canvas(modifier = Modifier.size(iconSize)) {
        val lockWidth = size.width * 0.5f
        val lockHeight = size.height * 0.4f
        val left = (size.width - lockWidth) / 2
        val top = size.height * 0.5f
        
        drawRect(
            color = color,
            topLeft = Offset(left, top),
            size = Size(lockWidth, lockHeight),
            style = Stroke(width = 1.5.dp.toPx())
        )
        
        val shacklePath = Path().apply {
            moveTo(left + lockWidth * 0.2f, top)
            lineTo(left + lockWidth * 0.2f, top - lockHeight * 0.6f)
            quadraticTo(
                size.width / 2, top - lockHeight * 1.0f,
                left + lockWidth * 0.8f, top - lockHeight * 0.6f
            )
            lineTo(left + lockWidth * 0.8f, top)
        }
        drawPath(shacklePath, color = color, style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun CrownIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(24.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.8f)
            lineTo(size.width * 0.8f, size.height * 0.8f)
            lineTo(size.width * 0.9f, size.height * 0.35f)
            lineTo(size.width * 0.7f, size.height * 0.55f)
            lineTo(size.width * 0.5f, size.height * 0.25f)
            lineTo(size.width * 0.3f, size.height * 0.55f)
            lineTo(size.width * 0.1f, size.height * 0.35f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Preview(showBackground = true)
@Composable
fun LevelsScreenPreview() {
    GameForMyWordsTheme {
        LevelsContent(
            numberOfLevels = 32,
            completedLevels = mapOf(1 to 3, 2 to 2, 3 to 1, 4 to 0),
            onBack = {},
            onLevelSelect = { _, _ -> }
        )
    }
}
