package com.example.gameformywords.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.GameForMyWordsTheme
import kotlinx.coroutines.delay


@Composable
fun VictoryScreen2(
    listName: String,
    levelIndex: Int,
    totalLevels: Int,
    stars: Int,
    modifier: Modifier = Modifier,
    autoCycleEnabled: Boolean = false,
    onNextRound: () -> Unit = {},
    onExit: () -> Unit = {},
) {
    val isLastLevel = levelIndex >= totalLevels && totalLevels != -1
    val canGoNext = !isLastLevel || autoCycleEnabled

    LaunchedEffect(Unit) {
        if (autoCycleEnabled && canGoNext) {
            delay(4000)
            onNextRound()
        }
    }

    val isDark = isSystemInDarkTheme()
    val bgColor = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A1A3F),
                Color(0xFF0A0A1F),
                Color(0xFF050510)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                MaterialTheme.colorScheme.background
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        // Decorative Background Elements
        CelebrationBackground()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            // Badge / Level Info
            Surface(
                color = Color.White.copy(alpha = 0.1f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Text(
                    text = "$listName • ${stringResource(R.string.level_label, levelIndex)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Text(
                text = stringResource(R.string.excellent_label),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFFD700)
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Center Piece: Stars & Trophy
            VictoryCelebrationCard(stars = stars)

            Spacer(modifier = Modifier.height(32.dp))

            // Success Message
            Text(
                text = if (isLastLevel && !autoCycleEnabled) "تم إكمال القائمة بالكامل!" else stringResource(R.string.well_done),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = if (isLastLevel && !autoCycleEnabled) "أحسنت! لقد تعلمت جميع الكلمات." else stringResource(R.string.completed_words_msg),
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.weight(1f))

            // Action Buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Primary Action: Next Level
                Button(
                    onClick = { if (canGoNext) onNextRound() },
                    enabled = canGoNext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isDark) Color.White else MaterialTheme.colorScheme.surface,
                        contentColor = if (isDark) Color(0xFF1A1A3F) else MaterialTheme.colorScheme.primary,
                        disabledContainerColor = Color.White.copy(alpha = 0.1f),
                        disabledContentColor = Color.White.copy(alpha = 0.3f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 2.dp
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (autoCycleEnabled) "الانتقال للعبة التالية..." else if (isLastLevel) "انتهت جميع المراحل" else stringResource(R.string.next_button_text),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        )
                        
                        if (canGoNext) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.rotate(180f)) {
                                BackIcon(
                                    color = if (isDark) Color(0xFF1A1A3F) else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Secondary Action: Exit
                TextButton(
                    onClick = onExit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = stringResource(R.string.exit_button_text),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.6f)
                        )
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
fun VictoryCelebrationCard(stars: Int, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(280.dp)
            .drawWithContent {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFD700).copy(alpha = 0.15f), Color.Transparent)
                    ),
                    radius = size.minDimension / 1.5f
                )
                drawContent()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Stars in an arc
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                repeat(3) { index ->
                    val isEarned = index < stars
                    val size = if (index == 1) 80.dp else 60.dp
                    val offset = if (index == 1) (-20).dp else 0.dp
                    
                    ModernStar(
                        isEarned = isEarned,
                        modifier = Modifier
                            .size(size)
                            .offset(y = offset)
                    )
                }
            }
            
            // Minimalist Trophy Base
            Box(
                modifier = Modifier
                    .width(140.dp)
                    .height(8.dp)
                    .background(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color(0xFFFFD700).copy(alpha = 0.4f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }
    }
}

@Composable
fun ModernStar(isEarned: Boolean, modifier: Modifier = Modifier) {
    val color = if (isEarned) Color(0xFFFFD700) else Color.White.copy(alpha = 0.15f)
    val glowColor = if (isEarned) Color(0xFFFFD700).copy(alpha = 0.4f) else Color.Transparent
    
    Canvas(modifier = modifier) {
        val path = Path().apply {
            val centerX = size.width / 2
            val centerY = size.height / 2
            val outerRadius = size.width / 2
            val innerRadius = outerRadius * 0.45f
            
            for (i in 0 until 5) {
                val angle = (i * 72 - 90) * (Math.PI / 180).toFloat()
                val outerX = centerX + outerRadius * kotlin.math.cos(angle)
                val outerY = centerY + outerRadius * kotlin.math.sin(angle)
                
                if (i == 0) moveTo(outerX, outerY) else lineTo(outerX, outerY)
                
                val innerAngle = (i * 72 - 90 + 36) * (Math.PI / 180).toFloat()
                val innerX = centerX + innerRadius * kotlin.math.cos(innerAngle)
                val innerY = centerY + innerRadius * kotlin.math.sin(innerAngle)
                lineTo(innerX, innerY)
            }
            close()
        }
        
        if (isEarned) {
            drawPath(
                path = path,
                color = glowColor,
                style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
        
        drawPath(
            path = path,
            brush = if (isEarned) {
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFFE57F), Color(0xFFFFD700), Color(0xFFFFA000))
                )
            } else {
                SolidColor(color)
            }
        )
    }
}

@Composable
fun CelebrationBackground() {
    val infiniteTransition = rememberInfiniteTransition(label = "background")
    
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Glowing Orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF6C63FF).copy(alpha = 0.1f), Color.Transparent)
                ),
                radius = 300.dp.toPx() * pulseScale,
                center = androidx.compose.ui.geometry.Offset(size.width * 0.1f, size.height * 0.2f)
            )
            
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFD700).copy(alpha = 0.05f), Color.Transparent)
                ),
                radius = 200.dp.toPx() * (2f - pulseScale),
                center = androidx.compose.ui.geometry.Offset(size.width * 0.9f, size.height * 0.7f)
            )
        }
        
        // Stars/Confetti
        repeat(20) { index ->
            ConfettiPiece(
                index = index,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

@Composable
fun ConfettiPiece(index: Int, modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "confetti")
    val durationMillis = remember(index) { (3000..6000).random() }
    val delayMillis = remember(index) { (0..5000).random() }
    val pieceSize = remember(index) { (4..8).random().dp }

    val yPos by infiniteTransition.animateFloat(
        initialValue = -100f,
        targetValue = 2000f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = durationMillis,
                delayMillis = delayMillis,
                easing = LinearEasing
            )
        ),
        label = "yPos"
    )
    
    val xOffset = ((index * 50) % 400 - 200).dp
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing)
        ),
        label = "rotation"
    )

    Box(
        modifier = modifier
            .offset(x = xOffset, y = yPos.dp)
            .rotate(rotation)
            .size(pieceSize)
            .background(
                color = when (index % 3) {
                    0 -> Color(0xFFFFD700)
                    1 -> Color(0xFF6C63FF)
                    else -> Color.White
                },
                shape = if (index % 2 == 0) CircleShape else RoundedCornerShape(1.dp)
            )
    )
}

// Extension to rotate box
private fun Modifier.rotate(degrees: Float) = graphicsLayer(rotationZ = degrees)

@Preview(showBackground = true)
@Composable
fun VictoryScreen2Preview() {
    GameForMyWordsTheme {
        VictoryScreen2(
            listName = "قائمة الحيوانات",
            levelIndex = 1,
            totalLevels = 5,
            stars = 3
        )
    }
}
