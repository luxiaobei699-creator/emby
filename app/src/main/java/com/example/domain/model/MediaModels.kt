package com.example.domain.model

import com.example.data.local.ServerEntity
import com.example.data.remote.EmbyItemDto
import com.example.data.remote.EmbyUrlBuilder
import com.example.data.remote.MediaSourceDto
import com.example.data.remote.MediaStreamDto
import java.util.Locale

data class ServerTestResult(
    val normalizedUrl: String,
    val serverName: String,
    val version: String,
    val serverId: String,
    val latencyMs: Long
)

data class MediaLibraryView(
    val id: String,
    val name: String,
    val collectionType: String,
    val imageUrl: String?
)

data class MediaItem(
    val id: String,
    val name: String,
    val originalTitle: String?,
    val type: String,
    val year: Int?,
    val rating: Double?,
    val officialRating: String?,
    val overview: String?,
    val runTimeMs: Long,
    val playbackPositionMs: Long,
    val playedPercentage: Float,
    val isFavorite: Boolean,
    val isPlayed: Boolean,
    val seriesName: String?,
    val seriesId: String?,
    val seasonNumber: Int?,
    val episodeNumber: Int?,
    val posterUrl: String?,
    val backdropUrl: String?,
    val genres: List<String>,
    val videoBadges: List<String>,
) {
    val subtitleLine: String
        get() = buildList {
            if (!seriesName.isNullOrBlank()) add(seriesName)
            if (seasonNumber != null && episodeNumber != null) {
                add(String.format(Locale.US, "S%02dE%02d", seasonNumber, episodeNumber))
            }
            if (year != null && seriesName.isNullOrBlank()) add(year.toString())
            if (runTimeMs > 0L) add(formatDurationShort(runTimeMs))
        }.joinToString(" · ")
}

data class MediaStreamInfo(
    val index: Int,
    val type: String,
    val codec: String,
    val language: String?,
    val displayTitle: String,
    val width: Int?,
    val height: Int?,
    val bitRate: Long?,
    val bitDepth: Int?,
    val channels: Int?,
    val channelLayout: String?,
    val videoRange: String?,
    val videoRangeType: String?,
    val frameRate: Double?,
    val isDefault: Boolean,
    val isForced: Boolean,
    val isExternal: Boolean,
    val deliveryUrl: String?
)

data class MediaSourceInfo(
    val id: String,
    val name: String,
    val container: String,
    val sizeBytes: Long,
    val bitrateBps: Long,
    val runTimeMs: Long,
    val supportsDirectPlay: Boolean,
    val supportsTranscoding: Boolean,
    val directStreamUrl: String?,
    val transcodingUrl: String?,
    val streams: List<MediaStreamInfo>
) {
    val videoStreams: List<MediaStreamInfo> get() = streams.filter { it.type.equals("Video", true) }
    val audioStreams: List<MediaStreamInfo> get() = streams.filter { it.type.equals("Audio", true) }
    val subtitleStreams: List<MediaStreamInfo> get() = streams.filter { it.type.equals("Subtitle", true) }
}

data class CastMember(
    val id: String,
    val name: String,
    val role: String?,
    val type: String?,
    val imageUrl: String?
)

data class MediaDetail(
    val item: MediaItem,
    val mediaSources: List<MediaSourceInfo>,
    val cast: List<CastMember>,
    val seasons: List<MediaItem> = emptyList(),
    val episodes: List<MediaItem> = emptyList()
)

data class ExternalSubtitleSpec(
    val streamIndex: Int,
    val label: String,
    val language: String?,
    val url: String,
    val mimeType: String,
    val isDefault: Boolean
)

data class PlaybackPlan(
    val itemId: String,
    val title: String,
    val subtitle: String,
    val mediaSourceId: String,
    val playSessionId: String?,
    val directUrl: String,
    val transcodeUrl: String,
    val startPositionMs: Long,
    val durationMs: Long,
    val useTranscodeInitially: Boolean,
    val container: String,
    val videoCodec: String,
    val audioCodec: String,
    val resolutionLabel: String,
    val hdrBadge: String?,
    val bitrateBps: Long,
    val externalSubtitles: List<ExternalSubtitleSpec>,
    val serverStreams: List<MediaStreamInfo>,
    val nextEpisodeId: String? = null,
    val nextEpisodeTitle: String? = null
)

