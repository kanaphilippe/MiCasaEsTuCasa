package com.example.micasaestucasa.data.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.micasaestucasa.data.models.Keyword
import com.example.micasaestucasa.data.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AdminViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    // Keywords
    private val _keywords = MutableStateFlow<List<Keyword>>(emptyList())
    val keywords: StateFlow<List<Keyword>> = _keywords

    // Users
    private val _allUsers = MutableStateFlow<List<User>>(emptyList())
    val allUsers: StateFlow<List<User>> = _allUsers

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _successMessage = MutableStateFlow<String?>(null)
    val successMessage: StateFlow<String?> = _successMessage

    // Load all keywords
    fun loadKeywords() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = db.collection("keywords").get().await()
                val list = snapshot.documents.mapNotNull { it.toObject<Keyword>()?.copy(id = it.id) }
                _keywords.value = list
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Add new keyword
    fun addKeyword(name: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val keyword = Keyword(name = name.trim())
                val docRef = db.collection("keywords").document()
                docRef.set(keyword.copy(id = docRef.id)).await()
                _successMessage.value = "Keyword added successfully"
                loadKeywords()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Update keyword
    fun updateKeyword(keywordId: String, newName: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("keywords").document(keywordId).update("name", newName.trim()).await()
                _successMessage.value = "Keyword updated"
                loadKeywords()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Delete keyword
    fun deleteKeyword(keywordId: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("keywords").document(keywordId).delete().await()
                _successMessage.value = "Keyword deleted"
                loadKeywords()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Load all users (excluding admins? we can include all)
    fun loadAllUsers() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = db.collection("users").get().await()
                val users = snapshot.documents.mapNotNull { it.toObject<User>()?.copy(id = it.id) }
                _allUsers.value = users
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Ban user (cannot login)
    fun banUser(userId: String, isBanned: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("users").document(userId).update("isBanned", isBanned).await()
                _successMessage.value = if (isBanned) "User banned" else "User un-banned"
                loadAllUsers()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    // Suspend user (can login but cannot perform actions)
    fun suspendUser(userId: String, isSuspended: Boolean, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                db.collection("users").document(userId).update("isSuspended", isSuspended).await()
                _successMessage.value = if (isSuspended) "User suspended" else "User unsuspended"
                loadAllUsers()
                onSuccess()
            } catch (e: Exception) {
                _errorMessage.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }
}
