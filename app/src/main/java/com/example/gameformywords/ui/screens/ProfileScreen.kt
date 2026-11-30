package com.example.gameformywords.ui.screens

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gameformywords.R
import com.example.gameformywords.data.models.LearningPreferences
import com.example.gameformywords.data.models.LockScreenGamePreferences
import com.example.gameformywords.data.models.NotificationPreferences
import com.example.gameformywords.data.notifications.LockScreenGameService
import com.example.gameformywords.ui.components.DifficultySection
import com.example.gameformywords.ui.components.PronunciationSection
import com.example.gameformywords.ui.components.SoundSection
import com.example.gameformywords.ui.theme.*
import com.example.gameformywords.ui.utils.LevelStorageHelper
import com.example.gameformywords.ui.utils.LockScreenManager
import com.example.gameformywords.ui.viewmodels.ProfileViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun ProfileScreen(
    onListsClick: () -> Unit = {},
    onStatsClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    
    // In Preview mode, we use dummy data to avoid ClassNotFound/Repository initialization issues
    if (isPreview) {
        ProfileScreenContent(
            learningPreferences = LearningPreferences(),
            notificationPreferences = NotificationPreferences(),
            lockScreenPreferences = LockScreenGamePreferences(),
            darkMode = false,
            updateDarkMode = {},
            updateLearningPreferences = {},
            updateNotificationPreferences = {},
            updateLockScreenPreferences = {},
            onListsClick = onListsClick,
            onStatsClick = onStatsClick
        )
    } else {
        val viewModel = remember { ProfileViewModel.create(context) }
        val learningPreferences by viewModel.learningPreferences.collectAsStateWithLifecycle()
        val notificationPreferences by viewModel.notificationPreferences.collectAsStateWithLifecycle()
        val lockScreenPreferences by viewModel.lockScreenPreferences.collectAsStateWithLifecycle()
        val darkMode by viewModel.darkMode.collectAsStateWithLifecycle()

        ProfileScreenContent(
            learningPreferences = learningPreferences,
            notificationPreferences = notificationPreferences,
            lockScreenPreferences = lockScreenPreferences,
            darkMode = darkMode,
            updateDarkMode = { viewModel.updateDarkMode(it) },
            updateLearningPreferences = { viewModel.updateLearningPreferences(it) },
            updateNotificationPreferences = { viewModel.updateNotificationPreferences(it) },
            updateLockScreenPreferences = { updated ->
                viewModel.updateLockScreenPreferences(updated)
                LockScreenGameService.syncServiceState(context, updated.enabled)
            },
            onListsClick = onListsClick,
            onStatsClick = onStatsClick
        )
    }
}

