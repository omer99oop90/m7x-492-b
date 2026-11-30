package com.example.gameformywords.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.*
import org.json.JSONArray
import java.io.File

@Composable
fun MatchingGameScreen(
    listName: String,
    levelIndex: Int,
    sessionId: Long = 0L,
    onBack: () -> Unit,
    onGameComplete: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // الحصول على السياق الحالي وملف قوائم المستخدم
    val context = LocalContext.current
    val listsFile = remember { File(context.filesDir, "user_lists.json") }
    
    // استخراج لغات اللعبة من ملف البيانات
    val keys = remember(listName) {
        if (listsFile.exists()) {
            try {
                val jsonArray = JSONArray(listsFile.readText())
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    if (obj.getString("name").trim() == listName.trim()) {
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

    // تهيئة الـ ViewModel الخاص بلعبة التوصيل
    val viewModel: MatchingGameViewModel = viewModel(
        key = "$listName-$levelIndex-$sessionId",
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                val app = context.applicationContext as android.app.Application
                return MatchingGameViewModel(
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

    // مراقبة حالة اكتمال المستوى للانتقال للخطوة التالية
    LaunchedEffect(uiState.isLevelComplete) {
        if (uiState.isLevelComplete) {
            onGameComplete(uiState.starsEarned)
        }
    }

    // عرض محتوى اللعبة الرئيسي
    MatchingGameContent(
        uiState = uiState,
        levelIndex = levelIndex,
        onBack = onBack,
        onDragStart = { id, isFromWord, x, y -> viewModel.onDragStart(id, isFromWord, x, y) },
        onDragUpdate = { x, y -> viewModel.onDragUpdate(x, y) },
        onDragEnd = { targetId, isTargetWord -> viewModel.onDragEnd(targetId, isTargetWord) },
        onUseHint = { viewModel.useHint() },
        onReset = { viewModel.resetConnections() },
        modifier = modifier
    )
}

@Composable
fun MatchingGameContent(
    uiState: MatchingGameState,
    levelIndex: Int,
    onBack: () -> Unit = {},
    onDragStart: (Int, Boolean, Float, Float) -> Unit = { _, _, _, _ -> },
    onDragUpdate: (Float, Float) -> Unit = { _, _ -> },
    onDragEnd: (Int?, Boolean) -> Unit = { _, _ -> },
    onUseHint: () -> Unit = {},
    onReset: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.background
    
    val connectionColors = listOf(
        MaterialTheme.colorScheme.primary, BrandYellow, MaterialTheme.colorScheme.secondary,
        Color(0xFFEF4444), Color(0xFF3B82F6), Color(0xFF10B981),
        Color(0xFF8B5CF6), Color(0xFFF59E0B), Color(0xFFEC4899), Color(0xFF06B6D4)
    )

    // تخزين مواقع النقاط وإحداثيات البطاقات للرسم والتفاعل
    var containerCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val wordDotPositions = remember { mutableStateMapOf<Int, Offset>() }
    val meaningDotPositions = remember { mutableStateMapOf<Int, Offset>() }
    val wordCardCoords = remember { mutableStateMapOf<Int, LayoutCoordinates>() }
    val meaningCardCoords = remember { mutableStateMapOf<Int, LayoutCoordinates>() }

    // حساب نسبة التقدم في المستوى الحالي
    val matchedCount = uiState.words.count { it.isMatched }
    val totalCount = uiState.words.size
    val progress = if (totalCount > 0) matchedCount.toFloat() / totalCount else 0f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundColor)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // شريط العملات العلوي
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 13.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // عرض رصيد العملات داخل بطاقة صغيرة
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        GameCoinIcon(modifier = Modifier.size(20.dp))
                        Text(
                            text = uiState.coins.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            // قسم تعليمات اللعبة
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.game_matching_instruction),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }

            Spacer(modifier = Modifier.height(19.dp))

            // أسماء الأعمدة (المعاني والكلمات)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
            // أسماء الأعمدة (المعاني - العربية والكلمات - الإنجليزية)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.meanings_label), // العربية (الأكثر)
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                )
                Text(
                    text = stringResource(R.string.words_label), // الإنجليزية
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
            }

            Spacer(modifier = Modifier.height(13.dp))

            // منطقة التوصيل الرئيسية
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .onGloballyPositioned { containerCoordinates = it }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // عمود المعاني (جهة اليسار)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 16.dp)
                    ) {
                        uiState.meanings.forEach { meaning ->
                            MatchingCard(
                                text = meaning.text,
                                isMatched = meaning.isMatched,
                                isWrong = meaning.id in uiState.wrongConnectionIds,
                                isWord = false,
                                containerCoordinates = containerCoordinates,
                                onDotPositioned = { meaningDotPositions[meaning.id] = it },
                                onCardPositioned = { meaningCardCoords[meaning.id] = it },
                                onDragStart = { x, y -> onDragStart(meaning.id, false, x, y) },
                                onDragUpdate = onDragUpdate,
                                onDragEnd = { x, y ->
                                    val targetId = containerCoordinates?.let { container ->
                                        findTargetId(x, y, container, wordCardCoords)
                                    }
                                    onDragEnd(targetId, true)
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(0.8f))

                    // عمود الكلمات (جهة اليمين)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 16.dp)
                    ) {
                        uiState.words.forEach { word ->
                            MatchingCard(
                                text = word.text,
                                isMatched = word.isMatched,
                                isWrong = word.id in uiState.wrongConnectionIds,
                                isWord = true,
                                containerCoordinates = containerCoordinates,
                                onDotPositioned = { wordDotPositions[word.id] = it },
                                onCardPositioned = { wordCardCoords[word.id] = it },
                                onDragStart = { x, y -> onDragStart(word.id, true, x, y) },
                                onDragUpdate = onDragUpdate,
                                onDragEnd = { x, y ->
                                    val targetId = containerCoordinates?.let { container ->
                                        findTargetId(x, y, container, meaningCardCoords)
                                    }
                                    onDragEnd(targetId, false)
                                }
                            )
                        }
                    }
                }

                // رسم خطوط التوصيل بين الكلمات والمعاني
                Canvas(modifier = Modifier.matchParentSize()) {
                    val strokeWidth = 3.dp.toPx()
                    
                    // رسم الخطوط المكتملة
                    uiState.connections.forEach { conn ->
                        val start = meaningDotPositions[conn.meaningId]
                        val end = wordDotPositions[conn.wordId]
                        if (start != null && end != null) {
                            val isWrong = conn.wordId in uiState.wrongConnectionIds
                            val color = if (isWrong) Color(0xFFEF4444) else connectionColors[conn.colorIndex % connectionColors.size]
                            drawCurvedConnection(start, end, color, strokeWidth)
                        }
                    }

                    // رسم الخط أثناء عملية السحب
                    uiState.currentDrag?.let { drag ->
                        val start = if (drag.isFromWord) wordDotPositions[drag.fromId] else meaningDotPositions[drag.fromId]
                        if (start != null) {
                            drawCurvedConnection(
                                start,
                                Offset(drag.currentX, drag.currentY),
                                Color.Gray.copy(alpha = 0.4f),
                                strokeWidth,
                                isDashed = true
                            )
                        }
                    }
                }
            }

            // شريط المعلومات السفلي (المستوى، التقدم، الوقت)
            val timeText = remember(uiState.timeTakenSeconds) {
                val minutes = uiState.timeTakenSeconds / 60
                val seconds = uiState.timeTakenSeconds % 60
                String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                ),
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        InfoSection(
                            label = "",
                            value = levelIndex.toString(),
                            iconPosition = IconPosition.LEFT,
                            color = primaryColor
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.height(15.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        InfoSection(
                            label = "",
                            value = "$matchedCount / $totalCount",
                            iconPosition = IconPosition.LEFT,
                            color = primaryColor
                        )
                    }

                    VerticalDivider(
                        modifier = Modifier.height(15.dp),
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        InfoSection(
                            label = "",
                            value = timeText,
                            iconPosition = IconPosition.LEFT,
                            color = primaryColor
                        )
                    }
                }
            }
            // أزرار التحكم السفلية (إعادة التوصيل وتلميح)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // زر مسح جميع التوصيلات الحالية
                OutlinedButton(
                    onClick = onReset,
                    modifier = Modifier
                        .weight(1f)
                        .height(45.dp),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RestartIconSmall(color = primaryColor)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("إعادة التوصيل", color = primaryColor)
                    }
                }

                // زر الحصول على تلميح مقابل عملات
                Button(
                    onClick = onUseHint,
                    modifier = Modifier
                        .weight(1.2f)
                        .height(45.dp)
                        .shadow(4.dp, RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HintIconSmall(color = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تلميح", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun InfoSection(
    label: String,
    value: String,
    icon: (@Composable () -> Unit)? = null,
    iconPosition: IconPosition = IconPosition.LEFT,
    color: Color = Color.Unspecified
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (iconPosition == IconPosition.LEFT && icon != null) {
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                icon.invoke()
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Column(horizontalAlignment = Alignment.Start) {
            if (label.isNotBlank()) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = color,
                    fontSize = 14.sp
                )
            )
        }

        if (iconPosition == IconPosition.RIGHT && icon != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
                icon.invoke()
            }
        }
    }
}

