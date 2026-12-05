package com.mividaenorden.app.data

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale
import kotlin.math.roundToInt

data class PeriodStats(
    val completedCount: Int,
    val bestStreak: Int,
    val currentStreak: Int,
    val completionRatePercent: Int,
    val windowCompletionPercent: Int,
    val weekdayCounts: List<Int>, // 7 entries: Lun..Dom
    val activeDays: Int,
    val perfectDays: Int,
    val perWeekAverage: Float,
    val bestMonthName: String,
    val timesThisWeek: Int,
    val timesThisMonth: Int,
    val timesThisYear: Int,
    val timesAll: Int,
    val habitualHourLabel: String?,
    val streakEvolution: List<Pair<LocalDate, Int>>
)

object StatsCalculator {
    private val spanishLocale = Locale("es", "ES")

    fun isScheduledOn(habit: Habit, date: LocalDate): Boolean {
        return date.dayOfWeek.value in habit.scheduledDays
    }

    fun canMarkHabitOnDate(
        habit: Habit,
        date: LocalDate,
        today: LocalDate,
        smartLockEnabled: Boolean
    ): Boolean {
        if (!smartLockEnabled) return true
        return date == today && isScheduledOn(habit, date)
    }

    fun formatScheduledDaysSpanish(days: List<Int>): String {
        val names = days.sorted().map { d ->
            when (d) {
                1 -> "Lunes"
                2 -> "Martes"
                3 -> "Miércoles"
                4 -> "Jueves"
                5 -> "Viernes"
                6 -> "Sábado"
                else -> "Domingo"
            }
        }
        return when (names.size) {
            0 -> "ningún día"
            1 -> names[0]
            else -> names.dropLast(1).joinToString(", ") + " y " + names.last()
        }
    }

    fun lockReasonMessage(habit: Habit, date: LocalDate, today: LocalDate): String {
        val daysLabel = formatScheduledDaysSpanish(habit.scheduledDays)
        return when {
            !isScheduledOn(habit, date) ->
                "Bloqueado: ${habit.name} solo corresponde los $daysLabel"
            date.isAfter(today) ->
                "Bloqueado: aún no es ese día. Solo puedes marcar hoy si corresponde"
            date.isBefore(today) ->
                "Bloqueado: no puedes marcar días pasados (${habit.name}: $daysLabel)"
            else -> ""
        }
    }

    fun scheduledHabitsForDate(habits: List<Habit>, date: LocalDate): List<Habit> {
        return habits.filter { isScheduledOn(it, date) }
    }

    fun isCompletedOn(completions: List<HabitCompletion>, habitId: String, date: LocalDate): Boolean {
        val iso = date.toString()
        return completions.any { it.habitId == habitId && it.dateIso == iso }
    }

    fun dailyCompletionPercent(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        date: LocalDate
    ): Int {
        val scheduled = scheduledHabitsForDate(habits, date)
        if (scheduled.isEmpty()) {
            // Rest day (e.g. Domingo): 100% if no workouts needed or count any completed
            val doneAny = completions.any { it.dateIso == date.toString() }
            return if (doneAny) 100 else 0
        }
        val doneCount = scheduled.count { isCompletedOn(completions, it.id, date) }
        return ((doneCount * 100f) / scheduled.size).roundToInt().coerceIn(0, 100)
    }

    fun habitWeeklyProgressPercent(
        habit: Habit,
        completions: List<HabitCompletion>,
        weekStart: LocalDate
    ): Int {
        val target = habit.scheduledDays.size.coerceAtLeast(1)
        var done = 0
        for (i in 0..6) {
            val d = weekStart.plusDays(i.toLong())
            if (isCompletedOn(completions, habit.id, d)) {
                done++
            }
        }
        return ((done * 100f) / target).roundToInt().coerceIn(0, 100)
    }

    fun habitStreakWeeks(
        habit: Habit,
        completions: List<HabitCompletion>,
        today: LocalDate
    ): Int {
        val currentWeekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        var streak = 0
        var checkWeek = currentWeekStart

        // Check current week first: if at least 1 scheduled day done or partial, count if full or still in progress
        val currentDone = (0..6).count { i ->
            val d = checkWeek.plusDays(i.toLong())
            isScheduledOn(habit, d) && isCompletedOn(completions, habit.id, d)
        }
        val required = habit.scheduledDays.size.coerceAtLeast(1)
        if (currentDone >= required) {
            streak++
        }
        checkWeek = checkWeek.minusWeeks(1)

        var guard = 0
        while (guard < 104) {
            val done = (0..6).count { i ->
                val d = checkWeek.plusDays(i.toLong())
                isScheduledOn(habit, d) && isCompletedOn(completions, habit.id, d)
            }
            if (done >= required) {
                streak++
                checkWeek = checkWeek.minusWeeks(1)
            } else {
                break
            }
            guard++
        }
        if (streak == 0 && currentDone > 0) {
            streak = 1
        }
        return streak
    }

