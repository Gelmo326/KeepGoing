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
    val createdAt: Long = System.currentTimeMillis()
)