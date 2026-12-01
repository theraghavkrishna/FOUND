# FOUND — Product & Architecture Specification (v1 MVP)

> **Promise:** *Never lose your earbuds again.*  
> **Core Shift:** Losing TWS earbuds is not a GPS problem—it is a **chain-of-custody and state-management problem** across three independent physical objects (`Left Earbud`, `Right Earbud`, `Charging Case`) and one moving owner (`Phone`).

---

## 1. System Model & First Principles

FOUND models every TWS setup as a **4-node physical system**:

| Node | Role | Custody Reality |
| :--- | :--- | :--- |
| **Charging Case (`CASE`)** | Home base | Often lacks independent radio/GPS once closed; inferred via last co-location, lid/charge telemetry (when supported), or standalone BLE beacon (when supported). |
| **Left Earbud (`LEFT`)** | Independent movable object | Can be in-ear, in-case, on a surface, or lost independently. |
| **Right Earbud (`RIGHT`)** | Independent movable object | Can be in-ear, in-case, on a surface, or lost independently. |
| **Owner (`OWNER` / Phone)** | Continuous observer | Provides location, motion/step state, time, Bluetooth/BLE scans, and notification delivery. |

### 1.1 Object State Model (Per Component)
Each component (`LEFT`, `RIGHT`, `CASE`) maintains an independent custody record:
- `custody_state`:
  - `IN_USE` — Actively worn / audio-routed or connected on person
  - `IN_CASE` — Confirmed or strongly inferred inside charging case
  - `WITH_USER` — Detectable nearby, moving with owner
  - `STATIONARY_SEPARATED` — Last detected at an anchor while owner may be moving or stationary
  - `MISSING` — User-flagged or separation timeout expired without reconnection
  - `UNKNOWN` — Never observed / insufficient device telemetry
- `risk_level`: `SAFE` 🟢 | `AT_RISK` 🟠 | `LOST` 🔴
- `last_seen`: `{ timestamp, lat, lng, place_label, rssi, motion_context, source }`
- `suppression`: `{ mode: NONE | KEEPING_HERE | TRUSTED_ZONE | SINGLE_EAR | TRAVELLING, expires_at }`

---

## 2. Telemetry Reality & Capability Ladder

Because earbuds vary drastically in what OS APIs (Android/iOS) and Bluetooth profiles expose, FOUND **never lies** and degrades gracefully across 5 capability tiers:

| Tier | Capability | What OS / Hardware Exposes | What FOUND Delivers |
| :--- | :--- | :--- | :--- |
| **Level 1: Memory** | Universal baseline (all TWS) | Classic BT ACL connect/disconnect, audio route changes, phone GPS & motion at event time | Event timeline, Last Known Location, "Put-down" memory, walk-away inference, detective search checklist |
| **Level 2: Nearby Detection** | Most BLE-advertising TWS | Periodic BLE scan RSSI / presence when lid open or bud outside case | Proximity confidence (`Very Close`, `Nearby`, `Weak`), separate bud vs. set awareness |
| **Level 3: Active Hunting** | Supported BLE buds | Continuous live RSSI stream + rolling signal smoothing | Guided Hunt Mode (`Getting Stronger`, `Weakening`, `Hold & Check Around You`) |
| **Level 4: Ring Device** | Model-dependent (Fast Pair / vendor / media-route fallback) | Native chime command or max-volume audio ping (only when safe/not in-ear) | Audible ping for misplaced bud outside ear |
| **Level 5: Network Finding** | Future / ecosystem | Google Find Hub / Apple Find My / crowd network | Out of MVP scope (deferred to v2) |

### Critical Engineering Guardrail: Case-Closure vs. True Drop
On many generic TWS models, putting **both** earbuds in the case and closing the lid causes an immediate Bluetooth disconnect—which looks identical at the ACL layer to walking out of range or earbuds powering off.
FOUND distinguishes these via **transition heuristics**:
1. **Before disconnect:** Did the battery/charging flag flip, or did media pause + quick disconnect occur while the user was **stationary**? → Infer likely `IN_CASE` (Low risk, silent).
2. **During/after disconnect:** Did the user **start walking** within 30–180s after disconnect, or did only **one** bud drop while the other stayed connected? → Escalate risk to `AT_RISK`.

---

## 3. Exact Edge-Case & State Matrix