data class HomeFeedData(
    val server: ServerEntity,
    val heroItems: List<MediaItem>,
    val continueWatching: List<MediaItem>,
    val libraries: List<MediaLibraryView>,
    val recentlyAdded: List<MediaItem>,
    val favorites: List<MediaItem>
)

enum class LibraryFilter(val label: String) {
    ALL("全部"),
    UNPLAYED("未观看"),
    FAVORITE("已收藏")
}

enum class LibrarySort(val label: String, val sortBy: String, val sortOrder: String) {
    DATE_ADDED("最近添加", "DateCreated,SortName", "Descending"),
    RATING("评分最高", "CommunityRating,SortName", "Descending"),
    RELEASE_YEAR("发行年份", "ProductionYear,PremiereDate,SortName", "Descending"),
    TITLE_ASC("名称 A-Z", "SortName", "Ascending")
}

fun EmbyItemDto.toDomain(baseUrl: String): MediaItem {
    val runtimeMs = (runTimeTicks ?: 0L) / 10_000L
    val posMs = (userData?.playbackPositionTicks ?: 0L) / 10_000L
    val pct = when {
        userData?.playedPercentage != null -> (userData.playedPercentage / 100.0).toFloat().coerceIn(0f, 1f)
        runtimeMs > 0L && posMs > 0L -> (posMs.toFloat() / runtimeMs.toFloat()).coerceIn(0f, 1f)
        else -> 0f
    }

    val primaryTag = imageTags?.get("Primary")
    val posterUrl = when {
        !primaryTag.isNullOrBlank() -> EmbyUrlBuilder.primaryImageUrl(baseUrl, id, primaryTag, 480)
        !seriesId.isNullOrBlank() && !seriesPrimaryImageTag.isNullOrBlank() ->
            EmbyUrlBuilder.primaryImageUrl(baseUrl, seriesId, seriesPrimaryImageTag, 480)
        else -> null
    }

    val backdropUrl = when {
        !backdropImageTags.isNullOrEmpty() ->
            EmbyUrlBuilder.backdropImageUrl(baseUrl, id, backdropImageTags.first(), 1280)
        !parentBackdropItemId.isNullOrBlank() && !parentBackdropImageTags.isNullOrEmpty() ->
            EmbyUrlBuilder.backdropImageUrl(baseUrl, parentBackdropItemId, parentBackdropImageTags.first(), 1280)
        !primaryTag.isNullOrBlank() ->
            EmbyUrlBuilder.primaryImageUrl(baseUrl, id, primaryTag, 960)
        else -> null
    }

    val badges = extractVideoBadges(mediaSources?.firstOrNull())

    return MediaItem(
        id = id,
        name = name.ifBlank { "未命名媒体" },
        originalTitle = originalTitle?.takeIf { it.isNotBlank() && it != name },
        type = type,
        year = productionYear,
        rating = communityRating,
        officialRating = officialRating,
        overview = overview,
        runTimeMs = runtimeMs,
        playbackPositionMs = posMs,
        playedPercentage = pct,
        isFavorite = userData?.isFavorite ?: false,
        isPlayed = userData?.played ?: false,
        seriesName = seriesName,
        seriesId = seriesId,
        seasonNumber = parentIndexNumber,
        episodeNumber = indexNumber,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        genres = genres ?: emptyList(),
        videoBadges = badges
    )
}

fun MediaSourceDto.toDomain(): MediaSourceInfo {
    val domainStreams = (mediaStreams ?: emptyList()).map { it.toDomain() }
    return MediaSourceInfo(
        id = id,
        name = name ?: container?.uppercase(Locale.US) ?: "默认源",
        container = container?.uppercase(Locale.US) ?: "UNKNOWN",
        sizeBytes = size ?: 0L,
        bitrateBps = bitrate ?: 0L,
        runTimeMs = (runTimeTicks ?: 0L) / 10_000L,
        supportsDirectPlay = supportsDirectPlay,
        supportsTranscoding = supportsTranscoding,
        directStreamUrl = directStreamUrl,
        transcodingUrl = transcodingUrl,
        streams = domainStreams
    )
}

