package github.oftx.cameracontroller.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import github.oftx.cameracontroller.data.local.LoginState
import github.oftx.cameracontroller.data.local.SessionManager
import github.oftx.cameracontroller.ui.screens.auth.AuthScreen
import github.oftx.cameracontroller.ui.screens.log.LogScreen
import github.oftx.cameracontroller.ui.screens.main.MainScreen
import github.oftx.cameracontroller.ui.screens.photo_viewer.PhotoViewerScreen
import github.oftx.cameracontroller.ui.screens.settings.SettingsScreen
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object Routes {
    const val AUTH = "auth"
    const val MAIN = "main"
    const val SETTINGS = "settings"
    const val LOGS = "logs"
    const val PHOTO_VIEWER = "photo_viewer"
}

@Composable
fun AppNavigation(sessionManager: SessionManager) {
    val navController = rememberNavController()
    // 订阅登录状态
    val loginState by sessionManager.loginStateFlow.collectAsState()

    // 始终从登录页开始，以避免任何启动竞争条件
    val startDestination = Routes.AUTH

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.AUTH) {
            // AuthScreen 自身会在登录成功后触发 loginState 的变化
            AuthScreen(
                onLoginSuccess = { /* 登录成功后,下面的 LaunchedEffect 会自动处理导航 */ }
            )
        }
        composable(Routes.MAIN) {
            MainScreen(
                onNavigateToSettings = { navController.navigate(Routes.SETTINGS) },
                onPhotoClick = { photo ->
                    val encodedUrl = URLEncoder.encode(photo.url, StandardCharsets.UTF_8.toString())
                    navController.navigate("${Routes.PHOTO_VIEWER}/${encodedUrl}/${photo.timestamp.epochSecond}")
                }
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onLogout = { /* 退出登录后,下面的 LaunchedEffect 会自动处理导航 */ },
                onNavigateToLogs = { navController.navigate(Routes.LOGS) },
                onBack = { navController.popBackStack() }
            )
        }
        composable(Routes.LOGS) {
            LogScreen(onBack = { navController.popBackStack() })
        }
        composable(
            route = "${Routes.PHOTO_VIEWER}/{photoUrl}/{timestamp}",
            arguments = listOf(
                navArgument("photoUrl") { type = NavType.StringType },
                navArgument("timestamp") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val photoUrl = backStackEntry.arguments?.getString("photoUrl")?.let {
                URLDecoder.decode(it, StandardCharsets.UTF_8.toString())
            } ?: ""
            val timestamp = backStackEntry.arguments?.getLong("timestamp") ?: 0L
            PhotoViewerScreen(
                photoUrl = photoUrl,
                timestamp = timestamp,
                onBack = { navController.popBackStack() }
            )
        }
    }

    // 这个 LaunchedEffect 是修复问题的核心
    // 它会响应 loginState 的任何变化
    LaunchedEffect(loginState) {
        when (loginState) {
            LoginState.LOGGED_IN -> {
                // 如果当前不在主界面，则导航到主界面
                if (navController.currentBackStackEntry?.destination?.route != Routes.MAIN) {
                    navController.navigate(Routes.MAIN) {
                        // 清除从启动页到当前页的所有页面，确保主界面成为新的根页面
                        popUpTo(navController.graph.startDestinationId) {
                            inclusive = true
                        }
                    }
                }
            }
            LoginState.LOGGED_OUT -> {
                // 如果当前不在登录页，则导航到登录页
                if (navController.currentBackStackEntry?.destination?.route != Routes.AUTH) {
                    navController.navigate(Routes.AUTH) {
                        // 清除所有页面，确保登录页成为新的根页面
                        popUpTo(navController.graph.startDestinationId) {
                            inclusive = true
                        }
                    }
                }
            }
        }
    }
}