package com.example.micasaestucasa.ui.profile

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.micasaestucasa.data.viewmodel.ProfileViewModel

@Composable
fun ProfileScreen(
    onLogout: () -> Unit,
    profileViewModel: ProfileViewModel = viewModel()
) {
    val userState by profileViewModel.user.collectAsState()
    val isLoading by profileViewModel.isLoading.collectAsState()
    val errorMessage by profileViewModel.errorMessage.collectAsState()
    val updateSuccess by profileViewModel.updateSuccess.collectAsState()

    var isEditingName by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }

    LaunchedEffect(updateSuccess) {
        if (updateSuccess) {
            isEditingName = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Profile", style = MaterialTheme.typography.headlineMedium)

        if (isLoading) {
            CircularProgressIndicator()
        } else {
            val user = userState
            if (user != null) {
                // ... content ...
                if (isEditingName) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row {
                        Button(onClick = {
                            if (newName.isNotBlank()) {
                                profileViewModel.updateUserName(newName)
                            }
                        }) {
                            Text("Save")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = { isEditingName = false }) {
                            Text("Cancel")
                        }
                    }
                } else {
                    Text("Name: ${user.name}", style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = {
                        newName = user.name
                        isEditingName = true
                    }) {
                        Text("Edit Name")
                    }
                }

                Text("Email: ${user.email}", style = MaterialTheme.typography.bodyLarge)
                Text("Current roles: ${user.roles.joinToString(", ")}", style = MaterialTheme.typography.bodyLarge)

                // Role switching options
                Text("Switch roles:", style = MaterialTheme.typography.titleMedium)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { profileViewModel.setSingleRole("tenant") },
                        enabled = !user.hasRole("tenant") || user.roles.size > 1
                    ) {
                        Text("Be Tenant")
                    }
                    Button(
                        onClick = { profileViewModel.setSingleRole("owner") },
                        enabled = !user.hasRole("owner") || user.roles.size > 1
                    ) {
                        Text("Be Owner")
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Rating and badge placeholder
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Ratings & Badges", style = MaterialTheme.typography.titleMedium)
                        Text("Average Rating: ${String.format("%.1f", user.averageRating)} ★ (${user.totalReviews} reviews)")
                        val badge = when {
                            user.averageRating >= 4.5 && user.totalReviews >= 5 -> "🏆 Superhost"
                            user.averageRating >= 4.0 -> "⭐ Gold Host"
                            user.averageRating >= 3.0 -> "🥈 Silver Host"
                            user.totalReviews > 0 -> "🥉 Bronze Host"
                            else -> "🌱 Newcomer"
                        }
                        Text("Badge: $badge", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            } else {
                // Profile not found
                Text("Profile data not found in database.", color = MaterialTheme.colorScheme.error)
                Text("This can happen if you registered before database was ready.")
                Button(onClick = { profileViewModel.fetchUserProfile() }) {
                    Text("Try again")
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onLogout, 
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer)
        ) {
            Text("Logout")
        }

        errorMessage?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { profileViewModel.clearMessages() }) {
                Text("Dismiss")
            }
        }
    }
}