fun MediaStreamDto.toDomain(): MediaStreamInfo {
    val cleanTitle = displayTitle?.takeIf { it.isNotBlank() }
        ?: title?.takeIf { it.isNotBlank() }
        ?: listOfNotNull(
            language?.uppercase(Locale.US),
            codec?.uppercase(Locale.US),
            channelLayout
        ).joinToString(" · ").ifBlank { "轨道 #$index" }

    return MediaStreamInfo(
        index = index,
        type = type,
        codec = codec?.uppercase(Locale.US) ?: "UNKNOWN",
        language = language,
        displayTitle = cleanTitle,
        width = width,
        height = height,
        bitRate = bitRate,
        bitDepth = bitDepth,
        channels = channels,
        channelLayout = channelLayout,
        videoRange = videoRange,
        videoRangeType = videoRangeType,
        frameRate = averageFrameRate,
        isDefault = isDefault,
        isForced = isForced,
        isExternal = isExternal,
        deliveryUrl = deliveryUrl
    )
}

fun extractVideoBadges(source: MediaSourceDto?): List<String> {
    if (source == null) return emptyList()
    val streams = source.mediaStreams.orEmpty()
    val video = streams.firstOrNull { it.type.equals("Video", true) }
    val audio = streams.firstOrNull { it.type.equals("Audio", true) && it.isDefault }
        ?: streams.firstOrNull { it.type.equals("Audio", true) }

    return buildList {
        val width = video?.width ?: 0
        val height = video?.height ?: 0
        when {
            width >= 3800 || height >= 2100 -> add("4K UHD")
            width >= 2500 || height >= 1400 -> add("2K")
            width >= 1900 || height >= 1000 -> add("1080p")
            width >= 1200 || height >= 700 -> add("720p")
        }
        val rangeType = video?.videoRangeType?.uppercase(Locale.US)
            ?: video?.videoRange?.uppercase(Locale.US)
            ?: ""
        when {
            rangeType.contains("DOVI") || rangeType.contains("DOLBY") -> add("Dolby Vision")
            rangeType.contains("HDR10PLUS") || rangeType.contains("HDR10+") -> add("HDR10+")
            rangeType.contains("HDR") -> add("HDR10")
            rangeType.contains("HLG") -> add("HLG")
        }
        video?.codec?.uppercase(Locale.US)?.let { codec ->
            when {
                codec.contains("HEVC") || codec.contains("H265") -> add("HEVC")
                codec.contains("AV1") -> add("AV1")
                codec.contains("H264") || codec.contains("AVC") -> add("H.264")
                codec.contains("VP9") -> add("VP9")
                else -> add(codec)
            }
        }
        if ((video?.bitDepth ?: 8) >= 10) add("10-bit")
        audio?.codec?.uppercase(Locale.US)?.let { codec ->
            val ch = audio.channelLayout ?: when (audio.channels) {
                8 -> "7.1"
                6 -> "5.1"
                2 -> "2.0"
                else -> null
            }
            val label = listOfNotNull(codec, ch).joinToString(" ")
            if (label.isNotBlank()) add(label)
        }
    }
}

fun formatDurationShort(ms: Long): String {
    if (ms <= 0L) return ""
    val totalMinutes = ms / 60_000L
    val hours = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
}

fun formatTimestamp(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalSec = clamped / 1000L
    val hours = totalSec / 3600L
    val minutes = (totalSec % 3600L) / 60L
    val seconds = totalSec % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "未知大小"
    val gb = bytes / (1024.0 * 1024.0 * 1024.0)
    return if (gb >= 1.0) {
        String.format(Locale.US, "%.2f GB", gb)
    } else {
        val mb = bytes / (1024.0 * 1024.0)
        String.format(Locale.US, "%.1f MB", mb)
    }
}

fun formatBitrate(bps: Long): String {
    if (bps <= 0L) return "未知码率"
    val mbps = bps / 1_000_000.0
    return if (mbps >= 1.0) {
        String.format(Locale.US, "%.1f Mbps", mbps)
    } else {
        String.format(Locale.US, "%d kbps", bps / 1000L)
    }
}

/** SenPlayer「记录」页数据源：继续观看 + 最近已看 + 收藏。 */
data class RecordsFeedData(
    val server: ServerEntity,
    val continueWatching: List<MediaItem>,
    val history: List<MediaItem>,
    val favorites: List<MediaItem>
)
