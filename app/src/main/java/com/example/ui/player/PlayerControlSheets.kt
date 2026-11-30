package com.example.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.domain.model.formatBitrate
import java.util.Locale

data class SelectableTrackOption(
    val id: String,
    val label: String,
    val subtitle: String,
    val isSelected: Boolean,
    val groupIndex: Int,
    val trackIndex: Int
)

enum class VideoScaleOption(val label: String, val resizeMode: Int) {
    FIT("适应屏幕", AspectRatioFrameLayout.RESIZE_MODE_FIT),
    ZOOM("全屏裁剪", AspectRatioFrameLayout.RESIZE_MODE_ZOOM),
    FILL("铺满拉伸", AspectRatioFrameLayout.RESIZE_MODE_FILL),
    FIXED_WIDTH("宽度优先", AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH)
}

data class StreamDiagnosticsSnapshot(
    val playMethod: String,
    val container: String,
    val resolution: String,
    val fps: String,
    val videoCodec: String,
    val colorRange: String,
    val audioCodec: String,
    val audioChannels: String,
    val bitrateBps: Long,
    val bufferedSec: Long,
    val droppedFrames: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackSelectionSheet(
    title: String,
    tracks: List<SelectableTrackOption>,
    allowDisable: Boolean,
    isDisabled: Boolean,
    onDisable: () -> Unit,
    onSelect: (SelectableTrackOption) -> Unit,
    onImportExternalSubtitle: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (onImportExternalSubtitle != null) {
                    OutlinedButton(
                        onClick = onImportExternalSubtitle,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("导入外挂字幕")
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (allowDisable) {
                    item(key = "disable_track") {
                        TrackRowItem(
                            label = "关闭字幕",
                            subtitle = "不显示任何字幕轨",
                            selected = isDisabled,
                            onClick = onDisable
                        )
                    }
                }
                if (tracks.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = "当前媒体流未检测到可选轨道",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 18.dp)
                        )
                    }
                } else {
                    items(tracks, key = { it.id }) { track ->
                        TrackRowItem(
                            label = track.label,
                            subtitle = track.subtitle,
                            selected = track.isSelected && !isDisabled,
                            onClick = { onSelect(track) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackRowItem(
    label: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "已选中",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaybackOptionsSheet(
    currentSpeed: Float,
    currentScale: VideoScaleOption,
    subtitleSizeSp: Float,
    subtitleColorHex: String,
    subtitleBottomFraction: Float,
    onSpeedChange: (Float) -> Unit,
    onScaleChange: (VideoScaleOption) -> Unit,
    onSubtitleStyleChange: (Float, String, Float) -> Unit,
    onDismiss: () -> Unit
) {
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val colors = listOf("#FFFFFF" to Color.White, "#FFE066" to Color(0xFFFFE066), "#64F5C8" to Color(0xFF64F5C8))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("播放与字幕调节", style = MaterialTheme.typography.headlineSmall)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("倍速播放", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    speeds.forEach { spd ->
                        FilterChip(
                            selected = kotlin.math.abs(currentSpeed - spd) < 0.01f,
                            onClick = { onSpeedChange(spd) },
                            label = { Text("${spd}x") }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("画面比例与裁切", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VideoScaleOption.entries.forEach { opt ->
                        FilterChip(
                            selected = currentScale == opt,
                            onClick = { onScaleChange(opt) },
                            label = { Text(opt.label) }
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("字幕字号", style = MaterialTheme.typography.titleSmall)
                    Text("${subtitleSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = subtitleSizeSp,
                    onValueChange = { onSubtitleStyleChange(it, subtitleColorHex, subtitleBottomFraction) },
                    valueRange = 12f..30f
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("字幕底部高度", style = MaterialTheme.typography.titleSmall)
                    Text("${(subtitleBottomFraction * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = subtitleBottomFraction,
                    onValueChange = { onSubtitleStyleChange(subtitleSizeSp, subtitleColorHex, it) },
                    valueRange = 0.02f..0.22f
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("字幕颜色", style = MaterialTheme.typography.titleSmall)
                    colors.forEach { (hex, color) ->
                        val active = subtitleColorHex.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .clickable { onSubtitleStyleChange(subtitleSizeSp, hex, subtitleBottomFraction) },
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "已选颜色",
                                    tint = Color.Black,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StreamDiagnosticsOverlay(
    snapshot: StreamDiagnosticsSnapshot,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.width(290.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color.Black.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STREAM DIAGNOSTICS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onClose, modifier = Modifier.size(24.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "关闭诊断",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            DiagRow("播放模式", snapshot.playMethod)
            DiagRow("封装 / 码率", "${snapshot.container} · ${formatBitrate(snapshot.bitrateBps)}")
            DiagRow("视频流", "${snapshot.resolution} @ ${snapshot.fps} · ${snapshot.videoCodec}")
            DiagRow("动态范围", snapshot.colorRange)
            DiagRow("音频流", "${snapshot.audioCodec} (${snapshot.audioChannels})")
            DiagRow("前向缓冲", "${snapshot.bufferedSec}s")
            DiagRow("丢帧计数", String.format(Locale.US, "%d", snapshot.droppedFrames))
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.65f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}
