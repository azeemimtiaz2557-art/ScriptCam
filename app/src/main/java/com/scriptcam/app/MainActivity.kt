package com.scriptcam.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.ui.components.glassSurface
import com.scriptcam.app.ui.home.HomeScreen
import com.scriptcam.app.ui.recording.RecordingStudioScreen
import com.scriptcam.app.ui.theme.DarkPalette
import com.scriptcam.app.ui.theme.LightPalette
import com.scriptcam.app.ui.theme.ScriptCamPalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ScriptCamApp() }
    }
}

private enum class ThemeChoice { SYSTEM, LIGHT, DARK }

private enum class Destination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    SCRIPTS("Scripts", Icons.Default.Description),
    RECORD("Record", Icons.Default.Videocam),
    LIBRARY("Library", Icons.Default.VideoLibrary),
    SETTINGS("Settings", Icons.Default.Settings),
}

@Composable
private fun ScriptCamApp() {
    // Not persisted yet. Saving the choice needs DataStore (planned for a later stage).
    var themeChoice by remember { mutableStateOf(ThemeChoice.SYSTEM) }
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeChoice) {
        ThemeChoice.SYSTEM -> systemDark
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
    }
    val palette: ScriptCamPalette = if (dark) DarkPalette else LightPalette

    var destination by remember { mutableStateOf(Destination.HOME) }

    MaterialTheme(
        colorScheme = if (dark) {
            darkColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                background = palette.background,
                surface = palette.surfaceStrong,
                onSurface = palette.text,
            )
        } else {
            lightColorScheme(
                primary = palette.accent,
                onPrimary = palette.onAccent,
                background = palette.background,
                surface = palette.surfaceStrong,
                onSurface = palette.text,
            )
        },
    ) {
        Scaffold(
            containerColor = palette.background,
            bottomBar = {
                // The recording studio is full-screen, so the navigation bar is hidden there.
                if (destination != Destination.RECORD) {
                    FloatingNavigation(
                        selected = destination,
                        palette = palette,
                        onSelect = { destination = it },
                    )
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (destination) {
                    Destination.HOME -> HomeScreen(
                        palette = palette,
                        onStartRecording = { destination = Destination.RECORD },
                        onNewScript = { destination = Destination.SCRIPTS },
                        onAudioStudio = {},
                        onSettings = { destination = Destination.SETTINGS },
                    )
                    Destination.SCRIPTS -> ScriptsScreen(palette)
                    Destination.RECORD -> RecordingStudioScreen(
                        palette = palette,
                        onClose = { destination = Destination.HOME },
                    )
                    Destination.LIBRARY -> LibraryScreen(palette)
                    Destination.SETTINGS -> SettingsScreen(
                        palette = palette,
                        choice = themeChoice,
                        onChoice = { themeChoice = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavigation(
    selected: Destination,
    palette: ScriptCamPalette,
    onSelect: (Destination) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
            .height(68.dp)
            .glassSurface(palette, RoundedCornerShape(34.dp), strong = true)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Destination.entries.forEach { item ->
            if (item == Destination.RECORD) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                        .clickable { onSelect(item) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Record", tint = palette.onAccent)
                }
            } else {
                NavItem(item, selected == item, palette) { onSelect(item) }
            }
        }
    }
}

@Composable
private fun NavItem(
    item: Destination,
    selected: Boolean,
    palette: ScriptCamPalette,
    onClick: () -> Unit,
) {
    val tint = if (selected) palette.accent else palette.muted
    Column(
        modifier = Modifier
            .width(54.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(21.dp))
        Text(
            text = item.label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun ScriptsScreen(palette: ScriptCamPalette) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("My Scripts", color = palette.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = "",
            onValueChange = {},
            placeholder = { Text("Search scripts") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Button(onClick = {}, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Create New Script")
        }
        ContentRow("Product Review Script", "240 words • About 1 min", Icons.Default.Description, palette)
        ContentRow("YouTube Intro", "120 words • About 30 sec", Icons.Default.Description, palette)
        Text(
            "Your scripts will be stored on this device when local storage is implemented.",
            color = palette.muted,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun LibraryScreen(palette: ScriptCamPalette) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Video Library", color = palette.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Your recorded videos will appear here.", color = palette.muted)
        ContentRow("No recordings yet", "Start recording to build your library", Icons.Default.VideoLibrary, palette)
    }
}

@Composable
private fun SettingsScreen(
    palette: ScriptCamPalette,
    choice: ThemeChoice,
    onChoice: (ThemeChoice) -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text("Settings", color = palette.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text("Appearance", color = palette.muted, fontWeight = FontWeight.SemiBold)
        Column(
            Modifier
                .fillMaxWidth()
                .glassSurface(palette, RoundedCornerShape(22.dp))
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            ThemeChoice.entries.forEach { item ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { onChoice(item) }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = when (item) {
                            ThemeChoice.SYSTEM -> "System Default"
                            ThemeChoice.LIGHT -> "Light"
                            ThemeChoice.DARK -> "Dark"
                        },
                        color = palette.text,
                        modifier = Modifier.weight(1f),
                    )
                    RadioButton(selected = choice == item, onClick = { onChoice(item) })
                }
            }
        }
        Text(
            "Camera, audio, storage and privacy settings will be added in later development stages.",
            color = palette.muted,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun ContentRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    palette: ScriptCamPalette,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .glassSurface(palette, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(palette.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = palette.text,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(subtitle, color = palette.muted, fontSize = 12.sp)
        }
        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = palette.muted)
    }
}
