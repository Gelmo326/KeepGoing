package com.guillem.keepgoing.ui.screens.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.guillem.keepgoing.data.entity.Habit
import com.guillem.keepgoing.data.entity.HabitCompletion
import com.guillem.keepgoing.viewmodel.HabitViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    viewModel: HabitViewModel,
    onBack: () -> Unit
) {
    val totalPoints by viewModel.totalPoints.collectAsState()
    val penaltyPoints by viewModel.penaltyPoints.collectAsState()
    val bonusPoints by viewModel.bonusPoints.collectAsState()
    val netPoints = (totalPoints + bonusPoints - penaltyPoints).coerceAtLeast(0)
    val weeklyCompletions by viewModel.weeklyCompletions.collectAsState()
    val weekLabel by viewModel.weekLabel.collectAsState()
    val selectedWeekOffset by viewModel.selectedWeekOffset.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val selectedMonth by viewModel.selectedMonth.collectAsState()
    val monthlyCompletions by viewModel.monthlyCompletions.collectAsState()
    val monthLabel by viewModel.monthLabel.collectAsState()
    val archivedHabits by viewModel.archivedHabits.collectAsState()
    val starStats by viewModel.starStats.collectAsState()
    val selectedDay by viewModel.selectedDay.collectAsState()
    val selectedDayCompletions by viewModel.selectedDayCompletions.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Estadistiques") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tornar")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Targeta de punts totals
            PointsCard(netPoints, bonusPoints, penaltyPoints)

            Spacer(modifier = Modifier.height(24.dp))

            // 2. Grafic setmanal amb navegacio
            NavigationHeader(
                label = weekLabel,
                onPrev = { viewModel.navigateWeek(-1) },
                onNext = { viewModel.navigateWeek(1) },
                canGoNext = selectedWeekOffset < 0
            )
            Spacer(modifier = Modifier.height(8.dp))
            WeeklyChart(
                weeklyCompletions = weeklyCompletions,
                maxHabits = habits.size,
                onDayClick = { viewModel.selectDay(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 3. Calendari mensual
            NavigationHeader(
                label = monthLabel,
                onPrev = { viewModel.navigateMonth(-1) },
                onNext = { viewModel.navigateMonth(1) },
                canGoNext = !selectedMonth.plusMonths(1).isAfter(LocalDate.now().withDayOfMonth(1))
            )
            Spacer(modifier = Modifier.height(8.dp))
            MonthlyCalendar(
                month = selectedMonth,
                completions = monthlyCompletions,
                maxHabits = habits.size,
                onDayClick = { viewModel.selectDay(it) }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 4. Estadistiques estrella
            StarStatsSection(starStats)

            Spacer(modifier = Modifier.height(24.dp))

            // 5. Resum
            SummaryCard(habits, weeklyCompletions)

            // 6. Habits arxivats (si n'hi ha)
            if (archivedHabits.isNotEmpty()) {
                Spacer(modifier = Modifier.height(24.dp))
                ArchivedHabitsSection(
                    archivedHabits = archivedHabits,
                    onUnarchive = { viewModel.unarchiveHabit(it) }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Dialog detall dia
    if (selectedDay != null) {
        DayDetailDialog(
            dateStr = selectedDay!!,
            completions = selectedDayCompletions,
            onDismiss = { viewModel.clearSelectedDay() }
        )
    }
}

// --- COMPONENTS ---

@Composable
fun PointsCard(netPoints: Int, bonusPoints: Int, penaltyPoints: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.EmojiEvents,
                contentDescription = null,
                modifier = Modifier.size(48.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = "$netPoints",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "punts totals",
                    style = MaterialTheme.typography.bodyLarge
                )
                if (bonusPoints > 0) {
                    Text(
                        text = "+$bonusPoints pts bonus",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
                if (penaltyPoints > 0) {
                    Text(
                        text = "-$penaltyPoints pts perduts",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun NavigationHeader(label: String, onPrev: () -> Unit, onNext: () -> Unit, canGoNext: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev) {
            Icon(Icons.Default.ChevronLeft, contentDescription = "Anterior")
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center
        )
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(Icons.Default.ChevronRight, contentDescription = "Seguent")
        }
    }
}

@Composable
fun WeeklyChart(
    weeklyCompletions: Map<String, Int>,
    maxHabits: Int,
    onDayClick: (String) -> Unit
) {
    val maxValue = maxOf(maxHabits, 1)
    var animate by remember { mutableStateOf(false) }
    LaunchedEffect(weeklyCompletions) { animate = true }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.Bottom
        ) {
            val sortedDays = weeklyCompletions.toSortedMap()

            sortedDays.forEach { (dateStr, count) ->
                val targetHeight = if (maxValue > 0) count.toFloat() / maxValue else 0f
                val animatedHeight by animateFloatAsState(
                    targetValue = if (animate) targetHeight else 0f,
                    animationSpec = tween(durationMillis = 800),
                    label = "barHeight"
                )

                val date = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
                val dayName = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("ca"))
                val isToday = date == LocalDate.now()

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onDayClick(dateStr) }
                ) {
                    Text(
                        text = "$count",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .width(28.dp)
                            .height((120 * animatedHeight).dp.coerceAtLeast(4.dp))
                            .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                            .background(
                                if (isToday) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(
                                if (isToday) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayName.take(2).uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MonthlyCalendar(
    month: LocalDate,
    completions: Map<String, Int>,
    maxHabits: Int,
    onDayClick: (String) -> Unit
) {
    val formatter = DateTimeFormatter.ISO_LOCAL_DATE
    val today = LocalDate.now()
    val daysInMonth = month.lengthOfMonth()
    val firstDayOfWeek = month.dayOfWeek.value // 1=Dilluns, 7=Diumenge

    val dayHeaders = listOf("DL", "DT", "DC", "DJ", "DV", "DS", "DG")

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            // Capsaleres dels dies
            Row(modifier = Modifier.fillMaxWidth()) {
                dayHeaders.forEach { day ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))

            // Graella de dies
            var dayCounter = 1
            val totalCells = firstDayOfWeek - 1 + daysInMonth
            val rows = (totalCells + 6) / 7

            for (row in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - (firstDayOfWeek - 1) + 1

                        if (dayNum < 1 || dayNum > daysInMonth) {
                            // Cel·la buida
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        } else {
                            val date = month.withDayOfMonth(dayNum)
                            val dateStr = date.format(formatter)
                            val count = completions[dateStr] ?: 0
                            val ratio = if (maxHabits > 0) count.toFloat() / maxHabits else 0f
                            val isToday = date == today
                            val isFuture = date.isAfter(today)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(1.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .then(
                                        if (isToday) Modifier.border(
                                            2.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(4.dp)
                                        )
                                        else Modifier
                                    )
                                    .background(
                                        when {
                                            isFuture -> MaterialTheme.colorScheme.surface
                                            count == 0 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                                            else -> MaterialTheme.colorScheme.primary.copy(
                                                alpha = (0.15f + ratio * 0.85f).coerceIn(0.15f, 1f)
                                            )
                                        }
                                    )
                                    .then(
                                        if (!isFuture) Modifier.clickable { onDayClick(dateStr) }
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "$dayNum",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isFuture -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                                            ratio > 0.6f -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (count > 0 && !isFuture) {
                                        Text(
                                            text = "$count",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (ratio > 0.6f) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                                    else MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StarStatsSection(starStats: com.guillem.keepgoing.viewmodel.StarStats) {
    Text(
        text = "Estadistiques estrella",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(8.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(
                    icon = Icons.Default.LocalFireDepartment,
                    title = "Millor ratxa",
                    value = "${starStats.bestStreak} dies",
                    subtitle = starStats.bestStreakHabitName,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                StatItem(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    title = "Ratxa actual",
                    value = "${starStats.currentStreak} dies",
                    subtitle = "",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                StatItem(
                    icon = Icons.Default.Star,
                    title = "Mes completat",
                    value = "${starStats.mostCompletedCount} cops",
                    subtitle = starStats.mostCompletedHabitName,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(12.dp))
                StatItem(
                    icon = Icons.Default.CalendarMonth,
                    title = "Dies actius",
                    value = "${starStats.totalCompletionDays}",
                    subtitle = "de 30 dies",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun StatItem(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SummaryCard(habits: List<Habit>, weeklyCompletions: Map<String, Int>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Resum",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            val totalWeekCompletions = weeklyCompletions.values.sum()
            val possibleCompletions = habits.size * 7
            Text(text = "Habits actius: ${habits.size}")
            Text(text = "Completats aquesta setmana: $totalWeekCompletions")
            if (possibleCompletions > 0) {
                val percentage = (totalWeekCompletions * 100) / possibleCompletions
                Text(text = "Percentatge setmanal: $percentage%")
            }
        }
    }
}

@Composable
fun DayDetailDialog(
    dateStr: String,
    completions: List<Pair<Habit, HabitCompletion?>>,
    onDismiss: () -> Unit
) {
    val date = LocalDate.parse(dateStr, DateTimeFormatter.ISO_LOCAL_DATE)
    val dayName = date.dayOfWeek.getDisplayName(TextStyle.FULL, Locale("ca"))
        .replaceFirstChar { it.uppercase() }
    val monthName = date.month.getDisplayName(TextStyle.FULL, Locale("ca"))
    val title = "$dayName ${date.dayOfMonth} de $monthName"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                if (completions.isEmpty()) {
                    Text("No hi ha dades per aquest dia")
                } else {
                    completions.forEach { (habit, completion) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Icona d'estat
                            val isFullyCompleted = completion != null && completion.stepsCompleted >= habit.dailySteps
                            val isPartial = completion != null && completion.stepsCompleted < habit.dailySteps

                            Icon(
                                imageVector = when {
                                    isFullyCompleted -> Icons.Default.Check
                                    isPartial -> Icons.AutoMirrored.Filled.TrendingUp
                                    else -> Icons.Default.Close
                                },
                                contentDescription = null,
                                tint = when {
                                    isFullyCompleted -> MaterialTheme.colorScheme.primary
                                    isPartial -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                                },
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = habit.name,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = when {
                                    isFullyCompleted -> "Completat"
                                    isPartial -> "${completion!!.stepsCompleted}/${habit.dailySteps}"
                                    else -> "No fet"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = when {
                                    isFullyCompleted -> MaterialTheme.colorScheme.primary
                                    isPartial -> MaterialTheme.colorScheme.tertiary
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Tancar")
            }
        }
    )
}

@Composable
fun ArchivedHabitsSection(
    archivedHabits: List<Habit>,
    onUnarchive: (Habit) -> Unit
) {
    Text(
        text = "Habits retirats",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
    Spacer(modifier = Modifier.height(8.dp))
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            archivedHabits.forEach { habit ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = habit.name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "+${habit.points} pts · ${habit.weeklyTarget}/sem",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    IconButton(onClick = { onUnarchive(habit) }) {
                        Icon(
                            Icons.Default.Unarchive,
                            contentDescription = "Desarxivar",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