| ID | Real-World Situation | System Signals | Risk Level | Product Behavior |
| :--- | :--- | :--- | :--- | :--- |
| **A** | **One bud in ear, other in case** | 1 bud active; 2nd bud reports charging/in-case (or single-bud session started normally) | 🟢 `SAFE` | **Silent.** Home shows `1 in use · 1 in case`. |
| **B** | **One bud in ear, other sitting on desk** | 1 bud active; 2nd bud disconnected without `in_case` signal | 🟠 `AT_RISK` | **Grace period (2–3 min)** while stationary -> Gentle check-in. If owner starts **walking away** -> Immediate separation warning. |
| **C** | **Bud(s) in ear, case left on desk** | Buds connected; case BLE/last-co-location anchor stationary while owner moves > ~40–80m away (if case observable) OR case reminder if user selected single/active-session tracking | 🟠 `AT_RISK` | **Left-behind alert:** *"Charging case may be at your desk"* + `[ Turn Back ]` / `[ I Left It On Purpose ]`. |
| **D** | **Split-device (L in ear, R on bed, Case in bag)** | Independent state per part (`L: IN_USE`, `R: SEPARATED`, `CASE: STATIONARY`) | 🟠/🔴 `AT_RISK` -> `LOST` | Home breaks down **each part's exact status and last clue**. Find screen isolates only the missing piece(s). |
| **E** | **Both buds removed, left on table, user walks away** | Audio stops -> disconnect (no charging confirmation) -> motion transitions `STILL` -> `WALKING` | 🟠 -> 🔴 | Silent while sitting -> Quiet reminder at grace threshold -> **High-priority walk-away alert** before user leaves building. |
| **F** | **Put down nearby, forgot where** | Bud disconnected recently at current location; owner still at same place | 🟠 `AT_RISK` | No panic alarm. Inside app: **"Put-down memory"** card (`12:42 PM · Study Desk · Removed, not detected in case`) + `[ Find Nearby ]`. |
| **G** | **Both buds with user, case missing** | Buds present; case last seen at earlier anchor (e.g., Library) | 🟠/🔴 | Find targets **Charging Case** specifically (`Last seen: Library desk · 42m ago`), not "earbuds connected". |
| **H** | **Case with user, one bud missing** | 1 bud unaccounted for while case/other bud present | 🔴 `LOST` | Specific prompt: *"Your right earbud is missing"* -> Hunt Mode (if detectable) or Last Known. |
| **I** | **Everything lost together** | No BLE/BT signal for any part | 🔴 `LOST` | Transitions cleanly to **Lost Mode**: Last Known Map + Movement Reconstruction + Search Checklist. Zero fake radar. |
| **J** | **Inside bag, couch, blanket, clothes** | Weak/fluctuating BLE RSSI detected locally | 🔴 `LOST` (Detectable) | **Hunt Mode:** Rolling trend smoothing (`Getting closer` / `Pause & check pockets/underneath`), hides raw noisy dBm by default. |
| **K** | **Trusted location / Intentional leave** | User tapped `I'm keeping it here` or inside saved Trusted Place (e.g., Home Desk) | 🟢 `SAFE` (Suppressed) | Warnings suppressed for chosen duration (e.g., 4h, Today, Always here). Resumes automatically on manual clear or expiration. |
| **L** | **Phone Bluetooth turned off / Airplane mode** | System BT adapter disabled by user | ⚪ `PAUSED` | Record pre-off state snapshot. **Never** fire false "left behind" alerts; show subtle banner inside app only. |
| **M** | **Phone battery critical / reboot** | OS low-power or shutdown broadcast | ⚪ `SNAPSHOT` | Persist latest state + location immediately to local storage before OS suspends app. |
| **N** | **User in vehicle / transit** | Activity = `IN_VEHICLE` | 🟢/🟠 | `Travelling` / transit filter relaxes spurious micro-separation alerts unless device drops mid-stop. |

---

## 4. Notification Intelligence Engine

**Core Rule:** *Only interrupt when the cost of not interrupting exceeds the cost of interrupting.*

### 4.1 Risk Scoring Inputs
1. **Custody Delta:** Unconfirmed removal (`not IN_CASE`) vs. confirmed storage.
2. **Motion Vector:** `STATIONARY` (low urgency) vs. `WALKING_AWAY` (high urgency) vs. `IN_VEHICLE`.
3. **Distance / Signal Decay:** RSSI dropping monotonically + GPS displacement from last-seen anchor (> 35m–60m).
4. **Context & History:** Trusted zone active? User dismissed similar alert in last 30 mins? Sensitivity profile (`Quiet`, `Balanced`, `Protective`).

