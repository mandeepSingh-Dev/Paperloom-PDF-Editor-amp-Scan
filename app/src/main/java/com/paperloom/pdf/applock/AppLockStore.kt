/** Device-local policy persistence for the app-entry gate in :app. */
package com.paperloom.pdf.applock

import android.content.Context
import android.util.AtomicFile
import com.paperloom.pdf.core.common.coroutines.DispatcherProvider
import com.paperloom.pdf.core.common.result.runCatchingApp
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.withContext

/** User preferences for app entry and task previews. */
internal data class AppLockPolicy(
    val enabled: Boolean = false,
    val biometrics: Boolean = false,
    val hideRecents: Boolean = false,
    val delay: AppLockDelay = AppLockDelay.Immediate
)

/** Time spent away from the activity before the next entry requires authentication. */
internal enum class AppLockDelay(minutes: Long) {
    Immediate(0), OneMinute(1), FiveMinutes(5), FifteenMinutes(15);

    /** Monotonic elapsed-time threshold in milliseconds. */
    val millis = java.util.concurrent.TimeUnit.MINUTES.toMillis(minutes)
}

/** Stores only the selected policy in Android's no-backup directory. */
internal class AppLockStore @Inject constructor(
    @ApplicationContext context: Context,
    private val dispatchers: DispatcherProvider
) {
    private val file = AtomicFile(File(context.noBackupFilesDir, "app-lock-policy"))

    /** Reads the policy and reports corruption separately from a fresh install. */
    suspend fun read() = withContext(dispatchers.io) { runCatchingApp { readPolicy() } }

    /** Atomically replaces the policy and reports any write failure. */
    suspend fun write(policy: AppLockPolicy) = withContext(dispatchers.io) {
        runCatchingApp {
            val output = file.startWrite()
            try {
                val fields = listOf(policy.enabled, policy.biometrics, policy.hideRecents, policy.delay.name)
                output.write(fields.joinToString("\n").toByteArray(Charsets.UTF_8))
                file.finishWrite(output)
            } catch (error: IOException) {
                file.failWrite(output)
                throw error
            }
        }
    }

    private fun readPolicy(): AppLockPolicy {
        val fields = try {
            file.openRead().bufferedReader().use { it.readLines() }
        } catch (error: FileNotFoundException) {
            if (file.baseFile.exists()) throw error
            return AppLockPolicy()
        }
        if (fields.size != FIELD_COUNT) throw IOException("Invalid app lock policy")
        return AppLockPolicy(
            fields[0].toBooleanStrict(), fields[1].toBooleanStrict(), fields[2].toBooleanStrict(),
            AppLockDelay.valueOf(fields.last())
        )
    }

    private companion object {
        const val FIELD_COUNT = 4
    }
}
