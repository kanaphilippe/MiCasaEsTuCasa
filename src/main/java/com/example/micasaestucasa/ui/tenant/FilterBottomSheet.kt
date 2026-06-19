package com.example.micasaestucasa.ui.tenant

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.micasaestucasa.data.viewmodel.PropertyViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterBottomSheet(
    filters: PropertyViewModel.FilterOptions,
    onApply: (PropertyViewModel.FilterOptions) -> Unit,
    onDismiss: () -> Unit
) {
    var minPrice by remember { mutableStateOf(filters.minPrice?.toString() ?: "") }
    var maxPrice by remember { mutableStateOf(filters.maxPrice?.toString() ?: "") }
    var minGuests by remember { mutableStateOf(filters.minGuests?.toString() ?: "") }
    var selectedKeywords by remember { mutableStateOf(filters.selectedKeywords.toMutableList()) }
    var startDate by remember { mutableStateOf(filters.startDate) }
    var endDate by remember { mutableStateOf(filters.endDate) }

    val availableKeywords = listOf(
        "Wifi", "Piscina", "Cucina attrezzata", "Parcheggio", "Aria condizionata",
        "Riscaldamento", "Lavatrice", "TV", "Balcone", "Vicino metrò", "Bagno privato"
    )
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Filters", style = MaterialTheme.typography.headlineSmall)

            OutlinedTextField(
                value = minPrice,
                onValueChange = { minPrice = it },
                label = { Text("Min price (€)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            )
            OutlinedTextField(
                value = maxPrice,
                onValueChange = { maxPrice = it },
                label = { Text("Max price (€)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            )
            OutlinedTextField(
                value = minGuests,
                onValueChange = { minGuests = it },
                label = { Text("Min guests") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
            )

            Text("Dates (optional)", style = MaterialTheme.typography.titleSmall)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = { /* show date picker for start */ },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(startDate?.let { dateFormat.format(Date(it)) } ?: "Start")
                }
                Button(
                    onClick = { /* show date picker for end */ },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(endDate?.let { dateFormat.format(Date(it)) } ?: "End")
                }
            }

            Text("Amenities", style = MaterialTheme.typography.titleSmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableKeywords) { keyword ->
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = {
                        val newFilters = PropertyViewModel.FilterOptions(
                            minPrice = minPrice.toDoubleOrNull(),
                            maxPrice = maxPrice.toDoubleOrNull(),
                            minGuests = minGuests.toIntOrNull(),
                            selectedKeywords = selectedKeywords,
                            startDate = startDate,
                            endDate = endDate
                        )
                        onApply(newFilters)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Apply")
                }
                OutlinedButton(
                    onClick = {
                        minPrice = ""
                        maxPrice = ""
                        minGuests = ""
                        selectedKeywords.clear()
                        startDate = null
                        endDate = null
                        val emptyFilters = PropertyViewModel.FilterOptions()
                        onApply(emptyFilters)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear")
                }
            }
        }
    }
}