# ADR-002 — File-access strategy

**Status:** Accepted · 2026-12-01 · **Decision: Option A (All files access) with Option B built in as the fallback.**

## Problem
On Android 11+ (scoped storage), MediaStore only returns **media** from other apps. PDFs saved by WhatsApp, Gmail, browsers or Downloads are **not visible** through MediaStore unless the app holds *All files access* (`MANAGE_EXTERNAL_STORAGE`). This decides how the Files screen, Rename, Delete, Trash and Global search work.

## Options

### A. All files access
- Files screen lists every PDF on the phone, like most popular PDF apps.
- Rename, delete and move work silently (enables "move to app trash + Undo").
- Needs a Play Console **permission declaration** (document-management use case). Approval is likely for a PDF manager but **not guaranteed**.
- User must turn it on in a system Settings page (not a normal dialog), so some users will refuse.

### B. No broad permission
- Library = files opened in the app, shared into it, scanned or created by it, plus folders the user grants through the system folder picker (Android blocks granting the Download root and storage root on 11+).
- Rename/delete of files the app didn't create shows the system confirmation (`createWriteRequest` / `createDeleteRequest`).
- No Play declaration needed. Weaker "find all my PDFs" experience.

## Recommendation
**A, with B built in as the fallback.** The file layer exposes one `FileSource` interface with two implementations; the app picks one at runtime based on whether All files access is granted. If the user refuses, or Play rejects the declaration, the app still fully works with B and nothing else changes.

## Consequences
- P4.4 builds both `FileSource` implementations.
- P13.1 shows a rationale screen before sending the user to the system setting, and a "Continue without" path.
- P14.6 includes the permission declaration form and a short demo video.
- Delete UX (P5.3): under A → app trash + 5 s Undo; under B → system dialog for files the app doesn't own, app trash for its own files.
