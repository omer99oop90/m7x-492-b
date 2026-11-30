package com.example.gameformywords.ui.utils

import android.content.Context
import com.example.gameformywords.ui.screens.WordData
import com.example.gameformywords.ui.screens.WordList
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Centralized helper for reading/writing level plans, level progress, session files,
 * and cleaning up or migrating per-list files across all game types.
 */
object LevelStorageHelper {

    val ALL_GAME_TYPES = listOf(
        "spelling",
        "word_search",
        "definition",
        "matching",
        "choice",
        "audio_choice"
    )

    val ALL_DIFFICULTIES = listOf("BEGINNER", "INTERMEDIATE", "ADVANCED")

    fun loadUserLists(context: Context): List<WordList> {
        val listsFile = File(context.filesDir, "user_lists.json")
        if (!listsFile.exists()) return emptyList()
        return try {
            val lists = mutableListOf<WordList>()
            val jsonArray = JSONArray(listsFile.readText())
            for (i in 0 until jsonArray.length()) {
                val listObj = jsonArray.getJSONObject(i)
                val name = listObj.getString("name")
                val progress = listObj.optDouble("progress", 0.0).toFloat()
                val isFav = listObj.optBoolean("isFavorite", false)
                val enKey = listObj.optString("englishKey", "en")
                val arKey = listObj.optString("arabicKey", "ar")
                val defKey = listObj.optString("definitionKey", "definition")
                val cat = listObj.optString("category", "أخرى")
                val cIdx = listObj.optInt("colorIndex", 0)
                val iIdx = listObj.optInt("iconIndex", 0)
                val lastAcc = listObj.optLong("lastAccess", System.currentTimeMillis())
                val wordsArray = listObj.getJSONArray("words")
                val words = mutableListOf<WordData>()
                for (j in 0 until wordsArray.length()) {
                    val wordObj = wordsArray.getJSONObject(j)
                    val wordMap = mutableMapOf<String, String>()
                    wordObj.keys().forEach { key ->
                        wordMap[key] = wordObj.getString(key)
                    }
                    words.add(WordData(wordMap))
                }
                lists.add(WordList(name, words, progress, isFav, enKey, arKey, defKey, cat, cIdx, iIdx, lastAcc))
            }
            lists
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getPlanFile(context: Context, listName: String, gameType: String, difficulty: String): File {
        return File(context.filesDir, "levels_plan_${gameType}_${difficulty}_${listName.hashCode()}.json")
    }

    fun getProgressFile(context: Context, listName: String, gameType: String): File {
        return File(context.filesDir, "levels_progress_${gameType}_${listName.hashCode()}.json")
    }

    fun getOrCreateLevelPlan(
        context: Context,
        listName: String,
        gameType: String,
        difficulty: String
    ): JSONArray {
        val selectedList = loadUserLists(context).find { it.name.trim() == listName.trim() }
            ?: return JSONArray()
        val words = selectedList.words
        if (words.isEmpty()) return JSONArray()

        val planFile = getPlanFile(context, listName, gameType, difficulty)
        if (planFile.exists()) {
            try {
                val savedPlan = JSONArray(planFile.readText())
                var totalInPlan = 0
                for (i in 0 until savedPlan.length()) {
                    totalInPlan += savedPlan.getJSONArray(i).length()
                }
                if (totalInPlan == words.size) {
                    return savedPlan
                }
            } catch (_: Exception) {
                // Regenerate corrupted plan file
            }
        }

        val planJson = JSONArray()
        val shuffledWords = words.shuffled()
        var currentWordIndex = 0
        val wordsRange = when (difficulty) {
            "BEGINNER" -> 4..5
            "INTERMEDIATE" -> 6..10
            "ADVANCED" -> 11..15
            else -> 6..10
        }

        while (currentWordIndex < shuffledWords.size) {
            val remaining = shuffledWords.size - currentWordIndex
            val wordsInLevel = if (remaining <= wordsRange.last) {
                remaining
            } else {
                wordsRange.random().coerceAtMost(remaining)
            }
            val levelWords = JSONArray()
            repeat(wordsInLevel) {
                val word = shuffledWords[currentWordIndex++]
                val wordObj = JSONObject()
                word.data.forEach { (key, value) -> wordObj.put(key, value) }
                levelWords.put(wordObj)
            }
            planJson.put(levelWords)
        }

        try {
            planFile.writeText(planJson.toString())
        } catch (_: Exception) {}

        return planJson
    }

    fun getTotalLevels(context: Context, listName: String, gameType: String, difficulty: String): Int {
        return getOrCreateLevelPlan(context, listName, gameType, difficulty).length()
    }

    fun loadProgressMap(context: Context, listName: String, gameType: String): MutableMap<Int, Int> {
        val progressFile = getProgressFile(context, listName, gameType)
        val progressMap = mutableMapOf<Int, Int>()
        if (!progressFile.exists()) return progressMap

        try {
            val arr = JSONArray(progressFile.readText())
            for (i in 0 until arr.length()) {
                val item = arr.get(i)
                if (item is JSONObject) {
                    progressMap[item.getInt("level")] = item.optInt("stars", 1)
                } else if (item is Int) {
                    progressMap[item] = 1
                }
            }
        } catch (_: Exception) {}
        return progressMap
    }

    fun saveProgress(context: Context, listName: String, gameType: String, levelIndex: Int, stars: Int) {
        try {
            val progressMap = loadProgressMap(context, listName, gameType)
            val existingStars = progressMap[levelIndex] ?: 0
            if (stars > existingStars) {
                progressMap[levelIndex] = stars
            }

            val newArr = JSONArray()
            progressMap.forEach { (lvl, s) ->
                val obj = JSONObject()
                obj.put("level", lvl)
                obj.put("stars", s)
                newArr.put(obj)
            }
            getProgressFile(context, listName, gameType).writeText(newArr.toString())
            StreakManager.recordLearningActivity(context)
        } catch (_: Exception) {}
    }

    fun deleteListData(context: Context, listName: String) {
        val hash = listName.hashCode()
        deleteProgressAndSessions(context, hash)

        ALL_GAME_TYPES.forEach { gameType ->
            ALL_DIFFICULTIES.forEach { difficulty ->
                File(context.filesDir, "levels_plan_${gameType}_${difficulty}_$hash.json").delete()
            }
            File(context.filesDir, "levels_plan_${gameType}_$hash.json").delete()
        }
        File(context.filesDir, "levels_plan_$hash.json").delete()
    }

    fun resetListProgress(context: Context, listName: String) {
        deleteProgressAndSessions(context, listName.hashCode())
    }

    fun renameListData(context: Context, oldName: String, newName: String) {
        val oldHash = oldName.hashCode()
        val newHash = newName.hashCode()
        if (oldHash == newHash) return

        ALL_GAME_TYPES.forEach { gameType ->
            renameFile(
                File(context.filesDir, "levels_progress_${gameType}_$oldHash.json"),
                File(context.filesDir, "levels_progress_${gameType}_$newHash.json")
            )
            renameFile(
                File(context.filesDir, "levels_plan_${gameType}_$oldHash.json"),
                File(context.filesDir, "levels_plan_${gameType}_$newHash.json")
            )
            renameFile(
                File(context.filesDir, "session_progress_${gameType}_$oldHash.json"),
                File(context.filesDir, "session_progress_${gameType}_$newHash.json")
            )
            ALL_DIFFICULTIES.forEach { difficulty ->
                renameFile(
                    File(context.filesDir, "levels_plan_${gameType}_${difficulty}_$oldHash.json"),
                    File(context.filesDir, "levels_plan_${gameType}_${difficulty}_$newHash.json")
                )
            }
        }

        // Legacy/shared session & progress files
        renameFile(
            File(context.filesDir, "levels_progress_$oldHash.json"),
            File(context.filesDir, "levels_progress_$newHash.json")
        )
        renameFile(
            File(context.filesDir, "levels_plan_$oldHash.json"),
            File(context.filesDir, "levels_plan_$newHash.json")
        )
        renameFile(
            File(context.filesDir, "session_progress_$oldHash.json"),
            File(context.filesDir, "session_progress_$newHash.json")
        )

        context.filesDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("matching_session_${oldHash}_")) {
                val suffix = file.name.removePrefix("matching_session_${oldHash}_")
                renameFile(file, File(context.filesDir, "matching_session_${newHash}_$suffix"))
            }
        }

        // Migrate trophies
        val gamePrefs = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)
        val oldTrophiesKey = "total_trophies_$oldHash"
        if (gamePrefs.contains(oldTrophiesKey)) {
            val trophies = gamePrefs.getInt(oldTrophiesKey, 0)
            gamePrefs.edit()
                .remove(oldTrophiesKey)
                .putInt("total_trophies_$newHash", trophies)
                .apply()
        }

