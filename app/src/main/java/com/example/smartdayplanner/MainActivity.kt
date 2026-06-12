package com.example.smartdayplanner

import android.Manifest
import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.smartdayplanner.data.alarm.AndroidAlarmScheduler
import com.example.smartdayplanner.data.local.PlannerRepository
import com.example.smartdayplanner.domain.model.ActiveDayState
import com.example.smartdayplanner.domain.model.FixedEvent
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.scheduler.ActiveDayValidator
import com.example.smartdayplanner.domain.scheduler.DailySummaryGenerator
import com.example.smartdayplanner.domain.scheduler.ScheduleGenerator
import com.example.smartdayplanner.domain.scheduler.ScheduleRescheduler
import com.example.smartdayplanner.presentation.navigation.Routes
import com.example.smartdayplanner.presentation.screens.ActiveDayScreen
import com.example.smartdayplanner.presentation.screens.DailySummaryScreen
import com.example.smartdayplanner.presentation.screens.FixedEventsScreen
import com.example.smartdayplanner.presentation.screens.GeneratedScheduleScreen
import com.example.smartdayplanner.presentation.screens.HistoryScreen
import com.example.smartdayplanner.presentation.screens.HomeScreen
import com.example.smartdayplanner.presentation.screens.SettingsScreen
import com.example.smartdayplanner.presentation.screens.TaskCreationScreen
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    val navController = rememberNavController()
                    val repository = remember { PlannerRepository(applicationContext) }
                    val alarmScheduler = remember { AndroidAlarmScheduler(applicationContext) }
                    val activeDayValidator = remember { ActiveDayValidator() }
                    val dailySummaryGenerator = remember { DailySummaryGenerator() }
                    val scheduleGenerator = remember { ScheduleGenerator() }
                    val scheduleRescheduler = remember { ScheduleRescheduler() }
                    var notificationPermissionGranted by remember {
                        mutableStateOf(
                            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == PackageManager.PERMISSION_GRANTED
                        )
                    }
                    val notificationPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        notificationPermissionGranted = granted
                    }

                    var settings by remember { mutableStateOf(repository.loadSettings()) }
                    var tasks by remember { mutableStateOf(repository.loadTasks()) }
                    var fixedEvents by remember { mutableStateOf(repository.loadFixedEvents()) }
                    var planningDate by remember { mutableStateOf(LocalDate.now()) }
                    var selectedSummaryDate by remember { mutableStateOf<LocalDate?>(null) }

                    fun maybeSaveDailySummary(state: ActiveDayState) {
                        if (dailySummaryGenerator.shouldGenerate(state, LocalDateTime.now())) {
                            repository.saveDailySummary(dailySummaryGenerator.generate(state))
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                settings = settings,
                                tasks = tasks,
                                fixedEvents = fixedEvents,
                                planningDate = planningDate,
                                onPlanningDateChange = { planningDate = it },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenTasks = { navController.navigate(Routes.TASKS) },
                                onOpenFixedEvents = { navController.navigate(Routes.FIXED_EVENTS) },
                                onOpenSchedule = { navController.navigate(Routes.SCHEDULE) },
                                onOpenActiveDay = { navController.navigate(Routes.ACTIVE_DAY) },
                                onOpenHistory = { navController.navigate(Routes.HISTORY) }
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                onBack = { navController.popBackStack() },
                                onSave = {
                                    settings = it
                                    repository.saveSettings(it)
                                    navController.popBackStack()
                                }
                            )
                        }
                        composable(Routes.TASKS) {
                            TaskCreationScreen(
                                tasks = tasks,
                                onBack = { navController.popBackStack() },
                                onAddTask = {
                                    tasks = tasks + it
                                    repository.saveTasks(tasks)
                                },
                                onDeleteTask = { task ->
                                    tasks = tasks.filterNot { it.id == task.id }
                                    repository.saveTasks(tasks)
                                }
                            )
                        }
                        composable(Routes.FIXED_EVENTS) {
                            FixedEventsScreen(
                                fixedEvents = fixedEvents,
                                onBack = { navController.popBackStack() },
                                onAddFixedEvent = {
                                    fixedEvents = fixedEvents + it
                                    repository.saveFixedEvents(fixedEvents)
                                },
                                onDeleteFixedEvent = { event ->
                                    fixedEvents = fixedEvents.filterNot { it.id == event.id }
                                    repository.saveFixedEvents(fixedEvents)
                                }
                            )
                        }
                        composable(Routes.SCHEDULE) {
                            GeneratedScheduleScreen(
                                dayPlan = scheduleGenerator.generate(
                                    settings = settings,
                                    tasks = tasks,
                                    fixedEvents = fixedEvents,
                                    date = planningDate
                                ),
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.ACTIVE_DAY) {
                            val currentFingerprint = activeDayValidator.fingerprint(
                                planningDate = planningDate,
                                tasks = tasks,
                                fixedEvents = fixedEvents,
                                settings = settings
                            )
                            val freshSchedule = scheduleGenerator.generate(
                                settings = settings,
                                tasks = tasks,
                                fixedEvents = fixedEvents,
                                date = planningDate
                            )
                            val savedActiveDayState = repository.loadActiveDayState(planningDate)
                            val initialActiveDayState = when {
                                savedActiveDayState == null -> ActiveDayState(
                                    planningDate = planningDate,
                                    scheduleResult = freshSchedule,
                                    completedBlockIds = emptyList(),
                                    skippedBlockIds = emptyList(),
                                    taskOutcomes = emptyList(),
                                    sourceFingerprint = currentFingerprint,
                                    lastUpdated = Instant.now()
                                )
                                activeDayValidator.isValid(savedActiveDayState, currentFingerprint) -> savedActiveDayState
                                else -> ActiveDayState(
                                    planningDate = planningDate,
                                    scheduleResult = freshSchedule.copy(
                                        warnings = freshSchedule.warnings +
                                            "Schedule regenerated because source data changed."
                                    ),
                                    completedBlockIds = savedActiveDayState.completedBlockIds,
                                    skippedBlockIds = savedActiveDayState.skippedBlockIds,
                                    taskOutcomes = savedActiveDayState.taskOutcomes,
                                    sourceFingerprint = currentFingerprint,
                                    lastUpdated = Instant.now()
                                ).also { repository.saveActiveDayState(it) }
                            }
                            maybeSaveDailySummary(initialActiveDayState)
                            ActiveDayScreen(
                                initialState = initialActiveDayState,
                                rescheduler = scheduleRescheduler,
                                onRebuildSchedule = {
                                    ActiveDayState(
                                        planningDate = planningDate,
                                        scheduleResult = scheduleGenerator.generate(
                                            settings = settings,
                                            tasks = tasks,
                                            fixedEvents = fixedEvents,
                                            date = planningDate
                                        ),
                                        completedBlockIds = initialActiveDayState.completedBlockIds,
                                        skippedBlockIds = initialActiveDayState.skippedBlockIds,
                                        taskOutcomes = initialActiveDayState.taskOutcomes,
                                        sourceFingerprint = currentFingerprint,
                                        lastUpdated = Instant.now()
                                    )
                                },
                                onSaveActiveDayState = { repository.saveActiveDayState(it) },
                                onMaybeSaveDailySummary = { maybeSaveDailySummary(it) },
                                onResetActiveDay = {
                                    repository.clearActiveDayState(planningDate)
                                    ActiveDayState(
                                        planningDate = planningDate,
                                        scheduleResult = scheduleGenerator.generate(
                                            settings = settings,
                                            tasks = tasks,
                                            fixedEvents = fixedEvents,
                                            date = planningDate
                                        ),
                                        completedBlockIds = emptyList(),
                                        skippedBlockIds = emptyList(),
                                        taskOutcomes = emptyList(),
                                        sourceFingerprint = currentFingerprint,
                                        lastUpdated = Instant.now()
                                    )
                                },
                                initialAlarmInfo = alarmScheduler.getScheduledAlarmInfo(),
                                notificationPermissionGranted = notificationPermissionGranted,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onScheduleAlarms = { alarmScheduler.scheduleAlarms(it) },
                                onCancelAlarms = {
                                    alarmScheduler.cancelAllAlarms()
                                    alarmScheduler.getScheduledAlarmInfo()
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.HISTORY) {
                            HistoryScreen(
                                summaries = repository.loadDailySummaries(),
                                onOpenSummary = {
                                    selectedSummaryDate = it
                                    navController.navigate(Routes.DAILY_SUMMARY)
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(Routes.DAILY_SUMMARY) {
                            DailySummaryScreen(
                                summary = selectedSummaryDate?.let { repository.loadDailySummary(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
