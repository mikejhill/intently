#!/usr/bin/env bash
# Regenerates every brand raster and outlined wordmark from icon.svg and src/wordmark-*.svg.
# Needs Inkscape 1.x and ImageMagick 7 on PATH, and the Roboto Bold font installed.
set -euo pipefail
cd "$(dirname "$0")"

for theme in light dark; do
  inkscape "src/wordmark-$theme.svg" --export-text-to-path --export-plain-svg \
    --export-filename="wordmark-$theme.svg"
  inkscape "wordmark-$theme.svg" --export-type=png --export-width=1580 --export-filename="wordmark-$theme.png"
done

for size in 16 24 32 48 64 128 256 512; do
  inkscape icon.svg --export-type=png --export-width="$size" --export-filename="icon-$size.png"
done

# 1280x640 social preview: the light wordmark centred on a light background.
magick -size 1280x640 xc:'#F7F7FB' \( wordmark-light.png -resize 1040x \) -gravity center \
  -composite social-preview.png

