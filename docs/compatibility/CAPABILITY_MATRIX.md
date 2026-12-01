# FOUND — Capability Ladder & Hardware Compatibility Strategy

FOUND never assumes all TWS earbuds behave like AirPods. Every paired device is profiled on-device and assigned an honest capability level.

| Level | Name | Typical Hardware | What FOUND Promises | What FOUND Refuses to Fake |
| :--- | :--- | :--- | :--- | :--- |
| **Level 1** | **Memory** | Any Bluetooth earbuds (Classic BT / A2DP / HFP) | Connect/disconnect timestamps, last-known phone GPS anchor, walk-away inference, event history, adaptive search checklist | Per-bud separation if hardware exposes a single BT MAC; live proximity when disconnected |
| **Level 2** | **Proximity** | BLE-advertising TWS (buds advertise when out of case / lid open) | Nearby presence detection, weak/moderate/strong proximity tier | Exact meter distance (`"1.4m"`) or directional arrows |
| **Level 3** | **Live Hunt** | Continuous BLE-advertising buds / case | Continuous Hunt Mode with rolling RSSI trend (`Getting closer`, `Strong & stable`, `Signal weakened`), haptic proximity ticks | Compass pointing or wall-penetrating precision |
| **Level 4** | **Ring** | Supported earbuds (safe audio-route / vendor ping when **not** in-ear) | Audible tone on misplaced bud outside the ear | Playing loud audio while worn in-ear; ringing disconnected/dead buds |
| **Level 5** | **Network Finding** | Future v2 (deferred) | Out of MVP scope | Crowd-tracking claims without privacy infrastructure |

---

## Hardware Reality Lab (Phase 1 Built Into App)

Before trusting assumptions about any pair of earbuds, FOUND ships a built-in **Hardware Reality Lab** tab inside Devices/Diagnostics that tests:
- Classic Bluetooth profile availability (`A2DP`, `HEADSET`, battery metadata via `BluetoothDevice` reflection/system broadcast)
- BLE advertisement presence (when buds are in-ear, on-desk, in-open-case, and in-closed-case)
- Rolling RSSI variance & signal drop latency
- Exportable plain-text **Device Capability Report** for your exact phone + earbuds.
