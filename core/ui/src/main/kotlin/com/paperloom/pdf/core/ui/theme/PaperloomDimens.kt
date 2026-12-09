/**
 * Size tokens: spacing, corner radii, elevation and touch targets (`core:ui`, P3.1, ADR-009).
 *
 * Read through `PaperloomTheme.spacing` / `.radii` / `.elevation`. These don't change between
 * light and dark, so they're plain objects rather than CompositionLocals.
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Spacing scale 4/8/12/16/24/32 dp (paddings, gaps). */
object PaperloomSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp

    /** Side margin of every screen. */
    val screenHorizontal = md

    /** Smallest touch target allowed for anything clickable (accessibility, CLAUDE.md). */
    val minTouchTarget = 48.dp
}

/**
 * Fixed component sizes (icons, buttons, thumbnails, rings), so components never hard-code dp
 * values (P3.2). Read through `PaperloomTheme.sizes`.
 */
object PaperloomSizes {
    /** Large glass app mark on the startup splash. */
    val startupMark = 120.dp

    /** Artwork block below the first-run header. */
    val welcomeArtwork = 280.dp

    /** Folder artwork above the access rationale. */
    val filesAccessArtwork = 170.dp

    /** Width of the selected onboarding indicator. */
    val welcomeIndicator = 26.dp

    /** Small inline icon, e.g. a check mark inside a chip. */
    val iconSm = 18.dp

    /** Standard icon (toolbar, list rows). */
    val icon = 24.dp

    /** Large illustrative icon in empty and error states. */
    val iconXl = 56.dp

    /** Round backdrop behind [iconXl] in `EmptyView` and `ErrorView`. */
    val illustration = 104.dp

    /** Icon square on a tool tile (canvas `Tools`: 50 dp). */
    val toolIconContainer = 50.dp

    /** Height of primary and secondary buttons (above the 48 dp minimum touch target). */
    val buttonHeight = 52.dp

    /** Height of the big bottom call-to-action on tool screens and the paywall (canvas: 58 dp). */
    val ctaHeight = 58.dp

    /** Spinner shown inside a loading button. */
    val buttonSpinner = 20.dp

    /** Stroke of small spinners. */
    val spinnerStroke = 2.dp

    /** Border width for outlined buttons, chips and selected cards. */
    val border = 1.dp

    /** Border width of a selected option card, thicker so selection reads at a glance. */
    val borderSelected = 2.dp

    /** Default diameter of `ProgressRing`. */
    val progressRing = 120.dp

    /** Stroke of `ProgressRing`. */
    val progressRingStroke = 10.dp

    /** Page thumbnail in a `FileRow` (portrait, A4-ish; canvas 40 × 50). */
    val rowThumbnailWidth = 40.dp
    val rowThumbnailHeight = 50.dp

    /** Larger page thumbnail in a sheet header (canvas `Files` actions sheet: 46 × 58, P5.2). */
    val sheetThumbnailWidth = 46.dp
    val sheetThumbnailHeight = 58.dp

    /** Height of one text line placeholder in `SkeletonLoader`. */
    val skeletonLine = 14.dp

    /** Width of the grab handle at the top of bottom sheets (canvas: 40 × 5). */
    val sheetHandleWidth = 40.dp
    val sheetHandleHeight = 5.dp

    // --- Added in P4K.1 from the canvas (`Main`, `Files`, `Tools`, `Settings`). ---

    /** Gradient square of a Home quick action. */
    val quickActionTile = 62.dp

    /** Square of a quick action inside a bottom sheet (Share, Favourite, Rename, Delete). */
    val sheetActionTile = 72.dp

    /** Gradient icon square at the start of a settings row. */
    val settingsIcon = 32.dp

    /** Icon inside [settingsIcon]. */
    val settingsIconGlyph = 17.dp

    /** Selected-tab pill in the bottom bar. */
    val navPillWidth = 56.dp
    val navPillHeight = 30.dp

