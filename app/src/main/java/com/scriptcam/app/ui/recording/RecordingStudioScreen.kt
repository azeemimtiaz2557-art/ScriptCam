package com.scriptcam.app.ui.recording

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.data.AppPrefs
import com.scriptcam.app.data.FONT_STEPS
import com.scriptcam.app.data.PrefKeys
import com.scriptcam.app.data.SPEED_STEPS
import com.scriptcam.app.ui.components.GlassCircleButton
import com.scriptcam.app.ui.components.glassSurface
import com.scriptcam.app.ui.theme.ScriptCamPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val FontSteps = FONT_STEPS
private val SpeedSteps = SPEED_STEPS
// Index matches TEXT_COLOR_NAMES. null means the theme's normal text color.
private val TextColors: List<Color?> = listOf(null, Color(0xFFFFD60A), Color(0xFFA9D2FF), Color(0xFF34C759))
// Countdown before recording, in seconds. 0 means start at once.
private val TimerOptions = listOf(0, 3, 10)
// Zoom buttons: label and ratio.
private val ZoomLabels = listOf("0.5x", "1x", "2x")
private val ZoomValues = listOf(0.5f, 1f, 2f)
private val QualityLabels = listOf("HD 720p", "Full HD 1080p", "4K")

/**
 * Recording studio: live camera, teleprompter with scroll, speed and font size,
 * camera controls (zoom, torch, grid, timer, exposure, focus), pause, camera switch
 * and recording saved to the gallery.
 */
