# Canvas screens to attach, step by step

Added 2026-12-05 at the owner's request. Codex and the Android Studio agent can't open the claude.ai design canvas,
so the owner attaches the screens a step needs. This file says **which files to attach for each step**.

- **Canvas:** "PDF App — Premium UI Screens (v1)",
  https://claude.ai/code/artifact/5866ed11-691d-4ede-b42c-4595f5295e64 — 95 phone screens (390 × 844, light).
- **Owner's local copy:** `~/Downloads/PDF App — Premium UI Screens (v1)-project/` — one file per screen,
  `<Name>.dc.html` (index `canvas.json`). Every name below is a file there (checked 2026-12-05: all 95 match).
- **What to attach for a step:** each **Attach** file as `<Name>.dc.html` (the exact layout, colours, sizes and copy)
  **and** a screenshot of it (`<Name>.png`, how it looks). **Also helpful** screens are optional context (the screen
  before or after, or a pattern to copy); attach them if the tool's attachment limit allows.
- **Rule (BUILD_PLAN §1a):** looks come from the canvas, behaviour from `docs/BUILD_PLAN.md`; write any difference in
  the step's `PROGRESS.md` log entry. A step marked "—" has no screen: attach nothing.
- Claude Code can read the canvas itself (Artifact tool, `path: "project/<Name>.dc.html"`); attaching is still fine.
- Keep in step with BUILD_PLAN: when a step's `*Canvas:*` list changes there, change this file too (add lines).

## Next steps (attach these)

| Step | Attach | Also helpful |
|---|---|---|
| **P11.6 Save flow** | `SaveOptions`, `DiscardDialog` | `Annotate` (✕ and the Save pill), `Result` (after saving a copy) |
| P12.1 Signature pad | `Sign` | `SignPlacement` |
| P12.2 Signature placement | `SignPlacement` | `Sign`, `Viewer` |
| P12.3 Form fill | `FormFill` | `Viewer`, `SaveOptions` |
| P12.4 Watermark | `Watermark` | `Protect` (tool configure pattern), `Result` |
| P12.5 Page numbers | `PageNumbers` | `Watermark`, `Result` |
| P13.1 Splash & first run | `Splash`, `Onboarding`, `FilesAccess` | `Main` (where first run ends) |
| P13.2 Settings (main) | `Settings` | — |
| P13.3 About & licenses | `Licenses` | `Settings` |
| P13.4 Billing core | — | — |
| P13.5 Paywall, Feature locked, Welcome to Pro | `Paywall`, `FeatureLocked`, `ProWelcome` | `Tools` (PRO badges) |
| P13.6 Ads (optional) | — | — |
| Phase 14 Release hardening | — | — |

## Post-launch phases (15–18)

| Step | Attach |
|---|---|
| P15.1 OCR | `OCR` |
| P15.2 Text selection | `TextSelection` |
| P15.3 Reader settings | `ReaderSettings` |
| P15.4 Dark mode everywhere | `HomeDark` (+ a dark check of every screen) |
| P15.5 Outline + bookmarks | `Outline` |
| P15.6 Read aloud | `ReadAloud` |
| P15.7 More menu + Link confirm | `MoreMenu`, `LinkConfirm` |
| P15.8 Library upgrades | `MultiSelect`, `SortFilter`, `FolderDetail`, `MoveTo`, `FileInfo` |
| P15.9 Global search | `Search` |
| P16.1 Annotation list, stamps, colours, notes | `AnnotationList`, `StampPicker`, `ColorPicker`, `NoteEditor` |
| P16.2 Type signature | `TypeSignature` |
| P16.3 Insert pages | `InsertPages` |
| P16.4 Crop and Resize | `Crop`, `Resize` |
| P16.5 Header & footer, Metadata, Bookmarks | `HeaderFooter`, `Metadata`, `Bookmarks` |
| P16.6 PDF to images / text | `PdfToImages`, `PdfToTxt` |
| P17.1 Encrypted storage | `VaultIntro` |
| P17.2 PIN + biometrics | `SetPin` |
| P17.3 Vault screen | `Vault` |
| P17.4 App lock | `Lock`, `AppLockSettings` |
| P18 Batch A | `Translate`, `TextToPdf`, `CleanUp` |
| P18 Batch B | `ExtractImages`, `Grayscale`, `WordCount`, `DocInfo` |
| P18 Batch C (Pro) | `DigitalSign`, `Permissions`, `Bates`, `Nup`, `AddLink` |
| P18 Batch D | `Language`, `Trash`, `FAQ`, `Feedback` |
| P18 Batch E | `Onboarding2`, `Onboarding3`, `WhatsNew`, `NotifPrompt`, `RatePrompt`, `ToolInfo` |

## Done steps (for reference, if one needs fixing)

| Step | Screens |
|---|---|
| P5.1 Files screen | `Files` (list part), `EmptyState` |
| P5.2 File actions sheet | `Files` (actions sheet) |
| P5.3 Rename & Delete | `RenameDialog`, `DeleteDialog` |
| P5.4 Home | `Main` (dark: `HomeDark`) |
| P6.1 Viewer core | `Viewer` |
| P6.2 Open from other apps | — (lands in `Viewer`) |
| P6.3 Password dialog | `Password` |
| P6.4 Thumbnails | `Thumbnails` |
| P6.5 Search in document | `ViewerSearch` |
| P6.6 Error states | `ErrorState` |
| P7.1 Tool registry | — (names / icons / groups from `Tools`) |
| P7.2 Tools hub | `Tools` |
| P7.3 File picker | `FilePicker` |
| P7.4 ToolScaffold | `Merge`, `Compress`, `Protect` (shared configure layout) |
| P7.5 Processing | `Processing` |
| P7.6 Result | `Result` |
| P7.7 Save as sheet | `SaveAs` |
| P7.8 Failure path | `ErrorState` (tool variant) |
| P8.1 Merge | `Merge` |
| P8.2 Page organizer | `Organize` |
| P8.3 Split | `Split` |
| P8.4 Extract pages | `Extract` |
| P9.1 Compress | `Compress` |
| P9.2 Protect | `Protect` |
| P9.3 Unlock | `Unlock` |
| P10.1 Images to PDF | `ImagesToPdf` |
| P10.2 Create sheet | `CreateSheet` |
| P10.3 Scan | `Scan` |
| P11.1 CoordinateMapper | — |
| P11.2 Annotation model & undo/redo | — |
| P11.3 Drawing layer | `Annotate` |
| P11.4 Text markup & objects | `Annotate` |
| P11.5 Annotation writer | — |
