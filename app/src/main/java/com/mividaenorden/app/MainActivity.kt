package com.mividaenorden.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mividaenorden.app.data.Habit
import com.mividaenorden.app.data.StatsCalculator
import com.mividaenorden.app.ui.MainViewModel
import com.mividaenorden.app.ui.components.DottedBackground
import com.mividaenorden.app.ui.components.FloatingBottomNavBar
import com.mividaenorden.app.ui.components.FocusTimerSheet
import com.mividaenorden.app.ui.components.MainTab
import com.mividaenorden.app.ui.components.RoutineExercisesDialog
import com.mividaenorden.app.ui.screens.AjustesScreen
import com.mividaenorden.app.ui.screens.HoyScreen
import com.mividaenorden.app.ui.screens.PlanScreen
import com.mividaenorden.app.ui.screens.ProgresoScreen
import com.mividaenorden.app.ui.screens.TareasScreen
import com.mividaenorden.app.ui.theme.LocalAppPalette
import com.mividaenorden.app.ui.theme.MiVidaEnOrdenTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color(0xFF0B0A0F).toArgb()),
            navigationBarStyle = SystemBarStyle.dark(Color(0xFF0B0A0F).toArgb())
        )
        setContent {
            MiVidaEnOrdenApp()
        }
    }
}

@Composable
fun MiVidaEnOrdenApp(vm: MainViewModel = viewModel()) {
    val data by vm.data.collectAsState()
    val remainingFocusSeconds by vm.remainingSeconds.collectAsState()
    val restRemainingSeconds by vm.restRemainingSeconds.collectAsState()
    val focusBanner by vm.focusCompletedBanner.collectAsState()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.HOY) }
    var showFocusSheet by remember { mutableStateOf(false) }
    var routineDialogTarget by remember { mutableStateOf<Pair<String, Int>?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val openRoutineFor: (Habit, Int) -> Unit = { habit, dayOfWeek ->
        if (dayOfWeek in habit.scheduledDays) {
            routineDialogTarget = habit.id to dayOfWeek
        } else {
            val daysLabel = StatsCalculator.formatScheduledDaysSpanish(habit.scheduledDays)
            vm.showNotice("Bloqueado: ${habit.name} solo corresponde los $daysLabel")
        }
    }

    LaunchedEffect(focusBanner) {
        val msg = focusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearFocusBanner()
        }
    }

    MiVidaEnOrdenTheme(accentColorKey = data.settings.accentColorKey) {
        val p = LocalAppPalette.current
        DottedBackground {
            Box(modifier = Modifier.fillMaxSize()) {
                when (currentTab) {
                    MainTab.HOY -> HoyScreen(
                        data = data,
                        remainingFocusSeconds = remainingFocusSeconds,
                        onToggleHabit = vm::toggleHabitCompletion,
                        onOpenFocus = { habit ->
                            if (habit != null && !data.focusState.isRunning) {
                                vm.selectFocusHabit(habit)
                            } else {
                                vm.prepareFocusForToday()
                            }
                            showFocusSheet = true
                        },
                        onOpenRoutine = openRoutineFor,
                        onSaveHabit = vm::saveHabit,
                        onDeleteHabit = vm::deleteHabit,
                        onSaveNote = vm::saveDailyNote
                    )

                    MainTab.TAREAS -> TareasScreen(
                        tasks = data.tasks,
                        onAddTask = vm::addTask,
                        onToggleTask = vm::toggleTask,
                        onDeleteTask = vm::deleteTask
                    )

                    MainTab.PLAN -> PlanScreen(
                        data = data,
                        onToggleHabit = vm::toggleHabitCompletion,
                        onToggleTask = vm::toggleTask,
                        onOpenFocus = { habit ->
                            if (habit != null && !data.focusState.isRunning) {
                                vm.selectFocusHabit(habit)
                            } else {
                                vm.prepareFocusForToday()
                            }
                            showFocusSheet = true
                        },
                        onOpenRoutine = openRoutineFor
                    )

                    MainTab.PROGRESO -> ProgresoScreen(
                        data = data,
                        onUnlockRoomItem = vm::unlockRoomItem
                    )

                    MainTab.AJUSTES -> AjustesScreen(
                        data = data,
                        onUpdateUsername = vm::updateUsername,
                        onUpdateAppStyle = vm::updateAppStyle,
                        onUpdateAccentColor = vm::updateAccentColor,
                        onUpdateDefaultWorkoutMinutes = vm::updateDefaultWorkoutMinutes,
                        onToggleSmartDayLock = vm::updateSmartDayLock,
                        onResetWeeklyRoutine = vm::resetWeeklyRoutine,
                        onExportJson = vm::exportBackupJson,
                        onImportJson = vm::importBackupJson
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                ) { snackbarData ->
                    Snackbar(
                        snackbarData = snackbarData,
                        containerColor = p.accent,
                        contentColor = Color.White
                    )
                }

                FloatingBottomNavBar(
                    selectedTab = currentTab,
                    onSelectTab = { currentTab = it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            if (showFocusSheet) {
                FocusTimerSheet(
                    focusState = data.focusState,
                    remainingSeconds = remainingFocusSeconds,
                    restRemainingSeconds = restRemainingSeconds,
                    habits = data.habits,
                    smartDayLockEnabled = data.settings.smartDayLockEnabled,
                    onSelectHabit = vm::selectFocusHabit,
                    onSelectMinutes = vm::setFocusMinutes,
                    onStartSession = vm::startWorkoutSession,
                    onStartOrResume = vm::startOrResumeFocus,
                    onPause = vm::pauseFocus,
                    onReset = vm::resetFocus,
                    onCompleteSet = vm::completeCurrentSet,
                    onSkipRest = vm::skipRest,
                    onAddRestSeconds = vm::addRestSeconds,
                    onSelectRestDuration = vm::setRestDurationSeconds,
                    onStartExercise = vm::startExerciseInSession,
                    onLoadSuggestions = vm::loadSuggestedExercisesForHabit,
                    onOpenRoutineEditor = openRoutineFor,
                    onFinishNow = {
                        vm.finishFocusNow()
                        showFocusSheet = false
                    },
                    onDismiss = { showFocusSheet = false }
                )
            }

            routineDialogTarget?.let { (habitId, dayOfWeek) ->
                val targetHabit = data.habits.find { it.id == habitId }
                if (targetHabit != null) {
                    RoutineExercisesDialog(
                        habit = targetHabit,
                        dayOfWeek = dayOfWeek,
                        onAddExercise = vm::addRoutineExercise,
                        onUpdateExerciseRest = vm::updateExerciseRestSeconds,
                        onToggleExercise = vm::toggleRoutineExerciseDone,
                        onRemoveExercise = vm::removeRoutineExercise,
                        onDismiss = { routineDialogTarget = null }
                    )
                }
            }
        }
    }
}
