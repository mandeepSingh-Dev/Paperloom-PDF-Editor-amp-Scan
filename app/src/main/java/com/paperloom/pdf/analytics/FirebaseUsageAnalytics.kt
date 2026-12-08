/**
 * Firebase Analytics adapter for the app. Sends the fixed usage event catalog after user opt-in.
 */
package com.paperloom.pdf.analytics

import android.content.Context
import android.os.Bundle
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.core.analytics.PurchaseProduct
import com.paperloom.pdf.core.analytics.UsageAnalytics
import com.paperloom.pdf.core.analytics.UsageEvent
import com.paperloom.pdf.core.common.error.ErrorCode
import com.paperloom.pdf.core.domain.analytics.EditorSaveReporter
import com.paperloom.pdf.core.domain.analytics.PurchaseReporter
import com.paperloom.pdf.core.domain.billing.ProPlan
import com.paperloom.pdf.core.domain.settings.SettingsRepository
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.di.ApplicationScope
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Bridges Firebase Analytics and locally persisted consent.
 *
 * @param context application context.
 * @param settings exposes the usage sharing preference.
 * @param scope runs analytics independently of screen and worker lifetimes.
 */
@Singleton
internal class FirebaseUsageAnalytics @Inject constructor(
    @ApplicationContext context: Context,
    settings: SettingsRepository,
    @ApplicationScope private val scope: CoroutineScope
) : UsageAnalytics, EditorSaveReporter, PurchaseReporter {
    private val sdk = if (BuildConfig.ANALYTICS_ENABLED && FirebaseApp.getApps(context).isNotEmpty()) {
        FirebaseAnalytics.getInstance(context)
    } else {
        null
    }
    private val collection = MutableStateFlow<Boolean?>(null)

    init {
        sdk?.let { analytics ->
            scope.launch {
                settings.settings.map { it.shareUsageData }.distinctUntilChanged().collect { enabled ->
                    analytics.setAnalyticsCollectionEnabled(enabled)
                    collection.value = enabled
                }
            }
        }
    }

    override fun record(event: UsageEvent) {
        val analytics = sdk ?: return
        scope.launch {
            if (collection.filterNotNull().first()) {
                val (name, values) = event.payload()
                analytics.logEvent(name, values)
            }
        }
    }

    /** Sends the completed editor write through the existing opt-in gate. */
    override fun recordSave(tool: ToolId, error: ErrorCode?) {
        record(UsageEvent.EditorSaveFinished(tool, error))
    }

    /** Sends only the verified checkout plan through the existing opt-in gate. */
    override fun recordPurchase(plan: ProPlan) {
        val product = when (plan) {
            ProPlan.Monthly -> PurchaseProduct.Monthly
            ProPlan.Yearly -> PurchaseProduct.Yearly
            ProPlan.Lifetime -> PurchaseProduct.Lifetime
        }
        record(UsageEvent.PurchaseCompleted(product))
    }

    private fun UsageEvent.payload(): Pair<String, Bundle> = when (this) {
        is UsageEvent.AppOpened -> "app_open" to Bundle().apply { putString("source", source.value) }

        is UsageEvent.PdfOpenRequested -> "pdf_open_requested" to Bundle().apply {
            putString("source", source.value)
        }

        is UsageEvent.ToolTapped -> "tool_tapped" to Bundle().apply { putString("tool_id", tool.key) }

        is UsageEvent.ToolStarted -> "tool_started" to Bundle().apply { putString("tool_id", tool.key) }

        is UsageEvent.OcrStarted -> "ocr_started" to Bundle().apply { putString("tool_id", tool.key) }

        is UsageEvent.EditorSaveFinished -> editorSavePayload(this)

        is UsageEvent.PaywallShown -> "paywall_shown" to Bundle().apply {
            putString("trigger", tool?.key ?: "direct")
        }

        is UsageEvent.PurchaseCompleted -> "purchase_completed" to Bundle().apply {
            putString("product", product.value)
        }

        is UsageEvent.ErrorShown -> "error_shown" to Bundle().apply {
            putString("error_code", error.id)
            putString("screen", screen.value)
        }

        is UsageEvent.ToolFinished -> (if (error == null) "tool_succeeded" else "tool_failed") to Bundle().apply {
            putString("tool_id", tool.key)
            error?.let { putString("error_code", it.id) }
        }
    }

    private fun editorSavePayload(event: UsageEvent.EditorSaveFinished): Pair<String, Bundle> {
        val name = if (event.error == null) "editor_save_succeeded" else "editor_save_failed"
        return name to Bundle().apply {
            putString("tool_id", event.tool.key)
            event.error?.let { putString("error_code", it.id) }
        }
    }
}

/** Binds the app analytics adapter for activity and worker injection. */
@Module
@InstallIn(SingletonComponent::class)
internal interface UsageAnalyticsModule {
    /** Supplies the [implementation] used by app navigation and workers. */
    @Binds
    fun bindAnalytics(implementation: FirebaseUsageAnalytics): UsageAnalytics

    /** Supplies the same opt-in [implementation] to direct editor save flows. */
    @Binds
    fun bindEditorSaveReporter(implementation: FirebaseUsageAnalytics): EditorSaveReporter

    /** Supplies the opt-in [implementation] to the billing callback reporter. */
    @Binds
    fun bindPurchaseReporter(implementation: FirebaseUsageAnalytics): PurchaseReporter
}
