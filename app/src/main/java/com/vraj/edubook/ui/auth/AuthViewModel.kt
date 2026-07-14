package com.vraj.edubook.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.vraj.edubook.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// ── UI state ──────────────────────────────────────────────────────────────────

sealed interface AuthUiState {
    object Idle    : AuthUiState
    object Loading : AuthUiState
    object Success : AuthUiState
    data class Error(val message: String) : AuthUiState
}

data class ForgotPasswordState(
    val step: ForgotStep = ForgotStep.EMAIL,
    val isLoading: Boolean = false,
    val error: String? = null
)

enum class ForgotStep { EMAIL, EMAIL_SENT }

// ── ViewModel ─────────────────────────────────────────────────────────────────

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val repo: AuthRepository
) : ViewModel() {

    private val _loginState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val loginState: StateFlow<AuthUiState> = _loginState.asStateFlow()

    private val _registerState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val registerState: StateFlow<AuthUiState> = _registerState.asStateFlow()

    private val _forgotState = MutableStateFlow(ForgotPasswordState())
    val forgotState: StateFlow<ForgotPasswordState> = _forgotState.asStateFlow()

    // ── Login ─────────────────────────────────────────────────────────────────

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _loginState.value = AuthUiState.Loading
            repo.login(email, password)
                .onSuccess { _loginState.value = AuthUiState.Success }
                .onFailure { _loginState.value = AuthUiState.Error(friendlyMessage(it)) }
        }
    }

    fun clearLoginError() {
        if (_loginState.value is AuthUiState.Error) _loginState.value = AuthUiState.Idle
    }

    // ── Register ──────────────────────────────────────────────────────────────

    fun register(name: String, email: String, password: String) {
        viewModelScope.launch {
            _registerState.value = AuthUiState.Loading
            repo.register(name, email, password)
                .onSuccess { _registerState.value = AuthUiState.Success }
                .onFailure { _registerState.value = AuthUiState.Error(friendlyMessage(it)) }
        }
    }

    fun clearRegisterError() {
        if (_registerState.value is AuthUiState.Error) _registerState.value = AuthUiState.Idle
    }

    // ── Forgot password ───────────────────────────────────────────────────────

    fun sendForgotPasswordOtp(email: String) {
        viewModelScope.launch {
            _forgotState.update { it.copy(isLoading = true, error = null) }
            repo.forgotPassword(email)
                .onSuccess {
                    _forgotState.update { it.copy(isLoading = false, step = ForgotStep.EMAIL_SENT) }
                }
                .onFailure { e ->
                    _forgotState.update { it.copy(isLoading = false, error = friendlyMessage(e)) }
                }
        }
    }

    fun resetForgotState() {
        _forgotState.value = ForgotPasswordState()
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private fun friendlyMessage(t: Throwable): String = when (t) {
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists."
        is FirebaseAuthWeakPasswordException ->
            "Password must be at least 6 characters."
        is FirebaseAuthInvalidCredentialsException ->
            "Invalid email or password."
        is FirebaseAuthInvalidUserException ->
            "No account found with this email."
        else -> when {
            t.message?.contains("network", ignoreCase = true) == true ||
            t.message?.contains("Unable to resolve host") == true ->
                "No internet connection."
            t.message?.contains("timeout", ignoreCase = true) == true ->
                "Request timed out. Please try again."
            t.message != null -> t.message!!
            else -> "Something went wrong. Please try again."
        }
    }
}