    /** Bottom bar height above the system navigation inset. */
    val bottomBarHeight = 66.dp

    /** The gradient "create" button above the bottom bar. */
    val fab = 60.dp

    /** Height of the "Continue reading" hero card on Home. */
    val heroCardHeight = 172.dp

    /** Blur radius behind the Home Create PDF sheet on Android 12 and later. */
    val homeCreateBlur = 5.dp

    /** Height of a settings row or a sheet action row. */
    val listRowHeight = 56.dp

    /** Height of filter chips and small pill buttons. */
    val chipHeight = 36.dp

    /** Height of the rounded search field. */
    val searchFieldHeight = 50.dp

    // --- Added in P4K.3. ---

    /** Rounded-square selection box in multi-select rows (canvas `MultiSelect`). */
    val checkbox = 22.dp

    /** Gradient folder icon in folder rows (canvas `FolderDetail`). */
    val folderIcon = 44.dp

    /** The two decorative pages on the "Continue reading" card. */
    val heroPageWidth = 78.dp
    val heroPageHeight = 104.dp

    /** Height of the progress track on the "Continue reading" card. */
    val heroProgressHeight = 4.dp

    /** Height of the "text lines" drawn on placeholder pages. */
    val pageLineHeight = 3.dp

    // --- Added in P4K.4. ---

    /** Height of an action row in sheets (canvas `Files` sheet: 50). */
    val actionRowHeight = 50.dp

    /** Height of the soft colour glow behind a tool screen's title (canvas `Merge`, `Compress`). */
    val toolGlowHeight = 240.dp

    /** Height of the selected-file card on tool screens (canvas `Compress`). */
    val selectedFileCardHeight = 76.dp

    /** Vertical section bar beside a Tools hub section title. */
    val sectionBarWidth = 6.dp
    val sectionBarHeight = 16.dp

    // --- Added in P5.4 (Home, canvas `Main`). ---

    /** The gradient app-logo tile beside Home's greeting. */
    val headerLogo = 40.dp

    /** Coloured dot inside a Home "popular tool" chip. */
    val chipDot = 8.dp

    /** Size of the soft violet glow in Home's top-right corner. */
    val homeGlow = 320.dp

    // --- Added in P7.2 (Tools hub, canvas `Tools`). ---

    /** Size of the soft sky-blue glow behind the Tools hub title. */
    val toolsHubGlow = 340.dp

    /** How far the Tools hub glow is pushed left, off the screen edge (canvas: left −80 → centred off-corner). */
    val toolsHubGlowOffsetX = 100.dp

    /** How far the Tools hub glow is pushed up, off the screen edge (canvas: top −140). */
    val toolsHubGlowOffsetY = 120.dp

    // --- Added in P6.1 (Viewer, canvas `Viewer`). ---

    /** Height of the viewer's translucent top bar (without the status bar). */
    val viewerTopBar = 60.dp

    /** Height of the viewer's floating tool dock. */
    val viewerDock = 72.dp

    /** Icon pill inside a dock item (the Annotate item fills it with the brand gradient). */
    val viewerDockPillWidth = 46.dp
    val viewerDockPillHeight = 34.dp

    /** Height of the "1 / 3" page pill and of the fast-scroll "Page 1" bubble. */
    val pageIndicatorHeight = 34.dp

    /** The fast-scroll thumb on the viewer's right edge (the touch area is wider, 48 dp). */
    val fastScrollThumbWidth = 6.dp
    val fastScrollThumbHeight = 64.dp

    // --- Added in P6.3 (password dialog, canvas `Password`). ---

    /** Gradient lock tile at the top of the password dialog, and the lock icon inside it. */
    val passwordBadge = 64.dp
    val passwordBadgeIcon = 30.dp

    // --- Added in P6.4 (Thumbnails, canvas `Thumbnails`). ---

    /** Height of the "Organize" gradient pill in the thumbnails top bar. */
    val thumbnailsOrganizePillHeight = 38.dp

