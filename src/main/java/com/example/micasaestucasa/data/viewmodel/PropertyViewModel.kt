package com.example.micasaestucasa.data.viewmodel

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.micasaestucasa.data.models.Property
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class PropertyViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance().reference

    private val _properties = MutableStateFlow<List<Property>>(emptyList())
    val properties: StateFlow<List<Property>> = _properties

    private val _allProperties = MutableStateFlow<List<Property>>(emptyList())
    val allProperties: StateFlow<List<Property>> = _allProperties

    private val _filteredProperties = MutableStateFlow<List<Property>>(emptyList())
    val filteredProperties: StateFlow<List<Property>> = _filteredProperties

    var currentFilters = FilterOptions()
        private set

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _uploadProgress = MutableStateFlow<Int?>(null)
    val uploadProgress: StateFlow<Int?> = _uploadProgress

    fun getCurrentUserId(): String = auth.currentUser?.uid ?: ""

    suspend fun isCurrentUserSuspended(): Boolean {
        val userId = auth.currentUser?.uid ?: return false
        val doc = db.collection("users").document(userId).get().await()
        return doc.getBoolean("isSuspended") ?: false
    }

    fun loadMyProperties() {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val query = db.collection("properties")
                    .whereEqualTo("ownerId", userId)
                    .get()
                    .await()
                val propertyList = query.documents.mapNotNull { doc ->
                    doc.toObject(Property::class.java)?.copy(id = doc.id)
                }
                _properties.value = propertyList
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun saveProperty(property: Property, images: List<Uri>, onSuccess: () -> Unit) {
        viewModelScope.launch {
            if (isCurrentUserSuspended()) {
                _errorMessage.value = "Your account is suspended. You cannot post properties."
                return@launch
            }
            _isLoading.value = true
            try {
                // 1. Determine the document reference first to get a valid ID
                val docRef = if (property.id.isEmpty()) {
                    db.collection("properties").document()
                } else {
                    db.collection("properties").document(property.id)
                }
                val propertyId = docRef.id

                // 2. Upload new images (if any)
                val finalImageUrls = property.imageUrls.toMutableList()
                
                for ((index, imageUri) in images.withIndex()) {
                    _uploadProgress.value = (index + 1) * 100 / images.size
                    // Use the propertyId in the path so images are organized
                    val fileName = "properties/$propertyId/${UUID.randomUUID()}.jpg"
                    val imageRef = storage.child(fileName)
                    
                    imageRef.putFile(imageUri).await()
                    val downloadUrl = imageRef.downloadUrl.await()
                    finalImageUrls.add(downloadUrl.toString())
                }
                _uploadProgress.value = null

                // 3. Save the property with all image URLs
                val finalProperty = property.copy(id = propertyId, imageUrls = finalImageUrls)
                docRef.set(finalProperty).await()
                
                onSuccess()
                loadMyProperties() // refresh list
            } catch (e: Exception) {
                Log.e("PropertyViewModel", "Error saving property", e)
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun deleteProperty(propertyId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // First delete images from storage
                val property = _properties.value.find { it.id == propertyId }
                property?.imageUrls?.forEach { url ->
                    // Extract path from URL and delete
                    val path = url.substringAfter("/o/").substringBefore("?")
                    storage.child(path).delete().await()
                }
                db.collection("properties").document(propertyId).delete().await()
                loadMyProperties()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    // Load all properties (for tenants)
    fun loadAllProperties() {
        viewModelScope.launch {
            _isLoading.value = true
            Log.d("PropertyViewModel", "loadAllProperties started")
            try {
                val snapshot = db.collection("properties").get().await()
                Log.d("PropertyViewModel", "Fetched ${snapshot.size()} documents from Firestore")
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(Property::class.java)?.copy(id = doc.id)
                    } catch (e: Exception) {
                        Log.e("PropertyViewModel", "Error mapping document ${doc.id}", e)
                        null
                    }
                }
                Log.d("PropertyViewModel", "Mapped ${list.size} properties successfully")
                _allProperties.value = list
                applyFilters(currentFilters)
            } catch (e: Exception) {
                Log.e("PropertyViewModel", "Error loading properties", e)
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Apply filters
    fun applyFilters(filters: FilterOptions) {
        currentFilters = filters
        val all = _allProperties.value
        Log.d("PropertyViewModel", "Applying filters to ${all.size} properties. Filters: $filters")
        
        if (all.isEmpty()) {
            _filteredProperties.value = emptyList()
            return
        }
        
        _filteredProperties.value = all.filter { property ->
            val minP = filters.minPrice ?: 0.0
            val maxP = filters.maxPrice ?: Double.MAX_VALUE
            val priceOk = property.pricePerDay in minP..maxP
            
            val minG = filters.minGuests ?: 0
            val guestsOk = property.maxGuests >= minG
            
            val keywordsOk = filters.selectedKeywords.isEmpty() || 
                             filters.selectedKeywords.all { property.keywords.contains(it) }
            
            val datesOk = if (filters.startDate != null && filters.endDate != null) {
                property.availableFrom <= filters.endDate && property.availableTo >= filters.startDate
            } else true
            
            val result = priceOk && guestsOk && keywordsOk && datesOk
            if (!result) {
                Log.d("PropertyViewModel", "Property ${property.id} filtered out: priceOk=$priceOk, guestsOk=$guestsOk, keywordsOk=$keywordsOk, datesOk=$datesOk")
            }
            result
        }
        Log.d("PropertyViewModel", "Filtered list size: ${_filteredProperties.value.size}")
    }

    // Clear filters
    fun clearFilters() {
        currentFilters = FilterOptions()
        _filteredProperties.value = _allProperties.value
    }

    fun getPropertyById(propertyId: String): Property? {
        return _allProperties.value.find { it.id == propertyId } 
            ?: _filteredProperties.value.find { it.id == propertyId }
    }

    // For Firestore realtime fetch (optional)
    suspend fun fetchPropertyById(propertyId: String): Property? {
        return try {
            val doc = db.collection("properties").document(propertyId).get().await()
            doc.toObject(Property::class.java)?.copy(id = doc.id)
        } catch (e: Exception) {
            null
        }
    }

    // Data class for filters
    data class FilterOptions(
        val minPrice: Double? = null,
        val maxPrice: Double? = null,
        val minGuests: Int? = null,
        val selectedKeywords: List<String> = emptyList(),
        val startDate: Long? = null,
        val endDate: Long? = null
    )
}
