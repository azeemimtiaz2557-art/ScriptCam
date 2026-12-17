package com.scriptcam.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.scriptcam.app.ui.theme.ScriptCamPalette

/**
 * Translucent glass surface: a tinted fill plus a thin light border.
 * Real backdrop blur needs API 31+ and is not used here, so minSdk 26 stays supported.
 */
fun Modifier.glassSurface(
    palette: ScriptCamPalette,
    shape: Shape,
    strong: Boolean = false,
): Modifier =
    this.clip(shape)
        .background(if (strong) palette.surfaceStrong else palette.surface, shape)
        .border(1.dp, palette.border, shape)

@Composable
fun GlassCircleButton(
    icon: ImageVector,
    description: String,
    palette: ScriptCamPalette,
    onClick: () -> Unit = {},
    size: Dp = 44.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .glassSurface(palette, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = icon, contentDescription = description, tint = palette.text)
    }
}
