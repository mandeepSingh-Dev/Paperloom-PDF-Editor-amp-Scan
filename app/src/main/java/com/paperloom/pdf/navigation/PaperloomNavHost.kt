/**
 * The app's navigation graph and tab-switching rules (`:app`, navigation, P2.3).
 *
 * Home shows `HomeScreen` (P5.4) and Files shows `FilesScreen` (P5.1); the other tabs show
 * placeholders until their features arrive (Tools: Phase 7, Settings: Phase 13). Tapping a PDF in
 * Files or Home pushes the viewer (`feature:viewer`, P6.1) through the screens' `onOpenPdf`
 * callbacks. Transitions come from `PaperloomTransitions` (core:ui, P3.1b): tabs crossfade;
 * pushed screens (viewer, later tools) slide in, via the per-destination overrides.
 * The tool framework (P7.3â€“P7.7, `feature:tools`) adds the file picker, the generic configure
 * screen, Processing and Result; `:app` chains them: picker â†’ configure â†’ Processing (P7.5) â†’
 * Result (P7.6, with the Save as sheet of P7.7). Tools with their own configure screen (Merge,
 * `feature:tools-pages`, session 8A; Compress / Protect / Unlock, `feature:tools-security`,
 * Phase 9) replace the generic configure step. The create & scan tools (Phase 10,
 * `feature:tools-create`: Scan, Images to PDF, Blank PDF) take no files: [openTool] skips the
 * picker and opens their screen straight from Home, the Create sheet or the Tools hub; they start
 * Processing with no inputs and their `ToolOptions`. Annotate (P11.3, `feature:annotate`) opens from
 * the viewer's dock, the Files actions sheet and the Tools hub (after the picker). Fill & Sign (P12.1,
 * `feature:sign`) opens from the Tools hub and Home's popular tools without a file: in P12.1 it manages
 * saved signatures only (P12.2 adds the document). P12.2: Fill & Sign goes through the file picker
 * like Annotate and opens with the picked document; the Files actions sheet's "Fill & sign" row and
 * the viewer's Sign button open it too (the viewer passes its password handle). P12.3: Form fill (`feature:sign`,
 * `FormFillRoute`) opens after the picker from the Tools hub, replacing the picker like Annotate. Debug builds also
 * get the component gallery (P3.5) through `DebugMenuEntries` /
 * `debugDestinations` from `src/debug`; their `src/release` twins are empty.
 *
 * Back-stack rules:
 * - Switching tabs keeps one entry per tab and restores each tab's own back stack and scroll
 *   position (`saveState` / `restoreState`), like most Android apps.
 * - System back inside a tab pops that tab's stack; from a tab's root it goes to Home, and from
 *   Home it leaves the app.
 * - Sheets and dialogs close before the screen behind them (Material 3 sheets and dialogs handle
 *   back themselves; custom overlays must add a `BackHandler`).
 */
