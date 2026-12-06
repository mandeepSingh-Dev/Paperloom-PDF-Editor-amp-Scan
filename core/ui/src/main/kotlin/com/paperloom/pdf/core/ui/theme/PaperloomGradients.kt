/**
 * Gradient tokens (`core:ui`, design system, P3.1, ADR-009; matched to the canvas in P4K.1).
 *
 * Read through `PaperloomTheme.gradients`. Linear brushes are created lazily from colour pairs so
 * one token works at any size; [PaperloomGradients.meshHero] is the colour set for
 * `AnimatedMeshGradient` (first colour = base fill).
 */
package com.paperloom.pdf.core.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Tool groups, as the canvas Tools hub (`Tools`) sections them. Each group has its own section
 * bar, tile tint and icon ink ([PaperloomGradients.tintFor]) and its own gradient
 * ([PaperloomGradients.forCategory]).
 *
 * Mapping for the tool registry (P7.1), from the canvas:
 * - [Organize]: Organize pages, Rotate, Crop, Resize, N-up, Insert pages.
 * - [MergeSplit]: Merge, Split, Extract pages, Odd/even.
 * - [SecurityOptimize]: Protect, Unlock, Compress, Digital ID, Permissions, Grayscale, Clean up.
 * - [CreateConvert]: Scan, OCR, Images to PDF, Text to PDF, PDF to images/text, Translate, Watermark.
 * - [Edit]: Annotate, Fill & sign, Form fill, Page numbers, Header & footer, Bates, Add link,
 *   Metadata, Bookmarks. (The canvas shows an "Edit" filter chip but no Edit section; its
 *   colours are an assumption: emerald, also used for "App lock" in `Settings`.)
 *
 * Since P7.1 the source of truth for which tool is in which group is `ToolRegistry` (core:model),
 * whose `ToolGroup` maps 1:1 to this enum through `ToolGroup.category` (`core:ui/tool/ToolUi.kt`).
 * The registry also puts Word count and Document info in [Edit].
 */
enum class ToolCategory { Organize, MergeSplit, SecurityOptimize, CreateConvert, Edit }

/** The four Home quick actions (`Main`), each with its own tile gradient. */
enum class QuickAction { Scan, Images, Merge, Compress }

/**
 * A two-colour gradient, drawn top-left → bottom-right.
 *
 * @property start colour at the top-left.
 * @property end colour at the bottom-right.
 */
@Immutable
data class GradientPair(val start: Color, val end: Color) {
    /** Diagonal brush across whatever area it fills. */
    fun linear(): Brush = Brush.linearGradient(listOf(start, end))

    /** Left-to-right brush, for buttons and progress bars. */
    fun horizontal(): Brush = Brush.horizontalGradient(listOf(start, end))

    /** Top-to-bottom brush, for thin vertical section bars. */
    fun vertical(): Brush = Brush.verticalGradient(listOf(start, end))
}

/**
 * Light tile and icon colours of one tool group (canvas `Tools`: pale tile, saturated icon).
 *
 * @property container pale gradient behind a tool icon.
 * @property ink icon colour on [container].
 */
@Immutable
data class CategoryTint(val container: GradientPair, val ink: Color)

/**
 * All gradients of one theme.
 *
 * @property brand primary buttons, selected states, bottom-bar pill (indigo → violet; kept
 *   saturated in dark mode, as on the canvas).
 * @property brandVivid three-stop brand gradient for the app mark and the create button
 *   (indigo → violet → coral).
 * @property indigo calmer single-hue gradient (indigo → light indigo).
 * @property accent coral gradient for attention moments.
 * @property pro amber → coral, for PRO badges and the "Upgrade" pill.
 * @property categories one gradient per [ToolCategory]: section bars and solid tool tiles.
 * @property categoryTints pale tile + ink per [ToolCategory] (Tools hub grid).
 * @property quickActions one gradient per [QuickAction].
 * @property folder amber gradient of folder icons (canvas `FolderDetail`).
 * @property neutral slate gradient for quiet settings icons (vault, licences; canvas `Settings`).
 * @property meshHero colours for `AnimatedMeshGradient`; the first is the base fill
 *   (hero cards, paywall, success).
 * @property success emerald gradient of the Result screen's tick badge and "68% smaller" pill
 *   (P7.6, canvas `Result`). Has a default so older constructions keep compiling.
 * @property successGlow translucent blobs (emerald, indigo, coral) of the Result screen's soft
 *   top glow, drawn by `AnimatedMeshGradient` over the screen background (P7.6).
 */
