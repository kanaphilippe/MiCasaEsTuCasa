package com.example.micasaestucasa.data.models

data class User(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val roles: List<String> = listOf("tenant"), // could be ["tenant"], ["owner"], or ["tenant","owner"]
    val averageRating: Float = 0f,
    val totalReviews: Int = 0,
    val isBanned: Boolean = false,
    val isSuspended: Boolean = false,
    val fcmToken: String = ""
) {
    // Convenience method to check if user has a specific role
    fun hasRole(role: String): Boolean = roles.contains(role)

    // Get primary role for display (first one)
    fun getPrimaryRole(): String = roles.firstOrNull() ?: "tenant"
}
