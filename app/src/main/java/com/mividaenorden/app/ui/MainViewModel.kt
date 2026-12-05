package com.mividaenorden.app.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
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
import com.mividaenorden.app.data.WorkoutExerciseItem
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

    private val _restRemainingSeconds = MutableStateFlow(computeInitialRestRemaining(_data.value.focusState))
    val restRemainingSeconds: StateFlow<Int> = _restRemainingSeconds.asStateFlow()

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

                if (fs.isRunning && fs.isResting && fs.restEndTimeEpochMs != null) {
                    val restRem = ((fs.restEndTimeEpochMs - System.currentTimeMillis()) / 1000L).toInt()
                    if (restRem <= 0) {
                        onRestTimerFinishedNaturally()
                    } else {
                        _restRemainingSeconds.value = restRem
                    }
                } else {
                    _restRemainingSeconds.value = fs.restDurationSeconds
                }
                delay(400L)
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

    private fun computeInitialRestRemaining(fs: FocusTimerState): Int {
        return if (fs.isRunning && fs.isResting && fs.restEndTimeEpochMs != null) {
            ((fs.restEndTimeEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
        } else {
            fs.restDurationSeconds
        }
    }

    private fun updateAndSave(transform: (AppData) -> AppData) {
        val next = transform(_data.value)
        _data.value = next
        repo.save(next)
    }

    fun toggleHabitCompletion(habitId: String, date: LocalDate) {
        val today = LocalDate.now()
        val current = _data.value
        val habit = current.habits.find { it.id == habitId } ?: return
        if (!StatsCalculator.canMarkHabitOnDate(habit, date, today, current.settings.smartDayLockEnabled)) {
            _focusCompletedBanner.value = StatsCalculator.lockReasonMessage(habit, date, today)
            return
        }

        val iso = date.toString()
        updateAndSave { state ->
            val exists = state.completions.any { it.habitId == habitId && it.dateIso == iso }
            if (exists) {
                val nextCompletions = state.completions.filterNot {
                    it.habitId == habitId && it.dateIso == iso
                }
                val nextCoins = (state.settings.coins - 10).coerceAtLeast(0)
                state.copy(
                    completions = nextCompletions,
                    settings = state.settings.copy(coins = nextCoins)
                )
            } else {
                val completion = HabitCompletion(
                    habitId = habitId,
                    dateIso = iso,
                    completedAtEpochMs = System.currentTimeMillis(),
                    durationMinutes = habit.durationMinutes
                )
                state.copy(
                    completions = state.completions + completion,
                    settings = state.settings.copy(coins = state.settings.coins + 10)
                )
            }
        }
    }

    fun markHabitCompletedIfNeeded(habitId: String, date: LocalDate, durationMinutes: Int): Boolean {
        val today = LocalDate.now()
        val current = _data.value
        val habit = current.habits.find { it.id == habitId } ?: return false
        if (!StatsCalculator.canMarkHabitOnDate(habit, date, today, current.settings.smartDayLockEnabled)) {
            _focusCompletedBanner.value = StatsCalculator.lockReasonMessage(habit, date, today)
            return false
        }
        val iso = date.toString()
        updateAndSave { state ->
            val exists = state.completions.any { it.habitId == habitId && it.dateIso == iso }
            if (exists) return@updateAndSave state
            val completion = HabitCompletion(
                habitId = habitId,
                dateIso = iso,
                completedAtEpochMs = System.currentTimeMillis(),
                durationMinutes = durationMinutes
            )
            state.copy(
                completions = state.completions + completion,
                settings = state.settings.copy(coins = state.settings.coins + 10)
            )
        }
        return true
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
            val existing = existingId?.let { id -> current.habits.find { it.id == id } }
            val habit = Habit(
                id = existingId ?: "habit_${UUID.randomUUID().toString().take(8)}",
                name = trimmed,
                category = category.trim().ifEmpty { "Ejercicio" },
                iconKey = iconKey,
                scheduledDays = scheduledDays.sorted(),
                durationMinutes = durationMinutes.coerceIn(5, 240),
                notes = notes.trim(),
                routineByDay = existing?.routineByDay ?: emptyMap()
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

    fun addRoutineExercise(
        habitId: String,
        dayOfWeek: Int,
        name: String,
        setsReps: String,
        restSeconds: Int = _data.value.settings.defaultRestSeconds
    ) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val item = WorkoutExerciseItem(
            id = "ex_${UUID.randomUUID().toString().take(8)}",
            name = trimmed,
            setsReps = setsReps.trim().ifEmpty { "4x12" },
            restSeconds = restSeconds.coerceIn(10, 600)
        )
        updateAndSave { current ->
            val nextHabits = current.habits.map { h ->
                if (h.id == habitId) {
                    val existingList = h.routineByDay[dayOfWeek].orEmpty()
                    val nextMap = h.routineByDay.toMutableMap()
                    nextMap[dayOfWeek] = existingList + item
                    h.copy(routineByDay = nextMap)
                } else h
            }
            current.copy(habits = nextHabits)
        }
    }

    fun updateExerciseRestSeconds(habitId: String, dayOfWeek: Int, exerciseId: String, restSeconds: Int) {
        val clamped = restSeconds.coerceIn(10, 600)
        updateAndSave { current ->
            val nextHabits = current.habits.map { h ->
                if (h.id == habitId) {
                    val list = h.routineByDay[dayOfWeek].orEmpty().map { ex ->
                        if (ex.id == exerciseId) ex.copy(restSeconds = clamped) else ex
                    }
                    val nextMap = h.routineByDay.toMutableMap()
                    nextMap[dayOfWeek] = list
                    h.copy(routineByDay = nextMap)
                } else h
            }
            current.copy(habits = nextHabits)
        }
    }

    fun toggleRoutineExerciseDone(habitId: String, dayOfWeek: Int, exerciseId: String) {
        val todayIso = LocalDate.now().toString()
        updateAndSave { current ->
            val nextHabits = current.habits.map { h ->
                if (h.id == habitId) {
                    val list = h.routineByDay[dayOfWeek].orEmpty().map { ex ->
                        if (ex.id == exerciseId) {
                            val nextDate = if (ex.isDoneOn(todayIso)) null else todayIso
                            ex.copy(lastDoneDateIso = nextDate)
                        } else ex
                    }
                    val nextMap = h.routineByDay.toMutableMap()
                    nextMap[dayOfWeek] = list
                    h.copy(routineByDay = nextMap)
                } else h
            }
            current.copy(habits = nextHabits)
        }
    }

    fun removeRoutineExercise(habitId: String, dayOfWeek: Int, exerciseId: String) {
        updateAndSave { current ->
            val nextHabits = current.habits.map { h ->
                if (h.id == habitId) {
                    val list = h.routineByDay[dayOfWeek].orEmpty().filterNot { it.id == exerciseId }
                    val nextMap = h.routineByDay.toMutableMap()
                    nextMap[dayOfWeek] = list
                    h.copy(routineByDay = nextMap)
                } else h
            }
            current.copy(habits = nextHabits)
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
        val today = LocalDate.now()
        val todayDow = today.dayOfWeek.value
        val todayIso = today.toString()
        val firstEx = habit.routineByDay[todayDow].orEmpty().firstOrNull { !it.isDoneOn(todayIso) }
            ?: habit.routineByDay[todayDow].orEmpty().firstOrNull()
        val restSecs = firstEx?.restSeconds ?: _data.value.settings.defaultRestSeconds
        updateAndSave { current ->
            current.copy(
                focusState = FocusTimerState(
                    isRunning = false,
                    habitId = habit.id,
                    habitName = habit.name,
                    targetDurationSeconds = secs,
                    remainingSecondsWhenPaused = secs,
                    endTimeEpochMs = null,
                    phase = "IDLE",
                    activeExerciseId = firstEx?.id,
                    currentSetNumber = 1,
                    totalSetsForActive = firstEx?.let { DefaultRoutine.parseSetsCount(it.setsReps) } ?: 4,
                    restDurationSeconds = restSecs,
                    isResting = false,
                    restEndTimeEpochMs = null
                )
            )
        }
        _remainingSeconds.value = secs
        _restRemainingSeconds.value = restSecs
    }

    fun startWorkoutSession(habit: Habit) {
        val today = LocalDate.now()
        val todayDow = today.dayOfWeek.value
        val todayIso = today.toString()
        val secs = habit.durationMinutes * 60
        val exercises = habit.routineByDay[todayDow].orEmpty()
        val firstPending = exercises.firstOrNull { !it.isDoneOn(todayIso) } ?: exercises.firstOrNull()
        val restSecs = firstPending?.restSeconds ?: _data.value.settings.defaultRestSeconds
        val endMs = System.currentTimeMillis() + secs * 1000L
        val phase = if (firstPending != null) "ACTIVE_SET" else "BETWEEN_EXERCISES"

        updateAndSave { current ->
            current.copy(
                focusState = FocusTimerState(
                    isRunning = true,
                    habitId = habit.id,
                    habitName = habit.name,
                    targetDurationSeconds = secs,
                    remainingSecondsWhenPaused = secs,
                    endTimeEpochMs = endMs,
                    phase = phase,
                    activeExerciseId = firstPending?.id,
                    currentSetNumber = 1,
                    totalSetsForActive = firstPending?.let { DefaultRoutine.parseSetsCount(it.setsReps) } ?: 4,
                    restDurationSeconds = restSecs,
                    isResting = false,
                    restEndTimeEpochMs = null
                )
            )
        }
        _remainingSeconds.value = secs
        _restRemainingSeconds.value = restSecs
    }

    fun completeCurrentSet() {
        val current = _data.value
        val fs = current.focusState
        val today = LocalDate.now()
        val todayDow = today.dayOfWeek.value
        val habit = current.habits.find { it.id == fs.habitId } ?: return
        val exercises = habit.routineByDay[todayDow].orEmpty()
        val activeEx = exercises.find { it.id == fs.activeExerciseId }

        if (fs.currentSetNumber < fs.totalSetsForActive) {
            val restSecs = fs.restDurationSeconds.coerceAtLeast(5)
            val restEnd = System.currentTimeMillis() + restSecs * 1000L
            updateAndSave { state ->
                state.copy(
                    focusState = state.focusState.copy(
                        isResting = true,
                        phase = "RESTING",
                        restEndTimeEpochMs = restEnd
                    )
                )
            }
            _restRemainingSeconds.value = restSecs
        } else {
            // Last set finished -> mark active exercise done for today
            val todayIso = today.toString()
            val updatedExercises = exercises.map { ex ->
                if (activeEx != null && ex.id == activeEx.id) ex.copy(lastDoneDateIso = todayIso) else ex
            }
            val allDone = updatedExercises.isNotEmpty() && updatedExercises.all { it.isDoneOn(todayIso) }
            val nextPhase = if (allDone) "COMPLETED" else "BETWEEN_EXERCISES"

            updateAndSave { state ->
                val nextHabits = state.habits.map { h ->
                    if (h.id == habit.id) {
                        val map = h.routineByDay.toMutableMap()
                        map[todayDow] = updatedExercises
                        h.copy(routineByDay = map)
                    } else h
                }
                state.copy(
                    habits = nextHabits,
                    focusState = state.focusState.copy(
                        isResting = false,
                        restEndTimeEpochMs = null,
                        phase = nextPhase,
                        activeExerciseId = null
                    )
                )
            }
            vibrateSuccess()
            if (allDone) {
                val allowed = StatsCalculator.canMarkHabitOnDate(
                    habit, today, today, current.settings.smartDayLockEnabled
                )
                if (allowed) {
                    markHabitCompletedIfNeeded(habit.id, today, habit.durationMinutes)
                }
                _focusCompletedBanner.value = "¡Rutina de ${habit.name} completada!"
            }
        }
    }

    fun skipRest() {
        val fs = _data.value.focusState
        if (!fs.isResting) return
        val nextSet = (fs.currentSetNumber + 1).coerceAtMost(fs.totalSetsForActive)
        updateAndSave { state ->
            state.copy(
                focusState = state.focusState.copy(
                    isResting = false,
                    restEndTimeEpochMs = null,
                    phase = "ACTIVE_SET",
                    currentSetNumber = nextSet
                )
            )
        }
    }

    fun addRestSeconds(extraSeconds: Int) {
        val fs = _data.value.focusState
        if (!fs.isResting || fs.restEndTimeEpochMs == null) return
        val nextEnd = fs.restEndTimeEpochMs + extraSeconds * 1000L
        updateAndSave { state ->
            state.copy(
                focusState = state.focusState.copy(restEndTimeEpochMs = nextEnd)
            )
        }
    }

    fun setRestDurationSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(10, 600)
        val todayDow = LocalDate.now().dayOfWeek.value
        updateAndSave { state ->
            val fs = state.focusState
            val nextEnd = if (fs.isResting) System.currentTimeMillis() + clamped * 1000L else fs.restEndTimeEpochMs
            val nextHabits = if (fs.habitId != null && fs.activeExerciseId != null) {
                state.habits.map { h ->
                    if (h.id == fs.habitId) {
                        val list = h.routineByDay[todayDow].orEmpty().map { ex ->
                            if (ex.id == fs.activeExerciseId) ex.copy(restSeconds = clamped) else ex
                        }
                        val map = h.routineByDay.toMutableMap()
                        map[todayDow] = list
                        h.copy(routineByDay = map)
                    } else h
                }
            } else state.habits

            state.copy(
                habits = nextHabits,
                settings = state.settings.copy(defaultRestSeconds = clamped),
                focusState = fs.copy(
                    restDurationSeconds = clamped,
                    restEndTimeEpochMs = nextEnd
                )
            )
        }
        _restRemainingSeconds.value = clamped
    }

    fun startExerciseInSession(exercise: WorkoutExerciseItem) {
        val total = DefaultRoutine.parseSetsCount(exercise.setsReps)
        val exRest = exercise.restSeconds.coerceIn(10, 600)
        updateAndSave { state ->
            val fs = state.focusState
            val shouldStartClock = !fs.isRunning
            val endMs = if (shouldStartClock) {
                System.currentTimeMillis() + fs.remainingSecondsWhenPaused.coerceAtLeast(1) * 1000L
            } else fs.endTimeEpochMs
            state.copy(
                focusState = fs.copy(
                    isRunning = true,
                    endTimeEpochMs = endMs,
                    activeExerciseId = exercise.id,
                    currentSetNumber = 1,
                    totalSetsForActive = total,
                    restDurationSeconds = exRest,
                    isResting = false,
                    restEndTimeEpochMs = null,
                    phase = "ACTIVE_SET"
                )
            )
        }
        _restRemainingSeconds.value = exRest
    }

    fun loadSuggestedExercisesForHabit(habitId: String, dayOfWeek: Int) {
        val habit = _data.value.habits.find { it.id == habitId } ?: return
        val suggestions = DefaultRoutine.suggestedExercisesFor(habit.name)
        suggestions.forEach { (name, sets, rest) ->
            addRoutineExercise(habitId, dayOfWeek, name, sets, rest)
        }
    }

    private fun onRestTimerFinishedNaturally() {
        val fs = _data.value.focusState
        val nextSet = (fs.currentSetNumber + 1).coerceAtMost(fs.totalSetsForActive)
        updateAndSave { state ->
            state.copy(
                focusState = state.focusState.copy(
                    isResting = false,
                    restEndTimeEpochMs = null,
                    phase = "ACTIVE_SET",
                    currentSetNumber = nextSet
                )
            )
        }
        vibrateSuccess()
        playBeep()
        _focusCompletedBanner.value = "¡Descanso terminado! Comienza Serie $nextSet"
    }

    private fun playBeep() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
        } catch (_: Exception) {
        }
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
        val today = LocalDate.now()
        val todayDow = today.dayOfWeek.value
        val todayIso = today.toString()
        val habit = _data.value.habits.find { it.id == fs.habitId }
        val exercises = habit?.routineByDay?.get(todayDow).orEmpty()
        val activeEx = exercises.find { it.id == fs.activeExerciseId }
            ?: exercises.firstOrNull { !it.isDoneOn(todayIso) }
            ?: exercises.firstOrNull()
        val nextPhase = when {
            fs.phase != "IDLE" -> fs.phase
            activeEx != null -> "ACTIVE_SET"
            else -> "BETWEEN_EXERCISES"
        }
        updateAndSave { current ->
            current.copy(
                focusState = current.focusState.copy(
                    isRunning = true,
                    endTimeEpochMs = endMs,
                    phase = nextPhase,
                    activeExerciseId = activeEx?.id ?: fs.activeExerciseId,
                    totalSetsForActive = activeEx?.let { DefaultRoutine.parseSetsCount(it.setsReps) }
                        ?: fs.totalSetsForActive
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
                    endTimeEpochMs = null,
                    isResting = false,
                    restEndTimeEpochMs = null,
                    phase = "IDLE",
                    currentSetNumber = 1
                )
            )
        }
        _remainingSeconds.value = _data.value.focusState.targetDurationSeconds
        _restRemainingSeconds.value = _data.value.focusState.restDurationSeconds
    }

    fun finishFocusNow() {
        val fs = _data.value.focusState
        val today = LocalDate.now()
        val elapsedMins = ((fs.targetDurationSeconds - _remainingSeconds.value) / 60)
            .coerceAtLeast(1)
        val marked = if (fs.habitId != null) {
            markHabitCompletedIfNeeded(fs.habitId, today, elapsedMins)
        } else false
        val label = fs.habitName ?: "Entrenamiento"
        resetFocus()
        if (marked) {
            _focusCompletedBanner.value = "¡$label completado! +10 monedas"
        }
    }

    private fun onTimerFinishedNaturally() {
        val fs = _data.value.focusState
        val today = LocalDate.now()
        val mins = (fs.targetDurationSeconds / 60).coerceAtLeast(1)
        val marked = if (fs.habitId != null) {
            markHabitCompletedIfNeeded(fs.habitId, today, mins)
        } else false
        val label = fs.habitName ?: "Sesión Focus"
        resetFocus()
        vibrateSuccess()
        if (marked) {
            _focusCompletedBanner.value = "¡1 hora completada! $label marcado como hecho (+10 monedas)"
        }
    }

    fun clearFocusBanner() {
        _focusCompletedBanner.value = null
    }

    fun showNotice(message: String) {
        _focusCompletedBanner.value = message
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

    fun updateSmartDayLock(enabled: Boolean) {
        updateAndSave { it.copy(settings = it.settings.copy(smartDayLockEnabled = enabled)) }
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
