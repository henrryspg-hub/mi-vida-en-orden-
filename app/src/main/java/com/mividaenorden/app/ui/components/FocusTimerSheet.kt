package com.mividaenorden.app.ui.components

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mividaenorden.app.data.DefaultRoutine
import com.mividaenorden.app.data.FocusTimerState
import com.mividaenorden.app.data.Habit
import com.mividaenorden.app.data.StatsCalculator
import com.mividaenorden.app.data.WorkoutExerciseItem
import com.mividaenorden.app.ui.theme.LocalAppPalette
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerSheet(
    focusState: FocusTimerState,
    remainingSeconds: Int,
    restRemainingSeconds: Int,
    habits: List<Habit>,
    smartDayLockEnabled: Boolean,
    onSelectHabit: (Habit) -> Unit,
    onSelectMinutes: (Int) -> Unit,
    onStartSession: (Habit) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onCompleteSet: () -> Unit,
    onSkipRest: () -> Unit,
    onAddRestSeconds: (Int) -> Unit,
    onSelectRestDuration: (Int) -> Unit,
    onStartExercise: (WorkoutExerciseItem) -> Unit,
    onLoadSuggestions: (String, Int) -> Unit,
    onOpenRoutineEditor: (Habit, Int) -> Unit,
    onFinishNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalAppPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val today = remember { LocalDate.now() }
    val todayDow = today.dayOfWeek.value
    val todayIso = today.toString()

    val selectedHabit = habits.find { it.id == focusState.habitId } ?: habits.firstOrNull()
    val selectedAllowedToday = selectedHabit == null ||
        StatsCalculator.canMarkHabitOnDate(selectedHabit, today, today, smartDayLockEnabled)

    val todayExercises = selectedHabit?.routineByDay?.get(todayDow).orEmpty()
    val activeExercise = todayExercises.find { it.id == focusState.activeExerciseId }

    val total = focusState.targetDurationSeconds.coerceAtLeast(1)
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val globalTimeText = String.format(Locale.US, "%02d:%02d", mins, secs)

    val restTotal = focusState.restDurationSeconds.coerceAtLeast(1)
    val restMins = restRemainingSeconds / 60
    val restSecs = restRemainingSeconds % 60
    val restTimeText = String.format(Locale.US, "%02d:%02d", restMins, restSecs)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = p.card,
        contentColor = p.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Header + Global 1h Countdown Banner
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Sesión · ${selectedHabit?.name ?: "Focus"}",
                        color = p.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Temporizador general de ${total / 60} min",
                        color = p.textSecondary,
                        fontSize = 12.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (focusState.isRunning) p.accentSoft else p.cardElevated,
                    border = BorderStroke(1.dp, if (focusState.isRunning) p.accent else p.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = if (focusState.isRunning) p.accentBright else p.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = globalTimeText,
                            color = if (focusState.isRunning) p.accentBright else p.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        IconButton(
                            onClick = { if (focusState.isRunning) onPause() else onStartOrResume() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (focusState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = "Pausar o reanudar",
                                tint = p.accentBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        IconButton(
                            onClick = onReset,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reiniciar",
                                tint = p.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Muscle / Habit selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                habits.forEach { habit ->
                    val selected = habit.id == focusState.habitId
                    val allowedToday = StatsCalculator.canMarkHabitOnDate(
                        habit = habit,
                        date = today,
                        today = today,
                        smartLockEnabled = smartDayLockEnabled
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) p.accent else p.cardElevated,
                        border = BorderStroke(1.dp, if (selected) p.accentBright else p.border),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = !focusState.isRunning && allowedToday) {
                                onSelectHabit(habit)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (!allowedToday) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = p.textSecondary.copy(alpha = 0.65f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = habit.name,
                                color = when {
                                    selected -> Color.White
                                    allowedToday -> p.textSecondary
                                    else -> p.textSecondary.copy(alpha = 0.55f)
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // PHASE UI
            when {
                focusState.phase == "IDLE" && !focusState.isRunning -> {
                    val progress = (remainingSeconds.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier.size(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 12.dp.toPx()
                            val inset = stroke / 2f
                            val arcSize = Size(size.width - stroke, size.height - stroke)
                            drawArc(
                                color = p.cardElevated,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = p.accent,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = selectedHabit?.name ?: "Ejercicio",
                                color = p.accentBright,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = globalTimeText,
                                color = p.textPrimary,
                                fontSize = 38.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${todayExercises.size} ejercicio(s) en rutina",
                                color = p.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Total duration presets
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 45, 60, 90).forEach { preset ->
                            val active = (total / 60) == preset
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) p.accentSoft else p.cardElevated,
                                border = BorderStroke(1.dp, if (active) p.accent else p.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onSelectMinutes(preset) }
                            ) {
                                Text(
                                    text = if (preset == 60) "1 hora" else "${preset}m",
                                    color = if (active) p.accentBright else p.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedHabit != null) {
                        Button(
                            onClick = { onStartSession(selectedHabit) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "¡Listo! Empezar entrenamiento",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                focusState.phase == "RESTING" && focusState.isResting -> {
                    val restProgress = (restRemainingSeconds.toFloat() / restTotal.toFloat()).coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = p.cardElevated,
                        border = BorderStroke(1.dp, p.accentBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "DESCANSO ENTRE SERIES",
                                color = p.accentBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier.size(164.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 12.dp.toPx()
                                    val inset = stroke / 2f
                                    val arcSize = Size(size.width - stroke, size.height - stroke)
                                    drawArc(
                                        color = p.card,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = Color(0xFFF59E0B),
                                        startAngle = -90f,
                                        sweepAngle = 360f * restProgress,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = arcSize,
                                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = restTimeText,
                                        color = p.textPrimary,
                                        fontSize = 36.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Sigue: Serie ${(focusState.currentSetNumber + 1).coerceAtMost(focusState.totalSetsForActive)} de ${focusState.totalSetsForActive}",
                                        color = p.textSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onAddRestSeconds(15) },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.height(46.dp)
                                ) {
                                    Text("+15s", fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = onSkipRest,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                ) {
                                    Icon(imageVector = Icons.Rounded.FastForward, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Saltar descanso", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                focusState.phase == "ACTIVE_SET" && activeExercise != null -> {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = p.cardElevated,
                        border = BorderStroke(1.5.dp, p.accent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "EJERCICIO EN CURSO",
                                color = p.accentBright,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = activeExercise.name,
                                color = p.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = activeExercise.setsReps,
                                color = p.textSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = p.accentSoft,
                                border = BorderStroke(1.dp, p.accentBorder)
                            ) {
                                Text(
                                    text = "Serie ${focusState.currentSetNumber} de ${focusState.totalSetsForActive}",
                                    color = p.accentBright,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (s in 1..focusState.totalSetsForActive) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (s == focusState.currentSetNumber) 12.dp else 9.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    s < focusState.currentSetNumber -> p.accent
                                                    s == focusState.currentSetNumber -> p.accentBright
                                                    else -> p.border
                                                }
                                            )
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            val isLastSet = focusState.currentSetNumber >= focusState.totalSetsForActive
                            Button(
                                onClick = onCompleteSet,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Check, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isLastSet) {
                                        "¡Listo! Terminar ejercicio"
                                    } else {
                                        "¡Listo! Descansar (${DefaultRoutine.formatRestSeconds(restTotal)})"
                                    },
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                else -> {
                    // BETWEEN_EXERCISES or COMPLETED
                    if (focusState.phase == "COMPLETED") {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = p.accentSoft,
                            border = BorderStroke(1.dp, p.accent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(30.dp)
                                )
                                Column {
                                    Text(
                                        text = "¡Rutina completada!",
                                        color = p.textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Puedes agregar otro ejercicio o finalizar tu sesión.",
                                        color = p.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Rest time configurator (saved per exercise!)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (activeExercise != null) {
                            "Descanso (${activeExercise.name}): ${DefaultRoutine.formatRestSeconds(focusState.restDurationSeconds)}"
                        } else {
                            "Descanso entre series: ${DefaultRoutine.formatRestSeconds(focusState.restDurationSeconds)}"
                        },
                        color = p.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = p.cardElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelectRestDuration((focusState.restDurationSeconds - 15).coerceAtLeast(15))
                                }
                        ) {
                            Text("-15s", color = p.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = p.cardElevated,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onSelectRestDuration((focusState.restDurationSeconds + 15).coerceAtMost(600))
                                }
                        ) {
                            Text("+15s", color = p.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(30, 45, 60, 90, 120, 180).forEach { sec ->
                        val active = focusState.restDurationSeconds == sec
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) p.accentSoft else p.cardElevated,
                            border = BorderStroke(1.dp, if (active) p.accent else p.border),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectRestDuration(sec) }
                        ) {
                            Text(
                                text = DefaultRoutine.formatRestSeconds(sec),
                                color = if (active) p.accentBright else p.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Routine queue for today
            if (selectedHabit != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RUTINA DE HOY",
                        color = p.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    TextButton(
                        onClick = { onOpenRoutineEditor(selectedHabit, todayDow) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = p.accentBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "Agregar ejercicio",
                            color = p.accentBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (todayExercises.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = p.cardElevated,
                        border = BorderStroke(1.dp, p.border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Aún no tienes ejercicios cargados para hoy.",
                                color = p.textSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { onLoadSuggestions(selectedHabit.id, todayDow) },
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentSoft),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = "Cargar rutina sugerida de ${selectedHabit.name}",
                                    color = p.accentBright,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 210.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        todayExercises.forEach { ex ->
                            val isCurrent = ex.id == focusState.activeExerciseId
                            val isExDone = ex.isDoneOn(todayIso)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) p.accentSoft else p.cardElevated,
                                border = BorderStroke(1.dp, if (isCurrent) p.accent else p.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ex.name,
                                            color = if (isExDone) p.textSecondary else p.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            textDecoration = if (isExDone) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Text(
                                            text = "${ex.setsReps} · Descanso ${DefaultRoutine.formatRestSeconds(ex.restSeconds)}",
                                            color = p.accentBright,
                                            fontSize = 11.sp
                                        )
                                    }
                                    when {
                                        isExDone -> Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Hecho",
                                            tint = p.accentBright,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        isCurrent && focusState.phase in listOf("ACTIVE_SET", "RESTING") -> Text(
                                            text = "En curso",
                                            color = p.accentBright,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        else -> Button(
                                            onClick = { onStartExercise(ex) },
                                            colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Empezar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(
                onClick = onFinishNow,
                enabled = selectedAllowedToday
            ) {
                Icon(
                    imageVector = if (selectedAllowedToday) Icons.Rounded.CheckCircle else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (selectedAllowedToday) p.accentBright else p.textSecondary,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (selectedAllowedToday) {
                        "Finalizar sesión y marcar como hecho"
                    } else {
                        "Solo se puede marcar en su día correspondiente"
                    },
                    color = if (selectedAllowedToday) p.accentBright else p.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
