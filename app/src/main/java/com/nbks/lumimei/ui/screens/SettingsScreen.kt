package com.nbks.lumimei.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nbks.lumimei.LumiMeiApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val app = context.applicationContext as LumiMeiApp
    val scope = rememberCoroutineScope()

    var userInfo by remember { mutableStateOf<com.nbks.lumimei.api.User?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    // ユーザー情報取得
    LaunchedEffect(Unit) {
        scope.launch {
            isLoading = true
            try {
                val result = app.apiService.getProfile()
                if (result.isSuccess) {
                    userInfo = result.getOrNull()
                }
            } catch (e: Exception) {
                // エラーハンドリング
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // トップアプリバー
        TopAppBar(
            title = { Text("設定") },
            navigationIcon = {
                IconButton(onClick = onNavigateBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "戻る")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ユーザー情報セクション
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = userInfo?.displayName ?: "読み込み中...",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = userInfo?.email ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // アカウント設定
            item {
                Text(
                    text = "アカウント",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                SettingsItem(
                    title = "プロフィール編集",
                    subtitle = "表示名や個人設定を変更",
                    icon = Icons.Default.Edit,
                    onClick = { /* TODO: プロフィール編集画面 */ }
                )
            }

            item {
                SettingsItem(
                    title = "パーソナリティ設定",
                    subtitle = "AI の性格や応答スタイルを調整",
                    icon = Icons.Default.Psychology,
                    onClick = { /* TODO: パーソナリティ設定画面 */ }
                )
            }

            // アプリ設定
            item {
                Text(
                    text = "アプリ設定",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                SettingsItem(
                    title = "通知設定",
                    subtitle = "プッシュ通知やアラートの設定",
                    icon = Icons.Default.Notifications,
                    onClick = { /* TODO: 通知設定画面 */ }
                )
            }

            item {
                SettingsItem(
                    title = "プライバシー設定",
                    subtitle = "データの保存と共有設定",
                    icon = Icons.Default.PrivacyTip,
                    onClick = { /* TODO: プライバシー設定画面 */ }
                )
            }

            item {
                SettingsItem(
                    title = "音声設定",
                    subtitle = "音声認識と音声合成の設定",
                    icon = Icons.Default.VoiceChat,
                    onClick = { /* TODO: 音声設定画面 */ }
                )
            }

            // デバイス設定
            item {
                Text(
                    text = "デバイス",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                SettingsItem(
                    title = "デバイス管理",
                    subtitle = "登録済みデバイスの管理",
                    icon = Icons.Default.Devices,
                    onClick = { /* TODO: デバイス管理画面 */ }
                )
            }

            item {
                SettingsItem(
                    title = "接続設定",
                    subtitle = "ネットワークとサーバー設定",
                    icon = Icons.Default.Wifi,
                    onClick = { /* TODO: 接続設定画面 */ }
                )
            }

            // その他
            item {
                Text(
                    text = "その他",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            item {
                SettingsItem(
                    title = "バージョン情報",
                    subtitle = "アプリバージョン 0.1.0",
                    icon = Icons.Default.Info,
                    onClick = { /* TODO: バージョン情報画面 */ }
                )
            }

            item {
                SettingsItem(
                    title = "ヘルプとサポート",
                    subtitle = "使い方やトラブルシューティング",
                    icon = Icons.Default.Help,
                    onClick = { /* TODO: ヘルプ画面 */ }
                )
            }

            // ログアウト
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(Icons.Default.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("ログアウト")
                }
            }
        }
    }

    // ログアウト確認ダイアログ
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("ログアウト") },
            text = { Text("本当にログアウトしますか？") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    }
                ) {
                    Text("ログアウト")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("キャンセル")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsItem(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
