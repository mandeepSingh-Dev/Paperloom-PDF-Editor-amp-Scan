# Canvas screen: Thumbnails (P6.4)

Design reference copied from the claude.ai design canvas (`project/Thumbnails.dc.html`) so agents without canvas access
can read it. **Looks come from here, behaviour from `docs/BUILD_PLAN.md` P6.4.** Canvas size: 390 × 844 (phone, light).
Use theme tokens (`PaperloomTheme.colors / spacing / sizes / radii / typography`), never the raw values below.

## Layout (top to bottom)
- **Background:** light grey page (`#F2F2F7`) → `colors.surfaceVariant` (same as the viewer).
- **Top bar** (height ~68, padding 16 top / 14 right / 8 left, items centred, gap 4):
  - Back arrow button, 44 × 44 touch area, chevron icon 22.
  - Title column (fills the rest, ellipsis):
    - "Pages" — Space Grotesk 18 semibold (`typography.titleMedium`/`titleLarge`, content colour).
    - Subtitle "Project_Proposal_v3.pdf · 24 pages" — 11 regular, muted (`labelSmall`/`bodySmall`, `contentMuted`).
  - Right: pill button **"Organize"**, height 38, horizontal padding 18, fully rounded, brand gradient
    (indigo → violet, `gradients.brand.horizontal()`), white 14 semibold text. Opens the page organizer (P8.2, not built
    yet → show the existing "comes in a later update" snackbar).
- **Grid:** 3 columns, padding 10 top / 16 sides, row gap 16, column gap 14. Scrolls vertically.
  - **Cell** = page sheet + page number below (gap 6, centred).
  - **Page sheet:** fills the column width, portrait (~104 × 136 on canvas = the page's real aspect ratio), white
    paper, corner radius 6, soft shadow (`0 10 24 rgba(30,27,75,0.12)`). Shows the rendered page (the canvas draws
    placeholder lines).
  - **Page number:** 12 semibold, muted (`#5B5B6E`).
  - **Current page** (page 5 on the canvas): sheet outlined 2.5 px brand indigo (`colors.primary`), offset 3 px from
    the sheet, radius 8; its number in strong indigo (`#4338CA` → `colors.primaryStrong`).
  - **Bookmarked pages** (2 and 8 on the canvas): small filled bookmark icon (16, indigo) at the sheet's top-right
    corner. Bookmarks don't exist yet (Phase 15) → don't draw it.
