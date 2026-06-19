package com.example.micasaestucasa.data.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.micasaestucasa.data.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ktx.toObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _authState = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    val authState: StateFlow<AuthState> = _authState

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    init {
        auth.addAuthStateListener { firebaseAuth ->
            val currentUser = firebaseAuth.currentUser
            if (currentUser != null) {
                // Listen to user document for real-time role changes
                db.collection("users").document(currentUser.uid)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) return@addSnapshotListener
                        val user = snapshot?.toObject<User>()
                        _authState.value = AuthState.Authenticated(currentUser, user?.roles ?: listOf("tenant"))
                    }
            } else {
                _authState.value = AuthState.Unauthenticated
            }
        }
    }

    private fun checkCurrentUser() {
        // Handled by init listener now
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            try {
                val result = auth.signInWithEmailAndPassword(email, password).await()
                val user = result.user
                if (user != null) {
                    fetchUserData(user.uid) { userData ->
                        _authState.value = AuthState.Authenticated(user, userData?.roles ?: listOf("tenant"))
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = e.message
            }
        }
    }

    fun register(name: String, email: String, password: String, selectedRole: String) {
        viewModelScope.launch {
            try {
                val result = auth.createUserWithEmailAndPassword(email, password).await()
                val firebaseUser = result.user ?: return@launch
                val userId = firebaseUser.uid

                val roles = listOf(selectedRole)
                val newUser = User(
                    id = userId,
                    name = name,
                    email = email,
                    roles = roles
                )

                db.collection("users").document(userId).set(newUser).await()
                _authState.value = AuthState.Authenticated(firebaseUser, roles)
            } catch (e: Exception) {
                _errorMessage.value = e.message
            }
        }
    }

    fun logout() {
        auth.signOut()
        _authState.value = AuthState.Unauthenticated
    }

    fun clearError() {
        _errorMessage.value = null
    }

    private suspend fun fetchUserData(uid: String, onResult: (User?) -> Unit) {
        try {
            val doc = db.collection("users").document(uid).get().await()
            val user = doc.toObject<User>()
            if (user?.isBanned == true) {
                auth.signOut()
                _errorMessage.value = "Your account has been banned. Contact support."
                onResult(null)
            } else {
                onResult(user)
            }
        } catch (e: Exception) {
            onResult(null)
        }
    }

    sealed class AuthState {
        object Unauthenticated : AuthState()
        data class Authenticated(val user: FirebaseUser, val roles: List<String>) : AuthState()
        object Loading : AuthState()
    }
}
