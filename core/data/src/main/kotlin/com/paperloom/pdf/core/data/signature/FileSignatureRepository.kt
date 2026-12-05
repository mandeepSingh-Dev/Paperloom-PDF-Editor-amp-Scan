/**
 * Saved signatures in app-private storage (`core:data`, P12.1 signature pad).
 *
 * Implements `core:domain`'s [SignatureRepository] on top of the P4.5 Room index
 * ([SignatureIndexRepository]). Layout, under `filesDir/signatures/`: `sig-<random UUID>.png` (the
 * transparent image, cropped to the ink, by [SignaturePng]) and `sig-<same UUID>.json` (the vector
 * strokes, `SignatureDrawingCodec`). The index stores the PNG's name. Names are random, never user
 * data (ADR-007). Writes go through a temporary file and a rename, so a crash never leaves half a
 * file; saves and deletes run on the IO dispatcher behind one mutex.
 */
package com.paperloom.pdf.core.data.signature

import android.content.Context
import android.net.Uri
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.map
import com.paperloom.pdf.core.common.result.onFailure
import com.paperloom.pdf.core.common.result.onSuccess
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.data.file.WriteThrowableMapper
import com.paperloom.pdf.core.domain.library.SignatureIndexRepository
import com.paperloom.pdf.core.domain.signature.SignatureRepository
import com.paperloom.pdf.core.model.library.SavedSignature
import com.paperloom.pdf.core.model.signature.SignatureDrawing
import com.paperloom.pdf.core.model.signature.SignatureDrawingCodec
import com.paperloom.pdf.core.model.signature.StoredSignature
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Stores signature files under `filesDir/signatures` and registers them in the Room index. */
@Singleton
internal class FileSignatureRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val index: SignatureIndexRepository,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : SignatureRepository {

    private val mutex = Mutex()

    /** The private folder holding every signature's two files. */
    private val folder: File get() = File(context.filesDir, FOLDER)

    override fun observeSignatures(): Flow<List<StoredSignature>> = index.observeSignatures()
        // A handful of small JSON files: reading them all again on each change is cheap.
        .map { records -> records.mapNotNull(::load) }
        .flowOn(dispatchers.io)

    override suspend fun save(drawing: SignatureDrawing): AppResult<StoredSignature> = withContext(dispatchers.io) {
        mutex.withLock {
            val base = FILE_PREFIX + UUID.randomUUID()
            val png = File(folder, base + PNG_SUFFIX)
            val vectors = File(folder, base + JSON_SUFFIX)
            runCatchingApp(WriteThrowableMapper) {
                folder.mkdirs()
                writeAtomically(png) { SignaturePng.write(drawing, it) }
                writeAtomically(vectors) { it.writeText(SignatureDrawingCodec.encode(drawing)) }
            }.flatMap { index.add(png.name) }
                .map { record ->
                    StoredSignature(record.id, record.isDefault, record.createdMillis, drawing, uriOf(png))
                }
                .onFailure { error ->
                    // Nothing half-saved stays behind: no files without an index entry.
                    png.delete()
                    vectors.delete()
                    logger.w(TAG) { "save failed: ${error.code}" }
                }
        }
    }

    override suspend fun setDefault(id: Long): AppResult<Unit> = index.setDefault(id)

    override suspend fun delete(id: Long): AppResult<Unit> = withContext(dispatchers.io) {
        mutex.withLock {
            val record = index.observeSignatures().first().firstOrNull { it.id == id }
            // Index first: a file left behind by a failed delete is harmless, a dangling entry is not.
            index.remove(id)
                .onSuccess { record?.let { deleteFiles(it.fileName) } }
                .onFailure { logger.w(TAG) { "delete failed: ${it.code}" } }
        }
    }

    /**
     * Reads [record]'s strokes and pairs them with its PNG.
     *
     * @return the signature, or null when either file is missing or the strokes are damaged.
     */
    @Suppress("SwallowedException") // An unreadable signature is only left out of the list.
    private fun load(record: SavedSignature): StoredSignature? {
        val png = File(folder, record.fileName)
        val vectors = File(folder, vectorNameOf(record.fileName))
        val drawing = try {
            if (png.isFile && vectors.isFile) SignatureDrawingCodec.decode(vectors.readText()) else null
        } catch (_: IOException) {
            null
        }
        return drawing?.let { StoredSignature(record.id, record.isDefault, record.createdMillis, it, uriOf(png)) }
    }

    /**
     * Lets [write] fill a temporary file next to [file], then renames it into place.
     *
     * @throws IOException if the rename fails (the temporary file is deleted).
     */
    private fun writeAtomically(file: File, write: (File) -> Unit) {
        val partial = File(file.parentFile, file.name + PARTIAL_SUFFIX)
        write(partial)
        if (!partial.renameTo(file)) {
            partial.delete()
            throw IOException("rename failed")
        }
    }

    /** Deletes the PNG named [fileName] and its strokes file. */
    private fun deleteFiles(fileName: String) {
        File(folder, fileName).delete()
        File(folder, vectorNameOf(fileName)).delete()
    }

    private companion object {
        const val TAG = "Signatures"
        const val FOLDER = "signatures"
        const val FILE_PREFIX = "sig-"
        const val PNG_SUFFIX = ".png"
        const val JSON_SUFFIX = ".json"
        const val PARTIAL_SUFFIX = ".part"

        /** The strokes file that belongs to the PNG named [pngName]. */
        fun vectorNameOf(pngName: String): String = pngName.removeSuffix(PNG_SUFFIX) + JSON_SUFFIX

        /** [file]'s `file://` URI, as `StoredSignature.imageUri` carries it. */
        fun uriOf(file: File): String = Uri.fromFile(file).toString()
    }
}
