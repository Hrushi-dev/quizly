package com.example.ui.auth

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.AuthRepository
import com.example.data.GoogleSignInOutcome
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Loading : AuthUiState
    data object Unauthenticated : AuthUiState
    data class Onboarding(
        val firebaseUser: FirebaseUser,
        val initialDisplayName: String,
        val email: String
    ) : AuthUiState
    data class Authenticated(val profile: UserProfile) : AuthUiState
}

data class AuthScreenState(
    val authState: AuthUiState = AuthUiState.Loading,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val intendedRole: UserRole? = null,
    val pendingJoinCode: String? = null
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    initialJoinCode: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        AuthScreenState(
            pendingJoinCode = sanitizeCode(initialJoinCode)
        )
    )
    val uiState: StateFlow<AuthScreenState> = _uiState.asStateFlow()

    private var pendingRoleForAutoCreate: UserRole? = null

    init {
        viewModelScope.launch {
            authRepository.authStateFlow().collect { user ->
                resolveAuthUser(user)
            }
        }
    }

    private suspend fun resolveAuthUser(user: FirebaseUser?) {
        if (user == null) {
            _uiState.update { it.copy(authState = AuthUiState.Unauthenticated, authBusy = false) }
            return
        }

        val profileResult = authRepository.getUserProfile(user.uid)
        profileResult.fold(
            onSuccess = { profile ->
                if (profile != null) {
                    _uiState.update {
                        it.copy(
                            authState = AuthUiState.Authenticated(profile),
                            authBusy = false,
                            authError = null
                        )
                    }
                } else {
                    val autoRole = pendingRoleForAutoCreate
                    pendingRoleForAutoCreate = null
                    if (autoRole != null) {
                        val createRes = authRepository.createUserProfile(
                            firebaseUser = user,
                            role = autoRole,
                            displayNameInput = user.displayName
                        )
                        createRes.fold(
                            onSuccess = { created ->
                                _uiState.update {
                                    it.copy(
                                        authState = AuthUiState.Authenticated(created),
                                        authBusy = false,
                                        authError = null
                                    )
                                }
                            },
                            onFailure = { err ->
                                _uiState.update {
                                    it.copy(
                                        authState = AuthUiState.Onboarding(
                                            firebaseUser = user,
                                            initialDisplayName = user.displayName.orEmpty(),
                                            email = user.email.orEmpty()
                                        ),
                                        authBusy = false,
                                        authError = err.localizedMessage ?: "Failed to create profile."
                                    )
                                }
                            }
                        )
                    } else {
                        _uiState.update {
                            it.copy(
                                authState = AuthUiState.Onboarding(
                                    firebaseUser = user,
                                    initialDisplayName = user.displayName.orEmpty()
                                        .ifBlank { user.email?.substringBefore('@').orEmpty() },
                                    email = user.email.orEmpty()
                                ),
                                authBusy = false
                            )
                        }
                    }
                }
            },
            onFailure = { err ->
                _uiState.update {
                    it.copy(
                        authState = AuthUiState.Unauthenticated,
                        authBusy = false,
                        authError = err.localizedMessage ?: "Could not load user profile."
                    )
                }
            }
        )
    }

    fun tryAutoSignIn(context: Context) {
        viewModelScope.launch {
            if (authRepository.currentUser() == null) {
                authRepository.tryAutoSignIn(context)
            }
        }
    }

    fun signInWithGoogleForRole(context: Context, role: UserRole) {
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null, intendedRole = role) }
            pendingRoleForAutoCreate = role
            when (val outcome = authRepository.signInWithGoogle(context)) {
                is GoogleSignInOutcome.Success -> {
                    resolveAuthUser(outcome.user)
                }
                is GoogleSignInOutcome.Cancelled -> {
                    pendingRoleForAutoCreate = null
                    _uiState.update { it.copy(authBusy = false, authError = null) }
                }
                is GoogleSignInOutcome.Error -> {
                    pendingRoleForAutoCreate = null
                    _uiState.update { it.copy(authBusy = false, authError = outcome.message) }
                }
            }
        }
    }

    fun completeOnboarding(role: UserRole, displayName: String) {
        val current = _uiState.value.authState as? AuthUiState.Onboarding ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true, authError = null) }
            try {
                val result = authRepository.createUserProfile(
                    firebaseUser = current.firebaseUser,
                    role = role,
                    displayNameInput = displayName
                )
                result.fold(
                    onSuccess = { created ->
                        _uiState.update {
                            it.copy(
                                authState = AuthUiState.Authenticated(created),
                                authBusy = false,
                                authError = null
                            )
                        }
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                authBusy = false,
                                authError = err.localizedMessage ?: "Could not save profile."
                            )
                        }
                    }
                )
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    suspend fun updateDisplayName(newName: String): Result<String> {
        val authed = _uiState.value.authState as? AuthUiState.Authenticated
            ?: return Result.failure(IllegalStateException("Not signed in."))
        val res = authRepository.updateUserDisplayName(authed.profile.uid, newName)
        res.onSuccess { cleanName ->
            _uiState.update {
                it.copy(authState = AuthUiState.Authenticated(authed.profile.copy(displayName = cleanName)))
            }
        }
        return res
    }

    fun signOut(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(authBusy = true) }
            authRepository.signOut(context)
            _uiState.update {
                it.copy(
                    authState = AuthUiState.Unauthenticated,
                    authBusy = false,
                    authError = null
                )
            }
        }
    }

    fun setPendingJoinCode(rawCode: String?) {
        val clean = sanitizeCode(rawCode)
        if (clean != null) {
            _uiState.update { it.copy(pendingJoinCode = clean) }
        }
    }

    fun clearPendingJoinCode() {
        _uiState.update { it.copy(pendingJoinCode = null) }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    private fun sanitizeCode(raw: String?): String? {
        val clean = raw.orEmpty().trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        return if (clean.length == 6) clean else null
    }

    class Factory(
        private val authRepository: AuthRepository,
        private val initialJoinCode: String?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository, initialJoinCode) as T
        }
    }
}
