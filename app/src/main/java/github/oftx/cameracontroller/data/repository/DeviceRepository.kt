package github.oftx.cameracontroller.data.repository

import github.oftx.cameracontroller.data.dto.DeviceDto
import github.oftx.cameracontroller.data.dto.PhotoDto
import github.oftx.cameracontroller.data.local.SessionManager
import github.oftx.cameracontroller.data.remote.ApiService
import github.oftx.cameracontroller.util.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Provider

class DeviceRepository @Inject constructor(
    private val apiServiceProvider: Provider<ApiService>,
    private val sessionManager: SessionManager
) {
    private val apiService get() = apiServiceProvider.get()

    fun getDevices(): Flow<Resource<List<DeviceDto>>> = flow {
        emit(Resource.Loading())
        val token = sessionManager.getToken()
        if (token == null) {
            emit(Resource.Error("Not logged in"))
            return@flow
        }

        try {
            val response = apiService.getDevices("Bearer $token")
            if (response.isSuccessful && response.body() != null) {
                emit(Resource.Success(response.body()!!))
            } else {
                emit(Resource.Error("Failed to fetch devices: ${response.code()}"))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "An unknown error occurred"))
        }
    }

    fun getLatestPhoto(deviceId: String): Flow<Resource<PhotoDto>> = flow {
        emit(Resource.Loading())
        val token = sessionManager.getToken()
        if (token == null) {
            emit(Resource.Error("Not logged in"))
            return@flow
        }

        try {
            val response = apiService.getPhotos("Bearer $token", deviceId, 0, 1)
            if (response.isSuccessful && response.body() != null) {
                val photo = response.body()!!.content.firstOrNull()
                if (photo != null) {
                    emit(Resource.Success(photo))
                } else {
                    emit(Resource.Error("No photos found for this device."))
                }
            } else {
                emit(Resource.Error("Failed to fetch photo: ${response.code()}"))
            }
        } catch (e: Exception) {
            emit(Resource.Error(e.localizedMessage ?: "An unknown error occurred"))
        }
    }
}
