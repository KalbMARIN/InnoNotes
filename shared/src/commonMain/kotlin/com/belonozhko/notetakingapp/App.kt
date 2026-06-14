package com.belonozhko.notetakingapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.belonozhko.notetakingapp.theme.AppTheme
import com.belonozhko.notetakingapp.ui.onboarding.OnboardingScreen

@Composable
@Preview
fun App() {
    AppTheme {
        // Вызываем наш новый экран
        OnboardingScreen(
            onGoogleSignInClick = {
                // Сюда мы позже добавим логику Firebase Auth
                println("Кнопка Google нажата!")
            }
        )
    }
}