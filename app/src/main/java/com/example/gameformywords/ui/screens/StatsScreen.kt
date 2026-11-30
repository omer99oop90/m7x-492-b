package com.example.gameformywords.ui.screens

import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gameformywords.ui.theme.*

@Composable
fun StatsScreen(
    viewModel: StatsViewModel = viewModel(),
    onListsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    val state by viewModel.state.collectAsState()

    StatsScreenContent(
        state = state,
        onListsClick = onListsClick,
        onProfileClick = onProfileClick
    )
}

@Composable
fun StatsScreenContent(
    state: StatsState,
    onListsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
) {
    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                onListsClick = onListsClick,
                onStatsClick = {},
                onProfileClick = onProfileClick,
                selectedIndex = 1
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        if (state.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    item {
                        StatsTitleSection()
                    }

                    item {
                        StatsGridSection(
                            targetWords = state.totalWordsLearned,
                            targetStars = state.totalStarsEarned,
                            targetStreak = state.currentStreak,
                            targetTimeSeconds = state.totalTimeSeconds
                        )
                    }

                    item {
                        WeeklyActivitySection(
                            state = state
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}

@Composable
fun StatsTitleSection(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 32.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ListsStatsIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "إحصائياتي",
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        )
        Text(
            text = "تتبع تقدمك إنجازك",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        )
    }
}

@Composable
fun StatsGridSection(
    targetWords: Int,
    targetStars: Int,
    targetStreak: Int,
    targetTimeSeconds: Int
) {
    Log.d("STATS_SCREEN", "Passing time to card = $targetTimeSeconds")
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EnhancedStatCard(
                title = "كلمات تم تعلمها",
                targetValue = targetWords,
                icon = { StatsWordsIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                iconColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            EnhancedStatCard(
                title = "نجوم مكتسبة",
                targetValue = targetStars,
                icon = { Icon(Icons.Default.Star, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                iconColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            EnhancedStatCard(
                title = "سلسلة أيام",
                targetValue = targetStreak,
                suffix = " أيام",
                icon = { StatsStreakIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp)) },
                iconColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            TimeStatCard(
                targetSeconds = targetTimeSeconds,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun TimeStatCard(
    targetSeconds: Int,
    modifier: Modifier = Modifier
) {
    Log.d("TIME_CARD", "targetSeconds = $targetSeconds")

    val hours = targetSeconds / 3600
    val minutes = (targetSeconds % 3600) / 60
    val seconds = targetSeconds % 60

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                StatsClockIcon(color = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(verticalAlignment = Alignment.Bottom) {
                if (hours > 0) {
                    Text(
                        text = "$hours",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = "سا ",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                if (minutes > 0 || hours > 0) {
                    Text(
                        text = "$minutes",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    )
                    Text(
                        text = "د ",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
                Text(
                    text = "$seconds",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                )
                Text(
                    text = "ث",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            
            Text(
                text = "وقت التعلم",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}

@Composable
fun EnhancedStatCard(
    title: String,
    targetValue: Int,
    icon: @Composable () -> Unit,
    iconColor: Color,
    modifier: Modifier = Modifier,
    suffix: String = ""
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconColor.copy(alpha = 0.1f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "$targetValue$suffix",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
    }
}

@Composable
fun WeeklyActivitySection(state: StatsState) {
    var selectedIndex by remember(state.weeklyActivityDetails) { 
        mutableIntStateOf(state.weeklyActivityDetails.indexOfFirst { it.isToday }.coerceAtLeast(0)) 
    }
    
    val selectedDay = state.weeklyActivityDetails.getOrNull(selectedIndex)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "النشاط الأسبوعي",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                )
                Text(
                    text = "هذا الأسبوع",
                    style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp), // Increased height to accommodate labels better
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                state.weeklyActivityDetails.forEachIndexed { index, dayActivity ->
                    val value = state.weeklyActivity.getOrNull(index) ?: 0.1f
                    val isSelected = selectedIndex == index
                    
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) {
                                selectedIndex = index
                            },
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Box(
                            modifier = Modifier
                                .width(16.dp)
                                .fillMaxHeight(0.75f * value) // Scale bar height to leave space for labels
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    when {
                                        dayActivity.isToday -> MaterialTheme.colorScheme.primary
                                        isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                        else -> MaterialTheme.colorScheme.primaryContainer
                                    }
                                )
                                .then(
                                    if (dayActivity.isToday) Modifier.shadow(
                                        8.dp,
                                        RoundedCornerShape(10.dp),
                                        spotColor = MaterialTheme.colorScheme.primary
                                    ) else Modifier
                                )
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = dayActivity.dayName,
                            fontSize = 10.sp, // Slightly smaller for better fit
                            fontWeight = if (dayActivity.isToday) FontWeight.Bold else FontWeight.Medium,
                            color = if (dayActivity.isToday) MaterialTheme.colorScheme.primary else if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp)) // Extra bottom space
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(20.dp))
            
            Surface(
                color = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFFFF9C4).copy(alpha = 0.3f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Info,
                        null,
                        tint = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.primary else Color(0xFFFBC02D),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    val dayFullName = when (selectedDay?.dayName) {
                        "السبت" -> "السبت"
                        "الأحد" -> "الأحد"
                        "الاثنين" -> "الاثنين"
                        "الثلاثاء" -> "الثلاثاء"
                        "الأربعاء" -> "الأربعاء"
                        "الخميس" -> "الخميس"
                        "الجمعة" -> "الجمعة"
                        "Sat" -> "السبت"
                        "Sun" -> "الأحد"
                        "Mon" -> "الاثنين"
                        "Tue" -> "الثلاثاء"
                        "Wed" -> "الأربعاء"
                        "Thu" -> "الخميس"
                        "Fri" -> "الجمعة"
                        "سبت" -> "السبت"
                        "أحد" -> "الأحد"
                        "اثن" -> "الاثنين"
                        "ثلاث" -> "الثلاثاء"
                        "أربع" -> "الأربعاء"
                        "خمس" -> "الخميس"
                        "جمع" -> "الجمعة"
                        else -> selectedDay?.dayName ?: ""
                    }
                    
                    val hours = (selectedDay?.seconds ?: 0L) / 3600
                    val minutes = ((selectedDay?.seconds ?: 0L) % 3600) / 60
                    val seconds = (selectedDay?.seconds ?: 0L) % 60
                    
                    val timeText = buildString {
                        if (hours > 0) {
                            append("$hours ساعة ")
                            if (minutes > 0 || seconds > 0) append("و ")
                        }
                        if (minutes > 0) {
                            append("$minutes دقيقة ")
                            if (seconds > 0) append("و ")
                        }
                        if (seconds > 0 || (hours == 0L && minutes == 0L)) {
                            append("$seconds ثانية")
                        }
                    }

                    Text(
                        text = "$dayFullName: $timeText",
                        style = MaterialTheme.typography.labelSmall.copy(color = if (isSystemInDarkTheme()) MaterialTheme.colorScheme.onSurface else Color(0xFF7F6000))
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, apiLevel = 34)
@Composable
fun StatsScreenPreview() {
    GameForMyWordsTheme {
        StatsScreenContent(
            state = StatsState(
                isLoading = false,
                totalWordsLearned = 125,
                totalStarsEarned = 450,
                currentStreak = 7,
                totalTimeSeconds = 4800,
                weeklyActivity = listOf(0.3f, 0.5f, 1.0f, 0.4f, 0.6f, 0.3f, 0.4f)
            )
        )
    }
}

@Composable
fun StatsStreakIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val path = Path().apply {
            moveTo(size.width * 0.6f, size.height * 0.05f)
            lineTo(size.width * 0.25f, size.height * 0.55f)
            lineTo(size.width * 0.5f, size.height * 0.55f)
            lineTo(size.width * 0.4f, size.height * 0.95f)
            lineTo(size.width * 0.75f, size.height * 0.45f)
            lineTo(size.width * 0.5f, size.height * 0.45f)
            close()
        }
        drawPath(path, color = color)
    }
}

@Composable
fun StatsClockIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.dp.toPx()
        drawCircle(color = color, style = Stroke(width = strokeWidth))
        drawLine(
            color = color,
            start = center,
            end = Offset(center.x, size.height * 0.28f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(size.width * 0.72f, center.y),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun StatsWordsIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.dp.toPx()
        drawRoundRect(
            color = color,
            topLeft = Offset(size.width * 0.15f, size.height * 0.15f),
            size = Size(size.width * 0.7f, size.height * 0.7f),
            cornerRadius = CornerRadius(2.dp.toPx()),
            style = Stroke(width = strokeWidth)
        )
        drawLine(color = color, start = Offset(size.width * 0.3f, size.height * 0.35f), end = Offset(size.width * 0.7f, size.height * 0.35f), strokeWidth = strokeWidth)
        drawLine(color = color, start = Offset(size.width * 0.3f, size.height * 0.5f), end = Offset(size.width * 0.7f, size.height * 0.5f), strokeWidth = strokeWidth)
        drawLine(color = color, start = Offset(size.width * 0.3f, size.height * 0.65f), end = Offset(size.width * 0.55f, size.height * 0.65f), strokeWidth = strokeWidth)
    }
}
