package com.mividaenorden.app.data

import kotlinx.serialization.Serializable

@Serializable
data class WorkoutExerciseItem(
    val id: String,
    val name: String,
    val setsReps: String = "4x12",
    val restSeconds: Int = 60,
    val lastDoneDateIso: String? = null
) {
    fun isDoneOn(dateIso: String): Boolean = lastDoneDateIso == dateIso
}

@Serializable
data class Habit(
    val id: String,
    val name: String,
    val category: String = "Ejercicio",
    val iconKey: String = "dumbbell",
    val scheduledDays: List<Int>, // ISO 1 = Lunes .. 7 = Domingo
    val durationMinutes: Int = 60,
    val notes: String = "",
    val routineByDay: Map<Int, List<WorkoutExerciseItem>> = emptyMap()
)

@Serializable
data class HabitCompletion(
    val habitId: String,
    val dateIso: String, // YYYY-MM-DD
    val completedAtEpochMs: Long,
    val durationMinutes: Int = 60
)

@Serializable
data class TodoTask(
    val id: String,
    val title: String,
    val category: String = "Personal",
    val dueDateIso: String? = null,
    val isCompleted: Boolean = false,
    val createdAtEpochMs: Long = System.currentTimeMillis()
)

@Serializable
data class DailyNote(
    val dateIso: String,
    val text: String
)

@Serializable
data class FocusTimerState(
    val isRunning: Boolean = false,
    val habitId: String? = null,
    val habitName: String? = null,
    val targetDurationSeconds: Int = 3600,
    val remainingSecondsWhenPaused: Int = 3600,
    val endTimeEpochMs: Long? = null,
    val phase: String = "IDLE", // IDLE, ACTIVE_SET, RESTING, BETWEEN_EXERCISES, COMPLETED
    val activeExerciseId: String? = null,
    val currentSetNumber: Int = 1,
    val totalSetsForActive: Int = 4,
    val restDurationSeconds: Int = 60,
    val isResting: Boolean = false,
    val restEndTimeEpochMs: Long? = null
)

@Serializable
data class UserSettings(
    val username: String = "Atleta",
    val appStyle: String = "Clásico",
    val accentColorKey: String = "purple",
    val defaultWorkoutMinutes: Int = 60,
    val defaultRestSeconds: Int = 60,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 18,
    val smartDayLockEnabled: Boolean = true,
    val coins: Int = 35,
    val unlockedRoomItemIds: List<String> = listOf(
        "cama",
        "escritorio",
        "sofa",
        "armario",
        "alfombra",
        "ventana"
    )
)

@Serializable
data class AppData(
    val habits: List<Habit> = emptyList(),
    val completions: List<HabitCompletion> = emptyList(),
    val tasks: List<TodoTask> = emptyList(),
    val notes: List<DailyNote> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val focusState: FocusTimerState = FocusTimerState()
)

data class RoomCatalogItem(
    val id: String,
    val name: String,
    val description: String,
    val cost: Int
)

object RoomCatalog {
    val items = listOf(
        RoomCatalogItem("cama", "Cama acogedora", "Descanso para recuperar músculo", 0),
        RoomCatalogItem("escritorio", "Escritorio con PC", "Tu centro de planificación", 0),
        RoomCatalogItem("sofa", "Sofá clásico", "Zona de lectura y descanso", 0),
        RoomCatalogItem("armario", "Armario de madera", "Todo bien ordenado", 0),
        RoomCatalogItem("alfombra", "Alfombra verde", "Calidez en la habitación", 0),
        RoomCatalogItem("ventana", "Ventana nocturna", "Vista tranquila al cielo", 0),
        RoomCatalogItem("mancuernas", "Rack de mancuernas", "Para entrenar tríceps y bíceps", 25),
        RoomCatalogItem("banco", "Banco de pecho", "Para tus días de pecho", 40),
        RoomCatalogItem("planta", "Planta monstera", "Aire fresco y vida", 20),
        RoomCatalogItem("lampara", "Lámpara neón morada", "Iluminación ambiente", 30),
        RoomCatalogItem("trofeo", "Trofeo de constancia", "Premio a tu disciplina", 60),
        RoomCatalogItem("esterilla", "Esterilla pro", "Estiramientos y pierna", 35)
    )
}

object DefaultRoutine {
    fun weeklyWorkoutHabits(durationMinutes: Int = 60): List<Habit> = listOf(
        Habit(
            id = "habit_triceps",
            name = "Tríceps",
            category = "Ejercicio",
            iconKey = "triceps",
            scheduledDays = listOf(1, 5), // Lunes y Viernes
            durationMinutes = durationMinutes,
            notes = "Lunes y Viernes · 1 hora"
        ),
        Habit(
            id = "habit_pecho",
            name = "Pecho",
            category = "Ejercicio",
            iconKey = "pecho",
            scheduledDays = listOf(2, 4), // Martes y Jueves
            durationMinutes = durationMinutes,
            notes = "Martes y Jueves · 1 hora"
        ),
        Habit(
            id = "habit_biceps",
            name = "Bíceps",
            category = "Ejercicio",
            iconKey = "biceps",
            scheduledDays = listOf(3), // Miércoles
            durationMinutes = durationMinutes,
            notes = "Miércoles · 1 hora"
        ),
        Habit(
            id = "habit_pierna",
            name = "Pierna",
            category = "Ejercicio",
            iconKey = "pierna",
            scheduledDays = listOf(6), // Sábado
            durationMinutes = durationMinutes,
            notes = "Sábado · 1 hora"
        )
    )

    fun suggestedExercisesFor(habitName: String): List<Triple<String, String, Int>> {
        val lower = habitName.lowercase()
        return when {
            "tríceps" in lower || "triceps" in lower -> listOf(
                Triple("Extensión en polea alta", "4x12", 60),
                Triple("Press francés", "4x10", 90),
                Triple("Fondos en paralelas", "3x12", 90),
                Triple("Patada con mancuerna", "3x15", 45)
            )
            "pecho" in lower -> listOf(
                Triple("Press de banca plano", "4x10", 120),
                Triple("Press inclinado mancuernas", "4x12", 90),
                Triple("Aperturas en máquina", "3x15", 60),
                Triple("Cruces en polea", "3x12", 60)
            )
            "bíceps" in lower || "biceps" in lower -> listOf(
                Triple("Curl con barra Z", "4x10", 90),
                Triple("Curl martillo mancuernas", "4x12", 60),
                Triple("Curl en banco predicador", "3x12", 60),
                Triple("Curl concentrado", "3x15", 45)
            )
            "pierna" in lower -> listOf(
                Triple("Sentadilla libre", "4x10", 120),
                Triple("Prensa 45°", "4x12", 90),
                Triple("Extensión de cuádriceps", "3x15", 60),
                Triple("Curl femoral + gemelos", "4x12", 60)
            )
            else -> listOf(
                Triple("Calentamiento", "10 min", 30),
                Triple("Serie principal", "4x12", 90),
                Triple("Estiramiento final", "5 min", 30)
            )
        }
    }

    fun formatRestSeconds(seconds: Int): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return when {
            mins == 0 -> "${secs}s"
            secs == 0 -> "${mins}m"
            else -> "${mins}m ${secs}s"
        }
    }

    fun parseSetsCount(setsReps: String): Int {
        val match = Regex("^\\s*(\\d+)\\s*[xX×]").find(setsReps)
        val parsed = match?.groupValues?.getOrNull(1)?.toIntOrNull()
        return (parsed ?: 4).coerceIn(1, 15)
    }
}
