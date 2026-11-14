package com.uit.vocabbuilder

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.uit.vocabbuilder.ui.navigation.AppNavigation
import com.uit.vocabbuilder.ui.navigation.BottomNavigationBar
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as VocabApp
        setContent {
            VocabBuilderTheme {
                val navController = rememberNavController()
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        BottomNavigationBar(navController = navController)
                    }
                ) { innerPadding ->
                    AppNavigation(
                        navController = navController,
                        repository = app.repository,
                        tts = app.tts,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
