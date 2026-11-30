package com.example.gameformywords.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gameformywords.R
import com.example.gameformywords.ui.theme.BrandPurple

@Composable
fun BottomNavigationBar(
    modifier: Modifier = Modifier,
    onListsClick: () -> Unit,
    onStatsClick: () -> Unit,
    onProfileClick: () -> Unit,
    selectedIndex: Int = 0,
) {
    // Force RTL for Arabic layout
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .height(76.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline, thickness = 1.dp)
                
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NavItem(
                        label = stringResource(R.string.nav_lists),
                        isSelected = selectedIndex == 0,
                        onClick = onListsClick,
                        modifier = Modifier.weight(1f),
                        icon = { ListsGridIcon(color = it, modifier = Modifier.size(24.dp)) }
                    )
                    
                    NavItem(
                        label = stringResource(R.string.nav_stats),
                        isSelected = selectedIndex == 1,
                        onClick = onStatsClick,
                        modifier = Modifier.weight(1f),
                        icon = { ListsStatsIcon(color = it, modifier = Modifier.size(24.dp)) }
                    )
                    
                    NavItem(
                        label = stringResource(R.string.nav_profile),
                        isSelected = selectedIndex == 2,
                        onClick = onProfileClick,
                        modifier = Modifier.weight(1f),
                        icon = { ListsProfileIcon(color = it, modifier = Modifier.size(24.dp)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: @Composable (Color) -> Unit,
) {
    val contentColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        icon(contentColor)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            letterSpacing = 0.sp
        )
    }
}
