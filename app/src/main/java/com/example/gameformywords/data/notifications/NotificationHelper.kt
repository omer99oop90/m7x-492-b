package com.example.gameformywords.data.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.gameformywords.MainActivity
import com.example.gameformywords.R

class NotificationHelper(private val context: Context) {

    companion object {
        const val CHANNEL_ID = "daily_reminder_channel_high_v2"
        const val NOTIFICATION_ID = 1001

        val dailyMotivationalMessages = listOf(
            "اكتشف عالماً جديداً اليوم." to "تعلم كلمة جديدة يعني رؤية العالم بمنظور مختلف. لننطلق!",
            "الاستمرار هو سر النجاح." to "خصص 5 دقائق لممارسة كلماتك الآن لتحافظ على تقدمك.",
            "عقلك يحتاج لتمرين!" to "هل أنت مستعد لتحدي اليوم؟ الكلمات الجديدة بانتظارك.",
            "خطوة صغيرة تصنع فرقاً كبيراً." to "ابدأ الآن! كل دقيقة تقضيها في التعلم تقربك من هدفك.",
            "المعرفة قوة." to "الكلمات هي مفاتيح القوة. افتح باباً جديداً من المعرفة اليوم.",
            "أنت تبلي بلاءً حسناً!" to "استمر في بناء حصيلتك اللغوية، فالنجاح يتطلب الانضباط.",
            "لا تدع يومك يمر هباءً." to "أضف جوهرة لغوية جديدة إلى تاج معرفتك اليوم.",
            "الطريق إلى الطلاقة." to "كل كلمة تتعلمها اليوم تقربك خطوة إضافية نحو الطلاقة.",
            "هل أنت جاهز للتميز؟" to "الكلمات سلاحك في التعبير. لنزد قوتك التعبيرية اليوم.",
            "مغامرة لغوية جديدة." to "انطلق في مغامرة اليوم وتعلم شيئاً يجعل يومك أفضل."
        )

        val inactivityMessages = listOf(
            "لقد اشتقنا إليك!" to "عد لمتابعة رحلة تعلمك الممتعة. نحن بانتظارك!",
            "كلماتك تفتقدك!" to "لا تدع ما بنيته يضيع. ممارسة بسيطة اليوم تعيد لك نشاطك.",
            "الاستمرارية هي المفتاح." to "عد ولو لدقيقة واحدة اليوم لتكسر حاجز الخمول.",
            "أين غبت عنا؟" to "رحلة الألف ميل تستمر بخطواتك. لنكمل ما بدأناه معاً!",
            "لا تستسلم الآن!" to "الطريق إلى الطلاقة يحتاج إلى صبرك وعودتك. نحن نؤمن بك.",
            "أصدقاؤك بانتظارك." to "الكلمات التي تعلمتها تحتاج لمراجعة سريعة لتبقى في ذاكرتك.",
            "تذكر هدفك الكبير." to "كل يوم غياب هو يوم بعيد عن حلمك. عد للمسار الصحيح الآن.",
            "عد بقوة!" to "كسر حاجز الخمول هو أصعب خطوة. قم بها الآن وسنكون معك.",
            "لنعد إلى المسار الصحيح." to "النجاح يتطلب العودة دائماً. لنبدأ جولة سريعة الآن.",
            "نحن نؤمن بقدراتك." to "عودتك اليوم تعني أنك أقوى من الكسل. لنثبت ذلك الآن!"
        )
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "تذكير يومي"
            val descriptionText = "إشعارات لتذكيرك بممارسة الكلمات يومياً"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableLights(true)
                enableVibration(true)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    fun showNotification(title: String, message: String, soundEnabled: Boolean = true) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent: PendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_game_edu)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setFullScreenIntent(pendingIntent, true)
            .setAutoCancel(true)

        if (soundEnabled) {
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        } else {
            builder.setDefaults(NotificationCompat.DEFAULT_LIGHTS or NotificationCompat.DEFAULT_VIBRATE)
        }

        val notificationManager: NotificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, builder.build())
    }
}
