package com.example.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.util.TypedValue
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ColorInfo
import androidx.media3.common.MediaItem as Media3Item
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import com.example.domain.model.PlaybackPlan
import com.example.domain.model.formatTimestamp
import com.example.ui.components.CinemaErrorCard
import com.example.ui.components.TechBadgePill
import com.example.ui.viewmodel.PlayerUiState
import com.example.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.abs

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(
    onBack: () -> Unit,
    viewModel: PlayerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }

    // Immersive fullscreen + keep screen on + restore orientation cleanly on exit
    DisposableEffect(activity) {
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        insetsController?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        insetsController?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            insetsController?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    when (val state = uiState) {
        PlayerUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(14.dp))
                    Text("正在从 Emby 服务器解析播放流…", color = Color.White)
                }
            }
        }

        is PlayerUiState.Error -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .statusBarsPadding(),
                contentAlignment = Alignment.Center
            ) {
                CinemaErrorCard(
                    title = "无法准备播放流",
                    message = state.message,
                    onRetry = { onBack() },
                    secondaryLabel = "返回",
                    onSecondaryClick = onBack
                )
            }
        }

        is PlayerUiState.Ready -> {
            ActiveMedia3PlayerContent(
                plan = state.plan,
                isTranscoding = state.isTranscoding,
                resumeFromMs = state.resumeFromMs,
                preferences = preferences,
                viewModel = viewModel,
                activity = activity,
                onBack = onBack
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun ActiveMedia3PlayerContent(
    plan: PlaybackPlan,
    isTranscoding: Boolean,
    resumeFromMs: Long,
    preferences: com.example.data.local.PlayerPreferences,
    viewModel: PlayerViewModel,
    activity: Activity?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showControls by remember { mutableStateOf(true) }
    var isLocked by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(resumeFromMs) }
    var durationMs by remember { mutableLongStateOf(plan.durationMs) }
    var bufferedPosMs by remember { mutableLongStateOf(0L) }
    var playbackSpeed by remember { mutableFloatStateOf(preferences.defaultPlaybackSpeed) }
    var scaleOption by remember { mutableStateOf(VideoScaleOption.FIT) }
    var playbackError by remember { mutableStateOf<String?>(null) }

    val hapticFeedback = LocalHapticFeedback.current
    var skipNextTap by remember { mutableStateOf(false) }
    var showAudioSheet by remember { mutableStateOf(false) }
    var showSubtitleSheet by remember { mutableStateOf(false) }
    var showOptionsSheet by remember { mutableStateOf(false) }
    var showDiagnostics by remember { mutableStateOf(false) }

    var liveTracks by remember { mutableStateOf(Tracks.EMPTY) }
    var droppedFrames by remember { mutableIntStateOf(0) }
    var extraLocalSubtitles by remember { mutableStateOf<List<Media3Item.SubtitleConfiguration>>(emptyList()) }

    // Gesture HUD state
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureHudIcon by remember { mutableStateOf<androidx.compose.ui.graphics.vector.ImageVector?>(null) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubTargetMs by remember { mutableLongStateOf(0L) }

    // Build single Media3 ExoPlayer instance scoped cleanly to this screen
    val exoPlayer = remember(preferences.enableDecoderFallback) {
        val dataSourceFactory = OkHttpDataSource.Factory(viewModel.okHttpClient)
        val renderersFactory = DefaultRenderersFactory(context)
            .setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            .setEnableDecoderFallback(preferences.enableDecoderFallback)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(15_000, 45_000, 2_000, 4_000)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
    }

    // SAF Local External Subtitle Picker (zero storage permission needed!)
    val subtitlePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val mime = guessSubtitleMime(context, uri)
            val config = Media3Item.SubtitleConfiguration.Builder(uri)
                .setMimeType(mime)
                .setLabel("本地外挂字幕")
                .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                .build()
            extraLocalSubtitles = extraLocalSubtitles + config
            showSubtitleSheet = false
        }
    }

    // Load or reload stream when plan, transcode mode, or sideloaded local subtitles change
    LaunchedEffect(plan.itemId, plan.mediaSourceId, isTranscoding, extraLocalSubtitles) {
        playbackError = null
        val targetUrl = if (isTranscoding) plan.transcodeUrl else plan.directUrl
        val serverSubConfigs = plan.externalSubtitles.map { sub ->
            Media3Item.SubtitleConfiguration.Builder(Uri.parse(sub.url))
                .setMimeType(sub.mimeType)
                .setLanguage(sub.language)
                .setLabel(sub.label)
                .setSelectionFlags(if (sub.isDefault) C.SELECTION_FLAG_DEFAULT else 0)
                .build()
        }
        val mediaItemBuilder = Media3Item.Builder()
            .setUri(targetUrl)
            .setSubtitleConfigurations(serverSubConfigs + extraLocalSubtitles)
        if (isTranscoding) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        }
        val seekPosition = if (currentPosMs > 0L) currentPosMs else resumeFromMs
        exoPlayer.setMediaItem(mediaItemBuilder.build(), seekPosition)
        exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
        viewModel.reportStart(seekPosition)
    }

    // Player listeners & clean lifecycle teardown
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
                viewModel.reportProgress(exoPlayer.currentPosition, isPaused = !playing)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY && exoPlayer.duration > 0L) {
                    durationMs = exoPlayer.duration
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                liveTracks = tracks
            }

            override fun onPlayerError(error: PlaybackException) {
                playbackError = "${error.errorCodeName}: ${error.localizedMessage ?: "视频流解码异常"}"
            }
        }
        val analyticsListener = object : AnalyticsListener {
            override fun onDroppedVideoFrames(
                eventTime: AnalyticsListener.EventTime,
                droppedFramesCount: Int,
                elapsedMs: Long
            ) {
                droppedFrames += droppedFramesCount
            }
        }
        exoPlayer.addListener(listener)
        exoPlayer.addAnalyticsListener(analyticsListener)

        onDispose {
            val finalPos = exoPlayer.currentPosition
            viewModel.reportStopped(finalPos)
            exoPlayer.removeListener(listener)
            exoPlayer.removeAnalyticsListener(analyticsListener)
            exoPlayer.release()
        }
    }

    // Pause on background unless background audio is enabled or in Picture-in-Picture
    DisposableEffect(lifecycleOwner, exoPlayer, preferences.backgroundAudioEnabled) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && (activity?.isInPictureInPictureMode == true)
                if (!preferences.backgroundAudioEnabled && !inPip) {
                    exoPlayer.pause()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Live position ticker & 10-second Emby server progress sync
    LaunchedEffect(exoPlayer) {
        var tickCount = 0
        while (true) {
            if (!isScrubbing) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            }
            bufferedPosMs = exoPlayer.bufferedPosition.coerceAtLeast(0L)
            if (exoPlayer.duration > 0L) {
                durationMs = exoPlayer.duration
            }
            tickCount++
            if (tickCount % 20 == 0 && exoPlayer.isPlaying) {
                viewModel.reportProgress(exoPlayer.currentPosition, isPaused = false)
            }
            delay(500L)
        }
    }

    // Auto-hide controls after 4s of playback
    LaunchedEffect(showControls, isPlaying, isLocked) {
        if (showControls && isPlaying && !isLocked) {
            delay(4000L)
            showControls = false
        }
    }

    BackHandler {
        onBack()
    }

    // Build live Rex-style technical metadata snapshot
    val videoFormat = exoPlayer.videoFormat
    val audioFormat = exoPlayer.audioFormat
    val liveResolution = if (videoFormat != null && videoFormat.height > 0) {
        when {
            videoFormat.width >= 3800 || videoFormat.height >= 2100 -> "4K"
            videoFormat.height >= 1000 -> "1080p"
            else -> "${videoFormat.height}p"
        }
    } else plan.resolutionLabel

    val liveFps = videoFormat?.frameRate?.takeIf { it > 1f }?.let {
        String.format(Locale.US, "%.1ffps", it)
    } ?: "--"

    val liveColorRange = when (videoFormat?.colorInfo?.colorTransfer) {
        C.COLOR_TRANSFER_ST2084 -> plan.hdrBadge ?: "HDR10 (PQ)"
        C.COLOR_TRANSFER_HLG -> "HLG"
        else -> plan.hdrBadge ?: "SDR"
    }

    val liveAudioChannels = when (audioFormat?.channelCount) {
        8 -> "7.1"
        6 -> "5.1"
        2 -> "2.0"
        else -> if ((audioFormat?.channelCount ?: 0) > 0) "${audioFormat?.channelCount}ch" else "AUTO"
    }

    val diagnostics = StreamDiagnosticsSnapshot(
        playMethod = if (isTranscoding) "Emby HLS 转码" else "Emby 原画直连",
        container = plan.container,
        resolution = if (videoFormat != null && videoFormat.width > 0) "${videoFormat.width}×${videoFormat.height}" else liveResolution,
        fps = liveFps,
        videoCodec = videoFormat?.sampleMimeType?.substringAfter("/")?.uppercase(Locale.US) ?: plan.videoCodec,
        colorRange = liveColorRange,
        audioCodec = audioFormat?.sampleMimeType?.substringAfter("/")?.uppercase(Locale.US) ?: plan.audioCodec,
        audioChannels = liveAudioChannels,
        bitrateBps = (videoFormat?.bitrate?.takeIf { it > 0 }?.toLong()) ?: plan.bitrateBps,
        bufferedSec = ((bufferedPosMs - currentPosMs).coerceAtLeast(0L)) / 1000L,
        droppedFrames = droppedFrames
    )

    val audioTracks = remember(liveTracks) { extractTrackOptions(liveTracks, C.TRACK_TYPE_AUDIO) }
    val subtitleTracks = remember(liveTracks) { extractTrackOptions(liveTracks, C.TRACK_TYPE_TEXT) }
    val subtitlesDisabled = remember(liveTracks) {
        exoPlayer.trackSelectionParameters.disabledTrackTypes.contains(C.TRACK_TYPE_TEXT)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isLocked) {
                detectTapGestures(
                    onTap = {
                        if (skipNextTap) {
                            skipNextTap = false
                        } else {
                            showControls = !showControls
                        }
                    },
                    onPress = {
                        // 官方手势：按住画面 350ms = 临时 2x 倍速，松开恢复
                        if (isLocked) {
                            tryAwaitRelease()
                            return@detectTapGestures
                        }
                        val stillHeld = withTimeoutOrNull(350L) { tryAwaitRelease() } == null
                        if (stillHeld) {
                            skipNextTap = true
                            exoPlayer.playbackParameters = PlaybackParameters(2f)
                            gestureHudIcon = Icons.Rounded.FastForward
                            gestureHudText = "2x 倍速播放中"
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            tryAwaitRelease()
                            exoPlayer.playbackParameters = PlaybackParameters(playbackSpeed)
                            gestureHudText = null
                        }
                    },
                    onDoubleTap = { offset ->
                        if (isLocked) return@detectTapGestures
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        val width = size.width
                        if (offset.x < width * 0.35f) {
                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                            exoPlayer.seekTo(target)
                            currentPosMs = target
                            gestureHudIcon = Icons.Rounded.Replay10
                            gestureHudText = "快退 10 秒"
                        } else if (offset.x > width * 0.65f) {
                            val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs.coerceAtLeast(1L))
                            exoPlayer.seekTo(target)
                            currentPosMs = target
                            gestureHudIcon = Icons.Rounded.FastForward
                            gestureHudText = "快进 10 秒"
                        } else {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        }
                    }
                )
            }
            .pointerInput(isLocked, durationMs) {
                var dragMode = 0 // 1 = horizontal seek, 2 = left brightness, 3 = right volume
                var initialSeekPos = 0L
                var accumX = 0f
                val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val maxVol = audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15
                var startVol = 0f
                var startBrightness = 0.5f

                detectDragGestures(
                    onDragStart = { startOffset ->
                        if (isLocked) return@detectDragGestures
                        dragMode = 0
                        accumX = 0f
                        initialSeekPos = exoPlayer.currentPosition
                        startVol = (audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 5).toFloat()
                        startBrightness = activity?.window?.attributes?.screenBrightness
                            ?.takeIf { it >= 0f } ?: 0.5f
                        if (startOffset.x < size.width / 2f) {
                            dragMode = -2 // candidate left
                        } else {
                            dragMode = -3 // candidate right
                        }
                    },
                    onDragEnd = {
                        if (dragMode == 1 && isScrubbing) {
                            exoPlayer.seekTo(scrubTargetMs)
                            currentPosMs = scrubTargetMs
                        }
                        isScrubbing = false
                        dragMode = 0
                        gestureHudText = null
                    },
                    onDragCancel = {
                        isScrubbing = false
                        dragMode = 0
                        gestureHudText = null
                    },
                    onDrag = { change, dragAmount ->
                        if (isLocked) return@detectDragGestures
                        change.consume()
                        if (dragMode < 0) {
                            dragMode = if (abs(dragAmount.x) > abs(dragAmount.y) * 1.2f) {
                                1
                            } else {
                                -dragMode
                            }
                        }
                        when (dragMode) {
                            1 -> {
                                isScrubbing = true
                                accumX += dragAmount.x
                                val deltaMs = (accumX / size.width.coerceAtLeast(1) * 90_000f).toLong()
                                scrubTargetMs = (initialSeekPos + deltaMs).coerceIn(0L, durationMs.coerceAtLeast(1L))
                                gestureHudIcon = Icons.Rounded.FastForward
                                gestureHudText = "${formatTimestamp(scrubTargetMs)} / ${formatTimestamp(durationMs)}"
                            }
                            2 -> {
                                startBrightness = (startBrightness - dragAmount.y / size.height.coerceAtLeast(1) * 1.4f)
                                    .coerceIn(0.02f, 1.0f)
                                activity?.window?.let { win ->
                                    val params = win.attributes
                                    params.screenBrightness = startBrightness
                                    win.attributes = params
                                }
                                gestureHudIcon = Icons.Rounded.Brightness6
                                gestureHudText = "亮度 ${(startBrightness * 100).toInt()}%"
                            }
                            3 -> {
                                startVol = (startVol - dragAmount.y / size.height.coerceAtLeast(1) * maxVol * 1.4f)
                                    .coerceIn(0f, maxVol.toFloat())
                                audioManager?.setStreamVolume(AudioManager.STREAM_MUSIC, startVol.toInt(), 0)
                                gestureHudIcon = Icons.Rounded.VolumeUp
                                gestureHudText = "音量 ${((startVol / maxVol.coerceAtLeast(1)) * 100).toInt()}%"
                            }
                        }
                    }
                )
            }
    ) {
        // Real Media3 PlayerView Surface
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = exoPlayer
                    resizeMode = scaleOption.resizeMode
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.player = exoPlayer
                view.resizeMode = scaleOption.resizeMode
                view.subtitleView?.apply {
                    setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, preferences.subtitleFontSizeSp)
                    setBottomPaddingFraction(preferences.subtitleBottomPaddingFraction)
                    val textColor = runCatching {
                        AndroidColor.parseColor(preferences.subtitleColorHex)
                    }.getOrDefault(AndroidColor.WHITE)
                    setStyle(
                        CaptionStyleCompat(
                            textColor,
                            AndroidColor.TRANSPARENT,
                            AndroidColor.TRANSPARENT,
                            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                            AndroidColor.BLACK,
                            null
                        )
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Buffering spinner
        if (isBuffering && playbackError == null) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Auto-clear transient double-tap HUD
        LaunchedEffect(gestureHudText, isScrubbing) {
            if (gestureHudText != null && !isScrubbing) {
                delay(900L)
                gestureHudText = null
            }
        }

        // Gesture HUD Pill
        AnimatedVisibility(
            visible = gestureHudText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.Black.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    gestureHudIcon?.let {
                        Icon(it, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = gestureHudText.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Diagnostics HUD
        if (showDiagnostics) {
            StreamDiagnosticsOverlay(
                snapshot = diagnostics,
                onClose = { showDiagnostics = false },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 64.dp, end = 16.dp)
            )
        }

        // Playback Error Recovery Banner
        playbackError?.let { err ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = Color.Black.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("播放流解码遇到异常", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(err, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.75f))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!isTranscoding) {
                            Button(
                                onClick = {
                                    playbackError = null
                                    viewModel.switchToTranscodeFallback(currentPosMs)
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("切换 Emby 转码播放")
                            }
                        }
                        Button(
                            onClick = {
                                playbackError = null
                                exoPlayer.prepare()
                                exoPlayer.play()
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("重试播放")
                        }
                    }
                }
            }
        }

        // Rex-Style Frosted Cinema Control Overlay
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            if (isLocked) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 24.dp)
                    ) {
                        IconButton(onClick = { isLocked = false }) {
                            Icon(Icons.Rounded.Lock, contentDescription = "解锁屏幕", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    // SenPlayer 风格控制层（参考官方截图 store_cn_17）
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                                )
                            )
                            .statusBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("player_back_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "退出播放", tint = Color.White)
                            }
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { showDiagnostics = !showDiagnostics }) {
                                Icon(
                                    Icons.Rounded.Info,
                                    contentDescription = "播放流诊断",
                                    tint = if (showDiagnostics) MaterialTheme.colorScheme.primary else Color.White
                                )
                            }
                            IconButton(
                                onClick = {
                                    activity?.let { act ->
                                        val isLand = act.resources.configuration.orientation ==
                                            android.content.res.Configuration.ORIENTATION_LANDSCAPE
                                        act.requestedOrientation = if (isLand) {
                                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                                        } else {
                                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.ScreenRotation, contentDescription = "切换横竖屏", tint = Color.White)
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                                IconButton(
                                    onClick = {
                                        val params = PictureInPictureParams.Builder()
                                            .setAspectRatio(Rational(16, 9))
                                            .build()
                                        activity.enterPictureInPictureMode(params)
                                    }
                                ) {
                                    Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = "画中画", tint = Color.White)
                                }
                            }
                        }
                    }

                    // 底部控制区：左下技术信息 + 右侧功能行 + 中央按钮组 + 进度条
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.86f))
                                )
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = listOfNotNull(
                                    liveResolution,
                                    diagnostics.videoCodec,
                                    liveColorRange.takeIf { it != "SDR" },
                                    "${diagnostics.audioCodec} $liveAudioChannels",
                                    if (isTranscoding) "HLS 转码" else "直连原画"
                                ).joinToString("  ·  "),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("player_tech_info")
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(0.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { isLocked = true }) {
                                    Icon(Icons.Rounded.LockOpen, contentDescription = "锁定控制", tint = Color.White)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.testTag("player_stream_mode_button")
                                ) {
                                    Text(
                                        text = if (isTranscoding) "切回直连" else "切换转码",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 7.dp)
                                            .pointerInput(Unit) {
                                                detectTapGestures {
                                                    viewModel.toggleStreamMode(exoPlayer.currentPosition)
                                                }
                                            }
                                    )
                                }
                                if (plan.nextEpisodeId != null) {
                                    IconButton(
                                        onClick = {
                                            viewModel.reportStopped(exoPlayer.currentPosition)
                                            viewModel.loadItem(plan.nextEpisodeId, null, null, 0L)
                                        }
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "下一集", tint = Color.White)
                                    }
                                }
                                IconButton(
                                    onClick = { showAudioSheet = true },
                                    modifier = Modifier.testTag("player_audio_tracks_button")
                                ) {
                                    Icon(Icons.Rounded.Audiotrack, contentDescription = "音轨选择", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { showSubtitleSheet = true },
                                    modifier = Modifier.testTag("player_subtitle_tracks_button")
                                ) {
                                    Icon(Icons.Rounded.Subtitles, contentDescription = "字幕选择", tint = Color.White)
                                }
                                IconButton(
                                    onClick = { showOptionsSheet = true },
                                    modifier = Modifier.testTag("player_options_button")
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = "倍速与画面设置", tint = Color.White)
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        // 中央播放按钮组（SenPlayer：底部居中）
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                IconButton(
                                    onClick = {
                                        val t = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                        exoPlayer.seekTo(t)
                                        currentPosMs = t
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Replay10,
                                        contentDescription = "快退10秒",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(26.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(64.dp)
                            ) {
                                IconButton(
                                    onClick = { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                                    modifier = Modifier.testTag("player_play_pause_button")
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = if (isPlaying) "暂停" else "播放",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(26.dp))
                            Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                                IconButton(
                                    onClick = {
                                        val t = (exoPlayer.currentPosition + 30_000L).coerceAtMost(durationMs.coerceAtLeast(1L))
                                        exoPlayer.seekTo(t)
                                        currentPosMs = t
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Forward30,
                                        contentDescription = "快进30秒",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        val sliderMax = durationMs.coerceAtLeast(1L).toFloat()
                        val displayPos = if (isScrubbing) scrubTargetMs else currentPosMs
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = formatTimestamp(displayPos),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                            Slider(
                                value = displayPos.toFloat().coerceIn(0f, sliderMax),
                                onValueChange = {
                                    isScrubbing = true
                                    scrubTargetMs = it.toLong()
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                },
                                onValueChangeFinished = {
                                    isScrubbing = false
                                    exoPlayer.seekTo(scrubTargetMs)
                                    currentPosMs = scrubTargetMs
                                },
                                valueRange = 0f..sliderMax,
                                colors = SliderDefaults.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp)
                            )
                            Text(
                                text = formatTimestamp(durationMs),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAudioSheet) {
        TrackSelectionSheet(
            title = "选择音轨",
            tracks = audioTracks,
            allowDisable = false,
            isDisabled = false,
            onDisable = {},
            onSelect = { opt ->
                applyTrackSelection(exoPlayer, liveTracks, C.TRACK_TYPE_AUDIO, opt)
                showAudioSheet = false
            },
            onDismiss = { showAudioSheet = false }
        )
    }

    if (showSubtitleSheet) {
        TrackSelectionSheet(
            title = "选择字幕",
            tracks = subtitleTracks,
            allowDisable = true,
            isDisabled = subtitlesDisabled,
            onDisable = {
                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                    .build()
                showSubtitleSheet = false
            },
            onSelect = { opt ->
                applyTrackSelection(exoPlayer, liveTracks, C.TRACK_TYPE_TEXT, opt)
                showSubtitleSheet = false
            },
            onImportExternalSubtitle = {
                subtitlePickerLauncher.launch(arrayOf("*/*"))
            },
            onDismiss = { showSubtitleSheet = false }
        )
    }

    if (showOptionsSheet) {
        PlaybackOptionsSheet(
            currentSpeed = playbackSpeed,
            currentScale = scaleOption,
            subtitleSizeSp = preferences.subtitleFontSizeSp,
            subtitleColorHex = preferences.subtitleColorHex,
            subtitleBottomFraction = preferences.subtitleBottomPaddingFraction,
            onSpeedChange = { speed ->
                playbackSpeed = speed
                exoPlayer.playbackParameters = PlaybackParameters(speed)
            },
            onScaleChange = { scaleOption = it },
            onSubtitleStyleChange = { size, color, bottom ->
                viewModel.saveSubtitleStyle(size, color, bottom)
            },
            onDismiss = { showOptionsSheet = false }
        )
    }
}

private fun extractTrackOptions(tracks: Tracks, trackType: Int): List<SelectableTrackOption> {
    val result = mutableListOf<SelectableTrackOption>()
    tracks.groups.forEachIndexed { groupIdx, group ->
        if (group.type == trackType) {
            for (trackIdx in 0 until group.length) {
                val format = group.getTrackFormat(trackIdx)
                val label = format.label?.takeIf { it.isNotBlank() }
                    ?: format.language?.uppercase(Locale.US)
                    ?: "轨道 ${result.size + 1}"
                val sub = listOfNotNull(
                    format.language?.uppercase(Locale.US),
                    format.sampleMimeType?.substringAfter("/")?.uppercase(Locale.US),
                    format.channelCount.takeIf { it > 0 }?.let { "${it}ch" }
                ).joinToString(" · ")
                result.add(
                    SelectableTrackOption(
                        id = "${groupIdx}_$trackIdx",
                        label = label,
                        subtitle = sub,
                        isSelected = group.isTrackSelected(trackIdx),
                        groupIndex = groupIdx,
                        trackIndex = trackIdx
                    )
                )
            }
        }
    }
    return result
}

private fun applyTrackSelection(
    player: ExoPlayer,
    tracks: Tracks,
    trackType: Int,
    option: SelectableTrackOption
) {
    val group = tracks.groups.getOrNull(option.groupIndex) ?: return
    val params = player.trackSelectionParameters
        .buildUpon()
        .setTrackTypeDisabled(trackType, false)
        .clearOverridesOfType(trackType)
        .addOverride(TrackSelectionOverride(group.mediaTrackGroup, listOf(option.trackIndex)))
        .build()
    player.trackSelectionParameters = params
}

private fun guessSubtitleMime(context: Context, uri: Uri): String {
    val name = uri.lastPathSegment?.lowercase(Locale.US).orEmpty()
    val resolvedMime = context.contentResolver.getType(uri).orEmpty()
    return when {
        name.endsWith(".ass") || name.endsWith(".ssa") -> MimeTypes.TEXT_SSA
        name.endsWith(".vtt") -> MimeTypes.TEXT_VTT
        name.endsWith(".srt") -> MimeTypes.APPLICATION_SUBRIP
        resolvedMime.contains("vtt") -> MimeTypes.TEXT_VTT
        else -> MimeTypes.APPLICATION_SUBRIP
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
