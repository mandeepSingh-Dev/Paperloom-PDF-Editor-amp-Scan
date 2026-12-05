/**
 * Shared, reference-counted render sessions for the viewer (`core:pdf`, P6.1, ADR-004).
 *
 * Opening a document (`PageRenderer.open`) costs a file descriptor and, for encrypted or damaged
 * files, a full PdfBox decrypt-and-copy. The viewer renders many pages of one document, so every
 * page must reuse one open [RenderSession] instead of reopening the file per page (which is what
 * the one-off thumbnail path does, and is fine for page 1 only).
 *
 * - The viewer **holds** a document while it is on screen ([hold] / [release], via
 *   `SessionViewerRepository`).
 * - Page fetches **use** it for the length of one render ([withSession], from `PdfPageFetcher` in
 *   `:app`). A fetch for a document nobody holds opens a session too, so a page request never fails
 *   just because it arrived first.
 * - A session is closed only when nobody holds or uses it, and only once more than [MAX_IDLE]
 *   unused sessions are kept. So a render can never run on a session that is being closed (that
 *   would fail with E99 "Session closed"), and reopening the last document is instant.
 *
 * Opening happens under the cache's lock so two callers asking for the same document at once
 * share one session instead of opening it twice.
 *
 * Password-protected documents (P6.3): the viewer passes the password to [hold]. Such a session
 * is closed as soon as nobody holds or uses it, which deletes its decrypted temp copy; page
 * fetches that arrive later reopen without a password and fail quietly (the viewer is gone).
 *
 * P11.6: [refresh] reopens a held session in place after the app replaced the file (Annotate
 * saving over the original), so open viewers render the new file and never a half-replaced one.
 */
package com.paperloom.pdf.core.pdf.render

import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Process-wide cache of open render sessions, keyed by document URI. */
@Singleton
class RenderSessionCache @Inject constructor(private val renderer: PageRenderer, dispatchers: DispatcherProvider) {

    /**
     * One open session and who is using it. Only touched under [mutex].
     *
     * @property session the open session; swapped for a new one by [refresh] (P11.6).
     * @property closeWhenIdle true for a session opened with a password: its decrypted temp copy
     *   must not outlive the viewer (P6.3), so it is never kept as an idle session.
     */
    private class Entry(var session: RenderSession, val closeWhenIdle: Boolean) {
        /** Viewers holding the document open. */
        var holds = 0

        /** Renders running on the session right now. */
        var uses = 0

        /** Value of [tick] at the last access; the smallest is closed first. */
        var lastUsed = 0L

        val isIdle: Boolean get() = holds == 0 && uses == 0
    }

    private val mutex = Mutex()

    /** Keyed by URI string. The keys stay in memory only, never in logs (ADR-007). */
    private val entries = HashMap<String, Entry>()
    private var tick = 0L

