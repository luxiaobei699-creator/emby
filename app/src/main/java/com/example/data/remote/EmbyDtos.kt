package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PublicSystemInfoDto(
    @Json(name = "ServerName") val serverName: String? = null,
    @Json(name = "Version") val version: String? = null,
    @Json(name = "Id") val id: String? = null,
    @Json(name = "LocalAddress") val localAddress: String? = null,
    @Json(name = "WanAddress") val wanAddress: String? = null
)

@JsonClass(generateAdapter = true)
data class AuthRequestDto(
    @Json(name = "Username") val username: String,
    @Json(name = "Pw") val password: String
)

@JsonClass(generateAdapter = true)
data class AuthResultDto(
    @Json(name = "User") val user: EmbyUserDto? = null,
    @Json(name = "AccessToken") val accessToken: String? = null,
    @Json(name = "ServerId") val serverId: String? = null
)

@JsonClass(generateAdapter = true)
data class EmbyUserDto(
    @Json(name = "Id") val id: String = "",
    @Json(name = "Name") val name: String = "",
    @Json(name = "ServerId") val serverId: String? = null,
    @Json(name = "PrimaryImageTag") val primaryImageTag: String? = null
)

@JsonClass(generateAdapter = true)
data class EmbyItemsResponseDto(
    @Json(name = "Items") val items: List<EmbyItemDto> = emptyList(),
    @Json(name = "TotalRecordCount") val totalRecordCount: Int = 0
)

@JsonClass(generateAdapter = true)
data class EmbyItemDto(
    @Json(name = "Id") val id: String = "",
    @Json(name = "Name") val name: String = "",
    @Json(name = "OriginalTitle") val originalTitle: String? = null,
    @Json(name = "Type") val type: String = "",
    @Json(name = "CollectionType") val collectionType: String? = null,
    @Json(name = "Overview") val overview: String? = null,
    @Json(name = "ProductionYear") val productionYear: Int? = null,
    @Json(name = "CommunityRating") val communityRating: Double? = null,
    @Json(name = "OfficialRating") val officialRating: String? = null,
    @Json(name = "RunTimeTicks") val runTimeTicks: Long? = null,
    @Json(name = "Genres") val genres: List<String>? = null,
    @Json(name = "SeriesName") val seriesName: String? = null,
    @Json(name = "SeriesId") val seriesId: String? = null,
    @Json(name = "SeasonName") val seasonName: String? = null,
    @Json(name = "ParentIndexNumber") val parentIndexNumber: Int? = null,
    @Json(name = "IndexNumber") val indexNumber: Int? = null,
    @Json(name = "ImageTags") val imageTags: Map<String, String>? = null,
    @Json(name = "BackdropImageTags") val backdropImageTags: List<String>? = null,
    @Json(name = "ParentBackdropItemId") val parentBackdropItemId: String? = null,
    @Json(name = "ParentBackdropImageTags") val parentBackdropImageTags: List<String>? = null,
    @Json(name = "SeriesPrimaryImageTag") val seriesPrimaryImageTag: String? = null,
    @Json(name = "UserData") val userData: UserItemDataDto? = null,
    @Json(name = "MediaSources") val mediaSources: List<MediaSourceDto>? = null,
    @Json(name = "People") val people: List<PersonDto>? = null,
    @Json(name = "Container") val container: String? = null,
)

@JsonClass(generateAdapter = true)
data class UserItemDataDto(
    @Json(name = "PlaybackPositionTicks") val playbackPositionTicks: Long = 0L,
    @Json(name = "PlayCount") val playCount: Int = 0,
    @Json(name = "IsFavorite") val isFavorite: Boolean = false,
    @Json(name = "Played") val played: Boolean = false,
    @Json(name = "PlayedPercentage") val playedPercentage: Double? = null,
    @Json(name = "UnplayedItemCount") val unplayedItemCount: Int? = null
)

