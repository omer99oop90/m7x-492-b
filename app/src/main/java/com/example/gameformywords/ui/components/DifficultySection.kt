package com.example.gameformywords.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.BrandPurple
import com.example.gameformywords.ui.theme.BrandPurpleSoft
import com.example.gameformywords.ui.theme.GameForMyWordsTheme
import com.example.gameformywords.ui.theme.TextPrimary

/**
 * A reusable Jetpack Compose component for selecting the learning difficulty level.
 *
 * @param selectedDifficulty The current selected difficulty code ("BEGINNER", "INTERMEDIATE", or "ADVANCED").
 * @param onDifficultySelected Callback invoked when a new difficulty is selected.
 */
@Composable
fun DifficultySection(
    selectedDifficulty: String,
    onDifficultySelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "مستوى الصعوبة",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp) // 24px spacing approximately
        ) {
            // Right Card: Beginner (Selected in image)
            DifficultySelectableCard(
                text = "مبتدئ",
                isSelected = selectedDifficulty == "BEGINNER",
                onClick = { onDifficultySelected("BEGINNER") },
                iconColor = Color(0xFF4CAF50), // Green
                modifier = Modifier.weight(1f)
            )
            
            // Middle Card: Intermediate
            DifficultySelectableCard(
                text = "متوسط",
                isSelected = selectedDifficulty == "INTERMEDIATE",
                onClick = { onDifficultySelected("INTERMEDIATE") },
                iconColor = Color(0xFFFFC107), // Yellow
                modifier = Modifier.weight(1f)
            )
            
            // Left Card: Advanced
            DifficultySelectableCard(
                text = "متقدم",
                isSelected = selectedDifficulty == "ADVANCED",
                onClick = { onDifficultySelected("ADVANCED") },
                iconColor = Color(0xFFF44336), // Red
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DifficultySelectableCard(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    iconColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .aspectRatio(360f / 170f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp), // Radius 22px is approx 8dp
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (isSelected) 3.dp else 1.dp,
            color = if (isSelected) iconColor else MaterialTheme.colorScheme.outline
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Radio Button at Top-Right
            Box(
                modifier = Modifier
                    .padding(8.dp)
                    .size(20.dp)
                    .align(Alignment.TopStart) // Top-Right in RTL
                    .border(2.dp, if (isSelected) iconColor else MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(if (isSelected) iconColor else Color.Transparent, CircleShape)
                )
            }

            Column(
                modifier = Modifier.fillMaxSize().padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    modifier = Modifier.weight(1f).wrapContentHeight(Alignment.CenterVertically)
                )
                
                // Signal Icon at the bottom (Centered near the bottom)
                Row(
                    modifier = Modifier.height(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    repeat(4) { i ->
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .fillMaxHeight(0.35f + (i * 0.22f))
                                .background(iconColor, RoundedCornerShape(0.5.dp))
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, locale = "ar")
@Composable
fun DifficultySectionPreview() {
    GameForMyWordsTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            DifficultySection(
                selectedDifficulty = "BEGINNER",
                onDifficultySelected = {}
            )
        }
    }
}
