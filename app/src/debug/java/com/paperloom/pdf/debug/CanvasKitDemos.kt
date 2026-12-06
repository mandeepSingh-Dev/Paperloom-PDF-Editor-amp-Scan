/**
 * Gallery demos for the canvas UI kit (`:app` debug, Phase 4K).
 *
 * One function per kit step, so each P4K step adds its pieces here next to the canvas they copy.
 * Kit pieces added by feature steps join here too (P6.1: `PdfPageImage`; 8B: `SelectablePageTile`;
 * Phase 9: `NoticeCard`, `OptionCard` with a value; P11.4: `TextEntryDialog`).
 * Debug-only: the gallery never ships in release builds.
 */
package com.paperloom.pdf.debug

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.paperloom.pdf.core.ui.R
import com.paperloom.pdf.core.ui.component.ActionListRow
import com.paperloom.pdf.core.ui.component.AppIconButton
import com.paperloom.pdf.core.ui.component.AppSwitch
import com.paperloom.pdf.core.ui.component.BottomBarItem
import com.paperloom.pdf.core.ui.component.ChipRow
import com.paperloom.pdf.core.ui.component.ContinueReadingCard
import com.paperloom.pdf.core.ui.component.CreateFab
import com.paperloom.pdf.core.ui.component.FileRow
import com.paperloom.pdf.core.ui.component.FolderRow
import com.paperloom.pdf.core.ui.component.IconButtonStyle
import com.paperloom.pdf.core.ui.component.NoticeCard
import com.paperloom.pdf.core.ui.component.NoticeTone
import com.paperloom.pdf.core.ui.component.OptionCard
import com.paperloom.pdf.core.ui.component.PaperloomBottomBar
import com.paperloom.pdf.core.ui.component.PdfPageImage
import com.paperloom.pdf.core.ui.component.ProBadge
import com.paperloom.pdf.core.ui.component.ProBadgeStyle
import com.paperloom.pdf.core.ui.component.ProUpgradeButton
import com.paperloom.pdf.core.ui.component.QuickActionTile
import com.paperloom.pdf.core.ui.component.ScreenTitleBar
import com.paperloom.pdf.core.ui.component.SearchField
import com.paperloom.pdf.core.ui.component.SecondaryButton
import com.paperloom.pdf.core.ui.component.SectionHeader
import com.paperloom.pdf.core.ui.component.SelectablePageTile
import com.paperloom.pdf.core.ui.component.SelectedFileCard
import com.paperloom.pdf.core.ui.component.SettingsGroup
import com.paperloom.pdf.core.ui.component.SettingsRow
import com.paperloom.pdf.core.ui.component.SheetQuickAction
import com.paperloom.pdf.core.ui.component.SheetQuickActions
import com.paperloom.pdf.core.ui.component.TextEntryDialog
import com.paperloom.pdf.core.ui.component.ToolGridCard
import com.paperloom.pdf.core.ui.component.ToolGridItem
import com.paperloom.pdf.core.ui.component.ToolScreenHeader
import com.paperloom.pdf.core.ui.theme.PaperloomTheme
import com.paperloom.pdf.core.ui.theme.QuickAction
import com.paperloom.pdf.core.ui.theme.Tone
import com.paperloom.pdf.core.ui.theme.ToolCategory

/** P6.1: a viewer page while it renders (blank sheet with shimmer), portrait and landscape. */
@Composable
internal fun ViewerPageDemo() {
    Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
        PdfPageImage(
            model = null,
            aspectRatio = ViewerDemo.PORTRAIT,
            contentDescription = "Page 1 of 2",
            modifier = Modifier.weight(1f)
        )
        PdfPageImage(
            model = null,
            aspectRatio = 1f / ViewerDemo.PORTRAIT,
            contentDescription = "Page 2 of 2",
            modifier = Modifier.weight(1f)
        )
    }
}

/** Demo values for [ViewerPageDemo]. */
private object ViewerDemo {
    /** A4 portrait width ÷ height. */
    const val PORTRAIT = 0.707f
}

