package com.example.gameformywords.ui.screens

import com.example.gameformywords.ui.theme.*
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import com.example.gameformywords.R

@Composable
fun GameCoinIcon(modifier: Modifier = Modifier) {
    Icon(
        painter = painterResource(id = R.drawable.ic_coins),
        contentDescription = "Coins",
        tint = Color.Unspecified,
        modifier = modifier,
    )
}

@Composable
fun HelperButton(
    icon: @Composable () -> Unit,
    label: String,
    cost: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
        modifier = modifier.height(68.dp),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = label, 
                    fontSize = 13.sp, 
                    fontWeight = FontWeight.Bold, 
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (cost != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        GameCoinIcon(modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = cost, 
                            fontSize = 14.sp, 
                            fontWeight = FontWeight.ExtraBold, 
                            color = BrandYellow
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(24.dp)) {
        val strokeWidth = 2.dp.toPx()
        // Circle part
        drawCircle(
            color = color,
            radius = size.width * 0.35f,
            center = Offset(size.width * 0.4f, size.height * 0.4f),
            style = Stroke(width = strokeWidth)
        )
        // Handle
        drawLine(
            color = color,
            start = Offset(size.width * 0.65f, size.height * 0.65f),
            end = Offset(size.width * 0.9f, size.height * 0.9f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun BackIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(24.dp)) {
        val path = Path().apply {
            moveTo(16.dp.toPx(), 6.dp.toPx())
            lineTo(10.dp.toPx(), 12.dp.toPx())
            lineTo(16.dp.toPx(), 18.dp.toPx())
        }
        drawPath(path, color = color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun HintIconSmall(
    color: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_hint),
        contentDescription = null,
        tint = color,
        modifier = modifier.size(20.dp)
    )
}

@Composable
fun RestartIconSmall(
    color: Color,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painterResource(id = R.drawable.ic_restart),
        contentDescription = null,
        tint = color,
        modifier = modifier.size(20.dp)
    )
}

@Composable
fun BottomActionButton(
    text: String,
    contentColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.Transparent,
    icon: @Composable (() -> Unit)? = null,
    isOutlined: Boolean = false,
    isPill: Boolean = false,
    badgeText: String? = null,
    borderColor: Color? = null,
    onClick: () -> Unit = {}
) {
    Box(modifier = modifier) {
        Button(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isPill) 54.dp else 48.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isOutlined) Color.Transparent else containerColor
            ),
            shape = if (isPill) RoundedCornerShape(27.dp) else RoundedCornerShape(14.dp),
            border = if (isOutlined) BorderStroke(1.dp, borderColor ?: Color.White.copy(alpha = 0.6f)) else null,
            contentPadding = PaddingValues(0.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    icon()
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = contentColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                )
            }
        }
        
        if (badgeText != null) {
            Surface(
                shape = CircleShape,
                color = BrandPurple,
                modifier = Modifier
                    .size(18.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
