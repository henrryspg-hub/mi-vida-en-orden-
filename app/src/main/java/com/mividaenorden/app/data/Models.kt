package com.mividaenorden.app.data

import kotlinx.serialization.Serializable

@Serializable
data class Habit(
    val id: String,
    val name: String,
    val category: String = "Ejercicio",
    val iconKey: String = "dumbbell",
    val scheduledDays: List<Int>, // ISO 1 = Lunes .. 7 = Domingo
    val durationMinutes: Int = 60,
    val notes: String = ""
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
    val endTimeEpochMs: Long? = null
)

@Serializable
data class UserSettings(
    val username: String = "Atleta",
    val appStyle: String = "Clásico",
    val accentColorKey: String = "purple",
    val defaultWorkoutMinutes: Int = 60,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 18,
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
}
