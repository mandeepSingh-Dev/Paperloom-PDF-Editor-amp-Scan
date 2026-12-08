# ADR-008 — Analytics events

**Status:** Accepted · 2026-12-01

## Decision
A small, fixed event list behind an `Analytics` interface in `core:analytics` (no-op in debug and in tests). No personal data, no file data, ever.

| Event | Parameters |
|-------|------------|
| `app_open` | `source` (launcher / view_intent / share_intent) |
| `pdf_opened` | `page_bucket` (1–10, 11–50, 51–200, 200+), `encrypted` (bool) |
| `tool_started` | `tool_id` |
| `tool_succeeded` | `tool_id`, `duration_bucket` |
| `tool_failed` | `tool_id`, `error_code` |
| `tool_cancelled` | `tool_id` |
| `paywall_shown` | `trigger` (tool_id or settings) |
| `purchase_completed` | `product` (monthly / yearly / lifetime) |
| `error_shown` | `error_code`, `screen` |

## Rules
- Adding an event means updating this table first.
- Buckets instead of exact numbers to avoid fingerprinting.
- Respect a "Share usage data" switch in Settings (default on for analytics, crash reporting governed separately).

## Phase 19 update · 2026-12-08

Usage sharing starts off on every install, including builds configured for Firebase. The implemented events use
`app_open` and `pdf_open_requested` with a fixed source, and `tool_tapped`, `tool_started`, `tool_succeeded`
and `tool_failed` with an enum-backed tool ID and an error code on failure. `ocr_started` includes the tool ID
for standalone OCR and OCR requested as part of Scan or Grayscale. A PDF-open request is not a verified render.
The remaining original events and direct editor-save outcomes require separate instrumentation.

## Direct editor saves · 2026-12-08

| Event | Parameters |
|-------|------------|
| `editor_save_succeeded` | `tool_id` (annotate / fill_sign / form_fill) |
| `editor_save_failed` | `tool_id` (annotate / fill_sign / form_fill), `error_code` |

Record one event when the editor's file write completes. Cancelled saves, validation before a write,
and cancelled storage permission requests do not produce a save completion event.

## Paywall, purchase and displayed errors · 2026-12-08

- `paywall_shown` uses the originating tool ID or `direct` for a generic entry.
- `purchase_completed` uses only the plan enum for a verified completed Play callback matched to a checkout
  started in this process. Pending, cancelled, restored and already-owned purchases do not count.
- `error_shown` uses the catalogue code and a fixed screen ID. Initial coverage is Viewer document errors
  and Paywall pricing, checkout and restore errors as displayed.