### 4.2 Escalation Ladder
| Stage | Condition | Channel | Copy Pattern |
| :--- | :--- | :--- | :--- |
| **Stage 0 (Silent)** | Normal use, `IN_CASE`, or `STATIONARY` < grace period | None | — |
| **Stage 1 (Gentle)** | Unreturned bud while stationary past grace window (`Protective` or long `Balanced`) | Silent / low-priority banner | *"Right earbud is still outside its case"* (`[ Keeping it here ]` · `[ Remind later ]`) |
| **Stage 2 (Actionable Warning)** | User begins walking away from unstored bud or case | Standard push + subtle haptic | *"You may be leaving your right earbud behind — last detected near Study Desk."* (`[ Turn Back ]` · `[ Intentional ]`) |
| **Stage 3 (Urgent)** | Distance > ~80m and still moving away (not suppressed) | High-priority alert | *"Left behind: Right earbud was last detected 2 min ago at Study Desk."* |

### 4.3 Anti-Annoyance Guarantees
- **Cooldown:** Max 1 separation alert per incident unless user taps `[ Remind me ]`.
- **Instant Suppression:** Tapping `[ I'm keeping it here ]` silences that part at that anchor immediately and teaches future suggestions.
- **No Technical Jargon:** Never say `"ACL_DISCONNECTED"` or `"BLE GATT timeout"`. Always translate into physical meaning.

---

## 5. Exact User Journeys

### Journey 1: < 60-Second Onboarding
1. **Promise Screen:** *"Never lose your earbuds again."* Subcopy: *"We remember where you last had them and warn you before you walk away."* -> `[ Protect My Earbuds ]`
2. **Device Discovery:** Auto-lists currently paired/connected audio devices + `[ Pair New ]` -> User taps their earbuds (e.g., *Sony WF-1000XM5* or *My Earbuds*). System auto-detects capability tier (Level 1–4) silently.
3. **Protection Level:**
   - `Quiet` — Warn only on high-confidence walk-aways.
   - `Balanced` *(Recommended)* — Warn when something appears left behind.
   - `Protective` — Earlier reminders when buds stay out of case.
4. **Just-in-Time Permissions:** Asked only with plain-language reason (`Location` = remember last place; `Notifications` = warn before you walk away; `Bluetooth/Nearby` = detect proximity). -> Lands directly on calm **Protect** Home.

### Journey 2: Prevention (Walk-Away Catch)
1. User removes Right earbud at cafe table, leaves it beside laptop, walks toward exit.
2. Phone detects `STILL -> WALKING` transition + > 40m displacement from Right earbud's last-seen anchor (or disconnection without case return).
3. Lock-screen notification fires with 2 one-tap actions: **`Turn Back`** / **`Keeping It There`**.
4. Tapping **`Turn Back`** opens **At-Risk Sheet** showing: Right earbud -> `Last seen 1m ago · Blue Tokai Cafe` + `[ Find Nearby ]` / `[ Directions ]`.
5. Once user returns and puts bud back in ear/case -> Risk returns to `SAFE` 🟢; timeline logs `"Prevented potential loss"`.

### Journey 3: Recovery ("I Lost Something")
1. User opens app -> taps **`Find`** tab (or **`Find Missing`**).
2. **Part Selector:** *"What are you looking for?"* -> `[ Left Earbud ]`, `[ Right Earbud ]`, `[ Charging Case ]`, `[ Everything ]`.
3. **Branching by Detectability:**
   - **If detectable nearby (BLE signal active):** Launches **Hunt Mode** directly — directional trend feedback (`Signal getting stronger`, `Pause and check surfaces/pockets`, `Very close`) + `[ Play Sound ]` (if Level 4 supported).
   - **If NOT detectable:** Launches **Detective Last-Known View** — honest uncertainty radius map + timeline reconstruction (`2:10 PM Hostel` -> `2:20 PM Walked` -> `2:24 PM Lost Signal`) + interactive **Search Checklist** (`Pockets`, `Backpack inner zip`, `Charging case`, `Bed/blanket`, `Under desk`).

---

## 6. MVP Scope (Strict v1 Cutline)

