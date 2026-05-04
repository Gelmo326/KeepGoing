package com.guillem.keepgoing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.guillem.keepgoing.navigation.NavGraph
import com.guillem.keepgoing.ui.theme.KeepGoingTheme
import com.guillem.keepgoing.viewmodel.HabitViewModel
import com.guillem.keepgoing.viewmodel.HabitViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KeepGoingTheme {
                val app = application as KeepGoingApp
                val viewModel: HabitViewModel = viewModel(
                    factory = HabitViewModelFactory(app.database.habitDao())
                )
                val navController = rememberNavController()
                NavGraph(navController = navController, viewModel = viewModel)
            }
        }
    }
}