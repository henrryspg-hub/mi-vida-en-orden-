package com.mividaenorden.app.data

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class AppRepository(context: Context) {
    private val file = File(context.filesDir, "mi_vida_en_orden_data.json")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun load(): AppData {
        if (!file.exists()) {
            val initial = createInitialData()
            save(initial)
            return initial
        }
        return try {
            val raw = file.readText()
            val decoded = json.decodeFromString<AppData>(raw)
            if (decoded.habits.isEmpty()) {
                decoded.copy(habits = DefaultRoutine.weeklyWorkoutHabits(decoded.settings.defaultWorkoutMinutes))
            } else {
                decoded
            }
        } catch (_: Exception) {
            val fallback = createInitialData()
            save(fallback)
            fallback
        }
    }

    fun save(data: AppData) {
        try {
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(json.encodeToString(data))
            if (file.exists()) {
                file.delete()
            }
            tmp.renameTo(file)
        } catch (_: Exception) {
            // Ignore transient IO failures gracefully
        }
    }

    fun exportJson(data: AppData): String = json.encodeToString(data)

    fun importJson(raw: String): AppData? {
        return try {
            json.decodeFromString<AppData>(raw)
        } catch (_: Exception) {
            null
        }
    }

    private fun createInitialData(): AppData {
        return AppData(
            habits = DefaultRoutine.weeklyWorkoutHabits(60),
            completions = emptyList(),
            tasks = emptyList(),
            notes = emptyList(),
            settings = UserSettings(),
            focusState = FocusTimerState(
                targetDurationSeconds = 3600,
                remainingSecondsWhenPaused = 3600
            )
        )
    }
}