| Feature | In MVP | Notes |
| :--- | :---: | :--- |
| Add & identify earbuds + capability detection | ✅ | Works with any Bluetooth TWS; upgrades automatically if BLE/vendor data exists |
| Independent `Left` / `Right` / `Case` state model | ✅ | With honest `"Inferred"` vs `"Confirmed"` labeling |
| 3-State Risk Engine (`SAFE`, `AT_RISK`, `LOST`) | ✅ | Motion + location + connection fusion |
| Smart Walk-Away & Left-Behind Notifications | ✅ | With 1-tap `Turn Back` & `I'm keeping it here` |
| Intentional-Separation Controls ("Safe Mode") | ✅ | Keeping it here, Single-ear mode, Travelling, Trusted Zones |
| Hunt Mode (Live proximity trend + guidance) | ✅ | Shown **only** when genuinely detectable |
| Detective Recovery (Last Known + Route Timeline + Checklist) | ✅ | Shown when unreachable |
| Event History Timeline | ✅ | Searchable, filterable by part/state |
| Audible Ring | ⚠️ | Only when supported safely (not in-ear) |
| Crowd-sourced network / Cloud sync / Accounts | ❌ | Local-first privacy; no login friction in MVP |
| AI Chatbot / Gamification / 37-metric dashboard | ❌ | Explicitly excluded |

---

## 7. Screen-by-Screen UI Architecture

Navigation consists of **exactly 3 bottom tabs**:
1. **`Protect`** (Default Home — peace of mind + live custody state)
2. **`Find`** (Part-specific recovery router)
3. **`History`** (Chronological memory timeline)

### Screen 1: `Protect` (Home — Safe State)
- **Header:** Device selector pill (`My Earbuds ▾`) + subtle `Protection: Balanced` badge.
- **Hero Status Card:** Calm minimal visual of Case + Left + Right.
  - Status pill: `ALL SAFE` (Muted Emerald).
  - Human summary: *"1 in use · 1 in case"* or *"Everything safely stored"*.
  - Confidence microcopy: *"Last detected just now · Everything accounted for."*
- **3-Part Custody List (Compact):**
  - `Left Earbud` — `In use` (With you)
  - `Right Earbud` — `In case` (Safely stored)
  - `Charging Case` — `With you` (Last confirmed 2m ago)
- **Quick Context Controls ("Safe Mode" strip):**
  - `[ I'm leaving something here ]` · `[ Single-ear mode ]` · `[ Travelling ]`
- **No clutter:** No live map, no radar, no dBm numbers when `SAFE`.

### Screen 2: `Protect` (At-Risk Banner / Sheet)
- Triggered automatically when risk = `AT_RISK` 🟠.
- **Warm Amber Card:** *"Something may be left behind"*
  - Highlights **only** the exposed part (e.g., `Right Earbud · Outside case · Last near Study Desk · 2m ago`).
- **3 Clear Actions:**
  - Primary: **`Go Back / Navigate`**
  - Secondary: **`Find Nearby`**
  - Quiet/Dismiss: **`I'm Keeping It There`** (creates temporary/location exception)

### Screen 3: `Find` (What Are You Missing?)
- **Prompt:** *"What are you looking for?"*
- **4 High-Tap-Target Cards:**
  1. **Left Earbud** — Last seen timestamp & place + live reachability pill (`Nearby` or `Offline`)
  2. **Right Earbud** — Last seen timestamp & place
  3. **Charging Case** — Last seen timestamp & place
  4. **Everything** — Find the whole set
- Tapping any card routes immediately to **Screen 4 (Hunt Mode)** if reachable, or **Screen 5 (Last Known Detective)** if unreachable.

### Screen 4: `Hunt Mode` (Detectable Nearby)
- **Top Status:** `RIGHT EARBUD · DETECTED NEARBY`
- **Central Pulse Ring (Organic, not sci-fi radar):** Expands/contracts smoothly with smoothed signal trend; color shifts cool slate -> warm teal -> bright emerald as signal rises.
- **Actionable Guidance Banner (Primary focal point):**
  - `"Signal getting stronger — keep moving this way."`
  - `"Signal stable & strong — pause and check surfaces, pockets, or under blankets."`
  - `"Signal weakened — step back to where you were 10 seconds ago."`
- **Honest Signal Meter:** Qualitative scale (`Weak` — `Moderate` — `Strong` — `Very Close`), never fake `"1.4m"`.
- **Footer Actions:** `[ Play Sound ]` *(when supported)* · `[ Switch to Last Known Location ]`

