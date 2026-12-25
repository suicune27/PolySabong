package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.game.GameViewModel
import com.example.ui.GameScreen
import com.example.ui.theme.PolySabongTheme

class MainActivity : ComponentActivity() {
    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PolySabongTheme {
                GameScreen(viewModel = gameViewModel)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val action = event.action
        if (action == KeyEvent.ACTION_DOWN || action == KeyEvent.ACTION_UP) {
            if (gameViewModel.handleKeyEvent(event.keyCode, action == KeyEvent.ACTION_DOWN)) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }
}
