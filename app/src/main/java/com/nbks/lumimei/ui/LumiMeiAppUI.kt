package com.nbks.lumimei.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nbks.lumimei.LumiMeiApp
import com.nbks.lumimei.ui.screens.*
import com.nbks.lumimei.ui.theme.LumiMeiTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed class Screen(val route: String, val title: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    object ServerConnection : Screen("server_connection", "サーバー接続", Icons.Default.Wifi)
    object Auth : Screen("auth", "認証", Icons.Default.Login)
    object Chat : Screen("chat", "チャット", Icons.Default.Chat)
    object History : Screen("history", "履歴", Icons.Default.History)
    object Devices : Screen("devices", "デバイス", Icons.Default.Devices)
    object Camera : Screen("camera", "カメラ", Icons.Default.PhotoCamera)
    object Settings : Screen("settings", "設定", Icons.Default.Settings)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LumiMeiApp() {
    LumiMeiTheme {
        val navController = rememberNavController()
        val context = LocalContext.current
        val app = context.applicationContext as com.nbks.lumimei.LumiMeiApp
        val scope = rememberCoroutineScope()

        var isServerConnected by remember { mutableStateOf(false) }
        var isAuthenticated by remember { mutableStateOf(false) }
        var isLoading by remember { mutableStateOf(true) }

        // 初期状態チェック
        LaunchedEffect(Unit) {
            scope.launch {
                try {
                    // トークンの有効性をチェック
                    val hasTokens = app.tokenManager.hasValidTokens()
                    if (hasTokens) {
                        // プロフィール取得でサーバー接続とトークン有効性を確認
                        val result = app.apiService.getProfile()
                        if (result.isSuccess) {
                            isServerConnected = true
                            isAuthenticated = true
                        } else {
                            // トークンが無効な場合はクリア
                            app.tokenManager.clearTokens()
                        }
                    }
                } catch (e: Exception) {
                    // エラーが発生した場合は認証からやり直し
                } finally {
                    isLoading = false
                }
            }
        }

        if (isLoading) {
            // 読み込み画面
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                Column(
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("LumiMei OS を起動中...")
                }
            }
        } else {
            // メインアプリケーション
            when {
                !isServerConnected -> {
                    // サーバー接続画面
                    ServerConnectionScreen(
                        onServerConnected = {
                            isServerConnected = true
                        }
                    )
                }
                !isAuthenticated -> {
                    // 認証画面
                    AuthScreen(
                        onLoginSuccess = {
                            isAuthenticated = true
                        }
                    )
                }
                else -> {
                    // メインアプリ画面
                    MainAppContent(
                        navController = navController,
                        onLogout = {
                            scope.launch {
                                app.apiService.logout()
                                app.socketIOManager.disconnect()
                                isAuthenticated = false
                                isServerConnected = false
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppContent(
    navController: androidx.navigation.NavHostController,
    onLogout: () -> Unit
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bottomNavItems = listOf(
        Screen.Chat,
        Screen.History,
        Screen.Devices,
        Screen.Camera
    )

    Scaffold(
        bottomBar = {
            if (currentDestination?.route in bottomNavItems.map { it.route }) {
                NavigationBar {
                    bottomNavItems.forEach { screen ->
                        NavigationBarItem(
                            icon = { Icon(screen.icon, contentDescription = screen.title) },
                            label = { Text(screen.title) },
                            selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true,
                            onClick = {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Chat.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Chat.route) {
                ChatScreen(
                    onNavigateToSettings = {
                        navController.navigate(Screen.Settings.route)
                    }
                )
            }

            composable(Screen.History.route) {
                HistoryScreen()
            }

            composable(Screen.Devices.route) {
                DevicesScreen()
            }

            composable(Screen.Camera.route) {
                CameraScreen()
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onLogout = onLogout
                )
            }
        }
    }
}
