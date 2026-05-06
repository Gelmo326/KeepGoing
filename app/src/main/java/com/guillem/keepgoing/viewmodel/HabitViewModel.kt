package com.guillem.keepgoing.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.guillem.keepgoing.data.dao.HabitDao
import com.guillem.keepgoing.data.entity.Habit
import com.guillem.keepgoing.data.entity.HabitCompletion
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

data class StarStats(
    val bestStreak: Int = 0,
    val bestStreakHabitName: String = "",
    val currentStreak: Int = 0,
    val mostCompletedHabitName: String = "",
    val mostCompletedCount: Int = 0,
    val bestWeekCount: Int = 0,
    val totalCompletionDays: Int = 0
)

class HabitViewModel(private val dao: HabitDao) : ViewModel() {

    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    private val today = LocalDate.now().format(formatter)

    // Habits actius (no arxivats) - per la pantalla principal
    val habits: StateFlow<List<Habit>> = dao.getActiveHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Habits arxivats
    val archivedHabits: StateFlow<List<Habit>> = dao.getArchivedHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayCompletions: StateFlow<List<HabitCompletion>> = dao.getCompletionsForDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalPoints: StateFlow<Int> = dao.getTotalPoints()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Penalitzacions i bonificacions
    private val _penaltyPoints = MutableStateFlow(0)
    val penaltyPoints: StateFlow<Int> = _penaltyPoints.asStateFlow()

    private val _bonusPoints = MutableStateFlow(0)
    val bonusPoints: StateFlow<Int> = _bonusPoints.asStateFlow()

    // --- NAVEGACIO SETMANAL ---
    private val _selectedWeekOffset = MutableStateFlow(0)
    val selectedWeekOffset: StateFlow<Int> = _selectedWeekOffset.asStateFlow()

    private val _weeklyCompletions = MutableStateFlow<Map<String, Int>>(emptyMap())
    val weeklyCompletions: StateFlow<Map<String, Int>> = _weeklyCompletions.asStateFlow()

    private val _weekLabel = MutableStateFlow("Aquesta setmana")
    val weekLabel: StateFlow<String> = _weekLabel.asStateFlow()

    // --- CALENDARI MENSUAL ---
    private val _selectedMonth = MutableStateFlow(LocalDate.now().withDayOfMonth(1))
    val selectedMonth: StateFlow<LocalDate> = _selectedMonth.asStateFlow()

    private val _monthlyCompletions = MutableStateFlow<Map<String, Int>>(emptyMap())
    val monthlyCompletions: StateFlow<Map<String, Int>> = _monthlyCompletions.asStateFlow()

    private val _monthLabel = MutableStateFlow("")
    val monthLabel: StateFlow<String> = _monthLabel.asStateFlow()

    // --- DETALL DIA ---
    private val _selectedDay = MutableStateFlow<String?>(null)
    val selectedDay: StateFlow<String?> = _selectedDay.asStateFlow()

    private val _selectedDayCompletions = MutableStateFlow<List<Pair<Habit, HabitCompletion?>>>(emptyList())
    val selectedDayCompletions: StateFlow<List<Pair<Habit, HabitCompletion?>>> = _selectedDayCompletions.asStateFlow()

    // --- ESTADISTIQUES ESTRELLA ---
    private val _starStats = MutableStateFlow(StarStats())
    val starStats: StateFlow<StarStats> = _starStats.asStateFlow()

    init {
        loadWeekData(0)
        loadMonthData()
        loadPenalties()
        // Carregar star stats quan els habits estiguin disponibles
        viewModelScope.launch {
            // Esperar que hi hagi habits a la DB (pot trigar si el seed es async)
            dao.getAllHabits().collect { habitList ->
                if (habitList.isNotEmpty()) {
                    loadStarStats()
                }
            }
        }
    }

    // --- SETMANA ---

    fun navigateWeek(delta: Int) {
        val newOffset = _selectedWeekOffset.value + delta
        if (newOffset > 0) return // No navegar al futur
        _selectedWeekOffset.value = newOffset
        loadWeekData(newOffset)
    }

