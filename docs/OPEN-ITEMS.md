# Open items

App work that remains. Delete an item once it is done. Core's remaining work is
in spectra's
[`docs/OPEN-ITEMS.md`](https://github.com/lacklusteradmin/spectra/blob/main/docs/OPEN-ITEMS.md),
and Rule 0 and
[Funds and keys](https://github.com/lacklusteradmin/spectra/blob/main/AGENTS.md#funds-and-keys)
in spectra's `AGENTS.md` apply to all of it.

## Tests and checks

- [ ] **Port spectra-apple's remaining test suites.** The instrumented tests
  cover the secret store and core loading through the bridge, and the JVM
  tests the string format conversion. spectra-apple's suites for the send
  session, wallet import, history paging, staking state and presentation
  have no Kotlin counterparts yet.
- [ ] **Port spectra-apple's other source scans.**
  `scripts/missing-strings.py` finds a looked-up sentence a table lacks.
  spectra-apple's other scans — unreachable exports, chain names and
  precision spelled in app code, design tokens — have no Android
  counterparts.
- [ ] **Test on a physical device.** The app has run on the arm64 emulator
  only. StrongBox, a physical device's biometrics and the camera scanner are
  untested on hardware.

## Release

- [ ] **Set up release signing and distribution.** There is no release
  signing configuration, and `make release` has not been run against a
  release core package.