package com.paperloom.pdf.navigation

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.toRoute
import com.paperloom.pdf.BuildConfig
import com.paperloom.pdf.R
import com.paperloom.pdf.about.AboutScreen
import com.paperloom.pdf.ads.AdConsent
import com.paperloom.pdf.ads.BannerPlacement
import com.paperloom.pdf.ads.ConsentBannerAd
import com.paperloom.pdf.ads.HomeNativeAd
import com.paperloom.pdf.ads.ResultInterstitial
import com.paperloom.pdf.core.analytics.OpenSource
import com.paperloom.pdf.core.analytics.UsageAnalytics
import com.paperloom.pdf.core.analytics.UsageEvent
import com.paperloom.pdf.core.analytics.UsageScreen
import com.paperloom.pdf.applock.AppLockSettingsRoute
import com.paperloom.pdf.applock.AppLockSettingsScreen
import com.paperloom.pdf.batch.CleanPdfRoute
import com.paperloom.pdf.batch.TextPdfRoute
import com.paperloom.pdf.batch.TranslatePdfRoute
import com.paperloom.pdf.batch.batchBDestinations
import com.paperloom.pdf.batch.batchCDestinations
import com.paperloom.pdf.batch.batchDestinations
import com.paperloom.pdf.batch.navigateToBatchB
import com.paperloom.pdf.batch.navigateToBatchC
import com.paperloom.pdf.batch.popBatchBFlow
import com.paperloom.pdf.batch.popBatchCFlow
import com.paperloom.pdf.batch.popBatchFlow
import com.paperloom.pdf.core.common.error.AppError
import com.paperloom.pdf.core.common.result.AppResult
import com.paperloom.pdf.core.domain.billing.ProEntitlement
import com.paperloom.pdf.core.domain.billing.ProOffer
import com.paperloom.pdf.core.model.pdf.PdfDocumentRef
import com.paperloom.pdf.core.model.tool.ImageExportTarget
import com.paperloom.pdf.core.model.tool.ToolId
import com.paperloom.pdf.core.model.tool.ToolOptions
import com.paperloom.pdf.core.model.tool.ToolRegistry
import com.paperloom.pdf.core.ui.component.AppDialog
import com.paperloom.pdf.core.ui.component.AppTopBar
import com.paperloom.pdf.core.ui.error.toUiMessage
import com.paperloom.pdf.core.ui.motion.PaperloomTransitions
import com.paperloom.pdf.core.ui.theme.PaperloomMotion
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.debug.DebugMenuEntries
import com.paperloom.pdf.debug.debugDestinations
import com.paperloom.pdf.feature.annotate.annotateScreen
import com.paperloom.pdf.feature.annotate.navigateToAnnotate
import com.paperloom.pdf.feature.annotate.navigateToTextHighlight
import com.paperloom.pdf.feature.files.FilesScreen
import com.paperloom.pdf.feature.files.search.globalSearchScreen
import com.paperloom.pdf.feature.files.search.GlobalSearchRoute
import com.paperloom.pdf.feature.files.search.navigateToGlobalSearch
import com.paperloom.pdf.feature.home.HomeScreen
import com.paperloom.pdf.feature.sign.form.formFillScreen
import com.paperloom.pdf.feature.sign.form.navigateToFormFill
import com.paperloom.pdf.feature.sign.navigateToSign
import com.paperloom.pdf.feature.sign.signScreen
import com.paperloom.pdf.feature.tools.create.blankPdfScreen
import com.paperloom.pdf.feature.tools.create.common.rememberDocumentScanner
import com.paperloom.pdf.feature.tools.create.imagesToPdfScreen
import com.paperloom.pdf.feature.tools.create.navigateToCreateTool
import com.paperloom.pdf.feature.tools.create.PdfConversionResultRoute
import com.paperloom.pdf.feature.tools.create.navigateToPdfConversionResult
import com.paperloom.pdf.feature.tools.create.navigateToPdfImages
import com.paperloom.pdf.feature.tools.create.navigateToOcr
import com.paperloom.pdf.feature.tools.create.ocrScreen
import com.paperloom.pdf.feature.tools.create.popCreateToolFlow
import com.paperloom.pdf.feature.tools.create.popOcrFlow
import com.paperloom.pdf.feature.tools.create.pdfConversionScreens
import com.paperloom.pdf.feature.tools.create.popPdfImagesFlow
import com.paperloom.pdf.feature.tools.create.scanScreen
import com.paperloom.pdf.feature.tools.ToolResultRoute
import com.paperloom.pdf.feature.tools.hub.ToolsHubRoute
import com.paperloom.pdf.feature.tools.navigateToToolConfigure
import com.paperloom.pdf.feature.tools.pages.documentEditScreen
import com.paperloom.pdf.feature.tools.pages.extractScreen
import com.paperloom.pdf.feature.tools.pages.mergeScreen
import com.paperloom.pdf.feature.tools.pages.navigateToPagesTool
import com.paperloom.pdf.feature.tools.pages.organizeScreen
import com.paperloom.pdf.feature.tools.pages.pageSizingScreen
import com.paperloom.pdf.feature.tools.pages.popPagesToolFlow
import com.paperloom.pdf.feature.tools.pages.splitScreen
import com.paperloom.pdf.feature.tools.navigateToToolPicker
import com.paperloom.pdf.feature.tools.navigateToToolProcessing
import com.paperloom.pdf.feature.tools.navigateToToolResult
import com.paperloom.pdf.feature.tools.popToolFlow
import com.paperloom.pdf.feature.tools.returnToToolPicker
import com.paperloom.pdf.feature.tools.security.compressScreen
import com.paperloom.pdf.feature.tools.security.navigateToSecurityTool
import com.paperloom.pdf.feature.tools.security.pageNumbersScreen
import com.paperloom.pdf.feature.tools.security.popSecurityToolFlow
import com.paperloom.pdf.feature.tools.security.protectScreen
import com.paperloom.pdf.feature.tools.security.unlockScreen
import com.paperloom.pdf.feature.tools.security.watermarkScreen
import com.paperloom.pdf.feature.tools.toolConfigureScreen
import com.paperloom.pdf.feature.tools.toolPickerScreen
import com.paperloom.pdf.feature.tools.toolProcessingScreen
import com.paperloom.pdf.feature.tools.toolResultScreen
import com.paperloom.pdf.feature.viewer.navigateToViewer
import com.paperloom.pdf.feature.viewer.viewerScreen
import com.paperloom.pdf.premium.FeatureLockedSheet
import com.paperloom.pdf.engagement.PlayReviewOnResult
import com.paperloom.pdf.engagement.ToolInfoSheet
import com.paperloom.pdf.engagement.WhatsNewNotice
import com.paperloom.pdf.engagement.WhatsNewRoute
import com.paperloom.pdf.engagement.WhatsNewScreen
import com.paperloom.pdf.help.FeedbackRoute
import com.paperloom.pdf.help.FeedbackScreen
import com.paperloom.pdf.help.HelpRoute
import com.paperloom.pdf.help.HelpScreen
import com.paperloom.pdf.language.LanguageRoute
import com.paperloom.pdf.language.LanguageScreen
import com.paperloom.pdf.notifications.NotificationPermissionCard
import com.paperloom.pdf.settings.SettingsDestinations
import com.paperloom.pdf.settings.SettingsScreen
import com.paperloom.pdf.trash.TrashRoute
import com.paperloom.pdf.trash.TrashScreen
import com.paperloom.pdf.vault.VaultAccessRoute
import com.paperloom.pdf.vault.VaultAccessScreen
import kotlinx.coroutines.flow.StateFlow

