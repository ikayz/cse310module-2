package dev.ikayz.budgetnest.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ikayz.budgetnest.data.remote.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val isSignUpMode: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val authError: String? = null,
    val isSubmitting: Boolean = false
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    /**
     * Updates the email field and clears any stale email or auth errors.
     */
    fun onEmailChange(newEmail: String) {
        _uiState.update { it.copy(email = newEmail, emailError = null, authError = null) }
    }

    /**
     * Updates the password field and clears any stale password or auth errors.
     */
    fun onPasswordChange(newPassword: String) {
        _uiState.update { it.copy(password = newPassword, passwordError = null, authError = null) }
    }

    /**
     * Toggles between Sign In and Create Account modes while clearing previous error messages.
     */
    fun onToggleAuthMode() {
        _uiState.update {
            it.copy(
                isSignUpMode = !it.isSignUpMode,
                emailError = null,
                passwordError = null,
                authError = null
            )
        }
    }

    /**
     * Validates email and password inputs, then delegates to [AuthRepository.signIn] or
     * [AuthRepository.signUp] based on [AuthUiState.isSignUpMode].
     */
    fun submit() {
        val current = _uiState.value
        if (current.isSubmitting) return

        val trimmedEmail = current.email.trim()
        val emailError = when {
            trimmedEmail.isEmpty() -> "Enter your email address"
            !trimmedEmail.contains("@") || !trimmedEmail.contains(".") -> "Enter a valid email address"
            else -> null
        }
        val passwordError = when {
            current.password.isEmpty() -> "Enter your password"
            current.isSignUpMode && current.password.length < MIN_PASSWORD_LENGTH ->
                "Password must be at least $MIN_PASSWORD_LENGTH characters"
            else -> null
        }

        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(emailError = emailError, passwordError = passwordError)
            }
            return
        }

        _uiState.update { it.copy(isSubmitting = true, authError = null) }

        viewModelScope.launch {
            val result = if (current.isSignUpMode) {
                authRepository.signUp(trimmedEmail, current.password)
            } else {
                authRepository.signIn(trimmedEmail, current.password)
            }

            result.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        authError = throwable.localizedMessage ?: "Authentication failed. Please try again."
                    )
                }
            }.onSuccess {
                _uiState.update { it.copy(isSubmitting = false) }
            }
        }
    }

    companion object {
        const val MIN_PASSWORD_LENGTH = 6
    }
}
