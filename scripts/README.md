# Scripts

The tools behind the Makefile. Core's own tools are in spectra's
[`scripts/`](https://github.com/lacklusteradmin/spectra/blob/main/scripts/README.md),
among them `build-android-package.sh`, which builds the package the app links.

| File | Purpose |
|---|---|
| `export-android-icons.sh` | Syncs core's icons from the spectra checkout `SPECTRA` names: the crypto and chain libraries into `app/src/main/assets/crypto/` and `app/src/main/assets/chain/`, copying a new or changed SVG and removing one whose source is gone, and the launcher icon's layers through `launcher-icon.py`. Refuses a checkout without SVGs in `icons/crypto/`, `icons/chain/` or `icons/appicon/`. `make icons SPECTRA=<spectra>` runs it. With `--check` it writes nothing and fails, naming each file, when the crypto or chain icons or the launcher icon's layers are not what it would write; `make lint` runs that. |
| `launcher-icon.py` | Writes the launcher icon's layers from spectra's `icons/appicon/`: the background colour and the foreground from `SpectraLogo-Light.svg`, the monochrome layer from `SpectraLogo-Tinted.svg`, with the 1024-unit source on the 72 dp the launcher shows. Refuses a source that is not a 1024-unit square of the full tile and filled paths, and writes a file only when it changes. `export-android-icons.sh` runs it. `--check` writes nothing and fails naming each layer that differs. |
| `export-android-strings.sh` | Syncs the string tables both apps share from spectra's `strings/`, in the checkout `SPECTRA` names, into `app/src/main/assets/strings/`: copies a new or changed `RuntimeStrings` table, removes one whose source is gone, leaves the app's own `AndroidStrings` tables alone, and refuses a checkout with no tables. `make strings SPECTRA=<spectra>` runs it. |
| `missing-strings.py` | Finds the sentences the app looks up that a language lacks: every literal key passed to `AppLocalization.string`, `format` or `formatCount` must be in each of the three languages in `app/src/main/assets/strings/`, the shared `RuntimeStrings` table and the app's own `AndroidStrings` table read as one. Keys built at run time cannot be read. It also finds an `AndroidStrings` key the shared table has too, and one a language lacks. Prints each finding and exits non-zero when it found any. `make lint` runs it. |
