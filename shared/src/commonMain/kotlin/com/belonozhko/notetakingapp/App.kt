package com.belonozhko.notetakingapp

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.belonozhko.notetakingapp.di.appModules
import com.belonozhko.notetakingapp.presentation.navigation.AppNavigation
import com.belonozhko.notetakingapp.presentation.theme.AppTheme
import org.koin.compose.KoinApplication
import org.koin.core.KoinApplication
import org.koin.dsl.koinConfiguration

@Composable
@Preview
fun App() {
    KoinApplication(
        configuration = koinConfiguration {
            modules(appModules)
        }
    ) {
        AppTheme {
            AppNavigation()
        }
    }
}