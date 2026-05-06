package com.guillem.keepgoing.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.guillem.keepgoing.data.entity.Habit
import com.guillem.keepgoing.data.entity.HabitCompletion
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {

    @Query("SELECT * FROM habits ORDER BY createdAt DESC")
    fun getAllHabits(): Flow<List<Habit>>

    // Nomes habits actius (no arxivats) per la pantalla principal
    @Query("SELECT * FROM habits WHERE isArchived = 0 ORDER BY createdAt DESC")
    fun getActiveHabits(): Flow<List<Habit>>

    // Habits arxivats
    @Query("SELECT * FROM habits WHERE isArchived = 1 ORDER BY createdAt DESC")
    fun getArchivedHabits(): Flow<List<Habit>>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getHabitById(id: Long): Habit?

    @Insert
    suspend fun insertHabit(habit: Habit): Long

    @Update
    suspend fun updateHabit(habit: Habit)

    @Delete
    suspend fun deleteHabit(habit: Habit)

    // Completions
    @Insert
    suspend fun insertCompletion(completion: HabitCompletion)

    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND date = :date")
    suspend fun deleteCompletion(habitId: Long, date: String)

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND date = :date LIMIT 1")
    suspend fun getCompletion(habitId: Long, date: String): HabitCompletion?

    @Query("SELECT * FROM habit_completions WHERE date = :date")
    fun getCompletionsForDate(date: String): Flow<List<HabitCompletion>>

    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId AND date BETWEEN :startDate AND :endDate")
    fun getCompletionsForHabitBetween(habitId: Long, startDate: String, endDate: String): Flow<List<HabitCompletion>>

    @Query("SELECT * FROM habit_completions WHERE date BETWEEN :startDate AND :endDate")
    fun getCompletionsBetween(startDate: String, endDate: String): Flow<List<HabitCompletion>>

    // Punts totals (proporcionals als passos completats)
    @Query("SELECT COALESCE(SUM(h.points * hc.stepsCompleted / h.dailySteps), 0) FROM habit_completions hc INNER JOIN habits h ON hc.habitId = h.id")
    fun getTotalPoints(): Flow<Int>

    // Per calcular penalitzacions: obtenir tots els habits (suspend)
    @Query("SELECT * FROM habits")
    suspend fun getAllHabitsOnce(): List<Habit>

    // Comptar dies completament acabats (tots els passos) per habit en un rang de dates
    @Query("SELECT COUNT(*) FROM habit_completions hc INNER JOIN habits h ON hc.habitId = h.id WHERE hc.habitId = :habitId AND hc.date BETWEEN :startDate AND :endDate AND hc.stepsCompleted >= h.dailySteps")
    suspend fun getFullCompletionCountBetween(habitId: Long, startDate: String, endDate: String): Int

    // Actualitzar passos d'una completio existent
    @Query("UPDATE habit_completions SET stepsCompleted = :steps, completedAt = :completedAt WHERE habitId = :habitId AND date = :date")
    suspend fun updateCompletionSteps(habitId: Long, date: String, steps: Int, completedAt: Long = System.currentTimeMillis())
}