    /**
     * Background scope for [release]: the singleton lives as long as the process, so this is in
     * effect an application scope. Supervisor so one failed close can't cancel the others.
     */
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.io)

    /**
     * Opens [document] (or reuses its open session) and keeps it open until [release].
     *
     * An idle session left from an earlier visit is closed and reopened first, so a file changed
     * by a tool or another app in the meantime is read fresh.
     *
     * @param password user password of an encrypted file, or null.
     * @return the session (owned by the cache: never close it yourself), or the errors of
     *   [PageRenderer.open].
     */
    suspend fun hold(document: PdfDocumentRef, password: String? = null): AppResult<RenderSession> = mutex.withLock {
        val key = document.uri
        entries[key]?.takeIf { it.isIdle }?.let { stale ->
            entries.remove(key)
            stale.session.close()
        }
        when (val result = entryLocked(document, password)) {
            is AppResult.Success -> {
                result.value.holds++
                // Trim only after counting the hold, or a fresh password session (idle until now)
                // would be closed straight away.
                trimLocked()
                AppResult.Success(result.value.session)
            }

            is AppResult.Failure -> result
        }
    }

    /**
     * Ends one [hold] of [document]. Returns at once; closing (if the session is now unused and
     * over the idle limit) runs in the background. Unknown documents are ignored.
     */
    fun release(document: PdfDocumentRef) {
        scope.launch {
            mutex.withLock {
                entries[document.uri]?.let { entry -> if (entry.holds > 0) entry.holds-- }
                trimLocked()
            }
        }
    }

    /**
     * Runs [block] on the open session of [document], opening one if needed. The session can't be
     * closed while [block] runs.
     *
     * @return [block]'s result, or the errors of [PageRenderer.open].
     */
    suspend fun <T> withSession(
        document: PdfDocumentRef,
        block: suspend (RenderSession) -> AppResult<T>
    ): AppResult<T> {
        val entry = mutex.withLock {
            when (val result = entryLocked(document, password = null)) {
                is AppResult.Success -> result.value.also {
                    it.uses++
                    trimLocked()
                }
                is AppResult.Failure -> return result
            }
        }
        return try {
            block(entry.session)
        } finally {
            // Must run even if the render was cancelled (list scrolled away), or the count leaks.
            withContext(NonCancellable) {
                mutex.withLock {
                    entry.uses--
                    trimLocked()
                }
            }
        }
    }

    /**
     * Rereads [document] after the app replaced the file's bytes (P11.6, Annotate "Save" over the
     * original). An idle session is simply closed (the next use opens the new file). A held one is
     * reopened in place, so its holds stay counted and every viewer keeps working; the old session
     * is closed only after the new one opened. A render running right now finishes first: the call
     * waits for it a few times, briefly, and otherwise leaves the session as it is (a later [hold]
     * of an idle session reopens it anyway). Page bitmaps don't go stale: their cache key includes
     * the file's size and modified time, read at open.
     *
     * @param password the user password the document was opened with, or null.
     * @return Success, or the errors of [PageRenderer.open] (the old session then stays in use).
     */
    suspend fun refresh(document: PdfDocumentRef, password: String? = null): AppResult<Unit> {
        repeat(REFRESH_ATTEMPTS) {
            mutex.withLock { refreshLocked(document, password) }?.let { return it }
            delay(REFRESH_WAIT_MS)
        }
        return AppResult.Success(Unit)
    }

    /** One [refresh] attempt; null while a render is using the session. Caller holds [mutex]. */
    private suspend fun refreshLocked(document: PdfDocumentRef, password: String?): AppResult<Unit>? {
        val key = document.uri
        val entry = entries[key]
        return when {
            entry == null -> AppResult.Success(Unit)

            entry.uses > 0 -> null

            entry.holds == 0 -> {
                entries.remove(key)
                entry.session.close()
                AppResult.Success(Unit)
            }

            else -> when (val opened = renderer.open(document, password)) {
                is AppResult.Success -> {
                    entry.session.close()
                    entry.session = opened.value
                    AppResult.Success(Unit)
                }

                is AppResult.Failure -> opened
            }
        }
    }

    /**
     * The entry for [document], opened now (with [password]) if there is none. Caller holds [mutex].
     */
    private suspend fun entryLocked(document: PdfDocumentRef, password: String?): AppResult<Entry> {
        entries[document.uri]?.let { existing ->
            existing.lastUsed = ++tick
            return AppResult.Success(existing)
        }
        return when (val opened = renderer.open(document, password)) {
            is AppResult.Success -> {
                val entry = Entry(opened.value, closeWhenIdle = password != null).apply { lastUsed = ++tick }
                entries[document.uri] = entry
                // No trim here: the caller counts its hold or use first, then trims.
                AppResult.Success(entry)
            }

            is AppResult.Failure -> opened
        }
    }

    /**
     * Closes every idle password-protected session, then the least recently used idle sessions
     * beyond [MAX_IDLE]. Caller holds [mutex].
     */
    private suspend fun trimLocked() {
        entries.filterValues { it.isIdle && it.closeWhenIdle }.keys.toList().forEach { key ->
            entries.remove(key)?.session?.close()
        }
        val idle = entries.filterValues { it.isIdle }.entries.sortedBy { it.value.lastUsed }
        val excess = idle.size - MAX_IDLE
        if (excess <= 0) return
        idle.take(excess).forEach { (key, entry) ->
            entries.remove(key)
            entry.session.close()
        }
    }

    private companion object {
        /** Unused sessions kept open: one, so going back to the last document is instant. */
        const val MAX_IDLE = 1

        /** [refresh] waits for a running render at most this many times… */
        const val REFRESH_ATTEMPTS = 10

        /** …this long each (a page render takes well under this). */
        const val REFRESH_WAIT_MS = 50L
    }
}
