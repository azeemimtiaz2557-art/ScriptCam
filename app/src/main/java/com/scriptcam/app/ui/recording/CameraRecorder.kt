package com.scriptcam.app.ui.recording

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.provider.MediaStore
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.ExperimentalAudioApi
import androidx.camera.video.FallbackStrategy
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

/**
 * Turns the Settings choice (0 = 720p, 1 = 1080p, 2 = 4K) into a CameraX quality selector.
 * If the phone cannot do the chosen quality, CameraX falls back to the nearest lower one.
 */
fun qualityFor(index: Int): QualitySelector = when (index) {
    0 -> QualitySelector.from(Quality.HD)
    2 -> QualitySelector.fromOrderedList(
        listOf(Quality.UHD, Quality.FHD, Quality.HD),
        FallbackStrategy.lowerQualityOrHigherThan(Quality.HD),
    )
    else -> QualitySelector.fromOrderedList(
        listOf(Quality.FHD, Quality.HD),
        FallbackStrategy.lowerQualityOrHigherThan(Quality.HD),
    )
}

/** Video bitrate for each quality choice, so the picture stays sharp instead of smearing. */
fun bitrateFor(index: Int): Int = when (index) {
    0 -> 8_000_000
    2 -> 45_000_000
    else -> 16_000_000
}

/** Asks the camera for its highest available preview size so the picture stays sharp. */
private fun highestPreviewResolution(): ResolutionSelector = ResolutionSelector.Builder()
    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
    .build()

/**
 * Shows the live camera preview (back or front) and binds the video capture use case.
 * [onCaptureReady] gets the capture and the bound camera (used for torch, zoom, focus, exposure).
 * Pinch zooms the picture, a tap sets focus. [onZoomChanged] reports the new zoom ratio.
 */
@OptIn(ExperimentalAudioApi::class)
@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    useFront: Boolean,
    qualityIndex: Int,
    onCaptureReady: (VideoCapture<Recorder>, Camera) -> Unit,
    onBindError: (String) -> Unit = {},
    onZoomChanged: (Float) -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraRef = remember { AtomicReference<Camera?>(null) }
    val zoomCallback by rememberUpdatedState(onZoomChanged)

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
        }
    }

    // Touch handling: pinch to zoom, tap to focus.
    remember {
        val scaleDetector = ScaleGestureDetector(
            context,
            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                override fun onScale(detector: ScaleGestureDetector): Boolean {
                    val camera = cameraRef.get() ?: return true
                    val zoom = camera.cameraInfo.zoomState.value ?: return true
                    val target = (zoom.zoomRatio * detector.scaleFactor)
                        .coerceIn(zoom.minZoomRatio, zoom.maxZoomRatio)
                    camera.cameraControl.setZoomRatio(target)
                    zoomCallback(target)
                    return true
                }
            },
        )
        val tapDetector = GestureDetector(
            context,
            object : GestureDetector.SimpleOnGestureListener() {
                override fun onDown(e: MotionEvent): Boolean = true

                override fun onSingleTapUp(e: MotionEvent): Boolean {
                    val point = previewView.meteringPointFactory.createPoint(e.x, e.y)
                    cameraRef.get()?.cameraControl?.startFocusAndMetering(
                        FocusMeteringAction.Builder(point).build(),
                    )
                    return true
                }
            },
        )
        previewView.setOnTouchListener { _, event ->
            scaleDetector.onTouchEvent(event)
            tapDetector.onTouchEvent(event)
            true
        }
        Unit
    }

    DisposableEffect(lifecycleOwner, useFront, qualityIndex) {
        val future = ProcessCameraProvider.getInstance(context)
        var provider: ProcessCameraProvider? = null
        future.addListener({
            val cameraProvider = future.get()
            provider = cameraProvider
            try {
                val preview = Preview.Builder()
                    .setResolutionSelector(highestPreviewResolution())
                    // Phone's built-in stabilization keeps the picture steady while you move.
                    .setPreviewStabilizationEnabled(true)
                    .build()
                preview.setSurfaceProvider(previewView.surfaceProvider)

                val recorder = Recorder.Builder()
                    .setQualitySelector(qualityFor(qualityIndex))
                    .setTargetVideoEncodingBitRate(bitrateFor(qualityIndex))
                    // Voice source: phone's built-in noise suppression and voice clean-up.
                    .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                    .build()
                val capture = VideoCapture.Builder(recorder)
                    .setVideoStabilizationEnabled(true)
                    .build()

                val selector = if (useFront) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                cameraProvider.unbindAll()
                val camera = cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                cameraRef.set(camera)
                onCaptureReady(capture, camera)
            } catch (e: Exception) {
                onBindError(e.message ?: "unknown error")
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            cameraRef.set(null)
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
