/**
 * Room implementations of the signature index and tool history (`core:data`, P4.5).
 */
package com.paperloom.pdf.core.data.library

import androidx.room.withTransaction
import com.paperloom.pdf.core.common.logging.Logger
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.common.time.TimeSource
import com.paperloom.pdf.core.data.db.PaperloomDatabase
import com.paperloom.pdf.core.data.db.SignatureEntity
import com.paperloom.pdf.core.data.db.ToolHistoryEntity
import com.paperloom.pdf.core.domain.library.SignatureIndexRepository
import com.paperloom.pdf.core.domain.library.ToolHistoryRepository
import com.paperloom.pdf.core.model.library.SavedSignature
import com.paperloom.pdf.core.model.library.ToolUsage
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Signature index in Room. */
internal class RoomSignatureIndexRepository @Inject constructor(
    private val database: PaperloomDatabase,
    private val time: TimeSource,
    private val logger: Logger
) : SignatureIndexRepository {

    private val dao get() = database.signatureDao()

    override fun observeSignatures(): Flow<List<SavedSignature>> = dao.observeAll()
        .map { rows -> rows.map { SavedSignature(it.id, it.fileName, it.createdMillis, it.isDefault) } }
        .orFallback(logger, "observeSignatures", emptyList())

    override suspend fun add(fileName: String): AppResult<SavedSignature> = dbWrite(logger, "addSignature") {
        // Count + insert in one transaction so two quick saves can't both become default.
        database.withTransaction {
            val isFirst = dao.count() == 0
            val created = time.nowMillis()
            val id = dao.insert(SignatureEntity(fileName = fileName, createdMillis = created, isDefault = isFirst))
            SavedSignature(id, fileName, created, isFirst)
        }
    }

    override suspend fun setDefault(id: Long): AppResult<Unit> = dbWrite(logger, "setDefaultSignature") {
        dao.setDefault(id)
    }

    override suspend fun remove(id: Long): AppResult<Unit> = dbWrite(logger, "removeSignature") { dao.delete(id) }
}

/** Tool history in Room. */
internal class RoomToolHistoryRepository @Inject constructor(
    private val database: PaperloomDatabase,
    private val logger: Logger
) : ToolHistoryRepository {

    private val dao get() = database.toolHistoryDao()

    override suspend fun record(usage: ToolUsage): AppResult<Unit> = dbWrite(logger, "recordTool") {
        dao.insert(
            ToolHistoryEntity(
                toolId = usage.toolId,
                finishedMillis = usage.finishedMillis,
                succeeded = usage.succeeded,
                errorCode = usage.errorCode
            )
        )
    }

    override fun observeRecentlyUsedTools(limit: Int): Flow<List<String>> =
        dao.observeRecentToolIds(limit).orFallback(logger, "observeRecentTools", emptyList())

    override fun observeSuccessfulRuns(): Flow<Int> =
        dao.observeSuccessfulRuns().orFallback(logger, "successfulToolRuns", 0)
}
