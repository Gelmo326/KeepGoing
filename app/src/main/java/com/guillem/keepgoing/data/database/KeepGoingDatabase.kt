package com.guillem.keepgoing.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.guillem.keepgoing.data.dao.HabitDao
import com.guillem.keepgoing.data.entity.Habit
import com.guillem.keepgoing.data.entity.HabitCompletion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Database(
    entities = [Habit::class, HabitCompletion::class],
    version = 4,
    exportSchema = false
)
abstract class KeepGoingDatabase : RoomDatabase() {

    abstract fun habitDao(): HabitDao

    companion object {
        @Volatile
        private var INSTANCE: KeepGoingDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN weeklyTarget INTEGER NOT NULL DEFAULT 7")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN dailySteps INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE habit_completions ADD COLUMN stepsCompleted INTEGER NOT NULL DEFAULT 1")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
            }
        }

        private suspend fun seedDatabase(dao: HabitDao) {
            val formatter = DateTimeFormatter.ISO_LOCAL_DATE
            val today = LocalDate.now()
            val startDate = today.minusDays(29) // 30 dies de dades
            val createdAt = startDate.atStartOfDay().toEpochSecond(java.time.ZoneOffset.UTC) * 1000

            // Crear habits amb createdAt de fa 30 dies
            val habitIds = listOf(
                dao.insertHabit(Habit(name = "Beure 3L d'aigua", description = "Hidratar-se be al llarg del dia", points = 10, weeklyTarget = 7, dailySteps = 3, createdAt = createdAt)),
                dao.insertHabit(Habit(name = "No menjar ultraprocessats", description = "Evitar fast food i sucres afegits", points = 10, weeklyTarget = 7, createdAt = createdAt)),
                dao.insertHabit(Habit(name = "Fer 30 min d'exercici", description = "Córrer, gym, natació o qualsevol esport", points = 15, weeklyTarget = 3, createdAt = createdAt)),
                dao.insertHabit(Habit(name = "Dormir 8 hores", description = "Descans complet per rendir al màxim", points = 2, weeklyTarget = 7,dailySteps = 8, createdAt = createdAt)),
                dao.insertHabit(Habit(name = "Llegir 20 minuts", description = "Llibres o articles, no pantalles", points = 10, weeklyTarget = 7, createdAt = createdAt)),
                dao.insertHabit(Habit(name = "Planificar el dia", description = "Organitzar tasques i prioritats al matí", points = 5, weeklyTarget = 7, createdAt = createdAt)),
                dao.insertHabit(Habit(name = "Skincare matí i nit", description = "Rutina de cura de la pell", points = 5, weeklyTarget = 7, dailySteps = 2, createdAt = createdAt)),
            )

            // Patrons de completio realistes per cada habit (probabilitat per dia)
            // index 0: Beure aigua (3 passos), 1: Ultraprocessats, 2: Exercici,
            // 3: Dormir, 4: Llegir, 5: Planificar, 6: Skincare
            val completionPatterns = listOf(
                0.85, // Aigua: quasi cada dia
                0.70, // Ultraprocessats: de vegades falla
                0.50, // Exercici: ~3-4 dies/setmana
                0.80, // Dormir: bastant constant
                0.60, // Llegir: irregular
                0.75, // Planificar: bastant bo
                0.90, // Skincare: molt constant
            )

            // Patrons per dia de la setmana (0=dilluns..6=diumenge)
            // Caps de setmana: menys exercici, mes lectura, menys planificacio
            val weekendModifier = mapOf(
                2 to 0.7,  // Exercici: menys al cap de setmana
                4 to 1.3,  // Llegir: mes al cap de setmana
                5 to 0.5,  // Planificar: menys al cap de setmana
            )

            // Seed pseudo-aleatori determinista
            var seed = 42L

            for (dayOffset in 0L until 30L) {
                val date = startDate.plusDays(dayOffset)
                if (date >= today) break // No generar dades per avui
                val dateStr = date.format(formatter)
                val isWeekend = date.dayOfWeek.value >= 6

                for (i in habitIds.indices) {
                    // Calcular probabilitat
                    var prob = completionPatterns[i]
                    if (isWeekend && weekendModifier.containsKey(i)) {
                        prob *= weekendModifier[i]!!
                    }
                    // Millorar probabilitat gradualment (l'usuari millora amb el temps)
                    prob += dayOffset * 0.005

                    // Pseudo-random determinista
                    seed = (seed * 1103515245 + 12345) and 0x7fffffff
                    val rand = (seed % 100) / 100.0

                    if (rand < prob) {
                        if (i == 0) {
                            // Aigua: passos variables (1, 2 o 3)
                            seed = (seed * 1103515245 + 12345) and 0x7fffffff
                            val stepsRand = (seed % 100) / 100.0
                            val steps = when {
                                stepsRand < 0.15 -> 1 // 15% nomes 1L
                                stepsRand < 0.35 -> 2 // 20% nomes 2L
                                else -> 3              // 65% els 3L complets
                            }
                            dao.insertCompletion(HabitCompletion(habitId = habitIds[i], date = dateStr, stepsCompleted = steps))
                        } else {
                            dao.insertCompletion(HabitCompletion(habitId = habitIds[i], date = dateStr, stepsCompleted = 1))
                        }
                    }
                }
            }
        }

        fun getDatabase(context: Context): KeepGoingDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    KeepGoingDatabase::class.java,
                    "keepgoing_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.habitDao()?.let { dao ->
                                    seedDatabase(dao)
                                }
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}