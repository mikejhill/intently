# UX Contract

Every promise Intently makes to its users, and the tests that prove it. Add the row and its test
in the same change as the behavior. A row whose evidence says **Gap** is a promise without a
test: a bug in this contract, to be closed by a UI test.

| ID | Promise | Evidence |
| --- | --- | --- |
| UX-01 | After the first refresh, every installed app's components are searchable without waiting on the system again. | `RefreshIndexTest`: `first refresh indexes every package` |
| UX-02 | Installing, updating, or removing an app updates search without a manual refresh, and only changed apps are rescanned. | `RefreshIndexTest`: `later refreshes rescan only changed packages and drop removed ones`, `a package refresh removes an uninstalled package` |
| UX-03 | Typing several words finds entries that contain every word, in any order. | `SearchComponentsTest`: `matching needs every word somewhere in the entry`; `RoomRepositoriesTest`: `search matches every word and honours filters` |
| UX-04 | Catalogue entries for other manufacturers or Android releases are not shown. | `SearchComponentsTest`: `hides other manufacturers' entries`; `CatalogueParserTest`: `matches OEM and SDK range` |
| UX-05 | An intent that cannot be sent says why before anything is sent. | `IntentSpecTest`: `an empty intent cannot be sent`, `services need an explicit target`, `duplicate and blank extra keys are problems`; `LaunchIntentTest`: `refuses an invalid intent without calling the launcher` |
| UX-06 | Every field that does not parse is named, not only the first. | `EditorFormTest`: `reports every field that does not parse` |
| UX-07 | An exported `intent:` URI or `am` command describes exactly the intent in the editor, and says what it had to leave out. | `IntentUriCodecTest`: `round trips every type the URI form carries`, `reports URI and string array extras it cannot carry`; `AmCommandTest`: `parses what it renders, including through the adb wrapper` |
| UX-08 | Pasting an `adb shell am` command, an `intent:` URI, or JSON fills the editor. | `EditorFormTest`: `import reads adb commands, intent URIs and JSON` |
| UX-09 | A failed launch names the reason. | `LaunchIntentTest`: `records failures from the launcher`; **Gap**: no device test of each `FailureReason` from `AndroidIntentLauncher` |
| UX-10 | A saved launch reopens exactly as it was saved, and running it is recorded. | `RoomRepositoriesTest`: `saved launches round trip their intent`; `LaunchIntentTest`: `launching a saved launch counts the use` |
| UX-11 | A shortcut to a deleted saved launch fails with a message instead of doing something else. | `LaunchIntentTest`: `a missing saved launch fails cleanly` |
| UX-12 | Other apps cannot use Intently's trampoline to open Intently's own screens or borrow its URI access. | **Gap**: `LaunchTrampolineActivity` needs a Robolectric test |
| UX-13 | Every screen has a designed empty, loading, and error state. | **Gap**: no Compose UI tests yet |

## Visual Design

- **Theme:** Material 3 with dynamic color from the wallpaper, following the system light or dark
  mode, including live changes. The brand accent `#4A5BD4` appears only in the launcher icon and
  brand assets, never as an override of dynamic color.
- **Type:** the Material 3 type scale. Package names, component names, actions, and commands use
  the monospace style so they read as data.
- **Spacing:** multiples of 4 dp: 4, 8, 12, 16, and 24.
- **Icons:** Material Icons only. App icons come from the apps themselves.
- **Interface text:** Title Case for titles, tabs, buttons, menu items, field labels, and status
  values (`Start Activity`, `Send Broadcast`); sentence case for hints, errors, and outcome
  messages. Data stays as typed: package names, component names, actions, URIs, and extras.
- **Fixed casing:** Intently, Android, adb, `am`, URI, MIME, SDK, SHA-256, ID, JSON, OEM.
