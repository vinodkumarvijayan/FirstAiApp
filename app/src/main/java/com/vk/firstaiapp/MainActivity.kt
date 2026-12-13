package com.vk.firstaiapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.vk.firstaiapp.presentation.navigation.AppNavigation
import com.vk.firstaiapp.ui.theme.FirstAiAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            FirstAiAppTheme {
                AppNavigation()
            }
        }
    }
}