@JsonClass(generateAdapter = true)
data class MediaSourceDto(
    @Json(name = "Id") val id: String = "",
    @Json(name = "Name") val name: String? = null,
    @Json(name = "Container") val container: String? = null,
    @Json(name = "Size") val size: Long? = null,
    @Json(name = "Bitrate") val bitrate: Long? = null,
    @Json(name = "RunTimeTicks") val runTimeTicks: Long? = null,
    @Json(name = "SupportsDirectPlay") val supportsDirectPlay: Boolean = true,
    @Json(name = "SupportsDirectStream") val supportsDirectStream: Boolean = true,
    @Json(name = "SupportsTranscoding") val supportsTranscoding: Boolean = true,
    @Json(name = "DirectStreamUrl") val directStreamUrl: String? = null,
    @Json(name = "TranscodingUrl") val transcodingUrl: String? = null,
    @Json(name = "MediaStreams") val mediaStreams: List<MediaStreamDto>? = null
)

@JsonClass(generateAdapter = true)
data class MediaStreamDto(
    @Json(name = "Index") val index: Int = 0,
    @Json(name = "Type") val type: String = "",
    @Json(name = "Codec") val codec: String? = null,
    @Json(name = "Language") val language: String? = null,
    @Json(name = "DisplayTitle") val displayTitle: String? = null,
    @Json(name = "Title") val title: String? = null,
    @Json(name = "Width") val width: Int? = null,
    @Json(name = "Height") val height: Int? = null,
    @Json(name = "BitRate") val bitRate: Long? = null,
    @Json(name = "BitDepth") val bitDepth: Int? = null,
    @Json(name = "Channels") val channels: Int? = null,
    @Json(name = "ChannelLayout") val channelLayout: String? = null,
    @Json(name = "VideoRange") val videoRange: String? = null,
    @Json(name = "VideoRangeType") val videoRangeType: String? = null,
    @Json(name = "Profile") val profile: String? = null,
    @Json(name = "AverageFrameRate") val averageFrameRate: Double? = null,
    @Json(name = "IsDefault") val isDefault: Boolean = false,
    @Json(name = "IsForced") val isForced: Boolean = false,
    @Json(name = "IsExternal") val isExternal: Boolean = false,
    @Json(name = "DeliveryUrl") val deliveryUrl: String? = null,
    @Json(name = "SupportsExternalStream") val supportsExternalStream: Boolean = false
)

@JsonClass(generateAdapter = true)
data class PersonDto(
    @Json(name = "Id") val id: String = "",
    @Json(name = "Name") val name: String = "",
    @Json(name = "Role") val role: String? = null,
    @Json(name = "Type") val type: String? = null,
    @Json(name = "PrimaryImageTag") val primaryImageTag: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaybackInfoResponseDto(
    @Json(name = "MediaSources") val mediaSources: List<MediaSourceDto> = emptyList(),
    @Json(name = "PlaySessionId") val playSessionId: String? = null
)

@JsonClass(generateAdapter = true)
data class PlaybackStartDto(
    @Json(name = "ItemId") val itemId: String,
    @Json(name = "MediaSourceId") val mediaSourceId: String? = null,
    @Json(name = "PlaySessionId") val playSessionId: String? = null,
    @Json(name = "CanSeek") val canSeek: Boolean = true,
    @Json(name = "PlayMethod") val playMethod: String = "DirectStream",
    @Json(name = "PositionTicks") val positionTicks: Long = 0L
)

@JsonClass(generateAdapter = true)
data class PlaybackProgressDto(
    @Json(name = "ItemId") val itemId: String,
    @Json(name = "MediaSourceId") val mediaSourceId: String? = null,
    @Json(name = "PlaySessionId") val playSessionId: String? = null,
    @Json(name = "PositionTicks") val positionTicks: Long,
    @Json(name = "IsPaused") val isPaused: Boolean,
    @Json(name = "PlayMethod") val playMethod: String = "DirectStream"
)

@JsonClass(generateAdapter = true)
data class PlaybackStopDto(
    @Json(name = "ItemId") val itemId: String,
    @Json(name = "MediaSourceId") val mediaSourceId: String? = null,
    @Json(name = "PlaySessionId") val playSessionId: String? = null,
    @Json(name = "PositionTicks") val positionTicks: Long
)
