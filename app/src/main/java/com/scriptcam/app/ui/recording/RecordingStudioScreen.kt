package com.scriptcam.app.ui.recording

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.ui.components.GlassCircleButton
import com.scriptcam.app.ui.components.glassSurface
import com.scriptcam.app.ui.theme.ScriptCamPalette
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay

/**
 * Recording Studio layout from the v2 design.
 * Camera, timer and recording are placeholders until CameraX is implemented (Stage 2).
 */
@Composable
fun RecordingStudioScreen(
    palette: ScriptCamPalette,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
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
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeRecording) {
        elapsedSeconds = 0
        while (activeRecording != null) {
            delay(1000)
            elapsedSeconds++
        }
    }

    val onToggleRecord: () -> Unit = {
        val current = activeRecording
        val capture = captureState
        if (current != null) {
            current.stop()
        } else if (capture != null) {
            statusText = null
            activeRecording = startRecording(context, capture, hasAudio) { saved ->
                activeRecording = null
                statusText = if (saved) "Video gallery mein save ho gayi" else "Recording save nahi ho saki"
            }
        } else {
            statusText = "Camera abhi ready nahi hai"
        }
    }

    val timerText = "%02d:%02d:%02d".format(elapsedSeconds / 3600, (elapsedSeconds / 60) % 60, elapsedSeconds % 60)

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
                onCaptureReady = { captureState = it },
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

        ShotRail(
            palette = palette,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 200.dp, end = 14.dp),
        )

        Teleprompter(
            palette = palette,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 124.dp),
        )

        RecordingDock(
            palette = palette,
            isRecording = activeRecording != null,
            onToggleRecord = onToggleRecord,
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
        RailButton("Font size", palette) {
            Text("Aa", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        RailButton("Scroll speed", palette, highlighted = true) {
            Icon(Icons.Default.Speed, contentDescription = null, tint = palette.accent)
        }
        RailButton("Mirror mode", palette) {
            Icon(Icons.Default.Flip, contentDescription = null, tint = palette.text)
        }
        RailButton("Audio settings", palette) {
            Icon(Icons.Default.Mic, contentDescription = null, tint = palette.text)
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
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = palette.highlight, fontWeight = FontWeight.SemiBold)) {
                    append("Dream bigger.")
                }
                append(" Create better. With ScriptCam, your words come to life. Speak clearly and look at the lens.")
            },
            color = palette.text,
            fontSize = 20.sp,
            lineHeight = 30.sp,
            fontWeight = FontWeight.Medium,
        )
        // Placeholder progress. Real progress comes from the teleprompter engine (Stage 3).
        LinearProgressIndicator(
            progress = { 0.38f },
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
            Text("1.0x · 38% read", color = palette.muted, fontSize = 12.sp)
            Text("About 01:12 left", color = palette.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RecordingDock(
    palette: ScriptCamPalette,
    isRecording: Boolean,
    onToggleRecord: () -> Unit,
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
        DockButton(Icons.Default.Cameraswitch, "Switch camera", palette)
        DockButton(Icons.Default.Pause, "Pause recording", palette)
        StopButton(palette, isRecording = isRecording, onClick = onToggleRecord)
        DockButton(Icons.Default.PhotoLibrary, "Gallery", palette)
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
