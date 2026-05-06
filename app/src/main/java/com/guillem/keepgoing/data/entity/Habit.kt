package com.guillem.keepgoing.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val icon: String = "check_circle",
    val points: Int = 10,
    val weeklyTarget: Int = 7, // Dies per setmana (1-7). 7 = cada dia
    val dailySteps: Int = 1, // 1 = binari (fet/no fet), >1 = multi-pas (ex: 3L aigua)
    val isArchived: Boolean = false, // Arxivat: no apareix a la llista diaria pero conserva historial
    val createdAt: Long = System.currentTimeMillis()
)