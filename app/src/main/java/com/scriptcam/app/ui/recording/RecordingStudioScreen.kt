package com.scriptcam.app.ui.recording

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.scriptcam.app.ui.components.GlassCircleButton
import com.scriptcam.app.ui.components.glassSurface
import com.scriptcam.app.ui.theme.ScriptCamPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.camera.video.Quality
import com.scriptcam.app.data.AppPrefs
import com.scriptcam.app.data.FONT_STEPS
import com.scriptcam.app.data.PrefKeys
import com.scriptcam.app.data.SPEED_STEPS

private val FontSteps = FONT_STEPS
private val SpeedSteps = SPEED_STEPS
// Index matches TEXT_COLOR_NAMES. null means the theme's normal text color.
private val TextColors: List<Color?> = listOf(null, Color(0xFFFFD60A), Color(0xFFA9D2FF), Color(0xFF34C759))

/**
 * Recording studio: live camera, teleprompter with scroll, speed and font size,
 * pause, camera switch and recording saved to the gallery.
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
    val quality = if (AppPrefs.bool(context, PrefKeys.FHD, false)) Quality.FHD else Quality.HD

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
                statusText = if (saved) "Video gallery mein save ho gayi" else "Recording save nahi ho saki"
            }
            scrolling = true
        } else {
            statusText = "Camera abhi ready nahi hai"
        }
    }

    // Counts down 3, 2, 1 before recording starts.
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
            captureState == null -> statusText = "Camera abhi ready nahi hai"
            else -> countdown = 3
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
            statusText = "Recording ke dauran camera switch nahi hota"
        } else {
            useFront = !useFront
        }
    }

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
                quality = quality,
                onCaptureReady = { captureState = it },
                onBindError = { message ->
                    statusText = "Camera start nahi hua: $message"
                    if (useFront) useFront = false
                },
            )
        } else {
            Text(
                text = "Camera permission chahiye. Yahan tap karein.",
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

        RecordingTopBar(
            palette = palette,
            onClose = onClose,
            timerText = timerText,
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

        if (countdown > 0) {
            Text(
                text = "$countdown",
                color = palette.text,
                fontSize = 120.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center),
            )
        }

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
            Text("HD 1080p", color = palette.highlight, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
                text = if (scrolling) "Scrolling · $speedLabel" else "Ruka hua · tap karke chalayein",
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