/**
 * Hosts every destination. Home is the start destination.
 *
 * Each destination applies [contentPadding] itself instead of the NavHost padding everything:
 * the viewer draws edge to edge (behind the status bar, no bottom bar), and per-destination
 * padding keeps the screen sliding out from jumping when the viewer comes in.
 *
 * @param navController the app's single controller, created in `PaperloomApp`.
 * @param entitlement current Play ownership for gating.
 * @param onPurchase launches Play checkout from the paywall.
 * @param adConsent gates ads and exposes privacy options.
 * @param resultInterstitial shows an ad only during an explicit Result exit.
 * @param usageAnalytics records tool entry points and PDF-open requests.
 * @param homeNativeAdEnabled Remote Config's Home native-placement switch.
 * @param resultInterstitialEnabled Remote Config's Result interstitial switch.
 * @param resultBannerEnabled Remote Config's Result banner switch.
 * @param contentPadding the Scaffold's insets + bottom-bar padding, for the tab screens.
 * @param modifier applied to the NavHost.
 */
@Composable
fun PaperloomNavHost(
    navController: NavHostController,
    contentPadding: PaddingValues,
    entitlement: StateFlow<ProEntitlement>,
    onPurchase: suspend (ProOffer) -> AppResult<Unit>,
    adConsent: AdConsent,
    resultInterstitial: ResultInterstitial,
    usageAnalytics: UsageAnalytics,
    modifier: Modifier = Modifier,
    homeNativeAdEnabled: Boolean = true,
    searchBannerEnabled: Boolean = true,
    resultInterstitialEnabled: Boolean = true,
    resultBannerEnabled: Boolean = true,
    onBack: () -> Unit = { navController.popBackStack() },
    allowWhatsNew: Boolean = true,
) {
    val motion = PaperloomTheme.motion
    val padded = Modifier.padding(contentPadding)
    val openPdf: (PdfDocumentRef) -> Unit = { ref ->
        usageAnalytics.record(UsageEvent.PdfOpenRequested(OpenSource.Library))
        navController.navigateToViewer(ref)
    }
    val ownership by entitlement.collectAsStateWithLifecycle()
    val adStatus by adConsent.status.collectAsStateWithLifecycle()
    val activeEntry by navController.currentBackStackEntryAsState()
    val currentResultBannerEnabled by rememberUpdatedState(resultBannerEnabled)
    val currentInterstitialEnabled by rememberUpdatedState(resultInterstitialEnabled)
    val resultAd: @Composable () -> Unit = {
        val host = LocalActivity.current
        val destination = activeEntry?.destination
        val inSuccessfulResult = destination?.hasRoute(ToolResultRoute::class) == true ||
            destination?.hasRoute(PdfConversionResultRoute::class) == true
        if (currentResultBannerEnabled && host != null && inSuccessfulResult) {
            ConsentBannerAd(
                activity = host,
                consent = adConsent,
                placement = BannerPlacement.Result,
                unitId = BuildConfig.RESULT_BANNER_AD_ID,
                freeLoaded = ownership.hasLoaded && !ownership.isPro,
                isPlacementActive = {
                    val current = navController.currentDestination
                    val isResult = current?.hasRoute(ToolResultRoute::class) == true ||
                        current?.hasRoute(PdfConversionResultRoute::class) == true
                    currentResultBannerEnabled && isResult
                }
            )
        }
    }
    val currentSearchBannerEnabled by rememberUpdatedState(searchBannerEnabled)
    val searchAd: @Composable () -> Unit = {
        val host = LocalActivity.current
        val isSearch = activeEntry?.destination?.hasRoute(GlobalSearchRoute::class) == true
        if (currentSearchBannerEnabled && host != null && isSearch) {
            ConsentBannerAd(
                activity = host,
                consent = adConsent,
                placement = BannerPlacement.Search,
                unitId = BuildConfig.SEARCH_BANNER_AD_ID,
                freeLoaded = ownership.hasLoaded && !ownership.isPro,
                isPlacementActive = {
                    val current = navController.currentDestination
                    val isSearchActive = current?.hasRoute(GlobalSearchRoute::class) == true
                    currentSearchBannerEnabled && isSearchActive
                }
            )
        }
    }
    val onResult = activeEntry?.destination?.hasRoute(ToolResultRoute::class) == true
    val reviewResult = activeEntry?.takeIf {
        it.destination.hasRoute(ToolResultRoute::class) || it.destination.hasRoute(PdfConversionResultRoute::class)
    }?.id
    var toolInfoKey by rememberSaveable { mutableStateOf<String?>(null) }
    val onToolInfo: (ToolId) -> Unit = { toolInfoKey = it.key }
    val activity = LocalActivity.current
    var privacyError by rememberSaveable { mutableStateOf(false) }
    val freeLoaded = ownership.hasLoaded && !ownership.isPro
    val interstitialAvailable = resultInterstitialEnabled && BuildConfig.ADS_ENABLED &&
        BuildConfig.RESULT_INTERSTITIAL_AD_ID.isNotBlank()
    LaunchedEffect(onResult, freeLoaded, interstitialAvailable, activity) {
        val canPrepare = onResult && freeLoaded && interstitialAvailable
        if (canPrepare && activity != null && !adConsent.canServeAds) {
            // The interstitial can be the only enabled placement in a configured build.
            adConsent.prepare(activity) {
                currentInterstitialEnabled && navController.currentDestination?.hasRoute(ToolResultRoute::class) == true
            }
        }
    }
    LaunchedEffect(onResult, adStatus.ready, freeLoaded, interstitialAvailable) {
        if (onResult && freeLoaded && interstitialAvailable && adStatus.ready) {
            resultInterstitial.prepare()
        } else {
            resultInterstitial.invalidate()
        }
    }
    val exitResult: (() -> Unit) -> Unit = { exit ->
        val entry = navController.currentBackStackEntry
        val plan = entitlement.value
        val onStandardResult = entry?.destination?.hasRoute(ToolResultRoute::class) == true
        val allowed = currentInterstitialEnabled && plan.hasLoaded && !plan.isPro
        if (allowed && onStandardResult && activity != null) {
            resultInterstitial.exit(activity) {
                if (navController.currentBackStackEntry == entry) exit()
            }
        } else {
            exit()
        }
    }
    var locked by rememberSaveable(stateSaver = proToolRequestSaver) { mutableStateOf<ProToolRequest?>(null) }
    val canOpen: (ProToolRequest) -> Boolean = { request ->
        val registered = ToolRegistry[request.tool]
        val needsSheet = registered.isPro && (!entitlement.value.isPro || !registered.isAvailable)
        if (needsSheet) locked = request
        !needsSheet
    }
    val access: (ProToolRequest) -> Unit = { request ->
        usageAnalytics.record(UsageEvent.ToolTapped(request.tool))
        if (canOpen(request)) navController.resumeTool(request)
    }
    val start: ToolStart = { tool, files, options ->
        if (canOpen(ProToolRequest(tool, files, ProToolEntry.Configure))) {
            navController.navigateToToolProcessing(tool, files, options)
        }
    }
    val openTool: (ToolId) -> Unit = { tool -> access(ProToolRequest(tool, emptyList(), ProToolEntry.Start)) }
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
        // Default = tab crossfade. Stack screens added later pass screenEnter/screenExit etc. to
        // their own composable<Route>(enterTransition = â€¦) so pushes slide and tabs don't.
        enterTransition = { PaperloomTransitions.tabEnter(motion) },
        exitTransition = { PaperloomTransitions.tabExit(motion) },
        popEnterTransition = { PaperloomTransitions.tabEnter(motion) },
        popExitTransition = { PaperloomTransitions.tabExit(motion) }
    ) {
        composable<HomeRoute> {
            // "See all" / "Browse files" switch tabs with the usual tab back-stack rules.
            HomeScreen(
                onOpenFiles = { navController.navigateToTopLevel(TopLevelDestination.Files) },
                onOpenPdf = openPdf,
                modifier = padded,
                onOpenTool = openTool,
                onToolInfo = onToolInfo,
                onUpgrade = { navController.openProPaywall() },
                onOpenSearch = { navController.navigateToGlobalSearch() },
                notificationDisclaimer = { NotificationPermissionCard(inSettings = false) },
                nativeAd = {
                    if (homeNativeAdEnabled && BuildConfig.HOME_NATIVE_AD_ID.isNotBlank() && activity != null &&
                        activeEntry?.destination?.hasRoute(HomeRoute::class) == true
                    ) {
                        HomeNativeAd(
                            activity = activity,
                            consent = adConsent,
                            freeLoaded = ownership.hasLoaded && !ownership.isPro,
                            isHomeActive = { navController.currentDestination?.hasRoute(HomeRoute::class) == true }
                        )
                    }
                }
            )
            WhatsNewNotice(
                visibleOnHome = allowWhatsNew && activeEntry?.destination?.hasRoute(HomeRoute::class) == true,
                onTryTranslate = { openTool(ToolId.Translate) }
            )
        }
        composable<FilesRoute> {
            FilesScreen(
                onOpenPdf = openPdf,
                modifier = padded,
                onOpenAnnotate = { ref -> navController.navigateToAnnotate(ref) },
                onOpenFillSign = { ref -> navController.navigateToSign(ref) },
                onOpenVault = { ref ->
                    if (ownership.isPro) navController.navigate(VaultAccessRoute(ref.uri))
                    else navController.openProPaywall()
                },
                onOpenMerge = { refs -> access(ProToolRequest(ToolId.Merge, refs, ProToolEntry.Configure)) },
                onOpenSearch = { navController.navigateToGlobalSearch() },
                onOpenTrash = { navController.navigate(TrashRoute) }
            )
        }
        globalSearchScreen(
            motion = motion,
            onBack = { navController.popBackStack() },
            onOpenPdf = { ref, page -> navController.navigateToViewer(ref, page) },
            onOpenTool = openTool,
            searchAd = searchAd
        )
        composable<ToolsRoute> {
            ToolsHubRoute(onOpenTool = openTool, modifier = padded, onToolInfo = onToolInfo)
        }
        composable<VaultAccessRoute> { entry ->
            VaultAccessScreen(
                sourceUri = entry.toRoute<VaultAccessRoute>().sourceUri,
                canImport = ownership.isPro,
                onOpenPro = { navController.openProPaywall() },
                onBack = { navController.popBackStack() }
            )
        }
        composable<AppLockSettingsRoute> { AppLockSettingsScreen(onBack = { navController.popBackStack() }) }
        composable<LanguageRoute> { LanguageScreen(onBack = { navController.popBackStack() }) }
        composable<TrashRoute> { TrashScreen(onBack = { navController.popBackStack() }) }
        composable<HelpRoute> {
            HelpScreen(
                onBack = { navController.popBackStack() },
                onFeedback = { navController.navigate(FeedbackRoute) }
            )
        }
        composable<FeedbackRoute> { FeedbackScreen(onBack = { navController.popBackStack() }) }
        composable<WhatsNewRoute> {
            WhatsNewScreen(
                onBack = { navController.popBackStack() },
                onTryTranslate = { openTool(ToolId.Translate) }
            )
        }
        composable<SettingsRoute> {
            SettingsScreen(
                onAbout = { navController.navigate(SettingsAboutRoute) },
                onOpenVault = { navController.navigate(VaultAccessRoute()) },
                onOpenAppLock = { navController.navigate(AppLockSettingsRoute) },
                destinations = SettingsDestinations(
                    language = { navController.navigate(LanguageRoute) },
                    trash = { navController.navigate(TrashRoute) },
                    help = { navController.navigate(HelpRoute) },
                    feedback = { navController.navigate(FeedbackRoute) },
                    whatsNew = { navController.navigate(WhatsNewRoute) }
                ),
                onOpenPro = { navController.openProPaywall() },
                isPro = ownership.isPro,
                modifier = padded,
                onAdPrivacy = if (activity != null && adStatus.privacyOptionsRequired) {
                    {
                        resultInterstitial.invalidate()
                        adConsent.showPrivacyOptions(activity) { success -> privacyError = !success }
                    }
                } else {
                    null
                }
            ) {
                DebugMenuEntries(onNavigate = { route -> navController.navigate(route) })
            }
        }
        composable<SettingsAboutRoute> {
            PlaceholderScreen(
                R.string.settings_about,
                onBack = onBack,
                modifier = padded.consumeWindowInsets(contentPadding)
            ) { AboutScreen() }
        }
        // The viewer (P6.1), pushed on top of the tab that opened it; draws edge to edge. Its
        // Annotate button (P11.3) pushes Annotate with the open password's ToolSecretStore handle.
        viewerScreen(
            motion = motion,
            onBack = onBack,
            onAnnotate = { ref, passwordId ->
                usageAnalytics.record(UsageEvent.ToolTapped(ToolId.Annotate))
                navController.navigateToAnnotate(ref, passwordId)
            },
            onSign = { ref, passwordId ->
                usageAnalytics.record(UsageEvent.ToolTapped(ToolId.FillSign))
                navController.navigateToSign(ref, passwordId)
            },
            onOcr = { ref -> access(ProToolRequest(ToolId.Ocr, listOf(ref), ProToolEntry.Configure)) },
            onTranslateSelection = { id -> navController.navigate(TranslatePdfRoute(draftId = id)) },
            onHighlightSelection = { ref, effect ->
                navController.navigateToTextHighlight(
                    ref,
                    effect.passwordId,
                    effect.selection.pageIndex,
                    effect.selection.lines
                )
            },
            onMoreTool = { tool, ref -> access(ProToolRequest(tool, listOf(ref), ProToolEntry.Configure)) },
            onErrorShown = { usageAnalytics.record(UsageEvent.ErrorShown(it, UsageScreen.Viewer)) }
        )
        // Annotate (P11.3, feature:annotate): pushed, edge to edge, no bottom bar.
        annotateScreen(motion = motion, onClose = { navController.popBackStack() })
        // Fill & Sign (P12.1, feature:sign): pushed, edge to edge, no bottom bar.
        signScreen(motion = motion, onClose = { navController.popBackStack() })
        // Form fill (P12.3, feature:sign): pushed, edge to edge, no bottom bar.
        formFillScreen(motion = motion, onClose = { navController.popBackStack() })
        // Tool framework (P7.3â€“P7.7): pushed, edge to edge, no bottom bar.
        toolDestinations(navController, motion, access, start, exitResult, entitlement, resultAd)
        ocrScreen(motion = motion, onBack = { navController.popBackStack() }, onStart = start)
        proDestinations(navController, onPurchase, access, usageAnalytics)
        // Debug-only routes (component gallery); a no-op in release builds.
        debugDestinations(navController, motion, contentPadding)
    }
    if (reviewResult != null) PlayReviewOnResult(reviewResult)
    toolInfoKey?.let { ToolId.fromKey(it) }?.let { tool ->
        ToolInfoSheet(
            tool,
            onDismiss = { toolInfoKey = null },
            onOpen = {
                toolInfoKey = null
                openTool(tool)
            }
        )
    }
    if (privacyError) {
        val dismiss = { privacyError = false }
        val message = AppError.Unknown().toUiMessage().copy(primaryAction = null, secondaryAction = null)
        AppDialog(message, { dismiss() }, dismiss)
    }
    locked?.let { request ->
        val tool = ToolRegistry[request.tool]
        if (ownership.isPro && tool.isAvailable) {
            LaunchedEffect(request) {
                locked = null
                access(request)
            }
        } else {
            FeatureLockedSheet(
                tool = tool,
                isPro = ownership.isPro,
                onPlans = {
                    locked = null
                    navController.openProPaywall(request)
                },
                onDismiss = { locked = null }
            )
        }
    }
}

