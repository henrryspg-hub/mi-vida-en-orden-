package com.mividaenorden.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mividaenorden.app.data.AppData
import com.mividaenorden.app.data.Habit
import com.mividaenorden.app.data.StatsCalculator
import com.mividaenorden.app.ui.components.AppCard
import com.mividaenorden.app.ui.components.HabitCheckBox
import com.mividaenorden.app.ui.components.HabitIconBadge
import com.mividaenorden.app.ui.components.ScallopedPercentBadge
import com.mividaenorden.app.ui.theme.LocalAppPalette
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

enum class HoyScope(val label: String) {
    SEMANA("Semana"),
    MES("Mes"),
    ANIO("Año")
}

@Composable
fun HoyScreen(
    data: AppData,
    remainingFocusSeconds: Int,
    onToggleHabit: (String, LocalDate) -> Unit,
    onOpenFocus: (Habit?) -> Unit,
    onOpenRoutine: (Habit, Int) -> Unit,
    onSaveHabit: (String?, String, String, String, List<Int>, Int, String) -> Unit,
    onDeleteHabit: (String) -> Unit,
    onSaveNote: (LocalDate, String) -> Unit
) {
    val p = LocalAppPalette.current
    val today = remember { LocalDate.now() }
    val weekStart = remember(today) { today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }

    var scope by remember { mutableStateOf(HoyScope.SEMANA) }
    var selectedCategory by remember { mutableStateOf("Todos") }
    var onlyTodayFilter by remember { mutableStateOf(false) }
    var cardsCollapsed by remember { mutableStateOf(false) }

    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }

    val categories = remember(data.habits) {
        listOf("Todos") + data.habits.map { it.category }.distinct()
    }

    val scheduledToday = remember(data.habits, today) {
        StatsCalculator.scheduledHabitsForDate(data.habits, today)
    }

    val todayPercent = remember(data.habits, data.completions, today) {
        StatsCalculator.dailyCompletionPercent(data.habits, data.completions, today)
    }

    val displayedHabits = remember(data.habits, selectedCategory, onlyTodayFilter, today) {
        val byCat = if (selectedCategory == "Todos") {
            data.habits
        } else {
            data.habits.filter { it.category == selectedCategory }
        }
        val filtered = if (onlyTodayFilter) {
            byCat.filter { StatsCalculator.isScheduledOn(it, today) }
        } else {
            // Put today's scheduled exercises first!
            byCat.sortedByDescending { StatsCalculator.isScheduledOn(it, today) }
        }
        filtered
    }

    val isFocusRunning = data.focusState.isRunning
    val focusButtonLabel = if (isFocusRunning) {
        val m = remainingFocusSeconds / 60
        val s = remainingFocusSeconds % 60
        String.format("%02d:%02d", m, s)
    } else {
        "Focus"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Hoy",
                    color = p.textPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleIconButton(
                        icon = Icons.Rounded.EditNote,
                        contentDescription = "Notas del día",
                        onClick = { showNoteDialog = true }
                    )
                    CircleIconButton(
                        icon = if (cardsCollapsed) Icons.Rounded.UnfoldMore else Icons.Rounded.UnfoldLess,
                        contentDescription = "Expandir o contraer",
                        onClick = { cardsCollapsed = !cardsCollapsed }
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isFocusRunning) p.accentSoft else p.cardElevated,
                        border = BorderStroke(1.dp, if (isFocusRunning) p.accent else p.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenFocus(scheduledToday.firstOrNull()) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = "Focus",
                                tint = if (isFocusRunning) p.accentBright else p.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = focusButtonLabel,
                                color = if (isFocusRunning) p.accentBright else p.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = p.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                editingHabit = null
                                showHabitDialog = true
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Nuevo",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Nuevo",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Subtitle
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = p.accentBright,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "Progreso, no perfección.",
                    color = p.textSecondary,
                    fontSize = 13.sp
                )
            }
        }

        // Daily summary banner card
        item {
            val pendingToday = scheduledToday.filter {
                !StatsCalculator.isCompletedOn(data.completions, it.id, today)
            }
            val headline = when {
                scheduledToday.isEmpty() && todayPercent == 0 -> "Hoy toca descanso"
                pendingToday.isEmpty() -> "¡Todo hecho hoy!"
                else -> "Hoy toca: ${pendingToday.joinToString(", ") { it.name }}"
            }

            AppCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = StatsCalculator.formatSpanishDateTitle(today),
                            color = p.textSecondary,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = headline,
                            color = p.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (pendingToday.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            val mins = pendingToday.first().durationMinutes
                            Text(
                                text = "Sesión de $mins min · Toca Focus para cronometrar",
                                color = p.accentBright,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    ScallopedPercentBadge(percent = todayPercent)
                }
            }
        }

        // Segmented Control: Semana | Mes | Año
        item {
            Surface(
                shape = RoundedCornerShape(50),
                color = p.card,
                border = BorderStroke(1.dp, p.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp)
                ) {
                    HoyScope.entries.forEach { item ->
                        val active = item == scope
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) p.accent else Color.Transparent)
                                .clickable { scope = item }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.label,
                                color = if (active) Color.White else p.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // Category Filter Chips + Only-Today toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) p.accent else p.cardElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedCategory = cat }
                        ) {
                            Text(
                                text = cat,
                                color = if (active) Color.White else p.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = if (onlyTodayFilter) p.accentSoft else p.cardElevated,
                    border = BorderStroke(1.dp, if (onlyTodayFilter) p.accent else p.border),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable { onlyTodayFilter = !onlyTodayFilter }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = "Solo lo de hoy",
                            tint = if (onlyTodayFilter) p.accentBright else p.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Habit Cards
        items(displayedHabits, key = { it.id }) { habit ->
            HabitDashboardCard(
                habit = habit,
                today = today,
                weekStart = weekStart,
                scope = scope,
                collapsed = cardsCollapsed || data.settings.appStyle == "Compacto",
                smartDayLockEnabled = data.settings.smartDayLockEnabled,
                completions = data.completions,
                onToggleDate = { d -> onToggleHabit(habit.id, d) },
                onLongPressDay = { dayOfWeek -> onOpenRoutine(habit, dayOfWeek) },
                onStartFocus = { onOpenFocus(habit) },
                onEdit = {
                    editingHabit = habit
                    showHabitDialog = true
                }
            )
        }
    }

    if (showHabitDialog) {
        HabitEditorDialog(
            habit = editingHabit,
            defaultMinutes = data.settings.defaultWorkoutMinutes,
            onDismiss = { showHabitDialog = false },
            onSave = { name, cat, iconKey, days, mins, notes ->
                onSaveHabit(editingHabit?.id, name, cat, iconKey, days, mins, notes)
                showHabitDialog = false
            },
            onDelete = editingHabit?.let { existing ->
                {
                    onDeleteHabit(existing.id)
                    showHabitDialog = false
                }
            }
        )
    }

    if (showNoteDialog) {
        val currentNote = data.notes.find { it.dateIso == today.toString() }?.text ?: ""
        DailyNoteDialog(
            initialText = currentNote,
            dateTitle = StatsCalculator.formatSpanishDateTitle(today),
            onDismiss = { showNoteDialog = false },
            onSave = { text ->
                onSaveNote(today, text)
                showNoteDialog = false
            }
        )
    }
}