    fun computeStats(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        selectedHabitId: String?,
        windowDays: Int,
        today: LocalDate
    ): PeriodStats {
        val filteredHabits = if (selectedHabitId == null) {
            habits
        } else {
            habits.filter { it.id == selectedHabitId }
        }
        val filteredCompletions = if (selectedHabitId == null) {
            completions
        } else {
            completions.filter { it.habitId == selectedHabitId }
        }

        val completionDates = filteredCompletions.mapNotNull {
            runCatching { LocalDate.parse(it.dateIso) }.getOrNull()
        }
        val completionDateSet = completionDates.toSet()

        // Earliest tracking date
        val earliestDate = completionDates.minOrNull() ?: today.minusDays(6)
        val rangeStart = if (earliestDate.isAfter(today.minusDays(windowDays.toLong() - 1))) {
            earliestDate
        } else {
            today.minusDays(windowDays.toLong() - 1)
        }

        // Scheduled occurrences in window
        var scheduledOpportunities = 0
        var completedOpportunities = 0
        var cursor = rangeStart
        while (!cursor.isAfter(today)) {
            val dayScheduled = filteredHabits.filter { isScheduledOn(it, cursor) }
            scheduledOpportunities += dayScheduled.size
            completedOpportunities += dayScheduled.count { isCompletedOn(filteredCompletions, it.id, cursor) }
            cursor = cursor.plusDays(1)
        }
        val windowPercent = if (scheduledOpportunities > 0) {
            ((completedOpportunities * 100f) / scheduledOpportunities).roundToInt().coerceIn(0, 100)
        } else 0

        // Overall scheduled completion rate since earliestDate (or last 7 days minimum)
        val overallStart = if (earliestDate.isBefore(today.minusDays(6))) earliestDate else today.minusDays(6)
        var totalScheduled = 0
        var totalDoneOnScheduled = 0
        var cur2 = overallStart
        while (!cur2.isAfter(today)) {
            val daySched = filteredHabits.filter { isScheduledOn(it, cur2) }
            totalScheduled += daySched.size
            totalDoneOnScheduled += daySched.count { isCompletedOn(filteredCompletions, it.id, cur2) }
            cur2 = cur2.plusDays(1)
        }
        val overallRate = if (totalScheduled > 0) {
            ((totalDoneOnScheduled * 100f) / totalScheduled).roundToInt().coerceIn(0, 100)
        } else 0

        // Streak calculation across scheduled days (rest days don't break streak!)
        val streakStart = earliestDate.minusDays(1)
        var bestStreak = 0
        var runningStreak = 0
        var perfectDays = 0
        var d = streakStart
        val evolution = mutableListOf<Pair<LocalDate, Int>>()
        val evoStart = today.minusDays(89)

        while (!d.isAfter(today)) {
            val sched = filteredHabits.filter { isScheduledOn(it, d) }
            val anyDone = filteredCompletions.any { it.dateIso == d.toString() }
            if (sched.isNotEmpty()) {
                val allDone = sched.all { isCompletedOn(filteredCompletions, it.id, d) }
                if (allDone) {
                    runningStreak++
                    perfectDays++
                    if (runningStreak > bestStreak) bestStreak = runningStreak
                } else if (d.isBefore(today)) {
                    runningStreak = 0
                }
            } else if (anyDone) {
                runningStreak++
                perfectDays++
                if (runningStreak > bestStreak) bestStreak = runningStreak
            }
            if (!d.isBefore(evoStart)) {
                evolution.add(d to runningStreak)
            }
            d = d.plusDays(1)
        }

        // Fill evolution if earliestDate was after evoStart
        val fullEvolution = if (evolution.size < 14) {
            val filled = mutableListOf<Pair<LocalDate, Int>>()
            val map = evolution.toMap()
            var e = evoStart
            while (!e.isAfter(today)) {
                filled.add(e to (map[e] ?: 0))
                e = e.plusDays(1)
            }
            filled
        } else {
            evolution
        }

        // Current streak: check backwards from today (if today isn't done yet, check yesterday)
        val currentStreak = computeCurrentStreak(filteredHabits, filteredCompletions, today, earliestDate)

        // Weekday counts
        val weekdayCounts = IntArray(7)
        completionDates.forEach { date ->
            val idx = date.dayOfWeek.value - 1
            if (idx in 0..6) weekdayCounts[idx]++
        }

        val activeDays = completionDateSet.size
        val weeksSpan = ((today.toEpochDay() - overallStart.toEpochDay()).coerceAtLeast(6) / 7f).coerceAtLeast(1f)
        val perWeekAvg = (filteredCompletions.size / weeksSpan)

        // Best month
        val monthGroups = completionDates.groupBy { it.month }
        val bestMonth = monthGroups.maxByOrNull { it.value.size }?.key
        val bestMonthName = bestMonth?.getDisplayName(TextStyle.FULL, spanishLocale)
            ?.lowercase(spanishLocale) ?: "—"

        // Times completed counts
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val timesWeek = completionDates.count { !it.isBefore(weekStart) && !it.isAfter(today) }
        val timesMonth = completionDates.count { it.year == today.year && it.month == today.month }
        val timesYear = completionDates.count { it.year == today.year }
        val timesAll = filteredCompletions.size

        // Habitual hour
        val habitualHourLabel = if (filteredCompletions.size >= 2) {
            val hours = filteredCompletions.map {
                Instant.ofEpochMilli(it.completedAtEpochMs)
                    .atZone(ZoneId.systemDefault())
                    .hour
            }
            val peakHour = hours.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: 18
            val nextHour = (peakHour + 1) % 24
            String.format(Locale.US, "%02d:00 - %02d:00", peakHour, nextHour)
        } else {
            null
        }

        return PeriodStats(
            completedCount = timesAll,
            bestStreak = bestStreak,
            currentStreak = currentStreak,
            completionRatePercent = overallRate,
            windowCompletionPercent = windowPercent,
            weekdayCounts = weekdayCounts.toList(),
            activeDays = activeDays,
            perfectDays = perfectDays,
            perWeekAverage = perWeekAvg,
            bestMonthName = bestMonthName,
            timesThisWeek = timesWeek,
            timesThisMonth = timesMonth,
            timesThisYear = timesYear,
            timesAll = timesAll,
            habitualHourLabel = habitualHourLabel,
            streakEvolution = fullEvolution
        )
    }

