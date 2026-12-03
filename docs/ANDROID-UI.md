# Android UI reference

Spectra for Android is the iOS app's screens, flows and words in Material 3,
built with Jetpack Compose. The two apps show the same pages in the same
order with the same copy; each draws them in its platform's own style.
spectra-apple's
[`docs/IOS-UI.md`](https://github.com/lacklusteradmin/spectra-apple/blob/main/docs/IOS-UI.md)
is the authority for what a page holds; this
document is the authority for how Android draws it.

## Mapping from iOS

| iOS | Android |
| --- | --- |
| `TabView` with Home, History, Settings | `NavigationBar` with the same three tabs, each with its own back stack (`Navigator`) |
| `NavigationStack` and `navigationDestination` | A `Route` pushed on the tab's stack and drawn by `NavDisplay` |
| `.hidesTabBar()` in a flow | The navigation bar shows only at a tab's root |
| Inline title, on a tab or a detail | `SpectraPage`: a `TopAppBar`, with Back below a tab's root |
| Liquid Glass card | `SpectraCard`: a `surfaceContainerLow` surface, or `surfaceContainerHigh` when `elevated` |
| `spectraInsetFill` inside a card | `Modifier.spectraInsetFill()`: `surfaceContainerHighest` |
| `SpectraRowGroup`, `SpectraRowSection` | The same names, in `SpectraCards.kt` |
| `.buttonStyle(.glassProminent)` | `Button` (filled) |
| `.buttonStyle(.glass)` | `FilledTonalButton`, or `OutlinedButton` beside a filled one |
| Toolbar button | `IconButton` in the top app bar's `actions` |
| `safeAreaBar(edge: .bottom)` with `SpectraBottomActionBar` | `SpectraPage(bottomBar = { SpectraBottomActionBar { … } })` |
| `.pageSheet` | A pushed route for a flow or a form; `ModalBottomSheet` for a short choice. A page over one whose form lives in its composition (the validators over staking) is drawn in its place, with its own Back; over one that holds a `WebView` (a dapp's signature over the browser), it is drawn over it, so the `WebView` stays composed |
| `confirmationDialog`, `alert` | `AlertDialog` |
| `Menu` | `DropdownMenu` from an `IconButton` |
| `Picker(.segmented)` | `SingleChoiceSegmentedButtonRow`, the picker's title as the row's content description when no label shows |
| `Toggle` | `SpectraSwitchRow`, or `Switch` |
| `Stepper` | `SpectraStepper` |
| `Label` | `SpectraLabel`: the symbol by the text's first line |
| `DisclosureGroup` | `SpectraDisclosure` |
| `.pageRefreshable` | `SpectraPage(onRefresh = …)`: pull to refresh |
| `.searchable` | `SpectraSearchField` at the top of the page's content |
| `.textSelection(.enabled)` | `SelectionContainer` |
| `.onMove`, rows dragged into order | A `DragHandle` icon at the row's end that drags the row |
| `AllChainsSelectionView` | `AllChainsSelectionPage`: pushed, or drawn in place of a form that keeps what was typed |
| `SecureField` for a wallet password | `WalletPasswordField` |
| `Link`, `openURL` | `openExternalUrl` |
| `WKWebView` | `WebView` in an `AndroidView`, with `androidx.webkit`'s document-start script and web message listener in place of a user script and a script message handler |
| `ShareLink`, the share sheet | `shareText`; `shareFile` for a file in `res/xml/shared_files.xml`'s paths, `shareQRCode` for a code's image with its text |
| `SpectraTransientNotice` | `rememberNotice()`: a snackbar |
| `ContentUnavailableView` | `SpectraEmptyStateCard` |
| SF Symbol | A Material icon from `Icons.Outlined`, `Icons.Filled` for a selected tab |
| `.secretShield()` | `SecureWindow()`: the window is kept out of screenshots, recordings and recents |
| `PasteButton`, QR scanner | `AddressEntryRow`'s Paste (`Button`) and Scan (`OutlinedButton`) under the field; `QRScannerDialog` |
| Haptics | None beyond what Material components give |

## Design baseline

- **Theme colour:** one accent, orange, as Material 3's `primary`, in
  `SpectraTheme.kt`. Buttons, switches, selection, links and decorative icons
  read it on their own. A view writes `MaterialTheme.colorScheme.primary`,
  never a literal orange. There is no dynamic colour: the accent is the
  app's, not the wallpaper's.
- **Semantic colours** do not follow the theme: `SpectraColors.semantic`
  `success` for confirmed and received, `warning` for pending, incomplete and
  warnings, `failure` for failures, sends and destructive actions.
- **Surfaces:** a page's content sits on `SpectraCard`s over the theme's
  background. Nothing inside a card is a card: an input, an address block, a
  chip or a tile takes `spectraInsetFill`. Two steps only: content cards, and
  `elevated` hero and header cards. A notice in its own colour is a
  `SpectraNoticeCard`.
- **Lists:** a list is rows in one card — `SpectraRowGroup`, each row padded
  with `Modifier.spectraRowPadding()` inside its own `clickable` — never a card
  per row. Dividers are `SpectraDivider`, inset under the text of a row that
  leads with a 36dp badge. A selectable list marks the choice with a trailing
  check. A list of hundreds of rows — every chain, the known tokens, the
  log — is a `SpectraLazyPage` of `pageItem`s and `lazyRowGroup`s, so only
  the rows on screen are composed.
- **Empty and loading states:** `SpectraEmptyStateCard` between cards,
  `SpectraEmptyStateContent` inside one, `SpectraLoadingRow` while a list loads.
- **Flows:** a flow's primary action is a `SpectraBottomActionBar` in the
  page's `bottomBar`; the content scrolls above it and it rises with the
  keyboard. Back in a multi-step flow is a step back, never the whole flow.
- **Secrets:** a recovery phrase or a private key on screen composes
  `SecureWindow()`. A seed word is typed in a `SecretWordField`, and a
  wallet's password in a `WalletPasswordField` on an unsaved `TextFieldState`
  (`remember { TextFieldState() }`), never written to the saved instance
  state. The field sits on the page before the action it is for, never in a
  dialog or a sheet; a confirmation asks only to confirm or cancel. A copied secret goes through `copySecretToClipboard`: marked
  sensitive and cleared after a minute. Every node that holds a secret,
  typed or shown, is `Modifier.sensitiveData()`, which only an accessibility
  tool such as TalkBack is given: the three secret fields
  are, and a secret drawn as text takes it on that text. `SecureWindow()`
  keeps a secret out of screenshots, not out of accessibility services, and
  Compose gives a masked field's node its unmasked text.
- **Balances:** every amount and value a person can hide goes through
  `BalanceText` or `SpectraValueRow(isHidden = …)`. Prices, a network's own
  figures, an amount being typed and one a review asks a person to sign are
  never masked.
- **Addresses:** a recipient field is an `AddressEntryRow` — typed, pasted,
  scanned (read by core against the network) or picked from the contacts:
  the field at full width, and under it Paste filled and Scan and Contacts
  outlined beside it, one height, as iOS draws its system paste control
  beside glass ones; Scan and Contacts are disabled rather than hidden where
  there is no camera or nothing to pick. In the send composer the Contacts
  menu lists the user's other wallets on the network, from core, under a
  "Your wallets" heading over the contacts. Where core names who holds an
  address, an `EndpointHolderLabel` says so beside it. An address a person
  reads is `readableAddress`: core's display form (an EVM address in its
  EIP-55 case) in groups of four; one cut to a single line in a tool's row
  is `displayAddress`'s form. A copy takes the display form, never the
  grouped text.
- **Options behind a form's defaults:** a seed phrase's Advanced Options is a
  pushed page opened from an `IconButton` in the setup page's top bar, and
  the step names under the phrase what was changed there.
- **Hashes and payloads:** shown with `breakableAnywhere`, or as a
  `SpectraValueRow` with `SpectraValueStyle.Identifier`, and copied whole with
  `CopyButton` or `CopyRow`.
- **Dates and numbers:** formatted in `AppLocalization.locale` with
  `formatAppDate`, `formatUnixDate`, `formatPercent` and `AmountPresentation`,
  never the system locale.
- **Typography:** Material's type scale. `.title` `headlineSmall`,
  `.headline` `titleMedium`, `.body` `bodyLarge`, `.subheadline`
  `bodyMedium`, `.footnote` and `.caption` `bodySmall`.
- **Text colours:** `onSurface` for primary text and `secondaryText`
  (`onSurfaceVariant`) for secondary.
- **Words:** every string a person reads comes from `AppLocalization`, keyed by
  the same English sentence or dotted name the iOS app uses: both apps read
  spectra's shared tables, and this app's own sentences sit beside them
  (`AGENTS.md`, Strings).
- **Logo:** `SpectraMark` and `SpectraLogo` draw the app icon's five bars; the
  launcher icon is the same bars on black.

## Spacing and radii

The steps are spectra-apple's, in dp: `SpectraLayout.Space` `xxs` 2, `xs` 4,
`s` 8, `m` 12, `l` 16, `xl` 24; `screenHorizontal` 16, `screenTop` 8,
`screenBottom` 16, `sectionSpacing` 12, `cardPadding` 16, `rowVertical` 8.
Rows are at least 48dp tall, Material's touch target. Every scrolling page
insets its content with `SpectraScreenPadding` and stops at
`SpectraLayout.pageMaxWidth`, which `SpectraPage` does for it.

Radii: `Radius.card` 20dp for every card, `Radius.inner` 14dp for a surface
inside one, `Radius.control` 10dp for dense controls, `Radius.sheet` 28dp for
sheets and dialogs. Material's shape scale is set to these: `large` is a
card, `medium` an inner surface, `small` a control.

## What Android does differently

- **Back:** the system back gesture pops the tab's stack; at a tab's root it
  leaves the app.
- **Recents:** the recents screen never shows the app's content
  (`setRecentsScreenshotEnabled(false)`), as the iOS app switcher shows its
  logo cover.
- **Lock:** the lock and the unreadable-store cover are a full-screen dialog
  above everything the app shows, as iOS covers the app with a window.
- **Device authentication:** `BiometricPrompt` with strong biometrics or the
  screen lock, where iOS asks for Face ID, Touch ID or the passcode.
- **Notifications:** an accepted send shows an ongoing notification until
  core reports its outcome, where iOS shows a Live Activity; the outcome is a
  notification of its own when core says it is worth one, and otherwise
  stays on the ongoing one for five minutes.
