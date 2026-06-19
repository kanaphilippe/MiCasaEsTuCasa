package com.example.micasaestucasa.ui.tenant

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.micasaestucasa.data.models.Property
import com.example.micasaestucasa.data.viewmodel.PropertyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PropertyListScreen(
    onPropertyClick: (Property) -> Unit,
    onOpenFilters: () -> Unit,
    propertyViewModel: PropertyViewModel = viewModel()
) {
    val allProperties by propertyViewModel.allProperties.collectAsState()
    val filteredProperties by propertyViewModel.filteredProperties.collectAsState()
    val isLoading by propertyViewModel.isLoading.collectAsState()
    val errorMessage by propertyViewModel.errorMessage.collectAsState()

    LaunchedEffect(Unit) {
        propertyViewModel.loadAllProperties()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Find a place") },
                actions = {
                    IconButton(onClick = onOpenFilters) {
                        Icon(Icons.Default.Search, contentDescription = "Filters")
                    }
                }
            )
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
                        Button(onClick = { propertyViewModel.clearError(); propertyViewModel.loadAllProperties() }) {
                            Text("Retry")
                        }
                    }
                }
                allProperties.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("No properties found in the system.")
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { propertyViewModel.loadAllProperties() }) {
                            Text("Refresh")
                        }
                    }
                }
                filteredProperties.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text("No properties match your filters.")
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = onOpenFilters) {
                            Text("Adjust filters")
                        }
                        TextButton(onClick = { propertyViewModel.clearFilters() }) {
                            Text("Clear all filters")
                        }
                    }
                }
                else -> {
                    LazyColumn {
                        items(filteredProperties) { property ->
                            PropertyListItem(
                                property = property,
                                onClick = { onPropertyClick(property) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PropertyListItem(property: Property, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (property.imageUrls.isNotEmpty()) {
                AsyncImage(
                    model = property.imageUrls.first(),
                    contentDescription = null,
                    modifier = Modifier.size(80.dp)
                )
            }
            Column {
                Text(property.title, style = MaterialTheme.typography.titleMedium)
                Text("€${property.pricePerDay} / night")
                Text("${property.maxGuests} guests")
                Text(property.keywords.take(3).joinToString(", "), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}