/**
 * The tool flow, chained: picker â†’ configure â†’ Processing â†’ Result.
 *
 * When a run finishes, the picker / configure / Processing entries are removed first
 * (`popToolFlow`), so âœ• or Back on the Result returns to where the tool was opened. "Continue with"
 * starts the next tool on top of the Result with its outputs: multi-select tools (Merge) open their
 * picker with the files preselected, the others go straight to configure.
 *
 * Configure step by `ToolId` ([openConfigure]): tools with their own screen open it (Phase 8 page
 * tools in `feature:tools-pages`: Merge (8A), Extract pages and Split (8B), Page organizer (8C);
 * Phase 9 tools in `feature:tools-security`: Compress, Protect, Unlock), all others the generic
 * one. Later phases add their feature's `navigateToâ€¦Tool` there the same way. Tools without files
 * (Phase 10) never reach configure: [openTool] opens their screen, and a finished run pops it with
 * `popCreateToolFlow`.
 */
private fun NavGraphBuilder.toolDestinations(
    navController: NavHostController,
    motion: PaperloomMotion,
    access: (ProToolRequest) -> Unit,
    start: ToolStart,
    exitResult: (() -> Unit) -> Unit,
    entitlement: StateFlow<ProEntitlement>,
    resultAd: @Composable () -> Unit
) {
    toolPickerScreen(
        motion = motion,
        onClose = { navController.popBackStack() },
        onFilesPicked = { tool, files -> access(ProToolRequest(tool, files, ProToolEntry.Configure)) }
    )
    pagesToolDestinations(navController, motion, start)
    securityToolDestinations(navController, motion, start)
    createToolDestinations(navController, motion, start)
    batchDestinations(navController, start)
    batchBDestinations(navController, start, entitlement)
    batchCDestinations(navController, start)
    pdfConversionScreens(motion, onBack = { navController.popBackStack() }, onStart = start, resultAd = resultAd)
    toolConfigureScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onChangeFiles = { tool, files -> navController.returnToToolPicker(tool, files) },
        onStart = { tool, files -> start(tool, files, ToolOptions.None) }
    )
    toolProcessingScreen(
        motion = motion,
        onFinished = { tool, inputs, outputs, options ->
            // Picker / generic configure first; a tool screen opened without the picker otherwise.
            if (!navController.popToolFlow() &&
                !navController.popPagesToolFlow() &&
                !navController.popSecurityToolFlow()
            ) {
                navController.popSpecialToolFlow(tool)
            }
            if (tool == ToolId.ExtractImages) {
                navController.navigateToPdfConversionResult(tool, outputs, ImageExportTarget.Gallery)
            } else if (tool == ToolId.PdfToImages || tool == ToolId.PdfToText) {
                val destination = (ToolOptions.decode(options) as? ToolOptions.PdfToImages)?.destination
                navController.navigateToPdfConversionResult(tool, outputs, destination ?: ImageExportTarget.Zip)
            } else {
                navController.navigateToToolResult(tool, inputs, outputs)
            }
        },
        onLeave = { navController.popBackStack() },
        onChangeFiles = { tool, files ->
            navController.popBackStack()
            // Tools without files (Phase 10) go back to their own screen, which is now on top.
            if (ToolRegistry[tool].minFiles > 0) navController.returnToToolPicker(tool, files)
        }
    )
    toolResultScreen(
        motion = motion,
        onClose = { exitResult { navController.popBackStack() } },
        onBackToHome = {
            exitResult {
                navController.popBackStack()
                navController.navigateToTopLevel(TopLevelDestination.Home)
            }
        },
        onNoOutputs = {
            if (navController.currentDestination?.hasRoute(ToolResultRoute::class) == true) {
                navController.popBackStack()
            }
        },
        onOpen = { ref -> navController.navigateToViewer(ref) },
        onContinueWith = { tool, files -> access(ProToolRequest(tool, files, ProToolEntry.Continue)) },
        resultAd = resultAd
    )
}

