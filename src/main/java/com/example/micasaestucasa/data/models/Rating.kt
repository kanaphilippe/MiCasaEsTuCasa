package com.example.micasaestucasa.data.models

data class Rating(
    val id: String = "",
    val bookingId: String = "",
    val reviewerId: String = "",
    val reviewerName: String = "",
    val reviewedId: String = "",
    val score: Int = 0, // 1-5
    val comment: String = "",
    val createdAt: Long = System.currentTimeMillis()
)