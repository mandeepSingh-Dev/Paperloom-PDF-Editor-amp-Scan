/** Describes every registered PDF tool using localized resources. */
package com.paperloom.pdf.engagement

import com.paperloom.pdf.R
import com.paperloom.pdf.core.model.tool.ToolId

/** Short explanation shown in Tool info. */
internal val ToolId.descriptionRes: Int
    get() = when (this) {
        ToolId.Organize -> R.string.batch_e_desc_organize
        ToolId.Rotate -> R.string.batch_e_desc_rotate
        ToolId.Crop -> R.string.batch_e_desc_crop
        ToolId.Resize -> R.string.batch_e_desc_resize
        ToolId.Nup -> R.string.batch_e_desc_nup
        ToolId.InsertPages -> R.string.batch_e_desc_insert_pages
        ToolId.Merge -> R.string.batch_e_desc_merge
        ToolId.Split -> R.string.batch_e_desc_split
        ToolId.ExtractPages -> R.string.batch_e_desc_extract_pages
        ToolId.OddEven -> R.string.batch_e_desc_odd_even
        ToolId.Protect -> R.string.batch_e_desc_protect
        ToolId.Unlock -> R.string.batch_e_desc_unlock
        ToolId.Compress -> R.string.batch_e_desc_compress
        ToolId.DigitalSignature -> R.string.batch_e_desc_digital_signature
        ToolId.Permissions -> R.string.batch_e_desc_permissions
        ToolId.Grayscale -> R.string.batch_e_desc_grayscale
        ToolId.CleanUp -> R.string.batch_e_desc_clean_up
        ToolId.Scan -> R.string.batch_e_desc_scan
        ToolId.Ocr -> R.string.batch_e_desc_ocr
        ToolId.ImagesToPdf -> R.string.batch_e_desc_images_to_pdf
        ToolId.TextToPdf -> R.string.batch_e_desc_text_to_pdf
        ToolId.BlankPdf -> R.string.batch_e_desc_blank_pdf
        ToolId.PdfToImages -> R.string.batch_e_desc_pdf_to_images
        ToolId.PdfToText -> R.string.batch_e_desc_pdf_to_text
        ToolId.Translate -> R.string.batch_e_desc_translate
        ToolId.Watermark -> R.string.batch_e_desc_watermark
        ToolId.ExtractImages -> R.string.batch_e_desc_extract_images
        ToolId.Annotate -> R.string.batch_e_desc_annotate
        ToolId.FillSign -> R.string.batch_e_desc_fill_sign
        ToolId.FormFill -> R.string.batch_e_desc_form_fill
        ToolId.PageNumbers -> R.string.batch_e_desc_page_numbers
        ToolId.HeaderFooter -> R.string.batch_e_desc_header_footer
        ToolId.Bates -> R.string.batch_e_desc_bates
        ToolId.AddLink -> R.string.batch_e_desc_add_link
        ToolId.Metadata -> R.string.batch_e_desc_metadata
        ToolId.Bookmarks -> R.string.batch_e_desc_bookmarks
        ToolId.WordCount -> R.string.batch_e_desc_word_count
        ToolId.DocumentInfo -> R.string.batch_e_desc_document_info
        ToolId.CopyPdf -> R.string.batch_e_desc_copy_pdf
        ToolId.CopyPdfFails -> R.string.batch_e_desc_copy_pdf_fails
    }
