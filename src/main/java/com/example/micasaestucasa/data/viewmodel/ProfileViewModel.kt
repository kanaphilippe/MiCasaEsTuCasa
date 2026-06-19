package com.example.micasaestucasa.data.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.micasaestucasa.data.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProfileViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _user = MutableStateFlow<User?>(null)
    val user: StateFlow<User?> = _user

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _updateSuccess = MutableStateFlow(false)
    val updateSuccess: StateFlow<Boolean> = _updateSuccess

    init {
        fetchUserProfile()
    }

    fun fetchUserProfile() {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val doc = db.collection("users").document(userId).get().await()
                val userData = doc.toObject(User::class.java)
                _user.value = userData?.copy(id = userId)
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun updateUserName(newName: String) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("users").document(userId).update("name", newName).await()
                // Update local state
                _user.value = _user.value?.copy(name = newName)
                _updateSuccess.value = true
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleRole(currentRoles: List<String>) {
        val newRoles = when {
            currentRoles.containsAll(listOf("tenant", "owner")) -> currentRoles
            currentRoles.contains("tenant") -> listOf("tenant", "owner")
            currentRoles.contains("owner") -> listOf("owner", "tenant")
            else -> listOf("tenant", "owner")
        }
        updateRoles(newRoles)
    }

    fun setSingleRole(role: String) {
        val newRoles = listOf(role)
        updateRoles(newRoles)
    }

    private fun updateRoles(newRoles: List<String>) {
        val userId = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("users").document(userId).update("roles", newRoles).await()
                _user.value = _user.value?.copy(roles = newRoles)
                _updateSuccess.value = true
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _updateSuccess.value = false
    }

    suspend fun getUserById(userId: String): User? {
        return try {
            val doc = db.collection("users").document(userId).get().await()
            val userData = doc.toObject(User::class.java)
            userData?.copy(id = userId)
        } catch (e: Exception) {
            null
        }
    }
}
