package com.scriptcam.app.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

/** First-launch introduction. Shown once; the user can start right away. */
@Composable
fun OnboardingScreen(palette: ScriptCamPalette, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = 24.dp, vertical = 48.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "ScriptCam mein khush amdeed",
                color = palette.text,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Script likhein, teleprompter se parhein aur camera ke saath record karein.",
                color = palette.muted,
                fontSize = 15.sp,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            FeatureRow(Icons.Default.Description, "Script banayein", "Apni script save karein aur kabhi bhi edit karein.", palette)
            FeatureRow(Icons.Default.Videocam, "Teleprompter se record karein", "Speed, font size aur mirror mode apni marzi se set karein.", palette)
            FeatureRow(Icons.Default.VideoLibrary, "Videos sambhalein", "Recordings Library mein milengi, jo aap chala, share ya delete kar sakte hain.", palette)
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Camera aur mic ki permission chahiye, taake recording ho sake.",
                color = palette.muted,
                fontSize = 12.sp,
            )
            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                ),
            ) {
                Text("Shuru karein", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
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
            .glassSurface(palette, RoundedCornerShape(18.dp))
            .padding(14.dp),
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
        Spacer(Modifier.size(12.dp))
        Column {
            Text(title, color = palette.text, fontWeight = FontWeight.SemiBold)
            Text(body, color = palette.muted, fontSize = 12.sp)
        }
    }
}
