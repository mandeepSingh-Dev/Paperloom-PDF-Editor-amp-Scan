/** PDF extraction, ML Kit packs and on-device translation for Batch A. */
package com.paperloom.pdf.core.pdf.tools.batch

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.core.net.toUri
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.result.flatMap
import com.paperloom.pdf.core.common.result.runCatchingApp
import com.paperloom.pdf.core.domain.file.TempFileManager
import com.paperloom.pdf.core.domain.tool.PdfTranslation
import com.paperloom.pdf.core.domain.tool.TranslationOutcome
import com.paperloom.pdf.core.domain.tool.TranslationRequest
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.pdf.PdfBoxDocumentLoader
import com.paperloom.pdf.core.pdf.PdfMemory
import com.paperloom.pdf.core.pdf.tools.runPageTool
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Downloads models only over Wi-Fi or with explicit permission and translates on the device. */
internal class MlKitPdfTranslation @Inject constructor(
    @ApplicationContext private val context: Context,
    private val loader: PdfBoxDocumentLoader,
    private val temp: TempFileManager,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger
) : PdfTranslation {
    override val languageTags: List<String> get() = TranslateLanguage.getAllLanguages().toList()

    override suspend fun translate(ref: PdfDocumentRef, request: TranslationRequest): AppResult<TranslationOutcome> =
        temp.createJob().flatMap { job ->
            try {
                runPageTool(ToolId.Translate, dispatchers, logger) {
                    loader.headerError(ref)?.let { return@runPageTool AppResult.Failure(it) }
                    val extract = loader.load(ref, null, PdfMemory.heavy(job.directory)).use { pdf ->
                        loader.structureError(pdf)?.let { return@runPageTool AppResult.Failure(it) }
                        if (pdf.isEncrypted && !pdf.currentAccessPermission.canExtractContent()) {
                            return@runPageTool AppResult.Failure(AppError.UnsupportedRestricted())
                        }
                        pdf.readTranslationText(request.pages)
                    }
                    val result = when (extract) {
                        is TranslationInput.Ready -> translateText(extract.text, request)
                        TranslationInput.InvalidPages -> TranslationOutcome.InvalidPages
                        TranslationInput.NoText -> TranslationOutcome.NoText
                        TranslationInput.TooLong -> TranslationOutcome.TooLong
                    }
                    AppResult.Success(result)
                }
            } finally {
                withContext(NonCancellable) { temp.endJob(job) }
            }
        }

    override suspend fun translateSelection(text: String, request: TranslationRequest): AppResult<TranslationOutcome> =
        runPageTool(ToolId.Translate, dispatchers, logger) {
            AppResult.Success(when {
                text.isBlank() -> TranslationOutcome.NoText
                text.length > TRANSLATION_TEXT_LIMIT -> TranslationOutcome.TooLong
                else -> translateText(text, request)
            })
        }

    override suspend fun saveText(destination: PdfDocumentRef, text: String): AppResult<Unit> =
        withContext(dispatchers.io) {
            runCatchingApp {
                val output = context.contentResolver.openOutputStream(destination.uri.toUri(), "wt")
                    ?: throw IOException("Translation output unavailable")
                output.bufferedWriter(Charsets.UTF_8).use { it.write(text) }
            }
        }

    private suspend fun translateText(text: String, request: TranslationRequest): TranslationOutcome {
        val needs = missingModels(request)
        if (needs > 0 && !request.allowMobileData && !hasUnmeteredWifi()) {
            return TranslationOutcome.DownloadConfirmation(needs)
        }
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(request.source).setTargetLanguage(request.target).build()
        val translator = Translation.getClient(options)
        try {
            if (needs > 0) {
                val conditions = DownloadConditions.Builder()
                if (!request.allowMobileData) conditions.requireWifi()
                translator.downloadModelIfNeeded(conditions.build()).awaitTranslation()
            }
            return TranslationOutcome.Text(text, translator.translateChunks(text))
        } finally {
            translator.close()
        }
    }

    private suspend fun missingModels(request: TranslationRequest): Int {
        val downloaded = RemoteModelManager.getInstance()
            .getDownloadedModels(TranslateRemoteModel::class.java).awaitTranslation()
        return setOf(request.source, request.target).count { language ->
            language != TranslateLanguage.ENGLISH && downloaded.none { it.language == language }
        }
    }

    private fun hasUnmeteredWifi(): Boolean {
        val manager = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}

private suspend fun Translator.translateChunks(text: String): String = buildString {
    val boundaries = java.text.BreakIterator.getLineInstance().apply { setText(text) }
    var start = 0
    while (start < text.length) {
        val limit = minOf(start + CHUNK_SIZE, text.length)
        val safeLimit = if (Character.isHighSurrogate(text[limit - 1])) limit - 1 else limit
        val end = if (limit == text.length) limit else boundaries.preceding(safeLimit + 1).takeIf { it > start }
            ?: safeLimit
        val chunk = text.substring(start, end).trim()
        if (chunk.isNotEmpty()) {
            if (isNotEmpty()) append('\n')
            append(translate(chunk).awaitTranslation())
        }
        start = end
    }
}

private suspend fun <T> Task<T>.awaitTranslation(): T = suspendCancellableCoroutine { continuation ->
    addOnCompleteListener { task ->
        when {
            task.isCanceled -> continuation.cancel()
            task.isSuccessful -> continuation.resume(task.result)
            else -> continuation.resumeWithException(task.exception ?: IOException("Translation operation failed"))
        }
    }
}

private const val CHUNK_SIZE = 1500