    private fun computeCurrentStreak(
        habits: List<Habit>,
        completions: List<HabitCompletion>,
        today: LocalDate,
        earliestDate: LocalDate
    ): Int {
        if (completions.isEmpty()) return 0
        var streak = 0
        var cursor = today

        // Today may not be completed yet; if scheduled and not done, allow checking from yesterday
        val todaySched = habits.filter { isScheduledOn(it, today) }
        val todayDone = if (todaySched.isNotEmpty()) {
            todaySched.all { isCompletedOn(completions, it.id, today) }
        } else {
            completions.any { it.dateIso == today.toString() }
        }
        if (todayDone) {
            streak++
        }
        cursor = cursor.minusDays(1)

        val floorDate = if (earliestDate.isBefore(today.minusDays(365))) today.minusDays(365) else earliestDate
        while (!cursor.isBefore(floorDate)) {
            val sched = habits.filter { isScheduledOn(it, cursor) }
            val anyDone = completions.any { it.dateIso == cursor.toString() }
            if (sched.isNotEmpty()) {
                val allDone = sched.all { isCompletedOn(completions, it.id, cursor) }
                if (allDone) {
                    streak++
                } else {
                    break
                }
            } else if (anyDone) {
                streak++
            }
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun formatSpanishDateTitle(date: LocalDate): String {
        val dayName = date.dayOfWeek.getDisplayName(TextStyle.FULL, spanishLocale)
            .replaceFirstChar { it.titlecase(spanishLocale) }
        val monthShort = date.month.getDisplayName(TextStyle.SHORT, spanishLocale).replace(".", "")
        return "$dayName, ${date.dayOfMonth} $monthShort"
    }

    fun formatSpanishMonthYear(date: LocalDate): String {
        val monthFull = date.month.getDisplayName(TextStyle.FULL, spanishLocale).lowercase(spanishLocale)
        return "$monthFull de ${date.year}"
    }

    fun formatShortDayName(dayOfWeek: DayOfWeek): String {
        return when (dayOfWeek) {
            DayOfWeek.MONDAY -> "LUN"
            DayOfWeek.TUESDAY -> "MAR"
            DayOfWeek.WEDNESDAY -> "MIÉ"
            DayOfWeek.THURSDAY -> "JUE"
            DayOfWeek.FRIDAY -> "VIE"
            DayOfWeek.SATURDAY -> "SÁB"
            DayOfWeek.SUNDAY -> "DOM"
        }
    }

    fun formatShortMonthDay(date: LocalDate): String {
        val m = date.month.getDisplayName(TextStyle.SHORT, spanishLocale).replace(".", "")
        return "${date.dayOfMonth} $m"
    }
}
