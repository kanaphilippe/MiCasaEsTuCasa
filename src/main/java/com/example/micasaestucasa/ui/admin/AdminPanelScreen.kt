package com.example.micasaestucasa.ui.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.micasaestucasa.data.models.Keyword
import com.example.micasaestucasa.data.models.User
import com.example.micasaestucasa.data.viewmodel.AdminViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    onLogout: () -> Unit,
    adminViewModel: AdminViewModel = viewModel()
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val keywords by adminViewModel.keywords.collectAsState()
    val users by adminViewModel.allUsers.collectAsState()
    val isLoading by adminViewModel.isLoading.collectAsState()
    val errorMessage by adminViewModel.errorMessage.collectAsState()
    val successMessage by adminViewModel.successMessage.collectAsState()

    // For keyword management
    var showKeywordDialog by remember { mutableStateOf(false) }
    var editingKeyword by remember { mutableStateOf<Keyword?>(null) }
    var keywordInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        adminViewModel.loadKeywords()
        adminViewModel.loadAllUsers()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin Panel") },
                actions = {
                    IconButton(onClick = onLogout) {
                        Icon(Icons.Default.Logout, contentDescription = "Logout")
                    }
                }
            )
        },
        bottomBar = {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }) { Text("Keywords") }
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }) { Text("Users") }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(16.dp)
        ) {
            when (selectedTab) {
                0 -> KeywordsManagement(
                    keywords = keywords,
                    isLoading = isLoading,
                    onAddClick = {
                        keywordInput = ""
                        editingKeyword = null
                        showKeywordDialog = true
                    },
                    onEditClick = { keyword ->
                        keywordInput = keyword.name
                        editingKeyword = keyword
                        showKeywordDialog = true
                    },
                    onDeleteClick = { keyword ->
                        adminViewModel.deleteKeyword(keyword.id) {}
                    }
                )
                1 -> UsersManagement(
                    users = users,
                    isLoading = isLoading,
                    onBanToggle = { user, isBanned ->
                        adminViewModel.banUser(user.id, isBanned) {}
                    },
                    onSuspendToggle = { user, isSuspended ->
                        adminViewModel.suspendUser(user.id, isSuspended) {}
                    }
                )
            }

            if (errorMessage != null) {
                Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { adminViewModel.clearMessages() }) { Text("Dismiss") }
            }
            if (successMessage != null) {
                Text(successMessage!!, color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = { adminViewModel.clearMessages() }) { Text("Dismiss") }
            }
        }
    }

    if (showKeywordDialog) {
        KeywordDialog(
            initialName = keywordInput,
            isEditing = editingKeyword != null,
            onConfirm = { newName ->
                if (editingKeyword != null) {
                    adminViewModel.updateKeyword(editingKeyword!!.id, newName) {
                        showKeywordDialog = false
                    }
                } else {
                    adminViewModel.addKeyword(newName) {
                        showKeywordDialog = false
                    }
                }
            },
            onDismiss = { showKeywordDialog = false }
        )
    }
}

@Composable
fun KeywordsManagement(
    keywords: List<Keyword>,
    isLoading: Boolean,
    onAddClick: () -> Unit,
    onEditClick: (Keyword) -> Unit,
    onDeleteClick: (Keyword) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Predefined Keywords", style = MaterialTheme.typography.titleMedium)
            Button(onClick = onAddClick) { Text("Add Keyword") }
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (isLoading) {
            CircularProgressIndicator()
        } else if (keywords.isEmpty()) {
            Text("No keywords defined.")
        } else {
            LazyColumn {
                items(keywords) { keyword ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onEditClick(keyword) }
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(keyword.name)
                        IconButton(onClick = { onDeleteClick(keyword) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
fun UsersManagement(
    users: List<User>,
    isLoading: Boolean,
    onBanToggle: (User, Boolean) -> Unit,
    onSuspendToggle: (User, Boolean) -> Unit
) {
    if (isLoading) {
        CircularProgressIndicator()
    } else if (users.isEmpty()) {
        Text("No users found.")
    } else {
        LazyColumn {
            items(users) { user ->
                Card(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(user.name, style = MaterialTheme.typography.titleMedium)
                        Text(user.email, style = MaterialTheme.typography.bodySmall)
                        Text("Roles: ${user.roles.joinToString()}")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onBanToggle(user, !user.isBanned) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (user.isBanned) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                            ) {
                                Text(if (user.isBanned) "Unban" else "Ban")
                            }
                            Button(
                                onClick = { onSuspendToggle(user, !user.isSuspended) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (user.isSuspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                            ) {
                                Text(if (user.isSuspended) "Unsuspend" else "Suspend")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KeywordDialog(
    initialName: String,
    isEditing: Boolean,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEditing) "Edit Keyword" else "Add Keyword") },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Keyword name") }
            )
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
