package github.oftx.cameracontroller.data.repository

import com.google.gson.Gson
import github.oftx.cameracontroller.data.dto.AuthRequestDto
import github.oftx.cameracontroller.data.dto.AuthResponseDto
import github.oftx.cameracontroller.data.dto.ErrorResponseDto
import github.oftx.cameracontroller.data.dto.RegisterRequestDto
import github.oftx.cameracontroller.data.local.SessionManager
import github.oftx.cameracontroller.data.remote.ApiService
import github.oftx.cameracontroller.util.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Provider

class AuthRepository @Inject constructor(
    private val apiServiceProvider: Provider<ApiService>,
    private val sessionManager: SessionManager,
    private val gson: Gson
) {
    private val apiService get() = apiServiceProvider.get()

    fun login(serverUrl: String, request: AuthRequestDto): Flow<Resource<AuthResponseDto>> = flow {
        emit(Resource.Loading())
        try {
            sessionManager.saveSession(serverUrl, "", request.username)

            val response = apiService.login(request)
            if (response.isSuccessful && response.body() != null) {
                val token = response.body()!!.token
                sessionManager.saveSession(serverUrl, token, request.username)
                emit(Resource.Success(response.body()!!))
            } else {
                val errorMsg = parseError(response.errorBody()?.string())
                emit(Resource.Error(errorMsg))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "An unknown error occurred"))
        }
    }

    fun register(serverUrl: String, request: RegisterRequestDto): Flow<Resource<AuthResponseDto>> = flow {
        emit(Resource.Loading())
        try {
            sessionManager.saveSession(serverUrl, "", request.username)
            val response = apiService.register(request)
            if (response.isSuccessful && response.body() != null) {
                val token = response.body()!!.token
                sessionManager.saveSession(serverUrl, token, request.username)
                emit(Resource.Success(response.body()!!))
            } else {
                val errorMsg = parseError(response.errorBody()?.string())
                emit(Resource.Error(errorMsg))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "An unknown error occurred"))
        }
    }

    fun logout() {
        sessionManager.logout()
    }

    private fun parseError(errorBody: String?): String {
        if (errorBody == null) return "Unknown error"
        return try {
            val errorResponse = gson.fromJson(errorBody, ErrorResponseDto::class.java)
            errorResponse.message ?: "An unknown error occurred."
        } catch (e: Exception) {
            "Failed to parse error response."
        }
    }
}
