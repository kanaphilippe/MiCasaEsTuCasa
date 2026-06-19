package com.example.micasaestucasa.data.models

data class Property(
    val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val description: String = "",
    val pricePerDay: Double = 0.0,
    val maxGuests: Int = 1,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val imageUrls: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val availableFrom: Long = 0L, // timestamp
    val availableTo: Long = 0L,   // timestamp
    val createdAt: Long = System.currentTimeMillis()
)
