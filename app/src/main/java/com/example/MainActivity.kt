package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import com.example.ui.KinbookApp
import com.example.ui.KinbookViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as KinbookApplication
        val factory = KinbookViewModel.Factory(app.repository, app.themePreferences)
        val viewModel = ViewModelProvider(this, factory)[KinbookViewModel::class.java]

        setContent {
            KinbookApp(viewModel = viewModel)
        }
    }
}
