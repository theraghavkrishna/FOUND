# FOUND — Bug-Crushing Test Plan & Quality Bar

## Target Reliability Metrics
- **False left-behind alerts:** Extremely low (transient <20s drops, elevator dips, and case-closure transitions suppressed)
- **Duplicate notifications per incident:** `0`
- **Stale `"Safe"` state after reboot/kill:** `0`
- **Recovery dead ends:** `0` (Hunt Mode always falls back to Last-Known Detective + Adaptive Checklist)
- **Core features requiring internet:** `0`

## Automated Unit Test Suite (`android/found-android`)
- `StateEngineTest`: Verifies Case-Closure vs True-Drop heuristics, debounce against 2-second BT blips, and stale state expiration.
- `RiskEngineTest`: Verifies Quiet / Balanced / Protective thresholds, `IN_VEHICLE` transit dampening, and `SINGLE_EAR` / `KEEPING_HERE` suppressions.
- `NotificationEngineTest`: Verifies cooldowns, duplicate suppression, multi-object combined alerts (`Left + Case` -> 1 notification), and immediate mute on `"I'm leaving it here"`.
- `RecoveryEngineTest`: Verifies Hunt Mode routing when detectable vs Detective Checklist fallback when offline.

## Real-World Matrix
- **Device states:** Both in case, 1 in ear + 1 in case, 1 in ear + 1 on desk, case closed, battery dead, disconnected.
- **Movement:** Stationary at desk, walking away (>40m), returning, elevator dead zone, transit/vehicle.
- **Android OS conditions:** Bluetooth off, Location permission denied, Notifications denied, Battery optimization enabled, Force-stop & reboot recovery, Airplane mode, Offline.