@Composable
fun ProfileScreenContent(
    learningPreferences: LearningPreferences,
    notificationPreferences: NotificationPreferences,
    lockScreenPreferences: LockScreenGamePreferences,
    darkMode: Boolean,
    updateDarkMode: (Boolean) -> Unit,
    updateLearningPreferences: (LearningPreferences) -> Unit,
    updateNotificationPreferences: (NotificationPreferences) -> Unit,
    updateLockScreenPreferences: (LockScreenGamePreferences) -> Unit,
    onListsClick: () -> Unit,
    onStatsClick: () -> Unit
) {
    val context = LocalContext.current
    var showEditProfile by remember { mutableStateOf(false) }
    var showLearningPreferences by remember { mutableStateOf(false) }
    var showNotificationSettings by remember { mutableStateOf(false) }
    var showLockScreenSettings by remember { mutableStateOf(false) }
    var userName by remember { mutableStateOf("مستكشف الكلمات") }
    var userEmail by remember { mutableStateOf("explorer@words.com") }

    Scaffold(
        bottomBar = {
            BottomNavigationBar(
                onListsClick = onListsClick,
                onStatsClick = onStatsClick,
                onProfileClick = {},
                selectedIndex = 2
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                ProfileHeaderProfessional(userName, onEditClick = { showEditProfile = true })
            }

            item {
                SectionHeader("إعدادات الحساب")
                ProfileMenuSectionProfessional(
                    items = listOf(
                        ProfileMenuItemData(
                            R.drawable.ic_settings_gear,
                            "تفضيلات التعلم",
                            "اللغة، مستوى الصعوبة، الأهداف",
                            onClick = { showLearningPreferences = true }
                        ),
                        ProfileMenuItemData(
                            R.drawable.ic_bell,
                            "التنبيهات",
                            "إدارة الإشعارات اليومية",
                            onClick = { showNotificationSettings = true }
                        ),
                        ProfileMenuItemData(
                            R.drawable.ic_lock,
                            "لعبة شاشة القفل",
                            if (lockScreenPreferences.enabled) {
                                val lsStats = LockScreenManager.getStats(context)
                                "مفعّلة • هذا الأسبوع: ${lsStats.weeklyWordsCount} كلمة"
                            } else {
                                "معطّلة • سؤال سريع عند فتح الشاشة"
                            },
                            onClick = { showLockScreenSettings = true }
                        )
                    )
                )
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))
                DarkModeToggleCard(
                    darkMode = darkMode,
                    onDarkModeChange = updateDarkMode
                )
            }

            item {
                SectionHeader("المجتمع والدعم")
                ProfileMenuSectionProfessional(
                    items = listOf(
                        ProfileMenuItemData(R.drawable.ic_star_outline, "أوسمة الإنجاز", "شاهد الأوسمة التي حصلت عليها"),
                        ProfileMenuItemData(R.drawable.ic_share, "دعوة الأصدقاء", "شارك المتعة واكسب نقاطاً إضافية"),
                        ProfileMenuItemData(R.drawable.ic_email, "تواصل معنا", "الدعم الفني والاقتراحات")
                    )
                )
            }

            item {
                Spacer(modifier = Modifier.height(32.dp))
                LogoutButtonProfessional()
                
                Column(
                    modifier = Modifier.padding(top = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "صنع بكل حب لمحبي الكلمات",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                    )
                    Text(
                        text = "الإصدار 1.2.0",
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            currentName = userName,
            currentEmail = userEmail,
            onDismiss = { showEditProfile = false },
            onSave = { name, email ->
                userName = name
                userEmail = email
                showEditProfile = false
            }
        )
    }

    if (showLearningPreferences) {
        LearningPreferencesBottomSheet(
            initialPreferences = learningPreferences,
            onDismiss = { showLearningPreferences = false },
            onSave = { updatedPrefs ->
                updateLearningPreferences(updatedPrefs)
            }
        )
    }

    if (showNotificationSettings) {
        NotificationSettingsBottomSheet(
            initialPreferences = notificationPreferences,
            onDismiss = { showNotificationSettings = false },
            onSave = { updatedPrefs ->
                updateNotificationPreferences(updatedPrefs)
            }
        )
    }

    if (showLockScreenSettings) {
        LockScreenGameBottomSheet(
            initialPreferences = lockScreenPreferences,
            onDismiss = { showLockScreenSettings = false },
            onSave = { updatedPrefs ->
                updateLockScreenPreferences(updatedPrefs)
            }
        )
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 32.dp, top = 24.dp, bottom = 8.dp),
        style = MaterialTheme.typography.labelLarge.copy(
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 0.5.sp
        ),
        textAlign = TextAlign.Start
    )
}

data class ProfileMenuItemData(
    val iconRes: Int,
    val title: String,
    val subtitle: String,
    val onClick: () -> Unit = {}
)

@Composable
fun ProfileHeaderProfessional(name: String, onEditClick: () -> Unit) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Profile Image Container with Edit Button
        Box(
            contentAlignment = Alignment.BottomEnd
        ) {
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_person_placeholder),
                        contentDescription = null,
                        modifier = Modifier.size(70.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
            
            // Professional Edit Button
            Surface(
                onClick = onEditClick,
                modifier = Modifier
                    .size(36.dp)
                    .offset(x = if (isRtl) 4.dp else (-4).dp, y = (-4).dp),
                shape = CircleShape,
                color = BrandYellow,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_edit_pencil),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = Color.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        
        // Rank Badge
        Surface(
            color = BrandYellow,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Text(
                text = "خبير لغوي",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            )
        }

        Text(
            text = name,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary
            )
        )
    }
}


@Composable
fun ProfileMenuSectionProfessional(items: List<ProfileMenuItemData>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(4.dp)) {
            items.forEachIndexed { index, item ->
                ProfileMenuItemProfessional(item)
                if (index < items.size - 1) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 24.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        thickness = 1.dp
                    )
                }
            }
        }
    }
}