### Screen 5: `Last Known & Detective Recovery` (Unreachable)
- **Honest Header:** *"Right earbud isn't currently reachable"*
- **Uncertainty Map Card:** Soft shaded radius circle (not a false pinpoint) + `Last detected 12:42 PM · ~38 min ago · Student Lounge`.
- **Likely Search Areas (Ranked by movement trace):**
  1. `Hostel Room` (*Strong possibility — last confirmed detection*)
  2. `Walking Route` (*Possible — signal dropped shortly after departure*)
  3. `Classroom` (*Check next — arrival window*)
- **Interactive Search Checklist:** Checkable items (`Pockets`, `Bag compartments`, `Inside charging case`, `Under desk`, `Bed & blanket`) persisted per recovery session.
- **Actions:** `[ Get Directions ]` · `[ Scan Again Nearby ]`

### Screen 6: `History` (Memory Timeline)
- **Filter Chips:** `All`, `Warnings`, `Left`, `Right`, `Case`
- **Chronological Feed (Grouped by Today / Yesterday / Earlier):**
  - `12:47 PM · Signal Lost` — *Right earbud unreachable near Main Gate.*
  - `12:46 PM · Alert Sent` — *Warned about potential walk-away.*
  - `12:42 PM · Study Desk` — *Right earbud removed. Not detected in case.*
  - `11:30 AM · Study Desk` — *Both earbuds safely stored in case.*

---

## 8. Visual Design System ("Calm Precision")

The aesthetic should feel like **Nothing OS meets Apple Find My & Teenage Engineering clarity**—quiet, tactile, ultra-legible under panic, zero visual noise.

### 8.1 Color Tokens
| Token | Light Mode | Dark Mode (Primary Recommended) | Usage |
| :--- | :--- | :--- | :--- |
| `bg.canvas` | `#F7F8FA` | `#0B0D10` | App background |
| `bg.surface` | `#FFFFFF` | `#14171C` | Cards, bottom sheets |
| `bg.elevated` | `#EFF2F6` | `#1C2128` | Pills, quick action chips |
| `text.primary` | `#111418` | `#F3F5F7` | Headlines, device names |
| `text.secondary` | `#5C6573` | `#949EAE` | Timestamps, context clues |
| `state.safe` | `#129A63` | `#2BD98E` | `ALL SAFE` badge, confirmed custody |
| `state.risk` | `#D97706` | `#F5A623` | `AT RISK` warnings, separated items |
| `state.lost` | `#DC2626` | `#FF5A5F` | `LOST` state, urgent recovery |
| `accent.hunt` | `#0EA5E9` | `#38BDF8` | Active proximity / Hunt Mode pulse |

### 8.2 Typography & Hierarchy
- **Primary Sans:** `Inter` / `SF Pro` / `Plus Jakarta Sans` (clean geometric readability)
- **Tabular Monospace (`JetBrains Mono` / `SF Mono`):** Used strictly for timestamps (`12:42 PM`) and relative elapsed times (`2m ago`).
- **Type Scale:**
  - `Hero Status`: `28px` Semibold (`-0.02em` tracking)
  - `Section Title`: `18px` Semibold
  - `Card Title`: `16px` Medium
  - `Context Clue`: `14px` Regular (`1.45` line height)
  - `Micro Badge`: `12px` Medium uppercase/pill

### 8.3 Layout, Tactility & Motion
- **Radius:** `20px` cards, `14px` action buttons, `999px` status pills.
- **Panic-Proof Tap Targets:** Minimum `52px` height for all primary actions (`Turn Back`, `Find Nearby`, `Play Sound`).
- **Motion Language:**
  - `SAFE` state: Static, zero distracting animation.
  - `AT_RISK` state: Single gentle entrance slide; no flashing red strobe.
  - `HUNT MODE`: `60fps` spring-interpolated pulse tied directly to smoothed RSSI delta (`400ms` easing) + subtle tactile haptics (`light` on improving, `medium` when `Very Close`).
- **Copywriting Principles:**
  1. **State physical facts, never guesses:** *"Last detected near Study Desk"* instead of *"Your earbud is at Study Desk."*
  2. **Name the part:** Always specify `Left earbud`, `Right earbud`, or `Charging case`.
  3. **Calm voice:** Informative, reassuring, concise (< 12 words per notification title).
