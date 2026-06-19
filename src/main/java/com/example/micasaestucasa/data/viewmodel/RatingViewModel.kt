package com.example.micasaestucasa.data.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.micasaestucasa.data.models.Rating
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class RatingViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _ratingSubmitted = MutableStateFlow(false)
    val ratingSubmitted: StateFlow<Boolean> = _ratingSubmitted

    // Check if user has already rated for a booking
    suspend fun hasUserRated(bookingId: String, reviewerId: String): Boolean {
        val snapshot = db.collection("ratings")
            .whereEqualTo("bookingId", bookingId)
            .whereEqualTo("reviewerId", reviewerId)
            .get()
            .await()
        return !snapshot.isEmpty
    }

    // Submit rating
    fun submitRating(bookingId: String, reviewedId: String, score: Int, comment: String, onSuccess: () -> Unit) {
        val reviewerId = auth.currentUser?.uid ?: return
        val reviewerName = auth.currentUser?.displayName ?: "User"

        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Check if already rated
                val alreadyRated = hasUserRated(bookingId, reviewerId)
                if (alreadyRated) {
                    _errorMessage.value = "You have already rated this user for this booking."
                    return@launch
                }

                val rating = Rating(
                    bookingId = bookingId,
                    reviewerId = reviewerId,
                    reviewerName = reviewerName,
                    reviewedId = reviewedId,
                    score = score,
                    comment = comment
                )
                val docRef = db.collection("ratings").document()
                docRef.set(rating.copy(id = docRef.id)).await()

                // Update user's average rating and total reviews
                updateUserAverageRating(reviewedId)
                _ratingSubmitted.value = true
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    private suspend fun updateUserAverageRating(userId: String) {
        val ratings = db.collection("ratings")
            .whereEqualTo("reviewedId", userId)
            .get()
            .await()
        if (ratings.isEmpty) return

        val totalScore = ratings.documents.sumOf { it.getLong("score") ?: 0 }
        val count = ratings.size()
        val average = totalScore.toFloat() / count

        db.collection("users").document(userId)
            .update("averageRating", average, "totalReviews", count)
            .await()
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSuccess() {
        _ratingSubmitted.value = false
    }
}