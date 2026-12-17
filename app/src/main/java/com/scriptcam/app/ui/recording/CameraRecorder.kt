package com.scriptcam.app.ui.recording

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.provider.MediaStore
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.ExperimentalAudioApi
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Shows the live camera preview (back or front) and binds a video capture use case.
 * [onCaptureReady] is called once the camera is bound and recording can start.
 */
@OptIn(ExperimentalAudioApi::class)
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    useFront: Boolean,
    quality: Quality = Quality.HD,
    onCaptureReady: (VideoCapture<Recorder>) -> Unit,
    onBindError: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }

    DisposableEffect(lifecycleOwner, useFront, quality) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            val cameraProvider = future.get()
            provider = cameraProvider
            try {
                // Phone's built-in stabilization keeps the picture steady while you move.
                val preview = Preview.Builder()
                    .setPreviewStabilizationEnabled(true)
                    .build()
                preview.setSurfaceProvider(previewView.surfaceProvider)

                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(quality))
                    // Voice source: phone's built-in noise suppression and voice clean-up.
                    .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                    .build()
                val capture = VideoCapture.Builder(recorder)
                    .setVideoStabilizationEnabled(true)
                    .build()

                val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                onCaptureReady(capture)
            } catch (e: Exception) {
                onBindError(e.message ?: "unknown error")
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            provider?.unbindAll()
        }
    }

    AndroidView(factory = { previewView }, modifier = modifier)
}

/**
 * Starts recording into the device gallery (Movies/ScriptCam).
 * [onFinished] receives true when the file was saved without error.
 */
@SuppressLint("MissingPermission")
fun startRecording(
    context: Context,
    capture: VideoCapture<Recorder>,
    withAudio: Boolean,
    onFinished: (Boolean) -> Unit,
): Recording {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    val values = ContentValues().apply {
        put(MediaStore.Video.Media.DISPLAY_NAME, "ScriptCam_$stamp.mp4")
        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
        put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/ScriptCam")
    }
    val options = MediaStoreOutputOptions.Builder(
        context.contentResolver,
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
    ).setContentValues(values).build()

    var pending = capture.output.prepareRecording(context, options)
    if (withAudio) {
        pending = pending.withAudioEnabled()
    }
    return pending.start(ContextCompat.getMainExecutor(context)) { event ->
        if (event is VideoRecordEvent.Finalize) {
            onFinished(!event.hasError())
        }
    }
}
