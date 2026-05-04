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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class HabitViewModel(private val dao: HabitDao) : ViewModel() {

    private val today = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)

    val habits: StateFlow<List<Habit>> = dao.getAllHabits()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayCompletions: StateFlow<List<HabitCompletion>> = dao.getCompletionsForDate(today)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val totalPoints: StateFlow<Int> = dao.getTotalPoints()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Completions setmanals per al grafic
    private val _weeklyCompletions = MutableStateFlow<Map<String, Int>>(emptyMap())
    val weeklyCompletions: StateFlow<Map<String, Int>> = _weeklyCompletions.asStateFlow()

    init {
        loadWeeklyStats()
    }

    private fun loadWeeklyStats() {
        val endDate = LocalDate.now()
        val startDate = endDate.minusDays(6)
        val formatter = DateTimeFormatter.ISO_LOCAL_DATE

        viewModelScope.launch {
            dao.getCompletionsBetween(
                startDate.format(formatter),
                endDate.format(formatter)
            ).collect { completions ->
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
    }

    fun addHabit(name: String, description: String, points: Int) {
        viewModelScope.launch {
            dao.insertHabit(
                Habit(name = name, description = description, points = points)
            )
        }
    }

    fun updateHabit(habit: Habit) {
        viewModelScope.launch {
            dao.updateHabit(habit)
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch {
            dao.deleteHabit(habit)
        }
    }

    fun toggleCompletion(habitId: Long) {
        viewModelScope.launch {
            val existing = dao.getCompletion(habitId, today)
            if (existing != null) {
                dao.deleteCompletion(habitId, today)
            } else {
                dao.insertCompletion(HabitCompletion(habitId = habitId, date = today))
            }
            loadWeeklyStats()
        }
    }

    fun isCompletedToday(habitId: Long, completions: List<HabitCompletion>): Boolean {
        return completions.any { it.habitId == habitId }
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