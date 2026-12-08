# :core:billing

Google Play Billing wrapper and `EntitlementRepository` (P13.4).

- **Type:** `paperloom.android.library`
- **May depend on:** `core:domain`
- **Used by:** `app`
- **Status:** created empty in P1.1; content arrives in the step named in `docs/BUILD_PLAN.md`.

- **Status update (2026-12-04):** still empty; content arrives in P13.4.
- **Phase 13 (P13.4, 2026-12-06, not build-verified):** Uses one Google Play Billing client for priced offers,
  signed receipt verification, completed-purchase acknowledgement and foreground reconciliation. An atomic no-backup
  file stores the verified Pro bit; no receipt, order ID, purchase token, or price is persisted there. The repository
  exposes restore and the Android launcher can open Play checkout from a priced offer. See `:app` for configuration.

- **Phase 19 (P19.1, 19D, 2026-12-08, not build-verified):** Correlates a verified Play purchase callback with a local checkout before reporting its plan.
