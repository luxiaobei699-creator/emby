package com.example.data.repository

import android.os.SystemClock
import androidx.media3.common.MimeTypes
import com.example.data.local.PlayerPreferences
import com.example.data.local.PlayerPreferencesStore
import com.example.data.local.ServerDao
import com.example.data.local.ServerEntity
import com.example.data.remote.AuthRequestDto
import com.example.data.remote.EmbyApiService
import com.example.data.remote.EmbyUrlBuilder
import com.example.data.remote.PlaybackProgressDto
import com.example.data.remote.PlaybackStartDto
import com.example.data.remote.PlaybackStopDto
import com.example.domain.model.CastMember
import com.example.domain.model.ExternalSubtitleSpec
import com.example.domain.model.HomeFeedData
import com.example.domain.model.LibraryFilter
import com.example.domain.model.LibrarySort
import com.example.domain.model.MediaDetail
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaLibraryView
import com.example.domain.model.PlaybackPlan
import com.example.domain.model.RecordsFeedData
import com.example.domain.model.ServerTestResult
import com.example.domain.model.toDomain
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import okhttp3.OkHttpClient
import okhttp3.Request
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EmbyRepository @Inject constructor(
    private val api: EmbyApiService,
    private val serverDao: ServerDao,
    val preferencesStore: PlayerPreferencesStore,
    private val okHttpClient: OkHttpClient
) {
    val allServers: Flow<List<ServerEntity>> = serverDao.observeAllServers()
    val activeServer: Flow<ServerEntity?> = serverDao.observeActiveServer()
    val preferences: Flow<PlayerPreferences> = preferencesStore.preferencesFlow

    private suspend fun getDeviceId(): String = preferencesStore.getOrCreateDeviceId()

    suspend fun testServerConnection(rawUrl: String): Result<ServerTestResult> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = EmbyUrlBuilder.normalizeBaseUrl(rawUrl).getOrThrow()
            val deviceId = getDeviceId()
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(deviceId)
            val start = SystemClock.elapsedRealtime()
            val info = api.getPublicSystemInfo(
                url = EmbyUrlBuilder.endpoint(baseUrl, "/System/Info/Public"),
                authHeader = authHeader
            )
            val latency = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
            ServerTestResult(
                normalizedUrl = baseUrl,
                serverName = info.serverName?.takeIf { it.isNotBlank() } ?: "Emby Server",
                version = info.version ?: "Unknown",
                serverId = info.id ?: baseUrl,
                latencyMs = latency
            )
        }
    }

    suspend fun loginWithPassword(
        rawUrl: String,
        customName: String,
        username: String,
        password: String
    ): Result<ServerEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = EmbyUrlBuilder.normalizeBaseUrl(rawUrl).getOrThrow()
            if (username.isBlank()) throw IllegalArgumentException("请输入用户名")

            val deviceId = getDeviceId()
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(deviceId)
            val info = api.getPublicSystemInfo(
                url = EmbyUrlBuilder.endpoint(baseUrl, "/System/Info/Public"),
                authHeader = authHeader
            )
            val authResult = api.authenticateByName(
                url = EmbyUrlBuilder.endpoint(baseUrl, "/Users/AuthenticateByName"),
                authHeader = authHeader,
                request = AuthRequestDto(username = username.trim(), password = password)
            )
            val token = authResult.accessToken?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("服务器未返回有效的 Access Token")
            val user = authResult.user
                ?: throw IllegalStateException("服务器未返回用户信息")

            val entity = ServerEntity(
                name = customName.trim().ifBlank { info.serverName ?: "Emby Server" },
                baseUrl = baseUrl,
                serverId = authResult.serverId ?: info.id ?: baseUrl,
                embyVersion = info.version ?: "Unknown",
                username = user.name.ifBlank { username.trim() },
                userId = user.id,
                accessToken = token,
                isActive = true,
                lastConnectedAt = System.currentTimeMillis()
            )
            val rowId = serverDao.insertAndActivate(entity)
            entity.copy(id = rowId)
        }
    }

    suspend fun loginWithApiToken(
        rawUrl: String,
        customName: String,
        apiToken: String,
        preferredUsername: String = ""
    ): Result<ServerEntity> = withContext(Dispatchers.IO) {
        runCatching {
            val baseUrl = EmbyUrlBuilder.normalizeBaseUrl(rawUrl).getOrThrow()
            val cleanToken = apiToken.trim()
            if (cleanToken.isEmpty()) throw IllegalArgumentException("请输入 API Token")

            val deviceId = getDeviceId()
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(deviceId, cleanToken)
            val info = api.getPublicSystemInfo(
                url = EmbyUrlBuilder.endpoint(baseUrl, "/System/Info/Public"),
                authHeader = authHeader
            )
            val users = api.getUsers(
                url = EmbyUrlBuilder.endpoint(baseUrl, "/Users"),
                authHeader = authHeader,
                token = cleanToken
            )
            val matchedUser = users.firstOrNull {
                preferredUsername.isNotBlank() && it.name.equals(preferredUsername.trim(), ignoreCase = true)
            } ?: users.firstOrNull()
                ?: throw IllegalStateException("Token 验证失败或服务器无可用用户")

            val entity = ServerEntity(
                name = customName.trim().ifBlank { info.serverName ?: "Emby Server" },
                baseUrl = baseUrl,
                serverId = info.id ?: baseUrl,
                embyVersion = info.version ?: "Unknown",
                username = matchedUser.name,
                userId = matchedUser.id,
                accessToken = cleanToken,
                isActive = true,
                lastConnectedAt = System.currentTimeMillis()
            )
            val rowId = serverDao.insertAndActivate(entity)
            entity.copy(id = rowId)
        }
    }

    suspend fun switchServer(serverId: Long) = withContext(Dispatchers.IO) {
        serverDao.switchActiveServer(serverId)
    }

    suspend fun deleteServer(serverId: Long) = withContext(Dispatchers.IO) {
        val currentActive = serverDao.getActiveServer()
        serverDao.deleteById(serverId)
        if (currentActive?.id == serverId) {
            val remaining = serverDao.observeAllServers().first()
            remaining.firstOrNull()?.let { serverDao.switchActiveServer(it.id) }
        }
    }

    suspend fun fetchHomeFeed(server: ServerEntity): Result<HomeFeedData> = withContext(Dispatchers.IO) {
        runCatching {
            val deviceId = getDeviceId()
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(deviceId, server.accessToken)
            val base = server.baseUrl
            val uid = server.userId

            coroutineScope {
                val viewsDeferred = async {
                    api.getItems(
                        url = EmbyUrlBuilder.endpoint(base, "/Users/$uid/Views"),
                        authHeader = authHeader,
                        token = server.accessToken
                    )
                }
                val resumeDeferred = async {
                    runCatching {
                        api.getItems(
                            url = EmbyUrlBuilder.endpoint(base, "/Users/$uid/Items/Resume"),
                            authHeader = authHeader,
                            token = server.accessToken,
                            query = mapOf(
                                "Limit" to "16",
                                "MediaTypes" to "Video",
                                "Fields" to "Overview,Genres,CommunityRating,OfficialRating,RunTimeTicks,ProductionYear,MediaSources,UserData,BackdropImageTags"
                            )
                        )
                    }.getOrNull()
                }
                val latestDeferred = async {
                    runCatching {
                        api.getLatestItems(
                            url = EmbyUrlBuilder.endpoint(base, "/Users/$uid/Items/Latest"),
                            authHeader = authHeader,
                            token = server.accessToken,
                            query = mapOf(
                                "Limit" to "20",
                                "Fields" to "Overview,Genres,CommunityRating,OfficialRating,RunTimeTicks,ProductionYear,MediaSources,UserData,BackdropImageTags"
                            )
                        )
                    }.getOrDefault(emptyList())
                }
                val favoritesDeferred = async {
                    runCatching {
                        api.getItems(
                            url = EmbyUrlBuilder.endpoint(base, "/Users/$uid/Items"),
                            authHeader = authHeader,
                            token = server.accessToken,
                            query = mapOf(
                                "Recursive" to "true",
                                "Filters" to "IsFavorite",
                                "IncludeItemTypes" to "Movie,Series,Episode",
                                "Limit" to "16",
                                "Fields" to "Overview,Genres,CommunityRating,RunTimeTicks,ProductionYear,MediaSources,UserData,BackdropImageTags"
                            )
                        )
                    }.getOrNull()
                }

                val views = viewsDeferred.await().items.map { dto ->
                    val tag = dto.imageTags?.get("Primary")
                    MediaLibraryView(
                        id = dto.id,
                        name = dto.name,
                        collectionType = dto.collectionType ?: "mixed",
                        imageUrl = if (!tag.isNullOrBlank()) {
                            EmbyUrlBuilder.primaryImageUrl(base, dto.id, tag, 640)
                        } else null
                    )
                }
                val resumeItems = resumeDeferred.await()?.items.orEmpty().map { it.toDomain(base) }
                val latestItems = latestDeferred.await().map { it.toDomain(base) }
                val favoriteItems = favoritesDeferred.await()?.items.orEmpty().map { it.toDomain(base) }
                val heroItems = (latestItems.filter { !it.backdropUrl.isNullOrBlank() } + resumeItems)
                    .distinctBy { it.id }
                    .take(6)

                HomeFeedData(
                    server = server,
                    heroItems = heroItems,
                    continueWatching = resumeItems,
                    libraries = views,
                    recentlyAdded = latestItems,
                    favorites = favoriteItems
                )
            }
        }
    }

    suspend fun fetchLibraryViews(server: ServerEntity): Result<List<MediaLibraryView>> = withContext(Dispatchers.IO) {
        runCatching {
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
            api.getItems(
                url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Users/${server.userId}/Views"),
                authHeader = authHeader,
                token = server.accessToken
            ).items.map { dto ->
                val tag = dto.imageTags?.get("Primary")
                MediaLibraryView(
                    id = dto.id,
                    name = dto.name,
                    collectionType = dto.collectionType ?: "mixed",
                    imageUrl = if (!tag.isNullOrBlank()) {
                        EmbyUrlBuilder.primaryImageUrl(server.baseUrl, dto.id, tag, 640)
                    } else null
                )
            }
        }
    }

    suspend fun fetchLibraryPage(
        server: ServerEntity,
        parentId: String?,
        filter: LibraryFilter,
        sort: LibrarySort,
        startIndex: Int,
        limit: Int = 30
    ): Result<Pair<List<MediaItem>, Int>> = withContext(Dispatchers.IO) {
        runCatching {
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
            val query = mutableMapOf(
                "Recursive" to "true",
                "IncludeItemTypes" to "Movie,Series,MusicVideo,Video",
                "SortBy" to sort.sortBy,
                "SortOrder" to sort.sortOrder,
                "StartIndex" to startIndex.toString(),
                "Limit" to limit.toString(),
                "Fields" to "Overview,Genres,CommunityRating,OfficialRating,RunTimeTicks,ProductionYear,MediaSources,UserData,BackdropImageTags"
            )
            if (!parentId.isNullOrBlank()) {
                query["ParentId"] = parentId
            }
            when (filter) {
                LibraryFilter.UNPLAYED -> query["Filters"] = "IsUnplayed"
                LibraryFilter.FAVORITE -> query["Filters"] = "IsFavorite"
                LibraryFilter.ALL -> Unit
            }
            val resp = api.getItems(
                url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Users/${server.userId}/Items"),
                authHeader = authHeader,
                token = server.accessToken,
                query = query
            )
            resp.items.map { it.toDomain(server.baseUrl) } to resp.totalRecordCount
        }
    }

    /** SenPlayer「记录」页：继续观看 + 最近已看 + 收藏（与服务器实时同步）。 */
    suspend fun fetchRecordsFeed(server: ServerEntity): Result<RecordsFeedData> = withContext(Dispatchers.IO) {
        runCatching {
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
            coroutineScope {
                val historyDeferred = async {
                    api.getItems(
                        url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Users/${server.userId}/Items"),
                        authHeader = authHeader,
                        token = server.accessToken,
                        query = mapOf(
                            "Recursive" to "true",
                            "SortBy" to "DatePlayed",
                            "SortOrder" to "Descending",
                            "Filters" to "IsPlayed",
                            "IncludeItemTypes" to "Movie,Episode,Video",
                            "Limit" to "40",
                            "Fields" to "Overview,CommunityRating,RunTimeTicks,ProductionYear,UserData,BackdropImageTags"
                        )
                    )
                }
                val favoriteDeferred = async {
                    api.getItems(
                        url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Users/${server.userId}/Items"),
                        authHeader = authHeader,
                        token = server.accessToken,
                        query = mapOf(
                            "Recursive" to "true",
                            "Filters" to "IsFavorite",
                            "IncludeItemTypes" to "Movie,Series,Episode,Video",
                            "Limit" to "40",
                            "Fields" to "Overview,CommunityRating,RunTimeTicks,ProductionYear,UserData,BackdropImageTags"
                        )
                    )
                }
                val continueDeferred = async {
                    api.getItems(
                        url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Users/${server.userId}/Items/Resume"),
                        authHeader = authHeader,
                        token = server.accessToken,
                        query = mapOf(
                            "Limit" to "20",
                            "Fields" to "Overview,CommunityRating,RunTimeTicks,ProductionYear,UserData,BackdropImageTags"
                        )
                    )
                }
                RecordsFeedData(
                    server = server,
                    history = historyDeferred.await().items.map { it.toDomain(server.baseUrl) },
                    favorites = favoriteDeferred.await().items.map { it.toDomain(server.baseUrl) },
                    continueWatching = continueDeferred.await().items.map { it.toDomain(server.baseUrl) }
                )
            }
        }
    }

    suspend fun searchMedia(
        server: ServerEntity,
        searchTerm: String,
        includeTypes: String = "Movie,Series,Episode"
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            if (searchTerm.isBlank()) return@runCatching emptyList()
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
            val resp = api.getItems(
                url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Users/${server.userId}/Items"),
                authHeader = authHeader,
                token = server.accessToken,
                query = mapOf(
                    "Recursive" to "true",
                    "SearchTerm" to searchTerm.trim(),
                    "IncludeItemTypes" to includeTypes,
                    "Limit" to "40",
                    "Fields" to "Overview,Genres,CommunityRating,OfficialRating,RunTimeTicks,ProductionYear,MediaSources,UserData,BackdropImageTags"
                )
            )
            resp.items.map { it.toDomain(server.baseUrl) }
        }
    }

    suspend fun fetchMediaDetail(server: ServerEntity, itemId: String): Result<MediaDetail> =
        withContext(Dispatchers.IO) {
            runCatching {
                val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
                val base = server.baseUrl
                val dto = api.getItemDetail(
                    url = EmbyUrlBuilder.endpoint(base, "/Users/${server.userId}/Items/$itemId"),
                    authHeader = authHeader,
                    token = server.accessToken
                )
                val item = dto.toDomain(base)
                val sources = dto.mediaSources.orEmpty().map { it.toDomain() }
                val cast = dto.people.orEmpty().take(18).map { person ->
                    CastMember(
                        id = person.id,
                        name = person.name,
                        role = person.role,
                        type = person.type,
                        imageUrl = if (!person.primaryImageTag.isNullOrBlank()) {
                            EmbyUrlBuilder.primaryImageUrl(base, person.id, person.primaryImageTag, 240)
                        } else null
                    )
                }

                var seasons: List<MediaItem> = emptyList()
                var episodes: List<MediaItem> = emptyList()

                if (dto.type.equals("Series", ignoreCase = true)) {
                    seasons = runCatching {
                        api.getItems(
                            url = EmbyUrlBuilder.endpoint(base, "/Shows/$itemId/Seasons"),
                            authHeader = authHeader,
                            token = server.accessToken,
                            query = mapOf("UserId" to server.userId, "Fields" to "UserData,Overview")
                        ).items.map { it.toDomain(base) }
                    }.getOrDefault(emptyList())

                    val firstSeasonId = seasons.firstOrNull()?.id
                    episodes = fetchEpisodes(server, itemId, firstSeasonId).getOrDefault(emptyList())
                }

                MediaDetail(
                    item = item,
                    mediaSources = sources,
                    cast = cast,
                    seasons = seasons,
                    episodes = episodes
                )
            }
        }

    suspend fun fetchEpisodes(
        server: ServerEntity,
        seriesId: String,
        seasonId: String? = null
    ): Result<List<MediaItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
            val query = mutableMapOf(
                "UserId" to server.userId,
                "Fields" to "Overview,RunTimeTicks,MediaSources,UserData,BackdropImageTags"
            )
            if (!seasonId.isNullOrBlank()) {
                query["SeasonId"] = seasonId
            }
            api.getItems(
                url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Shows/$seriesId/Episodes"),
                authHeader = authHeader,
                token = server.accessToken,
                query = query
            ).items.map { it.toDomain(server.baseUrl) }
        }
    }

    suspend fun toggleFavorite(server: ServerEntity, itemId: String, currentlyFavorite: Boolean): Result<Boolean> =
        withContext(Dispatchers.IO) {
            runCatching {
                val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
                val url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Users/${server.userId}/FavoriteItems/$itemId")
                val result = if (currentlyFavorite) {
                    api.unmarkFavorite(url, authHeader, server.accessToken)
                } else {
                    api.markFavorite(url, authHeader, server.accessToken)
                }
                result.isFavorite
            }
        }

    /**
     * 外挂字幕可用性探测：部分 Emby 网关对 Subtitles 端点返回 503，
     * Media3 会因字幕加载失败中断整条播放流，因此仅保留可用的字幕。
     */
    private suspend fun isSubtitleUrlReachable(url: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(url)
                .header("Range", "bytes=0-1")
                .get()
                .build()
            probeClient.newCall(request).execute().use { response ->
                response.code == 200 || response.code == 206
            }
        }.getOrDefault(false)
    }

    // 字幕探测专用客户端：短超时，避免拖慢播放解析
    private val probeClient: OkHttpClient by lazy {
        okHttpClient.newBuilder()
            .callTimeout(java.time.Duration.ofSeconds(4))
            .readTimeout(java.time.Duration.ofSeconds(4))
            .build()
    }

    suspend fun resolvePlaybackPlan(
        server: ServerEntity,
        itemId: String,
        preferredSourceId: String? = null,
        forceTranscode: Boolean? = null
    ): Result<PlaybackPlan> = withContext(Dispatchers.IO) {
        runCatching {
            val deviceId = getDeviceId()
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(deviceId, server.accessToken)
            val prefs = preferencesStore.preferencesFlow.first()
            val base = server.baseUrl

            val itemDto = api.getItemDetail(
                url = EmbyUrlBuilder.endpoint(base, "/Users/${server.userId}/Items/$itemId"),
                authHeader = authHeader,
                token = server.accessToken
            )
            val playbackInfo = runCatching {
                api.getPlaybackInfo(
                    url = EmbyUrlBuilder.endpoint(base, "/Items/$itemId/PlaybackInfo"),
                    authHeader = authHeader,
                    token = server.accessToken,
                    query = mapOf("UserId" to server.userId)
                )
            }.getOrNull()

            val sources = playbackInfo?.mediaSources?.takeIf { it.isNotEmpty() }
                ?: itemDto.mediaSources.orEmpty()
            val chosenSource = sources.firstOrNull { !preferredSourceId.isNullOrBlank() && it.id == preferredSourceId }
                ?: sources.firstOrNull()
            val sourceId = chosenSource?.id?.takeIf { it.isNotBlank() } ?: itemId

            val domainSource = chosenSource?.toDomain()
            val videoStream = domainSource?.videoStreams?.firstOrNull()
            val audioStream = domainSource?.audioStreams?.firstOrNull { it.isDefault }
                ?: domainSource?.audioStreams?.firstOrNull()

            val directUrl = if (!chosenSource?.directStreamUrl.isNullOrBlank()) {
                EmbyUrlBuilder.resolveServerRelativeUrl(base, chosenSource!!.directStreamUrl!!, server.accessToken)
            } else {
                EmbyUrlBuilder.directStreamUrl(
                    baseUrl = base,
                    itemId = itemId,
                    mediaSourceId = sourceId,
                    apiKey = server.accessToken,
                    container = chosenSource?.container
                )
            }

            val transcodeUrl = if (!chosenSource?.transcodingUrl.isNullOrBlank()) {
                EmbyUrlBuilder.resolveServerRelativeUrl(base, chosenSource!!.transcodingUrl!!, server.accessToken)
            } else {
                EmbyUrlBuilder.hlsTranscodeUrl(
                    baseUrl = base,
                    itemId = itemId,
                    mediaSourceId = sourceId,
                    apiKey = server.accessToken,
                    maxBitrateMbps = prefs.maxStreamingBitrateMbps,
                    playSessionId = playbackInfo?.playSessionId
                )
            }

            val externalSubs = domainSource?.subtitleStreams.orEmpty()
                .filter { it.isExternal || it.codec.lowercase(Locale.US) in setOf("srt", "subrip", "vtt", "webvtt", "ass", "ssa") }
                .map { sub ->
                    val format = when (sub.codec.lowercase(Locale.US)) {
                        "ass", "ssa" -> "ass"
                        "srt", "subrip" -> "srt"
                        else -> "vtt"
                    }
                    val mime = when (format) {
                        "ass" -> MimeTypes.TEXT_SSA
                        "srt" -> MimeTypes.APPLICATION_SUBRIP
                        else -> MimeTypes.TEXT_VTT
                    }
                    val subUrl = if (!sub.deliveryUrl.isNullOrBlank()) {
                        EmbyUrlBuilder.resolveServerRelativeUrl(base, sub.deliveryUrl, server.accessToken)
                    } else {
                        EmbyUrlBuilder.subtitleStreamUrl(base, itemId, sourceId, sub.index, server.accessToken, format)
                    }
                    ExternalSubtitleSpec(
                        streamIndex = sub.index,
                        label = sub.displayTitle,
                        language = sub.language,
                        url = subUrl,
                        mimeType = mime,
                        isDefault = sub.isDefault
                    )
                }

            val resolution = when {
                (videoStream?.width ?: 0) >= 3800 || (videoStream?.height ?: 0) >= 2100 -> "4K"
                (videoStream?.width ?: 0) >= 2500 -> "2K"
                (videoStream?.height ?: 0) >= 1000 -> "1080p"
                (videoStream?.height ?: 0) >= 700 -> "720p"
                videoStream?.height != null -> "${videoStream.height}p"
                else -> "HD"
            }

            val rangeRaw = (videoStream?.videoRangeType ?: videoStream?.videoRange ?: "").uppercase(Locale.US)
            val hdrBadge = when {
                rangeRaw.contains("DOVI") || rangeRaw.contains("DOLBY") -> "Dolby Vision"
                rangeRaw.contains("HDR10PLUS") || rangeRaw.contains("HDR10+") -> "HDR10+"
                rangeRaw.contains("HDR") -> "HDR10"
                rangeRaw.contains("HLG") -> "HLG"
                else -> null
            }

            val reachableSubs = coroutineScope {
                externalSubs.map { spec -> async { spec to isSubtitleUrlReachable(spec.url) } }
                    .awaitAll()
                    .filter { (_, ok) -> ok }
                    .map { (spec, _) -> spec }
            }

            val item = itemDto.toDomain(base)

            // Look up next episode if current item is an Episode
            var nextEpisodeId: String? = null
            var nextEpisodeTitle: String? = null
            if (itemDto.type.equals("Episode", true) && !itemDto.seriesId.isNullOrBlank()) {
                val seasonEpisodes = fetchEpisodes(server, itemDto.seriesId).getOrDefault(emptyList())
                val currentIdx = seasonEpisodes.indexOfFirst { it.id == itemId }
                if (currentIdx >= 0 && currentIdx + 1 < seasonEpisodes.size) {
                    val nextEp = seasonEpisodes[currentIdx + 1]
                    nextEpisodeId = nextEp.id
                    nextEpisodeTitle = nextEp.name
                }
            }

            PlaybackPlan(
                itemId = itemId,
                title = item.name,
                subtitle = item.subtitleLine,
                mediaSourceId = sourceId,
                playSessionId = playbackInfo?.playSessionId,
                directUrl = directUrl,
                transcodeUrl = transcodeUrl,
                startPositionMs = item.playbackPositionMs,
                durationMs = item.runTimeMs,
                useTranscodeInitially = forceTranscode ?: !prefs.preferDirectPlay,
                container = domainSource?.container ?: "STREAM",
                videoCodec = videoStream?.codec ?: "AUTO",
                audioCodec = audioStream?.codec ?: "AUTO",
                resolutionLabel = resolution,
                hdrBadge = hdrBadge,
                bitrateBps = domainSource?.bitrateBps ?: 0L,
                externalSubtitles = reachableSubs,
                serverStreams = domainSource?.streams ?: emptyList(),
                nextEpisodeId = nextEpisodeId,
                nextEpisodeTitle = nextEpisodeTitle
            )
        }
    }

    suspend fun reportPlaybackStart(
        server: ServerEntity,
        plan: PlaybackPlan,
        positionMs: Long,
        isTranscode: Boolean
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
            api.reportPlaybackStart(
                url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Sessions/Playing"),
                authHeader = authHeader,
                token = server.accessToken,
                body = PlaybackStartDto(
                    itemId = plan.itemId,
                    mediaSourceId = plan.mediaSourceId,
                    playSessionId = plan.playSessionId,
                    playMethod = if (isTranscode) "Transcode" else "DirectStream",
                    positionTicks = positionMs * 10_000L
                )
            )
        }
    }

    suspend fun reportPlaybackProgress(
        server: ServerEntity,
        plan: PlaybackPlan,
        positionMs: Long,
        isPaused: Boolean,
        isTranscode: Boolean
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
            api.reportPlaybackProgress(
                url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Sessions/Playing/Progress"),
                authHeader = authHeader,
                token = server.accessToken,
                body = PlaybackProgressDto(
                    itemId = plan.itemId,
                    mediaSourceId = plan.mediaSourceId,
                    playSessionId = plan.playSessionId,
                    positionTicks = positionMs * 10_000L,
                    isPaused = isPaused,
                    playMethod = if (isTranscode) "Transcode" else "DirectStream"
                )
            )
        }
    }

    suspend fun reportPlaybackStopped(
        server: ServerEntity,
        plan: PlaybackPlan,
        positionMs: Long
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val authHeader = EmbyUrlBuilder.buildAuthorizationHeader(getDeviceId(), server.accessToken)
            api.reportPlaybackStopped(
                url = EmbyUrlBuilder.endpoint(server.baseUrl, "/Sessions/Playing/Stopped"),
                authHeader = authHeader,
                token = server.accessToken,
                body = PlaybackStopDto(
                    itemId = plan.itemId,
                    mediaSourceId = plan.mediaSourceId,
                    playSessionId = plan.playSessionId,
                    positionTicks = positionMs * 10_000L
                )
            )
        }
    }
}
