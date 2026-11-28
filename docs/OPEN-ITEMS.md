# Open items

Remaining app work. Core's is spectra's `docs/OPEN-ITEMS.md`.

## Tests and checks

- **Tests.** The instrumented tests cover the secret store, core loading
  through the bridge, and the JVM tests the string format conversion.
  spectra-apple's suites for the send session, wallet import, history paging,
  staking state and presentation have no Kotlin counterparts yet.
- **Source scans.** `scripts/missing-strings.py` finds a looked-up sentence a
  table lacks. spectra-apple's other scans — unreachable exports, chain names
  and precision spelled in app code, design tokens — have no Android
  counterparts.
- **Devices.** The app has run on the arm64 emulator only. StrongBox, a
  physical device's biometrics and the camera scanner are untested on
  hardware.

## Release

- **Signing and distribution.** There is no release signing configuration,
  and `make release` has not been run against a release core package.
