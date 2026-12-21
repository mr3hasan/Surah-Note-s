package com.example.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.backup.BackupManager
import com.example.data.local.AppDatabase
import com.example.data.local.ReaderPreferences
import com.example.data.pdf.PdfImportEngine
import com.example.data.repository.BookRepository
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemeFontScreen
import com.example.ui.viewmodel.BookDetailViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.ReaderViewModel

object Routes {
    const val LIBRARY = "library"
    const val PROGRESS = "progress"
    const val SETTINGS = "settings"
    const val THEME_FONT = "theme_font"
    const val BOOK_DETAIL = "book_detail/{bookId}"
    const val READER = "reader/{bookId}/{chapterId}/{startPage}"

    fun bookDetail(bookId: Long) = "book_detail/$bookId"
    fun reader(bookId: Long, chapterId: Long, startPage: Int) =
        "reader/$bookId/$chapterId/$startPage"
}

private data class BottomTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String,
)

private val TOP_TABS = listOf(
    BottomTabItem(
        route = Routes.LIBRARY,
        label = "হোম",
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Rounded.Home,
        testTag = "nav_tab_home",
    ),
    BottomTabItem(
        route = Routes.PROGRESS,
        label = "প্রোগ্রেস",
        icon = Icons.Outlined.BarChart,
        selectedIcon = Icons.Rounded.BarChart,
        testTag = "nav_tab_progress",
    ),
    BottomTabItem(
        route = Routes.SETTINGS,
        label = "সেটিংস",
        icon = Icons.Outlined.Settings,
        selectedIcon = Icons.Rounded.Settings,
        testTag = "nav_tab_settings",
    ),
)

@Composable
fun AdhyayNavHost(preferences: ReaderPreferences) {
    val context = LocalContext.current.applicationContext
    val navController = rememberNavController()

    val repository = remember {
        val db = AppDatabase.getInstance(context)
        val dao = db.libraryDao()
        val importEngine = PdfImportEngine(context)
        val backupManager = BackupManager(context, dao)
        BookRepository(dao, importEngine, backupManager)
    }

    val sharedLibraryViewModel: LibraryViewModel = viewModel(
        factory = LibraryViewModel.Factory(repository, preferences)
    )

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showBottomBar = currentRoute in setOf(Routes.LIBRARY, Routes.PROGRESS, Routes.SETTINGS)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    windowInsets = WindowInsets.navigationBars,
                ) {
                    TOP_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.icon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.tertiaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            NavHost(
                navController = navController,
                startDestination = Routes.LIBRARY,
            ) {
                composable(Routes.LIBRARY) {
                    LibraryScreen(
                        viewModel = sharedLibraryViewModel,
                        onOpenBook = { bookId ->
                            navController.navigate(Routes.bookDetail(bookId))
                        },
                        onContinueReading = { bookId, chapterId, pageIndex ->
                            navController.navigate(Routes.reader(bookId, chapterId, pageIndex))
                        },
                    )
                }

                composable(Routes.PROGRESS) {
                    ProgressScreen(viewModel = sharedLibraryViewModel)
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        viewModel = sharedLibraryViewModel,
                        onOpenThemeFont = {
                            navController.navigate(Routes.THEME_FONT)
                        },
                        onOpenReader = { bookId, chapterId, pageIndex ->
                            navController.navigate(Routes.reader(bookId, chapterId, pageIndex))
                        },
                    )
                }

                composable(Routes.THEME_FONT) {
                    ThemeFontScreen(
                        viewModel = sharedLibraryViewModel,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(
                    route = Routes.BOOK_DETAIL,
                    arguments = listOf(navArgument("bookId") { type = NavType.LongType }),
                ) { backStackEntry ->
                    val bookId = backStackEntry.arguments?.getLong("bookId") ?: return@composable
                    val vm: BookDetailViewModel = viewModel(
                        factory = BookDetailViewModel.Factory(bookId, repository)
                    )
                    BookDetailScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onOpenChapter = { bId, chId, page ->
                            navController.navigate(Routes.reader(bId, chId, page))
                        },
                    )
                }

                composable(
                    route = Routes.READER,
                    arguments = listOf(
                        navArgument("bookId") { type = NavType.LongType },
                        navArgument("chapterId") { type = NavType.LongType },
                        navArgument("startPage") { type = NavType.IntType },
                    ),
                ) { backStackEntry ->
                    val bookId = backStackEntry.arguments?.getLong("bookId") ?: return@composable
                    val chapterId = backStackEntry.arguments?.getLong("chapterId") ?: return@composable
                    val startPage = backStackEntry.arguments?.getInt("startPage") ?: 0
                    val vm: ReaderViewModel = viewModel(
                        factory = ReaderViewModel.Factory(bookId, chapterId, startPage, repository, preferences)
                    )
                    ReaderScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }
    }
}