    /** Horizontal padding inside the organize pill. */
    val thumbnailsOrganizePillHorizontalPadding = 18.dp

    /** Current page outline width in thumbnails grid. */
    val thumbnailsCurrentBorder = 2.5f.dp

    /** Offset of the current page outline from the thumbnail sheet. */
    val thumbnailsCurrentOffset = 3.dp

    // --- Added in P6.5 (search, canvas `ViewerSearch`). ---

    /** Tallest the results list in the search sheet grows before it scrolls (about four rows). */
    val searchResultsMaxHeight = 260.dp

    /** Outline of the current match's highlight on the page. */
    val searchCurrentOutline = 1.5f.dp

    // --- Added in P7.3 / P7.4 (tool framework, canvas `FilePicker`, `Merge`, `Compress`). ---

    /** Round order badge ("1", "2", …) or empty ring at the end of a file-picker row. */
    val pickerOrderBadge = 26.dp

    /** Height of a file-picker row (canvas `FilePicker`: 70). */
    val pickerRowHeight = 70.dp

    // --- Added in P7.5 (Processing, canvas `Processing`). ---

    /** The big progress ring on the Processing screen (canvas: 240). */
    val processingRing = 220.dp

    /** Done / current / pending marker in the Processing step list (canvas: 20). */
    val processingStepMarker = 20.dp

    /** Icon tile of the Processing tip card (canvas: 36). */
    val processingTipIcon = 36.dp

    // --- Added in P7.6 (Result, canvas `Result`). ---

    /** Height of the soft success glow behind the top of the Result screen (canvas: 360). */
    val resultGlowHeight = 360.dp

    /** Round green success badge with the tick (canvas: 84). */
    val resultSuccessBadge = 84.dp

    /** Tick inside the success badge (canvas: 40). */
    val resultSuccessIcon = 40.dp

    /** Pale halo ring around the success badge (canvas: 10). */
    val resultSuccessHalo = 10.dp

    /** Gradient icon square inside a "Continue with" chip (canvas: 28). */
    val resultContinueIcon = 28.dp

    // --- Added in P8.1 (Merge, canvas `Merge`). ---

    /** Minimum height of a file card in the Merge list (canvas: 82). */
    val mergeRowHeight = 82.dp

    /** Number badge on a Merge file's thumbnail (canvas: 22). */
    val mergeOrderBadge = 22.dp

    // --- Added in session 8B (Extract P8.4, Split P8.3; canvas `Extract`, `Split`). ---

    /** Check circle on a selectable page tile (canvas `Extract`: 18). */
    val pageTileCheck = 18.dp

    /** Check mark inside [pageTileCheck] (canvas: 10). */
    val pageTileCheckGlyph = 10.dp

    /** Split mode tile in the 2 × 2 grid (canvas `Split`: 64). */
    val splitModeTileHeight = 64.dp

    /** Page in Split's preview strip (canvas draws 19 × 26; larger so the real page reads). */
    val splitStripPageWidth = 34.dp

    /** Height of a page in Split's preview strip. */
    val splitStripPageHeight = 46.dp

    /** The gradient cut mark between two parts in the strip (canvas: 3 × 38). */
    val splitCutMarkWidth = 3.dp

    /** Height of the cut mark. */
    val splitCutMarkHeight = 38.dp

    /** Coloured part marker in a Split range row (canvas: 10). */
    val splitRangeDot = 10.dp

    /** From / to page boxes in a Split range row (canvas: 34 × 32). */
    val splitRangeBoxWidth = 34.dp

    /** Height of the from / to page boxes. */
    val splitRangeBoxHeight = 32.dp

    // --- Added in session 8C (Page organizer P8.2, canvas `Organize`). ---

    /** The organizer's Save pill in the title row (canvas: 38). */
    val organizeSaveHeight = 38.dp

    /** Horizontal padding inside the Save pill (canvas: 18). */
    val organizeSavePadding = 18.dp

