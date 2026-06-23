package com.belonozhko.notetakingapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.belonozhko.notetakingapp.data.local.AppDatabaseHolder
import com.belonozhko.notetakingapp.data.local.DatabaseContextHolder
import com.belonozhko.notetakingapp.data.local.createAppDatabase

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Room инициализируется здесь, а не в shared: Android нужен Context.
        // androidApp не подключает KSP — только вызывает фабрику из shared.
        DatabaseContextHolder.init(applicationContext)
        AppDatabaseHolder.init(createAppDatabase())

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