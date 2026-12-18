package com.scriptcam.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.data.AppPrefs
import com.scriptcam.app.data.PrefKeys
import com.scriptcam.app.ui.settings.SettingsScreen
import com.scriptcam.app.ui.settings.ThemeChoice
import com.scriptcam.app.data.DEFAULT_SCRIPT_TEXT
import com.scriptcam.app.data.Script
import com.scriptcam.app.data.ScriptStore
import com.scriptcam.app.ui.components.ContentRow
import com.scriptcam.app.ui.components.glassSurface
import com.scriptcam.app.ui.home.HomeScreen
import com.scriptcam.app.ui.library.LibraryScreen
import com.scriptcam.app.ui.library.SavedVideo
import com.scriptcam.app.ui.library.queryVideos
import com.scriptcam.app.ui.splash.SplashScreen
import com.scriptcam.app.ui.onboarding.OnboardingScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import com.scriptcam.app.ui.recording.RecordingStudioScreen
import com.scriptcam.app.ui.scripts.ScriptEditor
import com.scriptcam.app.ui.scripts.ScriptsScreen
import com.scriptcam.app.ui.theme.DarkPalette
import com.scriptcam.app.ui.theme.LightPalette
import com.scriptcam.app.ui.theme.ScriptCamPalette

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ScriptCamApp() }
    }
}


private enum class Destination(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    SCRIPTS("Scripts", Icons.Default.Description),
    RECORD("Record", Icons.Default.Videocam),
    LIBRARY("Library", Icons.Default.VideoLibrary),
    SETTINGS("Settings", Icons.Default.Settings),
}

@Composable
private fun ScriptCamApp() {
    val context = LocalContext.current

    var themeChoice by remember {
        mutableStateOf(
            runCatching { ThemeChoice.valueOf(AppPrefs.string(context, PrefKeys.THEME, "SYSTEM")) }
                .getOrDefault(ThemeChoice.SYSTEM),
        )
    }
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeChoice) {
        ThemeChoice.SYSTEM -> systemDark
        ThemeChoice.LIGHT -> false
        ThemeChoice.DARK -> true
    }
    val palette: ScriptCamPalette = if (dark) DarkPalette else LightPalette

    var destination by remember { mutableStateOf(Destination.HOME) }
    var scripts by remember { mutableStateOf(ScriptStore.load(context)) }
    var editingScript by remember { mutableStateOf<Script?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var selectedScriptId by remember { mutableStateOf<Long?>(null) }
    BackHandler(enabled = editorOpen || destination != Destination.HOME) {
        if (editorOpen) editorOpen = false else destination = Destination.HOME
    }

    val selectedScript = scripts.firstOrNull { it.id == selectedScriptId }

    // Recent recordings for Home. Reloads each time the user changes screen.
    val recentVideos by produceState(initialValue = emptyList<SavedVideo>(), destination) {
        value = withContext(Dispatchers.IO) { queryVideos(context) }
    }

    // Splash screen is shown for a moment when the app opens.
    var splashDone by remember { mutableStateOf(false) }
    var onboardingDone by remember { mutableStateOf(AppPrefs.bool(context, PrefKeys.ONBOARDED, false)) }
    LaunchedEffect(Unit) {
        delay(1200)
        splashDone = true
    }

    // Saves the script being edited (or creates one) and returns it.
    fun saveScript(title: String, body: String): Script {
        val now = System.currentTimeMillis()
        val existing = editingScript
        val saved = if (existing == null) {
            Script(id = now, title = title, body = body, updated = now)
        } else {
            existing.copy(title = title, body = body, updated = now)
        }
        scripts = if (existing == null) {
            listOf(saved) + scripts
        } else {
            scripts.map { if (it.id == saved.id) saved else it }
        }
        ScriptStore.save(context, scripts)
        editingScript = saved
        return saved
    }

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
                if (splashDone && onboardingDone && destination != Destination.RECORD) {
                    FloatingNavigation(
                        selected = destination,
                        palette = palette,
                        onSelect = {
                            destination = it
                            editorOpen = false
                        },
                    )
                }
            },
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                if (!splashDone) {
                    SplashScreen(palette)
                } else if (!onboardingDone) {
                    OnboardingScreen(
                        palette = palette,
                        onDone = {
                            AppPrefs.setBool(context, PrefKeys.ONBOARDED, true)
                            onboardingDone = true
                        },
                    )
                } else when (destination) {
                    Destination.HOME -> HomeScreen(
                        palette = palette,
                        onStartRecording = { destination = Destination.RECORD },
                        onNewScript = {
                            editingScript = null
                            editorOpen = true
                            destination = Destination.SCRIPTS
                        },
                        onSettings = { destination = Destination.SETTINGS },
                        scripts = scripts,
                        recentVideos = recentVideos,
                        onOpenScript = {
                            editingScript = it
                            editorOpen = true
                            destination = Destination.SCRIPTS
                        },
                    )
                    Destination.SCRIPTS -> if (editorOpen) {
                        ScriptEditor(
                            palette = palette,
                            script = editingScript,
                            onSave = { title, body -> saveScript(title, body) },
                            onDelete = {
                                val id = editingScript?.id
                                scripts = scripts.filterNot { it.id == id }
                                ScriptStore.save(context, scripts)
                                editingScript = null
                                editorOpen = false
                            },
                            onBack = { editorOpen = false },
                            onRecord = { title, body ->
                                val saved = saveScript(title, body)
                                selectedScriptId = saved.id
                                editorOpen = false
                                destination = Destination.RECORD
                            },
                        )
                    } else {
                        ScriptsScreen(
                            palette = palette,
                            scripts = scripts,
                            onCreate = {
                                editingScript = null
                                editorOpen = true
                            },
                            onOpen = {
                                editingScript = it
                                editorOpen = true
                            },
                        )
                    }
                    Destination.RECORD -> RecordingStudioScreen(
                        palette = palette,
                        scriptText = selectedScript?.body?.ifBlank { DEFAULT_SCRIPT_TEXT } ?: DEFAULT_SCRIPT_TEXT,
                        onClose = { destination = Destination.HOME },
                        onOpenLibrary = { destination = Destination.LIBRARY },
                    )
                    Destination.LIBRARY -> LibraryScreen(palette)
                    Destination.SETTINGS -> SettingsScreen(
                        palette = palette,
                        choice = themeChoice,
                        onChoice = {
                            themeChoice = it
                            AppPrefs.setString(context, PrefKeys.THEME, it.name)
                        },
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
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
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