/**
 * The page tools' own configure screens (Phase 8, `feature:tools-pages`): Merge (P8.1), Extract
 * pages (P8.4), Split (P8.3) and the Page organizer (P8.2, whose Save is its Start). Start hands
 * the screen's `ToolOptions` to Processing; Merge's "Add files" replaces the flow with a fresh
 * picker that has the current files preselected in the current order. Back returns to the picker.
 */
private fun NavGraphBuilder.pagesToolDestinations(
    navController: NavHostController,
    motion: PaperloomMotion,
    start: ToolStart
) {
    mergeScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onAddFiles = { tool, files ->
            if (!navController.popToolFlow()) navController.popPagesToolFlow()
            navController.navigateToToolPicker(tool, files)
        },
        onStart = start
    )
    extractScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
    splitScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
    pageSizingScreen(motion = motion, onBack = { navController.popBackStack() }, onStart = start)
    documentEditScreen(motion = motion, onBack = { navController.popBackStack() }, onStart = start)
    organizeScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start,
        rememberScan = { onResult ->
            val scanner = rememberDocumentScanner(
                onPages = onResult,
                onCancelled = { onResult(emptyList()) },
                onUnavailable = { onResult(null) }
            )
            val launch: () -> Unit = { scanner.scan(pageLimit = 1) }
            launch
        }
    )
}

