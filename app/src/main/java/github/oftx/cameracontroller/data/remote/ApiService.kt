package github.oftx.cameracontroller.data.remote

import github.oftx.cameracontroller.data.dto.AuthRequestDto
import github.oftx.cameracontroller.data.dto.AuthResponseDto
import github.oftx.cameracontroller.data.dto.DeviceDto
import github.oftx.cameracontroller.data.dto.Page
import github.oftx.cameracontroller.data.dto.PhotoDto
import github.oftx.cameracontroller.data.dto.RegisterRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {
    @POST("/api/auth/login")
    suspend fun login(@Body request: AuthRequestDto): Response<AuthResponseDto>

    @POST("/api/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): Response<AuthResponseDto>

    @GET("/api/v1/devices")
    suspend fun getDevices(@Header("Authorization") token: String): Response<List<DeviceDto>>

    @GET("/api/v1/photos/{deviceId}")
    suspend fun getPhotos(
        @Header("Authorization") token: String,
        @Path("deviceId") deviceId: String,
        @Query("page") page: Int,
        @Query("size") size: Int,
        @Query("sort") sort: String = "capturedAt,desc"
    ): Response<Page<PhotoDto>>
}
