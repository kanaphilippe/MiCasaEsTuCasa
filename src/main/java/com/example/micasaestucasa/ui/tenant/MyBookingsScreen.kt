package com.example.micasaestucasa.ui.tenant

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
import com.example.micasaestucasa.data.models.Booking
import com.example.micasaestucasa.data.viewmodel.BookingViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MyBookingsScreen(
    onBookingClick: (Booking) -> Unit = {},
    onRateUser: (String, String, String) -> Unit = { _, _, _ -> },
    bookingViewModel: BookingViewModel = viewModel()
) {
    val bookings by bookingViewModel.myBookings.collectAsState()
    val isLoading by bookingViewModel.isLoading.collectAsState()
    val errorMessage by bookingViewModel.errorMessage.collectAsState()

    LaunchedEffect(Unit) {
        bookingViewModel.loadMyBookings()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when {
            isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            errorMessage != null -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                    Button(onClick = { bookingViewModel.clearError(); bookingViewModel.loadMyBookings() }) {
                        Text("Retry")
                    }
                }
            }
            bookings.isEmpty() -> {
                Text("No bookings found.", modifier = Modifier.align(Alignment.Center))
            }
            else -> {
                LazyColumn {
                    items(bookings) { booking ->
                        BookingCard(
                            booking = booking,
                            onClick = { onBookingClick(booking) },
                            onComplete = {
                                bookingViewModel.completeBooking(booking.id) {
                                    // refresh handled by VM
                                }
                            },
                            onRate = {
                                onRateUser(booking.id, booking.ownerId, booking.ownerName)
                            },
                            isPastEndDate = booking.endDate < System.currentTimeMillis()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BookingCard(
    booking: Booking,
    onClick: () -> Unit,
    onComplete: () -> Unit,
    onRate: () -> Unit,
    isPastEndDate: Boolean
) {
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable { onClick() }
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(booking.propertyTitle, style = MaterialTheme.typography.titleMedium)
            Text("Owner: ${booking.ownerName}")
            Text("From ${dateFormat.format(Date(booking.startDate))} to ${dateFormat.format(Date(booking.endDate))}")
            Text("Guests: ${booking.guests}")
            Text("Total: €${booking.totalPrice}")
            Text("Status: ${booking.status.replaceFirstChar { it.uppercase() }}", color = when (booking.status) {
                "pending" -> MaterialTheme.colorScheme.primary
                "accepted" -> MaterialTheme.colorScheme.secondary
                "rejected" -> MaterialTheme.colorScheme.error
                "completed" -> MaterialTheme.colorScheme.tertiary
                else -> MaterialTheme.colorScheme.onSurface
            })

            if (booking.status == "accepted" && isPastEndDate) {
                Button(onClick = onComplete, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Mark as Completed")
                }
            }
            
            if (booking.status == "completed") {
                Button(onClick = onRate, modifier = Modifier.padding(top = 8.dp)) {
                    Text("Rate Owner")
                }
            }
        }
    }
}
