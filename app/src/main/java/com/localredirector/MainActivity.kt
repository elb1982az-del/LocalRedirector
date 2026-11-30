package com.localredirector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.localredirector.ui.MainScreen
import com.localredirector.ui.theme.Theme

class MainActivity : ComponentActivity() {
    override fun onCreate(s: Bundle?) {
        super.onCreate(s)
        setContent {
            Theme {
                MainScreen(viewModel = viewModel())
            }
        }
    }
}