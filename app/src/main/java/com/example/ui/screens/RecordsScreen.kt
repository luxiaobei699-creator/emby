package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.example.ui.components.CinemaErrorCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.PosterCard
import com.example.ui.components.SectionHeader
import com.example.data.local.ServerEntity
import com.example.data.repository.EmbyRepository
import com.example.domain.model.MediaItem
import com.example.domain.model.RecordsFeedData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface RecordsUiState {
    data object NoServer : RecordsUiState
    data object Loading : RecordsUiState
    data class Success(val data: RecordsFeedData) : RecordsUiState
    data class Error(val message: String) : RecordsUiState
}

@HiltViewModel
class RecordsViewModel @Inject constructor(
    private val repository: EmbyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<RecordsUiState>(RecordsUiState.Loading)
    val uiState: StateFlow<RecordsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.value = RecordsUiState.Loading
            val server = repository.activeServer.first()
            if (server == null) {
                _uiState.value = RecordsUiState.NoServer
                return@launch
            }
            repository.fetchRecordsFeed(server)
                .onSuccess { _uiState.value = RecordsUiState.Success(it) }
                .onFailure { _uiState.value = RecordsUiState.Error(it.localizedMessage ?: "无法读取记录") }
        }
    }
}

/**
 * SenPlayer「记录」页：继续观看 / 最近观看 / 收藏。
 * 原版页面布局细节未获得官方实拍，按官方设计语言实现（待验证）。
 */
@Composable
fun RecordsScreen(
    onOpenDetail: (String) -> Unit,
    onPlayItem: (String) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: RecordsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val s = state) {
        RecordsUiState.NoServer -> RecordsPlaceholder(
            title = "还没有观看记录",
            subtitle = "连接 Emby 服务器后，这里会显示继续观看、最近观看与收藏。",
            actionLabel = "去连接服务器",
            onAction = onOpenSettings
        )
        RecordsUiState.Loading -> Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        is RecordsUiState.Error -> Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
        ) {
            RecordsTitle()
            Spacer(Modifier.height(16.dp))
            CinemaErrorCard(
                title = "无法读取记录",
                message = s.message,
                onRetry = { viewModel.load() },
                secondaryLabel = "管理服务器",
                onSecondaryClick = onOpenSettings
            )
        }
        is RecordsUiState.Success -> RecordsContent(
            data = s.data,
            onOpenDetail = onOpenDetail,
            onPlayItem = onPlayItem
        )
    }
}

@Composable
private fun RecordsTitle() {
    Text(
        text = "记录",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("records_title")
    )
}

@Composable
private fun RecordsContent(
    data: RecordsFeedData,
    onOpenDetail: (String) -> Unit,
    onPlayItem: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
    ) {
        RecordsTitle()

        if (data.continueWatching.isNotEmpty()) {
            SectionHeader(title = "继续观看", subtitle = "与服务器实时同步")
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(data.continueWatching, key = { item -> "cw_${item.id}" }) { item ->
                    ContinueWatchingCard(
                        item = item,
                        onPlayClick = { onPlayItem(item.id) },
                        onDetailClick = { onOpenDetail(item.id) }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        if (data.history.isNotEmpty()) {
            PosterRow(title = "最近观看", items = data.history, onOpenDetail = onOpenDetail)
            Spacer(Modifier.height(24.dp))
        }

        if (data.favorites.isNotEmpty()) {
            PosterRow(title = "我的收藏", items = data.favorites, onOpenDetail = onOpenDetail)
            Spacer(Modifier.height(24.dp))
        }

        if (data.continueWatching.isEmpty() && data.history.isEmpty() && data.favorites.isEmpty()) {
            RecordsPlaceholder(
                title = "记录还是空的",
                subtitle = "播放影片后，观看进度会自动同步到这里。",
                actionLabel = null,
                onAction = {}
            )
        }
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun PosterRow(
    title: String,
    items: List<MediaItem>,
    onOpenDetail: (String) -> Unit
) {
    SectionHeader(title = title)
    Spacer(Modifier.height(10.dp))
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(items, key = { item -> "${title}_${item.id}" }) { item ->
            PosterCard(
                item = item,
                onClick = { onOpenDetail(item.id) },
                width = 132.dp
            )
        }
    }
}

@Composable
private fun RecordsPlaceholder(
    title: String,
    subtitle: String,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        RecordsTitle()
        Spacer(Modifier.height(96.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 40.dp),
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (actionLabel != null) {
            Spacer(Modifier.height(16.dp))
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
