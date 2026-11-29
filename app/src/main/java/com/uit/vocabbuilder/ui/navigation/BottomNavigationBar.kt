package com.uit.vocabbuilder.ui.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.uit.vocabbuilder.ui.theme.VocabBuilderTheme

@Composable
fun BottomNavigationBar(
    navController: NavController,
    modifier: Modifier = Modifier
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    NavigationBar(modifier = modifier) {
        Screen.entries.forEach { screen ->
            NavigationBarItem(
                selected = currentRoute == screen.route,
                onClick = { navController.navigateToTab(screen.route) },
                // Icon chỉ mang tính trang trí, label bên dưới đã mô tả tab cho TalkBack.
                icon = { Icon(imageVector = screen.icon, contentDescription = null) },
                label = { Text(text = stringResource(screen.titleRes)) }
            )
        }
    }
}

/**
 * Chuyển sang một tab chính như khi bấm trên thanh điều hướng: giữ trạng thái từng tab và không
 * chồng nhiều bản của cùng một tab. Dùng chung cho các nút trong màn (vd. Sổ từ -> Thẻ lật).
 */
fun NavController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

@Preview(showBackground = true)
@Composable
private fun BottomNavigationBarPreview() {
    VocabBuilderTheme {
        BottomNavigationBar(navController = rememberNavController())
    }
}
