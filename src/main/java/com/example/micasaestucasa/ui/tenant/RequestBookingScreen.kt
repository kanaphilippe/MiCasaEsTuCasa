package com.example.micasaestucasa.ui.tenant

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.micasaestucasa.data.models.Property
import com.example.micasaestucasa.data.viewmodel.BookingViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestBookingScreen(
    property: Property,
    onBack: () -> Unit,
    onBookingComplete: () -> Unit,
    bookingViewModel: BookingViewModel = viewModel()
) {
    var startDate by remember { mutableLongStateOf(property.availableFrom) }
    var endDate by remember { mutableLongStateOf(property.availableTo) }
    var guests by remember { mutableIntStateOf(1) }
    var message by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("Owner") }

    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    val startPickerState = rememberDatePickerState(initialSelectedDateMillis = startDate)
    val endPickerState = rememberDatePickerState(initialSelectedDateMillis = endDate)

    val isLoading by bookingViewModel.isLoading.collectAsState()
    val errorMessage by bookingViewModel.errorMessage.collectAsState()
    val bookingSuccess by bookingViewModel.bookingSuccess.collectAsState()

    // Fetch owner name
    val profileViewModel: com.example.micasaestucasa.data.viewmodel.ProfileViewModel = viewModel()
    LaunchedEffect(property.ownerId) {
        val owner = profileViewModel.getUserById(property.ownerId)
        owner?.let { ownerName = it.name }
    }

    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    
    // Improved calculation logic
    val diffInMs = endDate - startDate
    val nights = if (diffInMs > 0) (diffInMs / (1000 * 60 * 60 * 24)).toInt() else 0
    val totalPrice = nights * property.pricePerDay

    if (showStartPicker) {
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startPickerState.selectedDateMillis?.let {
                        if (it < endDate) {
                            startDate = it
                        }
                    }
                    showStartPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = startPickerState)
        }
    }

    if (showEndPicker) {
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endPickerState.selectedDateMillis?.let {
                        if (it > startDate) {
                            endDate = it
                        }
                    }
                    showEndPicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndPicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = endPickerState)
        }
    }

    LaunchedEffect(bookingSuccess) {
        if (bookingSuccess) {
            onBookingComplete()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Request Booking") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(property.title, style = MaterialTheme.typography.headlineSmall)

            Text("Availability: ${dateFormat.format(Date(property.availableFrom))} to ${dateFormat.format(Date(property.availableTo))}", style = MaterialTheme.typography.bodySmall)

            // Date selection
            Text("Select dates", style = MaterialTheme.typography.titleMedium)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(onClick = { showStartPicker = true }, modifier = Modifier.weight(1f)) {
                    Text("Start: ${dateFormat.format(Date(startDate))}")
                }
                Button(onClick = { showEndPicker = true }, modifier = Modifier.weight(1f)) {
                    Text("End: ${dateFormat.format(Date(endDate))}")
                }
            }

            // Guests selector
            Text("Number of guests", style = MaterialTheme.typography.titleMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (guests > 1) guests-- }) {
                    Text("-", style = MaterialTheme.typography.headlineMedium)
                }
                Text("$guests", modifier = Modifier.padding(horizontal = 16.dp))
                IconButton(onClick = { if (guests < property.maxGuests) guests++ }) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
                Text("/ ${property.maxGuests} max")
            }

            // Optional message
            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                label = { Text("Message to owner (optional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            // Price summary
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Price summary", style = MaterialTheme.typography.titleSmall)
                    if (nights > 0) {
                        Text("$nights night${if (nights > 1) "s" else ""} × €${property.pricePerDay} = €$totalPrice")
                    } else {
                        Text("Please select at least 1 night", color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Total: €$totalPrice", style = MaterialTheme.typography.titleMedium)
                }
            }

            // Validation message
            if (startDate < property.availableFrom || endDate > property.availableTo) {
                Text("Error: Selected dates are outside the owner's availability range.", color = MaterialTheme.colorScheme.error)
            }

            // Submit button
            Button(
                onClick = {
                    if (nights > 0) {
                        bookingViewModel.createBooking(
                            propertyId = property.id,
                            propertyTitle = property.title,
                            ownerId = property.ownerId,
                            ownerName = ownerName,
                            startDate = startDate,
                            endDate = endDate,
                            guests = guests,
                            totalPrice = totalPrice,
                            message = message,
                            onSuccess = { /* handled by LaunchedEffect */ }
                        )
                    }
                },
                enabled = !isLoading && nights > 0 && startDate >= property.availableFrom && endDate <= property.availableTo,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                else Text("Send Request")
            }

            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { bookingViewModel.clearError() }) { Text("Dismiss") }
            }
        }
    }
}
