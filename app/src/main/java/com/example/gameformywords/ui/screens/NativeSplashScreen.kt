package com.example.gameformywords.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun NativeSplashScreen(onFinished: () -> Unit) {
    val scale = remember { Animatable(0f) }
    val alpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        // Logo and Text start IMMEDIATELY with refined easing
        launch {
            scale.animateTo(
                targetValue = 1.05f,
                animationSpec = tween(500, easing = FastOutSlowInEasing)
            )
            scale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        
        launch {
            alpha.animateTo(1f, animationSpec = tween(400, easing = LinearOutSlowInEasing))
        }

        launch {
            delay(150) // Slight stagger for text
            textAlpha.animateTo(1f, animationSpec = tween(500, easing = FastOutSlowInEasing))
        }

        // Reduced total duration for a snappier feel
        delay(2000)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF1A1A1A)), // Deep dark background
        contentAlignment = Alignment.Center
    ) {
        // Increased stars count to 20 for a richer "Magic" feel
        repeat(20) { index ->
            Box(modifier = Modifier.alpha(alpha.value)) {
                FloatingSparkle(index)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Logo Icon - Changed to BrandPurple
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(scale.value)
                    .alpha(alpha.value)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.game),
                    contentDescription = null,
                    modifier = Modifier.size(120.dp),
                    tint = BrandPurple
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // App Name Text
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Black,
                    color = Color.White,
                    fontSize = 36.sp,
                    letterSpacing = 1.sp
                ),
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .offset(y = (40 * (1 - textAlpha.value)).dp)
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Subtitle
            Text(
                text = "تعلم واستمتع",
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.White.copy(alpha = 0.7f),
                    fontWeight = FontWeight.Bold
                ),
                modifier = Modifier
                    .alpha(textAlpha.value)
                    .offset(y = (20 * (1 - textAlpha.value)).dp)
            )
        }
    }
}

@Composable
fun FloatingSparkle(index: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "sparkle")
    
    // Improved randomization for position and movement
    val xOffset = remember { Random.nextInt(-250, 250).dp }
    val yOffset = remember { Random.nextInt(-450, 450).dp }
    val duration = remember { Random.nextInt(2000, 4000) }
    // Reduced delay significantly so they start moving almost immediately
    val delay = remember { Random.nextInt(0, 500) }

    val animatedAlpha by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration / 2, easing = LinearOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(delay)
        ),
        label = "alpha"
    )
    
    val animatedScale by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
            initialStartOffset = StartOffset(delay)
        ),
        label = "scale"
    )

    val animatedRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(duration * 2, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
            initialStartOffset = StartOffset(delay)
        ),
        label = "rotation"
    )

    Box(
        modifier = Modifier
            .offset(x = xOffset, y = yOffset)
            .graphicsLayer(
                scaleX = animatedScale,
                scaleY = animatedScale,
                alpha = animatedAlpha,
                rotationZ = animatedRotation
            )
    ) {
        // Increased size of stars to be more prominent
        val starSize = if (index % 3 == 0) 32.dp else if (index % 2 == 0) 24.dp else 20.dp
        SparkleIconSplash(modifier = Modifier.size(starSize))
    }
}

@Composable
fun SparkleIconSplash(modifier: Modifier = Modifier, color: Color = Color.White) {
    Canvas(modifier = modifier) {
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