@Composable
fun ProfileMenuItemProfessional(item: ProfileMenuItemData) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { item.onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(painterResource(id = item.iconRes), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        }
        
        Spacer(modifier = Modifier.width(16.dp))
        
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            )
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
        }
        
        Icon(
            painter = painterResource(id = R.drawable.ic_arrow_back),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun LogoutButtonProfessional() {
    val isDark = isSystemInDarkTheme()
    Surface(
        onClick = { /* Logout Logic */ },
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
            .height(56.dp),
        shape = RoundedCornerShape(20.dp),
        color = if (isDark) Color(0xFF2D1614) else Color(0xFFFFF1F0),
        border = BorderStroke(1.dp, if (isDark) Color(0xFF4D2622) else Color(0xFFFFDAD8))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                painterResource(id = R.drawable.ic_logout),
                null,
                tint = if (isDark) Color(0xFFFF897D) else Color(0xFFD32F2F),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                "تسجيل الخروج",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isDark) Color(0xFFFF897D) else Color(0xFFD32F2F)
                )
            )
        }
    }
}

@Composable
fun EditProfileDialog(
    currentName: String,
    currentEmail: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var email by remember { mutableStateOf(currentEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل الملف الشخصي", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("الاسم") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("البريد الإلكتروني") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedLabelColor = MaterialTheme.colorScheme.primary,
                        cursorColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, email) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp)
    )
}

