package com.example.micasaestucasa.data.models

data class Chat(
    val id: String = "",
    val bookingId: String = "",
    val propertyId: String = "",
    val propertyTitle: String = "",
    val ownerId: String = "",
    val tenantId: String = "",
    val lastMessage: String = "",
    val lastMessageTime: Long = System.currentTimeMillis(),
    val unreadCountOwner: Int = 0,
    val unreadCountTenant: Int = 0
)