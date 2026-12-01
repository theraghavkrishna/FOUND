# Contributing to FOUND

Thank you for helping make FOUND more reliable across real Android phones and TWS earbuds.

## Core Engineering Rules
1. **Truth over demos:** Never present inferred or stale state as live hardware telemetry.
2. **Engine/UI separation:** Bluetooth scanning, state machines, risk scoring, and notifications live in domain/data engines — never inside Jetpack Compose UI composables.
3. **Zero notification spam:** Every alert must pass debouncing, hysteresis, confidence thresholds, and cooldown checks.
4. **Local-first privacy:** No tracking SDKs, no mandatory accounts, no location upload.
5. **Respect design tokens:** All UI follows `docs/ux/DESIGN_SYSTEM.md` (Porcelain, Carbon, Signal, Safe).

## Running Checks Before PR
- **Android:** `cd android/found-android && ./gradlew testDebugUnitTest lintDebug`
- **Web:** `cd website/found-web && npm run lint && npm run build`
