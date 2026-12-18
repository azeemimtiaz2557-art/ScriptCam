package com.scriptcam.app

import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.data.AppPrefs
import com.scriptcam.app.data.DEFAULT_SCRIPT_TEXT
import com.scriptcam.app.data.PrefKeys
import com.scriptcam.app.data.Script
import com.scriptcam.app.data.ScriptStore
import com.scriptcam.app.ui.home.HomeScreen
import com.scriptcam.app.ui.library.LibraryScreen
import com.scriptcam.app.ui.library.SavedVideo
import com.scriptcam.app.ui.library.queryVideos
import com.scriptcam.app.ui.onboarding.OnboardingScreen
import com.scriptcam.app.ui.recording.RecordingStudioScreen
import com.scriptcam.app.ui.scripts.ScriptEditor
import com.scriptcam.app.ui.scripts.ScriptsScreen
import com.scriptcam.app.ui.settings.SettingsScreen
import com.scriptcam.app.ui.settings.ThemeChoice
import com.scriptcam.app.ui.theme.DarkPalette
import com.scriptcam.app.ui.theme.LightPalette
import com.scriptcam.app.ui.theme.ScriptCamPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Draw behind the status bar and the phone's navigation buttons, with a transparent
        // navigation bar, so the app uses the full screen.
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ) {
                (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            },
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Stops Android from adding a grey strip behind the navigation buttons.
            window.isNavigationBarContrastEnforced = false
        }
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

    var onboardingDone by remember { mutableStateOf(AppPrefs.bool(context, PrefKeys.ONBOARDED, false)) }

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
        // Onboarding and Home/Scripts/Library/Settings sit below the status bar.
        // The bottom bar is floating, so those screens leave 112dp free at the bottom.
        // The recording screen uses the full screen.
        val pageModifier = when {
            !onboardingDone -> Modifier.fillMaxSize().statusBarsPadding()
            destination == Destination.RECORD -> Modifier.fillMaxSize()
            else -> Modifier.fillMaxSize().statusBarsPadding().padding(bottom = 112.dp)
        }

        Box(Modifier.fillMaxSize().background(palette.background)) {
            Box(pageModifier) {
                if (!onboardingDone) {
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

            if (onboardingDone && destination != Destination.RECORD) {
                FloatingNavigation(
                    selected = destination,
                    onSelect = {
                        destination = it
                        editorOpen = false
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 16.dp),
                )
            }
        }
    }
}

// Floating bottom bar, exact spec: 76dp high, full pill (38dp radius), 16dp side gap,
// at most 420dp wide. Glass colour rgba(18,28,45,0.78) with a 1dp white 14% border.
// Active tab and + button are #5EA8FF. Inactive tabs are #C7D0DD.
private val NavGlass = Color(0xFF121C2D).copy(alpha = 0.78f)
private val NavBorder = Color.White.copy(alpha = 0.14f)
private val NavBlue = Color(0xFF5EA8FF)
private val NavInactive = Color(0xFFC7D0DD)

@Composable
private fun FloatingNavigation(
    selected: Destination,
    onSelect: (Destination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pill = RoundedCornerShape(38.dp)
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(76.dp)
                .clip(pill)
                .background(NavGlass)
                .border(1.dp, NavBorder, pill)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem(Destination.HOME, selected == Destination.HOME, Modifier.weight(1f)) { onSelect(Destination.HOME) }
            NavItem(Destination.SCRIPTS, selected == Destination.SCRIPTS, Modifier.weight(1f)) { onSelect(Destination.SCRIPTS) }
            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(NavBlue)
                    .clickable { onSelect(Destination.RECORD) },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Record",
                    tint = Color.Black,
                    modifier = Modifier.size(30.dp),
                )
            }
            NavItem(Destination.LIBRARY, selected == Destination.LIBRARY, Modifier.weight(1f)) { onSelect(Destination.LIBRARY) }
            NavItem(Destination.SETTINGS, selected == Destination.SETTINGS, Modifier.weight(1f)) { onSelect(Destination.SETTINGS) }
        }
    }
}

@Composable
private fun NavItem(
    item: Destination,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val tint = if (selected) NavBlue else NavInactive
    Column(
        modifier = modifier
            .height(64.dp)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(item.icon, contentDescription = item.label, tint = tint, modifier = Modifier.size(24.dp))
        Spacer3()
        Text(
            text = item.label,
            color = tint,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun Spacer3() {
    Box(Modifier.height(3.dp))
}
