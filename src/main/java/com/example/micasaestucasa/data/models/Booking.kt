package com.example.micasaestucasa.data.models

data class Booking(
    val id: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val tenantId: String = "",
    val tenantName: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val startDate: Long = 0L,
    val endDate: Long = 0L,
    val guests: Int = 1,
    val totalPrice: Double = 0.0,
    val status: String = "pending", // pending, accepted, rejected, completed
    val createdAt: Long = System.currentTimeMillis(),
    val message: String = "" // optional message from tenant
)
