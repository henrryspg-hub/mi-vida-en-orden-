package com.mividaenorden.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mividaenorden.app.data.DefaultRoutine
import com.mividaenorden.app.data.Habit
import com.mividaenorden.app.data.StatsCalculator
import com.mividaenorden.app.ui.theme.LocalAppPalette
import java.time.LocalDate

@Composable
fun RoutineExercisesDialog(
    habit: Habit,
    dayOfWeek: Int,
    onAddExercise: (habitId: String, dayOfWeek: Int, name: String, setsReps: String, restSeconds: Int) -> Unit,
    onUpdateExerciseRest: (habitId: String, dayOfWeek: Int, exerciseId: String, restSeconds: Int) -> Unit,
    onToggleExercise: (habitId: String, dayOfWeek: Int, exerciseId: String) -> Unit,
    onRemoveExercise: (habitId: String, dayOfWeek: Int, exerciseId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalAppPalette.current
    val todayIso = remember { LocalDate.now().toString() }
    val dayName = StatsCalculator.formatScheduledDaysSpanish(listOf(dayOfWeek))
    val exercises = habit.routineByDay[dayOfWeek].orEmpty()
    val suggestions = remember(habit.name) { DefaultRoutine.suggestedExercisesFor(habit.name) }

    var nameInput by remember { mutableStateOf("") }
    var setsInput by remember { mutableStateOf("4x12") }
    var restSecondsInput by remember { mutableIntStateOf(60) }

    val restCycle = listOf(30, 45, 60, 90, 120, 180)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = p.card,
        title = {
            Column {
                Text(
                    text = "Rutina · ${habit.name} ($dayName)",
                    color = p.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Cada ejercicio guarda su propio tiempo de descanso",
                    color = p.textSecondary,
                    fontSize = 12.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val remainingSuggestions = suggestions.filter { (sName, _, _) ->
                    exercises.none { it.name.equals(sName, ignoreCase = true) }
                }
                if (remainingSuggestions.isNotEmpty()) {
                    Text("Sugerencias rápidas (+1 toque)", color = p.textSecondary, fontSize = 11.sp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        remainingSuggestions.forEach { (sName, sSets, sRest) ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = p.accentSoft,
                                border = BorderStroke(1.dp, p.accentBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onAddExercise(habit.id, dayOfWeek, sName, sSets, sRest)
                                    }
                            ) {
                                Text(
                                    text = "+ $sName (${DefaultRoutine.formatRestSeconds(sRest)})",
                                    color = p.accentBright,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                if (exercises.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = p.cardElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Aún no agregas ejercicios a esta rutina.",
                            color = p.textSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 185.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(exercises, key = { it.id }) { ex ->
                            val isExDone = ex.isDoneOn(todayIso)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = p.cardElevated,
                                border = BorderStroke(1.dp, p.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HabitCheckBox(
                                        checked = isExDone,
                                        onToggle = { onToggleExercise(habit.id, dayOfWeek, ex.id) }
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ex.name,
                                            color = if (isExDone) p.textSecondary else p.textPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (isExDone) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = ex.setsReps,
                                                color = p.accentBright,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = p.accentSoft,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .clickable {
                                                        val idx = restCycle.indexOf(ex.restSeconds)
                                                        val next = restCycle[(idx + 1) % restCycle.size]
                                                        onUpdateExerciseRest(habit.id, dayOfWeek, ex.id, next)
                                                    }
                                            ) {
                                                Text(
                                                    text = "⏱ ${DefaultRoutine.formatRestSeconds(ex.restSeconds)}",
                                                    color = p.accentBright,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    IconButton(
                                        onClick = { onRemoveExercise(habit.id, dayOfWeek, ex.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Quitar",
                                            tint = p.textSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Add custom exercise form
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("Ejercicio (ej. Sentadilla)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Rest time selector for the new exercise
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Descanso entre series: ${DefaultRoutine.formatRestSeconds(restSecondsInput)}",
                            color = p.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = p.cardElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { restSecondsInput = (restSecondsInput - 15).coerceAtLeast(15) }
                            ) {
                                Text("-15s", color = p.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = p.cardElevated,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { restSecondsInput = (restSecondsInput + 15).coerceAtMost(600) }
                            ) {
                                Text("+15s", color = p.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        restCycle.forEach { sec ->
                            val active = restSecondsInput == sec
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) p.accentSoft else p.cardElevated,
                                border = BorderStroke(1.dp, if (active) p.accent else p.border),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { restSecondsInput = sec }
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = setsInput,
                        onValueChange = { setsInput = it },
                        label = { Text("Series") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (nameInput.isNotBlank()) {
                                onAddExercise(habit.id, dayOfWeek, nameInput, setsInput, restSecondsInput)
                                nameInput = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = p.accent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Agregar", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Listo", color = p.accentBright, fontWeight = FontWeight.Bold)
            }
        }
    )
}