@Immutable
data class PaperloomGradients(
    val brand: GradientPair,
    val brandVivid: List<Color>,
    val indigo: GradientPair,
    val accent: GradientPair,
    val pro: GradientPair,
    val categories: Map<ToolCategory, GradientPair>,
    val categoryTints: Map<ToolCategory, CategoryTint>,
    val quickActions: Map<QuickAction, GradientPair>,
    val folder: GradientPair,
    val neutral: GradientPair,
    val meshHero: List<Color>,
    val success: GradientPair = successGradient,
    val successGlow: List<Color> = successGlowColors
) {
    /** Emerald-to-sky selection and action fill from the Page Numbers canvas (P12.5). */
    val pageNumbers: GradientPair get() = pageNumbersGradient

    /** Deep indigo, magenta, violet and sky mesh on Splash and Onboarding. */
    val startupMesh: List<Color> get() = startupMeshColors

    /** Sky-to-indigo action on the Files access rationale. */
    val filesAccess: GradientPair get() = filesAccessGradient

    /** Soft blue and indigo glow over the themed rationale background. */
    val filesAccessGlow: List<Color>
        get() = filesAccessGlowColors

    /** Whole-layer opacity keeps the rationale glow behind readable text. */
    val filesAccessGlowOpacity: Float get() = 0.25f

    /** Lavender-to-pink loading accent from the Splash canvas. */
    val startupProgress: GradientPair get() = startupProgressGradient

    /** Gradient for a tool group; falls back to [brand] if a group has none. */
    fun forCategory(category: ToolCategory): GradientPair = categories[category] ?: brand

    /** Pale tile + ink for a tool group; falls back to the Organize tint. */
    fun tintFor(category: ToolCategory): CategoryTint =
        categoryTints[category] ?: categoryTints.getValue(ToolCategory.Organize)

    /** Gradient for a Home quick action; falls back to [brand]. */
    fun forQuickAction(action: QuickAction): GradientPair = quickActions[action] ?: brand

    /** [brandVivid] as a diagonal brush. */
    fun brandVividLinear(): Brush = Brush.linearGradient(brandVivid)
}

// Section bars on the canvas `Tools` screen.
private val categoryGradients = mapOf(
    ToolCategory.Organize to GradientPair(BrandPalette.IndigoBright, BrandPalette.Purple),
    ToolCategory.MergeSplit to GradientPair(BrandPalette.Purple, BrandPalette.Magenta),
    ToolCategory.SecurityOptimize to GradientPair(BrandPalette.OrangeSoft, BrandPalette.Coral),
    ToolCategory.CreateConvert to GradientPair(BrandPalette.Sky, BrandPalette.Blue),
    ToolCategory.Edit to GradientPair(BrandPalette.Emerald, BrandPalette.Teal)
)

private val lightTints = mapOf(
    ToolCategory.Organize to CategoryTint(GradientPair(Color(0xFFEEF2FF), Color(0xFFF5F3FF)), BrandPalette.IndigoDark),
    ToolCategory.MergeSplit to CategoryTint(GradientPair(Color(0xFFFDF4FF), Color(0xFFFDF2F8)), Color(0xFFA21CAF)),
    ToolCategory.SecurityOptimize to CategoryTint(
        GradientPair(Color(0xFFFFF7ED), Color(0xFFFFF1F2)),
        Color(0xFFC2410C)
    ),
    ToolCategory.CreateConvert to CategoryTint(GradientPair(Color(0xFFF0F9FF), Color(0xFFEFF6FF)), Color(0xFF1D4ED8)),
    ToolCategory.Edit to CategoryTint(GradientPair(Color(0xFFECFDF5), Color(0xFFF0FDFA)), Color(0xFF047857))
)

