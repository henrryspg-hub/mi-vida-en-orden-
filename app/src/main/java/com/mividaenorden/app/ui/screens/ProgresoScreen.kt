package com.mividaenorden.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mividaenorden.app.data.AppData
import com.mividaenorden.app.data.RoomCatalog
import com.mividaenorden.app.data.StatsCalculator
import com.mividaenorden.app.ui.components.AppCard
import com.mividaenorden.app.ui.theme.LocalAppPalette
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun ProgresoScreen(
    data: AppData,
    onUnlockRoomItem: (String) -> Boolean
) {
    val p = LocalAppPalette.current
    val today = remember { LocalDate.now() }
    var selectedHabitId by remember { mutableStateOf<String?>(null) }
    var selectedYear by remember { mutableIntStateOf(today.year) }
    var windowDays by remember { mutableIntStateOf(90) }
    var showRoomShop by remember { mutableStateOf(false) }

    val stats = remember(data.habits, data.completions, selectedHabitId, windowDays, today) {
        StatsCalculator.computeStats(
            habits = data.habits,
            completions = data.completions,
            selectedHabitId = selectedHabitId,
            windowDays = windowDays,
            today = today
        )
    }

    val filteredCompletions = remember(data.completions, selectedHabitId) {
        if (selectedHabitId == null) data.completions
        else data.completions.filter { it.habitId == selectedHabitId }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title
        item {
            Text(
                text = "Estadísticas",
                color = p.textPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        // "Mi habitación" Banner Card
        item {
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showRoomShop = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(126.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 18.dp, top = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonetizationOn,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = data.settings.coins.toString(),
                                color = p.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Mi habitación",
                            color = p.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${data.settings.unlockedRoomItemIds.size} cosas en tu habitación",
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    IsometricRoomPreview(
                        unlockedIds = data.settings.unlockedRoomItemIds,
                        modifier = Modifier
                            .width(168.dp)
                            .fillMaxHeight()
                    )
                }
            }
        }

        // Habit filter chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val allActive = selectedHabitId == null
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (allActive) p.accent else p.cardElevated,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { selectedHabitId = null }
                ) {
                    Text(
                        text = "Todos",
                        color = if (allActive) Color.White else p.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                    )
                }
                data.habits.forEach { habit ->
                    val active = selectedHabitId == habit.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) p.accent else p.cardElevated,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedHabitId = habit.id }
                    ) {
                        Text(
                            text = habit.name,
                            color = if (active) Color.White else p.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // Year Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                YearArrowButton(icon = Icons.Rounded.ChevronLeft) { selectedYear-- }
                Spacer(modifier = Modifier.width(18.dp))
                Text(
                    text = selectedYear.toString(),
                    color = p.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.width(18.dp))
                YearArrowButton(icon = Icons.Rounded.ChevronRight) { selectedYear++ }
            }
        }

        // GitHub-style Contribution Heatmap
        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                YearHeatmapGrid(
                    year = selectedYear,
                    today = today,
                    completions = filteredCompletions,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }

        // 2x2 Main Stats Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTileCard(
                        icon = Icons.Rounded.Tag,
                        iconTint = p.accentBright,
                        iconBg = p.accentSoft,
                        value = stats.completedCount.toString(),
                        label = "Completados",
                        modifier = Modifier.weight(1f)
                    )
                    StatTileCard(
                        icon = Icons.Rounded.EmojiEvents,
                        iconTint = Color(0xFF22C55E),
                        iconBg = Color(0xFF132D20),
                        value = stats.bestStreak.toString(),
                        label = "Mejor racha",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTileCard(
                        icon = Icons.Rounded.LocalFireDepartment,
                        iconTint = Color(0xFFF59E0B),
                        iconBg = Color(0xFF332312),
                        value = stats.currentStreak.toString(),
                        label = "Racha actual",
                        modifier = Modifier.weight(1f)
                    )
                    StatTileCard(
                        icon = Icons.Rounded.Percent,
                        iconTint = Color(0xFF3B82F6),
                        iconBg = Color(0xFF14243E),
                        value = "${stats.completionRatePercent}%",
                        label = "Tasa de cumplimiento",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Circular Gauge + Weekly Bar Chart
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AppCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(186.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier.size(106.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 11.dp.toPx()
                                val inset = stroke / 2f
                                val arcSize = Size(size.width - stroke, size.height - stroke)
                                drawArc(
                                    color = p.cardElevated,
                                    startAngle = 135f,
                                    sweepAngle = 270f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                val sweep = 270f * (stats.windowCompletionPercent / 100f)
                                if (sweep > 0f) {
                                    drawArc(
                                        color = p.accent,
                                        startAngle = 135f,
                                        sweepAngle = sweep,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Text(
                                text = "${stats.windowCompletionPercent}%",
                                color = p.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = p.accentSoft,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    windowDays = when (windowDays) {
                                        90 -> 30
                                        30 -> 7
                                        else -> 90
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Últimos $windowDays días",
                                    color = p.accentBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = p.accentBright,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                AppCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(186.dp)
                ) {
                    WeeklyBarChart(
                        counts = stats.weekdayCounts,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp)
                    )
                }
            }
        }

        // Habitual Hour Card
        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Hora habitual",
                            color = p.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = p.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(22.dp))
                    if (stats.habitualHourLabel == null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(p.accentSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = p.accentBright,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Aún no hay suficientes datos",
                                color = p.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = stats.habitualHourLabel,
                                color = p.accentBright,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Horario en el que sueles entrenar",
                                color = p.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // RESUMEN section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "RESUMEN",
                    color = p.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTileCard(
                        icon = Icons.Rounded.CalendarMonth,
                        iconTint = p.accentBright,
                        iconBg = p.accentSoft,
                        value = stats.activeDays.toString(),
                        label = "Días activos",
                        modifier = Modifier.weight(1f)
                    )
                    StatTileCard(
                        icon = Icons.Rounded.AutoAwesome,
                        iconTint = Color(0xFF22C55E),
                        iconBg = Color(0xFF132D20),
                        value = stats.perfectDays.toString(),
                        label = "Días perfectos",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTileCard(
                        icon = Icons.Rounded.Repeat,
                        iconTint = Color(0xFF3B82F6),
                        iconBg = Color(0xFF14243E),
                        value = String.format(Locale.US, "%.1f", stats.perWeekAverage),
                        label = "Por semana",
                        modifier = Modifier.weight(1f)
                    )
                    StatTileCard(
                        icon = Icons.Rounded.CalendarMonth,
                        iconTint = Color(0xFFF59E0B),
                        iconBg = Color(0xFF332312),
                        value = stats.bestMonthName,
                        label = "Mejor mes",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Veces completado card
        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Veces completado",
                            color = p.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircleOutline,
                                contentDescription = null,
                                tint = p.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    TimesCompletedRow("Esta semana", stats.timesThisWeek, false)
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 10.dp))
                    TimesCompletedRow("Este mes", stats.timesThisMonth, false)
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 10.dp))
                    TimesCompletedRow("Este año", stats.timesThisYear, false)
                    HorizontalDivider(color = p.border, modifier = Modifier.padding(vertical = 10.dp))
                    TimesCompletedRow("Todo", stats.timesAll, true)
                }
            }
        }

        // Racha de día perfecto banner
        item {
            AppCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = p.accentBorder,
                containerColor = Color(0xFF161224)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "RACHA DE DÍA PERFECTO",
                            color = p.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "Mejor racha ${stats.bestStreak}",
                            color = p.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    val msg = if (stats.currentStreak > 0) {
                        "🔥 ¡Llevas ${stats.currentStreak} día(s) de racha!"
                    } else {
                        "💪 Hoy puedes empezar una nueva racha"
                    }
                    Text(
                        text = msg,
                        color = p.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Evolución de tu racha chart
        item {
            AppCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Evolución de tu racha",
                            color = p.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.accentSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ShowChart,
                                contentDescription = null,
                                tint = p.accentBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    StreakEvolutionChart(
                        points = stats.streakEvolution,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                    )
                }
            }
        }
    }

    if (showRoomShop) {
        RoomShopDialog(
            coins = data.settings.coins,
            unlockedIds = data.settings.unlockedRoomItemIds,
            onUnlock = onUnlockRoomItem,
            onDismiss = { showRoomShop = false }
        )
    }
}

