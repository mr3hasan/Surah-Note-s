package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.AppDatabase
import com.example.data.local.ReaderPreferences
import com.example.data.pdf.PdfImportEngine
import com.example.data.repository.BookRepository
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.viewmodel.BookDetailViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.example.ui.viewmodel.ReaderViewModel

object Routes {
    const val LIBRARY = "library"
    const val BOOK_DETAIL = "book_detail/{bookId}"
    const val READER = "reader/{bookId}/{chapterId}/{startPage}"

    fun bookDetail(bookId: Long) = "book_detail/$bookId"
    fun reader(bookId: Long, chapterId: Long, startPage: Int) =
        "reader/$bookId/$chapterId/$startPage"
}

@Composable
fun AdhyayNavHost() {
    val context = LocalContext.current.applicationContext
    val navController = rememberNavController()

    val repository = remember {
        val db = AppDatabase.getInstance(context)
        val importEngine = PdfImportEngine(context)
        BookRepository(db.libraryDao(), importEngine)
    }
    val preferences = remember { ReaderPreferences(context) }

    NavHost(
        navController = navController,
        startDestination = Routes.LIBRARY,
    ) {
        composable(Routes.LIBRARY) {
            val vm: LibraryViewModel = viewModel(factory = LibraryViewModel.Factory(repository))
            LibraryScreen(
                viewModel = vm,
                onOpenBook = { bookId ->
                    navController.navigate(Routes.bookDetail(bookId))
                },
                onContinueReading = { bookId, chapterId, pageIndex ->
                    navController.navigate(Routes.reader(bookId, chapterId, pageIndex))
                },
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
