package com.example.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.model.AudioRecordItem
import com.example.data.model.AutolinkSpan
import com.example.data.model.EntityItem
import com.example.data.model.EntityMention
import com.example.data.model.EntityType
import com.example.data.model.EntityWithEntries
import com.example.data.model.EntryEntityCrossRef
import com.example.data.model.EntryTagCrossRef
import com.example.data.model.EntryWithRelations
import com.example.data.model.EventItem
import com.example.data.model.FacePersonAssociation
import com.example.data.model.GraphEdge
import com.example.data.model.GraphNode
import com.example.data.model.GraphNodeType
import com.example.data.model.HybridSearchResult
import com.example.data.model.JournalEntry
import com.example.data.model.JournalPage
import com.example.data.model.KnowledgeGraphData
import com.example.data.model.LocalReminder
import com.example.data.model.MediaItem
import com.example.data.model.RelatedEntryDetail
import com.example.data.model.Relationship
import com.example.data.model.StorageBreakdown
import com.example.data.model.SuggestedTag
import com.example.data.model.Tag
import java.io.File
import com.example.semantic.MindForgerSemanticEngine
import com.example.semantic.MlKitAnalyzer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

class JournalRepository(
    private val context: Context,
    private val database: AppDatabase = AppDatabase.getInstance(context),
    // The background semantic indexer is skipped by JVM tests, where ML Kit
    // and the native models are not available; production always keeps it on.
    private val semanticProcessingEnabled: Boolean = true
) {
    private val dao = database.journalDao()
    private val reminderDao = database.localReminderDao()
    private val semanticScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val allEntriesWithRelations: Flow<List<EntryWithRelations>> = dao.getAllEntriesWithRelations()
    val allEntities: Flow<List<EntityItem>> = dao.getAllEntities()

    /** Window of recent active notes used by the desk (bounded, not the whole journal). */
    fun deskEntriesWithRelations(limit: Int): Flow<List<EntryWithRelations>> =
        dao.getDeskEntriesWithRelations(limit)

    fun topEntities(limit: Int): Flow<List<EntityItem>> = dao.getTopEntities(limit)

    val deskTotals: Flow<com.example.data.model.DeskTotals> = dao.observeDeskTotals()
    val allTags: Flow<List<Tag>> = dao.getAllTags()
    val allEvents: Flow<List<EventItem>> = dao.getAllEvents()
    val allReminders: Flow<List<LocalReminder>> = reminderDao.getAllReminders()
    val activeReminders: Flow<List<LocalReminder>> = reminderDao.getActiveReminders()
    val nextActiveReminder: Flow<LocalReminder?> = reminderDao.getNextActiveReminder()

    suspend fun saveReminder(reminder: LocalReminder): Long = withContext(Dispatchers.IO) {
        reminderDao.insertReminder(reminder)
    }

    suspend fun setReminderCompleted(id: Long, isCompleted: Boolean) = withContext(Dispatchers.IO) {
        reminderDao.setCompleted(id, isCompleted)
    }

    suspend fun deleteReminder(id: Long) = withContext(Dispatchers.IO) {
        reminderDao.deleteReminderById(id)
    }

    fun getEntryWithRelations(id: Long): Flow<EntryWithRelations?> = dao.getEntryWithRelationsFlow(id)

    fun getEntityWithEntries(entityId: Long): Flow<EntityWithEntries?> = dao.getEntityWithEntries(entityId)

    fun getRelatedEntries(entryId: Long): Flow<List<RelatedEntryDetail>> {
        return dao.getRelationshipsForEntry(entryId).map { relationships ->
            relationships.mapNotNull { rel ->
                val otherId = if (rel.sourceEntryId == entryId) rel.targetEntryId else rel.sourceEntryId
                val otherEntry = dao.getEntryById(otherId)
                if (otherEntry != null) {
                    RelatedEntryDetail(entry = otherEntry, relationship = rel)
                } else null
            }
        }
    }

    fun getSuggestedTagsForEntry(entryId: Long): Flow<List<SuggestedTag>> =
        dao.getSuggestedTagsForEntry(entryId)

    fun getFaceAssociationsForMedia(mediaId: Long): Flow<List<FacePersonAssociation>> =
        dao.getFaceAssociationsForMedia(mediaId)

    fun getMediaForPerson(personId: Long): Flow<List<MediaItem>> =
        dao.getMediaForPerson(personId)

    fun getForgottenThreads(): Flow<List<EntityItem>> {
        val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000)
        return dao.getForgottenThreads(cutoffTimestamp = thirtyDaysAgo, minMentions = 2)
    }

    /**
     * Same month/day in previous years, filtered and limited in SQL. Falls back
     * to an empty list on failure so the home never crashes for one card.
     */
    suspend fun getOnThisDayMemories(limit: Int = 6): List<JournalEntry> = withContext(Dispatchers.IO) {
        runCatching {
            val today = Calendar.getInstance()
            val monthDay = String.format(
                Locale.US,
                "%02d-%02d",
                today.get(Calendar.MONTH) + 1,
                today.get(Calendar.DAY_OF_MONTH)
            )
            val startOfYear = Calendar.getInstance().apply {
                set(Calendar.MONTH, Calendar.JANUARY)
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            dao.getOnThisDayEntries(monthDay, startOfYear, limit)
        }.getOrDefault(emptyList())
    }

    /**
     * Compute Autolink Spans for an entry without modifying original source text.
     */
    suspend fun getAutolinksForEntry(entryId: Long): List<AutolinkSpan> = withContext(Dispatchers.IO) {
        val entry = dao.getEntryById(entryId) ?: return@withContext emptyList()
        val knownEntities = dao.getAllEntitiesSnapshot()
        MindForgerSemanticEngine.findAutolinks(entry.body, knownEntities)
    }

    /**
     * Immediate save of journal entry, followed by background asynchronous semantic processing.
     * Auto-save calls this frequently without blocking the UI.
     */
    fun persistImageToLocalStorage(sourceUri: Uri): String {
        return try {
            val scheme = sourceUri.scheme
            if (scheme == "file" || scheme == null) {
                return sourceUri.toString()
            }
            val imagesDir = File(context.filesDir, "journal_images").apply { mkdirs() }
            val extension = context.contentResolver.getType(sourceUri)?.let { mime ->
                when {
                    mime.contains("png") -> "png"
                    mime.contains("webp") -> "webp"
                    else -> "jpg"
                }
            } ?: "jpg"
            val destFile = File(imagesDir, "img_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}.$extension")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            try {
                context.contentResolver.takePersistableUriPermission(
                    sourceUri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {}
            Uri.fromFile(destFile).toString()
        } catch (e: Exception) {
            sourceUri.toString()
        }
    }

    suspend fun saveEntry(
        entry: JournalEntry,
        manualTags: List<String> = emptyList(),
        attachedImageUri: Uri? = null,
        pages: List<JournalPage> = emptyList(),
        audioRecords: List<AudioRecordItem> = emptyList(),
        attachedImages: List<Uri> = emptyList(),
        // When true the passed lists are the whole truth for this entry:
        // sections, voice notes and photos missing from them are deleted.
        // Only the full editor passes this; quick actions keep appending.
        pruneMissing: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        val wordCount = entry.body.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
        val pagesText = pages.joinToString("\n") { "${it.title}\n${it.body}" }
        val currentHash = MindForgerSemanticEngine.computeContentHash(entry.title, "${entry.body}\n$pagesText")

        // v1.6: photos are a LIST. The legacy single-uri param still works
        // (first position) so every existing caller keeps behaving.
        val requestedUris: List<Uri> = (listOfNotNull(attachedImageUri) + attachedImages).distinct()
        val persistedUris: List<String> = requestedUris.map { persistImageToLocalStorage(it) }

        val savedImageUri = if (pruneMissing) {
            persistedUris.firstOrNull()
        } else {
            persistedUris.firstOrNull() ?: entry.imageUri
        }

        val newUris = mutableListOf<Uri>()
        val entryId = database.withTransaction {
            // The editor only owns editable fields, not the note's history.
            val original = if (pruneMissing && entry.id != 0L) {
                checkNotNull(dao.getEntryById(entry.id)) { "Note no longer exists" }
            } else null
            val entryToSave = entry.copy(
                createdAt = original?.createdAt ?: entry.createdAt,
                journalDate = original?.journalDate ?: entry.journalDate,
                isFavorite = original?.isFavorite ?: entry.isFavorite,
                isArchived = original?.isArchived ?: entry.isArchived,
                sortOrder = original?.sortOrder ?: entry.sortOrder,
                language = if (original != null) original.language else entry.language,
                dueDate = if (original != null) original.dueDate else entry.dueDate,
                location = if (original != null) original.location else entry.location,
                wordCount = wordCount,
                contentHash = currentHash,
                updatedAt = System.currentTimeMillis(),
                imageUri = savedImageUri
            )

            val entryId = if (entryToSave.id == 0L) {
                dao.insertEntry(entryToSave)
            } else {
                dao.updateEntry(entryToSave)
                entryToSave.id
            }

            // Save pages. Sections removed in the editor are also removed from the
            // database, otherwise they reappeared on the next open and broke the
            // stored pageIndex ordering.
            if (pruneMissing) {
                val keptPageIds = pages.mapNotNull { p -> p.id.takeIf { it != 0L } }.toSet()
                dao.getPagesForEntrySnapshot(entryId)
                    .filter { it.id !in keptPageIds }
                    .forEach { dao.deletePageById(it.id) }
            }
            pages.forEachIndexed { idx, page ->
                val pHash = MindForgerSemanticEngine.computeContentHash(page.title, page.body)
                val pageToSave = page.copy(entryId = entryId, pageIndex = idx, contentHash = pHash, updatedAt = System.currentTimeMillis())
                if (pageToSave.id == 0L) {
                    dao.insertPage(pageToSave)
                } else {
                    dao.updatePage(pageToSave)
                }
            }

            // Save pending or edited audio recordings, and delete the removed ones.
            if (pruneMissing) {
                val keptAudioIds = audioRecords.mapNotNull { a -> a.id.takeIf { it != 0L } }.toSet()
                dao.getAudioRecordsForEntrySnapshot(entryId)
                    .filter { it.id !in keptAudioIds }
                    .forEach { dao.deleteAudioRecordById(it.id) }
            }
            audioRecords.forEach { audio ->
                if (audio.id == 0L) {
                    dao.insertAudioRecord(audio.copy(entryId = entryId))
                } else {
                    dao.updateAudioRecord(audio.copy(entryId = entryId))
                }
            }

            // Preserve the source of retained tags and unlink only removed tags.
            val retained = if (pruneMissing) {
                val requested = manualTags.map { it.trim().lowercase(Locale.ROOT) }.toSet()
                val linked = dao.getTagsForEntry(entryId)
                val removed = linked.filter { it.normalizedName !in requested }
                removed.forEach { dao.removeTagFromEntry(entryId, it.id) }
                if (removed.isNotEmpty()) dao.pruneOrphanTags()
                linked.map { it.normalizedName }.toSet()
            } else emptySet()
            manualTags.forEach { tagName ->
                val norm = tagName.trim().lowercase(Locale.ROOT)
                if (norm.isNotBlank() && norm !in retained) {
                    val existingTag = dao.getTagByNormalized(norm)
                    val tagId = existingTag?.id ?: dao.insertTag(
                        Tag(name = tagName.trim(), normalizedName = norm, source = "MANUAL", confidence = 1.0f)
                    )
                    dao.insertEntryTagCrossRef(EntryTagCrossRef(entryId = entryId, tagId = tagId, source = "MANUAL"))
                }
            }

            // ------------------------------------------------------------------
            // v1.6 media SYNC: the entry's photo set is exactly the requested
            // set — no more duplicate rows on every re-save (the old code
            // INSERTED a new MediaItem for attachedImageUri on each save), and
            // photos attached later (detail screen / share intake) are no
            // longer orphaned: they are now part of the synced set.
            // ------------------------------------------------------------------
            if (pruneMissing || requestedUris.isNotEmpty()) {
                val existing = dao.getMediaListForEntry(entryId)
                val existingByUri = existing.associateBy { it.uri }
                existing.filter { it.uri !in persistedUris }.forEach { dao.deleteMediaById(it.id) }
                persistedUris.forEachIndexed { idx, uriStr ->
                    val row = existingByUri[uriStr]
                    if (row == null) {
                        newUris.add(Uri.parse(uriStr))
                    } else if (row.sortOrder != idx) {
                        dao.updateMediaItem(row.copy(sortOrder = idx))
                    }
                }
            }
            entryId
        }

        // Only start analysis after the transaction commits.
        newUris.forEach { uri ->
            semanticScope.launch {
                val item = analyzeMediaCandidate(entryId, uri, caption = "", sortOrder = persistedUris.indexOf(uri.toString()))
                dao.insertMediaItem(item)
                processSemanticIntelligence(entryId)
            }
        }

        // Trigger asynchronous background semantic pipeline
        if (semanticProcessingEnabled) {
            semanticScope.launch {
                processSemanticIntelligence(entryId)
            }
        }

        entryId
    }

    suspend fun savePage(page: JournalPage): Long = withContext(Dispatchers.IO) {
        val pHash = MindForgerSemanticEngine.computeContentHash(page.title, page.body)
        val toSave = page.copy(contentHash = pHash, updatedAt = System.currentTimeMillis())
        val id = if (toSave.id == 0L) {
            dao.insertPage(toSave)
        } else {
            dao.updatePage(toSave)
            toSave.id
        }
        semanticScope.launch {
            processSemanticIntelligence(toSave.entryId)
        }
        id
    }

    suspend fun deletePage(pageId: Long, entryId: Long) = withContext(Dispatchers.IO) {
        dao.deletePageById(pageId)
        semanticScope.launch {
            processSemanticIntelligence(entryId)
        }
    }

    fun getChildPages(parentId: Long): Flow<List<EntryWithRelations>> =
        dao.getChildEntriesWithRelations(parentId)

    suspend fun toggleEntryPinned(id: Long, pinned: Boolean) = withContext(Dispatchers.IO) {
        dao.setEntryPinned(id, pinned, System.currentTimeMillis())
    }

    suspend fun updateEntryStatus(id: Long, status: String) = withContext(Dispatchers.IO) {
        dao.updateEntryStatus(id, status, System.currentTimeMillis())
    }

    suspend fun updateWorkspaceProperties(
        id: Long,
        parentEntryId: Long?,
        iconEmoji: String,
        coverColorHex: String?,
        pageType: String,
        status: String,
        priority: String,
        isPinned: Boolean
    ) = withContext(Dispatchers.IO) {
        val safeParent = if (parentEntryId == id) null else parentEntryId
        dao.updateWorkspaceProperties(
            id = id,
            parentEntryId = safeParent,
            iconEmoji = iconEmoji.ifBlank { "📄" },
            coverColorHex = coverColorHex,
            pageType = pageType,
            status = status,
            priority = priority,
            isPinned = isPinned,
            updatedAt = System.currentTimeMillis()
        )
    }

    suspend fun createSubPage(
        parentId: Long,
        title: String,
        body: String = "",
        iconEmoji: String = "📄",
        pageType: String = "PAGE",
        status: String = "Inbox"
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val entry = JournalEntry(
            title = title.trim().ifBlank { "Nueva sub-página" },
            body = body,
            createdAt = now,
            updatedAt = now,
            journalDate = now,
            parentEntryId = parentId,
            iconEmoji = iconEmoji.ifBlank { "📄" },
            pageType = pageType,
            status = status
        )
        saveEntry(entry)
    }

    suspend fun getBreadcrumbs(entryId: Long): List<JournalEntry> = withContext(Dispatchers.IO) {
        val chain = mutableListOf<JournalEntry>()
        val visited = mutableSetOf<Long>()
        var current = dao.getEntryById(entryId)
        while (current != null && visited.add(current.id)) {
            chain.add(current)
            val pId = current.parentEntryId ?: break
            current = dao.getEntryById(pId)
        }
        chain.reversed()
    }

    suspend fun toggleChecklistLine(entryId: Long, lineIndex: Int): Boolean = withContext(Dispatchers.IO) {
        val entry = dao.getEntryById(entryId) ?: return@withContext false
        val lines = entry.body.lines().toMutableList()
        if (lineIndex !in lines.indices) return@withContext false
        val line = lines[lineIndex]
        val unchecked = Regex("^(\\s*[-*+]\\s+)\\[ \\](.*)$")
        val checked = Regex("^(\\s*[-*+]\\s+)\\[[xX]\\](.*)$")
        val updated = when {
            unchecked.matches(line) -> unchecked.replace(line, "$1[x]$2")
            checked.matches(line) -> checked.replace(line, "$1[ ]$2")
            else -> return@withContext false
        }
        lines[lineIndex] = updated
        val newBody = lines.joinToString("\n")
        val wc = newBody.trim().split(Regex("\\s+")).filter { it.isNotBlank() }.size
        dao.updateEntryBodyOnly(entryId, newBody, wc, System.currentTimeMillis())
        true
    }

    suspend fun addPhotoToEntry(entryId: Long, uri: Uri, caption: String = ""): Long = withContext(Dispatchers.IO) {
        val persistentUriString = persistImageToLocalStorage(uri)
        val persistentUri = Uri.parse(persistentUriString)
        val sortOrder = dao.getMediaListForEntry(entryId).size
        val mediaId = dao.insertMediaItem(
            MediaItem(
                entryId = entryId,
                uri = persistentUriString,
                caption = caption,
                sortOrder = sortOrder
            )
        )
        // v1.6: the legacy entry.imageUri (single-photo field still read by
        // thumbnails/search surfaces) is filled when empty, so photos added
        // from the detail screen or via share-intake become VISIBLE instead
        // of living in an unrendered table.
        dao.getEntryById(entryId)?.let { row ->
            if (row.imageUri.isNullOrBlank()) {
                dao.updateEntry(row.copy(imageUri = persistentUriString))
            }
        }
        semanticScope.launch {
            val analyzed = analyzeMediaCandidate(
                entryId = entryId,
                uri = persistentUri,
                caption = caption,
                sortOrder = sortOrder
            )
            val existing = dao.getMediaById(mediaId)
            if (existing != null) {
                dao.updateMediaItem(
                    existing.copy(
                        labelsJson = analyzed.labelsJson,
                        faceCount = analyzed.faceCount,
                        ocrText = analyzed.ocrText,
                        caption = existing.caption.ifBlank { analyzed.caption }
                    )
                )
            }
            processSemanticIntelligence(entryId)
        }
        mediaId
    }

    data class MirageDescribeOutcome(
        val ok: Boolean,
        val errorMessage: String? = null
    )

    /**
     * Runs Mirage local VLM on an existing attached photo and saves its Spanish
     * scene description, objects, and OCR into Room + semantic search index.
     */
    suspend fun describeMediaWithMirage(mediaId: Long, entryId: Long): Boolean =
        describeMediaWithMirageDetailed(mediaId, entryId).ok

    suspend fun describeMediaWithMirageDetailed(mediaId: Long, entryId: Long): MirageDescribeOutcome =
        withContext(Dispatchers.IO) {
            val media = dao.getMediaById(mediaId)
                ?: return@withContext MirageDescribeOutcome(false, "No se encontró el archivo multimedia.")
            if (!com.example.ai.needle.NeedleModelManager.isMirageDownloaded(context)) {
                return@withContext MirageDescribeOutcome(false, "Descarga o importa primero el modelo Mirage (.cact).")
            }
            if (!com.example.ai.needle.NeedleRuntime.isSupported()) {
                val abi = android.os.Build.SUPPORTED_ABIS.firstOrNull() ?: "esta CPU"
                return@withContext MirageDescribeOutcome(
                    false,
                    "El motor nativo Cactus/Mirage no está incluido para la arquitectura $abi."
                )
            }
            com.example.ai.needle.NeedleModelManager.ensureLoaded(context)
            if (!com.example.ai.needle.NeedleRuntime.isVisionModelLoaded()) {
                val reason = com.example.ai.needle.NeedleRuntime.lastErrorMessage
                    ?: "No se pudo inicializar mirage.cact en memoria."
                return@withContext MirageDescribeOutcome(false, reason)
            }

            val entityNames = runCatching {
                dao.getEntryWithRelations(entryId)?.entities?.map { it.displayName }.orEmpty()
            }.getOrDefault(emptyList())
            val keywords = com.example.ai.needle.WhistleKeywordBuilder.forMirage(context, entityNames)
            val mirage = com.example.ai.needle.NeedleRuntime.describeImageFromUri(
                context = context,
                uri = Uri.parse(media.uri),
                language = "es",
                keywords = keywords
            ) ?: return@withContext MirageDescribeOutcome(
                false,
                com.example.ai.needle.NeedleRuntime.lastErrorMessage
                    ?: "El motor Mirage no pudo analizar esta imagen."
            )

            if (mirage.isEmpty()) {
                return@withContext MirageDescribeOutcome(
                    false,
                    "Mirage no detectó elementos, texto ni escena descriptible en esta foto."
                )
            }

            val existingLabels = parseLabelsArray(media.labelsJson)
            val combinedLabels = (existingLabels + mirage.mergedLabels()).distinct()
            val mirageOcr = mirage.mergedOcrText()
            val combinedOcr = when {
                media.ocrText.isBlank() -> mirageOcr
                mirageOcr.isBlank() || media.ocrText.contains(mirageOcr, ignoreCase = true) -> media.ocrText
                else -> "${media.ocrText}\n$mirageOcr"
            }
            val caption = mirage.formattedJournalCaption().ifBlank { media.caption }
            dao.updateMediaItem(
                media.copy(
                    labelsJson = JSONArray(combinedLabels).toString(),
                    ocrText = combinedOcr,
                    caption = caption
                )
            )
            processSemanticIntelligence(entryId)
            MirageDescribeOutcome(true, null)
        }

    private suspend fun analyzeMediaCandidate(
        entryId: Long,
        uri: Uri,
        caption: String,
        sortOrder: Int
    ): MediaItem {
        val ocrEnabled = com.example.semantic.OcrIndexer.isImageOcrEnabled(context)
        val mirageActive = com.example.ai.needle.NeedleModelManager.isMirageDownloaded(context) &&
            com.example.ai.needle.NeedleModelManager.isMirageVisionEnabled(context)

        val mlAnalysis = if (ocrEnabled) MlKitAnalyzer.analyzeImageFromUri(context, uri) else null
        var mirageResult: com.example.ai.needle.MirageResult? = null
        if (mirageActive) {
            com.example.ai.needle.NeedleModelManager.ensureLoaded(context)
            if (com.example.ai.needle.NeedleRuntime.isVisionModelLoaded()) {
                val entityNames = runCatching {
                    dao.getEntryWithRelations(entryId)?.entities?.map { it.displayName }.orEmpty()
                }.getOrDefault(emptyList())
                val keywords = com.example.ai.needle.WhistleKeywordBuilder.forMirage(context, entityNames)
                mirageResult = com.example.ai.needle.NeedleRuntime.describeImageFromUri(
                    context = context,
                    uri = uri,
                    language = "es",
                    keywords = keywords
                )
            }
        }

        val combinedLabels = ((mlAnalysis?.labels ?: emptyList()) + (mirageResult?.mergedLabels() ?: emptyList())).distinct()
        val mlOcr = mlAnalysis?.ocrText.orEmpty()
        val mirageOcr = mirageResult?.mergedOcrText().orEmpty()
        val combinedOcr = when {
            mlOcr.isBlank() -> mirageOcr
            mirageOcr.isBlank() || mlOcr.contains(mirageOcr, ignoreCase = true) -> mlOcr
            else -> "$mlOcr\n$mirageOcr"
        }
        val resolvedCaption = caption.ifBlank { mirageResult?.formattedJournalCaption().orEmpty() }
        return MediaItem(
            entryId = entryId,
            uri = uri.toString(),
            labelsJson = if (combinedLabels.isNotEmpty()) JSONArray(combinedLabels).toString() else "",
            faceCount = mlAnalysis?.faceCount ?: 0,
            ocrText = combinedOcr,
            caption = resolvedCaption,
            sortOrder = sortOrder
        )
    }

    private fun parseLabelsArray(labelsJson: String): List<String> {
        if (labelsJson.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(labelsJson)
            (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** v1.6: one-shot media list (ordered) for the gallery UI. */
    suspend fun mediaForEntry(entryId: Long): List<MediaItem> = withContext(Dispatchers.IO) {
        dao.getMediaListForEntry(entryId)
    }

    /** Attaches an already-materialized audio file to an existing entry. */
    suspend fun attachAudioRecord(record: AudioRecordItem): Long = withContext(Dispatchers.IO) {
        val id = dao.insertAudioRecord(record)
        semanticScope.launch {
            processSemanticIntelligence(record.entryId)
        }
        id
    }

    suspend fun updatePhotoCaption(mediaId: Long, caption: String) = withContext(Dispatchers.IO) {
        val media = dao.getMediaById(mediaId) ?: return@withContext
        dao.updateMediaItem(media.copy(caption = caption))
    }

    suspend fun deletePhoto(mediaId: Long) = withContext(Dispatchers.IO) {
        val media = dao.getMediaById(mediaId)
        dao.deleteMediaById(mediaId)
        media?.let {
            // v1.6: keep sortOrder dense and entry.imageUri pointing at an
            // existing photo (or null when the gallery is empty).
            val remaining = dao.getMediaListForEntry(it.entryId)
            remaining.forEachIndexed { idx, m ->
                if (m.sortOrder != idx) dao.updateMediaItem(m.copy(sortOrder = idx))
            }
            dao.getEntryById(it.entryId)?.let { row ->
                val newImageUri = remaining.firstOrNull()?.uri
                if (newImageUri != row.imageUri) {
                    dao.updateEntry(row.copy(imageUri = newImageUri))
                }
            }
            semanticScope.launch {
                processSemanticIntelligence(it.entryId)
            }
        }
    }

    suspend fun addAudioRecord(
        entryId: Long,
        title: String,
        filePath: String,
        durationMs: Long,
        transcript: String,
        status: String
    ): Long = withContext(Dispatchers.IO) {
        val id = dao.insertAudioRecord(
            AudioRecordItem(
                entryId = entryId,
                title = title,
                filePath = filePath,
                durationMs = durationMs,
                transcript = transcript,
                transcriptionStatus = status
            )
        )
        // Voice -> Memory: Asynchronously process semantic intelligence from transcript
        if (semanticProcessingEnabled) {
            semanticScope.launch {
                processSemanticIntelligence(entryId)
            }
        }
        id
    }

    suspend fun updateAudioRecordTranscript(
        audioId: Long,
        entryId: Long,
        transcript: String,
        status: String = "COMPLETED"
    ) = withContext(Dispatchers.IO) {
        dao.updateAudioTranscript(audioId, transcript.trim(), status)
        // Reset processedContentHash on the entry so semantic extraction incorporates new transcript
        val entry = dao.getEntryById(entryId)
        if (entry != null) {
            dao.updateEntry(entry.copy(processedContentHash = ""))
        }
        semanticScope.launch {
            processSemanticIntelligence(entryId)
        }
    }

    suspend fun deleteAudioRecord(audioId: Long, entryId: Long) = withContext(Dispatchers.IO) {
        dao.deleteAudioRecordById(audioId)
        semanticScope.launch {
            processSemanticIntelligence(entryId)
        }
    }

    suspend fun deleteEntry(entryId: Long) = deleteEntries(setOf(entryId))

    suspend fun deleteEntries(ids: Set<Long>) = database.withTransaction {
        ids.forEach { entryId ->
            dao.clearTagsForEntry(entryId)
            dao.clearEntitiesForEntry(entryId)
            dao.clearMentionsForEntry(entryId)
            dao.clearSuggestedTagsForEntry(entryId)
            dao.deleteRelationshipsForEntry(entryId)
            dao.deleteMediaForEntry(entryId)
            dao.deletePagesForEntry(entryId)
            dao.deleteAudioRecordsForEntry(entryId)
            dao.deleteEntryById(entryId)
        }
        dao.pruneOrphanEntities()
        dao.pruneOrphanTags()
    }

    suspend fun removeTagFromEntry(entryId: Long, tagId: Long) = withContext(Dispatchers.IO) {
        dao.removeTagFromEntry(entryId, tagId)
        dao.pruneOrphanTags()
        semanticScope.launch {
            processSemanticIntelligence(entryId)
        }
    }

    /**
     * Accept a suggested tag: marks as ACCEPTED and adds to permanent tags.
     */
    suspend fun acceptSuggestedTag(suggestedTag: SuggestedTag) = withContext(Dispatchers.IO) {
        dao.updateSuggestedTagStatus(suggestedTag.id, "ACCEPTED")
        val existingTag = dao.getTagByNormalized(suggestedTag.normalizedName)
        val tagId = existingTag?.id ?: dao.insertTag(
            Tag(name = suggestedTag.name, normalizedName = suggestedTag.normalizedName, source = "AUTO", confidence = suggestedTag.confidence)
        )
        dao.insertEntryTagCrossRef(EntryTagCrossRef(entryId = suggestedTag.entryId, tagId = tagId, confidence = suggestedTag.confidence, source = "AUTO"))
    }

    /**
     * Dismiss a suggested tag.
     */
    suspend fun dismissSuggestedTag(suggestedTagId: Long) = withContext(Dispatchers.IO) {
        dao.updateSuggestedTagStatus(suggestedTagId, "DISMISSED")
    }

    /**
     * Associates a detected face in a media item with a Person Entity.
     */
    suspend fun associateFaceWithPerson(mediaId: Long, faceIndex: Int, personEntityId: Long) = withContext(Dispatchers.IO) {
        dao.insertFacePersonAssociation(
            FacePersonAssociation(
                mediaId = mediaId,
                faceIndex = faceIndex,
                personEntityId = personEntityId
            )
        )
    }

    /**
     * Background Semantic Pipeline (ML Kit + MindForger).
     * Extracts entities & precise text offsets, creates suggested tags, computes explainable links, and clusters events.
     */
    suspend fun processSemanticIntelligence(entryId: Long) = withContext(Dispatchers.IO) {
        val entry = dao.getEntryById(entryId) ?: return@withContext
        val allEntries = dao.getAllEntriesSnapshot()
        val pages = dao.getPagesForEntrySnapshot(entryId)
        val audioRecords = dao.getAudioRecordsForEntrySnapshot(entryId)
        val mediaList = dao.getMediaForEntry(entryId).first()

        val fullText = buildString {
            append(entry.title).append("\n").append(entry.body)
            pages.forEach { p ->
                append("\n\n").append(p.title).append("\n").append(p.body)
            }
            audioRecords.forEach { a ->
                if (a.transcript.isNotBlank()) {
                    append("\n\nVoice: ").append(a.transcript)
                }
            }
            mediaList.forEach { m ->
                if (m.caption.isNotBlank()) {
                    append("\n\nDescripción visual: ").append(m.caption)
                }
                if (m.ocrText.isNotBlank()) {
                    append("\n\nPhoto Text: ").append(m.ocrText)
                }
            }
        }

        val fullHash = MindForgerSemanticEngine.computeContentHash(entry.title, fullText)
        if (fullHash == entry.processedContentHash && entry.processedContentHash.isNotBlank()) {
            // Unchanged content, skip re-processing to save battery
            return@withContext
        }

        // 0. Needle embedding index (true vector semantic search / RAG).
        //    Best effort: without the local model the lexical engine is the
        //    answer and nothing here fails.
        try {
            com.example.semantic.NeedleEmbeddings.upsertEntry(context, entryId, entry.title, fullText)
        } catch (_: Exception) {
        }

        // 1. Language Detection via MLKit
        val detectedLang = MlKitAnalyzer.identifyLanguage(fullText)

        // 2. ML Kit + MindForger Entity Extraction
        val mlKitEntities = MlKitAnalyzer.extractEntitiesWithMlKit(fullText)
        val ruleBasedMentions = MindForgerSemanticEngine.extractEntitiesWithOffsets(fullText)

        // Clear existing derived metadata for this entry
        dao.clearEntitiesForEntry(entryId)
        dao.clearMentionsForEntry(entryId)
        dao.clearSuggestedTagsForEntry(entryId)

        val insertedEntityIds = mutableListOf<Long>()
        val mentionsToInsert = mutableListOf<EntityMention>()

        // Process Rule-Based Entities (People, Places, Organizations, Projects, Topics)
        ruleBasedMentions.forEach { draft ->
            val existing = dao.getEntityByCanonicalAndType(draft.entity.canonicalName, draft.entity.type)
            val entityId = if (existing != null) {
                dao.updateEntity(
                    existing.copy(
                        mentionCount = existing.mentionCount + 1,
                        lastSeen = System.currentTimeMillis()
                    )
                )
                existing.id
            } else {
                dao.insertEntity(draft.entity)
            }
            insertedEntityIds.add(entityId)
            dao.insertEntryEntityCrossRef(EntryEntityCrossRef(entryId = entryId, entityId = entityId, confidence = draft.confidence))

            mentionsToInsert.add(
                EntityMention(
                    entryId = entryId,
                    entityId = entityId,
                    startOffset = draft.startOffset,
                    endOffset = draft.endOffset,
                    rawText = draft.rawText,
                    normalizedValue = draft.normalizedValue,
                    confidence = draft.confidence
                )
            )
        }

        // Process ML Kit Entities (Dates, Money, URLs, Emails, Phones, Addresses)
        mlKitEntities.forEach { mlEntity ->
            val canonical = mlEntity.normalizedValue.ifBlank { mlEntity.rawText }.lowercase(Locale.ROOT)
            val existing = dao.getEntityByCanonicalAndType(canonical, mlEntity.type)
            val entityId = if (existing != null) {
                dao.updateEntity(existing.copy(mentionCount = existing.mentionCount + 1, lastSeen = System.currentTimeMillis()))
                existing.id
            } else {
                dao.insertEntity(
                    EntityItem(
                        canonicalName = canonical,
                        displayName = mlEntity.rawText,
                        type = mlEntity.type,
                        mentionCount = 1
                    )
                )
            }
            insertedEntityIds.add(entityId)
            dao.insertEntryEntityCrossRef(EntryEntityCrossRef(entryId = entryId, entityId = entityId, confidence = mlEntity.confidence))

            mentionsToInsert.add(
                EntityMention(
                    entryId = entryId,
                    entityId = entityId,
                    startOffset = mlEntity.startOffset,
                    endOffset = mlEntity.endOffset,
                    rawText = mlEntity.rawText,
                    normalizedValue = mlEntity.normalizedValue,
                    confidence = mlEntity.confidence
                )
            )
        }

        if (mentionsToInsert.isNotEmpty()) {
            dao.insertEntityMentions(mentionsToInsert)
        }

        // 3. Keyword Extraction & Suggested Tags (kept PENDING for user review)
        val currentEntities = dao.getEntitiesForEntry(entryId)
        val keywords = MindForgerSemanticEngine.extractKeywords(entry, allEntries)
        val imageLabels = mediaList.flatMap {
            try {
                val arr = JSONArray(it.labelsJson)
                (0 until arr.length()).map { i -> arr.getString(i) }
            } catch (_: Exception) {
                emptyList()
            }
        }
        val suggestedTags = MindForgerSemanticEngine.generateSuggestedTags(entry, currentEntities, keywords, imageLabels)
        dao.insertSuggestedTags(suggestedTags)

        // 4. Semantic Linking / Relationship Discovery
        val currentTags = dao.getTagsForEntry(entryId)
        val currentOcr = mediaList.joinToString(" ") { it.ocrText }

        dao.deleteRelationshipsForEntry(entryId)

        allEntries.filter { it.id != entryId }.forEach { otherEntry ->
            val otherEntities = dao.getEntitiesForEntry(otherEntry.id)
            val otherTags = dao.getTagsForEntry(otherEntry.id)
            val otherMedia = dao.getMediaForEntry(otherEntry.id).first()
            val otherOcr = otherMedia.joinToString(" ") { it.ocrText }
            val otherLabels = otherMedia.flatMap {
                try {
                    val arr = JSONArray(it.labelsJson)
                    (0 until arr.length()).map { i -> arr.getString(i) }
                } catch (_: Exception) {
                    emptyList()
                }
            }

            val rel = MindForgerSemanticEngine.computeRelationship(
                source = entry,
                target = otherEntry,
                sourceEntities = currentEntities,
                targetEntities = otherEntities,
                sourceTags = currentTags,
                targetTags = otherTags,
                sourceOcr = currentOcr,
                targetOcr = otherOcr,
                sourceLabels = imageLabels,
                targetLabels = otherLabels
            )

            if (rel != null) {
                dao.insertRelationship(rel)
            }
        }

        // 5. Update Episodic Events
        val entitiesMap = mutableMapOf<Long, List<EntityItem>>()
        allEntries.forEach { e -> entitiesMap[e.id] = dao.getEntitiesForEntry(e.id) }
        val events = MindForgerSemanticEngine.detectEvents(allEntries, entitiesMap)
        dao.clearAllEvents()
        events.forEach { dao.insertEvent(it) }

        // Mark as processed
        dao.updateEntry(
            entry.copy(
                language = detectedLang,
                processedContentHash = fullHash
            )
        )
    }

    /**
     * Completely rebuilds all derived semantic metadata from scratch.
     * Original journal text is preserved untouched.
     */
    suspend fun rebuildAllSemanticMetadata() = withContext(Dispatchers.IO) {
        dao.clearAllEntityMentions()
        dao.clearAllEntryEntities()
        dao.clearAllRelationships()
        dao.clearAllSuggestedTags()
        dao.clearAllEvents()
        dao.resetAllProcessedContentHashes()

        val allEntries = dao.getAllEntriesSnapshot()
        allEntries.forEach { entry ->
            processSemanticIntelligence(entry.id)
        }
    }

    /**
     * Smart Hybrid Search combining Exact Text, BM25 tokens, Tags, Extracted Entities, Multi-pages, Voice Transcripts, and OCR.
     * Supports metadata filters like `place:Miami`, `after:2024`, `before:2026`, `type:audio`, `type:photo`.
     */
    suspend fun searchHybrid(query: String): List<HybridSearchResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext emptyList()

        var placeFilter: String? = null
        var afterYear: Int? = null
        var beforeYear: Int? = null
        var typeFilter: String? = null

        val tokensList = trimmed.split(Regex("\\s+")).toMutableList()
        val iterator = tokensList.iterator()
        while (iterator.hasNext()) {
            val token = iterator.next()
            if (token.startsWith("place:", ignoreCase = true)) {
                placeFilter = token.substring(6).trim().lowercase(Locale.ROOT)
                iterator.remove()
            } else if (token.startsWith("after:", ignoreCase = true)) {
                afterYear = token.substring(6).toIntOrNull()
                iterator.remove()
            } else if (token.startsWith("before:", ignoreCase = true)) {
                beforeYear = token.substring(7).toIntOrNull()
                iterator.remove()
            } else if (token.startsWith("type:", ignoreCase = true)) {
                typeFilter = token.substring(5).trim().lowercase(Locale.ROOT)
                iterator.remove()
            }
        }

        val cleanSearch = tokensList.joinToString(" ").trim()
        val allEntries = dao.getAllEntriesWithRelations().first()
        val queryTokens = if (cleanSearch.isNotBlank()) MindForgerSemanticEngine.tokenize(cleanSearch).toSet() else emptySet()

        val results = mutableListOf<HybridSearchResult>()

        allEntries.forEach { item ->
            val entry = item.entry

            // Apply metadata filters
            if (placeFilter != null) {
                val matchesLocation = entry.location?.lowercase(Locale.ROOT)?.contains(placeFilter) == true
                val matchesEntityPlace = item.entities.any { (it.type == EntityType.PLACE || it.type == EntityType.ADDRESS) && it.canonicalName.contains(placeFilter) }
                if (!matchesLocation && !matchesEntityPlace) return@forEach
            }

            if (afterYear != null || beforeYear != null) {
                val cal = Calendar.getInstance().apply { timeInMillis = entry.journalDate }
                val entryYear = cal.get(Calendar.YEAR)
                if (afterYear != null && entryYear < afterYear) return@forEach
                if (beforeYear != null && entryYear > beforeYear) return@forEach
            }

            if (typeFilter != null) {
                if (typeFilter == "audio" && item.audioRecords.isEmpty()) return@forEach
                if (typeFilter == "photo" && item.mediaItems.isEmpty() && item.entry.imageUri.isNullOrBlank()) return@forEach
            }

            var score = 0.0f
            val reasons = mutableListOf<String>()
            val matchedTags = mutableListOf<String>()
            val matchedEntities = mutableListOf<String>()
            val matchedOcrTerms = mutableListOf<String>()

            if (cleanSearch.isBlank()) {
                // Query was only metadata filters
                score = 0.85f
                reasons.add("Matches filter")
            } else {
                val lowerTitle = entry.title.lowercase(Locale.ROOT)
                val lowerBody = entry.body.lowercase(Locale.ROOT)
                val searchLower = cleanSearch.lowercase(Locale.ROOT)

                // 1. Exact match in title
                if (lowerTitle.contains(searchLower)) {
                    score += 0.50f
                    reasons.add("Exact title match")
                }

                // 2. Exact match in body
                if (lowerBody.contains(searchLower)) {
                    score += 0.35f
                    reasons.add("Exact body match")
                }

                // 3. Multi-page match
                item.pages.forEach { page ->
                    if (page.title.lowercase(Locale.ROOT).contains(searchLower) || page.body.lowercase(Locale.ROOT).contains(searchLower)) {
                        score += 0.30f
                        reasons.add("In section: ${page.title}")
                    }
                }

                // 4. Voice transcript match
                item.audioRecords.forEach { audio ->
                    if (audio.transcript.lowercase(Locale.ROOT).contains(searchLower)) {
                        score += 0.35f
                        reasons.add("In voice note")
                    }
                }

                // 5. Token overlap (BM25 keyword matching)
                val allTokens = MindForgerSemanticEngine.tokenize("${entry.title} ${entry.body} ${item.pages.joinToString(" ") { it.body }}").toSet()
                val sharedTokens = queryTokens.intersect(allTokens)
                if (sharedTokens.isNotEmpty()) {
                    val tokenScore = (sharedTokens.size.toFloat() / queryTokens.size.coerceAtLeast(1)) * 0.40f
                    score += tokenScore
                    reasons.add("Keywords: ${sharedTokens.joinToString(", ")}")
                }

                // 6. Entity match
                item.entities.forEach { entity ->
                    if (entity.displayName.lowercase(Locale.ROOT).contains(searchLower) ||
                        queryTokens.any { entity.canonicalName.contains(it) }
                    ) {
                        score += 0.38f
                        matchedEntities.add(entity.displayName)
                        reasons.add("Entity: ${entity.displayName} (${entity.type.name})")
                    }
                }

                // 7. Tag match
                item.tags.forEach { tag ->
                    if (tag.name.lowercase(Locale.ROOT).contains(searchLower) ||
                        queryTokens.any { tag.normalizedName.contains(it) }
                    ) {
                        score += 0.30f
                        matchedTags.add("#${tag.name}")
                        reasons.add("Tag: #${tag.name}")
                    }
                }

                // 8. OCR Text match
                item.mediaItems.forEach { media ->
                    if (media.ocrText.lowercase(Locale.ROOT).contains(searchLower) ||
                        media.caption.lowercase(Locale.ROOT).contains(searchLower)
                    ) {
                        score += 0.28f
                        matchedOcrTerms.add(cleanSearch)
                        reasons.add("In photo text/caption")
                    }
                }
            }

            if (score > 0.15f) {
                val snippetText = if (entry.body.isNotBlank()) entry.body else item.pages.firstOrNull()?.body ?: ""
                val snippet = snippetText.take(120).replace("\n", " ") + (if (snippetText.length > 120) "..." else "")

                results.add(
                    HybridSearchResult(
                        entry = entry,
                        matchedScore = score.coerceAtMost(1.0f),
                        matchedReason = reasons.distinct().take(3).joinToString(" • "),
                        snippet = snippet,
                        matchedTags = matchedTags,
                        matchedEntities = matchedEntities,
                        matchedOcrTerms = matchedOcrTerms
                    )
                )
            }
        }

        results.sortedByDescending { it.matchedScore }
    }

    suspend fun getStorageBreakdown(): StorageBreakdown = withContext(Dispatchers.IO) {
        val entries = dao.getAllEntriesSnapshot()
        val allMedia = dao.getAllMediaSnapshot()
        val allAudio = dao.getAllAudioRecordsSnapshot()
        val allEntities = dao.getAllEntitiesSnapshot()
        val allRel = dao.getAllRelationshipsSnapshot()

        var textBytes = 0L
        entries.forEach {
            textBytes += (it.title.length + it.body.length) * 2L
        }

        var photoBytes = 0L
        allMedia.forEach { m ->
            try {
                if (m.uri.startsWith("file://") || m.uri.startsWith("/")) {
                    val path = m.uri.removePrefix("file://")
                    val f = File(path)
                    if (f.exists()) photoBytes += f.length()
                }
            } catch (_: Exception) {}
        }

        var audioBytes = 0L
        allAudio.forEach { a ->
            try {
                val f = File(a.filePath)
                if (f.exists()) audioBytes += f.length()
            } catch (_: Exception) {}
        }

        var ocrChars = 0
        allMedia.forEach { ocrChars += it.ocrText.length }

        val dbFile = context.getDatabasePath("mnemosyne_journal.db")
        val dbBytes = if (dbFile.exists()) dbFile.length() else 0L

        StorageBreakdown(
            entryCount = entries.size,
            pageCount = 0,
            textEstimatedBytes = textBytes,
            photoCount = allMedia.size,
            photoBytes = photoBytes,
            audioCount = allAudio.size,
            audioBytes = audioBytes,
            entityCount = allEntities.size,
            relationshipCount = allRel.size,
            ocrCharCount = ocrChars,
            databaseBytes = dbBytes
        )
    }

    suspend fun clearOcrCache() = withContext(Dispatchers.IO) {
        val allMedia = dao.getAllMediaSnapshot()
        allMedia.forEach { m ->
            if (m.ocrText.isNotBlank()) {
                dao.updateMediaItem(m.copy(ocrText = ""))
            }
        }
    }

    /**
     * Builds data for interactive 2D Knowledge Graph visualization.
     */
    suspend fun getKnowledgeGraphData(): KnowledgeGraphData = withContext(Dispatchers.IO) {
        val entries = dao.getAllEntriesWithRelations().first()
        val relationships = dao.getAllRelationshipsSnapshot()

        val nodes = mutableListOf<GraphNode>()
        val edges = mutableListOf<GraphEdge>()
        val seenNodeIds = mutableSetOf<String>()

        val totalItems = entries.size + 1
        var index = 0

        // Add Journal Entry Nodes
        entries.forEach { item ->
            val nodeId = "entry_${item.entry.id}"
            if (seenNodeIds.add(nodeId)) {
                val angle = (2 * Math.PI * index / totalItems).toFloat()
                val radius = 280f
                nodes.add(
                    GraphNode(
                        id = nodeId,
                        rawId = item.entry.id,
                        label = item.entry.title.ifBlank { "Untitled" },
                        type = GraphNodeType.ENTRY,
                        x = 450f + radius * cos(angle),
                        y = 450f + radius * sin(angle),
                        size = 32f
                    )
                )
                index++
            }

            // Add Entity Nodes & connecting edges
            item.entities.take(5).forEach { entity ->
                val entityNodeId = "entity_${entity.id}"
                if (seenNodeIds.add(entityNodeId)) {
                    val nodeType = when (entity.type) {
                        EntityType.PERSON -> GraphNodeType.PERSON
                        EntityType.PLACE, EntityType.ADDRESS -> GraphNodeType.PLACE
                        EntityType.ORGANIZATION -> GraphNodeType.ORGANIZATION
                        EntityType.PROJECT -> GraphNodeType.PROJECT
                        else -> GraphNodeType.TOPIC
                    }
                    val offsetAngle = index * 0.7f
                    nodes.add(
                        GraphNode(
                            id = entityNodeId,
                            rawId = entity.id,
                            label = entity.displayName,
                            type = nodeType,
                            x = 450f + 180f * cos(offsetAngle),
                            y = 450f + 180f * sin(offsetAngle),
                            size = 24f
                        )
                    )
                    index++
                }

                edges.add(
                    GraphEdge(
                        sourceId = nodeId,
                        targetId = entityNodeId,
                        label = entity.type.name,
                        weight = 0.8f
                    )
                )
            }
        }

        // Add Inter-Entry Semantic Relationship Edges
        relationships.forEach { rel ->
            val src = "entry_${rel.sourceEntryId}"
            val tgt = "entry_${rel.targetEntryId}"
            if (seenNodeIds.contains(src) && seenNodeIds.contains(tgt)) {
                edges.add(
                    GraphEdge(
                        sourceId = src,
                        targetId = tgt,
                        label = "${(rel.score * 100).toInt()}%",
                        weight = rel.score
                    )
                )
            }
        }

        KnowledgeGraphData(nodes = nodes, edges = edges)
    }

    suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val entries = dao.getAllEntriesWithRelations().first()
        val jsonArray = JSONArray()

        entries.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.entry.id)
            obj.put("title", item.entry.title)
            obj.put("body", item.entry.body)
            obj.put("journalDate", item.entry.journalDate)
            obj.put("createdAt", item.entry.createdAt)
            obj.put("location", item.entry.location ?: "")
            obj.put("mood", item.entry.mood ?: "")
            obj.put("language", item.entry.language ?: "en")

            val tagsArray = JSONArray()
            item.tags.forEach { tagsArray.put(it.name) }
            obj.put("tags", tagsArray)

            val entitiesArray = JSONArray()
            item.entities.forEach { e ->
                val eObj = JSONObject()
                eObj.put("name", e.displayName)
                eObj.put("type", e.type.name)
                entitiesArray.put(eObj)
            }
            obj.put("entities", entitiesArray)

            jsonArray.put(obj)
        }

        jsonArray.toString(2)
    }

    suspend fun exportToMarkdownBundle(): String = withContext(Dispatchers.IO) {
        val entries = dao.getAllEntriesWithRelations().first()
        val builder = StringBuilder()

        entries.forEach { item ->
            builder.append("---\n")
            builder.append("title: \"${item.entry.title}\"\n")
            builder.append("date: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(item.entry.journalDate)}\n")
            if (!item.entry.location.isNullOrBlank()) builder.append("location: \"${item.entry.location}\"\n")
            if (!item.entry.mood.isNullOrBlank()) builder.append("mood: \"${item.entry.mood}\"\n")
            if (item.tags.isNotEmpty()) builder.append("tags: [${item.tags.joinToString(", ") { "\"${it.name}\"" }}]\n")
            if (item.entities.isNotEmpty()) builder.append("entities: [${item.entities.joinToString(", ") { "\"${it.displayName}\"" }}]\n")
            builder.append("---\n\n")
            builder.append(item.entry.body)
            builder.append("\n\n---\n\n")
        }

        builder.toString()
    }

    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.getEntryCount() > 0) return@withContext

        val now = System.currentTimeMillis()
        val dayMillis = 24 * 60 * 60 * 1000L

        val workspaceRoot = JournalEntry(
            title = "Espacio de trabajo Mnemosyne",
            body = """
> 💡 Todo vive sin conexión en tu dispositivo: páginas anidadas, bloques Markdown, tareas interactivas y búsqueda semántica con IA local.

### Cómo usar tu workspace
- Usa `/` dentro del editor para insertar encabezados, listas de tareas, citas o sub-páginas.
- Toca cualquier casilla `[ ]` en lectura para marcar tareas completadas al instante.
- Conecta páginas escribiendo `[[Nombre de página]]` para poblar el Grafo de conocimiento.

### Acciones rápidas de hoy
- [x] Configurar espacio offline de notas
- [ ] Probar el tablero Kanban por estado
- [ ] Crear una sub-página de proyecto
            """.trimIndent(),
            journalDate = now,
            mood = "✨ Wonder",
            language = "es",
            iconEmoji = "🚀",
            coverColorHex = "#2E6F5E",
            pageType = "PROJECT",
            status = "En curso",
            priority = "Alta",
            isPinned = true
        )
        val rootId = saveEntry(workspaceRoot, listOf("workspace", "guia"))

        val sub1 = JournalEntry(
            title = "Arquitectura de IA local y privacidad",
            body = """
### Motores en el dispositivo
- **Needle 3**: resúmenes diarios, clasificación de intenciones y embeddings sin servidor.
- **Whistle**: dictado offline con detector de silencio VAD de bajo consumo.
- **Mirage**: descripción automática de imágenes y extracción OCR.

---

> Ninguna nota ni coordenada abandona este teléfono.
            """.trimIndent(),
            journalDate = now - dayMillis,
            mood = "🎯 Focused",
            language = "es",
            parentEntryId = rootId,
            iconEmoji = "🧠",
            coverColorHex = "#3A5A8C",
            pageType = "DOC",
            status = "Listo",
            priority = "Normal",
            isPinned = false
        )
        val sub1Id = saveEntry(sub1, listOf("ia-local", "privacidad"))

        val sub2 = JournalEntry(
            title = "Plan semanal y entregables",
            body = """
### Prioridades de la semana
- [ ] Revisar [[Arquitectura de IA local y privacidad]]
- [ ] Grabar nota de voz de seguimiento con equipo
- [x] Organizar páginas fijadas en Inicio

### Notas de reunión
- Mantener la interfaz limpia y sin distracciones para escribir más rápido.
            """.trimIndent(),
            journalDate = now - 2 * dayMillis,
            mood = "☕ Productive",
            language = "es",
            parentEntryId = rootId,
            iconEmoji = "🗓️",
            pageType = "MEETING",
            status = "En curso",
            priority = "Alta",
            isPinned = true
        )
        val sub2Id = saveEntry(sub2, listOf("planificacion", "tareas"))

        val ideaRoot = JournalEntry(
            title = "Banco de ideas y lecturas",
            body = """
### Conceptos por explorar
- Conectar notas diarias con entidades automáticas en el grafo.
- Capturar pizarras o apuntes con Lens directo a una página.

- [ ] Añadir primeras notas de lectura
            """.trimIndent(),
            journalDate = now - 3 * dayMillis,
            mood = "💡 Inspired",
            language = "es",
            iconEmoji = "💡",
            coverColorHex = "#8C5A3C",
            pageType = "PAGE",
            status = "Inbox",
            priority = "Normal",
            isPinned = false
        )
        val ideaId = saveEntry(ideaRoot, listOf("ideas", "lectura"))

        processSemanticIntelligence(rootId)
        processSemanticIntelligence(sub1Id)
        processSemanticIntelligence(sub2Id)
        processSemanticIntelligence(ideaId)
    }
}
