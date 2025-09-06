package ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import data.local.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

sealed interface AuthState {
    data object Unauthenticated : AuthState
    data object Loading : AuthState
    data class Authenticated(val uid: String, val email: String?) : AuthState
    data class Error(val msg: String) : AuthState
}

class AuthViewModel(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : ViewModel() {

    private val _state = MutableStateFlow<AuthState>(AuthState.Unauthenticated)
    val state: StateFlow<AuthState> = _state

    init {
        auth.currentUser?.let { u ->
            _state.value = AuthState.Authenticated(u.uid, u.email)
        }
    }

    fun signIn(email: String, pass: String) = viewModelScope.launch {
        _state.value = AuthState.Loading
        auth.signInWithEmailAndPassword(email.trim(), pass)
            .addOnSuccessListener {
                val u = auth.currentUser!!
                _state.value = AuthState.Authenticated(u.uid, u.email)
            }
            .addOnFailureListener { e ->
                _state.value = AuthState.Error(e.message ?: "Sign in failed")
            }
    }

    fun signUpWithProfile(
        email: String,
        pass: String,
        firstName: String,
        lastName: String,
        height: Int,
        weight: Int
    ) = viewModelScope.launch {
        _state.value = AuthState.Loading

        val safeHeight = height.coerceIn(100, 250)
        val safeWeight = weight.coerceIn(30, 300)

        auth.createUserWithEmailAndPassword(email.trim(), pass)
            .addOnSuccessListener {
                val u = auth.currentUser!!
                val profile = UserProfile(firstName, lastName, safeHeight, safeWeight, u.email ?: "")
                db.collection("users").document(u.uid).set(profile)
                    .addOnSuccessListener {
                        _state.value = AuthState.Authenticated(u.uid, u.email)
                    }
                    .addOnFailureListener { e ->
                        _state.value = AuthState.Error(e.message ?: "Failed to save profile")
                    }
            }
            .addOnFailureListener { e ->
                _state.value = AuthState.Error(e.message ?: "Sign up failed")
            }
    }


    fun signOut() {
        auth.signOut()
        _state.value = AuthState.Unauthenticated
    }
}
