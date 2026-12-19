package com.vk.firstaiapp.presentation.navigation

/**
 * Defines the navigation routes for the 31 Days of Android AI application.
 * Using a sealed class for routing is a best practice to ensure type safety
 * and prevent typos when navigating between screens.
 */
sealed class Screen(val route: String) {
    /** The main list of all 31 days. */
    object Home : Screen("home")

    /** Screen for Day 1 & 2: Chat & LLM Basics */
    object Chat : Screen("chat")

    /** Screen for Day 3: Sampler Playground (Temperature, Top-K, Top-P) */
    object Sampler : Screen("sampler")

    /** Screen for Day 4: Roast Reviewer (Personas & Prompts) */
    object Roast : Screen("roast")

    /** Screen for Day 5: Mock Interviewer (Multi-turn Chat & Memory) */
    object MockInterview : Screen("mock_interview")

    /** Screen for Day 6: Reliable Output (Structured JSON Quiz Show) */
    object Quiz : Screen("quiz")

    /** Screen for Day 7: Production-Safe AI (Retries, Timeout, App Check) */
    object SafeDemo : Screen("safe_demo")

    /** Screen for Day 8: Why On-Device AI (Can my phone run AI?) */
    object DeviceCheck : Screen("device_check")

    /** Screen for Day 9: Ready-made On-Device AI (Offline summariser) */
    object OfflineSummarizer : Screen("offline_summarizer")
}