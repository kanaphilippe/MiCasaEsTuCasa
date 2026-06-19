package com.example.micasaestucasa.ui.owner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.micasaestucasa.data.models.Property
import com.example.micasaestucasa.data.viewmodel.PropertyViewModel
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditPropertyScreen(
    propertyId: String? = null,
    onSaveComplete: () -> Unit,
    onCancel: () -> Unit,
    propertyViewModel: PropertyViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isLoading by propertyViewModel.isLoading.collectAsState()
    val errorMessage by propertyViewModel.errorMessage.collectAsState()
    val uploadProgress by propertyViewModel.uploadProgress.collectAsState()

    var propertyToEdit by remember { mutableStateOf<Property?>(null) }

    // Form states
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var pricePerDay by remember { mutableStateOf("") }
    var maxGuests by remember { mutableStateOf("") }
    val selectedImages = remember { mutableStateListOf<Uri>() }
    var existingImageUrls by remember { mutableStateOf(listOf<String>()) }
    var location by remember { mutableStateOf(LatLng(41.9028, 12.4964)) }
    var availableFrom by remember { mutableStateOf(System.currentTimeMillis()) }
    var availableTo by remember { mutableStateOf(System.currentTimeMillis() + 7 * 24 * 60 * 60 * 1000L) }
    val selectedKeywords = remember { mutableStateListOf<String>() }
    var showDatePicker by remember { mutableStateOf(false) }

    // Load property if editing
    LaunchedEffect(propertyId) {
        if (propertyId != null) {
            val property = propertyViewModel.getPropertyById(propertyId)
            if (property != null) {
                propertyToEdit = property
                title = property.title
                description = property.description
                pricePerDay = property.pricePerDay.toString()
                maxGuests = property.maxGuests.toString()
                existingImageUrls = property.imageUrls
                location = LatLng(property.latitude, property.longitude)
                availableFrom = property.availableFrom
                availableTo = property.availableTo
                selectedKeywords.clear()
                selectedKeywords.addAll(property.keywords)
            }
        }
    }

    // Image picker launcher
    val imagePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        selectedImages.addAll(uris)
    }

    // Keyword list
    val availableKeywords = listOf(
        "Wifi", "Piscina", "Cucina attrezzata", "Parcheggio", "Aria condizionata",
        "Riscaldamento", "Lavatrice", "TV", "Balcone", "Vicino metrò", "Bagno privato"
    )

    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    if (showDatePicker) {
        DateRangeDialog(
            initialStart = availableFrom,
            initialEnd = availableTo,
            onConfirm = { start, end ->
                availableFrom = start
                availableTo = end
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (propertyId == null) "Add Property" else "Edit Property") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (title.isBlank() || description.isBlank() || pricePerDay.isBlank() || maxGuests.isBlank()) {
                                return@Button
                            }
                            val price = pricePerDay.toDoubleOrNull() ?: 0.0
                            val guests = maxGuests.toIntOrNull() ?: 1
                            val newProperty = Property(
                                id = propertyId ?: "",
                                ownerId = propertyViewModel.getCurrentUserId(),
                                title = title,
                                description = description,
                                pricePerDay = price,
                                maxGuests = guests,
                                latitude = location.latitude,
                                longitude = location.longitude,
                                keywords = selectedKeywords.toList(),
                                availableFrom = availableFrom,
                                availableTo = availableTo,
                                imageUrls = existingImageUrls // Keep existing if not uploading new or merge?
                            )
                            scope.launch {
                                propertyViewModel.saveProperty(newProperty, selectedImages) {
                                    onSaveComplete()
                                }
                            }
                        },
                        enabled = !isLoading
                    ) {
                        if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        else Text("Save")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedTextField(
                value = pricePerDay,
                onValueChange = { pricePerDay = it },
                label = { Text("Price per day (€)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            )
            OutlinedTextField(
                value = maxGuests,
                onValueChange = { maxGuests = it },
                label = { Text("Max guests") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showDatePicker = true }
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Available: ${dateFormat.format(Date(availableFrom))} - ${dateFormat.format(Date(availableTo))}")
                }
            }

            Text("Amenities / Keywords", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableKeywords.forEach { keyword ->
                    FilterChip(
                        selected = selectedKeywords.contains(keyword),
                        onClick = {
                            if (selectedKeywords.contains(keyword)) {
                                selectedKeywords.remove(keyword)
                            } else {
                                selectedKeywords.add(keyword)
                            }
                        },
                        label = { Text(keyword) }
                    )
                }
            }

            Text("Photos", style = MaterialTheme.typography.titleSmall)
            Button(onClick = { imagePickerLauncher.launch("image/*") }) {
                Text("Select Images")
            }
            if (uploadProgress != null) {
                LinearProgressIndicator(progress = uploadProgress!! / 100f, modifier = Modifier.fillMaxWidth())
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(existingImageUrls) { url ->
                    AsyncImage(model = url, contentDescription = null, modifier = Modifier.size(100.dp))
                }
                items(selectedImages) { uri ->
                    AsyncImage(model = uri, contentDescription = null, modifier = Modifier.size(100.dp))
                }
            }

            Text("Property Location", style = MaterialTheme.typography.titleSmall)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
            ) {
                MapLocationPicker(
                    initialLocation = location,
                    onLocationSelected = { newLocation -> location = newLocation }
                )
            }

            errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                TextButton(onClick = { propertyViewModel.clearError() }) { Text("Dismiss") }
            }
        }
    }
}

@Composable
fun MapLocationPicker(
    initialLocation: LatLng,
    onLocationSelected: (LatLng) -> Unit
) {
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialLocation, 15f)
    }
    val markerState = rememberMarkerState(position = initialLocation)

    // Update marker position if initialLocation changes (e.g. loaded from backend)
    LaunchedEffect(initialLocation) {
        markerState.position = initialLocation
        cameraPositionState.position = CameraPosition.fromLatLngZoom(initialLocation, 15f)
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        onMapClick = { latLng ->
            markerState.position = latLng
            onLocationSelected(latLng)
        }
    ) {
        Marker(
            state = markerState,
            title = "Property location",
            draggable = true
        )
    }
}

@Composable
fun DateRangeDialog(
    initialStart: Long,
    initialEnd: Long,
    onConfirm: (Long, Long) -> Unit,
    onDismiss: () -> Unit
) {
    var startDate by remember { mutableStateOf(initialStart) }
    var endDate by remember { mutableStateOf(initialEnd) }
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Availability Period") },
        text = {
            Column {
                Text("Start date: ${dateFormat.format(Date(startDate))}")
                Button(onClick = { startDate += 24 * 60 * 60 * 1000L }) {
                    Text("+1 Day Start")
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text("End date: ${dateFormat.format(Date(endDate))}")
                Button(onClick = { endDate += 24 * 60 * 60 * 1000L }) {
                    Text("+1 Day End")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(startDate, endDate) }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
