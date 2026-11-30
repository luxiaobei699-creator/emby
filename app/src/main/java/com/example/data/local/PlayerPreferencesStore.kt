package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.remote.HillsClientIdentity
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.embyFlowDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "embyflow_preferences"
)

data class PlayerPreferences(
    val deviceId: String = "",
    val themeMode: ThemeMode = ThemeMode.DARK,
    val preferDirectPlay: Boolean = true,
    val maxStreamingBitrateMbps: Int = 80,
    val enableDecoderFallback: Boolean = true,
    val backgroundAudioEnabled: Boolean = false,
    val defaultPlaybackSpeed: Float = 1.0f,
    val subtitleFontSizeSp: Float = 18f,
    val subtitleColorHex: String = "#FFFFFF",
    val subtitleBottomPaddingFraction: Float = 0.08f,
    val compactLibraryGrid: Boolean = false,
)

class PlayerPreferencesStore(private val context: Context) {

    private object Keys {
        val DEVICE_ID = stringPreferencesKey("device_id")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PREFER_DIRECT_PLAY = booleanPreferencesKey("prefer_direct_play")
        val MAX_BITRATE_MBPS = intPreferencesKey("max_bitrate_mbps")
        val ENABLE_DECODER_FALLBACK = booleanPreferencesKey("enable_decoder_fallback")
        val BACKGROUND_AUDIO = booleanPreferencesKey("background_audio")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val SUBTITLE_SIZE_SP = floatPreferencesKey("subtitle_size_sp")
        val SUBTITLE_COLOR_HEX = stringPreferencesKey("subtitle_color_hex")
        val SUBTITLE_BOTTOM_FRACTION = floatPreferencesKey("subtitle_bottom_fraction")
        val COMPACT_GRID = booleanPreferencesKey("compact_grid")
    }

    val preferencesFlow: Flow<PlayerPreferences> = context.embyFlowDataStore.data.map { prefs ->
        val theme = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
        }.getOrDefault(ThemeMode.DARK)
        PlayerPreferences(
            deviceId = prefs[Keys.DEVICE_ID] ?: "",
            themeMode = theme,
            preferDirectPlay = prefs[Keys.PREFER_DIRECT_PLAY] ?: true,
            maxStreamingBitrateMbps = prefs[Keys.MAX_BITRATE_MBPS] ?: 80,
            enableDecoderFallback = prefs[Keys.ENABLE_DECODER_FALLBACK] ?: true,
            backgroundAudioEnabled = prefs[Keys.BACKGROUND_AUDIO] ?: false,
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            subtitleFontSizeSp = prefs[Keys.SUBTITLE_SIZE_SP] ?: 18f,
            subtitleColorHex = prefs[Keys.SUBTITLE_COLOR_HEX] ?: "#FFFFFF",
            subtitleBottomPaddingFraction = prefs[Keys.SUBTITLE_BOTTOM_FRACTION] ?: 0.08f,
            compactLibraryGrid = prefs[Keys.COMPACT_GRID] ?: false,
        )
    }

    /**
     * 返回与 Hills 客户端一致的 DeviceId（16 位十六进制）。
     * 旧版本保存的 embyflow-uuid 会稳定地迁移为哈希后的 16 位标识。
     */
    suspend fun getOrCreateDeviceId(): String {
        var resolvedId = ""
        context.embyFlowDataStore.edit { prefs ->
            val existing = prefs[Keys.DEVICE_ID]
            if (!existing.isNullOrBlank()) {
                val normalized = HillsClientIdentity.normalizeDeviceId(existing)
                if (normalized != existing) prefs[Keys.DEVICE_ID] = normalized
                resolvedId = normalized
            } else {
                val generated = HillsClientIdentity.generateDeviceId()
                prefs[Keys.DEVICE_ID] = generated
                resolvedId = generated
            }
        }
        return resolvedId
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.embyFlowDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setPreferDirectPlay(enabled: Boolean) {
        context.embyFlowDataStore.edit { it[Keys.PREFER_DIRECT_PLAY] = enabled }
    }

    suspend fun setMaxStreamingBitrateMbps(mbps: Int) {
        context.embyFlowDataStore.edit { it[Keys.MAX_BITRATE_MBPS] = mbps.coerceIn(2, 200) }
    }

    suspend fun setEnableDecoderFallback(enabled: Boolean) {
        context.embyFlowDataStore.edit { it[Keys.ENABLE_DECODER_FALLBACK] = enabled }
    }

    suspend fun setBackgroundAudioEnabled(enabled: Boolean) {
        context.embyFlowDataStore.edit { it[Keys.BACKGROUND_AUDIO] = enabled }
    }

    suspend fun setSubtitleAppearance(fontSizeSp: Float, colorHex: String, bottomFraction: Float) {
        context.embyFlowDataStore.edit {
            it[Keys.SUBTITLE_SIZE_SP] = fontSizeSp.coerceIn(12f, 32f)
            it[Keys.SUBTITLE_COLOR_HEX] = colorHex
            it[Keys.SUBTITLE_BOTTOM_FRACTION] = bottomFraction.coerceIn(0.02f, 0.25f)
        }
    }

    suspend fun setCompactLibraryGrid(compact: Boolean) {
        context.embyFlowDataStore.edit { it[Keys.COMPACT_GRID] = compact }
    }
}
