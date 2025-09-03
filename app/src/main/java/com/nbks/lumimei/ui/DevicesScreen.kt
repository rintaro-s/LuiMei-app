package com.nbks.lumimei.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

data class Device(
    val id: String,
    val name: String,
    val type: String,
    val isOnline: Boolean,
    val capabilities: List<String> = emptyList(),
    val status: String = ""
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DevicesScreen(
    modifier: Modifier = Modifier
) {
    var devices by remember { mutableStateOf(listOf<Device>()) }
    var isLoading by remember { mutableStateOf(false) }
    var isScanning by remember { mutableStateOf(false) }

    // TODO: API からデバイス一覧を取得

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // タイトルバー
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "デバイス管理",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )

                    IconButton(
                        onClick = {
                            isScanning = true
                            // TODO: デバイススキャン実装
                        }
                    ) {
                        if (isScanning) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = "デバイス検索")
                        }
                    }
                }

                Text(
                    text = "接続可能なスマートデバイスを管理",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (devices.isEmpty() && !isLoading) {
            // 空の状態
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Default.Devices,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "デバイスが見つかりません",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "更新ボタンでデバイスを検索してください",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = {
                            isScanning = true
                            // TODO: デバイススキャン実装
                        }
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("デバイスを検索")
                    }
                }
            }
        } else {
            // デバイスリスト
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(devices) { device ->
                    DeviceCard(
                        device = device,
                        onControlClick = { deviceId, command ->
                            // TODO: デバイス制御実装
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceCard(
    device: Device,
    onControlClick: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        when (device.type) {
                            "light" -> Icons.Default.Lightbulb
                            "speaker" -> Icons.Default.Speaker
                            "camera" -> Icons.Default.Camera
                            "tv" -> Icons.Default.Tv
                            else -> Icons.Default.DeviceUnknown
                        },
                        contentDescription = null,
                        tint = if (device.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = device.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (device.isOnline) "オンライン" else "オフライン",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (device.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }

                // 状態インジケータ
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(
                            color = if (device.isOnline) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            shape = CircleShape
                        )
                )
            }

            if (device.status.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "状態: ${device.status}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (device.capabilities.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "機能: ${device.capabilities.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 制御ボタン
            if (device.isOnline) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (device.type) {
                        "light" -> {
                            OutlinedButton(
                                onClick = { onControlClick(device.id, "toggle") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("ON/OFF")
                            }
                            OutlinedButton(
                                onClick = { onControlClick(device.id, "dim") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("調光")
                            }
                        }
                        "speaker" -> {
                            OutlinedButton(
                                onClick = { onControlClick(device.id, "play") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("再生")
                            }
                            OutlinedButton(
                                onClick = { onControlClick(device.id, "stop") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("停止")
                            }
                        }
                        else -> {
                            OutlinedButton(
                                onClick = { onControlClick(device.id, "control") },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("制御")
                            }
                        }
                    }
                }
            }
        }
    }
}
