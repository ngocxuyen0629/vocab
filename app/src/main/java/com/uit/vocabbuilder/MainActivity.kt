package com.uit.vocabbuilder

import android.content.pm.ApplicationInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.uit.vocabbuilder.ui.navigation.AppNavigation
import com.uit.vocabbuilder.ui.navigation.BottomNavigationBar
import com.uit.vocabbuilder.ui.navigation.Screen
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as VocabApp
        // Demo Paging: chỉ bản debug mới seed 1.000 từ. Gọi ở đây thay vì VocabApp để
        // Robolectric (tạo VocabApp cho mọi unit test) không chạy seed nền trên DB thật.
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0) {
            lifecycleScope.launch { app.repository.seedDemoWords() }
        }
        setContent {
            VocabBuilderTheme {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                // Chỉ hiện bottom bar ở các tab chính; màn con (Chi tiết từ) có nút quay lại riêng.
                val route = backStackEntry?.destination?.route
                val showBottomBar = route == null || Screen.entries.any { it.route == route }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (showBottomBar) BottomNavigationBar(navController = navController)
                    }
                ) { innerPadding ->
                    AppNavigation(
                        navController = navController,
                        dictionaryRepository = { app.dictionaryRepository },
                        savedWordRepository = app.savedWordRepository,
                        repository = app.repository,
                        tts = app.tts,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}
