package github.oftx.cameracontroller.util

import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.SimpleDateFormat
import java.util.Collections
import java.util.Date
import java.util.Locale

object LogManager {
    private const val MAX_LOG_LINES = 200
    private const val TAG = "ControllerApp"

    private val logs = Collections.synchronizedList(mutableListOf<String>())
    private val dateFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _logFlow = MutableStateFlow("")
    val logFlow: StateFlow<String> = _logFlow.asStateFlow()

    fun addLog(message: String) {
        val timestamp = dateFormat.format(Date())
        val logEntry = "$timestamp: $message"
        Log.d(TAG, message)

        synchronized(logs) {
            logs.add(logEntry)
            while (logs.size > MAX_LOG_LINES) {
                logs.removeAt(0)
            }
            _logFlow.value = logs.joinToString("\n")
        }
    }

    fun getLogs(): String {
        return _logFlow.value
    }

    fun clearLogs() {
        synchronized(logs) {
            logs.clear()
        }
        addLog("Logs cleared.")
    }
}
