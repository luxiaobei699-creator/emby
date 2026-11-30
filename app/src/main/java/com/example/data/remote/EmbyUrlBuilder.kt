package com.example.data.remote

import android.net.Uri

object EmbyUrlBuilder {

    /**
     * Normalizes and strictly validates user-entered Emby server URLs.
     * Only http:// and https:// schemes are permitted.
     */
    fun normalizeBaseUrl(rawInput: String): Result<String> {
        val trimmed = rawInput.trim().trimEnd('/')
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("请输入服务器地址"))
        }
        val withScheme = if (trimmed.contains("://")) trimmed else "http://$trimmed"
        val parsed = runCatching { Uri.parse(withScheme) }.getOrNull()
            ?: return Result.failure(IllegalArgumentException("服务器地址格式无效"))

        val scheme = parsed.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") {
            return Result.failure(IllegalArgumentException("仅支持 HTTP 或 HTTPS 协议"))
        }
        if (parsed.host.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("服务器域名或 IP 地址不能为空"))
        }
        return Result.success(withScheme.trimEnd('/'))
    }

    /**
     * EmbyFlow 与所有服务器通信时使用统一的 Hills 客户端身份；
     * Token 单独通过 X-Emby-Token 传递（与 Hills 行为一致）。
     */
    fun buildAuthorizationHeader(deviceId: String, token: String? = null): String {
        return HillsClientIdentity.authorizationHeader(deviceId)
    }

    fun endpoint(baseUrl: String, path: String): String {
        val cleanBase = baseUrl.trimEnd('/')
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "$cleanBase$cleanPath"
    }

    fun primaryImageUrl(
        baseUrl: String,
        itemId: String,
        tag: String? = null,
        maxWidth: Int = 480
    ): String {
        val query = buildString {
            append("?maxWidth=$maxWidth&quality=88")
            if (!tag.isNullOrBlank()) append("&tag=$tag")
        }
        return "${baseUrl.trimEnd('/')}/Items/$itemId/Images/Primary$query"
    }

    fun backdropImageUrl(
        baseUrl: String,
        itemId: String,
        tag: String? = null,
        maxWidth: Int = 1280
    ): String {
        val query = buildString {
            append("?maxWidth=$maxWidth&quality=85")
            if (!tag.isNullOrBlank()) append("&tag=$tag")
        }
        return "${baseUrl.trimEnd('/')}/Items/$itemId/Images/Backdrop/0$query"
    }

    fun directStreamUrl(
        baseUrl: String,
        itemId: String,
        mediaSourceId: String,
        apiKey: String,
        container: String? = null
    ): String {
        val ext = container?.lowercase()?.takeIf { it.matches(Regex("^[a-z0-9]{2,5}$")) }
        val suffix = if (ext != null) ".$ext" else ""
        return "${baseUrl.trimEnd('/')}/Videos/$itemId/stream$suffix" +
            "?Static=true&MediaSourceId=${Uri.encode(mediaSourceId)}&api_key=${Uri.encode(apiKey)}"
    }

    fun hlsTranscodeUrl(
        baseUrl: String,
        itemId: String,
        mediaSourceId: String,
        apiKey: String,
        maxBitrateMbps: Int,
        playSessionId: String? = null,
        audioStreamIndex: Int? = null,
        subtitleStreamIndex: Int? = null
    ): String {
        val maxBitrateBps = maxBitrateMbps.coerceIn(2, 200) * 1_000_000L
        return buildString {
            append("${baseUrl.trimEnd('/')}/Videos/$itemId/master.m3u8")
            append("?MediaSourceId=${Uri.encode(mediaSourceId)}")
            append("&api_key=${Uri.encode(apiKey)}")
            append("&VideoCodec=h264&AudioCodec=aac")
            append("&MaxStreamingBitrate=$maxBitrateBps")
            append("&TranscodingMaxAudioChannels=6")
            if (!playSessionId.isNullOrBlank()) {
                append("&PlaySessionId=${Uri.encode(playSessionId)}")
            }
            if (audioStreamIndex != null) {
                append("&AudioStreamIndex=$audioStreamIndex")
            }
            if (subtitleStreamIndex != null) {
                append("&SubtitleStreamIndex=$subtitleStreamIndex")
            }
        }
    }

    fun subtitleStreamUrl(
        baseUrl: String,
        itemId: String,
        mediaSourceId: String,
        streamIndex: Int,
        apiKey: String,
        format: String = "vtt"
    ): String {
        val cleanFormat = when (format.lowercase()) {
            "srt", "subrip" -> "srt"
            "ass", "ssa" -> "ass"
            else -> "vtt"
        }
        return "${baseUrl.trimEnd('/')}/Videos/$itemId/${Uri.encode(mediaSourceId)}/Subtitles/$streamIndex/Stream.$cleanFormat" +
            "?api_key=${Uri.encode(apiKey)}"
    }

    fun resolveServerRelativeUrl(baseUrl: String, relativeOrAbsolute: String, apiKey: String): String {
        if (relativeOrAbsolute.startsWith("http://") || relativeOrAbsolute.startsWith("https://")) {
            return relativeOrAbsolute
        }
        val joined = endpoint(baseUrl, relativeOrAbsolute)
        return if (joined.contains("api_key=", ignoreCase = true)) {
            joined
        } else {
            val sep = if (joined.contains("?")) "&" else "?"
            "$joined${sep}api_key=${Uri.encode(apiKey)}"
        }
    }
}
