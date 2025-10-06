package github.oftx.cameracontroller.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import github.oftx.cameracontroller.data.dto.AuthRequestDto
import github.oftx.cameracontroller.data.dto.RegisterRequestDto
import github.oftx.cameracontroller.data.local.SessionManager
import github.oftx.cameracontroller.data.repository.AuthRepository
import github.oftx.cameracontroller.util.Resource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _authState = MutableStateFlow<Resource<Unit>>(Resource.Success(Unit))
    val authState = _authState.asStateFlow()

    val serverUrl = MutableStateFlow(sessionManager.getServerUrl())
    val username = MutableStateFlow("")
    val password = MutableStateFlow("")

    fun login() = viewModelScope.launch {
        if (serverUrl.value.isBlank() || username.value.isBlank() || password.value.isBlank()) {
            _authState.value = Resource.Error("All fields are required.")
            return@launch
        }
        val request = AuthRequestDto(username.value.trim(), password.value.trim())
        authRepository.login(serverUrl.value, request).collect { result ->
            when (result) {
                is Resource.Loading -> _authState.value = Resource.Loading()
                is Resource.Success -> _authState.value = Resource.Success(Unit)
                is Resource.Error -> _authState.value = Resource.Error(result.message ?: "Login failed")
            }
        }
    }

    fun register() = viewModelScope.launch {
        if (serverUrl.value.isBlank() || username.value.isBlank() || password.value.isBlank()) {
            _authState.value = Resource.Error("All fields are required.")
            return@launch
        }
        val request = RegisterRequestDto(username.value.trim(), password.value.trim())
        authRepository.register(serverUrl.value, request).collect { result ->
            when (result) {
                is Resource.Loading -> _authState.value = Resource.Loading()
                is Resource.Success -> _authState.value = Resource.Success(Unit)
                is Resource.Error -> _authState.value = Resource.Error(result.message ?: "Registration failed")
            }
        }
    }
}
