# Architecture

Activity Workbench follows ports and adapters around pure Kotlin core modules. The
`activity-workbench-architecture-tests` module checks these rules on every build.

## Layers

| Layer | Modules | May depend on |
| --- | --- | --- |
| Intent model | `core-intent`, `core-catalogue` | Nothing but the Kotlin standard library and kotlinx.serialization |
| Domain | `core-domain` | Intent model |
| Application | `core-application` | Domain and intent model |
| Adapters | `data-*`, `platform-*` | Application, domain, and intent model |
| Features | `feature-*` | Application, domain, and intent model |
| Composition root | `app` | Everything |

Every module's package is derived from its name: `activity-workbench-core-intent` owns
`io.github.mikejhill.activityworkbench.core.intent`.

## Decisions

- **Pure-Kotlin intent codec.** `Intent.toUri` and `Intent.parseUri` need a device or
  Robolectric. The core codec writes and reads the same `intent:` format on the JVM, so the
  editor's import, export, and `am` rendering are fast unit tests. Platform `Intent` objects are
  built only in `platform-launcher`.
- **Action probes instead of manifest parsing.** `PackageManager` does not expose intent
  filters. The index asks `queryIntentActivities` and friends for a fixed list of common actions
  and records which components answer. Parsing each APK's binary manifest is planned for
  Phase 2.
- **Manual dependency injection.** `AppContainer` builds the graph by hand. A framework is not
  worth it at this size.
- **Room for the index.** The component index is rebuilt incrementally from package stamps
  (version code and last update time), so a refresh only rescans packages that changed.
- **Catalogue in the repository.** Catalogue JSON lives in `catalogue/` and is copied into the
  APK's assets at build time, so contributors edit data without touching Kotlin.
