# Brand

**Intently**: find, inspect, and send Android intents with close attention. See
[decision 0001](../decisions/0001-name-the-project-intently.md) for how the name was chosen.

## The Mark

An arrow sent through the opening of a target ring: an intent reaching inside an app. It is
three strokes of one width on a rounded square, so it reads at 16 px and in one color, which
Android uses for themed (monochrome) icons.

## Assets

| File | Use |
| --- | --- |
| `icon.svg` | Master. Every other file is generated from it |
| `src/wordmark-light.svg`, `src/wordmark-dark.svg` | Wordmark sources with live text |
| `wordmark-light.svg`, `wordmark-dark.svg` | Icon plus name, text outlined, for light and dark surfaces |
| `wordmark-light.png`, `wordmark-dark.png` | 2x raster wordmarks |
| `icon-<size>.png` | Transparent exports at 16, 24, 32, 48, 64, 128, 256, and 512 px |
| `social-preview.png` | 1280x640 repository social image |

The app's launcher icon is a copy of the mark as an Android vector:
`intently-app/src/main/res/drawable/ic_launcher_foreground.xml` (foreground and monochrome
layers), with the tile color in `intently-app/src/main/res/values/colors.xml`. Update both when
the mark changes.

## Design Rules

| Element | Value |
| --- | --- |
| Accent (tile) | `#4A5BD4`. White on it is 5.6:1; against `#FFFFFF` it is 5.6:1 and against `#121212` 3.3:1 |
| Mark | `#FFFFFF`, 44-unit strokes with round caps and joins on a 512-unit grid |
| Wordmark text | Roboto Bold. `#1C1B1F` on light surfaces, `#F4F3F7` on dark |
| Name | "Intently" in prose and UI; `intently` for packages, modules, and commands |

Dark variants change only the wordmark text color. Never edit exports by hand.

## Regenerate

Needs Inkscape 1.x, ImageMagick 7, and the Roboto Bold font:

```sh
docs/brand/generate.sh
```
