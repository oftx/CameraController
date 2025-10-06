package github.oftx.cameracontroller.data.remote

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import github.oftx.cameracontroller.data.dto.*
import github.oftx.cameracontroller.util.LogManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import okhttp3.*
import javax.inject.Inject
import javax.inject.Singleton

enum class ConnectionStatus {
    DISCONNECTED, CONNECTING, CONNECTED
}

@Singleton
class WebSocketManager @Inject constructor(
    private val okHttpClient: OkHttpClient,
    private val gson: Gson
) {
    private var webSocket: WebSocket? = null
    private val NULL_CHAR = "\u0000"

    private val _connectionStatus = MutableStateFlow(ConnectionStatus.DISCONNECTED)
    val connectionStatus: StateFlow<ConnectionStatus> = _connectionStatus.asStateFlow()

    fun connect(url: String, jwt: String): Flow<WebSocketMessage> = callbackFlow {
        if (_connectionStatus.value == ConnectionStatus.CONNECTED && webSocket != null) {
            close()
        }
        _connectionStatus.value = ConnectionStatus.CONNECTING
        LogManager.addLog("[WS] Connecting...")

        val wsUrl = url.replace("http://", "ws://")
            .replace("https://", "wss://")
            .removeSuffix("/") + "/ws/websocket"

        val request = Request.Builder().url(wsUrl).build()

        val listener = object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val connectFrame = """
                CONNECT
                accept-version:1.2,1.1,1.0
                heart-beat:10000,10000
                Authorization:Bearer $jwt

                $NULL_CHAR
                """.trimIndent()
                webSocket.send(connectFrame)
                LogManager.addLog("[WS] Connection open. Sending CONNECT frame.")
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                if (text.startsWith("CONNECTED")) {
                    _connectionStatus.value = ConnectionStatus.CONNECTED
                    LogManager.addLog("[WS] STOMP Connection successful.")
                    return
                }

                if (text.startsWith("MESSAGE")) {
                    val message = parseStompMessage(text)
                    if (message != null) {
                        trySend(message)
                    }
                }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
                LogManager.addLog("[WS] Connection closed: $reason")
                channel.close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                _connectionStatus.value = ConnectionStatus.DISCONNECTED
                LogManager.addLog("[WS] Connection failure: ${t.message}")
                channel.close(t)
            }
        }
        this@WebSocketManager.webSocket = okHttpClient.newWebSocket(request, listener)
        awaitClose {
            this@WebSocketManager.webSocket?.close(1000, "Flow closed")
        }
    }

    fun subscribeToDevice(deviceId: String) {
        if(connectionStatus.value != ConnectionStatus.CONNECTED) return
        val subIdPhoto = "sub-photo-$deviceId"
        val subIdStatus = "sub-status-$deviceId"
        val photoDestination = "/topic/photos/new/$deviceId"
        val statusDestination = "/topic/device/status/$deviceId"

        val subPhotoFrame = "SUBSCRIBE\nid:$subIdPhoto\ndestination:$photoDestination\n\n$NULL_CHAR"
        val subStatusFrame = "SUBSCRIBE\nid:$subIdStatus\ndestination:$statusDestination\n\n$NULL_CHAR"

        webSocket?.send(subPhotoFrame)
        webSocket?.send(subStatusFrame)
        LogManager.addLog("[WS] Subscribed to topics for device $deviceId")
    }

    fun sendCommand(deviceId: String, command: String) {
        val payload = gson.toJson(CommandPayloadDto(command = command))
        val destination = "/app/device/command/$deviceId"
        val frame = "SEND\ndestination:$destination\ncontent-type:application/json\n\n$payload$NULL_CHAR"
        webSocket?.send(frame)
        LogManager.addLog("[WS] Sent command '$command' to device $deviceId")
    }

    fun disconnect() {
        LogManager.addLog("[WS] Disconnecting...")
        webSocket?.close(1000, "User action")
        webSocket = null
        _connectionStatus.value = ConnectionStatus.DISCONNECTED
    }

    private fun parseStompMessage(rawText: String): WebSocketMessage? {
        val parts = rawText.split("\n\n")
        if (parts.size < 2) return WebSocketMessage.Unknown(rawText)

        val headersPart = parts[0]
        val body = parts[1].trimEnd(NULL_CHAR[0])
        val headers = headersPart.lines()
        val destinationHeader = headers.find { it.startsWith("destination:") }
        val destination = destinationHeader?.substringAfter(":")

        return when {
            destination?.startsWith("/topic/photos/new/") == true -> {
                try {
                    WebSocketMessage.NewPhoto(gson.fromJson(body, PhotoDto::class.java))
                } catch (e: JsonSyntaxException) {
                    LogManager.addLog("[WS] Failed to parse PhotoDto: ${e.message}")
                    null
                }
            }
            destination?.startsWith("/topic/device/status/") == true -> {
                try {
                    if (body.contains("isOnline")) {
                        val onlineStatus = gson.fromJson(body, DeviceOnlineStatusDto::class.java)
                        return WebSocketMessage.OnlineStatusUpdate(onlineStatus)
                    }
                } catch (e: Exception) { /* Fall through */ }

                try {
                    val status = gson.fromJson(body, DeviceStatusDto::class.java)
                    WebSocketMessage.DeviceStatusUpdate(status)
                } catch (e: JsonSyntaxException) {
                    LogManager.addLog("[WS] Failed to parse Status DTO: ${e.message}")
                    null
                }
            }
            else -> WebSocketMessage.Unknown(rawText)
        }
    }
}