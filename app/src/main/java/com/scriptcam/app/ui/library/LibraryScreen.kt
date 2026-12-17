package com.scriptcam.app.ui.library

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scriptcam.app.ui.components.ContentRow
import com.scriptcam.app.ui.theme.ScriptCamPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SavedVideo(
    val uri: Uri,
    val name: String,
    val dateAddedSeconds: Long,
    val durationMs: Long,
)

/** Finds the videos this app saved (file names start with ScriptCam_), newest first. */
fun queryVideos(context: Context): List<SavedVideo> {
    val projection = arrayOf(
        MediaStore.Video.Media._ID,
        MediaStore.Video.Media.DISPLAY_NAME,
        MediaStore.Video.Media.DATE_ADDED,
        MediaStore.Video.Media.DURATION,
    )
    val selection = "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?"
    val args = arrayOf("ScriptCam_%")
    val results = mutableListOf<SavedVideo>()
    context.contentResolver.query(
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        projection,
        selection,
        args,
        "${MediaStore.Video.Media.DATE_ADDED} DESC",
    )?.use { cursor ->
        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
        val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
        val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
        val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
        while (cursor.moveToNext()) {
            val id = cursor.getLong(idCol)
            results.add(
                SavedVideo(
                    uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id),
                    name = cursor.getString(nameCol),
                    dateAddedSeconds = cursor.getLong(dateCol),
                    durationMs = cursor.getLong(durCol),
                ),
            )
        }
    }
    return results
}

@Composable
fun LibraryScreen(palette: ScriptCamPalette) {
    val context = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    var trimTarget by remember { mutableStateOf<SavedVideo?>(null) }
    val videos by produceState(initialValue = emptyList<SavedVideo>(), context, version) {
        value = withContext(Dispatchers.IO) { queryVideos(context) }
    }

    Column(
        Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Video Library", color = palette.text, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        if (videos.isEmpty()) {
            Text("Abhi koi recording nahi. Record karein to yahan dikhegi.", color = palette.muted)
            ContentRow(
                title = "No recordings yet",
                subtitle = "Start recording to build your library",
                icon = Icons.Default.VideoLibrary,
                palette = palette,
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(videos, key = { it.uri.toString() }) { video ->
                    ContentRow(
                        title = video.name,
                        subtitle = "${formatDate(video.dateAddedSeconds)} • ${formatDuration(video.durationMs)}",
                        icon = Icons.Default.VideoLibrary,
                        palette = palette,
                        onClick = { playVideo(context, video.uri) },
                        trailing = {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = "Share video",
                                    tint = palette.accent,
                                    modifier = Modifier.clickable { shareVideo(context, video.uri) },
                                )
                                Spacer(Modifier.width(14.dp))
                                Icon(
                                    Icons.Default.ContentCut,
                                    contentDescription = "Trim video",
                                    tint = palette.accent,
                                    modifier = Modifier.clickable { trimTarget = video },
                                )
                                Spacer(Modifier.width(14.dp))
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete video",
                                    tint = palette.muted,
                                    modifier = Modifier.clickable {
                                        // The app created this file, so Android lets it delete without a prompt.
                                        runCatching { context.contentResolver.delete(video.uri, null, null) }
                                        version++
                                    },
                                )
                            }
                        },
                    )
                }
            }
        }
    }

    trimTarget?.let { target ->
        TrimDialog(
            palette = palette,
            video = target,
            onDismiss = { trimTarget = null },
            onSaved = {
                trimTarget = null
                version++
            },
        )
    }
}

fun playVideo(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_VIEW)
        .setDataAndType(uri, "video/mp4")
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    runCatching { context.startActivity(intent) }
}

private fun shareVideo(context: Context, uri: Uri) {
    val intent = Intent(Intent.ACTION_SEND)
        .setType("video/mp4")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    runCatching { context.startActivity(Intent.createChooser(intent, "Video share karein")) }
}

private fun formatDate(seconds: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(seconds * 1000))

fun formatDuration(ms: Long): String {
    val total = (ms / 1000).toInt()
    return "%02d:%02d".format(total / 60, total % 60)
}
