package com.example.micasaestucasa.ui.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.micasaestucasa.data.models.Chat
import com.example.micasaestucasa.data.viewmodel.ChatViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    onChatClick: (Chat) -> Unit,
    chatViewModel: ChatViewModel = viewModel()
) {
    val chats by chatViewModel.chats.collectAsState()
    val isLoading by chatViewModel.isLoading.collectAsState()
    val errorMessage by chatViewModel.errorMessage.collectAsState()

    LaunchedEffect(Unit) {
        chatViewModel.loadChats()
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Conversations") })
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                errorMessage != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { chatViewModel.clearError(); chatViewModel.loadChats() }) {
                            Text("Retry")
                        }
                    }
                }
                chats.isEmpty() -> {
                    Text("No conversations yet.", modifier = Modifier.align(Alignment.Center))
                }
                else -> {
                    LazyColumn {
                        items(chats) { chat ->
                            ChatListItem(
                                chat = chat,
                                currentUserId = chatViewModel.getCurrentUserId(),
                                onClick = { onChatClick(chat) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatListItem(chat: Chat, currentUserId: String, onClick: () -> Unit) {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(chat.propertyTitle, style = MaterialTheme.typography.titleMedium)
                Text(chat.lastMessage, style = MaterialTheme.typography.bodySmall)
                Text(dateFormat.format(Date(chat.lastMessageTime)), style = MaterialTheme.typography.bodySmall)
            }
            // Unread badge
            val unread = if (chat.ownerId == currentUserId) chat.unreadCountOwner else chat.unreadCountTenant
            if (unread > 0) {
                Badge(
                    modifier = Modifier.padding(4.dp),
                    containerColor = MaterialTheme.colorScheme.primary
                ) {
                    Text("$unread")
                }
            }
        }
    }
}
