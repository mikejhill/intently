# 0001: Name the Project Intently

- **Status:** Accepted
- **Date:** 2026-12-16

## Context

The working name "Activity Workbench" described the first screen, not the product. It is long,
generic, close to "Activity Launcher" and "Activity Manager" in the same space, and it
undersells services, broadcasts, the catalogue, and automation. The name had to change before
the first release, while a rename is still cheap.

## Criteria

- Says what the app does: works with Android intents, deliberately and precisely
  ([philosophy](../design/philosophy.md) P2, "Send Exactly What You See").
- Short, easy to spell after hearing it once, searchable alongside "Android".
- No same-space Android app, GitHub project, or F-Droid package with the name.
- Works as a lowercase package and module prefix (`intently-core-intent`,
  `io.github.mikejhill.intently`).

## Decision

**Intently.** An intent is the unit the app finds, builds, and sends, and "intently" (with close
attention) is how it treats them: the editor shows exactly what Android receives, and every
failure gets a reason. Three syllables, an ordinary English word, and nothing else in the
Android tools space uses it.

Availability checks on 2026-12-16 found no Android app named Intently on Google Play, F-Droid,
or GitHub, and the `mikejhill/intently` repository name was free. The `intently.app` and
`intently.dev` domains are registered by others; the project does not need a domain, since its
package namespace is `io.github.mikejhill`.

## Rejected Finalists

| Name | Why Not |
| --- | --- |
| Activity Workbench | Long, generic, and close to existing activity launchers |
| Switchboard | Strong metaphor, but a dozen Android projects and several products already use it |
| Sidedoor | Free, but suggests a security back door, which misleads users and store reviewers |
| Missive | An established email app on Google Play |
| Hatch | Too generic to search for |

## Consequences

- Modules, packages, the application ID (`io.github.mikejhill.intently`), the trampoline
  action, and the deep-link scheme (`intently://`) all use the new name.
- The GitHub repository is renamed to `mikejhill/intently`. GitHub redirects the old URL.
- No release had shipped, so no installed copies or saved data carry the old ID.
