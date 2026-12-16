# Philosophy

Every scope, architecture, UX, and naming decision traces to a principle here. Change a
principle on purpose, with a decision record in `docs/decisions/`, never by drift.

## Core Purpose

**Who it is for:** Android power users, developers, and testers who need to reach screens,
services, and broadcasts that apps expose but do not link to: hidden settings pages, debug
activities, OEM tools, deep links, and automation targets.

**The problem:** Existing launchers list activities but hide what they send, explain failures
with a generic toast, and stop at "tap to open". Developers fall back to `adb shell am`, which
needs a computer and offers no discovery. Nothing on the phone lets you find a component, see
how to call it, build the exact intent, and keep it once it works.

**The promise:** Find any component on your phone, see exactly what it takes, send exactly the
intent you mean, and keep what works.

## Principles

### P1. One Search Away

Every installed component is in a local index that answers as you type. The index refreshes
itself when packages change and rescans only what changed. This rules out live
`PackageManager` queries on each keystroke and any feature that makes the user wait on a
network.

### P2. Send Exactly What You See

What the editor shows is exactly what Android receives, and every export (`intent:` URI, `am`
command, JSON) describes the same intent. Nothing is added behind the user's back. When a
format cannot carry part of an intent, the export says what it left out instead of dropping it
quietly. This rules out "smart" defaults that change the intent without showing it.

### P3. Explain Every Failure

A failed launch names the reason (not exported, needs a permission, disabled, not found, no
handler, or refused by the system) and what the user can do about it. Information that is
inferred rather than read is labelled as inferred, and unverified catalogue entries say so.
This rules out generic "Something went wrong" messages and confident claims the app cannot
back up.

### P4. No Borrowed Power

The app works without root, Shizuku, or `adb`, and it never lends its own access to other
apps. The exported trampoline refuses the app's own components, strips URI grant flags, and
cannot be triggered from a web page. Elevated access, if it ever comes, is opt-in and clearly
marked. This rules out features that need root to be useful and any path that lets another app
act with this app's permissions.

### P5. Private and Offline

The app has no network permission, no analytics, no ads, and no Google Play Services. The
index, saved launches, and history stay on the device. This rules out cloud sync, crash
reporters that phone home, and proprietary SDKs, and it keeps the app eligible for F-Droid.

### P6. Current Android Only

The app targets the newest Android release and supports back to Android 12 (API 31), and no
further. It uses the platform as it is today, such as Material You dynamic color and
`PackageManager`'s current APIs, instead of compatibility shims. This rules out support for
old releases that would hold the code and the UX back.

### P7. Knowledge Is Shared Data

What the community knows about useful intents lives in the `catalogue/` folder as
schema-checked JSON, editable without touching Kotlin, and reviewed like code. Each entry says
which Android releases and manufacturers it applies to and whether anyone verified it. This
rules out hard-coding known intents in source and accepting entries that cannot be checked.

### P8. Keep What Works

Any intent that worked once can be saved, tagged, starred, pinned to the home screen, or run
from automation apps, and its history shows when it last worked. The common path, from search
result to launch to saved shortcut, takes as few taps as possible. This rules out one-shot
tools that make the user rebuild the same intent twice.

## Architecture

Ports and adapters around pure Kotlin core modules. The full layer rules and decisions are in
[../architecture.md](../architecture.md).

| Layer | Modules | Role |
| --- | --- | --- |
| Intent model | `core-intent`, `core-catalogue` | Intent specs, `intent:` URI codec, `am` rendering and parsing, catalogue parsing (P2, P7) |
| Domain | `core-domain` | Components, packages, saved launches, launch outcomes (P3) |
| Application | `core-application` | Use cases and the ports they need |
| Adapters | `data-storage`, `platform-*` | Room, `PackageManager`, intent delivery, shortcuts |
| Features | `feature-*` | Compose screens and view models |
| Composition root | `app` | Dependency wiring, navigation, trampoline activity (P4) |

Main flow: package change → index refresh → search → component or catalogue entry → intent
editor → preflight checks → launch → outcome with a reason → save, pin, or export.

## Prior Art

| Tool | What This Project Takes | Why This Project Is Still Needed |
| --- | --- | --- |
| Activity Launcher | Browsing every activity, home-screen shortcuts | It hides the intent it sends, has no intent editor or extras, and covers activities only |
| Activity Manager–style launchers | Per-app component lists, launching non-launcher activities | Little help when a launch fails, and no import or export |
| Intent-building developer tools | Typed extras, flags, broadcasts | They start from an empty form, with no discovery or saved launches |
| `adb shell am` | The exact command format, for import and export | Needs a computer, offers no discovery or history |
| Tasker and MacroDroid | Running intents from automation | Building the intent there is guesswork without a tool to find and test it first |

## Out of Scope

- **Root-only features.** Freezing apps, changing component enabled state, and reading other
  apps' private data (P4).
- **App management.** Installing, uninstalling, backing up, or clearing data. System settings
  already does this.
- **Network features.** Cloud sync, online catalogue downloads, telemetry, and ads (P5).
- **Releases before Android 12** (P6).
- **Automation engine.** Triggers, conditions, and scheduling belong in automation apps. This
  app exposes launches to them instead (P8).
- **Exploit or bypass tooling.** Reaching components Android protects from normal apps
  without the user's explicit, elevated grant (P4).
