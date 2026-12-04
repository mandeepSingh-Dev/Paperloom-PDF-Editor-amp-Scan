# ADR-010 — Passwords for background tool jobs

**Status:** Accepted · 2026-12-04 (Phase 9, decided by Claude Code within ADR-007's rules; owner may revisit)

## Context
Protect (P9.2) and Unlock (P9.3) need the user's password inside the background job (`ToolWorker`, P7.5). Everything
that normally travels from a configure screen to a processor is written to disk:
- the Processing route (`ToolProcessingRoute.options`) is kept in the navigation back stack's saved state, which
  Android may persist when the app is in the background;
- WorkManager stores a job's input `Data` (`ToolWorkData`, including the encoded `ToolOptions`) in its own SQLite
  database until the finished job is pruned.
ADR-007 says passwords are never collected or logged, and stored only with a Keystore-backed key.

## Options considered
1. **Password in `ToolOptions`** — simplest; puts plain passwords in saved state and WorkManager's database. Rejected.
2. **Encrypt with a Keystore key and put the ciphertext in `ToolOptions`** — survives process death, but leaves
   ciphertext in two places for days and adds key management for a value needed for seconds.
3. **In-memory handle (chosen)** — the screen puts the password into a process-memory store and sends only a random
   handle; the processor looks it up.

## Decision
- `core:domain` `tool/ToolSecretStore` (`put(secret) → id`, `get(id)`, `remove(id)`), implemented by `core:data`
  `security/InMemoryToolSecretStore` (singleton, `ConcurrentHashMap`, random UUID ids, entries expire after 30 minutes).
- `ToolOptions.Protect(secretId, aes128)` and `ToolOptions.Unlock(secretId)` carry only the handle. The handle isn't
  secret, but option and state `toString`s don't print it either.
- Processors read the password with `get`, and `remove` it after a successful run (kept on failure so Retry works).
- If the process died between Start and the run (or 30 minutes passed), `get` returns null and the run fails with E21
  `PasswordRequired`; its action leaves Processing back to the tool screen, where the user types the password again.
- Passwords live only in the screen's in-memory `UiState` (never `SavedStateHandle`), are typed into the kit
  `PasswordField` (autocorrect off) and never logged; UI states / events override `toString`.

## Consequences
- A Protect / Unlock job interrupted by process death can't resume on its own (WorkManager retries end in E21). These
  jobs take seconds, so this is rare and safe: nothing secret is ever written to disk.
- Future password-taking tools (Permissions, vault, digital signature PINs) use the same store.
