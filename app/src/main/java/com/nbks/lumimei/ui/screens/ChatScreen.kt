package com.nbks.lumimei.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.nbks.lumimei.LumiMeiApp
import com.nbks.lumimei.api.MessageContext
import com.nbks.lumimei.api.MessageOptions
import com.nbks.lumimei.api.MessageResponse
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

data class ChatMessage(
    val id: String,
    val content: String,
    val isFromUser: Boolean,
    val timestamp: Long,
    val emotion: String? = null,
    val actions: List<String> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var inputText by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isConnected by remember { mutableStateOf(false) }
    var currentUserId by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val app = context.applicationContext as LumiMeiApp
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    // Socket.IO接続状態監視
    LaunchedEffect(Unit) {
        scope.launch {
            currentUserId = app.tokenManager.getUserId().first()
            if (currentUserId != null) {
                val connected = app.socketIOManager.connect(currentUserId!!)
                isConnected = connected
            }
        }

        // Socket.IO応答監視
        scope.launch {
            app.socketIOManager.aiResponses.collect { response ->
                if (response.success && response.response != null) {
                    val aiMessage = ChatMessage(
                        id = response.messageId ?: UUID.randomUUID().toString(),
                        content = response.response.content,
                        isFromUser = false,
                        timestamp = System.currentTimeMillis(),
                        emotion = response.response.emotion?.dominant,
                        actions = response.response.actions.map { it.type }
                    )
                    messages = messages + aiMessage
                }
            }
        }

        // 接続状態監視
        scope.launch {
            app.socketIOManager.connectionStatus.collect { connected ->
                isConnected = connected
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // トップアプリバー
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = "LumiMei",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isConnected) "オンライン" else "オフライン",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            },
            actions = {
                IconButton(onClick = onNavigateToSettings) {
                    Icon(Icons.Default.Settings, contentDescription = "設定")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )

        // チャットメッセージリスト
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "LumiMei OSへようこそ！",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "何でもお気軽にお話しください。\n音声入力や画像解析もサポートしています。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(messages) { message ->
                ChatBubble(
                    message = message,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // メッセージ入力エリア
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                // 音声入力ボタン
                IconButton(
                    onClick = {
                        // TODO: 音声入力実装
                    },
                    enabled = isConnected
                ) {
                    Icon(Icons.Default.Mic, contentDescription = "音声入力")
                }

                // テキスト入力フィールド
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("メッセージを入力...") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(
                        onSend = {
                            if (inputText.isNotBlank() && !isLoading && isConnected && currentUserId != null) {
                                sendMessage(
                                    app = app,
                                    userId = currentUserId!!,
                                    content = inputText,
                                    onMessageSent = { userMessage ->
                                        messages = messages + userMessage
                                        inputText = ""
                                    },
                                    onLoadingChange = { isLoading = it },
                                    scope = scope
                                )
                            }
                        }
                    ),
                    maxLines = 3
                )

                Spacer(modifier = Modifier.width(8.dp))

                // 画像入力ボタン
                IconButton(
                    onClick = {
                        // TODO: 画像入力実装
                    },
                    enabled = isConnected
                ) {
                    Icon(Icons.Default.PhotoCamera, contentDescription = "画像入力")
                }

                // 送信ボタン
                IconButton(
                    onClick = {
                        if (inputText.isNotBlank() && !isLoading && isConnected && currentUserId != null) {
                            sendMessage(
                                app = app,
                                userId = currentUserId!!,
                                content = inputText,
                                onMessageSent = { userMessage ->
                                    messages = messages + userMessage
                                    inputText = ""
                                },
                                onLoadingChange = { isLoading = it },
                                scope = scope
                            )
                        }
                    },
                    enabled = inputText.isNotBlank() && !isLoading && isConnected
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.Send, contentDescription = "送信")
                    }
                }
            }
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    Row(
        modifier = modifier,
        horizontalArrangement = if (message.isFromUser) Arrangement.End else Arrangement.Start
    ) {
        Card(
            modifier = Modifier.widthIn(max = 280.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (message.isFromUser)
                    MaterialTheme.colorScheme.primary
                else
                    MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (message.isFromUser)
                        MaterialTheme.colorScheme.onPrimary
                    else
                        MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (message.emotion != null && !message.isFromUser) {
                        Text(
                            text = "感情: ${message.emotion}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (message.isFromUser)
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }

                    Text(
                        text = dateFormat.format(Date(message.timestamp)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (message.isFromUser)
                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                        else
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

private fun sendMessage(
    app: LumiMeiApp,
    userId: String,
    content: String,
    onMessageSent: (ChatMessage) -> Unit,
    onLoadingChange: (Boolean) -> Unit,
    scope: kotlinx.coroutines.CoroutineScope
) {
    scope.launch {
        onLoadingChange(true)

        // ユーザーメッセージを追加
        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            content = content,
            isFromUser = true,
            timestamp = System.currentTimeMillis()
        )
        onMessageSent(userMessage)

        try {
            // Socket.IO経由でメッセージ送信
            if (app.socketIOManager.isConnected()) {
                app.socketIOManager.sendChatMessage(
                    userId = userId,
                    message = content,
                    context = MessageContext(),
                    options = MessageOptions()
                )
            } else {
                // HTTPフォールバック
                val result = app.apiService.sendMessage(
                    userId = userId,
                    content = content,
                    messageType = "text",
                    context = MessageContext(),
                    options = MessageOptions()
                )

                if (result.isSuccess) {
                    val response = result.getOrNull()
                    if (response?.success == true && response.response != null) {
                        val aiMessage = ChatMessage(
                            id = response.messageId ?: UUID.randomUUID().toString(),
                            content = response.response.content,
                            isFromUser = false,
                            timestamp = System.currentTimeMillis(),
                            emotion = response.response.emotion?.dominant,
                            actions = response.response.actions.map { it.type }
                        )
                        onMessageSent(aiMessage)
                    }
                }
            }
        } catch (e: Exception) {
            // エラーメッセージを追加
            val errorMessage = ChatMessage(
                id = UUID.randomUUID().toString(),
                content = "エラーが発生しました: ${e.message}",
                isFromUser = false,
                timestamp = System.currentTimeMillis()
            )
            onMessageSent(errorMessage)
        } finally {
            onLoadingChange(false)
        }
    }
}
