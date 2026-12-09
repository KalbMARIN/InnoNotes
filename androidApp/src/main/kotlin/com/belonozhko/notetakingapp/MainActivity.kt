package com.belonozhko.notetakingapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.belonozhko.notetakingapp.data.local.DatabaseContextHolder

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Базу Room создаёт Koin (single в AppModule), но Android-фабрике нужен Context.
        // Поэтому кладём applicationContext в холдер до первого запроса AppDatabase.
        DatabaseContextHolder.init(applicationContext)

        setContent {
            App()
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}