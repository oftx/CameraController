package github.oftx.cameracontroller.ui.screens.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import github.oftx.cameracontroller.data.dto.DeviceDto
import github.oftx.cameracontroller.data.dto.PhotoDto
import github.oftx.cameracontroller.data.dto.WebSocketMessage
import github.oftx.cameracontroller.data.local.SessionManager
import github.oftx.cameracontroller.data.remote.ConnectionStatus
import github.oftx.cameracontroller.data.remote.WebSocketManager
import github.oftx.cameracontroller.data.repository.DeviceRepository
import github.oftx.cameracontroller.util.Resource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val devices: List<DeviceDto> = emptyList(),
    val selectedDevice: DeviceDto? = null,
    val latestPhoto: PhotoDto? = null,
    val isLoading: Boolean = false,
    val broadcastMessage: String = "",
    val wsStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED,
    val photoLoadingMessage: String = "No device selected."
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val deviceRepository: DeviceRepository,
    private val webSocketManager: WebSocketManager,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var wsJob: Job? = null

    init {
        loadDevices()
        viewModelScope.launch {
            webSocketManager.connectionStatus.collect { status ->
                _uiState.update { it.copy(wsStatus = status) }
                val message = when(status) {
                    ConnectionStatus.DISCONNECTED -> "WebSocket: Disconnected"
                    ConnectionStatus.CONNECTING -> "WebSocket: Connecting..."
                    ConnectionStatus.CONNECTED -> "WebSocket: Connected"
                }
                updateBroadcastMessage(message)

                if (status == ConnectionStatus.CONNECTED) {
                    _uiState.value.selectedDevice?.let { device ->
                        webSocketManager.subscribeToDevice(device.id)
                    }
                }
            }
        }
    }

    private fun loadDevices() = viewModelScope.launch {
        deviceRepository.getDevices().collect { result ->
            when (result) {
                is Resource.Loading -> _uiState.update { it.copy(isLoading = true) }
                is Resource.Success -> {
                    val devices = result.data ?: emptyList()
                    _uiState.update { it.copy(isLoading = false, devices = devices) }
                    if (devices.isNotEmpty()) {
                        selectDevice(devices.first())
                    } else {
                        _uiState.update { it.copy(photoLoadingMessage = "No devices bound to your account.") }
                    }
                }
                is Resource.Error -> _uiState.update { it.copy(isLoading = false, photoLoadingMessage = "Failed to load devices.") }
            }
        }
    }

    fun selectDevice(device: DeviceDto) {
        if (_uiState.value.selectedDevice?.id == device.id && wsJob?.isActive == true) return
        _uiState.update { it.copy(selectedDevice = device, latestPhoto = null, photoLoadingMessage = "Loading latest photo...") }
        refreshPhoto()
        connectAndSubscribe(device)
    }

    fun refreshPhoto() = viewModelScope.launch {
        val deviceId = _uiState.value.selectedDevice?.id ?: return@launch
        _uiState.update { it.copy(photoLoadingMessage = "Refreshing photo...") }
        deviceRepository.getLatestPhoto(deviceId).collect { result ->
            when (result) {
                is Resource.Loading -> {}
                is Resource.Success -> _uiState.update {
                    it.copy(latestPhoto = result.data, photoLoadingMessage = "")
                }
                is Resource.Error -> _uiState.update {
                    it.copy(photoLoadingMessage = result.message ?: "Failed to load photo.")
                }
            }
        }
    }

    private fun connectAndSubscribe(device: DeviceDto) {
        wsJob?.cancel()
        val jwt = sessionManager.getToken() ?: return
        val url = sessionManager.getServerUrl()
        wsJob = viewModelScope.launch {
            webSocketManager.connect(url, jwt).collect { message ->
                handleWebSocketMessage(message)
            }
        }
    }

    private fun handleWebSocketMessage(message: WebSocketMessage) {
        // Only process messages for the currently selected device
        val currentDeviceId = _uiState.value.selectedDevice?.id ?: return

        when (message) {
            is WebSocketMessage.NewPhoto -> {
                if(message.photo.deviceId == currentDeviceId) {
                    _uiState.update { it.copy(latestPhoto = message.photo) }
                    updateBroadcastMessage("New photo received!")
                }
            }
            is WebSocketMessage.DeviceStatusUpdate -> {
                val statusMsg = if (message.status.isServiceRunning) "Monitoring service started on device." else "Monitoring service stopped on device."
                updateBroadcastMessage(statusMsg)
            }
            is WebSocketMessage.OnlineStatusUpdate -> {
                _uiState.update { state ->
                    val updatedDevices = state.devices.map { device ->
                        if (device.id == message.onlineStatus.deviceId) {
                            device.copy(isOnline = message.onlineStatus.isOnline)
                        } else device
                    }
                    state.copy(devices = updatedDevices)
                }
                if(message.onlineStatus.deviceId == currentDeviceId) {
                    val onlineMsg = if (message.onlineStatus.isOnline) "Device came online." else "Device went offline."
                    updateBroadcastMessage(onlineMsg)
                }
            }
            is WebSocketMessage.Unknown -> {
                 updateBroadcastMessage("Received an unknown message.")
            }
        }
    }

    private fun updateBroadcastMessage(message: String) {
        _uiState.update { it.copy(broadcastMessage = message) }
    }

    override fun onCleared() {
        super.onCleared()
        webSocketManager.disconnect()
    }
}
