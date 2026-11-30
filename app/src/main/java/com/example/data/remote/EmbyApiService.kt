package com.example.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.QueryMap
import retrofit2.http.Url

interface EmbyApiService {

    @GET
    suspend fun getPublicSystemInfo(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String
    ): PublicSystemInfoDto

    @POST
    suspend fun authenticateByName(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Body request: AuthRequestDto
    ): AuthResultDto

    @GET
    suspend fun getUsers(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String
    ): List<EmbyUserDto>

    @GET
    suspend fun getUserById(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String
    ): EmbyUserDto

    @GET
    suspend fun getItems(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String,
        @QueryMap query: Map<String, String> = emptyMap()
    ): EmbyItemsResponseDto

    @GET
    suspend fun getLatestItems(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String,
        @QueryMap query: Map<String, String> = emptyMap()
    ): List<EmbyItemDto>

    @GET
    suspend fun getItemDetail(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String
    ): EmbyItemDto

    @POST
    suspend fun markFavorite(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String
    ): UserItemDataDto

    @DELETE
    suspend fun unmarkFavorite(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String
    ): UserItemDataDto

    @POST
    suspend fun getPlaybackInfo(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String,
        @QueryMap query: Map<String, String> = emptyMap()
    ): PlaybackInfoResponseDto

    @POST
    suspend fun reportPlaybackStart(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String,
        @Body body: PlaybackStartDto
    )

    @POST
    suspend fun reportPlaybackProgress(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String,
        @Body body: PlaybackProgressDto
    )

    @POST
    suspend fun reportPlaybackStopped(
        @Url url: String,
        @Header("X-Emby-Authorization") authHeader: String,
        @Header("X-Emby-Token") token: String,
        @Body body: PlaybackStopDto
    )
}