    private fun loadWeekData(offset: Int) {
        val todayDate = LocalDate.now()
        val endDate = todayDate.plusWeeks(offset.toLong())
        val startDate = endDate.minusDays(6)

        // Generar label
        _weekLabel.value = when (offset) {
            0 -> "Aquesta setmana"
            -1 -> "Setmana passada"
            else -> {
                val startStr = "${startDate.dayOfMonth} ${startDate.month.getDisplayName(TextStyle.SHORT, Locale("ca"))}"
                val endStr = "${endDate.dayOfMonth} ${endDate.month.getDisplayName(TextStyle.SHORT, Locale("ca"))}"
                "$startStr - $endStr"
            }
        }

        viewModelScope.launch {
            val completions = dao.getCompletionsBetween(
                startDate.format(formatter),
                endDate.format(formatter)
            ).first()

            val countByDay = mutableMapOf<String, Int>()
            for (i in 0L..6L) {
                val date = startDate.plusDays(i).format(formatter)
                countByDay[date] = 0
            }
            completions.forEach { completion ->
                countByDay[completion.date] = (countByDay[completion.date] ?: 0) + 1
            }
            _weeklyCompletions.value = countByDay
        }
    }

    // --- MES ---

    fun navigateMonth(delta: Int) {
        val current = _selectedMonth.value
        val newMonth = current.plusMonths(delta.toLong())
        if (newMonth.isAfter(LocalDate.now().withDayOfMonth(1))) return
        _selectedMonth.value = newMonth
        loadMonthData()
    }

    private fun loadMonthData() {
        val monthStart = _selectedMonth.value
        val monthEnd = monthStart.plusMonths(1).minusDays(1)

        _monthLabel.value = "${monthStart.month.getDisplayName(TextStyle.FULL, Locale("ca")).replaceFirstChar { it.uppercase() }} ${monthStart.year}"

        viewModelScope.launch {
            val completions = dao.getCompletionsBetween(
                monthStart.format(formatter),
                monthEnd.format(formatter)
            ).first()

            val countByDay = mutableMapOf<String, Int>()
            completions.forEach { completion ->
                countByDay[completion.date] = (countByDay[completion.date] ?: 0) + 1
            }
            _monthlyCompletions.value = countByDay
        }
    }

    // --- DETALL DIA ---

    fun selectDay(dateStr: String) {
        _selectedDay.value = dateStr
        viewModelScope.launch {
            val completions = dao.getCompletionsForDate(dateStr).first()
            val allHabits = dao.getAllHabitsOnce()
            _selectedDayCompletions.value = allHabits.map { habit ->
                val completion = completions.find { it.habitId == habit.id }
                Pair(habit, completion)
            }
        }
    }

    fun clearSelectedDay() {
        _selectedDay.value = null
        _selectedDayCompletions.value = emptyList()
    }

    // --- STAR STATS ---

    private fun loadStarStats() {
        viewModelScope.launch {
            val allHabits = dao.getAllHabitsOnce()
            if (allHabits.isEmpty()) {
                _starStats.value = StarStats()
                return@launch
            }

            val todayDate = LocalDate.now()
            // Buscar des de la creacio del habit mes antic
            val earliest = allHabits.minOf { LocalDate.ofEpochDay(it.createdAt / (1000 * 60 * 60 * 24)) }
            val allCompletions = dao.getCompletionsBetween(
                earliest.format(formatter),
                todayDate.format(formatter)
            ).first()

            if (allCompletions.isEmpty()) {
                _starStats.value = StarStats()
                return@launch
            }

            // Agrupar per habit
            val byHabit = allCompletions.groupBy { it.habitId }

            // Calcular millor ratxa i ratxa actual
            var bestStreak = 0
            var bestStreakHabitName = ""
            var currentStreak = 0

            for (habit in allHabits) {
                val completions = byHabit[habit.id] ?: continue
                val fullDates = completions
                    .filter { it.stepsCompleted >= habit.dailySteps }
                    .map { LocalDate.parse(it.date, formatter) }
                    .sorted()

                if (fullDates.isEmpty()) continue

                // Calcular millor ratxa consecutiva
                var streak = 1
                var maxStreak = 1
                for (i in 1 until fullDates.size) {
                    if (ChronoUnit.DAYS.between(fullDates[i - 1], fullDates[i]) == 1L) {
                        streak++
                        if (streak > maxStreak) maxStreak = streak
                    } else {
                        streak = 1
                    }
                }

                if (maxStreak > bestStreak) {
                    bestStreak = maxStreak
                    bestStreakHabitName = habit.name
                }

                // Ratxa actual: dies consecutius fins avui o ahir
                val fullDateSet = fullDates.toSet()
                var cStreak = 0
                // Comencem des d'avui; si avui no esta completat, des d'ahir
                var d = if (fullDateSet.contains(todayDate)) todayDate else todayDate.minusDays(1)
                while (fullDateSet.contains(d)) {
                    cStreak++
                    d = d.minusDays(1)
                }
                if (cStreak > currentStreak) currentStreak = cStreak
            }

            // Habit mes completat
            var mostCompletedName = ""
            var mostCompletedCount = 0
            for (habit in allHabits) {
                val count = byHabit[habit.id]?.count { it.stepsCompleted >= habit.dailySteps } ?: 0
                if (count > mostCompletedCount) {
                    mostCompletedCount = count
                    mostCompletedName = habit.name
                }
            }

            // Millor setmana (mes completions totals)
            val byWeek = allCompletions.groupBy { completion ->
                val date = LocalDate.parse(completion.date, formatter)
                date.minusDays(date.dayOfWeek.value.toLong() - 1)
            }
            val bestWeekCount = byWeek.maxOfOrNull { it.value.size } ?: 0

            // Dies actius totals (dies amb almenys una completio)
            val totalDays = allCompletions.map { it.date }.distinct().size

            _starStats.value = StarStats(
                bestStreak = bestStreak,
                bestStreakHabitName = bestStreakHabitName,
                currentStreak = currentStreak,
                mostCompletedHabitName = mostCompletedName,
                mostCompletedCount = mostCompletedCount,
                bestWeekCount = bestWeekCount,
                totalCompletionDays = totalDays
            )
        }
    }

