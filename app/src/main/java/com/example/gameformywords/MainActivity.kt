package com.example.gameformywords

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.activity.compose.BackHandler
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.gameformywords.data.notifications.LockScreenGameService
import com.example.gameformywords.ui.screens.*
import com.example.gameformywords.ui.theme.GameForMyWordsTheme
import com.example.gameformywords.ui.viewmodels.GameNavigationViewModel
import com.example.gameformywords.ui.viewmodels.ProfileViewModel
import com.example.gameformywords.ui.utils.AdManager
import com.example.gameformywords.ui.utils.LearningTimeManager
import com.example.gameformywords.ui.utils.StreakManager
import com.example.gameformywords.ui.utils.WeeklyActivityManager

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LearningTimeManager.initialize(this)
        StreakManager.initialize(this)
        WeeklyActivityManager.initialize(this)
        AdManager.initialize(this)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val profileViewModel = remember { ProfileViewModel.create(context) }
            val darkMode by profileViewModel.darkMode.collectAsStateWithLifecycle()
            val lockScreenPrefs by profileViewModel.lockScreenPreferences.collectAsStateWithLifecycle()

            LaunchedEffect(lockScreenPrefs.enabled) {
                if (lockScreenPrefs.enabled) {
                    LockScreenGameService.start(context)
                }
            }
            
            GameForMyWordsTheme(darkTheme = darkMode) {
                AppNavigation()
            }
        }
    }
}

sealed class Screen {
    object Splash : Screen()
    object Lists : Screen()
    object Stats : Screen()
    object Profile : Screen()
    data class Games(val listName: String) : Screen()
    data class Levels(val listName: String, val gameType: String) : Screen()
    data class Game(val listName: String, val levelIndex: Int, val totalLevels: Int, val gameType: String, val sessionId: Long = System.currentTimeMillis()) : Screen()
    data class Victory(val listName: String, val levelIndex: Int, val totalLevels: Int, val gameType: String, val stars: Int) : Screen()
}