/**
 * The size & security tools' own configure screens (Phase 9, `feature:tools-security`): Compress
 * (P9.1), Protect (P9.2) and Unlock (P9.3). Start hands the screen's `ToolOptions` to Processing
 * (Protect / Unlock carry only a `ToolSecretStore` handle, ADR-010). Back returns to the picker.
 * Watermark (P12.4) and Page Numbers (P12.5) use the same module and Processing flow.
 */
private fun NavGraphBuilder.securityToolDestinations(
    navController: NavHostController,
    motion: PaperloomMotion,
    start: ToolStart
) {
    compressScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
    protectScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
    unlockScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
    watermarkScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
    pageNumbersScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
}

/**
 * The create & scan tools' screens (Phase 10, `feature:tools-create`): Images to PDF (P10.1),
 * Blank PDF (P10.2) and Scan (P10.3). They start Processing with no files and their `ToolOptions`
 * (picture URIs travel inside the options). Scan's E60 fallback replaces the Scan screen with
 * Images to PDF.
 */
private fun NavGraphBuilder.createToolDestinations(
    navController: NavHostController,
    motion: PaperloomMotion,
    start: ToolStart
) {
    imagesToPdfScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
    blankPdfScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start
    )
    scanScreen(
        motion = motion,
        onBack = { navController.popBackStack() },
        onStart = start,
        onOpenImagesToPdf = {
            navController.popBackStack()
            navController.navigateToCreateTool(ToolId.ImagesToPdf)
        },
        onOcrLocked = { navController.openProPaywall() }
    )
}

