package com.uit.vocabbuilder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.uit.vocabbuilder.ui.navigation.AppNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as VocabApp
        setContent {
            MaterialTheme {
                AppNavHost(repository = app.repository, tts = app.tts)
            }
        }
    }
}
