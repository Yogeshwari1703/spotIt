package com.example.spotit.data.remote.api

import com.example.spotit.data.remote.dto.BackupRequestDto
import com.example.spotit.data.remote.dto.BackupResponseDto
import com.example.spotit.data.remote.dto.DeviceRegistrationRequestDto
import com.example.spotit.data.remote.dto.DeviceRegistrationResponseDto
import com.example.spotit.data.remote.dto.HealthResponseDto
import com.example.spotit.data.remote.dto.RemoteItemDto
import com.example.spotit.data.remote.dto.RemoteLocationDto
import com.example.spotit.data.remote.dto.SyncItemsRequestDto
import com.example.spotit.data.remote.dto.SyncItemsResponseDto
import com.example.spotit.data.remote.dto.SyncLocationsRequestDto
import com.example.spotit.data.remote.dto.SyncLocationsResponseDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface SpotItApiService {
    @GET("api/health")
    suspend fun checkHealth(): Response<HealthResponseDto>

    @POST("api/items/sync")
    suspend fun syncItems(@Body request: SyncItemsRequestDto): Response<SyncItemsResponseDto>

    @GET("api/items")
    suspend fun getItems(): Response<List<RemoteItemDto>>

    @POST("api/locations")
    suspend fun syncLocations(@Body request: SyncLocationsRequestDto): Response<SyncLocationsResponseDto>

    @GET("api/locations")
    suspend fun getLocations(): Response<List<RemoteLocationDto>>

    @POST("api/backup")
    suspend fun uploadBackup(@Body request: BackupRequestDto): Response<BackupResponseDto>

    @POST("api/devices/register")
    suspend fun registerDevice(@Body request: DeviceRegistrationRequestDto): Response<DeviceRegistrationResponseDto>
}
