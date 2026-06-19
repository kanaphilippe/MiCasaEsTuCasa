package com.example.micasaestucasa.ui.tenant

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import com.example.micasaestucasa.data.models.Property

@Composable
fun MapScreen(
    properties: List<Property>,
    isLoading: Boolean,
    onMarkerClick: (Property) -> Unit,
    onLoadRequest: () -> Unit
) {
    // Default location (e.g., Europe) if no properties
    val defaultLocation = LatLng(41.8719, 12.5674) 
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLocation, 5f)
    }

    LaunchedEffect(Unit) {
        onLoadRequest()
    }

    // Automatically move camera to fit markers when properties are loaded
    LaunchedEffect(properties) {
        if (properties.isNotEmpty()) {
            if (properties.size == 1) {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(properties[0].latitude, properties[0].longitude),
                        12f
                    )
                )
            } else {
                val builder = LatLngBounds.Builder()
                properties.forEach { 
                    builder.include(LatLng(it.latitude, it.longitude))
                }
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngBounds(builder.build(), 100)
                )
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState
        ) {
            properties.forEach { property ->
                val position = LatLng(property.latitude, property.longitude)
                Marker(
                    state = rememberMarkerState(position = position),
                    title = property.title,
                    snippet = "€${property.pricePerDay}/night",
                    onClick = {
                        onMarkerClick(property)
                        true
                    }
                )
            }
        }

        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}
