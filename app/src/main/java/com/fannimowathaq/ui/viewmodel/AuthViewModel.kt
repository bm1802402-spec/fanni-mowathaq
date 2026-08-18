package com.fannimowathaq.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fannimowathaq.data.model.ServiceCategory
import com.fannimowathaq.data.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val success: Boolean = false,
    val error: String? = null
)

class AuthViewModel(
    private val repo: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _authState = MutableStateFlow(AuthUiState())
    val authState: StateFlow<AuthUiState> = _authState

    val isLoggedIn: Boolean get() = repo.currentUid != null

    fun login(email: String, password: String) {
        _authState.value = AuthUiState(loading = true)
        viewModelScope.launch {
            val result = repo.login(email, password)
            _authState.value = result.fold(
                onSuccess = { AuthUiState(success = true) },
                onFailure = { AuthUiState(error = mapError(it)) }
            )
        }
    }

    fun signUp(
        email: String,
        password: String,
        fullName: String,
        phone: String,
        isTechnician: Boolean = false,
        technicianCategory: ServiceCategory = ServiceCategory.ELECTRICITY
    ) {
        _authState.value = AuthUiState(loading = true)
        viewModelScope.launch {
            val result = repo.signUp(email, password, fullName, phone, isTechnician, technicianCategory)
            _authState.value = result.fold(
                onSuccess = { AuthUiState(success = true) },
                onFailure = { AuthUiState(error = mapError(it)) }
            )
        }
    }

    fun signOut() = repo.signOut()

    /** Fetches the logged-in user's profile to decide whether to route them to the technician dashboard or customer home. */
    suspend fun fetchIsTechnician(): Boolean {
        val uid = repo.currentUid ?: return false
        return repo.getProfile(uid)?.isTechnician ?: false
    }

    fun registerFcmToken() {
        viewModelScope.launch { repo.registerFcmToken() }
    }

    private fun mapError(e: Throwable): String =
        e.message ?: "حدث خطأ غير متوقع، حاول مرة أخرى"
}
