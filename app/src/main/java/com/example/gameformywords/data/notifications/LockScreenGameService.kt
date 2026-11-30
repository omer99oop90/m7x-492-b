package com.example.gameformywords.data.notifications

import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.gameformywords.MainActivity
import com.example.gameformywords.R
import com.example.gameformywords.data.repository.GameSettingsRepository
import com.example.gameformywords.ui.screens.LockScreenGameActivity
import com.example.gameformywords.ui.utils.LevelStorageHelper
import com.example.gameformywords.ui.utils.LockScreenManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground service that listens for screen-on events while the device is locked
 * and launches a single-word random game on the lock screen.
 */
class LockScreenGameService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var lastLaunchTimeMs: Long = 0L

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    lastLaunchTimeMs = 0L
                    return
                }
                Intent.ACTION_USER_PRESENT -> {
                    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    nm?.cancel(LOCK_GAME_NOTIFICATION_ID)
                    serviceScope.launch {
                        val prefs = GameSettingsRepository(applicationContext).lockScreenPreferencesFlow.first()
                        if (prefs.autoDismissOnUnlock) {
                            withContext(Dispatchers.Main) {
                                LockScreenGameActivity.dismissIfUnlocked()
                            }
                        }
                    }
                    return
                }
                Intent.ACTION_SCREEN_ON -> Unit
                else -> return
            }

            val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            if (keyguardManager?.isKeyguardLocked != true) return

            val now = System.currentTimeMillis()
            if (LockScreenGameActivity.isVisible || (now - lastLaunchTimeMs) < 3000L) return

            serviceScope.launch {
                val prefs = GameSettingsRepository(applicationContext).lockScreenPreferencesFlow.first()
                if (!prefs.enabled) {
                    stopSelf()
                    return@launch
                }

                if (!LockScreenManager.canLaunchNow(applicationContext, prefs)) {
                    return@launch
                }

                val hasWords = LevelStorageHelper.loadUserLists(applicationContext).any { list ->
                    (prefs.selectedListName == "ALL" || list.name.trim() == prefs.selectedListName.trim()) &&
                        list.words.isNotEmpty()
                }
                if (!hasWords) return@launch

                lastLaunchTimeMs = System.currentTimeMillis()
                LockScreenManager.recordLaunch(applicationContext)
                withContext(Dispatchers.Main) {
                    launchLockScreenGame(applicationContext)
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        startAsForeground()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(
            this,
            screenReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {}
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startAsForeground() {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            2001,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(this, SERVICE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_game_edu)
            .setContentTitle("لعبة شاشة القفل مفعّلة")
            .setContentText("ستظهر كلمة عشوائية واحدة عند فتح شاشة القفل")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                SERVICE_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(SERVICE_NOTIFICATION_ID, notification)
        }
    }

    private fun launchLockScreenGame(context: Context) {
        val gameIntent = Intent(context, LockScreenGameActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val canLaunchDirectly = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            Settings.canDrawOverlays(context)

        if (canLaunchDirectly) {
            try {
                context.startActivity(gameIntent)
                return
            } catch (_: Exception) {}
        }

        // Fallback via full-screen notification if overlay permission is not granted
        val optionsBundle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                )
                .toBundle()
        } else {
            null
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            2002,
            gameIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            optionsBundle
        )
        val notification = NotificationCompat.Builder(context, LOCK_GAME_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_game_edu)
            .setContentTitle("تحدي الكلمة السريع")
            .setContentText("اضغط لحل كلمة عشوائية واحدة")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setAutoCancel(true)
            .build()

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(LOCK_GAME_NOTIFICATION_ID, notification)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val serviceChannel = NotificationChannel(
                SERVICE_CHANNEL_ID,
                "خدمة لعبة شاشة القفل",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "يبقي ميزة الكلمة العشوائية على شاشة القفل جاهزة"
                setShowBadge(false)
            }
            nm.createNotificationChannel(serviceChannel)

            val gameChannel = NotificationChannel(
                LOCK_GAME_CHANNEL_ID,
                "تحدي شاشة القفل",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "إشعارات عرض لعبة شاشة القفل"
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(gameChannel)
        }
    }

    companion object {
        private const val SERVICE_CHANNEL_ID = "lock_screen_game_service_channel"
        private const val LOCK_GAME_CHANNEL_ID = "lock_screen_game_prompt_channel"
        private const val SERVICE_NOTIFICATION_ID = 2001
        private const val LOCK_GAME_NOTIFICATION_ID = 2002

        fun start(context: Context) {
            val intent = Intent(context, LockScreenGameService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LockScreenGameService::class.java))
        }

        fun syncServiceState(context: Context, enabled: Boolean) {
            if (enabled) {
                start(context)
            } else {
                stop(context)
            }
        }
    }
}
