package com.example.gameformywords.ui.utils

import android.content.Context
import com.example.gameformywords.data.models.LockScreenGamePreferences
import com.example.gameformywords.ui.screens.WordData
import com.example.gameformywords.ui.screens.WordList
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

data class LockScreenStats(
    val totalWordsLearned: Int = 0,
    val weeklyWordsCount: Int = 0,
    val todayWordsCount: Int = 0,
    val bestCombo: Int = 0
)

/**
 * Manages spaced repetition word selection, launch throttling (cooldown / daily cap / quiet hours),
 * hard/favorite words list syncing, and lock-screen learning statistics.
 */
object LockScreenManager {

    private const val PREFS_NAME = "lock_screen_game_meta"
    private const val KEY_SRS_JSON = "word_srs_json"
    private const val KEY_LAST_LAUNCH_MS = "last_launch_ms"
    private const val KEY_LAUNCH_DATE = "launch_date"
    private const val KEY_TODAY_LAUNCHES = "today_launches"
    private const val KEY_TOTAL_LEARNED = "total_learned"
    private const val KEY_WEEK_ID = "week_id"
    private const val KEY_WEEKLY_COUNT = "weekly_count"
    private const val KEY_STATS_DATE = "stats_date"
    private const val KEY_TODAY_LEARNED = "today_learned"
    private const val KEY_BEST_COMBO = "best_combo"
    private const val KEY_HARD_WORDS = "hard_words_set"

    const val HARD_WORDS_LIST_NAME = "كلمات صعبة ★"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun todayKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun weekKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    // --- Launch Throttling (Cooldown, Daily Cap, Quiet Hours) ---

    fun canLaunchNow(context: Context, settings: LockScreenGamePreferences): Boolean {
        val p = prefs(context)
        val now = System.currentTimeMillis()

        if (settings.quietHoursEnabled) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (hour >= 23 || hour < 7) {
                return false
            }
        }

        if (settings.cooldownMinutes > 0) {
            val lastLaunch = p.getLong(KEY_LAST_LAUNCH_MS, 0L)
            val cooldownMs = settings.cooldownMinutes * 60_000L
            if (lastLaunch > 0L && (now - lastLaunch) < cooldownMs) {
                return false
            }
        }

        if (settings.dailyMaxCount > 0) {
            val today = todayKey()
            val savedDate = p.getString(KEY_LAUNCH_DATE, "")
            val count = if (savedDate == today) p.getInt(KEY_TODAY_LAUNCHES, 0) else 0
            if (count >= settings.dailyMaxCount) {
                return false
            }
        }

