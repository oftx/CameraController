package github.oftx.cameracontroller.data.dto

import java.time.Instant

// Auth
data class AuthRequestDto(val username: String, val password: String)
data class RegisterRequestDto(val username: String, val password: String)
data class AuthResponseDto(val token: String)
data class ErrorResponseDto(val message: String?, val error: String?)

// Device
data class DeviceDto(
    val id: String,
    val name: String,
    val isOnline: Boolean
)

// Photo
data class PhotoDto(
    val photoId: String,
    val deviceId: String,
    val url: String,
    val timestamp: Instant
)

// --- 这是需要修正的核心部分 ---
// Wrapper for paginated responses from Spring Boot
// This class now accurately maps the JSON structure seen in the logs.
data class Page<T>(
    val content: List<T>,
    val totalElements: Long,
    val totalPages: Int,
    val number: Int, // The current page number
    val size: Int,   // The page size
    val first: Boolean,
    val last: Boolean,
    val empty: Boolean
)

// WebSocket Payloads
data class CommandPayloadDto(val command: String, val details: Map<String, Any>? = null)

// Received from /topic/device/status/{deviceId}
data class DeviceStatusDto(
    val isServiceRunning: Boolean,
    val captureInterval: Int,
    val selectedCameraId: String?
)

// Also received from /topic/device/status/{deviceId}
data class DeviceOnlineStatusDto(
    val deviceId: String,
    val isOnline: Boolean
)

// A sealed class to represent any message coming from WebSocket
sealed class WebSocketMessage {
    data class NewPhoto(val photo: PhotoDto) : WebSocketMessage()
    data class DeviceStatusUpdate(val status: DeviceStatusDto) : WebSocketMessage()
    data class OnlineStatusUpdate(val onlineStatus: DeviceOnlineStatusDto) : WebSocketMessage()
    data class Unknown(val raw: String) : WebSocketMessage()
}