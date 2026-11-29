package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.JournalEntry
import com.example.repository.JournalRepository
import com.example.tts.WavWriter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/**
 * The WAV assembly is tested separately; this proves the generated file is
 * actually attached to the note as a voice note with its transcript, so the
 * existing audio list (which renders `audioRecords` with a play button) can
 * play it. Room runs in memory here; only MediaPlayer playback is device-only.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoteAudioAttachmentTest {

    @Test
    fun `generated wav becomes a playable voice note with its transcript`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repository = JournalRepository(
                context,
                database,
                semanticProcessingEnabled = false
            )
            val entryId = repository.saveEntry(
                JournalEntry(title = "Idea para el proyecto", body = "Texto que se convierte en voz.")
            )

            val audioDir = File(context.filesDir, "audio_recordings").apply { mkdirs() }
            val wav = File(audioDir, "note_test.wav")
            WavWriter.write(wav, FloatArray(24_000) { 0.1f }, 24_000)
            val transcript = "Idea para el proyecto. Texto que se convierte en voz."

            repository.addAudioRecord(
                entryId = entryId,
                title = "Audio de la nota",
                filePath = wav.absolutePath,
                durationMs = WavWriter.durationMs(24_000, 24_000),
                transcript = transcript,
                status = "COMPLETED"
            )

            val stored = database.journalDao().getEntryWithRelations(entryId)
            assertTrue(stored != null)
            val records = stored!!.audioRecords
            assertEquals(1, records.size)

            val record = records.first()
            assertEquals("Audio de la nota", record.title)
            assertEquals(transcript, record.transcript)
            assertEquals(1_000L, record.durationMs)
            assertEquals("COMPLETED", record.transcriptionStatus)
            assertTrue("the wav must still exist for playback", File(record.filePath).exists())
            assertTrue("the file must be a real wav", File(record.filePath).length() > WavWriter.HEADER_BYTES)
        } finally {
            database.close()
        }
    }
}