/** Session 8B: selectable page tiles (Extract's grid, the organizer next); tap to toggle. */
@Composable
internal fun PageTilesDemo() {
    var selected by remember { mutableStateOf(setOf(1, 3)) }
    Row(horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        (1..PageTilesDemoValues.PAGES).forEach { page ->
            SelectablePageTile(
                model = null,
                pageNumber = page,
                pageCount = PageTilesDemoValues.PAGES,
                selected = page in selected,
                onClick = { selected = if (page in selected) selected - page else selected + page },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** Phase 9: notice cards (Protect, Unlock) and option cards with a size value (Compress). */
@Composable
internal fun SecurityToolsDemo() {
    var level by remember { mutableIntStateOf(1) }
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.sm)) {
        NoticeCard(text = "If you forget this password, the file can't be opened.", tone = NoticeTone.Warning)
        NoticeCard(text = "The new copy will open without a password.", tone = NoticeTone.Success)
        val levels = listOf("Light" to "~20.1 MB", "Balanced" to "~8.4 MB", "Extreme" to null)
        levels.forEachIndexed { index, (title, size) ->
            OptionCard(
                title = title,
                description = null,
                selected = level == index,
                onClick = { level = index },
                value = size,
                valueLoading = size == null
            )
        }
    }
}

/** P11.4: the multi-line text dialog Annotate uses for text boxes and notes. */
@Composable
internal fun TextEntryDemo() {
    var open by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("Approved — ship in Q1") }
    SecondaryButton(text = "Open text entry dialog", onClick = { open = true })
    if (open) {
        TextEntryDialog(
            title = "Text box",
            value = text,
            onValueChange = { text = it },
            confirmText = "Done",
            onConfirm = { open = false },
            onDismissRequest = { open = false },
            placeholder = "Type here",
            confirmEnabled = text.isNotBlank()
        )
    }
}

/** Demo values for [PageTilesDemo]. */
private object PageTilesDemoValues {
    /** Tiles in the row (one grid row of Extract). */
    const val PAGES = 4
}

/** P4K.2: title bar with outlined actions, both section header looks, create button, bottom bar. */
@Composable
internal fun AppChromeDemo() {
    var tab by remember { mutableIntStateOf(0) }
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
        ScreenTitleBar(title = "Files") {
            AppIconButton(
                icon = painterResource(R.drawable.ic_search),
                contentDescription = "Search files",
                onClick = {},
                style = IconButtonStyle.Outlined
            )
            AppIconButton(
                icon = painterResource(R.drawable.ic_sort),
                contentDescription = "Sort and filter",
                onClick = {},
                style = IconButtonStyle.Outlined
            )
        }
        SectionHeader(title = "Recent", actionLabel = "See all", onAction = {})
        ToolCategory.entries.forEach { category ->
            SectionHeader(title = category.name, accent = PaperloomTheme.gradients.forCategory(category))
        }
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            CreateFab(contentDescription = "Create PDF", onClick = {})
        }
        PaperloomBottomBar(
            items = listOf(
                BottomBarItem("Home", painterResource(R.drawable.ic_nav_home)),
                BottomBarItem("Files", painterResource(R.drawable.ic_nav_files)),
                BottomBarItem("Tools", painterResource(R.drawable.ic_nav_tools)),
                BottomBarItem("Settings", painterResource(R.drawable.ic_nav_settings))
            ),
            selectedIndex = tab,
            onSelect = { tab = it }
        )
    }
}

