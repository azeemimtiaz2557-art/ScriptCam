package com.scriptcam.app.ui.home

import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.ui.components.GlassCircleButton
import com.scriptcam.app.ui.components.glassSurface
import com.scriptcam.app.data.Script
import com.scriptcam.app.ui.library.SavedVideo
import com.scriptcam.app.ui.library.formatDuration
import com.scriptcam.app.ui.library.playVideo
import com.scriptcam.app.ui.scripts.wordCount
import androidx.compose.ui.platform.LocalContext
import com.scriptcam.app.ui.theme.ScriptCamPalette

@Composable
fun HomeScreen(
    palette: ScriptCamPalette,
    onStartRecording: () -> Unit,
    onNewScript: () -> Unit,
    onSettings: () -> Unit,
    scripts: List<Script>,
    recentVideos: List<SavedVideo>,
    onOpenScript: (Script) -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        HomeHeader(palette, onSettings)

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "Welcome back",
                color = palette.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp,
            )
            Text("Your studio is ready.", color = palette.muted, fontSize = 15.sp)
        }

        HeroCard(palette, onStartRecording)

        ShortcutChip("New Script", Icons.Default.NoteAdd, palette, onNewScript, Modifier.fillMaxWidth())

        SectionTitle("My Scripts", palette)
        if (scripts.isEmpty()) {
            Text("Abhi koi script nahi. Naya script banayein.", color = palette.muted, fontSize = 13.sp)
        } else {
            scripts.take(3).forEach { script ->
                ScriptRow(
                    title = script.title.ifBlank { "Untitled" },
                    meta = "${wordCount(script.body)} words",
                    palette = palette,
                    onClick = { onOpenScript(script) },
                )
            }
        }

        SectionTitle("Recent Recordings", palette)
        if (recentVideos.isEmpty()) {
            Text("Abhi koi recording nahi.", color = palette.muted, fontSize = 13.sp)
        } else {
            recentVideos.take(3).forEach { video ->
                RecentRow(
                    title = video.name,
                    meta = formatDuration(video.durationMs),
                    palette = palette,
                    onClick = { playVideo(context, video.uri) },
                )
            }
        }

        // Keeps the last item clear of the floating navigation bar.
        Spacer(Modifier.height(96.dp))
    }
}

@Composable
private fun HomeHeader(palette: ScriptCamPalette, onSettings: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = palette.text)) { append("Script") }
                withStyle(SpanStyle(color = palette.accent)) { append("Cam") }
            },
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.weight(1f))
        GlassCircleButton(Icons.Default.Settings, "Settings", palette, onClick = onSettings)
    }
}

@Composable
private fun HeroCard(palette: ScriptCamPalette, onStartRecording: () -> Unit) {
    val shape = RoundedCornerShape(34.dp)
    val gradient = if (palette.isDark) {
        listOf(Color(0xFF111827), Color(0xFF080D18))
    } else {
        listOf(Color.White.copy(alpha = 0.85f), palette.accentSoft)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(256.dp)
            .clip(shape)
            .background(Brush.linearGradient(gradient))
            .border(1.dp, palette.border, shape)
            .padding(24.dp),
    ) {
        // Decorative lens rings, drawn first so they sit behind the content.
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = palette.accent.copy(alpha = 0.12f),
                radius = size.minDimension * 0.5f,
                center = Offset(size.width * 0.92f, size.height * 0.08f),
                style = Stroke(width = 18.dp.toPx()),
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = buildAnnotatedString {
                    append("Speak.\nRecord.\n")
                    withStyle(SpanStyle(color = palette.highlight)) { append("Create.") }
                },
                color = palette.text,
                fontSize = 21.sp,
                lineHeight = 28.sp,
                fontWeight = FontWeight.SemiBold,
            )

            Button(
                onClick = onStartRecording,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text("Start Recording", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Default.ArrowForward, contentDescription = null)
            }
        }
    }
}

@Composable
private fun ShortcutChip(
    title: String,
    icon: ImageVector,
    palette: ScriptCamPalette,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Row(
        modifier = modifier
            .height(52.dp)
            .glassSurface(palette, RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(15.dp))
        }
        Text(title, color = palette.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SectionTitle(title: String, palette: ScriptCamPalette) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = palette.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.weight(1f))
        Text("See all", color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ScriptRow(
    title: String,
    meta: String,
    palette: ScriptCamPalette,
    onClick: () -> Unit = {},
) {
    Column(Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Default.Description, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(meta, color = palette.muted, fontSize = 12.sp)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = palette.muted)
        }
        HorizontalDivider(color = palette.border)
    }
}

@Composable
private fun RecentRow(
    title: String,
    meta: String,
    palette: ScriptCamPalette,
    onClick: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 120.dp, height = 72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = palette.accent)
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(meta, color = palette.muted, fontSize = 12.sp)
        }
    }
}
