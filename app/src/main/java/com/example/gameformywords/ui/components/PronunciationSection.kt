package com.example.gameformywords.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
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
import com.example.gameformywords.ui.theme.GameForMyWordsTheme

/**
 * A reusable Jetpack Compose component for pronunciation settings.
 *
 * @param pronounceAfterCorrect Whether to pronounce the word after a correct answer.
 * @param onPronounceAfterCorrectChange Callback for changing the "after correct" setting.
 * @param pronounceBeforeQuestion Whether to pronounce the word when the question starts.
 * @param onPronounceBeforeQuestionChange Callback for changing the "before question" setting.
 */
@Composable
fun PronunciationSection(
    pronounceAfterCorrect: Boolean,
    onPronounceAfterCorrectChange: (Boolean) -> Unit,
    pronounceBeforeQuestion: Boolean,
    onPronounceBeforeQuestionChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "النطق",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)) {
                PronunciationSwitchOption(
                    text = "تشغيل نطق الكلمة عند الإجابة الصحيحة",
                    checked = pronounceAfterCorrect,
                    onCheckedChange = onPronounceAfterCorrectChange,
                    description = if (pronounceAfterCorrect)
                        "تعزيز التعلم السمعي: سيقوم التطبيق فوراً بنطق الكلمة الإنجليزية عند الإجابة الصحيحة لربط الكلمة المكتوبة بنطقها تلقائياً."
                    else
                        "خيار مفضل للأماكن الهادئة؛ سيتوقف نطق الكلمات تلقائياً وسيكتفي التطبيق بصوت النجاح القصير وعلامة النجاح."
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp), color = MaterialTheme.colorScheme.outlineVariant)
                PronunciationSwitchOption(
                    text = "تشغيل النطق عند بدء السؤال",
                    checked = pronounceBeforeQuestion,
                    onCheckedChange = onPronounceBeforeQuestionChange
                )
            }
        }
    }
}

@Composable
private fun PronunciationSwitchOption(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    description: String? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium
                ),
                textAlign = TextAlign.Start
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = BrandPurple,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = MaterialTheme.colorScheme.outline,
                    uncheckedBorderColor = Color.Transparent
                )
            )
        }
        
        if (description != null) {
            Text(
                text = description,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Normal
                ),
                modifier = Modifier.padding(top = 2.dp, end = 48.dp)
            )
        }
    }
}

@Preview(showBackground = true, locale = "ar")
@Composable
fun PronunciationSectionPreview() {
    GameForMyWordsTheme {
        Box(modifier = Modifier.padding(16.dp)) {
            PronunciationSection(
                pronounceAfterCorrect = true,
                onPronounceAfterCorrectChange = {},
                pronounceBeforeQuestion = false,
                onPronounceBeforeQuestionChange = {}
            )
        }
    }
}
