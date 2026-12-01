# FOUND

**Your earbuds. Always accounted for.**  
Prevent losses. Remember where things were. Guide you to find them.

FOUND is a privacy-first, local-first Android earbud accountability and recovery system built around **three independent physical objects** (`Left earbud`, `Right earbud`, `Charging case`) and **honest hardware capability tiers**.

---

## Repository Structure

```text
FOUND/
├── android/
│   └── found-android/       # Native Kotlin + Jetpack Compose Android app & Hardware Reality Lab
├── website/
│   └── found-web/           # Next.js + TypeScript + Tailwind + Motion landing page & APK portal
├── docs/
│   ├── product/             # Product specification, state vocabulary, privacy model
│   ├── architecture/        # Android Clean Architecture, 6 core engines, state machine
│   ├── ux/                  # Design system (Porcelain/Carbon/Signal), typography, motion rules
│   ├── testing/             # Unit, instrumented, and real-world bug-crushing test matrix
│   ├── compatibility/       # 5-level capability ladder & TWS hardware compatibility strategy
│   └── releases/            # Versioning, APK signing security, checksum & release checklist
├── assets/
│   ├── brand/               # Brand SVG marks & visual tokens
│   ├── product/             # Device illustrations & diagrams
│   └── marketing/           # Release metadata
├── .github/
│   └── workflows/           # CI/CD for Android APK builds, unit tests, and Web verification
├── LICENSE
└── CONTRIBUTING.md
```

---

## Products in This Monorepo

### 01 · FOUND Android App (`android/found-android`)
- **Stack:** Kotlin, Jetpack Compose, Material 3, Clean Architecture + MVVM, Coroutines/Flow, Hilt, Room, DataStore, Android BLE APIs, Google Play Services Location, Foreground Service, WorkManager, Navigation Compose.
- **Core Destinations:** `Protect` (1-second status + protection health), `Find` (Left/Right/Case/Everything router → Hunt Mode or Last Known Detective), `History` (filterable Room memory timeline), plus `Devices` & `Hardware Reality Lab`.
- **Anti-Spam Engine:** Debouncing, hysteresis, cooldowns, intentional separation (`I'm leaving it here`, `Single-ear mode`, `Travel mode`), and combined multi-object alerts.

### 02 · FOUND Web Experience (`website/found-web`)
- **Stack:** Next.js App Router, TypeScript, Tailwind CSS, Motion, Lucide, Playwright.
- **Design System:** Porcelain (`#F4F0E8`), Carbon (`#191817`), Signal (`#C65D32`), Safe (`#1E8E5A`) with optical display typography and interruptible spring physics.
- **Includes:** Product storytelling, interactive custody & Hunt Mode simulator, privacy architecture, transparent APK download with SHA-256 verification, installation guide, and honest FAQ.

---

## Quick Start

### Android App
```bash
cd android/found-android
./gradlew testDebugUnitTest assembleDebug
```
Debug APK output: `android/found-android/app/build/outputs/apk/debug/app-debug.apk`

### Website
```bash
cd website/found-web
npm install
npm run dev
```