enum class IconPosition { LEFT, RIGHT }

@Composable
fun LevelIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val radius = size.minDimension / 2
        
        // Target Circles
        drawCircle(color = color, radius = radius, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = color, radius = radius * 0.6f, style = Stroke(width = 2.dp.toPx()))
        drawCircle(color = color, radius = radius * 0.2f)
        
        // Arrow (Simple diagonal line with head)
        drawLine(
            color = color,
            start = Offset(center.x - radius * 0.4f, center.y + radius * 0.4f),
            end = Offset(center.x + radius * 0.8f, center.y - radius * 0.8f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        
        val arrowHeadPath = Path().apply {
            moveTo(center.x + radius * 0.5f, center.y - radius * 0.8f)
            lineTo(center.x + radius * 0.8f, center.y - radius * 0.8f)
            lineTo(center.x + radius * 0.8f, center.y - radius * 0.5f)
        }
        drawPath(arrowHeadPath, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun CheckmarkIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = color, style = Stroke(width = 2.dp.toPx()))
        val path = Path().apply {
            moveTo(size.width * 0.25f, size.height * 0.5f)
            lineTo(size.width * 0.45f, size.height * 0.7f)
            lineTo(size.width * 0.75f, size.height * 0.3f)
        }
        drawPath(path, color = color, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun ClockIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawCircle(color = color, style = Stroke(width = 2.dp.toPx()))
        drawLine(
            color = color,
            start = Offset(size.width / 2, size.height / 2),
            end = Offset(size.width / 2, size.height * 0.25f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(size.width / 2, size.height / 2),
            end = Offset(size.width * 0.7f, size.height / 2),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun ProgressIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = 2.dp.toPx()
        val dotRadius = 1.5.dp.toPx()
        
        for (i in 0..2) {
            val y = size.height * (0.25f + i * 0.25f)
            drawCircle(color = color, radius = dotRadius, center = Offset(dotRadius, y))
            drawLine(
                color = color,
                start = Offset(dotRadius * 3, y),
                end = Offset(size.width, y),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun InfoItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = color))
    }
}

@Composable
fun MatchingCard(
    text: String,
    isMatched: Boolean,
    isWrong: Boolean,
    isWord: Boolean,
    containerCoordinates: LayoutCoordinates?,
    onDotPositioned: (Offset) -> Unit,
    onCardPositioned: (LayoutCoordinates) -> Unit,
    onDragStart: (Float, Float) -> Unit,
    onDragUpdate: (Float, Float) -> Unit,
    onDragEnd: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val errorColor = Color(0xFFEF4444)
    
    // تغيير لون الحدود بناءً على حالة البطاقة (خطأ، مكتملة، أو عادية)
    val borderColor by animateColorAsState(
        when {
            isWrong -> errorColor
            isMatched -> primaryColor.copy(alpha = 0.5f)
            else -> Color.Transparent
        }, label = "border"
    )
    
    // تغيير لون الخلفية عند اكتمال التوصيل
    val cardBg by animateColorAsState(
        if (isMatched) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) else MaterialTheme.colorScheme.surface, label = "bg"
    )

    var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var dotCenterInContainer by remember { mutableStateOf(Offset.Zero) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(1.dp, if (borderColor == Color.Transparent) MaterialTheme.colorScheme.outline.copy(alpha = 0.1f) else borderColor),
        shadowElevation = if (isMatched) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .onGloballyPositioned {
                cardCoordinates = it
                onCardPositioned(it)
            }
            .pointerInput(Unit) {
                // معالجة إيماءات السحب للتوصيل
                var lastPosition = Offset.Zero
                detectDragGestures(
                    onDragStart = { _ ->
                        lastPosition = dotCenterInContainer
                        onDragStart(dotCenterInContainer.x, dotCenterInContainer.y)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        cardCoordinates?.let { coords ->
                            containerCoordinates?.let { container ->
                                val localToContainer = container.localPositionOf(coords, change.position)
                                lastPosition = localToContainer
                                onDragUpdate(localToContainer.x, localToContainer.y)
                            }
                        }
                    },
                    onDragEnd = { onDragEnd(lastPosition.x, lastPosition.y) },
                    onDragCancel = { onDragEnd(-1f, -1f) }
                )
            }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // عرض النص بحجم ثابت لضمان التناسق
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isMatched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    fontSize = 15.sp
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                textAlign = TextAlign.Center,
                maxLines = 1
            )

            // نقطة التوصيل (تظهر يميناً للمعاني ويساراً للكلمات)
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .align(if (isWord) Alignment.CenterStart else Alignment.CenterEnd)
                    .offset(x = if (isWord) (-6).dp else 6.dp)
                    .onGloballyPositioned {
                        containerCoordinates?.let { container ->
                            val center = container.localPositionOf(it, Offset(it.size.width / 2f, it.size.height / 2f))
                            dotCenterInContainer = center
                            onDotPositioned(center)
                        }
                    }
                    .background(if (isMatched) primaryColor else primaryColor.copy(alpha = 0.6f), CircleShape)
            )
        }
    }
}

