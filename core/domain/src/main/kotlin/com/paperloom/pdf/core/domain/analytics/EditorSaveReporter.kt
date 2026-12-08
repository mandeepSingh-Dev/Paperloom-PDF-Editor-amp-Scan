/**
 * Direct PDF editor save reporting contract in core:domain. The app supplies the opt-in implementation.
 */
package com.paperloom.pdf.core.domain.analytics

import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.model.tool.ToolId

/** Receives one outcome after an editor's file write completes. */
fun interface EditorSaveReporter {
    /**
     * Reports a completed write.
     * @param tool editor that owns the write.
     * @param error catalogue code on failure, or null after a successful write.
     */
    fun recordSave(tool: ToolId, error: ErrorCode?)
}
