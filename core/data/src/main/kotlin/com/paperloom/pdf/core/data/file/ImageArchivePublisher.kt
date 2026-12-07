/**
 * Streams generated page images to the system gallery or a Storage Access Framework folder.
 */
package com.paperloom.pdf.core.data.file

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.paperloom.pdf.core.model.tool.PdfImageFormat
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipInputStream
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Streams generated entries of [archive] to [tree] or Pictures/Paperloom through [context].
 *
 * @return the number of completed files.
 * @throws IOException for an unreadable archive or unavailable destination.
 */
internal suspend fun publishImageArchive(context: Context, archive: Uri, tree: Uri?): Int {
    val created = mutableListOf<PublishedImage>()
    var committed = false
    val prefix = archive.lastPathSegment.orEmpty().substringBeforeLast('.').take(MAX_STEM)
    val stream = context.contentResolver.openInputStream(archive)
        ?: throw FileNotFoundException("Image result unavailable")
    try {
        ZipInputStream(stream.buffered()).use { zip ->
            while (true) {
                currentCoroutineContext().ensureActive()
                val entry = zip.nextEntry ?: break
                // Only the worker's fixed page basenames are accepted. Entry paths are never resolved.
                if (entry.isDirectory || !PAGE_FILE.matches(entry.name)) throw IOException("Unexpected archive entry")
                val format = PdfImageFormat.fromExtension(entry.name.substringAfterLast('.'))
                    ?: throw IOException("Unknown image format")
                val name = "${prefix}_${entry.name}"
                val output = createImage(context, tree, name, format.mimeType)
                created.add(output)
                output.open().use { out -> copyImage(zip, out) }
                zip.closeEntry()
            }
        }
        if (created.isEmpty()) throw IOException("Empty image archive")
        currentCoroutineContext().ensureActive()
        created.forEach { it.commit() }
        committed = true
        return created.size
    } finally {
        if (!committed) created.asReversed().forEach { runCatching(it.remove) }
    }
}

/** Destination callbacks let a failed batch roll back newly created files without touching existing files. */
private class PublishedImage(val open: () -> OutputStream, val commit: () -> Unit, val remove: () -> Unit)

/** Creates a new output at the chosen destination without overwriting an existing image. */
private fun createImage(context: Context, tree: Uri?, name: String, mime: String): PublishedImage {
    val resolver = context.contentResolver
    if (tree != null) {
        val folder = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val file = DocumentsContract.createDocument(resolver, folder, mime, name)
            ?: throw FileNotFoundException("Folder refused output")
        return PublishedImage(
            open = { resolver.openOutputStream(file, "w") ?: throw FileNotFoundException("No output") },
            commit = {},
            remove = { DocumentsContract.deleteDocument(resolver, file) }
        )
    }
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        pendingGalleryImage(context, name, mime)
    } else {
        legacyGalleryImage(context, name, mime)
    }
}

/** Creates a pending Android 10+ image row, hidden until the entire batch is ready. */
@androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
private fun pendingGalleryImage(context: Context, name: String, mime: String): PublishedImage {
    val resolver = context.contentResolver
    val values = ContentValues().apply {
        put(MediaStore.MediaColumns.DISPLAY_NAME, name)
        put(MediaStore.MediaColumns.MIME_TYPE, mime)
        put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Paperloom")
        put(MediaStore.MediaColumns.IS_PENDING, 1)
    }
    val file = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: throw FileNotFoundException("Gallery refused output")
    return PublishedImage(
        open = { resolver.openOutputStream(file, "w") ?: throw FileNotFoundException("No output") },
        commit = {
            val visible = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            if (resolver.update(file, visible, null, null) != 1) throw IOException("Gallery publish failed")
        },
        remove = { resolver.delete(file, null, null) }
    )
}

/** Android 9 uses the granted public Pictures folder and scans only completed files. */
@Suppress("DEPRECATION")
private fun legacyGalleryImage(context: Context, name: String, mime: String): PublishedImage {
    val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Paperloom")
    if (!folder.isDirectory && !folder.mkdirs()) throw IOException("Pictures folder unavailable")
    val file = reserveName(folder, name)
    return PublishedImage(
        open = { file.outputStream() },
        commit = { MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), arrayOf(mime), null) },
        remove = { file.delete() }
    )
}

/** Atomically claims a fresh name on legacy shared storage. */
private fun reserveName(folder: File, name: String): File {
    val extension = name.substringAfterLast('.')
    val stem = name.substringBeforeLast('.')
    var file = File(folder, name)
    var index = 2
    while (!file.createNewFile()) {
        file = File(folder, "$stem ($index).$extension")
        index++
    }
    return file
}

/** Checks cancellation between chunks without closing the archive stream. */
private suspend fun copyImage(input: InputStream, out: OutputStream) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        currentCoroutineContext().ensureActive()
        val bytes = input.read(buffer)
        if (bytes < 0) break
        out.write(buffer, 0, bytes)
    }
}

private val PAGE_FILE = Regex("page-[0-9]+\\.(jpg|png|webp)")
private const val MAX_STEM = 80
