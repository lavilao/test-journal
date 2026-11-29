package com.example.tts

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.roundToInt

/**
 * PCM→WAV assembly for the generated voice notes.
 *
 * KittenTTS produces float samples; a note needs a real, playable file, so this
 * is the piece that wraps them in a mono 16-bit PCM WAV container. It is pure
 * Kotlin on purpose: the format can be verified on the JVM without the native
 * ONNX engine, and [KittenTtsEngine] only supplies the samples.
 */
object WavWriter {

    const val HEADER_BYTES = 44
    const val BITS_PER_SAMPLE = 16
    const val CHANNELS = 1

    /** Number of samples -> playback duration for [sampleRate]. */
    fun durationMs(totalSamples: Int, sampleRate: Int): Long {
        if (sampleRate <= 0 || totalSamples <= 0) return 0L
        return totalSamples * 1000L / sampleRate
    }

    /** A complete WAV file (header + data) from one contiguous sample buffer. */
    fun encode(samples: FloatArray, sampleRate: Int): ByteArray =
        encode(listOf(samples), sampleRate)

    /**
     * A complete WAV file from several sample pieces, concatenated in order
     * (the engine synthesizes one piece per text chunk).
     */
    fun encode(pieces: List<FloatArray>, sampleRate: Int): ByteArray {
        require(sampleRate > 0) { "sampleRate must be positive" }
        val totalSamples = pieces.sumOf { it.size }
        val dataBytes = totalSamples * 2
        val buffer = ByteBuffer
            .allocate(HEADER_BYTES + dataBytes)
            .order(ByteOrder.LITTLE_ENDIAN)
        writeHeader(buffer, dataBytes, sampleRate)
        pieces.forEach { piece ->
            piece.forEach { sample ->
                val value = (sample.coerceIn(-1f, 1f) * 32767f).roundToInt()
                buffer.put((value and 0xFF).toByte())
                buffer.put(((value shr 8) and 0xFF).toByte())
            }
        }
        return buffer.array()
    }

    fun write(output: File, samples: FloatArray, sampleRate: Int) =
        write(output, listOf(samples), sampleRate)

    fun write(output: File, pieces: List<FloatArray>, sampleRate: Int) {
        output.parentFile?.mkdirs()
        val bytes = encode(pieces, sampleRate)
        output.outputStream().buffered(64 * 1024).use { it.write(bytes) }
    }

    private fun writeHeader(buffer: ByteBuffer, dataBytes: Int, sampleRate: Int) {
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + dataBytes)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(1) // PCM
        buffer.putShort(CHANNELS.toShort())
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * CHANNELS * (BITS_PER_SAMPLE / 8))
        buffer.putShort((CHANNELS * (BITS_PER_SAMPLE / 8)).toShort())
        buffer.putShort(BITS_PER_SAMPLE.toShort())
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(dataBytes)
    }
}
