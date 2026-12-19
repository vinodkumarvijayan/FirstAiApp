package com.vk.firstaiapp.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vk.firstaiapp.presentation.chat.ChatScreen
import com.vk.firstaiapp.presentation.chat.MockInterviewScreen
import com.vk.firstaiapp.presentation.chat.RoastScreen
import com.vk.firstaiapp.presentation.home.HomeScreen
import com.vk.firstaiapp.presentation.ondevice.DeviceCheckScreen
import com.vk.firstaiapp.presentation.ondevice.SummarizerScreen
import com.vk.firstaiapp.presentation.quiz.QuizScreen
import com.vk.firstaiapp.presentation.safe.SafeDemoScreen
import com.vk.firstaiapp.presentation.sampler.SamplerScreen
import com.vk.firstaiapp.ui.theme.FirstAiAppTheme

/**
 * Main Navigation Host for the entire application.
 * Manages the routing between the Home list and the specific Day details screens.
 */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        // Master List Screen
        composable(Screen.Home.route) {
            HomeScreen(onNavigate = { route -> navController.navigate(route) })
        }

        // Detail Screen: Day 1 & 2
        composable(Screen.Chat.route) {
            ChatScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Detail Screen: Day 3
        composable(Screen.Sampler.route) {
            SamplerScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Detail Screen: Day 4
        composable(Screen.Roast.route) {
            RoastScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Detail Screen: Day 5: Mock Interviewer
        composable(Screen.MockInterview.route) {
            MockInterviewScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Detail Screen: Day 6: Reliable Output (Quiz Show)
        composable(Screen.Quiz.route) {
            QuizScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Detail Screen: Day 7: Production-Safe AI
        composable(Screen.SafeDemo.route) {
            SafeDemoScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Detail Screen: Day 8: Can my phone run AI?
        composable(Screen.DeviceCheck.route) {
            DeviceCheckScreen(onNavigateBack = { navController.popBackStack() })
        }

        // Detail Screen: Day 9: Offline summariser
        composable(Screen.OfflineSummarizer.route) {
            SummarizerScreen(onNavigateBack = { navController.popBackStack() })
        }
    }
}

@Preview(name = "App Navigation Preview", showBackground = true)
@Composable
fun AppNavigationPreview() {
    FirstAiAppTheme {
        AppNavigation()
    }
}