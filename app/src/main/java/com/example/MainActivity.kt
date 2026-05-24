package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.game.GameViewModel
import com.example.ui.MainGameScreen
import com.example.ui.ModMenuLayout
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme(darkTheme = true, dynamicColor = false) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF010103))
                        .safeDrawingPadding()
                ) {
                    if (viewModel.currentScreen == "modmenu") {
                        ModMenuLayout(viewModel = viewModel)
                    } else {
                        MainGameScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
