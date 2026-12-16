# Automation

Activity Workbench runs launches for other apps through `LaunchTrampolineActivity`, an
exported activity with no UI. Pinned shortcuts use it, and so can automation apps and `adb`.

## Contract

Send action `io.github.mikejhill.activityworkbench.action.LAUNCH` to component
`io.github.mikejhill.activityworkbench/.app.LaunchTrampolineActivity` with exactly one of these
extras:

| Extra | Type | Meaning |
| --- | --- | --- |
| `saved_launch_id` | long | Run a saved launch. The run is recorded in its history. |
| `intent_uri` | string | Send an `intent:` URI, as `Intent.toUri(Intent.URI_INTENT_SCHEME)` writes it. |

With `intent_uri`, the string extra `mode` names how to send it: `START_ACTIVITY` (default),
`SEND_BROADCAST`, or `START_SERVICE`.

A `VIEW` intent for `activityworkbench://launch/<id>` also runs saved launch `<id>`. The filter
has no `BROWSABLE` category, so web pages cannot trigger it.

## Rules

- Start-for-result becomes a plain start: there is no caller to return the result to.
- Intents that target Activity Workbench's own components are refused.
- URI grant flags are stripped from `intent_uri` launches, so a caller cannot borrow Activity
  Workbench's URI access.
- Failures show a toast with the reason. The trampoline then finishes.

## Examples

Run saved launch 12:

```sh
adb shell am start -a io.github.mikejhill.activityworkbench.action.LAUNCH \
  -n io.github.mikejhill.activityworkbench/.app.LaunchTrampolineActivity --el saved_launch_id 12
```

Open Wi-Fi settings through an intent URI:

```sh
adb shell am start -a io.github.mikejhill.activityworkbench.action.LAUNCH \
  -n io.github.mikejhill.activityworkbench/.app.LaunchTrampolineActivity \
  --es intent_uri "'intent:#Intent;action=android.settings.WIFI_SETTINGS;end'"
```
