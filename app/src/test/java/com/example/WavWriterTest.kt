package com.example

import com.example.tts.WavWriter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * The native KittenTTS engine cannot run on the JVM, but the PCM→WAV assembly
 * can: these tests prove a note becomes a structurally valid, playable file
 * whose size and duration match the samples it was built from.
 */
class WavWriterTest {

    private val sampleRate = 24_000

    private fun ascii(bytes: ByteArray, offset: Int, length: Int): String =
        String(bytes, offset, length, Charsets.US_ASCII)

    private fun int(bytes: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(bytes, offset, 4).order(ByteOrder.LITTLE_ENDIAN).int

    private fun short(bytes: ByteArray, offset: Int): Int =
        ByteBuffer.wrap(bytes, offset, 2).order(ByteOrder.LITTLE_ENDIAN).short.toInt()

    private fun sample(bytes: ByteArray, index: Int): Int =
        ByteBuffer.wrap(bytes, WavWriter.HEADER_BYTES + index * 2, 2)
            .order(ByteOrder.LITTLE_ENDIAN)
            .short
            .toInt()

    @Test
    fun `writes a valid mono 16-bit PCM header`() {
        val samples = FloatArray(2_400)
        val bytes = WavWriter.encode(samples, sampleRate)
        val dataBytes = samples.size * 2

        assertEquals(WavWriter.HEADER_BYTES + dataBytes, bytes.size)
        assertEquals("RIFF", ascii(bytes, 0, 4))
        assertEquals(bytes.size - 8, int(bytes, 4)) // RIFF size = file size - 8
        assertEquals("WAVE", ascii(bytes, 8, 4))
        assertEquals("fmt ", ascii(bytes, 12, 4))
        assertEquals(16, int(bytes, 16)) // PCM fmt chunk size
        assertEquals(1, short(bytes, 20)) // PCM
        assertEquals(1, short(bytes, 22)) // mono
        assertEquals(sampleRate, int(bytes, 24))
        assertEquals(sampleRate * 2, int(bytes, 28)) // byte rate
        assertEquals(2, short(bytes, 32)) // block align
        assertEquals(16, short(bytes, 34)) // bits per sample
        assertEquals("data", ascii(bytes, 36, 4))
        assertEquals(dataBytes, int(bytes, 40))
    }

    @Test
    fun `clamps and rounds float samples into signed 16-bit pcm`() {
        val bytes = WavWriter.encode(floatArrayOf(2f, -2f, 0f, 0.5f), sampleRate)

        assertEquals(32767, sample(bytes, 0))
        assertEquals(-32767, sample(bytes, 1))
        assertEquals(0, sample(bytes, 2))
        assertEquals(16384, sample(bytes, 3))
    }

    @Test
    fun `duration is derived from samples and sample rate`() {
        assertEquals(1_000L, WavWriter.durationMs(24_000, 24_000))
        assertEquals(500L, WavWriter.durationMs(12_000, 24_000))
        assertEquals(41L, WavWriter.durationMs(1_000, 24_000))
        assertEquals(0L, WavWriter.durationMs(0, 24_000))
        assertEquals(0L, WavWriter.durationMs(100, 0))
    }

    @Test
    fun `concatenated chunks produce a playable file consistent with its samples`() {
        val first = FloatArray(1_000) { 0.25f }
        val second = FloatArray(14_000) { -0.25f }
        val file = File.createTempFile("note_audio_", ".wav")
        try {
            WavWriter.write(file, listOf(first, second), 16_000)

            val totalSamples = first.size + second.size
            val bytes = file.readBytes()

            assertEquals((WavWriter.HEADER_BYTES + totalSamples * 2).toLong(), file.length())
            assertEquals("RIFF", ascii(bytes, 0, 4))
            assertEquals("WAVE", ascii(bytes, 8, 4))
            assertEquals("data", ascii(bytes, 36, 4))
            assertEquals(totalSamples * 2, int(bytes, 40))
            assertEquals(16_000, int(bytes, 24))
            assertEquals(8192, sample(bytes, 0)) // 0.25 * 32767 rounded
            assertEquals(-8192, sample(bytes, totalSamples - 1))

            val samplesReadBack = ((file.length() - WavWriter.HEADER_BYTES) / 2).toInt()
            assertEquals(totalSamples, samplesReadBack)
            assertEquals(937L, WavWriter.durationMs(samplesReadBack, 16_000))
            assertTrue(file.length() > WavWriter.HEADER_BYTES)
        } finally {
            file.delete()
        }
    }
}
