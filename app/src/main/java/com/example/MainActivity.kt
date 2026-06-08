package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.example.data.SkyRunnerDatabase
import com.example.data.SkyRunnerRepository
import com.example.game.GameViewModel
import com.example.game.GameViewModelFactory
import com.example.ui.MainGameScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val database by lazy { SkyRunnerDatabase.getDatabase(applicationContext) }
    private val repository by lazy { SkyRunnerRepository(database.skyRunnerDao()) }

    private val viewModel: GameViewModel by viewModels {
        GameViewModelFactory(application, repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    // Full-screen visual canvas respects safe drawing via the internal screen
                    MainGameScreen(viewModel)
                }
            }
        }
    }
}
