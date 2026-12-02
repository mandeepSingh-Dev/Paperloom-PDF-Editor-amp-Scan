/**
 * Option B listing: PDFs the user handed to the app through the system picker (`core:data`,
 * P4.4, ADR-002).
 *
 * Lists single documents with a persisted grant (`ACTION_OPEN_DOCUMENT` + `keepAccess`) and every
 * PDF inside folders with a persisted tree grant (`ACTION_OPEN_DOCUMENT_TREE` +
 * `keepFolderAccess`). Files the app created or that were shared into it come from Room recents
 * (P4.5); the Files screen (P5.1) merges both.
 */
package com.paperloom.pdf.core.data.file

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileNotFoundException
import javax.inject.Inject

/** Walks persisted grants. */
internal class ScopedPdfSource @Inject constructor(
    @ApplicationContext private val context: Context,
    private val metadata: ContentMetadata,
    private val logger: Logger
) : FileSource {

    override fun listPdfs(): List<FileEntry> {
        val grants = context.contentResolver.persistedUriPermissions.filter { it.isReadPermission }
        val entries = LinkedHashMap<String, FileEntry>()
        for (grant in grants) {
            val found = if (DocumentsContract.isTreeUri(
                    grant.uri
                )
            ) {
                walkTree(grant.uri)
            } else {
                listOfNotNull(single(grant.uri))
            }
            found.forEach { entries.putIfAbsent(it.ref.uri, it) }
            if (entries.size >= MAX_ENTRIES) break
        }
        return entries.values.sortedByDescending { it.lastModifiedMillis }
    }

    /** A single granted document, or null if it vanished or isn't a PDF. */
    @Suppress("SwallowedException") // A stale grant only hides that entry; P5.1 offers "Remove".
    private fun single(uri: Uri): FileEntry? = try {
        metadata.describe(PdfDocumentRef(uri.toString())).takeIf { it.displayName.isPdfName() }
    } catch (e: FileNotFoundException) {
        null
    } catch (e: SecurityException) {
        null
    }

    /**
     * Breadth-first walk of a granted folder, bounded by [MAX_DEPTH] and [MAX_ENTRIES] so a grant
     * on a huge folder can't freeze the listing. Each child query is one provider round trip.
     */
    private fun walkTree(treeUri: Uri): List<FileEntry> {
        val result = ArrayList<FileEntry>()
        val queue = ArrayDeque<Pair<String, Folder>>()
        queue += DocumentsContract.getTreeDocumentId(treeUri) to Folder(path = "", depth = 0)
        while (queue.isNotEmpty() && result.size < MAX_ENTRIES) {
            val (documentId, folder) = queue.removeFirst()
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, documentId)
            queryChildren(children) { child ->
                when {
                    child.isDirectory && folder.depth < MAX_DEPTH ->
                        queue += child.id to Folder("${folder.path}${child.name}/", folder.depth + 1)

                    !child.isDirectory && (child.mime == PDF_MIME || child.name.isPdfName()) ->
                        result += child.toEntry(treeUri, folder.path)

                    else -> Unit
                }
            }
        }
        if (result.size >= MAX_ENTRIES) logger.w(TAG) { "Folder walk stopped at $MAX_ENTRIES entries" }
        return result
    }

    private fun queryChildren(childrenUri: Uri, onChild: (Child) -> Unit) {
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.stringOrNull(ID) ?: continue
                onChild(
                    Child(
                        id = id,
                        name = cursor.stringOrNull(NAME).orEmpty(),
                        mime = cursor.stringOrNull(MIME).orEmpty(),
                        size = cursor.longOrUnknown(SIZE),
                        modified = cursor.longOrUnknown(MODIFIED)
                    )
                )
            }
        }
    }

    private fun Child.toEntry(treeUri: Uri, folderPath: String) = FileEntry(
        ref = PdfDocumentRef(DocumentsContract.buildDocumentUriUsingTree(treeUri, id).toString()),
        displayName = name,
        sizeBytes = size,
        lastModifiedMillis = modified,
        folder = folderPath
    )

    private fun String.isPdfName() = endsWith(".pdf", ignoreCase = true)

    /** A folder still to visit: its path below the granted root and its depth. */
    private data class Folder(val path: String, val depth: Int)

    /** One row of a child query. */
    private data class Child(val id: String, val name: String, val mime: String, val size: Long, val modified: Long) {
        val isDirectory: Boolean get() = mime == DocumentsContract.Document.MIME_TYPE_DIR
    }

    private companion object {
        const val TAG = "ScopedPdfSource"
        const val PDF_MIME = "application/pdf"
        const val MAX_DEPTH = 6
        const val MAX_ENTRIES = 5_000

        // Column positions in queryChildren's projection.
        const val ID = 0
        const val NAME = 1
        const val MIME = 2
        const val SIZE = 3
        const val MODIFIED = 4
    }
}
