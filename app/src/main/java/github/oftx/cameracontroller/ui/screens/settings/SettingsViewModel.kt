package github.oftx.cameracontroller.ui.screens.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import github.oftx.cameracontroller.data.remote.WebSocketManager
import github.oftx.cameracontroller.data.repository.AuthRepository
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val webSocketManager: WebSocketManager
) : ViewModel() {
    fun logout() {
        webSocketManager.disconnect()
        authRepository.logout()
    }
}
