# ADR-006 — Error handling and error catalogue

**Status:** Accepted · 2026-12-01

## Decision
Types and rules as in `docs/BUILD_PLAN.md` §4 (`AppResult`, `AppError`, `ErrorCode`, `pdfCatching {}`, `AppError → UiMessage`). Built in P2.2.

## Rules (summary)
1. Repositories never throw across layers; they return `AppResult`.
2. `CancellationException` is always rethrown.
3. Users see a plain-language title, a body that says what to do, typed actions, and the small code (e.g. "Code E05") for support. Never raw exception text.
4. Whole-screen failure → `ErrorView`; failed action → snackbar with action; blocking choice → `AppDialog`.
5. Every error is reported as a non-fatal **with its code only**. No file names, URIs, content or passwords.
6. Report button sends: app version, device model, Android version, code, sanitized stack trace.

## Catalogue
Codes are stable forever: never reuse or renumber. Strings live in `core:ui` `strings.xml` as `error_eXX_title` / `error_eXX_body`.

### E01–E19 File & storage
| Code | Type | Title | Body | Actions |
|------|------|-------|------|---------|
| E01 | FileNotFound | File not found | This file was moved, renamed or deleted. | Choose another file |
| E02 | PermissionLost | Can't open this file anymore | Paperloom lost permission to this file. Open it again to continue. | Open again |
| E03 | StorageFull | Not enough space | Free up about {size} and try again. | Retry · Free up space |
| E04 | ReadFailed | Couldn't read the file | Something went wrong reading this file. Try again. | Retry |
| E05 | WriteFailed | Couldn't save | The file couldn't be saved here. Try another folder. | Choose folder · Retry |
| E06 | NameInvalid | Name not allowed | Names can't contain \ / : * ? " < > \| | — (inline) |
| E07 | NameExists | Name already used | A file with this name already exists. | Keep both · Replace |
| E08 | AccessDenied | No access | Allow file access to see your PDFs. | Open settings |
| E09 | FileTooLarge | File too large | This file is larger than this phone can handle for this action. | Choose another file |
| E10 | NotAPdf | Not a PDF | This file isn't a PDF. | Choose another file |

### E20–E39 PDF content
| Code | Type | Title | Body | Actions |
|------|------|-------|------|---------|
| E20 | Corrupt | This PDF is damaged | Part of this file is missing or broken, so it can't be opened. | Choose another file · Report |
| E21 | PasswordRequired | Password needed | This PDF is protected. Enter its password to open it. | Enter password |
| E22 | WrongPassword | Wrong password | That password didn't work. Check it and try again. | — (inline + shake) |
| E23 | Unsupported.Xfa | Form not supported | This form uses a format (XFA) Paperloom can't edit yet. You can still read it. | Open in viewer |
| E24 | Unsupported.Signed | Signed document | This PDF is digitally signed. Editing it would break the signature. | Save a copy · Cancel |
| E25 | Unsupported.Restricted | Editing not allowed | The owner of this PDF has turned off editing. | OK |
| E26 | NoText | No text found | This looks like a scanned page. Run OCR to make its text searchable. | Run OCR |
| E27 | EmptyDocument | No pages | This PDF has no pages. | Choose another file |
| E28 | Unsupported.Script | Text not supported | Only Latin letters can be added for now. | OK |

### E40–E59 Tools & processing
| Code | Type | Title | Body | Actions |
|------|------|-------|------|---------|
| E40 | OutOfMemory | File too big for this phone | Try fewer pages or files at a time, or close other apps. | Retry · Report |
| E41 | ToolFailed | Something went wrong | {Tool} couldn't finish. Your original file is unchanged. | Retry · Report |
| E42 | NotSmaller | Already as small as it gets | Compressing didn't make this file smaller, so we kept the original. | OK |
| E43 | InvalidRange | Check the page range | Use pages between 1 and {max}, like "1-3, 7". | — (inline) |
| E44 | TimedOut | Took too long | Android stopped the background job. Keep the app open and try again. | Retry |
| E45 | Cancelled | (not shown) | — | — |

### E60–E69 Scanner, OCR, ML
| Code | Type | Title | Body | Actions |
|------|------|-------|------|---------|
| E60 | ScannerUnavailable | Scanner unavailable | Scanning needs Google Play services. You can still make a PDF from photos. | Images to PDF |
| E61 | ModelDownloadFailed | Download failed | Couldn't download the language pack. Check your connection. | Retry |
| E62 | OcrFailed | Couldn't read the text | Text recognition failed on some pages. | Retry · Report |

### E70–E79 Billing
| Code | Type | Title | Body | Actions |
|------|------|-------|------|---------|
| E70 | BillingUnavailable | Purchases unavailable | Google Play isn't available right now. Try again later. | Retry |
| E71 | PurchasePending | Payment pending | Your payment is processing. Pro unlocks as soon as it completes. | OK |
| E72 | PurchaseFailed | Purchase didn't go through | You weren't charged. Try again. | Retry |
| E73 | NothingToRestore | No purchases found | We didn't find Pro on this Google account. | OK |

### E80–E89 Security & vault
| Code | Type | Title | Body | Actions |
|------|------|-------|------|---------|
| E80 | WrongPin | Wrong PIN | {n} attempts left before a short wait. | — (inline + shake) |
| E81 | LockedOut | Too many attempts | Try again in {time}. | Use recovery code |
| E82 | KeyInvalidated | Security changed | Your phone's lock changed. Enter your PIN or recovery code to unlock. | Enter PIN |

### E90–E99 Internal
| Code | Type | Title | Body | Actions |
|------|------|-------|------|---------|
| E90 | Network | No connection | Check your internet connection and try again. | Retry |
| E99 | Unknown | Something went wrong | Please try again. If it keeps happening, send us a report. | Retry · Report |

Rev 1's E01–E10 references map onto this table; this table is the source of truth.
