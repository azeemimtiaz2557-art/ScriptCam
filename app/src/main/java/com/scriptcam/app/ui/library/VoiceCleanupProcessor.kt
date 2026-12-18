package com.scriptcam.app.ui.library

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import kotlin.math.abs

/**
 * Simple voice clean-up without AI:
 * - Noise gate: very quiet parts (background hiss) are muted.
 * - Gain: speech is lifted a little so it is easier to hear.
 * Works on 16-bit PCM audio.
 */
@UnstableApi
class VoiceCleanupProcessor : BaseAudioProcessor() {

    private val gateThreshold = 0.02f   // about -34 dB. Quieter sounds are treated as noise.
    private val gain = 1.4f

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val output = replaceOutputBuffer(inputBuffer.remaining())
        while (inputBuffer.remaining() >= 2) {
            val sample = inputBuffer.short.toFloat() / 32768f
            var value = if (abs(sample) < gateThreshold) 0f else sample * gain
            value = value.coerceIn(-1f, 1f)
            output.putShort((value * 32767f).toInt().toShort())
        }
        output.flip()
    }
}