@Composable
fun AppNavigation() {
    var currentScreen by remember { mutableStateOf<Screen>(Screen.Splash) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    
    val navViewModel = remember { GameNavigationViewModel.create(context) }
    val navSettings by navViewModel.settings.collectAsStateWithLifecycle()

    // Handle Notification Permission for Android 13+
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted -> hasNotificationPermission = isGranted }
    )

    LaunchedEffect(Unit) {
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(currentScreen, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (currentScreen is Screen.Game) {
                if (event == Lifecycle.Event.ON_RESUME) {
                    LearningTimeManager.startSession()
                } else if (event == Lifecycle.Event.ON_PAUSE) {
                    LearningTimeManager.stopSession(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        if (currentScreen is Screen.Game) {
            LearningTimeManager.startSession()
        } else {
            LearningTimeManager.stopSession(context)
        }

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            LearningTimeManager.stopSession(context)
        }
    }

    // Intercept system back button
    BackHandler(enabled = currentScreen !is Screen.Lists && currentScreen !is Screen.Splash) {
        currentScreen = when (val screen = currentScreen) {
            is Screen.Games -> Screen.Lists
            is Screen.Levels -> Screen.Games(screen.listName)
            is Screen.Game -> Screen.Levels(screen.listName, screen.gameType)
            is Screen.Victory -> Screen.Levels(screen.listName, screen.gameType)
            else -> Screen.Lists
        }
    }

    when (val screen = currentScreen) {
        is Screen.Splash -> NativeSplashScreen(
            onFinished = {
                currentScreen = Screen.Lists
            }
        )
        is Screen.Lists -> ListsScreen(
            onListSelected = { listName ->
                currentScreen = Screen.Games(listName)
            },
            onStatsClick = { currentScreen = Screen.Stats },
            onProfileClick = { currentScreen = Screen.Profile }
        )
        is Screen.Stats -> StatsScreen(
            onListsClick = { currentScreen = Screen.Lists },
            onProfileClick = { currentScreen = Screen.Profile }
        )
        is Screen.Profile -> ProfileScreen(
            onListsClick = { currentScreen = Screen.Lists },
            onStatsClick = { currentScreen = Screen.Stats }
        )
        is Screen.Games -> GamesScreen(
            listName = screen.listName,
            onGameSelected = { gameType ->
                if (navSettings.customOrderEnabled) {
                    val firstGame = navViewModel.getFirstGame() ?: gameType
                    val totalLevels = navViewModel.getTotalLevelsForGame(context, screen.listName, firstGame)
                    val nextLevel = navViewModel.getNextLevelForGame(context, screen.listName, firstGame)
                    // Launch game directly instead of Levels screen
                    currentScreen = Screen.Game(screen.listName, nextLevel, totalLevels, firstGame)
                } else {
                    currentScreen = Screen.Levels(screen.listName, gameType)
                }
            },
            onBack = {
                currentScreen = Screen.Lists
            }
        )
        is Screen.Levels -> {
            // Automatically disable custom navigation mode when returning to levels screen
            LaunchedEffect(Unit) {
                if (navSettings.customOrderEnabled) {
                    navViewModel.toggleCustomOrder(false)
                }
            }
            LevelsScreen(
                listName = screen.listName,
                gameType = screen.gameType,
                onLevelSelect = { levelIndex, totalLevels ->
                    currentScreen = Screen.Game(screen.listName, levelIndex, totalLevels, screen.gameType)
                },
                onBack = {
                    currentScreen = Screen.Games(screen.listName)
                }
            )
        }
        is Screen.Game -> {
            when (screen.gameType) {
                "definition" -> {
                    DefinitionGameScreen(
                        listName = screen.listName,
                        levelIndex = screen.levelIndex,
                        sessionId = screen.sessionId,
                        onGameComplete = { stars ->
                            currentScreen = Screen.Victory(screen.listName, screen.levelIndex, screen.totalLevels, screen.gameType, stars)
                        },
                        onBack = {
                            currentScreen = Screen.Levels(screen.listName, screen.gameType)
                        }
                    )
                }
                "matching" -> {
                    MatchingGameScreen(
                        listName = screen.listName,
                        levelIndex = screen.levelIndex,
                        sessionId = screen.sessionId,
                        onGameComplete = { stars ->
                            currentScreen = Screen.Victory(screen.listName, screen.levelIndex, screen.totalLevels, screen.gameType, stars)
                        },
                        onBack = {
                            currentScreen = Screen.Levels(screen.listName, screen.gameType)
                        }
                    )
                }
                "choice" -> {
                    ChoiceGameScreen(
                        listName = screen.listName,
                        levelIndex = screen.levelIndex,
                        sessionId = screen.sessionId,
                        onGameComplete = { stars ->
                            currentScreen = Screen.Victory(screen.listName, screen.levelIndex, screen.totalLevels, screen.gameType, stars)
                        },
                        onBack = {
                            currentScreen = Screen.Levels(screen.listName, screen.gameType)
                        }
                    )
                }
                "audio_choice" -> {
                    AudioChoiceGameScreen(
                        listName = screen.listName,
                        levelIndex = screen.levelIndex,
                        sessionId = screen.sessionId,
                        onGameComplete = { stars ->
                            currentScreen = Screen.Victory(screen.listName, screen.levelIndex, screen.totalLevels, screen.gameType, stars)
                        },
                        onBack = {
                            currentScreen = Screen.Levels(screen.listName, screen.gameType)
                        }
                    )
                }
                "spelling" -> {
                    SpellingGameScreen(
                        listName = screen.listName,
                        levelIndex = screen.levelIndex,
                        sessionId = screen.sessionId,
                        onGameComplete = { stars ->
                            currentScreen = Screen.Victory(screen.listName, screen.levelIndex, screen.totalLevels, screen.gameType, stars)
                        },
                        onBack = {
                            currentScreen = Screen.Levels(screen.listName, screen.gameType)
                        }
                    )
                }
                "word_search" -> {
                    GameScreen2(
                        listName = screen.listName,
                        levelIndex = screen.levelIndex,
                        onGameComplete = { stars ->
                            currentScreen = Screen.Victory(screen.listName, screen.levelIndex, screen.totalLevels, screen.gameType, stars)
                        },
                        onBack = {
                            currentScreen = Screen.Levels(screen.listName, screen.gameType)
                        }
                    )
                }
                else -> {
                    // Fallback to word search for any unknown game type
                    GameScreen2(
                        listName = screen.listName,
                        levelIndex = screen.levelIndex,
                        onGameComplete = { stars ->
                            currentScreen = Screen.Victory(screen.listName, screen.levelIndex, screen.totalLevels, screen.gameType, stars)
                        },
                        onBack = {
                            currentScreen = Screen.Levels(screen.listName, screen.gameType)
                        }
                    )
                }
            }
        }
        is Screen.Victory -> {
            val isNavModeActive = navSettings.autoCycleEnabled || navSettings.customOrderEnabled
            VictoryScreen2(
                listName = screen.listName,
                levelIndex = screen.levelIndex,
                totalLevels = screen.totalLevels,
                stars = screen.stars,
                autoCycleEnabled = isNavModeActive,
                onNextRound = {
                    if (isNavModeActive) {
                        val nextGameType = navViewModel.getNextGame(screen.gameType)
                        val nextTotalLevels = navViewModel.getTotalLevelsForGame(context, screen.listName, nextGameType)
                        val nextLevel = navViewModel.getNextLevelForGame(context, screen.listName, nextGameType)
                        currentScreen = Screen.Game(screen.listName, nextLevel, nextTotalLevels, nextGameType)
                    } else {
                        currentScreen = Screen.Game(screen.listName, screen.levelIndex + 1, screen.totalLevels, screen.gameType)
                    }
                },
                onExit = {
                    currentScreen = Screen.Levels(screen.listName, screen.gameType)
                }
            )
        }

    }
}
