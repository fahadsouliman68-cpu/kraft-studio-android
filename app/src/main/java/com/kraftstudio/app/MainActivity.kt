package com.kraftstudio.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.kraftstudio.app.ui.KraftApp
import com.kraftstudio.app.ui.theme.KraftTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KraftTheme {
                KraftApp()
            }
        }
    }
}