// The canvas has no dark Tools hub; these keep the same hue as deep tiles with light ink, so
// icons stay at least 4.5:1 against the tile.
private val darkTints = mapOf(
    ToolCategory.Organize to CategoryTint(GradientPair(Color(0xFF1E1B4B), Color(0xFF2E1065)), Color(0xFFA5B4FC)),
    ToolCategory.MergeSplit to CategoryTint(GradientPair(Color(0xFF3B0764), Color(0xFF500724)), Color(0xFFF0ABFC)),
    ToolCategory.SecurityOptimize to CategoryTint(
        GradientPair(Color(0xFF431407), Color(0xFF4C0519)),
        Color(0xFFFDBA74)
    ),
    ToolCategory.CreateConvert to CategoryTint(GradientPair(Color(0xFF082F49), Color(0xFF172554)), Color(0xFF93C5FD)),
    ToolCategory.Edit to CategoryTint(GradientPair(Color(0xFF022C22), Color(0xFF042F2E)), Color(0xFF6EE7B7))
)

// Home quick actions on the canvas `Main` screen.
private val quickActionGradients = mapOf(
    QuickAction.Scan to GradientPair(BrandPalette.IndigoBright, BrandPalette.IndigoDark),
    QuickAction.Images to GradientPair(BrandPalette.Sky, BrandPalette.Blue),
    QuickAction.Merge to GradientPair(BrandPalette.Purple, BrandPalette.Magenta),
    QuickAction.Compress to GradientPair(BrandPalette.OrangeSoft, BrandPalette.Coral)
)

private val brandGradient = GradientPair(BrandPalette.Indigo, BrandPalette.Violet)
private val brandVividStops = listOf(BrandPalette.Indigo, BrandPalette.Violet, BrandPalette.Coral)
private val proGradient = GradientPair(BrandPalette.Amber, BrandPalette.Coral)
private val folderGradient = GradientPair(Color(0xFFFDE68A), BrandPalette.Amber)
private val neutralGradient = GradientPair(Color(0xFF64748B), Color(0xFF334155))

// Canvas "Continue reading" hero: deep indigo base with indigo, coral, purple and sky blobs.
private val meshHeroColors = listOf(
    BrandPalette.HeroBase,
    BrandPalette.IndigoBright,
    BrandPalette.Coral,
    BrandPalette.Purple,
    BrandPalette.SkyDeep
)

private val pageNumbersGradient = GradientPair(BrandPalette.EmeraldDeep, BrandPalette.SkyDeep)

private val startupMeshColors = listOf(
    Color(0xFF0B0A1F), BrandPalette.Indigo, BrandPalette.Magenta, BrandPalette.Violet, BrandPalette.SkyDeep
)
private val filesAccessGradient = GradientPair(BrandPalette.SkyDeep, BrandPalette.Indigo)
private val filesAccessGlowColors = listOf(
    Color.Transparent, BrandPalette.SkyDeep, BrandPalette.IndigoBright
)
private val startupProgressGradient = GradientPair(Color(0xFFA5B4FC), Color(0xFFF9A8D4))

// Canvas `Result` (P7.6): the tick badge, and the three soft radial glows behind the top
// (emerald 22 %, indigo 14 %, coral 12 % opacity on the canvas).
private val successGradient = GradientPair(BrandPalette.EmeraldLight, BrandPalette.EmeraldDeep)
private val successGlowColors = listOf(
    BrandPalette.Emerald.copy(alpha = 0.22f),
    BrandPalette.IndigoBright.copy(alpha = 0.14f),
    BrandPalette.Coral.copy(alpha = 0.12f)
)

/** Light theme gradients. */
val LightPaperloomGradients = PaperloomGradients(
    brand = brandGradient,
    brandVivid = brandVividStops,
    indigo = GradientPair(BrandPalette.Indigo, BrandPalette.IndigoLight),
    accent = GradientPair(BrandPalette.Coral, BrandPalette.Pink),
    pro = proGradient,
    categories = categoryGradients,
    categoryTints = lightTints,
    quickActions = quickActionGradients,
    folder = folderGradient,
    neutral = neutralGradient,
    meshHero = meshHeroColors
)

/** Dark theme gradients: the canvas keeps brand, PRO, quick-action and hero gradients saturated. */
val DarkPaperloomGradients = PaperloomGradients(
    brand = brandGradient,
    brandVivid = brandVividStops,
    indigo = GradientPair(BrandPalette.Indigo, BrandPalette.IndigoLight),
    accent = GradientPair(BrandPalette.CoralLight, BrandPalette.Pink),
    pro = proGradient,
    categories = categoryGradients,
    categoryTints = darkTints,
    quickActions = quickActionGradients,
    folder = folderGradient,
    neutral = neutralGradient,
    meshHero = meshHeroColors
)
