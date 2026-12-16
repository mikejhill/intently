# Activity Workbench

An open-source Android tool for finding, inspecting, and launching the activities, services,
and broadcast receivers that installed apps expose. It is an alternative to apps such as
Activity Launcher, built for current Android releases only.

- **Search every component.** A local index of every installed app's activities, services, and
  receivers, refreshed when packages change, with filters for exported, launcher, and system
  components.
- **Inspect apps.** Version, minimum and target SDK, installer, signing certificate SHA-256, and
  requested permissions.
- **Build any intent.** Action, data, MIME type, categories, typed extras, and flags. Start an
  activity, start one for a result and see the result code and extras, send a broadcast, or
  start a service.
- **Move intents in and out.** Import and export `Intent.toUri` strings and `adb shell am`
  commands.
- **Keep what works.** Saved launches with names, tags, favourites, and history, and pinned
  home-screen shortcuts for any of them.
- **Start from a catalogue.** A community-edited [catalogue](catalogue/README.md) of known
  intents, starting with the `android.settings.*` screens, bundled with the app and shown in
  search.

Activity Workbench needs no root, no Google Play Services, and no network access.

## Requirements

| Item | Version |
| --- | --- |
| Device | Android 12 (API 31) or later |
| Build JDK | 21 |
| Android SDK | Platform 37 and current build tools |

## Build

1. Install JDK 21 and the Android SDK, and point the build at the SDK with either the
   `ANDROID_HOME` environment variable or a `local.properties` file containing
   `sdk.dir=<path to the SDK>`.
2. Build the debug APK:

   ```sh
   ./gradlew assembleDebug
   ```

   The APK is written to
   `activity-workbench-app/build/outputs/apk/debug/activity-workbench-app-debug.apk`.
3. Install it on a connected device:

   ```sh
   adb install -r activity-workbench-app/build/outputs/apk/debug/activity-workbench-app-debug.apk
   ```

Run every check the CI runs, including ktlint, detekt, Android Lint, and all JVM-hosted tests:

```sh
./gradlew verifyAll
```

## Permissions

| Permission | Why |
| --- | --- |
| `QUERY_ALL_PACKAGES` | Listing every installed app's components is the app's purpose. |

Google Play restricts `QUERY_ALL_PACKAGES` to apps whose core purpose needs it. A Play release
will need a declaration for it.

## Automation

Pinned shortcuts and automation apps run launches through an exported trampoline activity. See
[docs/automation.md](docs/automation.md) for the contract and `adb` examples.

## Project Layout

| Module | Contents |
| --- | --- |
| `activity-workbench-core-intent` | Pure-Kotlin intent model, `intent:` URI codec, and `am` command renderer and parser |
| `activity-workbench-core-catalogue` | Catalogue entry model and JSON parser |
| `activity-workbench-core-domain` | Components, packages, saved launches, and launch outcomes |
| `activity-workbench-core-application` | Use cases and the ports they need |
| `activity-workbench-core-testing` | In-memory fakes for every port |
| `activity-workbench-data-storage` | Room database for the index, saved launches, and history |
| `activity-workbench-platform-packages` | `PackageManager` scanning and package-change monitoring |
| `activity-workbench-platform-launcher` | Sending intents, with preflight checks and error classification |
| `activity-workbench-platform-shortcuts` | Pinned shortcuts and the trampoline contract |
| `activity-workbench-feature-*` | Compose screens and view models |
| `activity-workbench-app` | Composition root, navigation, and the trampoline activity |
| `activity-workbench-architecture-tests` | Konsist rules for layers and module naming |
| `catalogue/` | The community intent catalogue and its JSON schema |

See [docs/architecture.md](docs/architecture.md) for the layering rules and decisions.

## Roadmap

### Phase 1: Launcher and Intent Editor

Done in this first release: component index, search and filters, app details, intent editor,
`intent:` and `am` import and export, saved launches, pinned shortcuts, and the bundled
catalogue.

### Phase 2: Deeper Introspection

- Parse each APK's binary manifest to show real intent filters, per-component permissions, and
  metadata, replacing today's action probes.
- Ordered broadcasts with result data, and content provider queries.
- Home-screen widgets and a Quick Settings tile for saved launches.
- Mark catalogue entries verified per device and Android release.

### Phase 3: Diagnostics and Distribution

- Package and component diagnostics: enabled state, default handlers, and app links.
- Optional, opt-in elevated access through Shizuku for components a normal app cannot reach.
- Reproducible release builds, F-Droid metadata, and a Google Play listing.

## Contributing

Catalogue additions are the easiest place to start: see [catalogue/README.md](catalogue/README.md).
For code, run `./gradlew verifyAll` before opening a pull request.

## License

[Apache License 2.0](LICENSE).
