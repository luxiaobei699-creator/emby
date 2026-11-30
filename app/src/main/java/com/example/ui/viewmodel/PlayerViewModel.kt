package com.example.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PlayerPreferences
import com.example.data.local.ServerEntity
import com.example.data.repository.EmbyRepository
import com.example.domain.model.PlaybackPlan
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import javax.inject.Inject

sealed interface PlayerUiState {
    data object Loading : PlayerUiState
    data class Ready(
        val server: ServerEntity,
        val plan: PlaybackPlan,
        val isTranscoding: Boolean,
        val resumeFromMs: Long
    ) : PlayerUiState
    data class Error(val message: String) : PlayerUiState
}

@HiltViewModel
class PlayerViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: EmbyRepository,
    val okHttpClient: OkHttpClient
) : ViewModel() {

    private val initialItemId: String = savedStateHandle.get<String>("itemId").orEmpty()
    private val initialSourceId: String? = savedStateHandle.get<String>("sourceId")
        ?.takeIf { it.isNotBlank() && it != "default" }

    val preferences: StateFlow<PlayerPreferences> = repository.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerPreferences())

    private val _uiState = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    init {
        loadItem(initialItemId, initialSourceId, forceTranscode = null)
    }

    fun loadItem(
        itemId: String,
        sourceId: String? = null,
        forceTranscode: Boolean? = null,
        overridePositionMs: Long? = null
    ) {
        viewModelScope.launch {
            _uiState.value = PlayerUiState.Loading
            val server = repository.activeServer.first()
            if (server == null) {
                _uiState.value = PlayerUiState.Error("未配置活跃的 Emby 服务器")
                return@launch
            }
            repository.resolvePlaybackPlan(server, itemId, sourceId, forceTranscode)
                .onSuccess { plan ->
                    val isTranscode = forceTranscode ?: plan.useTranscodeInitially
                    val resumeMs = overridePositionMs ?: plan.startPositionMs
                    _uiState.value = PlayerUiState.Ready(
                        server = server,
                        plan = plan,
                        isTranscoding = isTranscode,
                        resumeFromMs = resumeMs
                    )
                }
                .onFailure { err ->
                    _uiState.value = PlayerUiState.Error(
                        err.localizedMessage ?: "无法获取播放流信息"
                    )
                }
        }
    }

    fun toggleStreamMode(currentPositionMs: Long) {
        val ready = _uiState.value as? PlayerUiState.Ready ?: return
        _uiState.value = ready.copy(
            isTranscoding = !ready.isTranscoding,
            resumeFromMs = currentPositionMs
        )
    }

    fun switchToTranscodeFallback(currentPositionMs: Long) {
        val ready = _uiState.value as? PlayerUiState.Ready ?: return
        if (!ready.isTranscoding) {
            _uiState.value = ready.copy(
                isTranscoding = true,
                resumeFromMs = currentPositionMs
            )
        }
    }

    fun reportStart(positionMs: Long) {
        val ready = _uiState.value as? PlayerUiState.Ready ?: return
        viewModelScope.launch {
            repository.reportPlaybackStart(ready.server, ready.plan, positionMs, ready.isTranscoding)
        }
    }

    fun reportProgress(positionMs: Long, isPaused: Boolean) {
        val ready = _uiState.value as? PlayerUiState.Ready ?: return
        viewModelScope.launch {
            repository.reportPlaybackProgress(
                server = ready.server,
                plan = ready.plan,
                positionMs = positionMs,
                isPaused = isPaused,
                isTranscode = ready.isTranscoding
            )
        }
    }

    fun reportStopped(positionMs: Long) {
        val ready = _uiState.value as? PlayerUiState.Ready ?: return
        viewModelScope.launch {
            repository.reportPlaybackStopped(ready.server, ready.plan, positionMs)
        }
    }

    fun saveSubtitleStyle(sizeSp: Float, colorHex: String, bottomFraction: Float) {
        viewModelScope.launch {
            repository.preferencesStore.setSubtitleAppearance(sizeSp, colorHex, bottomFraction)
        }
    }
}
