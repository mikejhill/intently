# Catalogue

Known screens and actions that Activity Workbench shows in search, with the extras they take.
Anyone can add entries with a pull request. The app bundles every file in this directory at
build time.

## Layout

| Path | Contents |
| --- | --- |
| `schema/catalogue.schema.json` | JSON Schema for every catalogue file |
| `aosp/` | Platform screens and actions that exist on every Android device |
| `<oem>/` | Screens specific to one manufacturer, such as `samsung/` |

## Entry Fields

| Field | Required | Meaning |
| --- | --- | --- |
| `id` | Yes | Unique across the catalogue. Use the action, or `<oem>.<component>` |
| `label` | Yes | Title Case name shown in search |
| `description` | No | One or two sentences, including caveats |
| `action` / `component` | One of them | The intent action, or `package/Class` |
| `data`, `type`, `categories` | No | Data URI, MIME type, categories |
| `extras` | No | Extras: `key`, `type`, `description`, `required`, `example` |
| `mode` | No | `start_activity` (default), `start_activity_for_result`, `send_broadcast`, `start_service` |
| `oem` | No | `aosp` (default) or a lowercase manufacturer, matched against `Build.MANUFACTURER` |
| `minSdk` / `maxSdk` | No | API level range the entry works on |
| `verified` | No | `true` only after launching it on a real device in that range |
| `tags` | No | Free-form search tags |

Extra types: `string`, `int`, `long`, `boolean`, `float`, `double`, `uri`, `string_array`,
`byte`, `short`, `char`.

## Contributing an Entry

1. Add the entry to the file for its OEM, or create `<oem>/<area>.json` with `"schemaVersion": 1`.
2. Run `./gradlew :activity-workbench-core-catalogue:test`. It parses every file here and fails on
   schema or rule violations (duplicate ids, unknown extra types, invalid examples).
3. Set `verified` to `true` only if you launched it on a device. Say which device and OS version in
   the pull request.
