package com.example.data.remote

import com.example.data.local.PlayerPreferencesStore
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 统一提供当前设备的 Hills 身份。
 * DeviceId 首次使用时从 DataStore 读取并缓存，之后同步返回，避免网络线程被反复阻塞。
 */
@Singleton
class HillsIdentityProvider @Inject constructor(
    private val preferencesStore: PlayerPreferencesStore
) {
    private val cachedDeviceId = AtomicReference<String?>(null)

    fun deviceId(): String {
        cachedDeviceId.get()?.let { return it }
        val resolved = runBlocking { preferencesStore.getOrCreateDeviceId() }
        cachedDeviceId.set(resolved)
        return resolved
    }
}

/**
 * 把所有出站请求改写成 Hills 客户端的真实请求形态：
 *  - 统一 User-Agent
 *  - API 请求带 Hills 格式的 Authorization，并在 query 中复制身份参数
 *  - 图片、媒体流等资源请求不带身份头（用户头像/视频流保留 api_key）
 *  - /System/Info/Public 探测请求不带任何身份信息
 *
 * 所有 OkHttp 流量（Retrofit API、Coil 海报、Media3 播放）都经过这里，因此认证身份天然一致。
 */
@Singleton
class HillsIdentityInterceptor @Inject constructor(
    private val identity: HillsIdentityProvider
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val rewritten = rewrite(original)
        return chain.proceed(rewritten)
    }

    private fun rewrite(request: Request): Request {
        val url = request.url
        val path = url.encodedPath
        val deviceId = identity.deviceId()
        val token = request.header(TOKEN_HEADER)?.takeIf { it.isNotBlank() }

        val builder = request.newBuilder()
            .header(USER_AGENT_HEADER, HillsClientIdentity.USER_AGENT)

        when {
            HillsClientIdentity.isPublicInfoPath(path) -> {
                // Hills 探测服务器时完全不声明身份。
                stripIdentityHeaders(builder)
                builder.url(stripIdentityQuery(url))
            }

            HillsClientIdentity.isImagePath(path) || HillsClientIdentity.isStreamPath(path) -> {
                // 资源请求：不带身份头，只保留 token 语义。
                stripIdentityHeaders(builder)
                if (token != null) builder.removeHeader(TOKEN_HEADER)
                builder.url(withResourceToken(url, path, token))
            }

            else -> {
                val auth = HillsClientIdentity.authorizationHeader(deviceId)
                builder.header(AUTHORIZATION_HEADER, auth)
                if (token != null) builder.header(TOKEN_HEADER, token)
                builder.url(withIdentityQuery(url, path, deviceId, token))
            }
        }
        return builder.build()
    }

    /** 去掉所有声明客户端身份的头。 */
    private fun stripIdentityHeaders(builder: Request.Builder) {
        builder.removeHeader(AUTHORIZATION_HEADER)
        builder.removeHeader("X-Emby-Token")
        builder.removeHeader("X-MediaBrowser-Token")
        builder.removeHeader("X-Emby-Client")
        builder.removeHeader("X-Emby-Client-Version")
        builder.removeHeader("X-Emby-Device-Name")
        builder.removeHeader("X-Emby-Device-Id")
        builder.removeHeader("X-Emby-Language")
        builder.removeHeader("X-Application")
    }

    /** 去掉 query 中的身份字段，只保留业务参数。 */
    private fun stripIdentityQuery(url: HttpUrl): HttpUrl {
        val rebuilt = url.newBuilder()
        IDENTITY_QUERY_KEYS.forEach { rebuilt.removeAllQueryParameters(it) }
        return rebuilt.build()
    }

    /** API 请求：把 Hills 身份复制进 query（覆盖已有同名参数）。 */
    private fun withIdentityQuery(
        url: HttpUrl,
        path: String,
        deviceId: String,
        token: String?
    ): HttpUrl {
        val rebuilt = url.newBuilder()
        IDENTITY_QUERY_KEYS.forEach { rebuilt.removeAllQueryParameters(it) }
        HillsClientIdentity.identityQueryParameters(deviceId, path, token).forEach { (key, value) ->
            rebuilt.setQueryParameter(key, value)
        }
        return rebuilt.build()
    }

    /** 资源请求：用户头像补 api_key，播放流在缺 token 时补 api_key。 */
    private fun withResourceToken(url: HttpUrl, path: String, token: String?): HttpUrl {
        val rebuilt = url.newBuilder()
        IDENTITY_QUERY_KEYS.forEach { rebuilt.removeAllQueryParameters(it) }
        if (token.isNullOrBlank()) return rebuilt.build()
        val hasApiKey = !url.queryParameter("api_key").isNullOrBlank()
        val hasTokenParam = !url.queryParameter("X-Emby-Token").isNullOrBlank()
        if (hasApiKey || hasTokenParam) return rebuilt.build()
        val isUserImage = HillsClientIdentity.isUserImagePath(path)
        val isStream = HillsClientIdentity.isStreamPath(path)
        if (isUserImage || isStream) {
            rebuilt.setQueryParameter(API_KEY_PARAM, token)
        }
        return rebuilt.build()
    }

    private companion object {
        const val USER_AGENT_HEADER = "User-Agent"
        const val AUTHORIZATION_HEADER = "X-Emby-Authorization"
        const val TOKEN_HEADER = "X-Emby-Token"
        const val API_KEY_PARAM = "api_key"

        val IDENTITY_QUERY_KEYS = listOf(
            "X-Emby-Authorization",
            "X-Emby-Client",
            "X-Emby-Device-Name",
            "X-Emby-Device-Id",
            "X-Emby-Client-Version",
            "X-Emby-Language",
            "X-Emby-Token",
        )
    }
}
