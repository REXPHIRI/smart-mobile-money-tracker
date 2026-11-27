package com.example.moneytracker.ui.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.moneytracker.data.AuthRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false
)

class AuthViewModel(private val repo: AuthRepository = AuthRepository()) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    val isLoggedIn: Boolean get() = repo.currentUser != null
    val userId: String? get() = repo.currentUser?.uid

    fun clearState() { _state.value = AuthUiState() }

    fun signUp(email: String, username: String, password: String, confirm: String) {
        val error = when {
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Enter a valid email"
            username.trim().length < 3 -> "Username must be at least 3 characters"
            !username.trim().matches(Regex("^[A-Za-z0-9_.]+$")) ->
                "Username: letters, numbers, _ and . only"
            password.length < 6 -> "Password must be at least 6 characters"
            password != confirm -> "Passwords do not match"
            else -> null
        }
        if (error != null) { _state.value = AuthUiState(error = error); return }
        run { repo.signUp(email, username, password) }
    }

    fun login(identifier: String, password: String) {
        if (identifier.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Enter your email/username and password")
            return
        }
        run { repo.login(identifier, password) }
    }

    fun logout() { repo.logout(); clearState() }

    private fun run(block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            val result = block()
            _state.value = result.fold(
                onSuccess = { AuthUiState(success = true) },
                onFailure = { AuthUiState(error = friendly(it)) }
            )
        }
    }

    private fun friendly(e: Throwable) = when (e) {
        is FirebaseNetworkException -> "No internet connection. Sign in needs internet."
        is FirebaseAuthUserCollisionException -> "An account with this email already exists"
        is FirebaseAuthInvalidUserException,
        is FirebaseAuthInvalidCredentialsException -> "Invalid username/email or password"
        else -> e.message ?: "Something went wrong"
    }
}