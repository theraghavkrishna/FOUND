# FOUND — Android Clean Architecture & Engine Spec

## Layer Separation

UI composables **never** call `BluetoothAdapter`, `BluetoothLeScanner`, or `FusedLocationProviderClient` directly.

```text
Jetpack Compose UI (Protect / Find / History / Devices / Onboarding / HardwareLab)
        │  StateFlow<UiState> + Channel<NavEvent>
        ▼
ViewModels & Use Cases
        │
        ▼
Core Domain Engines (Pure Kotlin, unit-tested without Android framework)
  ├── StateEngine          (Per-object state machine, hysteresis, debounce, confidence)
  ├── RiskEngine           (Motion + location + custody delta + sensitivity -> RiskScore)
  ├── NotificationEngine   (Cooldowns, combined multi-object alerts, escalation, dismissal learning)
  ├── MemoryEngine         (Last-known anchor reconstruction, adaptive checklist)
  └── RecoveryEngine       (Hunt Mode vs Last-Known Detective router)
        │
        ▼
Data & Platform Infrastructure
  ├── Room Database        (DeviceProfileEntity, ObjectStateEntity, MemoryEventEntity, ExceptionEntity)
  ├── DataStore            (ProtectionMode, ActiveDeviceId, OnboardingState)
  ├── BluetoothEngine      (Classic BT ACL/Headset/A2DP + BLE Scanner + Hardware Lab telemetry)
  ├── LocationProvider     (FusedLocationProviderClient + coarse/fine awareness)
  ├── ProtectionService    (Foreground Service + WorkManager reconciliation + BootReceiver)
  └── AndroidNotifier      (NotificationCompat channels + PendingIntent actions)
```

---

## Consistent State Vocabulary (Product Contract)

| State | Meaning | Confidence |
| :--- | :--- | :--- |
| `Safe` | Currently accounted for based on available evidence | `Confirmed` / `Likely` |
| `In use` | Earbud actively worn / audio routed / connected | `Confirmed` |
| `Stored` | In charging case or known storage state (when supported) | `Confirmed` / `Likely` |
| `Nearby` | Currently detected via BLE scan | `Confirmed` |
| `At risk` | Potential separation; context under evaluation | `Likely` |
| `Left behind` | Strong evidence of separation while moving away | `Likely` / `Confirmed` |
| `Last seen` | Historical detection at a prior time & place | `Last known` |
| `Searching` | Active Hunt Mode recovery session | `Confirmed` / `Likely` |
| `Unavailable` | Not currently detectable | `Last known` / `Unknown` |
| `Unknown` | Insufficient information (never faked as Safe) | `Unknown` |
| `Protection limited` | OS/permission/Bluetooth condition degrades monitoring | `Confirmed` |
| `Protection paused` | Monitoring intentionally disabled or Bluetooth off | `Confirmed` |

---

## Anti-Bug & Process-Death Guarantees

1. **Process Kill & Reboot Reconciliation:** `BootReceiver` and `ProtectionMonitorService.onStartCommand` never assume yesterday's `SAFE` state is live. They mark states `Checking...` until fresh Bluetooth/BLE/ACL evidence reconciles them.
2. **No State Oscillation:** Transitions between `SAFE` → `AT_RISK` → `LOST` apply debounce windows (`>= 20s` transient blip buffer) and hysteresis before escalating.
3. **Database Migrations:** Room uses explicit versioned schemas (`exportSchema = true`) so app updates never wipe user history or device profiles.
