package com.example.micasaestucasa.ui.rating

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.micasaestucasa.data.viewmodel.RatingViewModel

@Composable
fun RateUserScreen(
    bookingId: String,
    reviewedId: String,
    reviewedName: String,
    onSubmitComplete: () -> Unit,
    onCancel: () -> Unit,
    ratingViewModel: RatingViewModel = viewModel()
) {
    var selectedRating by remember { mutableStateOf(0) }
    var comment by remember { mutableStateOf("") }
    val isLoading by ratingViewModel.isLoading.collectAsState()
    val errorMessage by ratingViewModel.errorMessage.collectAsState()
    val ratingSubmitted by ratingViewModel.ratingSubmitted.collectAsState()

    LaunchedEffect(ratingSubmitted) {
        if (ratingSubmitted) {
            onSubmitComplete()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Rate $reviewedName", style = MaterialTheme.typography.headlineSmall)

        // Star rating selector
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 1..5) {
                IconButton(onClick = { selectedRating = i }) {
                    Text(
                        text = if (i <= selectedRating) "★" else "☆",
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
            }
        }
        Text("Selected: $selectedRating stars")

        OutlinedTextField(
            value = comment,
            onValueChange = { comment = it },
            label = { Text("Comment (optional)") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3
        )

        Button(
            onClick = {
                if (selectedRating > 0) {
                    ratingViewModel.submitRating(bookingId, reviewedId, selectedRating, comment) {}
                }
            },
            enabled = !isLoading && selectedRating > 0,
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp))
            else Text("Submit Rating")
        }

        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
            Text("Cancel")
        }

        errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            TextButton(onClick = { ratingViewModel.clearError() }) { Text("Dismiss") }
        }
    }
}