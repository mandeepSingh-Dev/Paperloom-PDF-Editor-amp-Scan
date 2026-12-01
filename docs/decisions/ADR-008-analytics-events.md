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