private fun NavHostController.popSpecialToolFlow(tool: ToolId) {
    val removed = popOcrFlow() || popPdfImagesFlow() || popBatchFlow(tool) ||
        popBatchBFlow(tool) || popBatchCFlow(tool)
    if (!removed) popCreateToolFlow()
}

/**
 * Opens [tool] from Home, the Create sheet or the Tools hub: tools without files (Phase 10) go
 * straight to their screen, every other tool to the file picker. Fill & Sign (P12.1) opens its
 * signature screen without a file for now; P12.2 (placement) will send it through the picker.
 * Since P12.2 it does: Fill & Sign takes one file, so it reaches the picker like Annotate.
 */
internal fun NavHostController.openTool(tool: ToolId) {
    if (tool == ToolId.TextToPdf) {
        navigate(TextPdfRoute)
        return
    }
    if (ToolRegistry[tool].minFiles > 0 || !navigateToCreateTool(tool)) {
        navigateToToolPicker(tool)
    }
}

/**
 * Opens [tool]'s configure step: its own screen if a tool feature has one, else the generic one.
 * Annotate (P11.3) isn't a run-and-save tool: the picked file opens in its editor, which replaces
 * the picker so âœ• goes back to where the tool was opened. Fill & Sign (P12.1, e.g. Result's
 * "Continue with") opens its signature screen; the file is used once placement exists (P12.2).
 * P12.2: Fill & Sign opens with the picked file for placement, replacing the picker like Annotate.
 * P12.3: Form fill opens with the picked file the same way.
 */
