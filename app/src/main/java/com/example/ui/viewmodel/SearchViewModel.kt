package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ServerEntity
import com.example.data.repository.EmbyRepository
import com.example.domain.model.MediaItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class SearchTypeFilter(val label: String, val apiValue: String) {
    ALL("全部", "Movie,Series,Episode"),
    MOVIE("电影", "Movie"),
    SERIES("剧集 / 番剧", "Series"),
    EPISODE("分集", "Episode")
}

data class SearchUiState(
    val hasServer: Boolean = false,
    val query: String = "",
    val typeFilter: SearchTypeFilter = SearchTypeFilter.ALL,
    val results: List<MediaItem> = emptyList(),
    val isSearching: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val repository: EmbyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var currentServer: ServerEntity? = null
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            repository.activeServer.collectLatest { server ->
                currentServer = server
                _uiState.update { it.copy(hasServer = server != null) }
                if (server != null && _uiState.value.query.isNotBlank()) {
                    executeSearch(_uiState.value.query, _uiState.value.typeFilter, immediate = true)
                }
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update { it.copy(query = newQuery) }
        executeSearch(newQuery, _uiState.value.typeFilter, immediate = false)
    }

    fun onTypeFilterChange(filter: SearchTypeFilter) {
        _uiState.update { it.copy(typeFilter = filter) }
        executeSearch(_uiState.value.query, filter, immediate = true)
    }

    private fun executeSearch(query: String, filter: SearchTypeFilter, immediate: Boolean) {
        searchJob?.cancel()
        val server = currentServer ?: return
        if (query.isBlank()) {
            _uiState.update { it.copy(results = emptyList(), isSearching = false, errorMessage = null) }
            return
        }
        searchJob = viewModelScope.launch {
            if (!immediate) delay(320L)
            _uiState.update { it.copy(isSearching = true, errorMessage = null) }
            repository.searchMedia(server, query, filter.apiValue)
                .onSuccess { list ->
                    _uiState.update { it.copy(results = list, isSearching = false) }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSearching = false,
                            errorMessage = err.localizedMessage ?: "搜索失败"
                        )
                    }
                }
        }
    }
}