@Composable
fun CoinIcon(color: Color, modifier: Modifier = Modifier) {
    GameCoinIcon(modifier = modifier)
}

fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCurvedConnection(
    start: Offset,
    end: Offset,
    color: Color,
    strokeWidth: Float,
    isDashed: Boolean = false
) {
    val path = Path().apply {
        moveTo(start.x, start.y)
        cubicTo(
            (start.x + end.x) / 2, start.y,
            (start.x + end.x) / 2, end.y,
            end.x, end.y
        )
    }
    val pathEffect = if (isDashed) PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f) else null
    drawPath(path, color, style = Stroke(width = strokeWidth, pathEffect = pathEffect, cap = StrokeCap.Round))
    
    // Draw Dots at ends
    drawCircle(color = color, radius = strokeWidth * 1.5f, center = start)
    drawCircle(color = color, radius = strokeWidth * 1.5f, center = end)
}

private fun findTargetId(x: Float, y: Float, container: LayoutCoordinates, cardCoords: Map<Int, LayoutCoordinates>): Int? {
    val point = Offset(x, y)
    return cardCoords.entries.find { (_, coords) ->
        if (!coords.isAttached) return@find false
        val bounds = container.localBoundingBoxOf(coords)
        bounds.contains(point)
    }?.key
}

@Preview(showBackground = true)
@Composable
fun MatchingGameScreenPreview() {
    GameForMyWordsTheme {
        MatchingGameContent(
            uiState = MatchingGameState(
                words = listOf(MatchingItem(0, 0, "Book"), MatchingItem(1, 1, "Apple")),
                meanings = listOf(MatchingItem(0, 0, "كتاب"), MatchingItem(1, 1, "تفاح")),
                coins = 120
            ),
            levelIndex = 3
        )
    }
}