@Composable
fun RecordingStudioScreen(
    palette: ScriptCamPalette,
    scriptText: String,
    onClose: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var hasCamera by remember { mutableStateOf(hasPermission(context, Manifest.permission.CAMERA)) }
    var hasAudio by remember { mutableStateOf(hasPermission(context, Manifest.permission.RECORD_AUDIO)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        hasCamera = result[Manifest.permission.CAMERA] == true
        hasAudio = result[Manifest.permission.RECORD_AUDIO] == true
    }
    LaunchedEffect(Unit) {
        if (!hasCamera || !hasAudio) {
            permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
        }
    }

    var captureState by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isPaused by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var useFront by remember { mutableStateOf(AppPrefs.bool(context, PrefKeys.FRONT, false)) }
    var mirror by remember { mutableStateOf(AppPrefs.bool(context, PrefKeys.MIRROR, false)) }
    var micOn by remember { mutableStateOf(AppPrefs.bool(context, PrefKeys.MIC, true)) }
    var scrolling by remember { mutableStateOf(false) }
    var speedIndex by remember { mutableIntStateOf(AppPrefs.int(context, PrefKeys.SPEED, 1)) }
    var fontIndex by remember { mutableIntStateOf(AppPrefs.int(context, PrefKeys.FONT, 1)) }
    var countdown by remember { mutableIntStateOf(0) }
    val textColorIndex = AppPrefs.int(context, PrefKeys.TEXT_COLOR, 0)
    val qualityIndex = AppPrefs.int(context, PrefKeys.QUALITY, 1).coerceIn(0, 2)

    // Camera controls.
    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var torchOn by remember { mutableStateOf(false) }
    var gridOn by remember { mutableStateOf(false) }
    var timerIndex by remember { mutableIntStateOf(1) }
    var showExposure by remember { mutableStateOf(false) }
    var exposureIndex by remember { mutableIntStateOf(0) }

    val scrollState = rememberScrollState()
    val speed = SpeedSteps[speedIndex]
    val isRecording = activeRecording != null

    // Timer counts only while recording and not paused.
    LaunchedEffect(activeRecording, isPaused) {
        while (activeRecording != null && !isPaused) {
            delay(1000)
            elapsedSeconds++
        }
    }

    // Teleprompter scroll loop. Restarts when speed or running state changes.
    LaunchedEffect(scrolling, speedIndex) {
        var pendingPixels = 0f
        while (scrolling) {
            pendingPixels += speed * 1.8f
            val whole = pendingPixels.toInt()
            if (whole > 0) {
                pendingPixels -= whole
                scrollState.scrollTo((scrollState.value + whole).coerceAtMost(scrollState.maxValue))
            }
            delay(16)
        }
    }

    // Starts the recording right away (called when the countdown finishes).
    val startNow: () -> Unit = {
        val capture = captureState
        if (capture != null) {
            statusText = null
            elapsedSeconds = 0
            isPaused = false
            scope.launch { scrollState.scrollTo(0) }
            activeRecording = startRecording(context, capture, hasAudio && micOn) { saved ->
                activeRecording = null
                isPaused = false
                scrolling = false
                statusText = if (saved) "Video saved to gallery" else "Recording could not be saved"
            }
            scrolling = true
        } else {
            statusText = "Camera is not ready yet"
        }
    }

    // Counts down before recording starts.
    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000)
            countdown -= 1
            if (countdown == 0) startNow()
        }
    }

    val onToggleRecord: () -> Unit = {
        val current = activeRecording
        when {
            current != null -> current.stop()
            countdown > 0 -> countdown = 0
            captureState == null -> statusText = "Camera is not ready yet"
            TimerOptions[timerIndex] == 0 -> startNow()
            else -> countdown = TimerOptions[timerIndex]
        }
    }

    val onTogglePause: () -> Unit = {
        val current = activeRecording
        if (current != null) {
            if (isPaused) current.resume() else current.pause()
            isPaused = !isPaused
            scrolling = !isPaused
        }
    }

    val onSwitchCamera: () -> Unit = {
        if (isRecording) {
            statusText = "Camera cannot be switched while recording"
        } else {
            useFront = !useFront
            // A new camera starts with default controls.
            torchOn = false
            zoomRatio = 1f
            exposureIndex = 0
            showExposure = false
        }
    }

    val onToggleTorch: () -> Unit = {
        val next = !torchOn
        boundCamera?.cameraControl?.enableTorch(next)
        torchOn = next
    }

    val onZoomPreset: (Float) -> Unit = { target ->
        val camera = boundCamera
        if (camera != null) {
            val zoom = camera.cameraInfo.zoomState.value
            val clamped = if (zoom != null) target.coerceIn(zoom.minZoomRatio, zoom.maxZoomRatio) else target
            camera.cameraControl.setZoomRatio(clamped)
            zoomRatio = clamped
        }
    }

    val expLower = boundCamera?.cameraInfo?.exposureState?.exposureCompensationRange?.lower ?: 0
    val expUpper = boundCamera?.cameraInfo?.exposureState?.exposureCompensationRange?.upper ?: 0

    val timerText = "%02d:%02d:%02d".format(
        elapsedSeconds / 3600,
        (elapsedSeconds / 60) % 60,
        elapsedSeconds % 60,
    )
    val readPercent = if (scrollState.maxValue > 0) {
        scrollState.value.toFloat() / scrollState.maxValue
    } else {
        0f
    }

    val backdrop = if (palette.isDark) {
        listOf(Color(0xFF111827), Color(0xFF080D18), Color(0xFF000000))
    } else {
        listOf(Color(0xFFEEF4FC), Color(0xFFDCEBFF), Color(0xFFC9DDF5))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(backdrop)),
    ) {
        if (hasCamera) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                useFront = useFront,
                qualityIndex = qualityIndex,
                onCaptureReady = { capture, camera ->
                    captureState = capture
                    boundCamera = camera
                },
                onBindError = { message ->
                    statusText = "Camera could not start: $message"
                    if (useFront) useFront = false
                },
                onZoomChanged = { zoomRatio = it },
            )
        } else {
            Text(
                text = "Camera permission needed. Tap here.",
                color = palette.muted,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .clickable {
                        permissionLauncher.launch(
                            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO),
                        )
                    }
                    .padding(24.dp),
            )
        }

        if (gridOn) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineColor = Color.White.copy(alpha = 0.35f)
                val stroke = 1.dp.toPx()
                for (i in 1..2) {
                    val x = size.width * i / 3f
                    val y = size.height * i / 3f
                    drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
                    drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
                }
            }
        }

        RecordingTopBar(
            palette = palette,
            onClose = onClose,
            timerText = timerText,
            qualityLabel = QualityLabels[qualityIndex],
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(start = 20.dp, end = 20.dp, top = 56.dp),
        )

        statusText?.let { status ->
            Text(
                text = status,
                color = palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 110.dp)
                    .glassSurface(palette, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }

        if (showExposure && expUpper > expLower) {
            Slider(
                value = exposureIndex.toFloat(),
                onValueChange = { value ->
                    exposureIndex = value.roundToInt()
                    boundCamera?.cameraControl?.setExposureCompensationIndex(exposureIndex)
                },
                valueRange = expLower.toFloat()..expUpper.toFloat(),
                steps = (expUpper - expLower - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = palette.accent,
                    activeTrackColor = palette.accent,
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = 64.dp, end = 64.dp, top = 160.dp),
            )
        }

        if (countdown > 0) {
            Text(
                text = "$countdown",
                color = palette.text,
                fontSize = 120.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        CameraRail(
            palette = palette,
            timerLabel = if (TimerOptions[timerIndex] == 0) "Off" else "${TimerOptions[timerIndex]}s",
            timerOn = TimerOptions[timerIndex] != 0,
            gridOn = gridOn,
            torchOn = torchOn,
            exposureOn = showExposure,
            onTimer = { timerIndex = (timerIndex + 1) % TimerOptions.size },
            onGrid = { gridOn = !gridOn },
            onTorch = onToggleTorch,
            onExposure = { showExposure = !showExposure },
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 120.dp, start = 14.dp),
        )

        ShotRail(
            palette = palette,
            speedLabel = "${speed}x",
            mirror = mirror,
            micOn = micOn,
            onFont = { fontIndex = (fontIndex + 1) % FontSteps.size },
            onSpeed = { speedIndex = (speedIndex + 1) % SpeedSteps.size },
            onMirror = { mirror = !mirror },
            onMic = { micOn = !micOn },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 200.dp, end = 14.dp),
        )

        ZoomRow(
            palette = palette,
            zoomRatio = zoomRatio,
            onPreset = onZoomPreset,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 376.dp),
        )

        Teleprompter(
            palette = palette,
            text = scriptText,
            fontSize = FontSteps[fontIndex],
            textColor = TextColors.getOrNull(textColorIndex),
            mirror = mirror,
            scrollState = scrollState,
            scrolling = scrolling,
            progress = readPercent,
            speedLabel = "${speed}x",
            onToggleScroll = { scrolling = !scrolling },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 124.dp),
        )

        RecordingDock(
            palette = palette,
            isRecording = isRecording,
            isPaused = isPaused,
            onToggleRecord = onToggleRecord,
            onTogglePause = onTogglePause,
            onSwitchCamera = onSwitchCamera,
            onOpenLibrary = onOpenLibrary,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 24.dp),
        )
    }
}

