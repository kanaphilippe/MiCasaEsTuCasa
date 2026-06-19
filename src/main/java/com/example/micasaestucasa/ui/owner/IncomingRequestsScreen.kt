package com.example.micasaestucasa.ui.owner

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.micasaestucasa.data.models.Booking
import com.example.micasaestucasa.data.viewmodel.BookingViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun IncomingRequestsScreen(
    onRequestHandled: () -> Unit = {},
    onRateUser: (String, String, String) -> Unit = { _, _, _ -> },
    bookingViewModel: BookingViewModel = viewModel()
) {
    val requests by bookingViewModel.incomingRequests.collectAsState()
    val isLoading by bookingViewModel.isLoading.collectAsState()
    val errorMessage by bookingViewModel.errorMessage.collectAsState()
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    LaunchedEffect(Unit) {
        bookingViewModel.loadIncomingRequests()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            errorMessage != null -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { bookingViewModel.clearError(); bookingViewModel.loadIncomingRequests() }) {
                        Text("Retry")
                    }
                }
            }
            requests.isEmpty() -> {
                Text("No incoming requests.", modifier = Modifier.align(Alignment.Center))
            }
            else -> {
                LazyColumn {
                    items(requests) { request ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(request.propertyTitle, style = MaterialTheme.typography.titleMedium)
                                Text("From: ${request.tenantName}")
                                Text("Dates: ${dateFormat.format(Date(request.startDate))} - ${dateFormat.format(Date(request.endDate))}")
                                Text("Guests: ${request.guests}")
                                Text("Total: €${request.totalPrice}")
                                if (request.message.isNotBlank()) {
                                    Text("Message: ${request.message}", style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Status: ${request.status.replaceFirstChar { it.uppercase() }}")
                                
                                if (request.status == "pending") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                                        Button(onClick = {
                                            bookingViewModel.updateBookingStatus(
                                                bookingId = request.id,
                                                newStatus = "accepted",
                                                propertyId = request.propertyId,
                                                propertyTitle = request.propertyTitle,
                                                ownerId = request.ownerId,
                                                tenantId = request.tenantId
                                            ) {
                                                onRequestHandled()
                                            }
                                        }) {
                                            Text("Accept")
                                        }
                                        OutlinedButton(onClick = {
                                            bookingViewModel.updateBookingStatus(
                                                bookingId = request.id,
                                                newStatus = "rejected",
                                                propertyId = request.propertyId,
                                                propertyTitle = request.propertyTitle,
                                                ownerId = request.ownerId,
                                                tenantId = request.tenantId
                                            ) {
                                                onRequestHandled()
                                            }
                                        }) {
                                            Text("Reject")
                                        }
                                    }
                                }

                                if (request.status == "accepted" && request.endDate < System.currentTimeMillis()) {
                                    Button(
                                        onClick = {
                                            bookingViewModel.completeBooking(request.id) {
                                                // refresh handled by VM
                                            }
                                        },
                                        modifier = Modifier.padding(top = 8.dp)
                                    ) {
                                        Text("Mark as Completed")
                                    }
                                }

                                if (request.status == "completed") {
                                    Button(
                                        onClick = {
                                            onRateUser(request.id, request.tenantId, request.tenantName)
                                        },
                                        modifier = Modifier.padding(top = 8.dp)
                                    ) {
                                        Text("Rate Tenant")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
