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
import androidx.compose.ui.draw.clip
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
 * A reusable Jetpack Compose component for selecting the learning language.
 * 
 * @param selectedLanguage The current selected language code ("EN_TO_AR" or "AR_TO_EN").
 * @param onLanguageSelected Callback invoked when a new language is selected.
 */
@Composable
fun LearningLanguageSection(
    selectedLanguage: String,
    onLanguageSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_globe),
                contentDescription = null,
                tint = BrandPurple,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "لغة التعلم",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF333333)
                )
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LanguageSelectableCard(
                text = "الإنجليزية ← العربية",
                isSelected = selectedLanguage == "EN_TO_AR",
                onClick = { onLanguageSelected("EN_TO_AR") },
                modifier = Modifier.weight(1f)
            )
            LanguageSelectableCard(
                text = "العربية ← الإنجليزية",
                isSelected = selectedLanguage == "AR_TO_EN",
                onClick = { onLanguageSelected("AR_TO_EN") },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LanguageSelectableCard(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .height(90.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) BrandPurpleSoft else Color.White
        ),
        border = BorderStroke(1.5.dp, if (isSelected) BrandPurple else Color(0xFFEEEEEE))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isSelected) BrandPurple else TextPrimary,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp
                ),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) BrandPurpleSoft else Color.Transparent)
                    .border(2.dp, if (isSelected) BrandPurple else Color.LightGray, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(BrandPurple)
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, locale = "ar")
@Composable
fun LearningLanguageSectionPreview() {
    GameForMyWordsTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            LearningLanguageSection(
                selectedLanguage = "EN_TO_AR",
                onLanguageSelected = {}
            )
        }
    }
}
