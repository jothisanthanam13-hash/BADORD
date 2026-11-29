package com.example.ui.screens

import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.Surface
import android.view.TextureView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.model.FormOverlayLine
import com.example.ui.theme.BadordThemeExtras
import com.example.ui.theme.ElectricBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2

/**
 * Local Slow-Mo Form Scrubber:
 * - Zero-permission local video picker (strictly local playback, never uploaded)
 * - 0.25x, 0.5x, 0.75x, 1x playback speeds
 * - Frame-step controls (-0.05s / +0.05s)
 * - A-to-B Loop start/end markers
 * - Transparent Form Drawing Overlay Canvas synced strictly to the video frame size,
 *   allowing straight reference lines with Undo and Clear buttons
 */
@Composable
fun VideoScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val extras = BadordThemeExtras.colors

    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoError by remember { mutableStateOf<String?>(null) }
    var isPrepared by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableIntStateOf(0) }
    var currentPosMs by remember { mutableIntStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var videoAspectRatio by remember { mutableFloatStateOf(16f / 9f) }

    // A-to-B loop state
    var loopStartMs by remember { mutableStateOf<Int?>(null) }
    var loopEndMs by remember { mutableStateOf<Int?>(null) }
    var isLoopActive by remember { mutableStateOf(false) }

    // Form Drawing Overlay state (normalized 0f..1f coordinates synced to exact video canvas size)
    var drawModeEnabled by remember { mutableStateOf(true) }
    var selectedColorIdx by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val drawnLines = remember { mutableStateListOf<FormOverlayLine>() }
    var activeDragLine by remember { mutableStateOf<FormOverlayLine?>(null) }

    // MediaPlayer + Surface references cleaned up on unmount or URI change
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var surfaceRef by remember { mutableStateOf<Surface?>(null) }

    fun releasePlayer() {
        runCatching {
            mediaPlayerRef?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayerRef = null
        isPrepared = false
        isPlaying = false
    }

    fun seekExact(targetMs: Int) {
        val mp = mediaPlayerRef ?: return
        if (!isPrepared) return
        val clamped = targetMs.coerceIn(0, durationMs.coerceAtLeast(0))
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                mp.seekTo(clamped.toLong(), MediaPlayer.SEEK_CLOSEST)
            } else {
                mp.seekTo(clamped)
            }
            currentPosMs = clamped
        }
    }

    fun applySpeed(speed: Float) {
        playbackSpeed = speed
        val mp = mediaPlayerRef ?: return
        if (!isPrepared) return
        runCatching {
            val wasPlaying = mp.isPlaying
            mp.playbackParams = mp.playbackParams.setSpeed(speed)
            if (!wasPlaying && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayerRef ?: return
        if (!isPrepared) return
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                val a = loopStartMs
                val b = loopEndMs
                if (isLoopActive && a != null && b != null && b > a && (currentPosMs < a || currentPosMs >= b)) {
                    seekExact(a)
                }
                mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed)
                mp.start()
                isPlaying = true
            }
        }
    }

    fun stepFrame(deltaMs: Int) {
        val mp = mediaPlayerRef ?: return
        if (!isPrepared) return
        if (mp.isPlaying) {
            runCatching { mp.pause() }
            isPlaying = false
        }
        seekExact(currentPosMs + deltaMs)
    }

    fun loadNewVideo(uri: Uri) {
        releasePlayer()
        videoError = null
        durationMs = 0
        currentPosMs = 0
        loopStartMs = null
        loopEndMs = null
        isLoopActive = false
        drawnLines.clear()
        activeDragLine = null
        videoUri = uri
    }

    // Zero-permission Android Photo Picker for local videos
    val videoPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            loadNewVideo(uri)
        }
    }

    // Secondary SAF document picker for local video files outside gallery
    val videoDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            loadNewVideo(uri)
        }
    }

    // Clean up MediaPlayer and Surface on unmount (e.g., tab switch or screen exit)
    DisposableEffect(Unit) {
        onDispose {
            releasePlayer()
            runCatching { surfaceRef?.release() }
            surfaceRef = null
            videoUri = null
        }
    }

    // Prepare MediaPlayer whenever a valid URI and TextureView Surface are ready
    LaunchedEffect(videoUri, surfaceRef) {
        val uri = videoUri
        val surface = surfaceRef
        if (uri == null || surface == null) return@LaunchedEffect

        releasePlayer()
        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(context, uri)
                setSurface(surface)
                isLooping = false
                setOnVideoSizeChangedListener { _, width, height ->
                    if (width > 0 && height > 0) {
                        videoAspectRatio = (width.toFloat() / height.toFloat()).coerceIn(0.45f, 2.4f)
                    }
                }
                setOnPreparedListener { preparedMp ->
                    durationMs = preparedMp.duration.coerceAtLeast(0)
                    currentPosMs = 0
                    isPrepared = true
                    videoError = null
                    runCatching {
                        preparedMp.seekTo(1)
                    }
                }
                setOnCompletionListener {
                    val a = loopStartMs
                    val b = loopEndMs
                    if (isLoopActive && a != null && b != null && b > a) {
                        seekExact(a)
                        runCatching {
                            start()
                            isPlaying = true
                        }
                    } else {
                        isPlaying = false
                        currentPosMs = durationMs
                    }
                }
                setOnErrorListener { _, _, _ ->
                    videoError = "Unable to decode this video file locally."
                    isPlaying = false
                    true
                }
                prepareAsync()
            }
            mediaPlayerRef = mp
        }.onFailure {
            videoError = "Could not open selected local video file."
        }
    }

    // High-frequency playback position + A-to-B loop monitor
    LaunchedEffect(isPlaying, isLoopActive, loopStartMs, loopEndMs) {
        while (isActive && isPlaying) {
            val mp = mediaPlayerRef
            if (mp != null && isPrepared) {
                runCatching {
                    val pos = mp.currentPosition
                    currentPosMs = pos
                    val a = loopStartMs
                    val b = loopEndMs
                    if (isLoopActive && a != null && b != null && b > a + 100 && pos >= b) {
                        seekExact(a)
                    }
                }
            }
            delay(30L)
        }
    }

    val lineColors = listOf(ElectricBlue, Color(0xFFFAFAFA), Color(0xFFEF4444))
    val lineColorNames = listOf("Blue", "White", "Red")

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("video_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "video_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "LOCAL FORM SCRUBBER",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.accent
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Slow-Mo Video",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "100% ON-DEVICE",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted
                )
            }
        }

        // Local Video Picker Bar
        item(key = "video_picker_bar") {
            SectionBorderCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {
                            videoPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("video_pick_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extras.accent,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VideoFile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (videoUri == null) stringResource(R.string.action_pick_video) else "Change Video",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                            .clickable { videoDocLauncher.launch(arrayOf("video/*")) }
                            .padding(horizontal = 12.dp)
                            .testTag("video_browse_files_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FolderOpen,
                            contentDescription = "Browse video files",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (videoUri != null) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.background)
                                .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                                .clickable {
                                    releasePlayer()
                                    videoUri = null
                                    drawnLines.clear()
                                    activeDragLine = null
                                }
                                .padding(horizontal = 12.dp)
                                .testTag("video_unload_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close video",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                if (videoError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = videoError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }

        // Video Stage + Synced Form Drawing Canvas Overlay
        item(key = "video_stage") {
            SectionBorderCard(highlighted = videoUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(if (videoUri != null) videoAspectRatio else 16f / 9f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF09090B))
                        .border(1.dp, extras.border, RoundedCornerShape(8.dp))
                        .onSizeChanged { canvasSize = it }
                        .testTag("video_player_stage"),
                    contentAlignment = Alignment.Center
                ) {
                    if (videoUri != null) {
                        AndroidView(
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(
                                            st: SurfaceTexture,
                                            width: Int,
                                            height: Int
                                        ) {
                                            surfaceRef = Surface(st)
                                        }

                                        override fun onSurfaceTextureSizeChanged(
                                            st: SurfaceTexture,
                                            width: Int,
                                            height: Int
                                        ) = Unit

                                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                            releasePlayer()
                                            surfaceRef?.release()
                                            surfaceRef = null
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VideoFile,
                                contentDescription = null,
                                tint = extras.accent,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "Select a local swing or footwork clip",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFFAFAFA)
                            )
                            Text(
                                text = "Plays strictly on-device. Pause anytime to draw straight reference lines over your posture.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFA1A1AA)
                            )
                        }
                    }

                    // Transparent Form Drawing Overlay Canvas strictly synced to video stage dimensions
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(drawModeEnabled, selectedColorIdx, canvasSize) {
                                if (!drawModeEnabled) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { startOffset ->
                                        val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                        val nx = (startOffset.x / w).coerceIn(0f, 1f)
                                        val ny = (startOffset.y / h).coerceIn(0f, 1f)
                                        activeDragLine = FormOverlayLine(
                                            startX = nx,
                                            startY = ny,
                                            endX = nx,
                                            endY = ny,
                                            colorIndex = selectedColorIdx
                                        )
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val w = canvasSize.width.coerceAtLeast(1).toFloat()
                                        val h = canvasSize.height.coerceAtLeast(1).toFloat()
                                        val cur = activeDragLine ?: return@detectDragGestures
                                        activeDragLine = cur.copy(
                                            endX = (change.position.x / w).coerceIn(0f, 1f),
                                            endY = (change.position.y / h).coerceIn(0f, 1f)
                                        )
                                    },
                                    onDragEnd = {
                                        activeDragLine?.let { line ->
                                            val dx = abs(line.endX - line.startX)
                                            val dy = abs(line.endY - line.startY)
                                            if (dx > 0.015f || dy > 0.015f) {
                                                drawnLines.add(line)
                                            }
                                        }
                                        activeDragLine = null
                                    },
                                    onDragCancel = {
                                        activeDragLine = null
                                    }
                                )
                            }
                            .testTag("form_drawing_canvas")
                    ) {
                        val allLines = buildList {
                            addAll(drawnLines)
                            activeDragLine?.let { add(it) }
                        }
                        allLines.forEach { line ->
                            val start = Offset(line.startX * size.width, line.startY * size.height)
                            val end = Offset(line.endX * size.width, line.endY * size.height)
                            val strokeColor = lineColors.getOrElse(line.colorIndex) { ElectricBlue }

                            drawLine(
                                color = strokeColor,
                                start = start,
                                end = end,
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = strokeColor, radius = 4.dp.toPx(), center = start)
                            drawCircle(color = strokeColor, radius = 4.dp.toPx(), center = end)
                        }
                    }

                    // Live overlay angle badge while drawing or showing last line angle
                    val referenceLine = activeDragLine ?: drawnLines.lastOrNull()
                    if (referenceLine != null && canvasSize.width > 0 && canvasSize.height > 0) {
                        val dx = (referenceLine.endX - referenceLine.startX) * canvasSize.width
                        val dy = (referenceLine.startY - referenceLine.endY) * canvasSize.height
                        val angleDeg = Math.toDegrees(atan2(abs(dy.toDouble()), abs(dx.toDouble()))).toInt()
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xCC09090B))
                                .border(1.dp, extras.accent, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "$angleDeg°",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Scrubber Timeline + Timestamp Readout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = formatVideoTime(currentPosMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.accent,
                        modifier = Modifier.testTag("video_current_time")
                    )
                    Text(
                        text = "${playbackSpeed}x",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.textMuted
                    )
                    Text(
                        text = formatVideoTime(durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textMuted
                    )
                }

                Slider(
                    value = if (durationMs > 0) currentPosMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f,
                    onValueChange = { pos -> seekExact(pos.toInt()) },
                    valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                    enabled = isPrepared && durationMs > 0,
                    colors = SliderDefaults.colors(
                        thumbColor = extras.accent,
                        activeTrackColor = extras.accent,
                        inactiveTrackColor = extras.border
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_scrubber_slider")
                )

                // Play/Pause + Frame-Step (-0.05s / +0.05s) Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StepActionTile(
                        icon = Icons.Filled.FastRewind,
                        label = "-0.05s",
                        enabled = isPrepared,
                        onClick = { stepFrame(-50) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("video_step_back_button")
                    )

                    Button(
                        onClick = { togglePlayPause() },
                        enabled = isPrepared,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("video_play_pause_button"),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = extras.accent,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Pause video" else "Play video",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isPlaying) "Pause" else "Play",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    StepActionTile(
                        icon = Icons.Filled.FastForward,
                        label = "+0.05s",
                        enabled = isPrepared,
                        onClick = { stepFrame(50) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("video_step_forward_button")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Speed Selector (0.25x, 0.5x, 0.75x, 1x)
                Text(
                    text = "PLAYBACK SPEED",
                    style = MaterialTheme.typography.labelSmall,
                    color = extras.textMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.25f to "0.25x", 0.5f to "0.5x", 0.75f to "0.75x", 1.0f to "1x").forEach { (speedVal, label) ->
                        val active = abs(playbackSpeed - speedVal) < 0.01f
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) extras.accent else MaterialTheme.colorScheme.background)
                                .border(
                                    1.dp,
                                    if (active) extras.accent else extras.border,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { applySpeed(speedVal) }
                                .testTag("video_speed_${label.replace(".", "_")}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // A-to-B Loop Controls Card
        item(key = "ab_loop_card") {
            SectionBorderCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "A-TO-B LOOP MARKERS",
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.textMuted
                    )
                    Text(
                        text = "A: ${loopStartMs?.let(::formatVideoTime) ?: "--"}  ·  B: ${loopEndMs?.let(::formatVideoTime) ?: "--"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLoopActive) extras.accent else extras.textSecondary
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LoopControlTile(
                        label = "Set A",
                        active = loopStartMs != null,
                        enabled = isPrepared,
                        onClick = {
                            loopStartMs = currentPosMs
                            val b = loopEndMs
                            if (b != null && b <= currentPosMs) {
                                loopEndMs = null
                                isLoopActive = false
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("video_set_a_button")
                    )
                    LoopControlTile(
                        label = "Set B",
                        active = loopEndMs != null,
                        enabled = isPrepared,
                        onClick = {
                            val start = loopStartMs ?: 0
                            if (currentPosMs > start) {
                                loopEndMs = currentPosMs
                                isLoopActive = true
                            } else {
                                loopStartMs = currentPosMs
                                loopEndMs = (currentPosMs + 1000).coerceAtMost(durationMs)
                                isLoopActive = true
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("video_set_b_button")
                    )
                    val canLoop = loopStartMs != null && loopEndMs != null && (loopEndMs ?: 0) > (loopStartMs ?: 0)
                    Row(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isLoopActive && canLoop) extras.accent else MaterialTheme.colorScheme.background)
                            .border(
                                1.dp,
                                if (isLoopActive && canLoop) extras.accent else extras.border,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable(enabled = canLoop) {
                                isLoopActive = !isLoopActive
                                if (isLoopActive) {
                                    loopStartMs?.let { seekExact(it) }
                                }
                            }
                            .testTag("video_toggle_ab_loop_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Repeat,
                            contentDescription = null,
                            tint = if (isLoopActive && canLoop) Color.White else extras.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (isLoopActive && canLoop) "Loop ON" else "Loop",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isLoopActive && canLoop) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    LoopControlTile(
                        label = "Reset",
                        active = false,
                        enabled = loopStartMs != null || loopEndMs != null,
                        onClick = {
                            loopStartMs = null
                            loopEndMs = null
                            isLoopActive = false
                        },
                        modifier = Modifier
                            .weight(0.9f)
                            .testTag("video_clear_loop_button")
                    )
                }
            }
        }

        // Form Drawing Overlay Toolbar Card
        item(key = "drawing_toolbar") {
            SectionBorderCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "FORM DRAWING OVERLAY",
                            style = MaterialTheme.typography.labelMedium,
                            color = extras.textMuted
                        )
                        Text(
                            text = "Drag across video to draw straight posture lines (${drawnLines.size})",
                            style = MaterialTheme.typography.bodySmall,
                            color = extras.textSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Toggle Draw Lines Mode
                    Row(
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (drawModeEnabled) extras.accent else MaterialTheme.colorScheme.background)
                            .border(
                                1.dp,
                                if (drawModeEnabled) extras.accent else extras.border,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { drawModeEnabled = !drawModeEnabled }
                            .padding(horizontal = 10.dp)
                            .testTag("video_draw_mode_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = null,
                            tint = if (drawModeEnabled) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (drawModeEnabled) "Draw ON" else "Draw OFF",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (drawModeEnabled) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // Undo Button
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                            .clickable(enabled = drawnLines.isNotEmpty()) {
                                if (drawnLines.isNotEmpty()) drawnLines.removeAt(drawnLines.lastIndex)
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("video_draw_undo_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = stringResource(R.string.action_undo),
                            tint = if (drawnLines.isNotEmpty()) MaterialTheme.colorScheme.onSurface else extras.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.action_undo),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (drawnLines.isNotEmpty()) MaterialTheme.colorScheme.onSurface else extras.textMuted
                        )
                    }

                    // Clear Button
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.background)
                            .border(1.dp, extras.border, RoundedCornerShape(6.dp))
                            .clickable(enabled = drawnLines.isNotEmpty()) {
                                drawnLines.clear()
                                activeDragLine = null
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("video_draw_clear_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = stringResource(R.string.action_clear),
                            tint = if (drawnLines.isNotEmpty()) MaterialTheme.colorScheme.onSurface else extras.textMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.action_clear),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (drawnLines.isNotEmpty()) MaterialTheme.colorScheme.onSurface else extras.textMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(thickness = 1.dp, color = extras.border)
                Spacer(modifier = Modifier.height(10.dp))

                // Reference Line Color Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LINE COLOR",
                        style = MaterialTheme.typography.labelSmall,
                        color = extras.textMuted
                    )
                    lineColors.forEachIndexed { idx, swatch ->
                        val active = selectedColorIdx == idx
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) extras.accentSoft else MaterialTheme.colorScheme.background)
                                .border(
                                    1.dp,
                                    if (active) extras.accent else extras.border,
                                    RoundedCornerShape(6.dp)
                                )
                                .clickable { selectedColorIdx = idx }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("video_line_color_$idx"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(swatch)
                                    .border(1.dp, extras.borderStrong, RoundedCornerShape(2.dp))
                            )
                            Text(
                                text = lineColorNames[idx],
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item(key = "video_bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StepActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.background)
            .border(1.dp, extras.border, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface else extras.textMuted,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else extras.textMuted
        )
    }
}

@Composable
private fun LoopControlTile(
    label: String,
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extras = BadordThemeExtras.colors
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) extras.accentSoft else MaterialTheme.colorScheme.background)
            .border(
                1.dp,
                if (active) extras.accent else extras.border,
                RoundedCornerShape(6.dp)
            )
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = when {
                !enabled -> extras.textMuted
                active -> extras.accent
                else -> MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

private fun formatVideoTime(ms: Int): String {
    val safeMs = ms.coerceAtLeast(0)
    val totalSec = safeMs / 1000
    val mins = totalSec / 60
    val secs = totalSec % 60
    val hundredths = (safeMs % 1000) / 10
    return String.format(Locale.US, "%02d:%02d.%02d", mins, secs, hundredths)
}
