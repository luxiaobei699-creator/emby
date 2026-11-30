package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.PlayerPreferences
import com.example.ui.player.PlayerScreen
import com.example.ui.screens.DetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.ResourcesScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.senplayer.SenBottomBar

/** SenPlayer 复刻导航结构：首页 / 资源库 / 记录 / 设置 + 圆形搜索。 */
object EmbyRoutes {
    const val HOME = "home"
    const val RESOURCES = "resources"
    const val RECORDS = "records"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val LIBRARY_CONTENT = "libraryContent"
    const val DETAIL = "detail/{itemId}"
    const val PLAYER = "player/{itemId}/{sourceId}"

    fun detail(itemId: String): String = "detail/${Uri.encode(itemId)}"
    fun player(itemId: String, sourceId: String? = null): String {
        val safeSource = sourceId?.takeIf { it.isNotBlank() } ?: "default"
        return "player/${Uri.encode(itemId)}/${Uri.encode(safeSource)}"
    }
}

@Composable
fun EmbyFlowNavHost(
    preferences: PlayerPreferences
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val showChrome = currentRoute in setOf(
        EmbyRoutes.HOME,
        EmbyRoutes.RESOURCES,
        EmbyRoutes.RECORDS,
        EmbyRoutes.SETTINGS
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(androidx.compose.material3.MaterialTheme.colorScheme.background)
    ) {
        NavHost(
            navController = navController,
            startDestination = EmbyRoutes.HOME,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(EmbyRoutes.HOME) {
                HomeScreen(
                    onOpenDetail = { itemId -> navController.navigate(EmbyRoutes.detail(itemId)) },
                    onPlayItem = { itemId -> navController.navigate(EmbyRoutes.player(itemId)) },
                    onOpenLibrary = { _ -> navController.navigate(EmbyRoutes.LIBRARY_CONTENT) },
                    onOpenSearch = { navController.navigate(EmbyRoutes.SEARCH) },
                    onOpenSettings = { navController.navigateToTab(EmbyRoutes.SETTINGS) }
                )
            }

            composable(EmbyRoutes.RESOURCES) {
                ResourcesScreen(
                    onOpenServer = { navController.navigate(EmbyRoutes.LIBRARY_CONTENT) },
                    onOpenSettings = { navController.navigateToTab(EmbyRoutes.SETTINGS) }
                )
            }

            composable(EmbyRoutes.RECORDS) {
                RecordsScreen(
                    onOpenDetail = { itemId -> navController.navigate(EmbyRoutes.detail(itemId)) },
                    onPlayItem = { itemId -> navController.navigate(EmbyRoutes.player(itemId)) },
                    onOpenSettings = { navController.navigateToTab(EmbyRoutes.SETTINGS) }
                )
            }

            composable(EmbyRoutes.SETTINGS) {
                SettingsScreen()
            }

            composable(EmbyRoutes.SEARCH) {
                SearchScreen(
                    onOpenDetail = { itemId -> navController.navigate(EmbyRoutes.detail(itemId)) },
                    onOpenSettings = { navController.navigateToTab(EmbyRoutes.SETTINGS) }
                )
            }

            composable(EmbyRoutes.LIBRARY_CONTENT) {
                LibraryScreen(
                    initialLibraryId = null,
                    compactGrid = preferences.compactLibraryGrid,
                    onOpenDetail = { itemId -> navController.navigate(EmbyRoutes.detail(itemId)) },
                    onOpenSettings = { navController.navigateToTab(EmbyRoutes.SETTINGS) }
                )
            }

            composable(
                route = EmbyRoutes.DETAIL,
                arguments = listOf(navArgument("itemId") { type = NavType.StringType })
            ) {
                DetailScreen(
                    onBack = { navController.popBackStack() },
                    onPlayItem = { itemId, sourceId ->
                        navController.navigate(EmbyRoutes.player(itemId, sourceId))
                    }
                )
            }

            composable(
                route = EmbyRoutes.PLAYER,
                arguments = listOf(
                    navArgument("itemId") { type = NavType.StringType },
                    navArgument("sourceId") { type = NavType.StringType }
                )
            ) {
                PlayerScreen(
                    onBack = { navController.popBackStack() }
                )
            }
        }

        if (showChrome) {
            SenBottomBar(
                currentRoute = currentRoute,
                onSelectTab = { route -> navController.navigateToTab(route) },
                onOpenSearch = { navController.navigate(EmbyRoutes.SEARCH) },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

private fun androidx.navigation.NavHostController.navigateToTab(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
