package com.example.player

import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.min

@OptIn(UnstableApi::class)
class PcmVisualizerAudioProcessor : BaseAudioProcessor() {

    private var lastEmitMs = 0L
    private val smoothed = FloatArray(BAR_COUNT) { 0.08f }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT) {
            inputAudioFormat
        } else {
            AudioProcessor.AudioFormat.NOT_SET
        }
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val remaining = inputBuffer.remaining()
        if (remaining == 0) return

        val now = System.currentTimeMillis()
        if (now - lastEmitMs >= 42L) {
            lastEmitMs = now
            val readOnly = inputBuffer.asReadOnlyBuffer().order(ByteOrder.LITTLE_ENDIAN)
            analyzePcm(readOnly, inputAudioFormat.channelCount.coerceAtLeast(1))
        }

        val out = replaceOutputBuffer(remaining)
        out.put(inputBuffer)
        out.flip()
    }

    private fun analyzePcm(buffer: ByteBuffer, channels: Int) {
        val totalShorts = buffer.remaining() / 2
        if (totalShorts < BAR_COUNT * channels) return

        val bucketEnergy = FloatArray(BAR_COUNT)
        val bucketCounts = IntArray(BAR_COUNT)

        var prevSample = 0f
        var frameIdx = 0
        val step = (totalShorts / (BAR_COUNT * 8 * channels)).coerceAtLeast(1) * channels

        var i = 0
        while (i + 1 < totalShorts) {
            val idxBytes = i * 2
            if (idxBytes + 1 >= buffer.limit()) break
            val raw = buffer.getShort(idxBytes).toFloat() / 32768f
            val diff = abs(raw - prevSample)
            prevSample = raw

            // Distribute energy across low-to-high pseudo-bands using sample + high-frequency delta
            val barIdx = frameIdx % BAR_COUNT
            val bandWeight = if (barIdx < 8) {
                abs(raw) * 1.35f
            } else if (barIdx < 16) {
                (abs(raw) * 0.7f + diff * 0.8f)
            } else {
                diff * 1.45f
            }

            bucketEnergy[barIdx] += bandWeight
            bucketCounts[barIdx]++
            frameIdx++
            i += step
        }

        val output = List(BAR_COUNT) { idx ->
            val count = bucketCounts[idx].coerceAtLeast(1)
            val avg = bucketEnergy[idx] / count
            val normalized = (ln(1.0 + avg * 14.0) / ln(15.0)).toFloat().coerceIn(0.06f, 1.0f)
            // Fast attack, smooth decay
            val current = smoothed[idx]
            val next = if (normalized > current) {
                current * 0.35f + normalized * 0.65f
            } else {
                current * 0.78f + normalized * 0.22f
            }
            smoothed[idx] = next
            min(1.0f, next.coerceIn(0.06f, 1.0f))
        }

        PlaybackStateBus.updateSpectrum(output)
    }

    override fun onReset() {
        smoothed.fill(0.08f)
        PlaybackStateBus.resetSpectrum()
    }

    companion object {
        const val BAR_COUNT = 24
    }
}
