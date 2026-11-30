package com.example.data.remote

import java.util.Locale

/**
 * Hills 客户端的真实通信身份。
 *
 * 数据取自 Hills Android 1.10.1 实际发出的 HTTP 请求（与 EmbyProxy 等开源项目
 * 公布的 Hills 抓包模板一致）：
 *  - Authorization：`Emby Client="Hills", Device="diting", DeviceId="<16位hex>", Version="1.10.1"`
 *  - User-Agent：`Hills/1.10.1 (android; 15)`
 *  - API 请求额外在 query 中复制一份身份参数（X-Emby-Client / X-Emby-Device-Name /
 *    X-Emby-Device-Id / X-Emby-Client-Version / X-Emby-Language / X-Emby-Authorization）
 *  - 图片、视频流等资源请求不带身份头；用户头像与视频流用 api_key 认证
 *  - /System/Info/Public 探测请求完全不带身份信息
 *
 * 该身份是 EmbyFlow 与所有 Emby 服务器通信时的统一身份，不做服务器级切换。
 */
object HillsClientIdentity {

    /** Hills 上报的客户端名称，服务器白名单通常按此字段放行。 */
    const val CLIENT_NAME = "Hills"

    /** Hills Android 当前版本号，参与 Authorization 与 User-Agent。 */
    const val CLIENT_VERSION = "1.10.1"

    /** Hills Android 上报的设备名（抓包设备代号）。 */
    const val DEVICE_NAME = "diting"

    /** Hills Android 的 User-Agent。 */
    const val USER_AGENT = "Hills/$CLIENT_VERSION (android; 15)"

    /** Hills Android 的 DeviceId 为 16 位十六进制字符串。 */
    const val DEVICE_ID_LENGTH = 16

    /** Emby 授权方案名。 */
    private const val AUTH_SCHEME = "Emby"

    /** 统一使用的语言参数：用户根路径固定 en-us，其余 zh-cn。 */
    private const val USER_ROOT_LANGUAGE = "en-us"

    /** 统一使用的语言参数：常规 API 请求。 */
    private const val DEFAULT_LANGUAGE = "zh-cn"

    /**
     * 把任意历史 DeviceId 归一化为 Hills 的 16 位十六进制格式。
     * 旧版本（embyflow-uuid）无法归一化时按哈希截断，保证不同服务器看到的 DeviceId 稳定。
     */
    fun normalizeDeviceId(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.length == DEVICE_ID_LENGTH && trimmed.all { it.digitToIntOrNull(16) != null }) {
            return trimmed.lowercase(Locale.US)
        }
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(trimmed.ifEmpty { "embyflow" }.toByteArray())
        return digest.joinToString("") { byte -> "%02x".format(byte) }.take(DEVICE_ID_LENGTH)
    }

    /** 生成全新的 Hills 风格 DeviceId。 */
    fun generateDeviceId(): String {
        val alphabet = "0123456789abcdef"
        val random = java.security.SecureRandom()
        return buildString(DEVICE_ID_LENGTH) {
            repeat(DEVICE_ID_LENGTH) { append(alphabet[random.nextInt(alphabet.length)]) }
        }
    }

    /** 与 Hills 完全一致的 Authorization 头值（不含 Token，Token 走 X-Emby-Token）。 */
    fun authorizationHeader(deviceId: String): String {
        val id = normalizeDeviceId(deviceId)
        return "$AUTH_SCHEME Client=\"$CLIENT_NAME\", Device=\"$DEVICE_NAME\", " +
            "DeviceId=\"$id\", Version=\"$CLIENT_VERSION\""
    }

    /** Hills API 请求在 query 中复制的身份参数。 */
    fun identityQueryParameters(
        deviceId: String,
        path: String,
        token: String?
    ): Map<String, String> {
        val id = normalizeDeviceId(deviceId)
        return buildMap {
            put("X-Emby-Authorization", authorizationHeader(id))
            put("X-Emby-Client", CLIENT_NAME)
            put("X-Emby-Device-Name", DEVICE_NAME)
            put("X-Emby-Device-Id", id)
            put("X-Emby-Client-Version", CLIENT_VERSION)
            put("X-Emby-Language", languageFor(path))
            if (!token.isNullOrBlank()) put("X-Emby-Token", token)
        }
    }

    /** Hills 只在用户根路径发送 en-us，其它请求使用 zh-cn。 */
    fun languageFor(path: String): String =
        if (isUserRootPath(path)) USER_ROOT_LANGUAGE else DEFAULT_LANGUAGE

    /** /Users/{id} 形式（排除 /Users/AuthenticateByName 等动作路径）。 */
    fun isUserRootPath(path: String): Boolean {
        val parts = path.trim('/').split('/')
        val index = parts.indexOfFirst { it.equals("users", ignoreCase = true) }
        if (index < 0 || index + 2 != parts.size) return false
        val segment = parts.getOrNull(index + 1)?.trim().orEmpty()
        if (segment.isEmpty()) return false
        return segment.lowercase(Locale.US) !in setOf(
            "authenticate", "authenticatebyname", "public", "new", "forgotpassword", "query"
        )
    }

    /** 公开系统信息探测：Hills 不带任何身份字段。 */
    fun isPublicInfoPath(path: String): Boolean =
        path.trim('/').endsWith("system/info/public", ignoreCase = true)

    /** 用户头像路径 /Users/{id}/Images/...（Hills 会为它补 api_key）。 */
    fun isUserImagePath(path: String): Boolean {
        val parts = path.trim('/').split('/')
        if (parts.size < 3) return false
        return parts[0].equals("users", ignoreCase = true) &&
            parts[2].equals("images", ignoreCase = true)
    }

    /** 图片资源路径（条目海报、用户头像等）。 */
    fun isImagePath(path: String): Boolean =
        path.contains("/images/", ignoreCase = true)

    /** 媒体流路径（视频/音频直连）。 */
    fun isStreamPath(path: String): Boolean {
        val lower = path.lowercase(Locale.US)
        return lower.contains("/videos/") || lower.contains("/audio/") ||
            lower.endsWith(".m3u8") || lower.contains("/stream") || lower.contains("/original")
    }
}