    // --- PENALITZACIONS ---

    private fun loadPenalties() {
        viewModelScope.launch {
            val todayDate = LocalDate.now()
            // Penalitzacions nomes per habits actius (no arxivats)
            val activeHabits = dao.getAllHabitsOnce().filter { !it.isArchived }

            var totalPenalty = 0
            var totalBonus = 0

            for (habit in activeHabits) {
                val createdDate = LocalDate.ofEpochDay(habit.createdAt / (1000 * 60 * 60 * 24))
                var weekStart = createdDate.with(DayOfWeek.MONDAY)
                val currentWeekMonday = todayDate.with(DayOfWeek.MONDAY)

                var ws = weekStart
                while (ws.isBefore(currentWeekMonday)) {
                    val we = ws.plusDays(6)
                    val effectiveStart = if (ws.isBefore(createdDate)) createdDate else ws
                    val effectiveDays = ChronoUnit.DAYS.between(effectiveStart, we).toInt() + 1
                    val adjustedTarget = if (effectiveDays >= 7) habit.weeklyTarget
                        else (habit.weeklyTarget * effectiveDays / 7).coerceAtLeast(1)

                    val completions = dao.getFullCompletionCountBetween(
                        habit.id, effectiveStart.format(formatter), we.format(formatter)
                    )

                    if (completions < adjustedTarget) {
                        totalPenalty += (adjustedTarget - completions) * (habit.points / 2)
                    } else if (completions > adjustedTarget) {
                        totalBonus += (completions - adjustedTarget) * (habit.points / 2)
                    }

                    ws = ws.plusWeeks(1)
                }
            }
            _penaltyPoints.value = totalPenalty
            _bonusPoints.value = totalBonus
        }
    }

    // --- HABITS CRUD ---

    fun addHabit(name: String, description: String, points: Int, weeklyTarget: Int = 7, dailySteps: Int = 1) {
        viewModelScope.launch {
            dao.insertHabit(
                Habit(name = name, description = description, points = points, weeklyTarget = weeklyTarget, dailySteps = dailySteps)
            )
            loadPenalties()
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch {
            dao.updateHabit(habit)
        }
    }

    fun archiveHabit(habit: Habit) {
        viewModelScope.launch {
            dao.updateHabit(habit.copy(isArchived = true))
            loadPenalties()
        }
    }

    fun unarchiveHabit(habit: Habit) {
        viewModelScope.launch {
            dao.updateHabit(habit.copy(isArchived = false))
            loadPenalties()
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            dao.deleteHabit(habit)
            loadPenalties()
        }
    }

    fun incrementStep(habitId: Long, dailySteps: Int) {
        viewModelScope.launch {
            val existing = dao.getCompletion(habitId, today)
            if (existing == null) {
                dao.insertCompletion(HabitCompletion(habitId = habitId, date = today, stepsCompleted = 1))
            } else if (existing.stepsCompleted < dailySteps) {
                dao.updateCompletionSteps(habitId, today, existing.stepsCompleted + 1)
            } else {
                dao.deleteCompletion(habitId, today)
            }
            loadWeekData(_selectedWeekOffset.value)
        }
    }

    fun getStepsToday(habitId: Long, completions: List<HabitCompletion>): Int {
        return completions.find { it.habitId == habitId }?.stepsCompleted ?: 0
    }
}

class HabitViewModelFactory(private val dao: HabitDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HabitViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return HabitViewModel(dao) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