@Composable
private fun YearArrowButton(
    icon: ImageVector,
    onClick: () -> Unit
) {
    val p = LocalAppPalette.current
    Surface(
        shape = CircleShape,
        color = p.cardElevated,
        border = BorderStroke(1.dp, p.border),
        modifier = Modifier
            .size(34.dp)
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

@Composable
private fun StatTileCard(
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    AppCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = value,
                color = p.textPrimary,
                fontSize = 22.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                color = p.textSecondary,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun TimesCompletedRow(
    label: String,
    count: Int,
    highlight: Boolean
) {
    val p = LocalAppPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = p.textSecondary, fontSize = 14.sp)
        Text(
            text = count.toString(),
            color = if (highlight) p.accentBright else p.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun YearHeatmapGrid(
    year: Int,
    today: LocalDate,
    completions: List<com.mividaenorden.app.data.HabitCompletion>,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val spanishLocale = Locale("es", "ES")
    val countsByDate = remember(completions) {
        completions.groupingBy { it.dateIso }.eachCount()
    }

    // Show 22 weeks ending on the Sunday of the current week (or end of year if past year)
    val anchor = if (year == today.year) today else LocalDate.of(year, 12, 31)
    val endSunday = anchor.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
    val totalWeeks = 22
    val startMonday = endSunday.minusWeeks((totalWeeks - 1).toLong())
        .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    Column(modifier = modifier.fillMaxWidth()) {
        // Month labels row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            var lastMonth = -1
            for (w in 0 until totalWeeks step 4) {
                val d = startMonday.plusWeeks(w.toLong())
                val m = d.monthValue
                val label = if (m != lastMonth) {
                    lastMonth = m
                    d.month.getDisplayName(TextStyle.SHORT, spanishLocale).replace(".", "")
                } else ""
                Text(
                    text = label,
                    color = p.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (w in 0 until totalWeeks) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (dayIdx in 0..6) {
                        val d = startMonday.plusWeeks(w.toLong()).plusDays(dayIdx.toLong())
                        val count = if (d.year == year) (countsByDate[d.toString()] ?: 0) else 0
                        val cellColor = when {
                            d.year != year -> Color(0xFF121118)
                            count >= 2 -> p.accentBright
                            count == 1 -> p.accent
                            else -> Color(0xFF211F2C)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(11.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cellColor)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyBarChart(
    counts: List<Int>,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val labels = listOf("L", "M", "X", "J", "V", "S", "D")
    val maxCount = (counts.maxOrNull() ?: 1).coerceAtLeast(1)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalAlignment = Alignment.Bottom
        ) {
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = maxCount.toString(), color = p.textSecondary, fontSize = 10.sp)
                Text(text = "0", color = p.textSecondary, fontSize = 10.sp)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                counts.forEach { count ->
                    val ratio = (count.toFloat() / maxCount).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1D1B27)),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (ratio > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(ratio)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(p.accent)
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            labels.forEach { l ->
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(text = l, color = p.textSecondary, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun StreakEvolutionChart(
    points: List<Pair<LocalDate, Int>>,
    modifier: Modifier = Modifier
) {
    val p = LocalAppPalette.current
    val maxVal = (points.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    val avg = if (points.isEmpty()) 0f else points.map { it.second }.average().toFloat()
    val startLabel = points.firstOrNull()?.first?.let { StatsCalculator.formatShortMonthDay(it) } ?: ""
    val endLabel = points.lastOrNull()?.first?.let { StatsCalculator.formatShortMonthDay(it) } ?: ""

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (points.size < 2) return@Canvas
                val leftPad = 18.dp.toPx()
                val rightPad = 6.dp.toPx()
                val topPad = 8.dp.toPx()
                val bottomPad = 8.dp.toPx()
                val w = size.width - leftPad - rightPad
                val h = size.height - topPad - bottomPad

                // Dashed average line
                val avgY = topPad + h * (1f - (avg / maxVal).coerceIn(0f, 1f))
                drawLine(
                    color = p.textSecondary.copy(alpha = 0.45f),
                    start = Offset(leftPad, avgY),
                    end = Offset(leftPad + w, avgY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                )

                val linePath = Path()
                val fillPath = Path()
                points.forEachIndexed { idx, pair ->
                    val x = leftPad + (idx.toFloat() / (points.size - 1)) * w
                    val y = topPad + h * (1f - (pair.second.toFloat() / maxVal).coerceIn(0f, 1f))
                    if (idx == 0) {
                        linePath.moveTo(x, y)
                        fillPath.moveTo(x, topPad + h)
                        fillPath.lineTo(x, y)
                    } else {
                        linePath.lineTo(x, y)
                        fillPath.lineTo(x, y)
                    }
                    if (idx == points.lastIndex) {
                        fillPath.lineTo(x, topPad + h)
                        fillPath.close()
                    }
                }

                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(p.accent.copy(alpha = 0.35f), Color.Transparent),
                        startY = topPad,
                        endY = topPad + h
                    )
                )
                drawPath(
                    path = linePath,
                    color = p.accentBright,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Column(
                modifier = Modifier.fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = maxVal.toString(), color = p.textSecondary, fontSize = 10.sp)
                Text(text = "0", color = p.textSecondary, fontSize = 10.sp)
            }
            Text(
                text = "Media ${avg.toInt()}",
                color = p.textSecondary,
                fontSize = 10.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 14.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = startLabel, color = p.textSecondary, fontSize = 11.sp)
            Text(text = endLabel, color = p.textSecondary, fontSize = 11.sp)
        }
    }
}

@Composable
private fun IsometricRoomPreview(
    unlockedIds: List<String>,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Room floor & walls (cozy dark pixel-inspired palette)
        drawRect(color = Color(0xFF191B26), size = size)

        // Left wall
        val leftWall = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.52f, 0f)
            lineTo(w * 0.52f, h * 0.45f)
            lineTo(0f, h * 0.72f)
            close()
        }
        drawPath(leftWall, Color(0xFF282D28))

        // Right wall
        val rightWall = Path().apply {
            moveTo(w * 0.52f, 0f)
            lineTo(w, 0f)
            lineTo(w, h * 0.72f)
            lineTo(w * 0.52f, h * 0.45f)
            close()
        }
        drawPath(rightWall, Color(0xFF222723))

        // Floor
        val floor = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.52f, h * 0.45f)
            lineTo(w, h * 0.72f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(floor, Color(0xFF3E3125))

        // Window
        if ("ventana" in unlockedIds) {
            drawRoundRect(
                color = Color(0xFF93C5FD),
                topLeft = Offset(w * 0.64f, h * 0.06f),
                size = Size(w * 0.18f, h * 0.25f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Rug
        if ("alfombra" in unlockedIds) {
            drawRoundRect(
                color = Color(0xFF334736),
                topLeft = Offset(w * 0.26f, h * 0.65f),
                size = Size(w * 0.40f, h * 0.20f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }

        // Bed
        if ("cama" in unlockedIds) {
            drawRoundRect(
                color = Color(0xFF2F4F39),
                topLeft = Offset(w * 0.05f, h * 0.50f),
                size = Size(w * 0.30f, h * 0.22f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = Color(0xFF5D4634),
                topLeft = Offset(w * 0.06f, h * 0.45f),
                size = Size(w * 0.12f, h * 0.10f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Desk
        if ("escritorio" in unlockedIds) {
            drawRoundRect(
                color = Color(0xFF6B4F39),
                topLeft = Offset(w * 0.38f, h * 0.34f),
                size = Size(w * 0.22f, h * 0.14f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRect(
                color = Color(0xFF60A5FA),
                topLeft = Offset(w * 0.45f, h * 0.26f),
                size = Size(w * 0.09f, h * 0.08f)
            )
        }

        // Wardrobe
        if ("armario" in unlockedIds) {
            drawRoundRect(
                color = Color(0xFF543C29),
                topLeft = Offset(w * 0.78f, h * 0.32f),
                size = Size(w * 0.17f, h * 0.36f),
                cornerRadius = CornerRadius(4f, 4f)
            )
        }

        // Sofa
        if ("sofa" in unlockedIds) {
            drawRoundRect(
                color = Color(0xFFB4782C),
                topLeft = Offset(w * 0.46f, h * 0.72f),
                size = Size(w * 0.32f, h * 0.22f),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }

        // Unlockable: Dumbbell rack
        if ("mancuernas" in unlockedIds) {
            drawRoundRect(
                color = Color(0xFF71717A),
                topLeft = Offset(w * 0.12f, h * 0.80f),
                size = Size(w * 0.22f, h * 0.11f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawCircle(Color(0xFFA78BFA), radius = 5.dp.toPx(), center = Offset(w * 0.16f, h * 0.80f))
            drawCircle(Color(0xFFA78BFA), radius = 5.dp.toPx(), center = Offset(w * 0.29f, h * 0.80f))
        }

        // Unlockable: Neon Lamp
        if ("lampara" in unlockedIds) {
            drawCircle(
                color = Color(0xFF8B5CF6).copy(alpha = 0.55f),
                radius = 16.dp.toPx(),
                center = Offset(w * 0.86f, h * 0.26f)
            )
            drawCircle(
                color = Color(0xFFC4B5FD),
                radius = 5.dp.toPx(),
                center = Offset(w * 0.86f, h * 0.26f)
            )
        }

        // Unlockable: Plant
        if ("planta" in unlockedIds) {
            drawCircle(
                color = Color(0xFF22C55E),
                radius = 9.dp.toPx(),
                center = Offset(w * 0.72f, h * 0.55f)
            )
        }

        // Unlockable: Trophy
        if ("trofeo" in unlockedIds) {
            drawCircle(
                color = Color(0xFFF59E0B),
                radius = 6.dp.toPx(),
                center = Offset(w * 0.55f, h * 0.30f)
            )
        }
    }
}

@Composable
private fun RoomShopDialog(
    coins: Int,
    unlockedIds: List<String>,
    onUnlock: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    val p = LocalAppPalette.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Mi habitación", color = p.textPrimary, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("$coins", color = p.textPrimary, fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.height(340.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(RoomCatalog.items.size) { idx ->
                    val item = RoomCatalog.items[idx]
                    val unlocked = item.id in unlockedIds
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = p.cardElevated,
                        border = BorderStroke(1.dp, if (unlocked) p.accentBorder else p.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.name,
                                    color = p.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = item.description,
                                    color = p.textSecondary,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            if (unlocked) {
                                Text(
                                    text = "En sala",
                                    color = p.accentBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Button(
                                    onClick = { onUnlock(item.id) },
                                    enabled = coins >= item.cost,
                                    colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("${item.cost} 🪙", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = p.accentBright)
            }
        }
    )
}
