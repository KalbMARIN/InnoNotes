package com.belonozhko.notetakingapp

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.belonozhko.notetakingapp.theme.AppTheme
import com.belonozhko.notetakingapp.ui.Screen
import com.belonozhko.notetakingapp.ui.maim.MainScreen
import com.belonozhko.notetakingapp.ui.onboarding.OnboardingScreen

@Composable
@Preview
fun App() {
    val backStack = remember { mutableStateListOf<Screen>(Screen.Onboarding) }
    AppTheme {
        NavDisplay(
            backStack = backStack,
            entryProvider = entryProvider {

                entry<Screen.Onboarding> {
                    OnboardingScreen(
                        onContinueClicked = {
                            backStack.add(Screen.Main)
                        }
                    )
                }
                entry<Screen.Main> {
                    MainScreen()
                }
            }
        )
    }
}