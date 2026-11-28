#!/usr/bin/env bash
# Syncs core's icons into the app:
#
#   <spectra>/icons/crypto/*.svg → app/src/main/assets/crypto/
#   <spectra>/icons/appicon/     → the launcher icon's layers in app/src/main/res/,
#                                  written by scripts/launcher-icon.py
#
# Both are core's, in the spectra checkout SPECTRA names (absolute or relative
# to this repository's root), where the crypto library is normalized and
# checked against the catalog's artwork names. The app draws each crypto SVG
# as it ships, by its artwork name, so file names stay as they are.
#
# Copies a new or changed crypto SVG, removes one whose source is gone, and
# refuses a source with no SVGs: that is a wrong SPECTRA, not an empty
# library, and syncing it would remove every icon.
#
# --check writes nothing: it fails, naming each file, when the crypto icons or
# the launcher icon's layers are not what this export would write (`make lint`
# runs it).
set -euo pipefail

CHECK=0
case "${1:-}" in
  "") ;;
  --check) CHECK=1 ;;
  *) echo "usage: SPECTRA=<spectra checkout> $0 [--check]" >&2; exit 2 ;;
esac

REPO_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
if [[ -z "${SPECTRA:-}" ]]; then
  echo "error: the icons are core's: set SPECTRA to a spectra checkout" >&2
  exit 2
fi
SPECTRA_ROOT="$(cd "$REPO_ROOT" && cd "$SPECTRA" && pwd)"
SOURCE="$SPECTRA_ROOT/icons/crypto"
APPICON="$SPECTRA_ROOT/icons/appicon"
for src in "$SOURCE" "$APPICON"; do
  if ! compgen -G "$src/*.svg" >/dev/null; then
    echo "error: no icons in $src: SPECTRA must name a spectra checkout" >&2
    exit 2
  fi
done
DEST="$REPO_ROOT/app/src/main/assets/crypto"
RES="$REPO_ROOT/app/src/main/res"

if ((CHECK)); then
  stale=0
  for svg in "$SOURCE"/*.svg; do
    name="$(basename "$svg")"
    if [[ ! -f "$DEST/$name" ]]; then
      echo "  [crypto] missing ${name%.svg}"
      stale=$((stale + 1))
    elif ! cmp -s "$svg" "$DEST/$name"; then
      echo "  [crypto] differs ${name%.svg}"
      stale=$((stale + 1))
    fi
  done
  for svg in "$DEST"/*.svg; do
    [[ -e "$svg" ]] || continue
    if [[ ! -e "$SOURCE/$(basename "$svg")" ]]; then
      echo "  [crypto] extra   $(basename "$svg" .svg)"
      stale=$((stale + 1))
    fi
  done
  if ((stale > 0)); then
    echo "error: $stale crypto icons differ from core's: run make icons SPECTRA=<spectra checkout>" >&2
  else
    echo "crypto icons: match core's library"
  fi
  launcher=0
  python3 -B "$REPO_ROOT/scripts/launcher-icon.py" --check "$APPICON" "$RES" || launcher=$?
  ((stale == 0 && launcher == 0))
  exit
fi

mkdir -p "$DEST"

copied=0
removed=0
for svg in "$SOURCE"/*.svg; do
  name="$(basename "$svg")"
  if ! cmp -s "$svg" "$DEST/$name"; then
    cp "$svg" "$DEST/$name"
    copied=$((copied + 1))
  fi
done
for svg in "$DEST"/*.svg; do
  [[ -e "$svg" ]] || continue
  if [[ ! -e "$SOURCE/$(basename "$svg")" ]]; then
    rm "$svg"
    removed=$((removed + 1))
  fi
done
echo "crypto icons: ${copied} copied, ${removed} removed ($(ls "$DEST" | wc -l | tr -d ' ') in assets)"
python3 -B "$REPO_ROOT/scripts/launcher-icon.py" "$APPICON" "$RES"
