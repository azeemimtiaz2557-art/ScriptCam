package com.scriptcam.app.ui.library

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.transformer.Effects
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import com.scriptcam.app.ui.theme.ScriptCamPalette
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Asks for a start and end point, optionally cleans the voice, then saves a new copy. */
@Composable
fun TrimDialog(
    palette: ScriptCamPalette,
    video: SavedVideo,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val context = LocalContext.current
    val totalSeconds = (video.durationMs / 1000f).coerceAtLeast(1f)
    var startSeconds by remember { mutableFloatStateOf(0f) }
    var endSeconds by remember { mutableFloatStateOf(totalSeconds) }
    var cleanAudio by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Video trim aur saaf karein") },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Text("Shuru: ${"%.1f".format(startSeconds)} s", color = palette.text, fontSize = 14.sp)
                Slider(
                    value = startSeconds,
                    onValueChange = { startSeconds = minOf(it, endSeconds - 0.5f).coerceAtLeast(0f) },
                    valueRange = 0f..totalSeconds,
                    enabled = !busy,
                )
                Text("Akhir: ${"%.1f".format(endSeconds)} s", color = palette.text, fontSize = 14.sp)
                Slider(
                    value = endSeconds,
                    onValueChange = { endSeconds = maxOf(it, startSeconds + 0.5f).coerceAtMost(totalSeconds) },
                    valueRange = 0f..totalSeconds,
                    enabled = !busy,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = !busy) { cleanAudio = !cleanAudio },
                ) {
                    Checkbox(checked = cleanAudio, onCheckedChange = { cleanAudio = it }, enabled = !busy)
                    Spacer(Modifier.width(6.dp))
                    Text("Awaaz saaf karein (shor kam karein)", color = palette.text, fontSize = 14.sp)
                }
                Text(
                    "Naya clip ek alag file ke taur par Movies/ScriptCam mein save hoga. Original nahi badlega.",
                    color = palette.muted,
                    fontSize = 12.sp,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    processVideo(
                        context = context,
                        source = video.uri,
                        startMs = (startSeconds * 1000).toLong(),
                        endMs = (endSeconds * 1000).toLong(),
                        cleanAudio = cleanAudio,
                    ) { ok ->
                        busy = false
                        if (ok) {
                            Toast.makeText(context, "Nayi video save ho gayi", Toast.LENGTH_SHORT).show()
                            onSaved()
                        } else {
                            Toast.makeText(context, "Kaam nahi ho saka", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            ) { Text(if (busy) "Ho raha hai..." else "Save") }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) { Text("Cancel") }
        },
    )
}

/** Exports the chosen part of [source] (optionally with voice cleanup) to a temp file, then copies it to the gallery. */
@OptIn(UnstableApi::class)
private fun processVideo(
    context: Context,
    source: Uri,
    startMs: Long,
    endMs: Long,
    cleanAudio: Boolean,
    onResult: (Boolean) -> Unit,
) {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val tempFile = File(context.cacheDir, "ScriptCam_edit_$stamp.mp4")

    val clip = MediaItem.ClippingConfiguration.Builder()
        .setStartPositionMs(startMs)
        .setEndPositionMs(endMs)
        .build()
    val mediaItem = MediaItem.Builder()
        .setUri(source)
        .setClippingConfiguration(clip)
        .build()

    val effects = if (cleanAudio) {
        Effects(listOf(VoiceCleanupProcessor()), emptyList())
    } else {
        Effects(emptyList(), emptyList())
    }
    val edited = EditedMediaItem.Builder(mediaItem)
        .setEffects(effects)
        .build()

    val transformer = Transformer.Builder(context).build()
    transformer.addListener(object : Transformer.Listener {
        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
            val saved = copyToGallery(context, tempFile, stamp)
            tempFile.delete()
            onResult(saved)
        }

        override fun onError(
            composition: Composition,
            exportResult: ExportResult,
            exportException: ExportException,
        ) {
            tempFile.delete()
            onResult(false)
        }
    })
    transformer.start(edited, tempFile.absolutePath)
}

private fun copyToGallery(context: Context, file: File, stamp: String): Boolean {
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, "ScriptCam_edit_$stamp.mp4")
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/ScriptCam")
        put(MediaStore.Video.Media.IS_PENDING, 1)
    }
    val resolver = context.contentResolver
    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return false
    return try {
        val output = resolver.openOutputStream(uri) ?: throw IllegalStateException("no output")
        output.use { out -> file.inputStream().use { input -> input.copyTo(out) } }
        val done = ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) }
        resolver.update(uri, done, null, null)
        true
    } catch (e: Exception) {
        resolver.delete(uri, null, null)
        false
    }
}
