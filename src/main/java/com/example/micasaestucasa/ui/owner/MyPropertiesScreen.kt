package com.example.micasaestucasa.ui.owner

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.example.micasaestucasa.data.models.Property
import com.example.micasaestucasa.data.viewmodel.PropertyViewModel

@Composable
fun MyPropertiesScreen(
    onAddProperty: () -> Unit,
    onEditProperty: (Property) -> Unit,
    propertyViewModel: PropertyViewModel = viewModel()
) {
    val properties by propertyViewModel.properties.collectAsState()
    val isLoading by propertyViewModel.isLoading.collectAsState()
    val errorMessage by propertyViewModel.errorMessage.collectAsState()

    LaunchedEffect(Unit) {
        propertyViewModel.loadMyProperties()
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onAddProperty) {
                Text("+")
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when {
                isLoading -> CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                errorMessage != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(errorMessage!!, color = MaterialTheme.colorScheme.error)
                        Button(onClick = { propertyViewModel.clearError() }) {
                            Text("Retry")
                        }
                    }
                }
                properties.isEmpty() -> {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                        Text("No properties yet. Tap + to add one.")
                    }
                }
                else -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(properties) { property ->
                            PropertyCard(
                                property = property,
                                onEdit = { onEditProperty(property) },
                                onDelete = {
                                    propertyViewModel.deleteProperty(property.id) {
                                        // refresh automatically
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PropertyCard(property: Property, onEdit: () -> Unit, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(property.title, style = MaterialTheme.typography.titleMedium)
                Text("€${property.pricePerDay}/night")
                Text("${property.maxGuests} guests")
                Text(property.keywords.take(3).joinToString(", "))
            }
            if (property.imageUrls.isNotEmpty()) {
                Image(
                    painter = rememberAsyncImagePainter(property.imageUrls.first()),
                    contentDescription = null,
                    modifier = Modifier.size(80.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete")
            }
        }
    }
}
