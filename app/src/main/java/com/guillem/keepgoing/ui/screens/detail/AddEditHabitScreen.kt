package com.guillem.keepgoing.ui.screens.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.guillem.keepgoing.viewmodel.HabitViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditHabitScreen(
    viewModel: HabitViewModel,
    habitId: Long?,
    onBack: () -> Unit
) {
    val isEditing = habitId != null
    val habits by viewModel.habits.collectAsState()

    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var points by remember { mutableStateOf("10") }
    var weeklyTarget by remember { mutableIntStateOf(7) }
    var dailySteps by remember { mutableIntStateOf(1) }
    var showArchiveDialog by remember { mutableStateOf(false) }

    // Carregar dades si estem editant
    val habitToEdit = if (isEditing) habits.find { it.id == habitId } else null
    LaunchedEffect(habitToEdit) {
        habitToEdit?.let {
            name = it.name
            description = it.description
            points = it.points.toString()
            weeklyTarget = it.weeklyTarget
            dailySteps = it.dailySteps
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditing) "Editar Habit" else "Nou Habit") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tornar")
                    }
                },
                actions = {
                    if (isEditing) {
                        IconButton(onClick = { showArchiveDialog = true }) {
                            Icon(
                                Icons.Default.Archive,
                                contentDescription = "Arxivar",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nom de l'habit") },
                placeholder = { Text("Ex: Beure 3L d'aigua") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Descripció (opcional)") },
                placeholder = { Text("Ex: Beure aigua durant tot el dia") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = points,
                onValueChange = { points = it.filter { c -> c.isDigit() } },
                label = { Text("Punts per completar") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Selector d'objectiu setmanal
            Text(
                text = "Objectiu setmanal: $weeklyTarget ${if (weeklyTarget == 1) "dia" else "dies"}/setmana",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (1..7).forEach { day ->
                    FilterChip(
                        selected = day <= weeklyTarget,
                        onClick = { weeklyTarget = day },
                        label = { Text("$day") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (weeklyTarget == 7) "Cada dia" else "Si superes l'objectiu, guanyes punts extra!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Selector de passos diaris
            Text(
                text = if (dailySteps == 1) "Passos diaris: 1 (tot o res)"
                       else "Passos diaris: $dailySteps",
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = dailySteps.toFloat(),
                    onValueChange = { dailySteps = it.toInt() },
                    valueRange = 1f..10f,
                    steps = 8,
                    modifier = Modifier.weight(1f)
                )
                Text("10", style = MaterialTheme.typography.labelMedium)
            }
            Text(
                text = if (dailySteps == 1) "Marca l'habit com a fet o no fet"
                       else "Completa en $dailySteps passos al llarg del dia (toca per avançar)",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    val pts = points.toIntOrNull() ?: 10
                    if (name.isNotBlank()) {
                        if (isEditing && habitToEdit != null) {
                            viewModel.updateHabit(
                                habitToEdit.copy(name = name, description = description, points = pts, weeklyTarget = weeklyTarget, dailySteps = dailySteps)
                            )
                        } else {
                            viewModel.addHabit(name = name, description = description, points = pts, weeklyTarget = weeklyTarget, dailySteps = dailySteps)
                        }
                        onBack()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = name.isNotBlank()
            ) {
                Text(if (isEditing) "Actualitzar" else "Crear Habit")
            }
        }
    }

    // Dialog d'arxivar/eliminar
    if (showArchiveDialog && habitToEdit != null) {
        AlertDialog(
            onDismissRequest = { showArchiveDialog = false },
            title = { Text("Arxivar habit") },
            text = {
                Column {
                    Text("Que vols fer amb \"${habitToEdit.name}\"?")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Arxivar: l'habit desapareix de la llista diaria pero conserva tot l'historial i les ratxes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.archiveHabit(habitToEdit)
                        showArchiveDialog = false
                        onBack()
                    }
                ) { Text("Arxivar") }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            viewModel.deleteHabit(habitToEdit)
                            showArchiveDialog = false
                            onBack()
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Eliminar definitiu") }
                    TextButton(onClick = { showArchiveDialog = false }) { Text("Cancel·lar") }
                }
            }
        )
    }
}