/** P4K.3: hero card, quick actions, filter chips, PRO markers, folder and file rows (normal + selection). */
@Composable
internal fun LibraryPiecesDemo() {
    var filter by remember { mutableIntStateOf(0) }
    var checked by remember { mutableIntStateOf(0) }
    val icon = painterResource(R.drawable.ic_description)
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
        ContinueReadingCard(
            overline = "Continue reading",
            title = "Rental_Agreement_2026.pdf",
            progressText = "Page 14 of 40",
            progress = Library.DEMO_PROGRESS,
            actionLabel = "Continue",
            onContinue = {}
        )
        Row {
            QuickAction.entries.forEach { action ->
                QuickActionTile(
                    label = action.name,
                    icon = icon,
                    gradient = PaperloomTheme.gradients.forQuickAction(action),
                    onClick = {},
                    modifier = Modifier.weight(1f)
                )
            }
        }
        ChipRow(
            labels = listOf("All", "Favourites", "Scans", "Downloads", "WhatsApp"),
            selectedIndex = filter,
            onSelect = { filter = it }
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProBadge()
            ProBadge(style = ProBadgeStyle.Soft)
            ProUpgradeButton(contentDescription = "Upgrade to Pro", onClick = {})
        }
        Column {
            FolderRow(name = "Bills", details = "12 items", onClick = {})
            FileRow(name = "Invoice_March_2026.pdf", details = "2.4 MB · 3 pages · Today", onClick = {
            }, onMoreClick = {})
            listOf("Offer_Letter_Signed.pdf", "Aadhaar_Scan.pdf").forEachIndexed { index, name ->
                FileRow(
                    name = name,
                    details = "1.1 MB · 2 pages · 27 Nov",
                    onClick = { checked = checked xor (1 shl index) },
                    selected = checked and (1 shl index) != 0,
                    selectionMode = true
                )
            }
        }
    }
}

/** Demo values for [LibraryPiecesDemo]. */
private object Library {
    const val DEMO_PROGRESS = 0.35f
}

/** P4K.4: tool header, selected file, search, tool grid, sheet quick actions + rows, settings group. */
@Composable
internal fun SheetsListsDemo() {
    var query by remember { mutableStateOf("") }
    var bookmarks by remember { mutableStateOf(true) }
    val icon = painterResource(R.drawable.ic_description)
    val gradients = PaperloomTheme.gradients
    Column(verticalArrangement = Arrangement.spacedBy(PaperloomTheme.spacing.md)) {
        ToolScreenHeader(
            title = "Merge PDFs",
            subtitle = "Drag to set the order. Tap a file to pick pages.",
            onBack = {},
            glow = gradients.forCategory(ToolCategory.MergeSplit)
        )
        SelectedFileCard(name = "Project_Proposal_v3.pdf", details = "24 pages", value = "24.6 MB")
        SearchField(query = query, onQueryChange = { query = it }, placeholder = "Search 60+ tools")
        ToolGridCard(
            title = "Merge & Split",
            category = ToolCategory.MergeSplit,
            tools = listOf(
                ToolGridItem("Merge", icon) {},
                ToolGridItem("Split", icon) {},
                ToolGridItem("Extract", icon) {},
                ToolGridItem("Odd / even", icon, pro = true) {}
            )
        )
        SheetQuickActions(
            actions = listOf(
                SheetQuickAction("Share", icon, Tone.Indigo) {},
                SheetQuickAction("Favourite", icon, Tone.Amber) {},
                SheetQuickAction("Rename", icon, Tone.Green) {},
                SheetQuickAction("Delete", icon, Tone.Rose) {}
            )
        )
        Column {
            ActionListRow(label = "Annotate", icon = icon, onClick = {})
            ActionListRow(label = "Move to Vault", icon = icon, onClick = {}, pro = true)
        }
        SettingsGroup(title = "General") {
            SettingsRow(title = "Appearance", icon = icon, value = "System", onClick = {}, showDivider = true)
            SettingsRow(title = "PdfBox-Android", subtitle = "Apache License 2.0", onClick = {}, showDivider = true)
            SettingsRow(
                title = "Private vault",
                icon = icon,
                iconGradient = gradients.neutral,
                value = "4 files",
                onClick = {},
                showDivider = true
            )
            AppSwitch(checked = bookmarks, onCheckedChange = { bookmarks = it }, label = "Bookmark each file by name")
        }
    }
}
