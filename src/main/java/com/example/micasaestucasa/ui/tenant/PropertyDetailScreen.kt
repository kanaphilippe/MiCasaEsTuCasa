package com.example.micasaestucasa.ui.tenant

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.example.micasaestucasa.data.models.Property
import com.example.micasaestucasa.data.viewmodel.PropertyViewModel
import com.example.micasaestucasa.data.viewmodel.AuthViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropertyDetailScreen(
    propertyId: String,
    onBack: () -> Unit,
    onRequestBooking: () -> Unit,
    userRoles: List<String> = emptyList(), // Pass from MainScreen
    propertyViewModel: PropertyViewModel = viewModel(),
    authViewModel: AuthViewModel = viewModel()
) {
    var property by remember { mutableStateOf<Property?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    
    // Collect auth state to get user ID and roles if not passed
    val authState by authViewModel.authState.collectAsState(AuthViewModel.AuthState.Unauthenticated)
    
    val currentUserId = (authState as? AuthViewModel.AuthState.Authenticated)?.user?.uid
    val effectiveRoles = if (userRoles.isNotEmpty()) userRoles 
                        else (authState as? AuthViewModel.AuthState.Authenticated)?.roles ?: emptyList()

    LaunchedEffect(propertyId) {
        isLoading = true
        // Try to get from ViewModel cache first, then fetch from Firestore
        property = propertyViewModel.getPropertyById(propertyId) 
            ?: propertyViewModel.fetchPropertyById(propertyId)
        isLoading = false
    }

    if (isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val currentProperty = property
    if (currentProperty == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Property not found")
        }
        return
    }

    val isOwner = currentProperty.ownerId == currentUserId
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(currentProperty.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            if (!isOwner && effectiveRoles.contains("tenant")) {
                Button(
                    onClick = onRequestBooking,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text("Request Booking")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Image carousel
            if (currentProperty.imageUrls.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(currentProperty.imageUrls) { url ->
                        Image(
                            painter = rememberAsyncImagePainter(url),
                            contentDescription = null,
                            modifier = Modifier
                                .height(200.dp)
                                .width(300.dp)
                        )
                    }
                }
            }

            Text("Description", style = MaterialTheme.typography.titleMedium)
            Text(currentProperty.description)

            Text("Price", style = MaterialTheme.typography.titleMedium)
            Text("€${currentProperty.pricePerDay} per night")

            Text("Max guests", style = MaterialTheme.typography.titleMedium)
            Text("${currentProperty.maxGuests} people")

            Text("Availability", style = MaterialTheme.typography.titleMedium)
            Text("From ${dateFormat.format(Date(currentProperty.availableFrom))} to ${dateFormat.format(Date(currentProperty.availableTo))}")

            Text("Amenities", style = MaterialTheme.typography.titleMedium)
            Text(currentProperty.keywords.joinToString(", "))

            Text("Location", style = MaterialTheme.typography.titleMedium)
            Text("Lat: ${currentProperty.latitude}, Lon: ${currentProperty.longitude}")
            // You can embed a static map image here using Google Static Maps API
        }
    }
}
