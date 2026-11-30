package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ServerEntity
import com.example.data.repository.EmbyRepository
import com.example.domain.model.HomeFeedData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface HomeUiState {
    data object NoServer : HomeUiState
    data class Loading(val serverName: String) : HomeUiState
    data class Success(val data: HomeFeedData) : HomeUiState
    data class Error(val server: ServerEntity, val message: String) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: EmbyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.NoServer)
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var currentServer: ServerEntity? = null
    private var fetchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.activeServer.collectLatest { server ->
                currentServer = server
                if (server == null) {
                    _uiState.value = HomeUiState.NoServer
                } else {
                    loadHomeFeed(server, isPullRefresh = false)
                }
            }
        }
    }

    fun refresh() {
        val server = currentServer ?: return
        loadHomeFeed(server, isPullRefresh = true)
    }

    private fun loadHomeFeed(server: ServerEntity, isPullRefresh: Boolean) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            if (isPullRefresh) {
                _isRefreshing.value = true
            } else if (_uiState.value !is HomeUiState.Success) {
                _uiState.value = HomeUiState.Loading(server.name)
            }
            repository.fetchHomeFeed(server)
                .onSuccess { data ->
                    _uiState.value = HomeUiState.Success(data)
                }
                .onFailure { err ->
                    _uiState.value = HomeUiState.Error(
                        server = server,
                        message = err.localizedMessage ?: "无法连接到 Emby 服务器，请检查网络或地址配置"
                    )
                }
            _isRefreshing.value = false
        }
    }
}