        // Migrate star reward keys in currency prefs
        val currencyPrefs = context.getSharedPreferences("game_currency_prefs", Context.MODE_PRIVATE)
        val editor = currencyPrefs.edit()
        var changed = false
        currencyPrefs.all.forEach { (key, value) ->
            if (value is Int && key.startsWith("stars_") && key.contains("_${oldHash}_")) {
                editor.remove(key)
                editor.putInt(key.replace("_${oldHash}_", "_${newHash}_"), value)
                changed = true
            }
        }
        if (changed) editor.apply()
    }

    private fun deleteProgressAndSessions(context: Context, hash: Int) {
        ALL_GAME_TYPES.forEach { gameType ->
            File(context.filesDir, "levels_progress_${gameType}_$hash.json").delete()
            File(context.filesDir, "session_progress_${gameType}_$hash.json").delete()
        }
        File(context.filesDir, "levels_progress_$hash.json").delete()
        File(context.filesDir, "session_progress_$hash.json").delete()

        context.filesDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("matching_session_${hash}_")) {
                file.delete()
            }
        }

        val gamePrefs = context.getSharedPreferences("game_prefs", Context.MODE_PRIVATE)
        gamePrefs.edit().remove("total_trophies_$hash").apply()

        val currencyPrefs = context.getSharedPreferences("game_currency_prefs", Context.MODE_PRIVATE)
        val editor = currencyPrefs.edit()
        var changed = false
        currencyPrefs.all.keys.forEach { key ->
            if (key.startsWith("stars_") && key.contains("_${hash}_")) {
                editor.remove(key)
                changed = true
            }
        }
        if (changed) editor.apply()
    }

    private fun renameFile(oldFile: File, newFile: File) {
        if (oldFile.exists()) {
            if (newFile.exists()) newFile.delete()
            oldFile.renameTo(newFile)
        }
    }
}
