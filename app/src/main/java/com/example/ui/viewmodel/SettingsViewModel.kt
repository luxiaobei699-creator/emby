package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerPreferences
import com.example.data.local.ServerEntity
import com.example.data.repository.EmbyRepository
import com.example.domain.model.ServerTestResult
import com.example.player.DeviceCapabilitiesInspector
import com.example.player.DeviceMediaCapabilities
import com.example.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServerFormState(
    val serverUrl: String = "",
    val customName: String = "",
    val username: String = "",
    val password: String = "",
    val apiToken: String = "",
    val useApiTokenMode: Boolean = false,
    val isTesting: Boolean = false,
    val isLoggingIn: Boolean = false,
    val testResult: ServerTestResult? = null,
    val errorMessage: String? = null,
    val loginSucceeded: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: EmbyRepository,
    private val capabilitiesInspector: DeviceCapabilitiesInspector
) : ViewModel() {

    val servers: StateFlow<List<ServerEntity>> = repository.allServers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val preferences: StateFlow<PlayerPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerPreferences())

    private val _formState = MutableStateFlow(ServerFormState())
    val formState: StateFlow<ServerFormState> = _formState.asStateFlow()

    private val _capabilities = MutableStateFlow<DeviceMediaCapabilities?>(null)
    val capabilities: StateFlow<DeviceMediaCapabilities?> = _capabilities.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.Default) {
            _capabilities.value = capabilitiesInspector.inspect()
        }
    }

    fun updateUrl(v: String) = _formState.update { it.copy(serverUrl = v, errorMessage = null, testResult = null) }
    fun updateCustomName(v: String) = _formState.update { it.copy(customName = v) }
    fun updateUsername(v: String) = _formState.update { it.copy(username = v, errorMessage = null) }
    fun updatePassword(v: String) = _formState.update { it.copy(password = v, errorMessage = null) }
    fun updateApiToken(v: String) = _formState.update { it.copy(apiToken = v, errorMessage = null) }
    fun toggleAuthMode(useToken: Boolean) = _formState.update { it.copy(useApiTokenMode = useToken, errorMessage = null) }
    fun resetForm() {
        _formState.value = ServerFormState()
    }

    fun testConnection() {
        val url = _formState.value.serverUrl
        viewModelScope.launch {
            _formState.update { it.copy(isTesting = true, errorMessage = null, testResult = null) }
            repository.testServerConnection(url)
                .onSuccess { res ->
                    _formState.update {
                        it.copy(
                            isTesting = false,
                            testResult = res,
                            customName = it.customName.ifBlank { res.serverName }
                        )
                    }
                }
                .onFailure { err ->
                    _formState.update {
                        it.copy(
                            isTesting = false,
                            errorMessage = err.localizedMessage ?: "连接测试失败，请检查地址与端口"
                        )
                    }
                }
        }
    }

    fun submitServerLogin() {
        val state = _formState.value
        viewModelScope.launch {
            _formState.update { it.copy(isLoggingIn = true, errorMessage = null, loginSucceeded = false) }
            val result = if (state.useApiTokenMode) {
                repository.loginWithApiToken(
                    rawUrl = state.serverUrl,
                    customName = state.customName,
                    apiToken = state.apiToken,
                    preferredUsername = state.username
                )
            } else {
                repository.loginWithPassword(
                    rawUrl = state.serverUrl,
                    customName = state.customName,
                    username = state.username,
                    password = state.password
                )
            }
            result.onSuccess {
                _formState.value = ServerFormState(loginSucceeded = true)
            }.onFailure { err ->
                _formState.update {
                    it.copy(
                        isLoggingIn = false,
                        errorMessage = err.localizedMessage ?: "登录失败，请核对凭据和服务器状态"
                    )
                }
            }
        }
    }

    fun switchServer(id: Long) {
        viewModelScope.launch { repository.switchServer(id) }
    }

    fun deleteServer(id: Long) {
        viewModelScope.launch { repository.deleteServer(id) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.preferencesStore.setThemeMode(mode) }
    }

    fun setPreferDirectPlay(enabled: Boolean) {
        viewModelScope.launch { repository.preferencesStore.setPreferDirectPlay(enabled) }
    }

    fun setMaxBitrateMbps(mbps: Int) {
        viewModelScope.launch { repository.preferencesStore.setMaxStreamingBitrateMbps(mbps) }
    }

    fun setEnableDecoderFallback(enabled: Boolean) {
        viewModelScope.launch { repository.preferencesStore.setEnableDecoderFallback(enabled) }
    }

    fun setBackgroundAudioEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferencesStore.setBackgroundAudioEnabled(enabled) }
    }

    fun setSubtitleAppearance(sizeSp: Float, colorHex: String, bottomFraction: Float) {
        viewModelScope.launch {
            repository.preferencesStore.setSubtitleAppearance(sizeSp, colorHex, bottomFraction)
        }
    }
}