@Composable
private fun RecordingTopBar(
    palette: ScriptCamPalette,
    onClose: () -> Unit,
    timerText: String,
    qualityLabel: String,
    modifier: Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassCircleButton(Icons.Default.Close, "Close recording", palette, onClick = onClose)
        Spacer(Modifier.weight(1f))
        Row(
            modifier = Modifier
                .height(40.dp)
                .glassSurface(palette, RoundedCornerShape(20.dp))
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(palette.recDot),
            )
            Text(timerText, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.weight(1f))
        Box(
            modifier = Modifier
                .height(40.dp)
                .glassSurface(palette, RoundedCornerShape(20.dp))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(qualityLabel, color = palette.highlight, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CameraRail(
    palette: ScriptCamPalette,
    timerLabel: String,
    timerOn: Boolean,
    gridOn: Boolean,
    torchOn: Boolean,
    exposureOn: Boolean,
    onTimer: () -> Unit,
    onGrid: () -> Unit,
    onTorch: () -> Unit,
    onExposure: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .width(56.dp)
            .glassSurface(palette, RoundedCornerShape(28.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RailButton("Timer", palette, highlighted = timerOn, onClick = onTimer) {
            Text(
                timerLabel,
                color = if (timerOn) palette.accent else palette.text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        RailButton("Grid", palette, highlighted = gridOn, onClick = onGrid) {
            Icon(Icons.Default.GridOn, contentDescription = null, tint = if (gridOn) palette.accent else palette.text)
        }
        RailButton(if (torchOn) "Torch off" else "Torch on", palette, highlighted = torchOn, onClick = onTorch) {
            Icon(
                if (torchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                contentDescription = null,
                tint = if (torchOn) palette.accent else palette.text,
            )
        }
        RailButton("Exposure", palette, highlighted = exposureOn, onClick = onExposure) {
            Icon(Icons.Default.LightMode, contentDescription = null, tint = if (exposureOn) palette.accent else palette.text)
        }
    }
}

@Composable
private fun ZoomRow(
    palette: ScriptCamPalette,
    zoomRatio: Float,
    onPreset: (Float) -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier = modifier
            .glassSurface(palette, RoundedCornerShape(20.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ZoomLabels.forEachIndexed { index, label ->
            val target = ZoomValues[index]
            val selected = abs(zoomRatio - target) < 0.05f
            Box(
                modifier = Modifier
                    .size(width = 46.dp, height = 32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (selected) palette.accentSoft else Color.Transparent)
                    .clickable { onPreset(target) }
                    .semantics { contentDescription = "Zoom $label" },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    color = if (selected) palette.accent else palette.text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun ShotRail(
    palette: ScriptCamPalette,
    speedLabel: String,
    mirror: Boolean,
    micOn: Boolean,
    onFont: () -> Unit,
    onSpeed: () -> Unit,
    onMirror: () -> Unit,
    onMic: () -> Unit,
    modifier: Modifier,
) {
    Column(
        modifier = modifier
            .width(56.dp)
            .glassSurface(palette, RoundedCornerShape(28.dp))
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RailButton("Font size", palette, onClick = onFont) {
            Text("Aa", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        RailButton("Scroll speed", palette, highlighted = true, onClick = onSpeed) {
            Text(speedLabel, color = palette.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        RailButton("Mirror mode", palette, highlighted = mirror, onClick = onMirror) {
            Icon(Icons.Default.Flip, contentDescription = null, tint = if (mirror) palette.accent else palette.text)
        }
        RailButton("Microphone", palette, highlighted = micOn, onClick = onMic) {
            Icon(Icons.Default.Mic, contentDescription = null, tint = if (micOn) palette.accent else palette.muted)
        }
    }
}

@Composable
private fun RailButton(
    description: String,
    palette: ScriptCamPalette,
    highlighted: Boolean = false,
    onClick: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (highlighted) palette.accentSoft else Color.Transparent)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun Teleprompter(
    palette: ScriptCamPalette,
    text: String,
    fontSize: Int,
    textColor: Color?,
    mirror: Boolean,
    scrollState: ScrollState,
    scrolling: Boolean,
    progress: Float,
    speedLabel: String,
    onToggleScroll: () -> Unit,
    modifier: Modifier,
) {
    val shape = RoundedCornerShape(30.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.prompterSurface, shape)
            .border(1.dp, palette.border, shape)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 36.dp, height = 4.dp)
                .clip(CircleShape)
                .background(palette.muted.copy(alpha = 0.4f)),
        )
        Text(
            text = text,
            color = textColor ?: palette.text,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.5f).sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .verticalScroll(scrollState)
                .graphicsLayer { scaleX = if (mirror) -1f else 1f }
                .clickable(onClick = onToggleScroll),
        )
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp),
            color = palette.accent,
            trackColor = palette.accentSoft,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = if (scrolling) "Scrolling · $speedLabel" else "Paused · tap to start",
                color = palette.muted,
                fontSize = 12.sp,
            )
            Text("${(progress * 100).toInt()}% read", color = palette.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RecordingDock(
    palette: ScriptCamPalette,
    isRecording: Boolean,
    isPaused: Boolean,
    onToggleRecord: () -> Unit,
    onTogglePause: () -> Unit,
    onSwitchCamera: () -> Unit,
    onOpenLibrary: () -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
            .glassSurface(palette, RoundedCornerShape(42.dp))
            .padding(horizontal = 22.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DockButton(Icons.Default.Cameraswitch, "Switch camera", palette, onClick = onSwitchCamera)
        DockButton(
            icon = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
            description = if (isPaused) "Resume recording" else "Pause recording",
            palette = palette,
            onClick = onTogglePause,
        )
        StopButton(palette, isRecording = isRecording, onClick = onToggleRecord)
        DockButton(Icons.Default.PhotoLibrary, "Gallery", palette, onClick = onOpenLibrary)
    }
}

@Composable
private fun DockButton(
    icon: ImageVector,
    description: String,
    palette: ScriptCamPalette,
    onClick: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(CircleShape)
            .background(palette.accentSoft)
            .clickable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = palette.accent)
    }
}

@Composable
private fun StopButton(
    palette: ScriptCamPalette,
    isRecording: Boolean,
    onClick: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(palette.surfaceStrong)
            .border(3.dp, palette.accent, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = if (isRecording) "Stop recording" else "Start recording" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(if (isRecording) 26.dp else 30.dp)
                .clip(if (isRecording) RoundedCornerShape(7.dp) else CircleShape)
                .background(palette.recDot),
        )
    }
}
