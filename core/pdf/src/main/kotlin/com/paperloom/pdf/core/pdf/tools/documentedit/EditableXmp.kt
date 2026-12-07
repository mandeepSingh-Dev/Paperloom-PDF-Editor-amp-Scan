/**
 * Updates only the editable fields in a conventional RDF/XMP document metadata packet.
 */
package com.paperloom.pdf.core.pdf.tools.documentedit

import com.paperloom.pdf.core.model.tool.DetailField
import com.tom_roush.pdfbox.pdmodel.common.PDMetadata
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.StringReader
import javax.xml.parsers.DocumentBuilderFactory
import javax.xml.parsers.ParserConfigurationException
import javax.xml.transform.TransformerFactory
import javax.xml.transform.dom.DOMSource
import javax.xml.transform.stream.StreamResult
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.xml.sax.InputSource
import org.xml.sax.SAXException
import org.xml.sax.helpers.DefaultHandler

/**
 * Reads a bounded [metadata] packet without loading external entities.
 *
 * @return editable RDF or null for invalid or unfamiliar packets.
 */
internal fun readEditableXmp(metadata: PDMetadata): EditableXmp? {
    val bytes = readPacket(metadata) ?: return null
    val text = bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
    if ("<!DOCTYPE" in text) return null
    return try {
        val builder = DocumentBuilderFactory.newInstance().apply {
            isNamespaceAware = true
            isExpandEntityReferences = false
        }.newDocumentBuilder()
        builder.setEntityResolver { _, _ -> throw SAXException("External XML entities are disabled") }
        builder.setErrorHandler(DefaultHandler())
        val doc = builder.parse(InputSource(StringReader(text)))
        val description = doc.getElementsByTagNameNS(RDF, "Description").item(0) as? Element
        if (doc.doctype == null && description != null) EditableXmp(doc, description) else null
    } catch (_: ParserConfigurationException) {
        null
    } catch (_: SAXException) {
        null
    } catch (_: IOException) {
        null
    }
}

/** Reads up to the editable XMP limit. Oversized or damaged packets are left untouched. */
private fun readPacket(metadata: PDMetadata): ByteArray? = try {
    metadata.exportXMPMetadata().use { input ->
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val size = input.read(buffer)
            if (size < 0) break
            if (output.size() + size > MAX_XMP_BYTES) return@use null
            output.write(buffer, 0, size)
        }
        output.toByteArray()
    }
} catch (_: IOException) {
    null
}

/**
 * Editable XMP packet whose other metadata stays in place.
 *
 * @param document parsed XML.
 * @param description RDF description used when adding a missing property.
 */
internal class EditableXmp(private val document: Document, private val description: Element) {
    /** Reads the default value for [field]. */
    fun read(field: DetailField): String? {
        val key = field.key()
        val properties = document.getElementsByTagNameNS(key.ns, key.local)
        val element = properties.item(0) as? Element
        val li = element?.getElementsByTagNameNS(RDF, "li")
        val default = li?.let { values ->
            (0 until values.length).mapNotNull { values.item(it) as? Element }.firstOrNull {
                it.getAttributeNS(XML, "lang") == "x-default"
            }?.textContent ?: values.item(0)?.textContent
        }
        if (element != null) return default ?: element.textContent
        val attributes = document.getElementsByTagNameNS(RDF, "Description")
        return (0 until attributes.length).mapNotNull { attributes.item(it) as? Element }.firstNotNullOfOrNull {
            it.getAttributeNS(key.ns, key.local).takeIf(String::isNotEmpty)
        }
    }

    /** Replaces [field] with [text] in RDF, removing the property for an empty value. */
    fun write(field: DetailField, text: String) {
        val key = field.key()
        val descriptions = document.getElementsByTagNameNS(RDF, "Description")
        for (index in 0 until descriptions.length) {
            (descriptions.item(index) as? Element)?.removeAttributeNS(key.ns, key.local)
        }
        val properties = document.getElementsByTagNameNS(key.ns, key.local)
        val prior = (0 until properties.length).mapNotNull { properties.item(it) as? Element }
        prior.forEach { it.parentNode.removeChild(it) }
        if (text.isBlank()) return
        val element = document.createElementNS(key.ns, key.qualified)
        val container = key.container
        if (container == null) {
            element.textContent = text
        } else {
            val array = document.createElementNS(RDF, "rdf:$container")
            val value = document.createElementNS(RDF, "rdf:li")
            if (container == "Alt") value.setAttributeNS(XML, "xml:lang", "x-default")
            value.textContent = text
            array.appendChild(value)
            if (container == "Alt") {
                // Keep existing translations alongside the newly entered default.
                prior.flatMap { property ->
                    val items = property.getElementsByTagNameNS(RDF, "li")
                    (0 until items.length).mapNotNull { items.item(it) as? Element }
                }.filter { it.getAttributeNS(XML, "lang").let { lang -> lang.isNotEmpty() && lang != "x-default" } }
                    .forEach { array.appendChild(it.cloneNode(true)) }
            }
            element.appendChild(array)
        }
        description.appendChild(element)
    }

    /** Serializes the updated XML packet. */
    fun bytes(): ByteArray = ByteArrayOutputStream().use { output ->
        TransformerFactory.newInstance().newTransformer().transform(DOMSource(document), StreamResult(output))
        output.toByteArray()
    }
}

/** Namespace, element and optional value container for one standard XMP property. */
private data class XmpKey(val ns: String, val qualified: String, val container: String? = null) {
    val local: String get() = qualified.substringAfter(':')
}

/** Recognized property equivalents of PDF Info keys. */
private fun DetailField.key(): XmpKey = when (this) {
    DetailField.Title -> XmpKey(DC, "dc:title", "Alt")
    DetailField.Author -> XmpKey(DC, "dc:creator", "Seq")
    DetailField.Subject -> XmpKey(DC, "dc:description", "Alt")
    DetailField.Creator -> XmpKey(XMP, "xmp:CreatorTool")
    DetailField.Keywords -> XmpKey(PDF, "pdf:Keywords")
}

private const val RDF = "http://www.w3.org/1999/02/22-rdf-syntax-ns#"
private const val XML = "http://www.w3.org/XML/1998/namespace"
private const val DC = "http://purl.org/dc/elements/1.1/"
private const val XMP = "http://ns.adobe.com/xap/1.0/"
private const val PDF = "http://ns.adobe.com/pdf/1.3/"
private const val MAX_XMP_BYTES = 1_048_576
