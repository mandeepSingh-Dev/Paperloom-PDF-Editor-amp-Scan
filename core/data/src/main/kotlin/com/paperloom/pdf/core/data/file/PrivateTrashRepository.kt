/** Private recovery copies, atomically published before Files can delete the original. */
package com.paperloom.pdf.core.data.file

import android.content.Context
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.file.FileNameValidator
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.getOrNull
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.domain.file.FileRepository
import com.paperloom.pdf.core.domain.file.TrashRepository
import com.paperloom.pdf.core.domain.file.TrashedPdf
import com.paperloom.pdf.core.model.file.SaveTarget
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import org.json.JSONObject
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Keeps a snapshot readable even if the process stops while Android confirms deletion. */
internal class PrivateTrashRepository @Inject constructor(
    @ApplicationContext context: Context,
    private val files: FileRepository,
    private val time: TimeSource,
    private val dispatchers: DispatcherProvider
) : TrashRepository {
    private val root = File(context.noBackupFilesDir, "trash")
    private val lock = Mutex()
    private val inProgress = mutableSetOf<String>()

    override suspend fun snapshot(source: PdfDocumentRef): AppResult<TrashedPdf> =
        files.describe(source).flatMap { entry ->
            run(write = true) {
                val id = UUID.randomUUID().toString()
                val pending = directory("pending-$id")
                try {
                    val payload = File(pending, PAYLOAD)
                    val copied = payload.outputStream().use { output ->
                        val result = files.copyTo(source, output)
                        if (result is AppResult.Success) output.fd.sync()
                        result
                    }
                    copied.flatMap {
                        currentCoroutineContext().ensureActive()
                        val latest = files.describe(source).getOrNull()
                        if (latest == null || latest.sizeBytes != entry.sizeBytes ||
                            latest.lastModifiedMillis != entry.lastModifiedMillis
                        ) throw IOException("Source changed while creating the recovery copy")
                        val now = time.nowMillis()
                        val snapshot = TrashedPdf(id, entry.displayName, payload.length(), now + RETENTION)
                        writeRecord(pending, snapshot)
                        if (!pending.renameTo(record(id))) throw IOException("Recovery snapshot could not be committed")
                        inProgress.add(id)
                        AppResult.Success(snapshot)
                    }
                } finally {
                    pending.deleteRecursively()
                }
            }
        }

    override suspend fun finish(id: String) {
        lock.withLock { inProgress.remove(id) }
    }

    override suspend fun entries(): AppResult<List<TrashedPdf>> = run {
        pruneLocked()
        AppResult.Success(actionableRecords().map { readRecord(it) }.sortedByDescending { it.expiresAtMillis })
    }

    override suspend fun restore(id: String): AppResult<PdfDocumentRef> = run(write = true) {
        pruneLocked()
        val folder = record(id)
        if (id in inProgress) throw FileNotFoundException("Trash entry is still being prepared")
        val entry = readRecord(folder)
        val name = FileNameValidator.normalizePdfName(entry.name).getOrNull() ?: "Restored document.pdf"
        files.saveCopy(File(folder, PAYLOAD), SaveTarget.Downloads(name)).flatMap { ref ->
            dispose(folder)
            AppResult.Success(ref)
        }
    }

    override suspend fun discard(id: String): AppResult<Unit> = run(write = true) {
        dispose(record(id))
        inProgress.remove(id)
        AppResult.Success(Unit)
    }

    override suspend fun empty(): AppResult<Unit> = run(write = true) {
        actionableRecords().forEach { folder ->
            currentCoroutineContext().ensureActive()
            dispose(folder)
        }
        AppResult.Success(Unit)
    }

    override suspend fun prune(): AppResult<Unit> = run(write = true) {
        pruneLocked()
        AppResult.Success(Unit)
    }

    private suspend fun <T> run(write: Boolean = false, body: suspend () -> AppResult<T>): AppResult<T> =
        withContext(dispatchers.io) {
            lock.withLock {
                if (write) runCatchingApp(WriteThrowableMapper) { body() }.flatMap { it }
                else runCatchingApp { body() }.flatMap { it }
            }
        }

    private fun directory(name: String): File {
        if (!root.isDirectory && !root.mkdirs()) throw IOException("Trash folder unavailable")
        return File(root, name).also { if (!it.mkdir()) throw IOException("Trash snapshot path unavailable") }
    }

    private fun record(id: String): File {
        if (!ENTRY_ID.matches(id)) throw FileNotFoundException("Trash entry not found")
        return File(root, id)
    }

    private fun records(): List<File> {
        if (!root.exists()) return emptyList()
        val folders = root.listFiles() ?: throw IOException("Trash could not be listed")
        return folders.filter { it.isDirectory && ENTRY_ID.matches(it.name) }
    }

    private fun actionableRecords(): List<File> = records().filterNot { it.name in inProgress }

    private suspend fun pruneLocked() {
        val now = time.nowMillis()
        for (folder in records()) {
            currentCoroutineContext().ensureActive()
            val entry = runCatching { readRecord(folder) }.getOrNull() ?: continue
            if (entry.expiresAtMillis <= now) dispose(folder)
        }
        root.listFiles()?.filter {
            it.name.startsWith("pending-") || it.name.startsWith("discarded-")
        }?.forEach { it.deleteRecursively() }
    }

    private fun dispose(folder: File) {
        if (!folder.exists()) return
        val discarded = File(root, "discarded-${folder.name}")
        if (!folder.renameTo(discarded) || !discarded.deleteRecursively()) {
            throw IOException("Trash entry could not be removed")
        }
    }
}

private fun writeRecord(folder: File, entry: TrashedPdf) {
    val json = JSONObject().put("name", entry.name).put("expiresAt", entry.expiresAtMillis)
    File(folder, RECORD).outputStream().use { file ->
        file.write(json.toString().toByteArray(Charsets.UTF_8))
        file.fd.sync()
    }
}

private fun readRecord(folder: File): TrashedPdf {
    val payload = File(folder, PAYLOAD)
    if (!payload.isFile) throw FileNotFoundException("Trash recovery copy is missing")
    val metadata = JSONObject(File(folder, RECORD).readText(Charsets.UTF_8))
    return TrashedPdf(folder.name, metadata.getString("name"), payload.length(), metadata.getLong("expiresAt"))
}

private val ENTRY_ID = Regex("[a-f0-9]{8}(?:-[a-f0-9]{4}){3}-[a-f0-9]{12}")
private val RETENTION = TimeUnit.DAYS.toMillis(TrashRepository.RETENTION_DAYS)
private const val PAYLOAD = "document.pdf"
private const val RECORD = "record.json"
