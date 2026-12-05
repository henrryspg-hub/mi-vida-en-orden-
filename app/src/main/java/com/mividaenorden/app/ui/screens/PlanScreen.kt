package com.mividaenorden.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mividaenorden.app.data.AppData
import com.mividaenorden.app.data.Habit
import com.mividaenorden.app.data.StatsCalculator
import com.mividaenorden.app.ui.components.AppCard
import com.mividaenorden.app.ui.components.HabitCheckBox
import com.mividaenorden.app.ui.components.HabitIconBadge
import com.mividaenorden.app.ui.theme.LocalAppPalette
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlanScreen(
    data: AppData,
    onToggleHabit: (String, LocalDate) -> Unit,
    onToggleTask: (String) -> Unit,
    onOpenFocus: (Habit?) -> Unit,
    onOpenRoutine: (Habit, Int) -> Unit
) {
    val p = LocalAppPalette.current
    val haptic = LocalHapticFeedback.current
    val today = remember { LocalDate.now() }
    var selectedDate by remember { mutableStateOf(today) }
    var weekCollapsed by remember { mutableStateOf(false) }

    val weekStart = remember(selectedDate) {
        selectedDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
    val weekEnd = remember(weekStart) { weekStart.plusDays(6) }

    val weeklyScheduledTotal = remember(data.habits, weekStart) {
        (0..6).sumOf { i ->
            StatsCalculator.scheduledHabitsForDate(data.habits, weekStart.plusDays(i.toLong())).size
        }.coerceAtLeast(1)
    }
    val weeklyCompletedTotal = remember(data.habits, data.completions, weekStart) {
        (0..6).sumOf { i ->
            val d = weekStart.plusDays(i.toLong())
            StatsCalculator.scheduledHabitsForDate(data.habits, d).count {
                StatsCalculator.isCompletedOn(data.completions, it.id, d)
            }
        }
    }

    val dayHabits = remember(data.habits, selectedDate) {
        StatsCalculator.scheduledHabitsForDate(data.habits, selectedDate)
    }
    val dayTasks = remember(data.tasks, selectedDate) {
        data.tasks.filter { it.dueDateIso == selectedDate.toString() }
    }

    val dayShortLabels = listOf("lun", "mar", "mié", "jue", "vie", "sáb", "dom")

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Month & year header
        item {
            Text(
                text = StatsCalculator.formatSpanishMonthYear(selectedDate),
                color = p.textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // Week range + controls
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${StatsCalculator.formatShortMonthDay(weekStart)} - ${StatsCalculator.formatShortMonthDay(weekEnd)}",
                    color = p.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = p.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$weeklyCompletedTotal/$weeklyScheduledTotal",
                            color = p.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    RoundControlButton(
                        icon = if (weekCollapsed) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                        onClick = { weekCollapsed = !weekCollapsed }
                    )
                    RoundControlButton(
                        icon = Icons.Rounded.ChevronLeft,
                        onClick = { selectedDate = selectedDate.minusWeeks(1) }
                    )
                    RoundControlButton(
                        icon = Icons.Rounded.ChevronRight,
                        onClick = { selectedDate = selectedDate.plusWeeks(1) }
                    )
                }
            }
        }

        // 7-day selector strip
        if (!weekCollapsed) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (i in 0..6) {
                        val d = weekStart.plusDays(i.toLong())
                        val isSelected = d == selectedDate
                        val sched = StatsCalculator.scheduledHabitsForDate(data.habits, d)
                        val allDone = sched.isNotEmpty() && sched.all {
                            StatsCalculator.isCompletedOn(data.completions, it.id, d)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) p.accent else p.card)
                                .combinedClickable(
                                    onClick = { selectedDate = d },
                                    onLongClick = {
                                        selectedDate = d
                                        val firstHabit = sched.firstOrNull()
                                        if (firstHabit != null) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onOpenRoutine(firstHabit, d.dayOfWeek.value)
                                        }
                                    }
                                )
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = dayShortLabels[i],
                                    color = if (isSelected) Color.White.copy(alpha = 0.9f) else p.textSecondary,
                                    fontSize = 12.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = d.dayOfMonth.toString(),
                                    color = if (isSelected) Color.White else p.textPrimary,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                when {
                                    allDone -> Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else p.accentBright,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    sched.isNotEmpty() -> Box(
                                        modifier = Modifier
                                            .width(14.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (isSelected) Color.White else p.accent)
                                    )
                                    else -> Box(
                                        modifier = Modifier
                                            .width(10.dp)
                                            .height(3.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(p.border)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section label
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "A CUALQUIER HORA",
                color = p.textSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            )
        }

        if (dayHabits.isEmpty() && dayTasks.isEmpty()) {
            item {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(p.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SelfImprovement,
                                contentDescription = null,
                                tint = p.accentBright
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(
                                text = "Día de descanso",
                                color = p.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Sin rutina de ejercicio programada para este día.",
                                color = p.textSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        } else {
            items(dayHabits, key = { it.id }) { habit ->
                val done = StatsCalculator.isCompletedOn(data.completions, habit.id, selectedDate)
                val canMark = StatsCalculator.canMarkHabitOnDate(
                    habit = habit,
                    date = selectedDate,
                    today = today,
                    smartLockEnabled = data.settings.smartDayLockEnabled
                )
                val routineCount = habit.routineByDay[selectedDate.dayOfWeek.value].orEmpty().size
                AppCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { onOpenFocus(habit) },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenRoutine(habit, selectedDate.dayOfWeek.value)
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HabitIconBadge(iconKey = habit.iconKey)
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = habit.name,
                                color = p.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = p.accentBright,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (routineCount > 0) {
                                        "${habit.durationMinutes} min · $routineCount ejercicio(s)"
                                    } else {
                                        "${habit.durationMinutes} min · Mantén presionado para rutina"
                                    },
                                    color = p.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        HabitCheckBox(
                            checked = done,
                            locked = !canMark,
                            onToggle = { onToggleHabit(habit.id, selectedDate) }
                        )
                    }
                }
            }

            items(dayTasks, key = { it.id }) { task ->
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                color = p.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Tarea · ${task.category}",
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        HabitCheckBox(
                            checked = task.isCompleted,
                            onToggle = { onToggleTask(task.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoundControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val p = LocalAppPalette.current
    Surface(
        shape = CircleShape,
        color = p.cardElevated,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = p.textSecondary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
