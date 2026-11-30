package com.example.ui.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ServerEntity
import com.example.data.repository.EmbyRepository
import com.example.domain.model.MediaDetail
import com.example.domain.model.MediaItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Success(
        val detail: MediaDetail,
        val selectedSourceId: String?,
        val selectedSeasonId: String?,
        val episodes: List<MediaItem>,
        val isLoadingEpisodes: Boolean = false
    ) : DetailUiState
    data class Error(val message: String) : DetailUiState
}

@HiltViewModel
class DetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: EmbyRepository
) : ViewModel() {

    private val itemId: String = savedStateHandle.get<String>("itemId").orEmpty()

    private val _uiState = MutableStateFlow<DetailUiState>(DetailUiState.Loading)
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    private var activeServer: ServerEntity? = null

    init {
        loadDetail()
    }

    fun loadDetail() {
        viewModelScope.launch {
            _uiState.value = DetailUiState.Loading
            val server = repository.activeServer.first()
            if (server == null) {
                _uiState.value = DetailUiState.Error("未连接 Emby 服务器")
                return@launch
            }
            activeServer = server
            repository.fetchMediaDetail(server, itemId)
                .onSuccess { detail ->
                    _uiState.value = DetailUiState.Success(
                        detail = detail,
                        selectedSourceId = detail.mediaSources.firstOrNull()?.id,
                        selectedSeasonId = detail.seasons.firstOrNull()?.id,
                        episodes = detail.episodes
                    )
                }
                .onFailure { err ->
                    _uiState.value = DetailUiState.Error(
                        err.localizedMessage ?: "无法获取媒体详情"
                    )
                }
        }
    }

    fun selectMediaSource(sourceId: String) {
        val current = _uiState.value as? DetailUiState.Success ?: return
        _uiState.value = current.copy(selectedSourceId = sourceId)
    }

    fun selectSeason(seasonId: String) {
        val current = _uiState.value as? DetailUiState.Success ?: return
        val server = activeServer ?: return
        if (current.selectedSeasonId == seasonId) return

        _uiState.value = current.copy(selectedSeasonId = seasonId, isLoadingEpisodes = true)
        viewModelScope.launch {
            val eps = repository.fetchEpisodes(server, current.detail.item.id, seasonId)
                .getOrDefault(emptyList())
            val latest = _uiState.value as? DetailUiState.Success ?: return@launch
            _uiState.value = latest.copy(episodes = eps, isLoadingEpisodes = false)
        }
    }

    fun toggleFavorite() {
        val current = _uiState.value as? DetailUiState.Success ?: return
        val server = activeServer ?: return
        val wasFav = current.detail.item.isFavorite

        viewModelScope.launch {
            repository.toggleFavorite(server, current.detail.item.id, wasFav)
                .onSuccess { newFav ->
                    val latest = _uiState.value as? DetailUiState.Success ?: return@onSuccess
                    _uiState.value = latest.copy(
                        detail = latest.detail.copy(
                            item = latest.detail.item.copy(isFavorite = newFav)
                        )
                    )
                }
        }
    }
}
