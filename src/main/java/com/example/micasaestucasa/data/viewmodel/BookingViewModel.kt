package com.example.micasaestucasa.data.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.micasaestucasa.data.models.Booking
import com.example.micasaestucasa.data.models.Chat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class BookingViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _myBookings = MutableStateFlow<List<Booking>>(emptyList())
    val myBookings: StateFlow<List<Booking>> = _myBookings

    private val _incomingRequests = MutableStateFlow<List<Booking>>(emptyList())
    val incomingRequests: StateFlow<List<Booking>> = _incomingRequests

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _bookingSuccess = MutableStateFlow(false)
    val bookingSuccess: StateFlow<Boolean> = _bookingSuccess

    suspend fun isCurrentUserSuspended(): Boolean {
        val userId = auth.currentUser?.uid ?: return false
        return try {
            val doc = db.collection("users").document(userId).get().await()
            if (doc.exists()) {
                doc.getBoolean("isSuspended") ?: false
            } else {
                false
            }
        } catch (e: Exception) {
            android.util.Log.e("BookingViewModel", "Error checking suspension", e)
            false
        }
    }

    fun createBooking(
        propertyId: String,
        propertyTitle: String,
        ownerId: String,
        ownerName: String,
        startDate: Long,
        endDate: Long,
        guests: Int,
        totalPrice: Double,
        message: String,
        onSuccess: () -> Unit
    ) {
        val tenantId = auth.currentUser?.uid ?: return
        val tenantName = auth.currentUser?.displayName ?: "User"

        val booking = Booking(
            propertyId = propertyId,
            propertyTitle = propertyTitle,
            tenantId = tenantId,
            tenantName = tenantName,
            ownerId = ownerId,
            ownerName = ownerName,
            startDate = startDate,
            endDate = endDate,
            guests = guests,
            totalPrice = totalPrice,
            message = message,
            status = "pending"
        )

        viewModelScope.launch {
            if (isCurrentUserSuspended()) {
                _errorMessage.value = "Your account is suspended. You cannot make bookings."
                return@launch
            }
            _isLoading.value = true
            try {
                val docRef = db.collection("bookings").document()
                val newBooking = booking.copy(id = docRef.id)
                docRef.set(newBooking).await()
                _bookingSuccess.value = true
                onSuccess()
                loadMyBookings()
                loadIncomingRequests()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadMyBookings() {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = db.collection("bookings")
                    .whereEqualTo("tenantId", userId)
                    .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .get()
                    .await()
                val bookings = snapshot.documents.mapNotNull { it.toObject(Booking::class.java)?.copy(id = it.id) }
                _myBookings.value = bookings
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadIncomingRequests() {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = db.collection("bookings")
                    .whereEqualTo("ownerId", userId)
                    .whereIn("status", listOf("pending", "accepted"))
                    .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .get()
                    .await()
                val bookings = snapshot.documents.mapNotNull { it.toObject(Booking::class.java)?.copy(id = it.id) }
                _incomingRequests.value = bookings
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateBookingStatus(
        bookingId: String,
        newStatus: String,
        propertyId: String,
        propertyTitle: String,
        ownerId: String,
        tenantId: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            if (isCurrentUserSuspended()) {
                _errorMessage.value = "Your account is suspended. Action denied."
                return@launch
            }
            _isLoading.value = true
            try {
                db.collection("bookings").document(bookingId)
                    .update("status", newStatus)
                    .await()
                
                if (newStatus == "accepted") {
                    createChatForBooking(bookingId, propertyId, propertyTitle, ownerId, tenantId)
                }
                
                loadMyBookings()
                loadIncomingRequests()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun completeBooking(bookingId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("bookings").document(bookingId)
                    .update("status", "completed")
                    .await()
                loadMyBookings()
                loadIncomingRequests()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun createChatForBooking(
        bookingId: String,
        propertyId: String,
        propertyTitle: String,
        ownerId: String,
        tenantId: String
    ) {
        viewModelScope.launch {
            try {
                val existing = db.collection("chats").whereEqualTo("bookingId", bookingId).get().await()
                if (existing.isEmpty) {
                    val chat = Chat(
                        bookingId = bookingId,
                        propertyId = propertyId,
                        propertyTitle = propertyTitle,
                        ownerId = ownerId,
                        tenantId = tenantId
                    )
                    db.collection("chats").document().set(chat).await()
                }
            } catch (e: Exception) {
                // ignore
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun clearSuccess() {
        _bookingSuccess.value = false
    }
}
