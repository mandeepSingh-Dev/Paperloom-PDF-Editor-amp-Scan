/**
 * Which file-access strategy is active right now (`core:model`, P4.4, ADR-002).
 *
 * Re-checked on every call because the user can grant or revoke All files access in system
 * Settings at any time while the app runs.
 */
package com.paperloom.pdf.core.model.file

/** The two strategies from ADR-002. */
enum class FileAccessMode {
    /**
     * Option A: All files access (`MANAGE_EXTERNAL_STORAGE` on Android 11+, or the storage read
     * permission on Android 9–10). The library lists every PDF in shared storage.
     */
    ALL_FILES,

    /**
     * Option B, the fallback: no broad permission. The library lists only files and folders the
     * user handed to the app through the system picker (persisted URI permissions).
     */
    SCOPED
}
