package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.LeitorWordApp
import com.example.ui.viewmodel.LeitorWordViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        val app = application as LeitorWordApplication
        setContent {
            val viewModel: LeitorWordViewModel = viewModel(
                factory = LeitorWordViewModel.Factory(applicationContext, app.container)
            )
            LeitorWordApp(viewModel = viewModel)
        }
    }
}
