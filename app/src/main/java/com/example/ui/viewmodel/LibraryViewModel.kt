package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.ServerEntity
import com.example.data.repository.EmbyRepository
import com.example.domain.model.LibraryFilter
import com.example.domain.model.LibrarySort
import com.example.domain.model.MediaItem
import com.example.domain.model.MediaLibraryView
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LibraryUiState(
    val hasServer: Boolean = false,
    val libraries: List<MediaLibraryView> = emptyList(),
    val selectedLibraryId: String? = null,
    val selectedFilter: LibraryFilter = LibraryFilter.ALL,
    val selectedSort: LibrarySort = LibrarySort.DATE_ADDED,
    val items: List<MediaItem> = emptyList(),
    val totalCount: Int = 0,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
) {
    val canLoadMore: Boolean get() = items.size < totalCount && !isLoading && !isLoadingMore
}

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val repository: EmbyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    private var currentServer: ServerEntity? = null
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            repository.activeServer.collectLatest { server ->
                currentServer = server
                if (server == null) {
                    _uiState.value = LibraryUiState(hasServer = false)
                } else {
                    _uiState.update { it.copy(hasServer = true, errorMessage = null) }
                    loadViewsAndInitialItems(server)
                }
            }
        }
    }

    private fun loadViewsAndInitialItems(server: ServerEntity) {
        viewModelScope.launch {
            val views = repository.fetchLibraryViews(server).getOrDefault(emptyList())
            val currentSelection = _uiState.value.selectedLibraryId
                ?.takeIf { id -> views.any { it.id == id } }
            _uiState.update {
                it.copy(libraries = views, selectedLibraryId = currentSelection)
            }
            reloadFirstPage()
        }
    }

    fun selectLibrary(libraryId: String?) {
        if (_uiState.value.selectedLibraryId == libraryId) return
        _uiState.update { it.copy(selectedLibraryId = libraryId) }
        reloadFirstPage()
    }

    fun selectFilter(filter: LibraryFilter) {
        if (_uiState.value.selectedFilter == filter) return
        _uiState.update { it.copy(selectedFilter = filter) }
        reloadFirstPage()
    }

    fun selectSort(sort: LibrarySort) {
        if (_uiState.value.selectedSort == sort) return
        _uiState.update { it.copy(selectedSort = sort) }
        reloadFirstPage()
    }

    fun reloadFirstPage() {
        val server = currentServer ?: return
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val state = _uiState.value
            repository.fetchLibraryPage(
                server = server,
                parentId = state.selectedLibraryId,
                filter = state.selectedFilter,
                sort = state.selectedSort,
                startIndex = 0,
                limit = PAGE_SIZE
            ).onSuccess { (items, total) ->
                _uiState.update {
                    it.copy(
                        items = items,
                        totalCount = total,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = err.localizedMessage ?: "媒体库加载失败"
                    )
                }
            }
        }
    }

    fun loadNextPage() {
        val server = currentServer ?: return
        val state = _uiState.value
        if (!state.canLoadMore) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            repository.fetchLibraryPage(
                server = server,
                parentId = state.selectedLibraryId,
                filter = state.selectedFilter,
                sort = state.selectedSort,
                startIndex = state.items.size,
                limit = PAGE_SIZE
            ).onSuccess { (nextItems, total) ->
                _uiState.update { cur ->
                    cur.copy(
                        items = (cur.items + nextItems).distinctBy { it.id },
                        totalCount = total,
                        isLoadingMore = false
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isLoadingMore = false) }
            }
        }
    }

    fun toggleCompactGrid(compact: Boolean) {
        viewModelScope.launch {
            repository.preferencesStore.setCompactLibraryGrid(compact)
        }
    }

    companion object {
        private const val PAGE_SIZE = 30
    }
}
