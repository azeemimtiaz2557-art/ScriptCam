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

/**
 * Recording Studio layout from the v2 design.
 * Camera, timer and recording are placeholders until CameraX is implemented (Stage 2).
 */
@Composable
fun RecordingStudioScreen(
    palette: ScriptCamPalette,
    onClose: () -> Unit,
) {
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
        Text(
            text = "Live camera preview",
            color = palette.muted,
            fontSize = 13.sp,
            modifier = Modifier.align(Alignment.Center),
        )

        RecordingTopBar(
            palette = palette,
            onClose = onClose,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(start = 20.dp, end = 20.dp, top = 56.dp),
        )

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
            Text("00:00:42", color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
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
        StopButton(palette)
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
    onClick: () -> Unit = {},
) {
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(palette.surfaceStrong)
            .border(3.dp, palette.accent, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Stop recording" },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(palette.recDot),
        )
    }
}
