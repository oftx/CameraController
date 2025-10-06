package github.oftx.cameracontroller.data.local

import android.content.SharedPreferences
import com.google.gson.Gson
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class LoginState {
    LOGGED_IN,
    LOGGED_OUT
}

@Singleton
class SessionManager @Inject constructor(
    private val prefs: SharedPreferences,
    private val gson: Gson
) {
    companion object {
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_JWT_TOKEN = "jwt_token"
        private const val KEY_USERNAME = "username"
    }

    private val _loginState = MutableStateFlow(if (isLoggedIn()) LoginState.LOGGED_IN else LoginState.LOGGED_OUT)
    val loginStateFlow: StateFlow<LoginState> = _loginState.asStateFlow()

    fun saveSession(serverUrl: String, token: String, username: String) {
        prefs.edit()
            .putString(KEY_SERVER_URL, serverUrl.trim().removeSuffix("/"))
            .putString(KEY_JWT_TOKEN, token)
            .putString(KEY_USERNAME, username)
            .apply()
        // 只有当 token 不为空时，才认为是真正登录成功
        if (token.isNotEmpty()) {
            _loginState.value = LoginState.LOGGED_IN
        }
    }

    fun getServerUrl(): String {
        return prefs.getString(KEY_SERVER_URL, "") ?: ""
    }

    fun getToken(): String? {
        return prefs.getString(KEY_JWT_TOKEN, null)
    }

    fun getUsername(): String? {
        return prefs.getString(KEY_USERNAME, null)
    }

    fun isLoggedIn(): Boolean {
        return !getToken().isNullOrEmpty()
    }

    fun logout() {
        prefs.edit()
            .remove(KEY_JWT_TOKEN)
            .remove(KEY_USERNAME)
            .apply()
        _loginState.value = LoginState.LOGGED_OUT
    }
}