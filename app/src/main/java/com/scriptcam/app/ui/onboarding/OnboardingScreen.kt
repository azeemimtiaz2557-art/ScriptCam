package com.scriptcam.app.ui.onboarding

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.ui.components.glassSurface
import com.scriptcam.app.ui.theme.ScriptCamPalette

/**
 * First-launch introduction. Shown once.
 * The text scrolls if needed, and the Start button stays fixed at the bottom.
 */
@Composable
fun OnboardingScreen(palette: ScriptCamPalette, onDone: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 180.dp),
        ) {
            Text(
                "Welcome to ScriptCam",
                color = palette.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 34.sp,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Write your script, read it on the teleprompter, and record with the camera.",
                color = palette.muted,
                fontSize = 15.sp,
            )
            Spacer(Modifier.height(24.dp))
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FeatureRow(
                    Icons.Default.Description,
                    "Create a script",
                    "Save your scripts and edit them anytime.",
                    palette,
                )
                FeatureRow(
                    Icons.Default.Videocam,
                    "Record with the teleprompter",
                    "Set speed, font size and mirror mode.",
                    palette,
                )
                FeatureRow(
                    Icons.Default.VideoLibrary,
                    "Manage your videos",
                    "Play, share or delete your recordings in the Library.",
                    palette,
                )
            }
        }

        // Fixed at the bottom, above the phone's navigation buttons.
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Camera and microphone permission are needed to record.",
                color = palette.muted,
                fontSize = 12.sp,
            )
            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                Text("Start", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun FeatureRow(
    icon: ImageVector,
    title: String,
    body: String,
    palette: ScriptCamPalette,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(palette, RoundedCornerShape(28.dp))
            .padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(palette.accentSoft),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(icon, contentDescription = null, tint = palette.accent)
        }
        Spacer(Modifier.width(14.dp))
        Column {
            Text(title, color = palette.text, fontWeight = FontWeight.SemiBold)
            Text(body, color = palette.muted, fontSize = 12.sp)
        }
    }
}