@Composable
fun LearningPreferencesBottomSheet(
    initialPreferences: LearningPreferences,
    onDismiss: () -> Unit,
    onSave: (LearningPreferences) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isVisible by remember { mutableStateOf(false) }

    fun handleDismiss() {
        scope.launch {
            isVisible = false
            delay(250)
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    Dialog(
        onDismissRequest = { handleDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { handleDismiss() }
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.75f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { }
                            .navigationBarsPadding(),
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 16.dp
                    ) {
                        key(initialPreferences) {
                            LearningPreferencesContent(
                                initialPreferences = initialPreferences,
                                onSave = { updatedPrefs ->
                                    onSave(updatedPrefs)
                                },
                                onCancel = { handleDismiss() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LearningPreferencesContent(
    initialPreferences: LearningPreferences,
    onSave: (LearningPreferences) -> Unit,
    onCancel: () -> Unit = {}
) {
    var selectedDifficulty by rememberSaveable { mutableStateOf(initialPreferences.selectedDifficulty) }
    var pronounceOnCorrect by rememberSaveable { mutableStateOf(initialPreferences.pronounceOnCorrect) }
    var pronounceOnStart by rememberSaveable { mutableStateOf(initialPreferences.pronounceOnStart) }
    var soundEnabled by rememberSaveable { mutableStateOf(initialPreferences.soundEnabled) }
    var volume by rememberSaveable { mutableFloatStateOf(initialPreferences.volume) }

    Column(modifier = Modifier.fillMaxSize()) {
        HeaderSection(title = "تفضيلات التعلم", onCancel = onCancel)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            DifficultySection(
                selectedDifficulty = selectedDifficulty,
                onDifficultySelected = { 
                    selectedDifficulty = it
                    onSave(
                        LearningPreferences(
                            selectedLanguage = initialPreferences.selectedLanguage,
                            selectedDifficulty = it,
                            pronounceOnCorrect = pronounceOnCorrect,
                            pronounceOnStart = pronounceOnStart,
                            soundEnabled = soundEnabled,
                            volume = volume
                        )
                    )
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            PronunciationSection(
                pronounceAfterCorrect = pronounceOnCorrect,
                onPronounceAfterCorrectChange = { 
                    pronounceOnCorrect = it
                    onSave(
                        LearningPreferences(
                            selectedLanguage = initialPreferences.selectedLanguage,
                            selectedDifficulty = selectedDifficulty,
                            pronounceOnCorrect = it,
                            pronounceOnStart = pronounceOnStart,
                            soundEnabled = soundEnabled,
                            volume = volume
                        )
                    )
                },
                pronounceBeforeQuestion = pronounceOnStart,
                onPronounceBeforeQuestionChange = { 
                    pronounceOnStart = it
                    onSave(
                        LearningPreferences(
                            selectedLanguage = initialPreferences.selectedLanguage,
                            selectedDifficulty = selectedDifficulty,
                            pronounceOnCorrect = pronounceOnCorrect,
                            pronounceOnStart = it,
                            soundEnabled = soundEnabled,
                            volume = volume
                        )
                    )
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            SoundSection(
                soundEnabled = soundEnabled,
                onSoundEnabledChange = { 
                    soundEnabled = it
                    onSave(
                        LearningPreferences(
                            selectedLanguage = initialPreferences.selectedLanguage,
                            selectedDifficulty = selectedDifficulty,
                            pronounceOnCorrect = pronounceOnCorrect,
                            pronounceOnStart = pronounceOnStart,
                            soundEnabled = it,
                            volume = volume
                        )
                    )
                },
                volume = volume,
                onVolumeChange = { 
                    volume = it
                    onSave(
                        LearningPreferences(
                            selectedLanguage = initialPreferences.selectedLanguage,
                            selectedDifficulty = selectedDifficulty,
                            pronounceOnCorrect = pronounceOnCorrect,
                            pronounceOnStart = pronounceOnStart,
                            soundEnabled = soundEnabled,
                            volume = it
                        )
                    )
                }
            )
            
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun HeaderSection(title: String, onCancel: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                fontSize = 22.sp
            )
        )
        
        IconButton(
            onClick = onCancel,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_back),
                contentDescription = "رجوع",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
fun NotificationSettingsBottomSheet(
    initialPreferences: NotificationPreferences,
    onDismiss: () -> Unit,
    onSave: (NotificationPreferences) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isVisible by remember { mutableStateOf(false) }

    fun handleDismiss() {
        scope.launch {
            isVisible = false
            delay(250)
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    Dialog(
        onDismissRequest = { handleDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { handleDismiss() }
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.9f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { /* Prevent clicks from reaching the background Box */ }
                            )
                            .navigationBarsPadding(),
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 16.dp
                    ) {
                        key(initialPreferences) {
                            NotificationSettingsContent(
                                initialPreferences = initialPreferences,
                                onSave = { updatedPrefs ->
                                    onSave(updatedPrefs)
                                },
                                onCancel = { handleDismiss() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsContent(
    initialPreferences: NotificationPreferences,
    onSave: (NotificationPreferences) -> Unit,
    onCancel: () -> Unit
) {
    var enabled by remember { mutableStateOf(initialPreferences.enabled) }
    var reminderTime by remember { mutableStateOf(initialPreferences.reminderTime) }
    var selectedDays by remember { mutableStateOf(initialPreferences.reminderDays) }
    var inactivityDays by remember { mutableIntStateOf(initialPreferences.inactivityDays) }
    var goalReminderEnabled by remember { mutableStateOf(initialPreferences.goalReminderEnabled) }
    var soundEnabled by remember { mutableStateOf(initialPreferences.soundEnabled) }
    
    var showTimePicker by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        // Drag Handle
        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .size(40.dp, 4.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), CircleShape)
                .align(Alignment.CenterHorizontally)
        )

        HeaderSection(title = "التنبيهات", onCancel = onCancel)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
        ) {
            // Notification Toggle Card
            NotificationToggleItem(
                title = "تفعيل الإشعارات",
                subtitle = "استقبال التذكيرات والإشعارات",
                icon = R.drawable.ic_bell,
                checked = enabled,
                onCheckedChange = { 
                    enabled = it
                    onSave(NotificationPreferences(it, reminderTime, selectedDays, inactivityDays, goalReminderEnabled, soundEnabled))
                }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Daily Reminder Time
            Text(
                text = "وقت التذكير اليومي",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                onClick = { showTimePicker = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = reminderTime, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Reminder Days
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "أيام التذكير",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            val days = listOf("السبت", "الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                days.forEach { day ->
                    val isSelected = selectedDays.contains(day)
                    DayChip(day = day, isSelected = isSelected, onClick = {
                        val newDays = if (isSelected) selectedDays - day else selectedDays + day
                        selectedDays = newDays
                        onSave(NotificationPreferences(enabled, reminderTime, newDays, inactivityDays, goalReminderEnabled, soundEnabled))
                    }, modifier = Modifier.weight(1f))
                }
            }
            
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "تحديد الكل",
                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold),
                    modifier = Modifier.clickable { 
                        selectedDays = days
                        onSave(NotificationPreferences(enabled, reminderTime, days, inactivityDays, goalReminderEnabled, soundEnabled))
                    }
                )
                Text(
                    text = "إلغاء تحديد الكل",
                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant),
                    modifier = Modifier.clickable { 
                        selectedDays = emptyList()
                        onSave(NotificationPreferences(enabled, reminderTime, emptyList(), inactivityDays, goalReminderEnabled, soundEnabled))
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Inactivity Reminder
            Text(
                text = "تذكير إذا لم أتعلم لمدة",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { 
                        val newDays = inactivityDays + 1
                        inactivityDays = newDays
                        onSave(NotificationPreferences(enabled, reminderTime, selectedDays, newDays, goalReminderEnabled, soundEnabled))
                    }, modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_add),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(text = "$inactivityDays أيام", modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    IconButton(onClick = { 
                        if (inactivityDays > 1) {
                            val newDays = inactivityDays - 1
                            inactivityDays = newDays
                            onSave(NotificationPreferences(enabled, reminderTime, selectedDays, newDays, goalReminderEnabled, soundEnabled))
                        }
                    }, modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape)) {
                        Text("-", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Sound Toggle
            NotificationToggleItem(
                title = "تشغيل صوت الإشعارات",
                subtitle = "تشغيل صوت عند وصول الإشعار",
                icon = R.drawable.ic_speaker,
                checked = soundEnabled,
                onCheckedChange = { 
                    soundEnabled = it
                    onSave(NotificationPreferences(enabled, reminderTime, selectedDays, inactivityDays, goalReminderEnabled, it))
                }
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showTimePicker) {
        val timeParts = reminderTime.trim().split(" ")
        val clockParts = timeParts.getOrNull(0)?.split(":") ?: emptyList()
        var initialHour = clockParts.getOrNull(0)?.toIntOrNull() ?: 8
        val initialMinute = (clockParts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        val isPm = if (timeParts.size > 1) timeParts[1].contains("مساءً") else false
        
        if (isPm && initialHour < 12) initialHour += 12
        if (!isPm && initialHour == 12) initialHour = 0
        initialHour = initialHour.coerceIn(0, 23)

        TimePickerDialog(
            initialHour = initialHour,
            initialMinute = initialMinute,
            onDismiss = { showTimePicker = false },
            onTimeSelected = { hour, minute ->
                val amPm = if (hour >= 12) "مساءً" else "صباحاً"
                val displayHour = when {
                    hour == 0 -> 12
                    hour > 12 -> hour - 12
                    else -> hour
                }
                val formattedTime = String.format(Locale.US, "%02d:%02d %s", displayHour, minute, amPm)
                reminderTime = formattedTime
                onSave(NotificationPreferences(enabled, formattedTime, selectedDays, inactivityDays, goalReminderEnabled, soundEnabled))
                showTimePicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onTimeSelected: (Int, Int) -> Unit
) {
    val timePickerState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = false
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = { onTimeSelected(timePickerState.hour, timePickerState.minute) }) {
                Text("تم", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        text = {
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                TimePicker(
                    state = timePickerState,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = MaterialTheme.colorScheme.surfaceVariant,
                        selectorColor = MaterialTheme.colorScheme.primary,
                        periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        periodSelectorSelectedContentColor = MaterialTheme.colorScheme.primary,
                        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.primary
                    )
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(28.dp)
    )
}

@Composable
fun NotificationToggleItem(
    title: String,
    subtitle: String,
    icon: Int?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CustomModernSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface))
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Box(modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                if (icon != null) {
                    Icon(painterResource(id = icon), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                } else {
                    // Target icon representation
                    Box(modifier = Modifier.size(20.dp).border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                        Box(modifier = Modifier.size(10.dp).border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape), contentAlignment = Alignment.Center) {
                            Box(modifier = Modifier.size(4.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomModernSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "thumbOffset"
    )

    val trackColor by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
        label = "trackColor"
    )

    Box(
        modifier = Modifier
            .width(52.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable { onCheckedChange(!checked) }
            .padding(2.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(26.dp)
                .shadow(elevation = 2.dp, shape = CircleShape)
                .background(Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = checked,
                transitionSpec = {
                    fadeIn() + scaleIn() togetherWith fadeOut() + scaleOut()
                },
                label = "iconTransition"
            ) { isChecked ->
                Icon(
                    imageVector = if (isChecked) Icons.Default.Check else Icons.Default.Close,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                )
            }
        }
    }
}

@Composable
fun DayChip(day: String, isSelected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(2.dp)
        ) {
            Text(
                text = day,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontSize = 11.sp
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .background(if (isSelected) Color.White.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                    .border(1.dp, if (isSelected) Color.White else MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    // Small checkmark representation
                    Box(
                        modifier = Modifier
                            .size(8.dp, 4.dp)
                            .rotate(-45f)
                            .border(width = 1.5.dp, color = Color.White, shape = RoundedCornerShape(bottomStart = 1.dp))
                    )
                }
            }
        }
    }
}


@Composable
fun DarkModeToggleCard(
    darkMode: Boolean,
    onDarkModeChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .clickable { onDarkModeChange(!darkMode) }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        MaterialTheme.colorScheme.primaryContainer,
                        RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = if (darkMode) R.drawable.ic_moon else R.drawable.ic_sun),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (darkMode) "الوضع الليلي" else "الوضع النهاري",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Text(
                    text = if (darkMode) "تبديل إلى المظهر الفاتح" else "تبديل إلى المظهر الداكن",
                    style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
            
            CustomModernSwitch(
                checked = darkMode,
                onCheckedChange = onDarkModeChange
            )
        }
    }
}

@Composable
fun LockScreenGameBottomSheet(
    initialPreferences: LockScreenGamePreferences,
    onDismiss: () -> Unit,
    onSave: (LockScreenGamePreferences) -> Unit
) {
    val scope = rememberCoroutineScope()
    var isVisible by remember { mutableStateOf(false) }

    fun handleDismiss() {
        scope.launch {
            isVisible = false
            delay(250)
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        isVisible = true
    }

    Dialog(
        onDismissRequest = { handleDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { handleDismiss() }
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                AnimatedVisibility(
                    visible = isVisible,
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(0.85f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { }
                            )
                            .navigationBarsPadding(),
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp,
                        shadowElevation = 16.dp
                    ) {
                        key(initialPreferences) {
                            LockScreenGameSettingsContent(
                                initialPreferences = initialPreferences,
                                onSave = onSave,
                                onCancel = { handleDismiss() }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LockScreenGameSettingsContent(
    initialPreferences: LockScreenGamePreferences,
    onSave: (LockScreenGamePreferences) -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var enabled by remember { mutableStateOf(initialPreferences.enabled) }
    var selectedListName by remember { mutableStateOf(initialPreferences.selectedListName) }
    var allowedGameTypes by remember { mutableStateOf(initialPreferences.allowedGameTypes) }
    var cooldownMinutes by remember { mutableIntStateOf(initialPreferences.cooldownMinutes) }
    var dailyMaxCount by remember { mutableIntStateOf(initialPreferences.dailyMaxCount) }
    var quietHoursEnabled by remember { mutableStateOf(initialPreferences.quietHoursEnabled) }
    var autoDismissOnUnlock by remember { mutableStateOf(initialPreferences.autoDismissOnUnlock) }
    var autoCloseOnCorrect by remember { mutableStateOf(initialPreferences.autoCloseOnCorrect) }
    var smartReviewEnabled by remember { mutableStateOf(initialPreferences.smartReviewEnabled) }

    fun checkFullScreenIntent(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        return nm?.canUseFullScreenIntent() ?: true
    }

    fun checkIgnoringBatteryOpt(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
    }

    var canDrawOverlays by remember {
        mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context))
    }
    var canUseFullScreenIntent by remember { mutableStateOf(checkFullScreenIntent()) }
    var isIgnoringBatteryOpt by remember { mutableStateOf(checkIgnoringBatteryOpt()) }
    var lockStats by remember { mutableStateOf(LockScreenManager.getStats(context)) }

    val availableLists = remember {
        LevelStorageHelper.loadUserLists(context).filter { it.words.isNotEmpty() }.map { it.name }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)
                canUseFullScreenIntent = checkFullScreenIntent()
                isIgnoringBatteryOpt = checkIgnoringBatteryOpt()
                lockStats = LockScreenManager.getStats(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    fun emitUpdate(
        newEnabled: Boolean = enabled,
        newList: String = selectedListName,
        newTypes: Set<String> = allowedGameTypes,
        newCooldown: Int = cooldownMinutes,
        newDailyMax: Int = dailyMaxCount,
        newQuietHours: Boolean = quietHoursEnabled,
        newAutoDismissUnlock: Boolean = autoDismissOnUnlock,
        newAutoCloseCorrect: Boolean = autoCloseOnCorrect,
        newSmartReview: Boolean = smartReviewEnabled
    ) {
        onSave(
            LockScreenGamePreferences(
                enabled = newEnabled,
                selectedListName = newList,
                allowedGameTypes = newTypes,
                cooldownMinutes = newCooldown,
                dailyMaxCount = newDailyMax,
                quietHoursEnabled = newQuietHours,
                autoDismissOnUnlock = newAutoDismissUnlock,
                autoCloseOnCorrect = newAutoCloseCorrect,
                smartReviewEnabled = newSmartReview
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .size(40.dp, 4.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), CircleShape)
                .align(Alignment.CenterHorizontally)
        )

        HeaderSection(title = "لعبة شاشة القفل", onCancel = onCancel)

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Lock screen statistics summary
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${lockStats.weeklyWordsCount}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "هذا الأسبوع",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${lockStats.totalWordsLearned}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "إجمالي الكلمات",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "×${lockStats.bestCombo}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFE65100)
                        )
                        Text(
                            text = "أفضل سلسلة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            NotificationToggleItem(
                title = "تفعيل لعبة شاشة القفل",
                subtitle = "عرض لعبة عشوائية عند إضاءة شاشة القفل",
                icon = R.drawable.ic_lock,
                checked = enabled,
                onCheckedChange = { isChecked ->
                    enabled = isChecked
                    emitUpdate(newEnabled = isChecked)
                }
            )

            if (enabled && !canDrawOverlays && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = BrandYellow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BrandYellow.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "إذن العرض فوق التطبيقات",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "لتظهر اللعبة تلقائياً على شاشة القفل عند إضاءة الشاشة، يرجى السماح للتطبيق بالظهور فوق التطبيقات الأخرى.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Button(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:${context.packageName}")
                                )
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("منح الإذن الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (enabled && !canUseFullScreenIntent && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = BrandYellow.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, BrandYellow.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "إذن إشعارات ملء الشاشة (أندرويد 14+)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "يُنصح بتفعيل هذا الإذن لضمان ظهور اللعبة على شاشة القفل حتى في حال تقييد العرض المنبثق.",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(
                                        Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(intent)
                                } catch (_: Exception) {}
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("فتح إعدادات الإشعارات", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (enabled && !isIgnoringBatteryOpt && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "استثناء تحسين البطارية",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "لضمان عدم إيقاف النظام لميزة شاشة القفل في الخلفية (خصوصاً على أجهزة سامسونج وشاومي)، استثنِ التطبيق من تحسين البطارية.",
                            style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                        )
                        OutlinedButton(
                            onClick = {
                                try {
                                    val intent = Intent(
                                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                    } catch (_: Exception) {}
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("استثناء التطبيق الآن", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // List source selection
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "مصدر الكلمات",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = selectedListName == "ALL"
                    FilterChip(
                        selected = allSelected,
                        onClick = {
                            selectedListName = "ALL"
                            emitUpdate(newList = "ALL")
                        },
                        label = { Text("جميع القوائم") }
                    )
                    availableLists.forEach { listName ->
                        FilterChip(
                            selected = selectedListName == listName,
                            onClick = {
                                selectedListName = listName
                                emitUpdate(newList = listName)
                            },
                            label = { Text(listName) }
                        )
                    }
                }
            }

            // Allowed game types
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "أنواع الألعاب العشوائية",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                val gameOptions = listOf(
                    "choice" to "اختر المعنى",
                    "audio_choice" to "استمع واختر",
                    "definition" to "تخمين من التعريف",
                    "spelling" to "اسمع واكتب",
                    "word_search" to "البحث عن الكلمات",
                    "matching" to "مطابقة الكلمة"
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    gameOptions.forEach { (id, title) ->
                        val isSelected = id in allowedGameTypes
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val updated = if (isSelected) {
                                    if (allowedGameTypes.size > 1) allowedGameTypes - id else allowedGameTypes
                                } else {
                                    allowedGameTypes + id
                                }
                                allowedGameTypes = updated
                                emitUpdate(newTypes = updated)
                            },
                            label = { Text(title) }
                        )
                    }
                }
            }

            // Cooldown interval
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "الفاصل الزمني بين الظهور",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                val cooldownOptions = listOf(0 to "كل مرة", 15 to "15 دقيقة", 30 to "30 دقيقة", 60 to "ساعة")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    cooldownOptions.forEach { (mins, label) ->
                        FilterChip(
                            selected = cooldownMinutes == mins,
                            onClick = {
                                cooldownMinutes = mins
                                emitUpdate(newCooldown = mins)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Daily limit
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "الحد الأقصى للظهور يومياً",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                val limitOptions = listOf(0 to "بلا حد", 5 to "5 مرات", 10 to "10 مرات", 20 to "20 مرة")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    limitOptions.forEach { (limit, label) ->
                        FilterChip(
                            selected = dailyMaxCount == limit,
                            onClick = {
                                dailyMaxCount = limit
                                emitUpdate(newDailyMax = limit)
                            },
                            label = { Text(label) }
                        )
                    }
                }
            }

            // Smart toggles
            NotificationToggleItem(
                title = "التكرار المتباعد الذكي",
                subtitle = "إعطاء أولوية للكلمات الصعبة والتي أخطأت بها",
                icon = R.drawable.ic_star_outline,
                checked = smartReviewEnabled,
                onCheckedChange = {
                    smartReviewEnabled = it
                    emitUpdate(newSmartReview = it)
                }
            )

            NotificationToggleItem(
                title = "إغلاق تلقائي عند فتح القفل",
                subtitle = "إخفاء اللعبة فور فتح قفل الهاتف للوصول السريع",
                icon = R.drawable.ic_lock,
                checked = autoDismissOnUnlock,
                onCheckedChange = {
                    autoDismissOnUnlock = it
                    emitUpdate(newAutoDismissUnlock = it)
                }
            )

            NotificationToggleItem(
                title = "إغلاق تلقائي بعد الإجابة الصحيحة",
                subtitle = "عند الإيقاف يظهر زر «كلمة إضافية» للمتابعة",
                icon = R.drawable.ic_game_edu,
                checked = autoCloseOnCorrect,
                onCheckedChange = {
                    autoCloseOnCorrect = it
                    emitUpdate(newAutoCloseCorrect = it)
                }
            )

            NotificationToggleItem(
                title = "ساعات الهدوء الليلية",
                subtitle = "إيقاف الظهور تلقائياً من 11 مساءً إلى 7 صباحاً",
                icon = R.drawable.ic_moon,
                checked = quietHoursEnabled,
                onCheckedChange = {
                    quietHoursEnabled = it
                    emitUpdate(newQuietHours = it)
                }
            )

            // Test now button
            Button(
                onClick = {
                    val intent = Intent(context, LockScreenGameActivity::class.java).apply {
                        putExtra(LockScreenGameActivity.EXTRA_IS_TEST_LAUNCH, true)
                    }
                    context.startActivity(intent)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("تجربة اللعبة الآن", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Preview(showBackground = true, apiLevel = 34)
@Composable
fun ProfileScreenPreview() {
    GameForMyWordsTheme {
        ProfileScreen({}, {})
    }
}

@Preview(showBackground = true, apiLevel = 34)
@Composable
fun EditProfileDialogPreview() {
    GameForMyWordsTheme {
        Box(modifier = Modifier.fillMaxSize()) {
            EditProfileDialog(
                currentName = "مستكشف الكلمات",
                currentEmail = "explorer@words.com",
                onDismiss = {},
                onSave = { _, _ -> }
            )
        }
    }
}

@Preview(showBackground = true, locale = "ar", apiLevel = 34, heightDp = 1000)
@Composable
fun LearningPreferencesBottomSheetPreview() {
    GameForMyWordsTheme(darkTheme = false) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                LearningPreferencesContent(
                    initialPreferences = LearningPreferences(),
                    onSave = {}
                )
            }
        }
    }
}

@Preview(showBackground = true, locale = "ar", apiLevel = 34, heightDp = 1000)
@Composable
fun LearningPreferencesBottomSheetDarkPreview() {
    GameForMyWordsTheme(darkTheme = true) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                LearningPreferencesContent(
                    initialPreferences = LearningPreferences(),
                    onSave = {}
                )
            }
        }
    }
}

@Preview(showBackground = true, locale = "ar", apiLevel = 34, heightDp = 1000)
@Composable
fun NotificationSettingsBottomSheetPreview() {
    GameForMyWordsTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.White
            ) {
                NotificationSettingsContent(
                    initialPreferences = NotificationPreferences(),
                    onSave = {},
                    onCancel = {}
                )
            }
        }
    }
}
