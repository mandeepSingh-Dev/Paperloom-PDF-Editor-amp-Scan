/**
 * Storage Access Framework writes into a user-selected tree (core:data, P15.8).
 */
package com.paperloom.pdf.core.data.file

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.net.toUri
import com.paperloom.pdf.core.model.file.FileEntry
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import java.io.FileNotFoundException

/**
 * Creates a destination and copies [source] on the caller's IO dispatcher.
 * @return the closed, complete destination under [tree].
 * @throws java.io.IOException when the provider cannot create or write the destination.
 */
internal fun copyPdfIntoTree(resolver: ContentResolver, source: FileEntry, tree: Uri): PdfDocumentRef {
    val folderId = DocumentsContract.getTreeDocumentId(tree)
    val destination = DocumentsContract.buildDocumentUriUsingTree(tree, folderId)
    rejectSameFolder(source, tree, folderId)
    val input = resolver.openInputStream(source.ref.uri.toUri()) ?: throw FileNotFoundException("No input")
    return input.use { stream ->
        val output = DocumentsContract.createDocument(resolver, destination, "application/pdf", source.displayName)
            ?: throw FileNotFoundException("No destination")
        // A broken provider can return the source URI. Do not truncate or clean it up.
        require(output != source.ref.uri.toUri())
        var complete = false
        try {
            val sink = resolver.openOutputStream(output, "w") ?: throw FileNotFoundException("No output")
            sink.use { stream.copyTo(it) }
            complete = true
            PdfDocumentRef(output.toString())
        } finally {
            // Cleanup is best-effort. The original remains intact on every copy failure.
            if (!complete) runCatching { DocumentsContract.deleteDocument(resolver, output) }
        }
    }
}

private fun rejectSameFolder(source: FileEntry, tree: Uri, folderId: String) {
    if (tree.authority != "com.android.externalstorage.documents") return
    val ref = source.ref.uri.toUri()
    val pdfId = if (ref.authority == tree.authority && DocumentsContract.isTreeUri(ref)) {
        DocumentsContract.getDocumentId(ref)
    } else {
        null
    }
    val sourceParent = pdfId?.let { it.substringBeforeLast('/', missingDelimiterValue = it.substringBefore(':') + ":") }
    val listedParent = source.folder?.trim('/')
    val listedSame = folderId.startsWith("primary:") && listedParent == folderId.substringAfter(':')
    require(sourceParent != folderId && !listedSame)
}