    /** The selection bar under the title (canvas: 48). */
    val organizeSelectionBarHeight = 48.dp

    /** A quick chip inside the selection bar (canvas: 34; the touch target is still 48). */
    val organizeChipHeight = 34.dp

    /** The floating action dock at the bottom (canvas: 76). */
    val organizeDockHeight = 76.dp

    /** Page icon in a dock action (canvas: 22). */
    val organizeDockIcon = 22.dp

    // Phase 9 (size & security tools, canvas Compress / Protect / Unlock)

    /** Width of `OptionCard`'s value placeholder while it loads ("~8.4 MB"). */
    val optionValueWidth = 56.dp

    /** Height of one segment of Protect's password strength meter (canvas: 5). */
    val strengthBarHeight = 5.dp

    /** Leading icon of `NoticeCard` (canvas: 18–22). */
    val noticeIcon = 20.dp

    // Phase 10 (create & scan tools, canvas ImagesToPdf / CreateSheet / Scan)

    /** A picture tile in Images to PDF's grid (canvas: 128 tall). */
    val imageTileHeight = 128.dp

    /** The order badge on a picture tile (canvas: 24). */
    val imageTileBadge = 24.dp

    /** The ✕ on a picture tile (canvas: 28; the touch target is still 48). */
    val imageTileRemove = 28.dp

    /** Maximum height of the Crop tool's upright page preview. */
    val cropPreviewHeight = 260.dp

    /** A corner handle of the crop frame (drawn size). */
    val cropHandle = 16.dp

    /** How far from a crop corner a touch still grabs it. */
    val cropHandleTouch = 40.dp

    /** Page thumbnail in Scan review's strip (canvas: 42 × 54). */
    val scanThumbWidth = 42.dp

    /** Height of Scan review's page thumbnails. */
    val scanThumbHeight = 54.dp

    /** Filter preview square in Scan review (canvas: 54 tall). */
    val scanFilterPreview = 54.dp

    /** A row of the Create sheet (canvas: 66). */
    val createRowHeight = 66.dp

    /** Gradient icon square of a Create sheet row (canvas: 44). */
    val createRowIcon = 44.dp

    // --- Annotate (P11.3, canvas `Annotate`) ---

    /** A colour dot in the Annotate toolbar (canvas: 30; the touch target is still 48). */
    val annotateSwatch = 30.dp

    /** White gap between the selected colour dot and its ring (canvas: 3). */
    val annotateSwatchGap = 3.dp

    /** Ring around the selected colour dot (canvas: 2, outside the 3 dp gap). */
    val annotateSwatchRing = 2.dp

    /** A tool button in the Annotate toolbar (canvas: 46; the touch target is still 48). */
    val annotateToolButton = 46.dp

    /** Icon inside an Annotate tool button (canvas: 22). */
    val annotateToolIcon = 22.dp

    /** Radius of the eraser under the finger, on screen (about a fingertip). */
    val annotateEraserRadius = 14.dp

    // --- Annotate objects (P11.4, canvas `Annotate`) ---

    /** A resize handle at a selection corner (canvas: 12; touched within the 48 dp slop). */
    val annotateHandle = 12.dp

    /** Line of the dashed selection box and the handles' ring (canvas: 1.5 / 2). */
    val annotateSelectionStroke = 1.5.dp

    /** Dash and gap length of the selection box. */
    val annotateSelectionDash = 4.dp

    // --- Annotate save flow (P11.6, canvas `Annotate`, `DiscardDialog`) ---

    /** Height of the Save pill in Annotate's top bar (canvas: 38; the touch target is still 48). */
    val annotateSavePill = 38.dp

    /** The coral "unsaved changes" dot on the Save pill (canvas: 10). */
    val annotateSaveDot = 10.dp

    /** White ring around the unsaved dot (canvas: 2). */
    val annotateSaveDotRing = 2.dp

    /** Gradient icon tile of the "Save your changes?" dialog (canvas: 56). */
    val saveChangesIcon = 56.dp

