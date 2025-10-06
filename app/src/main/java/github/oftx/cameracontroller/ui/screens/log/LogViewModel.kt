package github.oftx.cameracontroller.ui.screens.log

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import github.oftx.cameracontroller.util.LogManager
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class LogViewModel @Inject constructor() : ViewModel() {
    val logs: StateFlow<String> = LogManager.logFlow

    fun clearLogs() {
        LogManager.clearLogs()
    }
}
