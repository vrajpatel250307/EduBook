package com.vraj.edubook.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.google.firebase.auth.FirebaseAuth
import com.vraj.edubook.data.local.SessionManager
import com.vraj.edubook.ui.admin.AdminBookFormScreen
import com.vraj.edubook.ui.admin.AdminBookListScreen
import com.vraj.edubook.ui.auth.ForgotPasswordScreen
import com.vraj.edubook.ui.auth.LoginScreen
import com.vraj.edubook.ui.auth.RegisterScreen
import com.vraj.edubook.ui.book.BookDetailScreen
import com.vraj.edubook.ui.home.HomeScreen
import com.vraj.edubook.ui.library.OfflineLibraryScreen
import com.vraj.edubook.ui.profile.ProfileScreen
import com.vraj.edubook.ui.main.MainScaffold
import com.vraj.edubook.ui.reader.ReaderScreen
import com.vraj.edubook.ui.screens.*

sealed class Screen(val route: String) {
    object Splash          : Screen("splash")
    object Login           : Screen("login")
    object Register        : Screen("register")
    object ForgotPassword  : Screen("forgot_password")
    object Home            : Screen("home")
    object Search          : Screen("search")
    object OfflineLibrary  : Screen("offline_library")
    object Profile         : Screen("profile")

    // bookId is now a String (Firestore document ID — may be any alphanumeric string)
    object BookDetail : Screen("book_detail/{bookId}") {
        fun createRoute(bookId: String) = "book_detail/$bookId"
    }

    object Reader : Screen("reader/{bookId}?page={page}") {
        fun createRoute(bookId: String, page: Int = 1) = "reader/$bookId?page=$page"
    }

    object AdminBookList : Screen("admin_book_list")

    object AdminBookForm : Screen("admin_book_form?bookId={bookId}") {
        fun createRoute(bookId: String? = null) =
            if (bookId != null) "admin_book_form?bookId=$bookId" else "admin_book_form"
    }
}

@Composable
fun EduBookNavGraph(
    navController: NavHostController,
    sessionManager: SessionManager,
    onSplashReady: () -> Unit = {}
) {
    // FirebaseAuth.currentUser is restored from local storage synchronously on every cold start,
    // so it is always correct at first composition — no async wait needed.
    val isLoggedIn by sessionManager.isLoggedIn().collectAsState(
        initial = FirebaseAuth.getInstance().currentUser != null
    )

    // Signal that the app is ready to move past the logo splash screen
    // once we have our initial login state.
    SideEffect {
        onSplashReady()
    }

    if (isLoggedIn) {
        MainScaffold(navController = navController) { modifier ->
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                modifier = modifier,
                enterTransition = { fadeIn(animationSpec = tween(400)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(400)) },
                exitTransition = { fadeOut(animationSpec = tween(400)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(400)) },
                popEnterTransition = { fadeIn(animationSpec = tween(400)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(400)) },
                popExitTransition = { fadeOut(animationSpec = tween(400)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(400)) }
            ) {
                authenticatedGraph(navController, onSplashReady)
            }
        }
    } else {
        NavHost(navController = navController, startDestination = Screen.Splash.route) {
            unauthenticatedGraph(navController, onSplashReady)
        }
    }
}

private fun androidx.navigation.NavGraphBuilder.unauthenticatedGraph(
    navController: NavHostController,
    onSplashReady: () -> Unit
) {
    composable(Screen.Splash.route) {
        SplashScreen(
            isLoggedIn        = false,
            onNavigateToHome  = {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            },
            onNavigateToLogin = {
                navController.navigate(Screen.Login.route) {
                    popUpTo(Screen.Splash.route) { inclusive = true }
                }
            }
        )
    }

    composable(Screen.Login.route) {
        LoginScreen(
            onLoginSuccess = {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Login.route) { inclusive = true }
                }
            },
            onNavigateToRegister = { navController.navigate(Screen.Register.route) },
            onNavigateToForgotPassword = { navController.navigate(Screen.ForgotPassword.route) }
        )
    }

    composable(Screen.Register.route) {
        RegisterScreen(
            onRegisterSuccess = {
                navController.navigate(Screen.Home.route) {
                    popUpTo(Screen.Register.route) { inclusive = true }
                }
            },
            onNavigateToLogin = { navController.popBackStack() }
        )
    }

    composable(Screen.ForgotPassword.route) {
        ForgotPasswordScreen(
            onBack = { navController.popBackStack() },
            onResetSuccess = {
                navController.navigate(Screen.Login.route) {
                    popUpTo(Screen.ForgotPassword.route) { inclusive = true }
                }
            }
        )
    }
}

private fun androidx.navigation.NavGraphBuilder.authenticatedGraph(
    navController: NavHostController,
    onSplashReady: () -> Unit
) {
    composable(Screen.Home.route) {
        HomeScreen(
            onBookClick = { bookId ->
                navController.navigate(Screen.BookDetail.createRoute(bookId))
            },
            onNavigateToSearch = {
                navController.navigate(Screen.Search.route)
            }
        )
    }

    composable(Screen.Search.route) {
        com.vraj.edubook.ui.home.SearchScreen(
            onBookClick = { bookId ->
                navController.navigate(Screen.BookDetail.createRoute(bookId))
            }
        )
    }

    composable(
        route = Screen.BookDetail.route,
        arguments = listOf(navArgument("bookId") { type = NavType.StringType })
    ) { backStack ->
        val bookId = backStack.arguments?.getString("bookId") ?: return@composable
        BookDetailScreen(
            bookId      = bookId,
            onReadClick = { page ->
                navController.navigate(Screen.Reader.createRoute(bookId, page))
            },
            onBack = { navController.popBackStack() }
        )
    }

    composable(
        route = Screen.Reader.route,
        arguments = listOf(
            navArgument("bookId") { type = NavType.StringType },
            navArgument("page")   { type = NavType.IntType; defaultValue = 1 }
        )
    ) { backStack ->
        val bookId = backStack.arguments?.getString("bookId") ?: return@composable
        val page   = backStack.arguments?.getInt("page") ?: 1
        ReaderScreen(
            bookId    = bookId,
            startPage = page,
            onBack    = { navController.popBackStack() }
        )
    }

    composable(Screen.OfflineLibrary.route) {
        OfflineLibraryScreen(
            onBookClick = { bookId ->
                navController.navigate(Screen.Reader.createRoute(bookId))
            }
        )
    }

    composable(Screen.Profile.route) {
        ProfileScreen(
            onLogout = {
                navController.navigate(Screen.Login.route) {
                    popUpTo(0) { inclusive = true }
                }
            },
            onAdminPanel = { navController.navigate(Screen.AdminBookList.route) }
        )
    }

    composable(Screen.AdminBookList.route) {
        AdminBookListScreen(
            onBack     = { navController.popBackStack() },
            onAddBook  = { navController.navigate(Screen.AdminBookForm.createRoute()) },
            onEditBook = { bookId ->
                navController.navigate(Screen.AdminBookForm.createRoute(bookId))
            }
        )
    }

    composable(
        route = Screen.AdminBookForm.route,
        arguments = listOf(navArgument("bookId") { nullable = true; defaultValue = null })
    ) { backStack ->
        AdminBookFormScreen(
            bookId = backStack.arguments?.getString("bookId"),
            onBack = { navController.popBackStack() }
        )
    }
}
