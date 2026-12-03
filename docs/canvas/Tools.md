# Canvas screen: Tools (P7.2)

Design reference copied from the claude.ai design canvas (`project/Tools.dc.html`) so agents without canvas access
can read it. **Looks come from here, behaviour from `docs/BUILD_PLAN.md` P7.2 and the "Behaviour" section below.**
Canvas size: 390 × 844 (phone, light). Use theme tokens (`PaperloomTheme.colors / spacing / sizes / radii /
typography / gradients`), never the raw values below. Every piece already exists in the `core:ui` kit; build the screen
from it.

## Layout (top to bottom)
- **Background:** very light page (`#F7F7FB`) → `colors.background`. A soft sky-blue radial glow (14 % opacity, 340 px
  circle, centred off the top-left corner) sits behind the title. Same idea as the configure screen's group glow; draw
  it with the Create & Convert gradient at low alpha, or skip it if no token fits (note it in PROGRESS.md).
- **Content column:** padding 24 top / 20 sides, items spaced 16, scrolls vertically, bottom padding clears the bottom
  bar (the NavHost already pads tab roots).
- **Title "Tools"** — Space Grotesk 28 semibold, letter spacing −0.5 → kit `ScreenTitleBar(title = …)`.
- **Search field** — height 50, radius 16, white, 1 px border `#E8E8F0`, faint shadow, search icon 20 muted, placeholder
  "Search 60+ tools" 15 → kit `SearchField(query, onQueryChange, placeholder)`.
- **Category chips** — one horizontal row, height 34, gap 8, fully rounded. Selected chip: near-black fill, white 13
  semibold; others: white with 1 px border, 13 regular → kit `ChipRow(labels, selectedIndex, onSelect)`.
  Canvas labels: All · Organize · Security · Convert · Edit. **Build:** "All" + one chip per `ToolGroup` in enum order
  using `ToolGroup.labelRes` (All · Organize · Merge & Split · Security & Optimize · Create & Convert · Edit); the row
  scrolls sideways, so all six fit.
- **Sections** (one per tool group, spaced 16):
  - Header: 6 × 16 rounded bar in the group's vertical gradient + title 15 semibold.
  - White card, 1 px border `#EEEEF4`, radius 22, padding 16 top/bottom 8 sides, **4-column grid**, row gap 12,
    column gap 8.
  - Tile: 50 × 50 rounded-16 square with the group's pale tint, icon 23 in the group's ink colour, label 11.5 medium
    centred below (gap 7, two lines max).
  - PRO tag: tiny "PRO" (8.5 extra-bold, white) on an amber → rose gradient pill at the tile's top-right corner.
  - → all of this is kit `ToolGridCard(title, category, tools: List<ToolGridItem>)`; `ToolGridItem(label, icon, pro,
    onClick)`.
  - Group colours (already tokens via `ToolGroup.category` → `PaperloomTheme.gradients.forCategory / tintFor`):
    Organize indigo → violet; Merge & Split violet → pink; Security & Optimize orange → rose; Create & Convert sky →
    blue. Edit has no section on the canvas; it uses its existing `ToolCategory.Edit` colours.
- **Bottom bar** — the app's shared bottom bar with "Tools" selected (already drawn by `:app`; nothing to build).

Canvas sample tools per section (sample data only — take the real list from `ToolRegistry`):
Organize: Organize, Rotate, Crop (PRO), N-up (PRO) · Merge & Split: Merge, Split, Extract, Odd / even · Security &
Optimize: Protect, Unlock, Compress, Digital ID (PRO) · Create & Convert: Scan, OCR (PRO), PDF to JPG, Watermark.

## Behaviour (not drawn on the canvas — from BUILD_PLAN P7.2 and the 7A handoff)
- **Sections:** `ToolGroup.entries` in order, each with `ToolRegistry.inGroup(group)`; title `ToolGroup.labelRes`;
  tile label `ToolId.labelRes`, icon `ToolId.iconRes`, `pro = tool.isPro`.
- **Recently used:** a "Recently used" section above the groups, only when there is history, no search text and the
  "All" chip is selected. Tools = `ToolRegistry.recentlyUsed(keys)` with keys from
  `ToolHistoryRepository.observeRecentlyUsedTools()`, at most 4 (one row). Tools in it come from different groups,
  so each tile keeps its own group colours (see the prompt for the small `ToolGridItem` addition).
- **Chip filter:** "All" shows every section; a group chip shows only that group's section.
- **Search:** `ToolRegistry.search(query)` (English keywords); also pass the ids whose **localised name** contains the
  query (case-insensitive) as `extraMatches`, so a translated name still finds the tool. Results keep the section
  layout: only sections with a match are shown, each with only its matching tools; the chip filter still applies. No
  match → a short centred message "No tools match "{query}"" in muted text.
- **Tap a tool:** `tool.isAvailable` → open it (callback that `:app` turns into `navigateToToolPicker(tool.id)`);
  otherwise a snackbar `tool_coming_soon_message` with the tool's name ("Merge comes in a later update.").
- Every tile is debounced and press-scales (the kit already does this).

## Not on the canvas / differences to note
- The canvas search hint says "Search 60+ tools"; the registry has 38 tools today. Use "Search tools" until the count
  is real, and note it in PROGRESS.md.
- The canvas shows 4 chips + "All"; we show all 6 groups (the row scrolls).
- Dark mode isn't drawn: the kit components already have dark colours.