internal fun NavHostController.openConfigure(tool: ToolId, files: List<PdfDocumentRef>) {
    val first = files.firstOrNull()
    if (navigateToBatchB(tool, first) || navigateToBatchC(tool, files)) return
    if (tool == ToolId.Annotate && first != null) {
        popToolFlow()
        navigateToAnnotate(first)
    } else if (tool == ToolId.FillSign && first != null) {
        popToolFlow()
        navigateToSign(first)
    } else if (tool == ToolId.FillSign) {
        navigateToSign()
    } else if (tool == ToolId.FormFill && first != null) {
        popToolFlow()
        navigateToFormFill(first)
    } else if (tool == ToolId.CleanUp && first != null) {
        navigate(CleanPdfRoute(first.uri))
    } else if (tool == ToolId.Translate && first != null) {
        navigate(TranslatePdfRoute(first.uri))
    } else if (tool == ToolId.PdfToImages && first != null) {
        navigateToPdfImages(first)
    } else if (tool == ToolId.Ocr && first != null) {
        navigateToOcr(first)
    } else if (!navigateToPagesTool(tool, files) && !navigateToSecurityTool(tool, files)) {
        navigateToToolConfigure(tool, files)
    }
}

/**
 * Switches to [destination] following the tab back-stack rules above. Re-selecting the current
 * tab does nothing (`launchSingleTop`).
 */
fun NavHostController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        // Pop to the graph's start so tabs don't pile up; save the popped tab's state.
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/** True if this destination belongs to [tab] (checks nested destinations too). */
fun NavDestination?.isInTab(tab: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(tab.route::class) } == true

/**
 * Hosts the Settings detail header and injected destination content.
 *
 * @param titleRes destination title.
 * @param onBack returns to Settings.
 * @param modifier positions the destination inside the navigation shell.
 * @param extra detail content below the header.
 */
@Composable
private fun PlaceholderScreen(
    titleRes: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    extra: @Composable () -> Unit
) {
    Column(modifier = modifier.fillMaxSize().background(PaperloomTheme.colors.background)) {
        AppTopBar(title = stringResource(titleRes), onBack = onBack)
        extra()
    }
}
