/**
 * Reads and writes document-level PDF Info and XMP details.
 */
package com.paperloom.pdf.core.pdf.tools.documentedit

import com.paperloom.pdf.core.model.tool.DetailField
import com.paperloom.pdf.core.model.tool.DocumentDetailsDraft
import com.paperloom.pdf.core.model.tool.DocumentEdits
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDDocumentInformation

/** Reads the editor snapshot, preferring XMP values when both sources provide a field. */
internal fun PDDocument.readDetails(): DocumentDetailsDraft {
    val hasInfo = document.trailer.getDictionaryObject(COSName.INFO) != null
    val metadata = documentCatalog.metadata
    val xmp = metadata?.let(::readEditableXmp)
    val info = documentInformation
    return DocumentDetailsDraft(
        fields = DetailField.entries.associateWith { field -> xmp?.read(field) ?: info.read(field).orEmpty() },
        createdMillis = info.creationDate?.timeInMillis,
        modifiedMillis = info.modificationDate?.timeInMillis,
        version = version,
        producer = info.producer.orEmpty(),
        hasDetails = hasInfo || metadata != null
    )
}

/** Applies the requested document [edit], preserving unrelated fields during ordinary saves. */
internal fun PDDocument.writeDetails(edit: DocumentEdits.Details) {
    if (edit.clear) {
        document.trailer.removeItem(COSName.INFO)
        documentCatalog.metadata = null
    } else {
        val info = documentInformation
        edit.fields.forEach { (field, text) -> info.write(field, text.takeUnless(String::isBlank)) }
        documentCatalog.metadata?.let { metadata ->
            readEditableXmp(metadata)?.let { xmp ->
                edit.fields.forEach { (field, text) -> xmp.write(field, text) }
                metadata.importXMPMetadata(xmp.bytes())
            }
        }
    }
}

/** The editable Info value matching [field]. */
private fun PDDocumentInformation.read(field: DetailField): String? = when (field) {
    DetailField.Title -> title
    DetailField.Author -> author
    DetailField.Subject -> subject
    DetailField.Creator -> creator
    DetailField.Keywords -> keywords
}

/** Replaces [field] with [value], removing the key if the value is null. */
private fun PDDocumentInformation.write(field: DetailField, value: String?) {
    when (field) {
        DetailField.Title -> title = value
        DetailField.Author -> author = value
        DetailField.Subject -> subject = value
        DetailField.Creator -> creator = value
        DetailField.Keywords -> keywords = value
    }
}