        return true
    }

    fun recordLaunch(context: Context) {
        val p = prefs(context)
        val today = todayKey()
        val savedDate = p.getString(KEY_LAUNCH_DATE, "")
        val currentCount = if (savedDate == today) p.getInt(KEY_TODAY_LAUNCHES, 0) else 0
        p.edit()
            .putLong(KEY_LAST_LAUNCH_MS, System.currentTimeMillis())
            .putString(KEY_LAUNCH_DATE, today)
            .putInt(KEY_TODAY_LAUNCHES, currentCount + 1)
            .apply()
    }

    // --- Spaced Repetition ---

    fun pickWeightedWord(
        context: Context,
        candidateLists: List<WordList>,
        smartReviewEnabled: Boolean
    ): Pair<WordList, WordData>? {
        val pairs = candidateLists.flatMap { list ->
            list.words.map { word -> list to word }
        }
        if (pairs.isEmpty()) return null
        if (!smartReviewEnabled) return pairs.random()

        val srsMap = loadSrsMap(context)
        val now = System.currentTimeMillis()

        val weights = pairs.map { (list, word) ->
            val key = (word.data[list.englishKey] ?: "").trim().lowercase()
            val entry = srsMap.optJSONObject(key)
            if (entry == null) {
                6.0 // Unseen word gets medium-high priority
            } else {
                val wrong = entry.optInt("wrong", 0)
                val correct = entry.optInt("correct", 0)
                val nextReview = entry.optLong("nextReviewMs", 0L)
                when {
                    wrong > correct -> 12.0 + (wrong - correct) * 6.0
                    now >= nextReview -> 8.0 + wrong * 3.0
                    else -> 1.5
                }
            }
        }

        val totalWeight = weights.sum()
        if (totalWeight <= 0.0) return pairs.random()

        var r = Random.nextDouble() * totalWeight
        for (i in pairs.indices) {
            r -= weights[i]
            if (r <= 0.0) return pairs[i]
        }
        return pairs.last()
    }

    fun recordWordAttempt(context: Context, englishWord: String, isCorrect: Boolean) {
        val key = englishWord.trim().lowercase()
        if (key.isEmpty()) return

        val srsMap = loadSrsMap(context)
        val entry = srsMap.optJSONObject(key) ?: JSONObject()
        val now = System.currentTimeMillis()

        var wrong = entry.optInt("wrong", 0)
        var correct = entry.optInt("correct", 0)
        var streak = entry.optInt("streak", 0)

        if (isCorrect) {
            correct++
            streak++
            val hours = when {
                streak <= 1 -> 1L
                streak == 2 -> 6L
                streak == 3 -> 24L
                streak == 4 -> 72L
                else -> 168L
            }
            entry.put("nextReviewMs", now + hours * 3_600_000L)
        } else {
            wrong++
            streak = 0
            entry.put("nextReviewMs", now + 5 * 60_000L) // Due again in 5 minutes
        }

        entry.put("wrong", wrong)
        entry.put("correct", correct)
        entry.put("streak", streak)
        entry.put("lastReviewedMs", now)
        srsMap.put(key, entry)

        prefs(context).edit().putString(KEY_SRS_JSON, srsMap.toString()).apply()
    }

    private fun loadSrsMap(context: Context): JSONObject {
        val raw = prefs(context).getString(KEY_SRS_JSON, null) ?: return JSONObject()
        return try {
            JSONObject(raw)
        } catch (_: Exception) {
            JSONObject()
        }
    }

    // --- Statistics & Combo ---

    fun recordCorrectLearned(context: Context, comboCount: Int): LockScreenStats {
        val p = prefs(context)
        val today = todayKey()
        val week = weekKey()

        val total = p.getInt(KEY_TOTAL_LEARNED, 0) + 1
        val weekly = (if (p.getString(KEY_WEEK_ID, "") == week) p.getInt(KEY_WEEKLY_COUNT, 0) else 0) + 1
        val daily = (if (p.getString(KEY_STATS_DATE, "") == today) p.getInt(KEY_TODAY_LEARNED, 0) else 0) + 1
        val best = maxOf(p.getInt(KEY_BEST_COMBO, 0), comboCount)

        p.edit()
            .putInt(KEY_TOTAL_LEARNED, total)
            .putString(KEY_WEEK_ID, week)
            .putInt(KEY_WEEKLY_COUNT, weekly)
            .putString(KEY_STATS_DATE, today)
            .putInt(KEY_TODAY_LEARNED, daily)
            .putInt(KEY_BEST_COMBO, best)
            .apply()

        return LockScreenStats(
            totalWordsLearned = total,
            weeklyWordsCount = weekly,
            todayWordsCount = daily,
            bestCombo = best
        )
    }

    fun getStats(context: Context): LockScreenStats {
        val p = prefs(context)
        val today = todayKey()
        val week = weekKey()
        return LockScreenStats(
            totalWordsLearned = p.getInt(KEY_TOTAL_LEARNED, 0),
            weeklyWordsCount = if (p.getString(KEY_WEEK_ID, "") == week) p.getInt(KEY_WEEKLY_COUNT, 0) else 0,
            todayWordsCount = if (p.getString(KEY_STATS_DATE, "") == today) p.getInt(KEY_TODAY_LEARNED, 0) else 0,
            bestCombo = p.getInt(KEY_BEST_COMBO, 0)
        )
    }

    // --- Hard / Favorite Words ("كلمات صعبة ★") ---

    fun isHardWord(context: Context, englishWord: String): Boolean {
        val key = englishWord.trim().lowercase()
        if (key.isEmpty()) return false
        val set = prefs(context).getStringSet(KEY_HARD_WORDS, emptySet()) ?: emptySet()
        return key in set
    }

    fun toggleHardWord(
        context: Context,
        englishWord: String,
        arabicMeaning: String,
        definition: String,
        example: String
    ): Boolean {
        val cleanEn = englishWord.trim()
        val key = cleanEn.lowercase()
        if (key.isEmpty()) return false

        val p = prefs(context)
        val currentSet = (p.getStringSet(KEY_HARD_WORDS, emptySet()) ?: emptySet()).toMutableSet()
        val nowHard = if (key in currentSet) {
            currentSet.remove(key)
            false
        } else {
            currentSet.add(key)
            true
        }
        p.edit().putStringSet(KEY_HARD_WORDS, currentSet).apply()

        syncHardWordsListFile(
            context = context,
            english = cleanEn,
            arabic = arabicMeaning.trim(),
            definition = definition.trim(),
            example = example.trim(),
            add = nowHard
        )
        return nowHard
    }

    private fun syncHardWordsListFile(
        context: Context,
        english: String,
        arabic: String,
        definition: String,
        example: String,
        add: Boolean
    ) {
        try {
            val listsFile = File(context.filesDir, "user_lists.json")
            val jsonArray = if (listsFile.exists()) {
                JSONArray(listsFile.readText())
            } else {
                JSONArray()
            }

            var targetIdx = -1
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                if (obj.optString("name") == HARD_WORDS_LIST_NAME) {
                    targetIdx = i
                    break
                }
            }

            if (targetIdx == -1) {
                if (!add) return
                val listObj = JSONObject().apply {
                    put("name", HARD_WORDS_LIST_NAME)
                    put("progress", 0.0)
                    put("isFavorite", true)
                    put("englishKey", "en")
                    put("arabicKey", "ar")
                    put("definitionKey", "definition")
                    put("category", "المراجعة")
                    put("colorIndex", 4)
                    put("iconIndex", 1)
                    put("lastAccess", System.currentTimeMillis())
                    put("words", JSONArray())
                }
                jsonArray.put(listObj)
                targetIdx = jsonArray.length() - 1
            }

            val listObj = jsonArray.getJSONObject(targetIdx)
            val enKey = listObj.optString("englishKey", "en")
            val arKey = listObj.optString("arabicKey", "ar")
            val defKey = listObj.optString("definitionKey", "definition")
            val wordsArray = listObj.optJSONArray("words") ?: JSONArray()

            val updatedWords = JSONArray()
            for (j in 0 until wordsArray.length()) {
                val wObj = wordsArray.getJSONObject(j)
                val existingEn = wObj.optString(enKey, "").trim()
                if (!existingEn.equals(english, ignoreCase = true)) {
                    updatedWords.put(wObj)
                }
            }

            if (add) {
                val newWordObj = JSONObject().apply {
                    put(enKey, english)
                    put(arKey, arabic)
                    if (definition.isNotEmpty()) put(defKey, definition)
                    if (example.isNotEmpty()) put("example", example)
                }
                updatedWords.put(newWordObj)
            }

            listObj.put("words", updatedWords)
            listObj.put("lastAccess", System.currentTimeMillis())
            listsFile.writeText(jsonArray.toString())
        } catch (_: Exception) {}
    }
}
