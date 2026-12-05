package com.mividaenorden.app.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.mividaenorden.app.data.AppData
import com.mividaenorden.app.data.AppRepository
import com.mividaenorden.app.data.DailyNote
import com.mividaenorden.app.data.DefaultRoutine
import com.mividaenorden.app.data.FocusTimerState
import com.mividaenorden.app.data.Habit
import com.mividaenorden.app.data.HabitCompletion
import com.mividaenorden.app.data.RoomCatalog
import com.mividaenorden.app.data.StatsCalculator
import com.mividaenorden.app.data.TodoTask
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = AppRepository(application)

    private val _data = MutableStateFlow(repo.load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private val _remainingSeconds = MutableStateFlow(computeInitialRemaining(_data.value.focusState))
    val remainingSeconds: StateFlow<Int> = _remainingSeconds.asStateFlow()

    private val _focusCompletedBanner = MutableStateFlow<String?>(null)
    val focusCompletedBanner: StateFlow<String?> = _focusCompletedBanner.asStateFlow()

    init {
        viewModelScope.launch {
            while (true) {
                val fs = _data.value.focusState
                if (fs.isRunning && fs.endTimeEpochMs != null) {
                    val rem = ((fs.endTimeEpochMs - System.currentTimeMillis()) / 1000L).toInt()
                    if (rem <= 0) {
                        onTimerFinishedNaturally()
                    } else {
                        _remainingSeconds.value = rem
                    }
                } else {
                    _remainingSeconds.value = fs.remainingSecondsWhenPaused
                }
                delay(500L)
            }
        }
    }

    private fun computeInitialRemaining(fs: FocusTimerState): Int {
        return if (fs.isRunning && fs.endTimeEpochMs != null) {
            ((fs.endTimeEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
        } else {
            fs.remainingSecondsWhenPaused
        }
    }

    private fun updateAndSave(transform: (AppData) -> AppData) {
        val next = transform(_data.value)
        _data.value = next
        repo.save(next)
    }

    fun toggleHabitCompletion(habitId: String, date: LocalDate) {
        val iso = date.toString()
        updateAndSave { current ->
            val exists = current.completions.any { it.habitId == habitId && it.dateIso == iso }
            if (exists) {
                val nextCompletions = current.completions.filterNot {
                    it.habitId == habitId && it.dateIso == iso
                }
                val nextCoins = (current.settings.coins - 10).coerceAtLeast(0)
                current.copy(
                    completions = nextCompletions,
                    settings = current.settings.copy(coins = nextCoins)
                )
            } else {
                val habit = current.habits.find { it.id == habitId }
                val completion = HabitCompletion(
                    habitId = habitId,
                    dateIso = iso,
                    completedAtEpochMs = System.currentTimeMillis(),
                    durationMinutes = habit?.durationMinutes ?: current.settings.defaultWorkoutMinutes
                )
                current.copy(
                    completions = current.completions + completion,
                    settings = current.settings.copy(coins = current.settings.coins + 10)
                )
            }
        }
    }

    fun markHabitCompletedIfNeeded(habitId: String, date: LocalDate, durationMinutes: Int) {
        val iso = date.toString()
        updateAndSave { current ->
            val exists = current.completions.any { it.habitId == habitId && it.dateIso == iso }
            if (exists) return@updateAndSave current
            val completion = HabitCompletion(
                habitId = habitId,
                dateIso = iso,
                completedAtEpochMs = System.currentTimeMillis(),
                durationMinutes = durationMinutes
            )
            current.copy(
                completions = current.completions + completion,
                settings = current.settings.copy(coins = current.settings.coins + 10)
            )
        }
    }

    fun saveHabit(
        existingId: String?,
        name: String,
        category: String,
        iconKey: String,
        scheduledDays: List<Int>,
        durationMinutes: Int,
        notes: String
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || scheduledDays.isEmpty()) return
        updateAndSave { current ->
            val habit = Habit(
                id = existingId ?: "habit_${UUID.randomUUID().toString().take(8)}",
                name = trimmed,
                category = category.trim().ifEmpty { "Ejercicio" },
                iconKey = iconKey,
                scheduledDays = scheduledDays.sorted(),
                durationMinutes = durationMinutes.coerceIn(5, 240),
                notes = notes.trim()
            )
            val nextHabits = if (existingId == null) {
                current.habits + habit
            } else {
                current.habits.map { if (it.id == existingId) habit else it }
            }
            current.copy(habits = nextHabits)
        }
    }

    fun deleteHabit(habitId: String) {
        updateAndSave { current ->
            current.copy(
                habits = current.habits.filterNot { it.id == habitId },
                completions = current.completions.filterNot { it.habitId == habitId }
            )
        }
    }

    fun addTask(title: String, category: String, dueDateIso: String?) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        updateAndSave { current ->
            val task = TodoTask(
                id = "task_${UUID.randomUUID().toString().take(8)}",
                title = trimmed,
                category = category.trim().ifEmpty { "Personal" },
                dueDateIso = dueDateIso
            )
            current.copy(tasks = listOf(task) + current.tasks)
        }
    }

    fun toggleTask(taskId: String) {
        updateAndSave { current ->
            var coinDelta = 0
            val nextTasks = current.tasks.map { task ->
                if (task.id == taskId) {
                    val nowDone = !task.isCompleted
                    coinDelta = if (nowDone) 5 else -5
                    task.copy(isCompleted = nowDone)
                } else task
            }
            current.copy(
                tasks = nextTasks,
                settings = current.settings.copy(
                    coins = (current.settings.coins + coinDelta).coerceAtLeast(0)
                )
            )
        }
    }

    fun deleteTask(taskId: String) {
        updateAndSave { current ->
            current.copy(tasks = current.tasks.filterNot { it.id == taskId })
        }
    }

    fun saveDailyNote(date: LocalDate, text: String) {
        val iso = date.toString()
        updateAndSave { current ->
            val filtered = current.notes.filterNot { it.dateIso == iso }
            val next = if (text.isBlank()) filtered else filtered + DailyNote(iso, text.trim())
            current.copy(notes = next)
        }
    }

    // Focus Timer Actions
    fun prepareFocusForToday(today: LocalDate = LocalDate.now()) {
        val current = _data.value
        val fs = current.focusState
        if (fs.isRunning) return
        val scheduledToday = StatsCalculator.scheduledHabitsForDate(current.habits, today)
        val firstPending = scheduledToday.firstOrNull {
            !StatsCalculator.isCompletedOn(current.completions, it.id, today)
        } ?: scheduledToday.firstOrNull() ?: current.habits.firstOrNull()

        if (firstPending != null && fs.habitId == null) {
            val secs = firstPending.durationMinutes * 60
            updateAndSave {
                it.copy(
                    focusState = it.focusState.copy(
                        habitId = firstPending.id,
                        habitName = firstPending.name,
                        targetDurationSeconds = secs,
                        remainingSecondsWhenPaused = secs
                    )
                )
            }
            _remainingSeconds.value = secs
        }
    }

    fun selectFocusHabit(habit: Habit) {
        val secs = habit.durationMinutes * 60
        updateAndSave { current ->
            current.copy(
                focusState = FocusTimerState(
                    isRunning = false,
                    habitId = habit.id,
                    habitName = habit.name,
                    targetDurationSeconds = secs,
                    remainingSecondsWhenPaused = secs,
                    endTimeEpochMs = null
                )
            )
        }
        _remainingSeconds.value = secs
    }

    fun setFocusMinutes(minutes: Int) {
        val secs = (minutes * 60).coerceAtLeast(60)
        updateAndSave { current ->
            current.copy(
                focusState = current.focusState.copy(
                    isRunning = false,
                    targetDurationSeconds = secs,
                    remainingSecondsWhenPaused = secs,
                    endTimeEpochMs = null
                )
            )
        }
        _remainingSeconds.value = secs
    }

    fun startOrResumeFocus() {
        val fs = _data.value.focusState
        if (fs.isRunning) return
        val rem = fs.remainingSecondsWhenPaused.coerceAtLeast(1)
        val endMs = System.currentTimeMillis() + rem * 1000L
        updateAndSave { current ->
            current.copy(
                focusState = current.focusState.copy(
                    isRunning = true,
                    endTimeEpochMs = endMs
                )
            )
        }
    }

    fun pauseFocus() {
        val fs = _data.value.focusState
        if (!fs.isRunning) return
        val rem = if (fs.endTimeEpochMs != null) {
            ((fs.endTimeEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
        } else {
            fs.remainingSecondsWhenPaused
        }
        updateAndSave { current ->
            current.copy(
                focusState = current.focusState.copy(
                    isRunning = false,
                    remainingSecondsWhenPaused = rem,
                    endTimeEpochMs = null
                )
            )
        }
        _remainingSeconds.value = rem
    }

    fun resetFocus() {
        updateAndSave { current ->
            val target = current.focusState.targetDurationSeconds
            current.copy(
                focusState = current.focusState.copy(
                    isRunning = false,
                    remainingSecondsWhenPaused = target,
                    endTimeEpochMs = null
                )
            )
        }
        _remainingSeconds.value = _data.value.focusState.targetDurationSeconds
    }

    fun finishFocusNow() {
        val fs = _data.value.focusState
        val today = LocalDate.now()
        val elapsedMins = ((fs.targetDurationSeconds - _remainingSeconds.value) / 60)
            .coerceAtLeast(1)
        if (fs.habitId != null) {
            markHabitCompletedIfNeeded(fs.habitId, today, elapsedMins)
        }
        val label = fs.habitName ?: "Entrenamiento"
        resetFocus()
        _focusCompletedBanner.value = "¡$label completado! +10 monedas"
    }

    private fun onTimerFinishedNaturally() {
        val fs = _data.value.focusState
        val today = LocalDate.now()
        val mins = (fs.targetDurationSeconds / 60).coerceAtLeast(1)
        if (fs.habitId != null) {
            markHabitCompletedIfNeeded(fs.habitId, today, mins)
        }
        val label = fs.habitName ?: "Sesión Focus"
        resetFocus()
        vibrateSuccess()
        _focusCompletedBanner.value = "¡1 hora completada! $label marcado como hecho (+10 monedas)"
    }

    fun clearFocusBanner() {
        _focusCompletedBanner.value = null
    }

    private fun vibrateSuccess() {
        try {
            val ctx = getApplication<Application>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator?.vibrate(
                    VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                @Suppress("DEPRECATION")
                val v = ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                v?.vibrate(VibrationEffect.createOneShot(450, VibrationEffect.DEFAULT_AMPLITUDE))
            }
        } catch (_: Exception) {
        }
    }

    // Room / Gamification
    fun unlockRoomItem(itemId: String): Boolean {
        val catalogItem = RoomCatalog.items.find { it.id == itemId } ?: return false
        val current = _data.value
        if (itemId in current.settings.unlockedRoomItemIds) return true
        if (current.settings.coins < catalogItem.cost) return false
        updateAndSave {
            it.copy(
                settings = it.settings.copy(
                    coins = it.settings.coins - catalogItem.cost,
                    unlockedRoomItemIds = it.settings.unlockedRoomItemIds + itemId
                )
            )
        }
        return true
    }

    // Settings
    fun updateUsername(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        updateAndSave { it.copy(settings = it.settings.copy(username = trimmed)) }
    }

    fun updateAppStyle(style: String) {
        updateAndSave { it.copy(settings = it.settings.copy(appStyle = style)) }
    }

    fun updateAccentColor(key: String) {
        updateAndSave { it.copy(settings = it.settings.copy(accentColorKey = key)) }
    }

    fun updateDefaultWorkoutMinutes(minutes: Int) {
        val m = minutes.coerceIn(15, 180)
        updateAndSave { current ->
            current.copy(
                settings = current.settings.copy(defaultWorkoutMinutes = m),
                focusState = if (!current.focusState.isRunning) {
                    current.focusState.copy(
                        targetDurationSeconds = m * 60,
                        remainingSecondsWhenPaused = m * 60
                    )
                } else current.focusState
            )
        }
    }

    fun resetWeeklyRoutine() {
        updateAndSave { current ->
            val defaultHabits = DefaultRoutine.weeklyWorkoutHabits(current.settings.defaultWorkoutMinutes)
            val customNonWorkout = current.habits.filter {
                it.id !in defaultHabits.map { d -> d.id }
            }
            current.copy(habits = defaultHabits + customNonWorkout)
        }
    }

    fun exportBackupJson(): String = repo.exportJson(_data.value)

    fun importBackupJson(raw: String): Boolean {
        val decoded = repo.importJson(raw) ?: return false
        _data.value = decoded
        repo.save(decoded)
        return true
    }
}
