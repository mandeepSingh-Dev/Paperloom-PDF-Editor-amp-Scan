/**
 * Contract for one tool's actual work (`core:domain`, P7.5).
 *
 * `ToolWorker` (`core:work`) owns everything every tool shares: the background job, the temp
 * folder, progress notifications, cancel, history and moving the output to its final place. A
 * processor only turns inputs into output files inside the job folder. Each built tool adds one
 * implementation to the Hilt set (`@Binds @IntoSet`), in the module that has the engine it needs
 * (e.g. `core:pdf` for page tools); the worker picks it by [ToolProcessor.tools]. Pure Kotlin.
 */
package com.paperloom.pdf.core.domain.tool

import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.file.TempJob
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolProgress
import java.io.File

/**
 * Input of one run.
 *
 * @property tool the tool being run (a processor may serve several).
 * @property inputs the picked PDFs, in order. Never logged.
 * @property job the run's temp folder; write every scratch and output file inside it, so a
 *   cancel or failure deletes all of it.
 * @property options the settings from the tool's configure screen (session 8A); a processor that
 *   gets options of another type (or [ToolOptions.None]) uses its defaults.
 */
data class ToolRunInput(
    val tool: ToolId,
    val inputs: List<PdfDocumentRef>,
    val job: TempJob,
    val options: ToolOptions = ToolOptions.None
) {
    /** Hides the refs (ADR-007). */
    override fun toString(): String = "ToolRunInput($tool, ${inputs.size} files)"
}

/**
 * One finished output.
 *
 * @property file the file inside the run's temp folder.
 * @property displayName the name the user will see and share, e.g. `Report_copy.pdf` (user data,
 *   never logged).
 */
data class ProcessedFile(val file: File, val displayName: String) {
    /** Hides the name (ADR-007). */
    override fun toString(): String = "ProcessedFile(<redacted>)"
}

/** Does one tool's work. Implementations do their file work on the IO dispatcher. */
interface ToolProcessor {

    /** The tools this processor runs. */
    val tools: Set<ToolId>

    /**
     * Runs the tool.
     *
     * Must stop promptly when cancelled (check between pages; rethrow `CancellationException`).
     *
     * @param input what to work on and where to write.
     * @param onProgress called as the work advances; cheap, call it once per page.
     * @return the outputs (at least one), or the catalogue error (E01/E02/E04, E10/E20,
     *   E21/E22, E03, E40, E41 …).
     */
    suspend fun process(input: ToolRunInput, onProgress: suspend (ToolProgress) -> Unit): AppResult<List<ProcessedFile>>
}
