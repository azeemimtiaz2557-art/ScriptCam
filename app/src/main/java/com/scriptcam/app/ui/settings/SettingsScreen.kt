package com.scriptcam.app.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.data.AppPrefs
import com.scriptcam.app.data.FONT_STEPS
import com.scriptcam.app.data.PrefKeys
import com.scriptcam.app.data.SPEED_STEPS
import com.scriptcam.app.data.TEXT_COLOR_NAMES
import com.scriptcam.app.data.VIDEO_QUALITY_NAMES
import com.scriptcam.app.ui.components.glassSurface
import com.scriptcam.app.ui.theme.ScriptCamPalette

enum class ThemeChoice { SYSTEM, LIGHT, DARK }

@Composable
fun SettingsScreen(
    palette: ScriptCamPalette,
    choice: ThemeChoice,
    onChoice: (ThemeChoice) -> Unit,
) {
    val context = LocalContext.current

    var frontDefault by remember { mutableStateOf(AppPrefs.bool(context, PrefKeys.FRONT, false)) }
    var micDefault by remember { mutableStateOf(AppPrefs.bool(context, PrefKeys.MIC, true)) }
    var mirrorDefault by remember { mutableStateOf(AppPrefs.bool(context, PrefKeys.MIRROR, false)) }
    var speedIndex by remember { mutableIntStateOf(AppPrefs.int(context, PrefKeys.SPEED, 1)) }
    var fontIndex by remember { mutableIntStateOf(AppPrefs.int(context, PrefKeys.FONT, 1)) }
    var qualityIndex by remember { mutableIntStateOf(AppPrefs.int(context, PrefKeys.QUALITY, 1)) }
    var textColorIndex by remember { mutableIntStateOf(AppPrefs.int(context, PrefKeys.TEXT_COLOR, 0)) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Settings", color = palette.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)

        SectionTitle("Appearance", palette)
        Card(palette) {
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

        SectionTitle("Recording", palette)
        Card(palette) {
            SwitchRow("Start with front camera", frontDefault, palette) {
                frontDefault = it
                AppPrefs.setBool(context, PrefKeys.FRONT, it)
            }
            SwitchRow("Microphone on", micDefault, palette) {
                micDefault = it
                AppPrefs.setBool(context, PrefKeys.MIC, it)
            }
            SwitchRow("Mirror mode on", mirrorDefault, palette) {
                mirrorDefault = it
                AppPrefs.setBool(context, PrefKeys.MIRROR, it)
            }
            CycleRow("Teleprompter speed", "${SPEED_STEPS[speedIndex]}x", palette) {
                speedIndex = (speedIndex + 1) % SPEED_STEPS.size
                AppPrefs.setInt(context, PrefKeys.SPEED, speedIndex)
            }
            CycleRow("Font size", "${FONT_STEPS[fontIndex]}", palette) {
                fontIndex = (fontIndex + 1) % FONT_STEPS.size
                AppPrefs.setInt(context, PrefKeys.FONT, fontIndex)
            }
            CycleRow("Teleprompter text color", TEXT_COLOR_NAMES[textColorIndex], palette) {
                textColorIndex = (textColorIndex + 1) % TEXT_COLOR_NAMES.size
                AppPrefs.setInt(context, PrefKeys.TEXT_COLOR, textColorIndex)
            }
            CycleRow(
                "Video quality",
                VIDEO_QUALITY_NAMES[qualityIndex],
                palette,
            ) {
                qualityIndex = (qualityIndex + 1) % VIDEO_QUALITY_NAMES.size
                AppPrefs.setInt(context, PrefKeys.QUALITY, qualityIndex)
            }
        }

        Text(
            "These settings apply to the next recording. Your theme choice is remembered after the app is closed.",
            color = palette.muted,
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun SectionTitle(title: String, palette: ScriptCamPalette) {
    Text(title, color = palette.muted, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun Card(palette: ScriptCamPalette, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .glassSurface(palette, RoundedCornerShape(28.dp))
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        content()
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    palette: ScriptCamPalette,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = palette.text, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun CycleRow(
    label: String,
    value: String,
    palette: ScriptCamPalette,
    onTap: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onTap)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = palette.text, modifier = Modifier.weight(1f))
        Text(value, color = palette.accent, fontWeight = FontWeight.SemiBold)
    }
}