@Composable
private fun CircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val p = LocalAppPalette.current
    Surface(
        shape = CircleShape,
        color = p.cardElevated,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = p.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HabitDashboardCard(
    habit: Habit,
    today: LocalDate,
    weekStart: LocalDate,
    scope: HoyScope,
    collapsed: Boolean,
    smartDayLockEnabled: Boolean,
    completions: List<com.mividaenorden.app.data.HabitCompletion>,
    onToggleDate: (LocalDate) -> Unit,
    onLongPressDay: (Int) -> Unit,
    onStartFocus: () -> Unit,
    onEdit: () -> Unit
) {
    val p = LocalAppPalette.current
    val haptic = LocalHapticFeedback.current
    val isScheduledToday = StatsCalculator.isScheduledOn(habit, today)
    val isDoneToday = StatsCalculator.isCompletedOn(completions, habit.id, today)
    val canMarkToday = StatsCalculator.canMarkHabitOnDate(habit, today, today, smartDayLockEnabled)
    val weekPercent = StatsCalculator.habitWeeklyProgressPercent(habit, completions, weekStart)
    val streakWeeks = StatsCalculator.habitStreakWeeks(habit, completions, today)
    val freqLabel = "${habit.scheduledDays.size}x/semana"

    AppCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isScheduledToday && !isDoneToday) p.accentBorder else p.border
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HabitIconBadge(iconKey = habit.iconKey)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = habit.name,
                            color = p.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isScheduledToday) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = p.accentSoft
                            ) {
                                Text(
                                    text = "Hoy",
                                    color = p.accentBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        } else if (smartDayLockEnabled) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = p.cardElevated
                            ) {
                                Text(
                                    text = StatsCalculator.formatScheduledDaysSpanish(habit.scheduledDays),
                                    color = p.textSecondary,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = p.accentBright,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${streakWeeks}sem · $freqLabel · ${habit.durationMinutes}m · ${habit.category}",
                            color = p.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(p.cardElevated)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = (weekPercent / 100f).coerceIn(0f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(p.accent)
                            )
                        }
                        Text(
                            text = "$weekPercent%",
                            color = p.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                HabitCheckBox(
                    checked = isDoneToday,
                    locked = !canMarkToday,
                    onToggle = { onToggleDate(today) }
                )
            }

            AnimatedVisibility(visible = !collapsed) {
                Column {
                    Spacer(modifier = Modifier.height(14.dp))
                    when (scope) {
                        HoyScope.SEMANA -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                for (i in 0..6) {
                                    val d = weekStart.plusDays(i.toLong())
                                    val done = StatsCalculator.isCompletedOn(completions, habit.id, d)
                                    val sched = StatsCalculator.isScheduledOn(habit, d)
                                    val isToday = d == today
                                    val hasRoutine = habit.routineByDay[d.dayOfWeek.value].orEmpty().isNotEmpty()
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    done -> p.accent
                                                    isToday -> p.accentSoft
                                                    else -> p.cardElevated
                                                }
                                            )
                                            .border(
                                                width = if (isToday) 1.5.dp else 1.dp,
                                                color = when {
                                                    isToday -> p.accentBright
                                                    sched -> p.accentBorder.copy(alpha = 0.6f)
                                                    else -> Color.Transparent
                                                },
                                                shape = RoundedCornerShape(12.dp)
                                            )
                                            .combinedClickable(
                                                onClick = { onToggleDate(d) },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onLongPressDay(d.dayOfWeek.value)
                                                }
                                            )
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = d.dayOfMonth.toString(),
                                                color = if (done) Color.White else p.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = StatsCalculator.formatShortDayName(d.dayOfWeek),
                                                color = if (done) Color.White.copy(alpha = 0.85f) else p.textSecondary,
                                                fontSize = 10.sp
                                            )
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            done -> Color.White
                                                            hasRoutine -> Color(0xFFF59E0B)
                                                            sched -> p.accentBright
                                                            else -> Color.Transparent
                                                        }
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HoyScope.MES -> {
                            val ym = YearMonth.from(today)
                            val daysInMonth = ym.lengthOfMonth()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (row in 0..4) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        for (col in 0..6) {
                                            val dayNum = row * 7 + col + 1
                                            if (dayNum <= daysInMonth) {
                                                val d = ym.atDay(dayNum)
                                                val done = StatsCalculator.isCompletedOn(completions, habit.id, d)
                                                val sched = StatsCalculator.isScheduledOn(habit, d)
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(16.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(
                                                            when {
                                                                done -> p.accent
                                                                sched -> p.accentSoft
                                                                else -> p.cardElevated
                                                            }
                                                        )
                                                        .clickable { onToggleDate(d) }
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HoyScope.ANIO -> {
                            val year = today.year
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                for (m in 1..12) {
                                    val count = completions.count {
                                        it.habitId == habit.id && it.dateIso.startsWith(
                                            String.format("%04d-%02d", year, m)
                                        )
                                    }
                                    val h = (10 + (count * 4).coerceAtMost(28)).dp
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(h)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (count > 0) p.accent else p.cardElevated)
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = m.toString(),
                                            color = p.textSecondary,
                                            fontSize = 9.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val targetDayForHint = if (isScheduledToday) today.dayOfWeek.value else habit.scheduledDays.firstOrNull() ?: today.dayOfWeek.value
                    val dayExercisesCount = habit.routineByDay[targetDayForHint].orEmpty().size
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (dayExercisesCount > 0) {
                            "📋 $dayExercisesCount ejercicio(s) en rutina · Mantén un día para editar"
                        } else {
                            "💡 Mantén presionado el día correspondiente para agregar tu rutina"
                        },
                        color = p.textSecondary,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = p.cardElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onEdit() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = "Editar",
                                    tint = p.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Editar días",
                                    color = p.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = p.accentSoft,
                            border = BorderStroke(1.dp, p.accentBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onStartFocus() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Focus",
                                    tint = p.accentBright,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "Focus ${habit.durationMinutes} min",
                                    color = p.accentBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitEditorDialog(
    habit: Habit?,
    defaultMinutes: Int,
    onDismiss: () -> Unit,
    onSave: (String, String, String, List<Int>, Int, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    val p = LocalAppPalette.current
    var name by remember { mutableStateOf(habit?.name ?: "") }
    var category by remember { mutableStateOf(habit?.category ?: "Ejercicio") }
    var iconKey by remember { mutableStateOf(habit?.iconKey ?: "triceps") }
    var selectedDays by remember { mutableStateOf(habit?.scheduledDays?.toSet() ?: setOf(1, 3, 5)) }
    var durationMinutes by remember { mutableIntStateOf(habit?.durationMinutes ?: defaultMinutes) }
    var notes by remember { mutableStateOf(habit?.notes ?: "") }

    val dayLabels = listOf(1 to "L", 2 to "M", 3 to "X", 4 to "J", 5 to "V", 6 to "S", 7 to "D")

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = {
            Text(
                text = if (habit == null) "Nuevo hábito o ejercicio" else "Editar ${habit.name}",
                color = p.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre (ej. Tríceps, Pecho, Leer)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Categoría") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Días de la semana", color = p.textSecondary, fontSize = 12.sp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dayLabels.forEach { (num, label) ->
                        val active = num in selectedDays
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) p.accent else p.cardElevated)
                                .clickable {
                                    selectedDays = if (active && selectedDays.size > 1) {
                                        selectedDays - num
                                    } else {
                                        selectedDays + num
                                    }
                                }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.White else p.textSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Text("Duración de sesión: $durationMinutes min", color = p.textSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(30, 45, 60, 90).forEach { mins ->
                        val active = durationMinutes == mins
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) p.accentSoft else p.cardElevated,
                            border = BorderStroke(1.dp, if (active) p.accent else p.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { durationMinutes = mins }
                        ) {
                            Text(
                                text = "${mins}m",
                                color = if (active) p.accentBright else p.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Eliminar hábito", color = Color(0xFFEF4444))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name, category, iconKey, selectedDays.toList(), durationMinutes, notes)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = p.accent)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

@Composable
private fun DailyNoteDialog(
    initialText: String,
    dateTitle: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    val p = LocalAppPalette.current
    var text by remember { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = {
            Text("Notas · $dateTitle", color = p.textPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Anota series, pesos o cómo te sentiste hoy") },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(text) },
                colors = ButtonDefaults.buttonColors(containerColor = p.accent)
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