    /** Smallest height of the multi-line field in `TextEntryDialog` (about four lines). */
    val textEntryMinHeight = 96.dp

    // --- Signature pad (P12.1, canvas `Sign`) ---

    /** Height of the drawing pad (canvas: 170). */
    val signaturePadHeight = 170.dp

    /** Height of a saved-signature tile and side of the Add tile (canvas: 70). */
    val signatureTile = 70.dp

    /** Width of a saved-signature tile (canvas: the default tile fills the row, about 120 on a phone). */
    val signatureTileWidth = 120.dp

    /** An ink dot on the pad (canvas: 26; the touch target is still 48). */
    val signatureInkDot = 26.dp

    /** The check badge on the default signature's tile (canvas: 18). */
    val signatureBadge = 18.dp

    /** Thinnest pen line, drawn when the finger moves fast. */
    val signaturePenMin = 1.6.dp

    /** Thickest pen line, drawn when the finger moves slowly (canvas stroke: 3.2 at writing speed). */
    val signaturePenMax = 4.4.dp

    /** The dotted "sign above" line (canvas: 1.5). */
    val signatureBaseline = 1.5.dp

    // --- Signature placement (P12.2, canvas `SignPlacement`) ---

    /** The red remove button on a placed signature's corner (canvas: 28; touch target still 48). */
    val signatureRemove = 28.dp

    /** The ink dot on the placement dock's Signatures button (canvas: 14). */
    val signatureDockDot = 14.dp

    // --- Form fill (P12.3, canvas `FormFill`) ---

    /** The glow ring around the focused field on the page (canvas: 4). */
    val formFocusGlow = 4.dp

    /** Corner radius of a field box on the page (canvas: 7; the page is shown smaller, so a little less). */
    val formFieldCorner = 3.dp

    // --- Watermark (P12.4, canvas `Watermark`) ---

    /** Height of the live-preview page at the top of the Watermark screen (canvas: 266). */
    val watermarkPreviewHeight = 266.dp

    /** Maximum width of one of the side-by-side pages in the Page Numbers preview (P12.5). */
    val pageNumbersPreviewWidth = 132.dp

    /** Height of the swipeable Page Numbers spreads (P12.5). */
    val pageNumbersPreviewHeight = 176.dp

    /** A dot of the Watermark position grid (the cell around it is still a 48 dp target). */
    val watermarkPositionDot = 12.dp
}

/**
 * Corner radii. Scale 8/12/16/28 dp from P3.1, plus the named radii the canvas uses (P4K.1).
 */
object PaperloomRadii {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp

    /** Bottom sheets and dialogs (canvas: 28). */
    val xl = 28.dp

    /** Glass tile radius on the startup splash. */
    val startupMark = 36.dp

    /** Outlined icon buttons (canvas: 14). */
    val iconButton = 14.dp

    /** Big call-to-action buttons (canvas: 18–19). */
    val button = 18.dp

    /** Quick-action and tool tiles, small cards (canvas: 20). */
    val tile = 20.dp

    /** List cards and grouped containers (canvas: 22). */
    val card = 22.dp

    /** Hero and promo cards (canvas: 24–26). */
    val hero = 26.dp

    /** Fully rounded ends: chips, pills, badges. */
    val pill = RoundedCornerShape(percent = 50)

    /** Material shapes built from the radii, so stock M3 widgets use the same corners. */
    val materialShapes = Shapes(
        extraSmall = RoundedCornerShape(sm),
        small = RoundedCornerShape(sm),
        medium = RoundedCornerShape(md),
        large = RoundedCornerShape(lg),
        extraLarge = RoundedCornerShape(xl)
    )
}

/** Elevation levels for cards, sheets and floating buttons. */
object PaperloomElevation {
    val none = 0.dp
    val card = 1.dp
    val raised = 3.dp
    val floating = 6.dp
    val modal = 8.dp
}
