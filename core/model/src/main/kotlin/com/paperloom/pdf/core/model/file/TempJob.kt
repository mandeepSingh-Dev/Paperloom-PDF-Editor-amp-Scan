/**
 * A private scratch folder for one job (`core:model`, P4.3).
 *
 * Created and deleted by `TempFileManager` (`core:domain`, implemented in `core:pdf`). Anything a
 * tool, worker or renderer writes while it runs (decrypted copies, PdfBox scratch files,
 * intermediate outputs) goes inside [directory], so ending the job removes all of it.
 */
package com.paperloom.pdf.core.model.file

import java.io.File

/**
 * One job's scratch folder.
 *
 * @property id unique id; also the folder name. Contains no user data (ADR-007).
 * @property directory the folder; exists until the job is ended or cleaned up as stale.
 */
data class TempJob(val id: String, val directory: File) {

    /**
     * A file inside this job's folder; not created on disk.
     *
     * @param name file name without path separators. Callers choose neutral names such as
     *   `decrypted.pdf`, never the user's file name (ADR-007).
     * @return the (not yet existing) file.
     */
    fun file(name: String): File = File(directory, name)
}
