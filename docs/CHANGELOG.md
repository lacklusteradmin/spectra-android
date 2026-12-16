# Changelog

## Beta Commit 296

- **The string tables are synced from spectra** (`assets/strings/`), with five new
  sentences and two removed: core's refusal of an Aptos transfer whose
  simulation fails and of a gas unit price above its ceiling, in place of
  the two about a fixed Aptos gas budget, and three Tron fee notes on what
  a spent free-bandwidth pool burns.
- Total: no code changed; resource files: `assets/strings/` (3 changed);
  `make lint` and `make test` passing.

## Beta Commit 295

- **The send form quotes with the memo entered** (`send/SendFlowState.kt`):
  the memo goes to core's quote, and editing it or its kind asks for a new
  one (before: the quote took no memo).
- **A send evicted with the one it spent states so** (`models/CoreModels.kt`):
  core's new failure reason has its sentence.
- **The string tables are synced from spectra** (`assets/strings/`), with eighteen
  new sentences and four removed: core's refusals and fee notes for Tron
  energy and bandwidth, a Solana token account's rent, a fee bump that
  evicts too much, a send evicted with the one it spent, an XRP or Stellar
  multisig fee above its ceiling, and the Filecoin, Cosmos and Tezos
  quotes.
- Total: 2 .kt files changed (0 new), +33 −5 lines; asset files:
  `assets/strings/` (`RuntimeStrings`, 3 tables); dependencies unchanged;
  `make lint` passing; tests passing in `make test` 14 → 14;
  `make test-device` not run.

## Beta Commit 294

- **The string tables are synced from spectra** (`assets/strings/`), with one new
  sentence: core's refusal of an XRP payment too small to create the
  account it pays.
- Docs: `AGENTS.md` (CHANGELOG: a `Measured:` line gives the date alone
  and names the device generically).
- Total: no .kt file changed; asset files: `assets/strings/`
  (`RuntimeStrings`, 3 tables); dependencies unchanged; `make lint`
  passing; tests passing in `make test` 14 → 14; `make test-device` not
  run.

## Beta Commit 293

- **A multisig session shows the deposit its next signature reserves**
  (`wallets/tools/WalletMultisigView.kt`): a "Reserved Deposit" row under the network fee, from core's
  new `MultisigSession.deposit`, which a Substrate multisig's first
  approval sets.
- **The string tables are synced from spectra** (`assets/strings/`), with ten new
  sentences: "Reserved Deposit" and core's refusals of a Safe transaction
  that calls the Safe itself, of a 32-byte message on EVM networks, of a
  Tron multisig `fee_limit` above an ordinary transfer's, of a Cardano
  multisig transaction that moves native assets or that no signatures
  satisfy within its validity, of a CIP-30 deregistration that does not
  state its refund, and of a Substrate multisig transfer that is not yet
  finalized, failed on execution or was not executed.
- Total: 1 .kt file changed (0 new), +3 −0 lines; asset files:
  `assets/strings/` (`RuntimeStrings`, 3 tables); dependencies unchanged;
  `make lint` passing; tests passing in `make test` 14 → 14;
  `make test-device` not run.

## Beta Commit 292

- **The string tables are synced from spectra** (`assets/strings/`), with five new
  sentences and two reworded: core's refusals of a SOL transfer below a new
  account's rent, of a NEAR token recipient that does not exist, of a
  scanned code with a parameter that does not decode or a Monero payment
  ID, and of a Substrate junction written with a plus sign; the two Solana
  recipient refusals read "what is sent to it" in place of "tokens sent to
  it".
- Total: no .kt files changed; asset files: `assets/strings/`
  (`RuntimeStrings`, 3 tables); dependencies unchanged; `make lint` passing;
  tests passing in `make test` 14 → 14; `make test-device` not run.

## Beta Commit 291

- **The string tables are synced from spectra** (`assets/strings/`), with ten
  sentences: core's refusals of a Safe transaction that pays a gas refund, of an
  Aptos multisig session for another network, of a Solana token recipient
  that is not a wallet, of an inscription whose postage is dust, of an EVM
  send to the zero address or to the token's own contract, and of a scanned
  code asking for a reference, memo or note the payment cannot carry.
- Total: no .kt files changed; asset files: `assets/strings/`
  (`RuntimeStrings`, 3 tables); dependencies unchanged; `make lint` passing;
  tests passing in `make test` 14 → 14; `make test-device` not run.

## Beta Commit 290

- **A transaction's detail shows the text memo core read for it**
  (`TransactionDetailScreen.kt`, `TransactionRecord.memo`).
- **A shielded Zcash payment pays several recipients, each with its memo**
  (`WalletShieldedFundsView.kt`, `buildZcashShieldedSend`)
  - The form takes further recipients, added and removed by row, and a row
    left blank after the first is dropped (before: one recipient).
  - A scanned ZIP-321 code fills its row's amount and memo and replaces the
    rows after it with the payments it asks for.
  - The summary lists the further recipients after the first.
- **A scanned ZIP-321 code fills the send page's further recipients**
  (`SendFlowState.applyScannedPayment`, `ScannedPayment.furtherPayments`).
- **A further recipient's row shows the memo it carries**
  (`FurtherRecipientRows`).
- **A Zcash wallet is watched by its viewing key, and exports one**
  (`SetupPage.kt`, `WalletImportDraft.viewKeyFormats`,
  `WalletKeyExportPage.kt`, `WalletKeyKind.ZCASH_VIEWING_KEY`)
  - Watch with View Key asks for the address only where core's formats name
    one, so a Zcash watch takes the key alone; the key's placeholder is
    core's format note (before: always an address, and "64 hex digits").
  - Add Wallet describes the method as scanning a wallet's funds from its
    viewing key, and a Zcash key's footnote says it shows what the account
    receives and spends (before: Monero's wording for both).
  - Export Keys offers the viewing key where core lists it.
  - A watched wallet's shielded funds page shows no Shield or Send button.
- **A TEX payment's review says it goes in two transactions**
  (`reviewWarningMessages`, `ReviewWarning.TexHop`), with what waits at the
  one-time address if the second is never mined.
- Total: 9 .kt files changed (0 new), +197 −63 lines; asset files:
  `assets/strings/` (`RuntimeStrings`, 3 tables); dependencies unchanged;
  `make lint` passing; tests passing in `make test` 14 → 14 and
  `make test-device` 18 → 18.

## Beta Commit 289

- **The send page offers each option core says the network's coin takes**
  (`SendOptionsCard.kt`, `SendFlowState.optionsOffered`,
  `sendOptionsOffered`)
  - A Monero send offers a fee priority, Slow, Normal, Fast or Fastest, and
    further recipients (before: no options on Monero).
  - Each control shows, and each value goes to core, only where core offers
    it (before: all three wherever `takesUtxoSendOptions` was true).
  - A priority goes to core only when it is not Normal; another holding or
    closing the composer resets it to Normal.
  - A priority other than Normal, like a fee rate, leaves the fee and total
    to the built transaction's review (`SendFlowState.sendOptions`).
  - `SendUtxoOptionsCard.kt` is `SendOptionsCard.kt`, and
    `UtxoSendOptionsTest.kt` is `SendOptionsTest.kt`.
- **A Monero payment proof lists every address the transaction paid**
  (`PaymentProofScreen.kt`, `MoneroPaymentProof.payments`): each with what it
  received and its own `check_tx_key` command, under one transaction key
  (before: one address and amount).
- **The coins page asks core's `offersChildPaysForParent` whether to offer
  Speed Up** (`WalletCoinsView.kt`; before: `takesUtxoSendOptions`, the same
  networks).
- **A Monero wallet's page opens Proofs** (`MoneroProofsView.kt`,
  `WalletAction.PROOFS`)
  - It makes and checks payment, spend and reserve proofs through core and
    shows what a check found; a view-only wallet makes payment proofs and
    checks the other two.
  - Making a spend or reserve proof asks for device authentication, like a
    send, and the wallet's password where it has one.
- **A view-only Monero wallet's page opens Import Key Images**
  (`MoneroKeyImagesView.kt`, `WalletAction.IMPORT_KEY_IMAGES`): it opens the
  file `export_key_images` wrote with the system's document picker, shows how
  many key images matched, and draws the wallet's sync under it, which starts
  over.
- **Creating a Monero wallet offers the 25-word seed or a 16-word Polyseed**
  (`WalletDerivationOptionsPage.kt`, `WalletImportDraft.formatNote`)
  - Lengths of different formats are named by their format (before: by word
    count; Monero offered one length).
  - The caption under the lengths is the chosen format's: the twelve-words
    sentence for a BIP-39 phrase only (before: on every network, TON's,
    Algorand's and Monero's included), and one each for the Monero seed and
    Polyseed.
- **Importing a Monero private spend key asks for a restore height**
  (`WalletSecretStep.kt`), with the card a phrase import shows (core now
  takes a Monero spend key; before: no private-key import on Monero).
- **Advanced Options shows only the derivation overrides core offers**
  (`WalletDerivationOptionsPage.kt`, `WalletImportDraft.asksPassphrase` and
  `asksHmacKey`): each where the method's setup fields name it, and the path
  card only when it holds a path or an override (before: both on every
  network, Monero's included, where core refused them).
- Tests: 1 new
  - send options 1: an option sent where the network does not offer it (a
    Monero send's fee rate or coins, a Bitcoin send's priority, any option
    where none is offered).
  - send options, updated: a Normal priority sent.
- Total: 15 .kt files changed (2 new, 2 renamed), +734 −119 lines; asset files:
  `assets/strings/` (`RuntimeStrings`, 3 tables); dependencies unchanged;
  `make lint` passing; tests passing in `make test` 13 → 14 and
  `make test-device` 18 → 18.

## Beta Commit 288

- **The send page's fee note reads in the app's language, as Fee Basis**
  (`SendNetworkStep.kt`, `SendPreview.hasDetailRows`)
  - Core's fee note, `feeBasis`, is a `LocalizableMessage` shown through
    `localizedText` (before: `feeRateDescription`, English on a Chinese
    screen, as core sent it).
  - The row's label is Fee Basis (before: Fee Rate, which most notes are
    not).
  - The row shows on every network that gives a note; an EVM preview gives
    none, its Max Fee and Priority Fee rows being the rate (before: hidden
    for EVM networks by the view).
- **The transaction detail's Fee Rate row is removed**
  (`TransactionDetailScreen.kt`, `AmountPresentation.storedFeeRateText`;
  core never set the field it read, so the row never showed).
- **A Bitcoin stake is registered by a Babylon Genesis wallet the user
  picks** (`WalletStakingView.kt`, `StakingState.registrationWalletId`,
  `StakingRequest.registrationWalletId`)
  - The stake form lists the user's signing Babylon Genesis wallets in a
    menu (`FormPickerRow`), says what the chosen one does, and builds only
    once one is chosen; with none, it says to add one.
  - A registering wallet with a password has its own password field, and
    signing passes it to core as `registrationPassword`; it is forgotten with
    the page, as the wallet's own is.
- **A Bitcoin stake's review shows its terms** (`StakingTransactionView.kt`,
  `BitcoinStakeTerms`): the staking and unbonding times in blocks, the
  unbonding fee, the slashing rate, the registering wallet and address, the
  registration's BABY fee, and that the first broadcast registers the stake.
- Total: 7 .kt files changed, +146 −24 lines; asset files: `assets/strings/`
  (`RuntimeStrings`, 3 tables); dependencies unchanged; `make lint` passing;
  tests passing in `make test` 13 → 13 and `make test-device` 18 → 18.

## Beta Commit 287

- **A pending Bitcoin send is sped up or cancelled at a fee rate the user
  gives** (`TransactionDetailScreen.kt`, `BitcoinFeeBumpView.kt`,
  `WalletToolsEntries.kt`)
  - Where core lists the send with the rate it pays (`ReplaceableSend.feeRate`),
    Speed Up This Transaction and Cancel This Transaction open a page that
    states that rate and asks a new one; core builds the replacement
    (`buildBitcoinReplacement`), which the page signs and broadcasts through
    the stages (before: both opened the composer at the send's nonce, which
    only an EVM send has).
  - The pending card explains a Bitcoin replacement in its own sentence
    rather than the composer's.
- **The coins page says what holds each coin back, freezes and thaws a coin,
  and speeds up an unconfirmed one by a child** (`WalletCoinsView.kt`,
  `BitcoinFeeBumpView.kt`)
  - A coin shows core's hold, Maturing, Inscribed with its inscriptions' ids,
    Carries Other Assets or Not Listed by the Ordinals Indexer, and Frozen
    (before: Maturing for any coin a send could not spend).
  - Freeze Coin and Thaw Coin on every coin (`setCoinFrozen`), the coins read
    again after; a refusal shows above the list.
  - On a network whose sends take coin options (`takesUtxoSendOptions`), a
    signing wallet's coin with no confirmations offers Speed Up With a Child
    Transaction: a page that asks the fee rate, and core's child
    (`buildBitcoinChildPaysForParent`) signed and broadcast through the
    stages.
- **A Bitcoin send takes a fee rate, chosen coins and further recipients**
  (`SendFlowState.kt`, `SendUtxoOptionsCard.kt`, `SendNetworkStep.kt`,
  `SendConfirmationStep.kt`, `SendStagesView.kt`,
  `SendTransferPartiesView.kt`)
  - Under Fee and advanced settings, where `takesUtxoSendOptions` and the
    asset is the network's own coin: Fee Rate (sat/vB), empty for the
    network's rate; Choose Coins, a sheet of the wallet's coins with no hold
    and not frozen, Wallet Chooses by default; and Further Recipients, each an
    address and an amount. They reach core in `SendReviewInput.utxo`, none
    when nothing is set.
  - Another wallet clears the chosen coins, and another asset all three.
  - With any of them set, the review before the build says the fee and total
    are set when the transaction is built (before: the quote's estimate,
    which prices none of them).
  - The review lists the further recipients, before the build and after it.
- **A built transaction's total is as sure as its fee**
  (`AmountPresentation.kt`, `SendStagesView.kt`, `WalletOperationPage.kt`)
  - A built send's total has no ≈ when the fee is exact, as a Bitcoin send's
    now is, and ≤ when the fee is at most (before: always ≈).
  - A wallet tool's transaction shows the review's total under its fee where
    core states one.
- **A Bitcoin wallet's inscriptions list and send as NFTs**
  (`WalletNftsView.kt`): Ordinals is a standard, and an inscription shows
  its number after `#` and its id under Inscription ID.
- **A cancel's and a child's history rows and a replaced send's failure are
  worded** (`CoreModels.kt`): Cancel %@ Send, Speed Up %@, and "Replaced
  by transaction %@, which pays a higher fee."
- **A Bitcoin wallet's dApp browser gives pages Bitcoin's provider and
  signs their PSBTs and messages** (`DappBrowserView.kt`,
  `DappApprovalViews.kt`)
  - The browser injects core's provider for the wallet's network
    (`dappProviderScript(chain)`), none on a network that connects to no
    dApps (before: Cardano's on every page).
  - The page posts to the `spectraDapp` web message listener (before:
    `spectraCardano`).
  - A PSBT to sign shows the site, what the wallet's coin changes by and the
    fee, each output to another script by its address, Runestone, Data with
    its hex or Script Without an Address, with its amount; then how many
    inputs it signs, a warning where others may add inputs, whether it
    broadcasts or finalizes, and its transaction id.
  - A message to sign shows the site, the address and the message.
  - Signing either takes the device owner and, where the wallet has one, its
    password, as a transaction does.
- **The string scan reads a positional key** (`scripts/missing-strings.py`):
  a literal with an escaped `\$` before a letter, such as `"%1\$lld"`, is
  checked as a key (before: skipped as a template built at run time).
- **The string tables are synced from spectra** (`assets/strings/`)
  - They add the sentences above, the Ordinals endpoint capability, the
    account descriptor format, core's Bitcoin, inscription and PSBT
    refusals, the rune prompt Rune ID (BLOCK:TX) and the fee description of
    a rune's send.
  - Core's refusals of an input another signed transaction holds and of NFTs
    on another network are reworded, the second to name Bitcoin.
  - The token's carried coin is "The token goes with %@ %@, which the
    recipient keeps." (`DisplayFormatting.kt`).
- Tests: 7 new
  - UTXO send options 5: options sent when nothing is set, a blank fee rate
    sent instead of the network's, a rate or an amount sent in the device's
    decimal form, a blank recipient row sent or a half-typed one dropped, or
    a held or frozen coin offered to choose.
  - dApp WebView 2: a Bitcoin wallet's page without Bitcoin's provider or
    with Cardano's, and a provider given to a page on a network that
    connects to no dApps.
- Total: 21 .kt files changed (3 new), +1023 −102 lines; scripts:
  `scripts/missing-strings.py`; asset files: `assets/strings/`
  (`RuntimeStrings`, 3 tables); dependencies unchanged; `make lint`
  passing; tests passing in `make test` 8 → 13 and `make test-device`
  16 → 18.

## Beta Commit 286

- **The docs link spectra and spectra-apple and read like theirs**
  (`README.md`, `docs/ARCHITECTURE.md`, `docs/OPEN-ITEMS.md`,
  `docs/KOTLIN-BINDINGS.md`, `docs/ANDROID-UI.md`, `scripts/README.md`)
  - `README.md` links spectra's product direction, spectra's `AGENTS.md` and
    `docs/OPEN-ITEMS.md` and this repository's CHANGELOG, and its License
    gives the reason spectra's and spectra-apple's give.
  - spectra's and spectra-apple's `docs/ARCHITECTURE.md`, spectra's
    `docs/FFI-BOUNDARY.md` and spectra-apple's `docs/IOS-UI.md` are links to
    them on GitHub (before: names without links).
  - `OPEN-ITEMS.md` has spectra-apple's form: the same introduction, and each
    item a task with a checkbox (before: topics without checkboxes).
  - `scripts/README.md` links spectra's `scripts/` and no longer says its
    scans are run by hand (`make lint` runs `missing-strings.py`).
  - `ARCHITECTURE.md` spells dApp as spectra's docs do.
- Docs: `README.md` (intro, Development, License); `docs/ARCHITECTURE.md`
  (intro, Navigation, Keeping the shell thin); `docs/OPEN-ITEMS.md` (whole);
  `docs/KOTLIN-BINDINGS.md` (intro); `docs/ANDROID-UI.md` (intro);
  `scripts/README.md` (intro).
- Total: No code changed.

## Beta Commit 285

- **A Cardano wallet's setup summary no longer says that ADA beside native
  tokens cannot pay** (`WalletSetupSummaryCard.kt`, `assets/strings/`)
  - The card has no explanation for that limit, which core no longer reports
    (a Cardano send spends outputs holding native assets, so it was false).
  - The string tables are synced from spectra, without that sentence and the
    refusal of a Zcash shielded send from a wallet with a custom HMAC key.
- Total: 1 .kt file changed (0 new), +0 −2 lines; asset files:
  `assets/strings/` (`RuntimeStrings`, 3 tables); dependencies unchanged;
  `make lint` passing; tests passing in `make test` 8 → 8 and
  `make test-device` 16 → 16.

## Beta Commit 284

- **The app is `com.precipite.spectra`** (`app/build.gradle.kts`,
  every Kotlin source)
  - The `applicationId` is `com.precipite.spectra` (before: `dev.spectra`),
    and the FileProvider authority follows it.
  - The `namespace` and every Kotlin package are under
    `com.precipite.spectra` (before: `dev.spectra`).
  - A build installed under the old ID is another app: its data and Keystore
    keys stay with it, and the renamed app starts with none.
- **Avalanche's, Kaspa's and Babylon's chain icons and cbBTC's coin icon
  synced from spectra** (`app/src/main/assets/`: `chain/` 3 and `crypto/` 1
  icons): Avalanche's and Babylon's marks resized, Kaspa's K drawn by itself
  on the tile, and cbBTC's ring made cbETH's, as spectra's CHANGELOG records.
- **A CIP-113 token's page lists what its issuer can do**
  (`AssetGroupDetailScreen.kt`, `assets/strings/`)
  - An Issuer Controls card for each network the token is held on, with the
    terms core reads from that network's CIP-113 registry when the page
    opens (`cip113TokenTerms`), or why they could not be read.
  - The string tables are synced from spectra, with the card's title, the
    terms and the refusal of a token the registry does not list.
- **A Cardano stake key delegates its vote to a DRep** (`staking/`,
  `models/CoreModels.kt`, `assets/strings/`)
  - Delegate Vote is a staking action: its picker lists DReps
    (`fetchStakingValidators(chain, action)`, which now takes the action)
    and its field, review and history row name a DRep.
  - The picker's list is read again when the action changes between a stake
    and a vote delegation (before: read once per page).
  - A position shows the DRep its key delegates its vote to.
  - A vote delegation started from a position leaves the DRep field empty
    rather than filled with the position's pool.
  - The string tables are synced from spectra, with the vote delegation
    labels and core's Cardano staking and signing refusals.
- **A Cardano wallet's NFTs list and send** (`WalletNftsView.kt`,
  `assets/strings/`)
  - CIP-25 and CIP-68 are labelled as standards.
  - A Cardano NFT shows its asset name and policy id, labelled so on the
    send page, without the `#` of an EVM token id.
  - The send review shows the ADA sent with the NFT, and the note that a
    contract recipient must accept the token shows for an EVM NFT only.
  - The string tables are synced from spectra, with "Asset Name", "Policy
    ID" and the NFT refusals ("Only an EVM or Cardano wallet holds NFTs.";
    before: "Only an EVM wallet holds ERC-721 and ERC-1155 tokens.").
- **A Cardano wallet connects to dapps in Spectra's browser**
  (`WalletDappsView.kt`, `DappBrowserView.kt`, `DappBrowserState.kt`,
  `DappApprovalViews.kt`, `WalletActionsViews.kt`, `WalletDetailPage.kt`,
  `WalletToolsEntries.kt`)
  - Dapps is a wallet action where core offers it: an address to open (a bare
    host takes `https://`; any other scheme, or an address without a host,
    is refused) and the sites core holds as connected, each opened again or
    disconnected.
  - The browser is a `WebView` with JavaScript and DOM storage on, no file or
    content access, no mixed content and no JavaScript interface.
  - Core's provider is injected at document start, and only the main frame's
    calls reach core, with the origin the WebView reports (core refuses a
    call from a page that is not https).
  - Core's answer goes back to the page unread, a refusal included; a call
    that cannot reach core, as when the wallet store does not open, is said
    in a snackbar and left unanswered.
  - A connection is approved in a bottom sheet, a transaction or data to sign
    on a page over the browser, after the device check and with the wallet's
    password where its signing takes one; one at a time, in the order core
    asked.
  - Decline, Back, dismissing the sheet or closing the browser answers with
    core's refusal; an approval core refuses can only be declined.
  - A WebView without the document-start script or the web message listener
    refuses to open the browser, in a sentence of the app's own
    (`AndroidStrings`).
  - While Tor is on, the Dapps page opens no site and says why under the
    address (`dappBrowserOpens`).
  - Turning Tor on closes the browser, declining what waits.
  - A renderer that crashes or is reclaimed closes the browser.
  - The string tables are synced from spectra, with the Dapps page's, the
    browser's and the approvals' sentences.
- Tests: 6 new
  - dapp address 4: the browser opened on a scheme other than https, or on
    an address without a host.
  - dapp WebView 2: a page without core's provider, a main frame's call or
    its answer lost, and a frame inside the page given a provider or its
    call forwarded to core.
- Docs: `ARCHITECTURE.md` ("Layout"), `AGENTS.md` ("Kotlin conventions"):
  the package root; `AGENTS.md` ("Verification"): the emulator's first
  unlock dismisses the keyguard before the PIN and is checked, and the
  screen stays on while `make test-device` runs; `ARCHITECTURE.md`
  ("Navigation") and `ANDROID-UI.md` (mapping: `.pageSheet`, `WKWebView`):
  the dapp browser, and its refusal while Tor is on.
- Total: 169 .kt files changed (6 new), +2921 −1723 lines; config files:
  `app/build.gradle.kts` and `gradle/libs.versions.toml`; asset files:
  `assets/chain/` (3 changed), `assets/crypto/` (1 changed) and
  `assets/strings/` (`RuntimeStrings` and `AndroidStrings`, 3 tables each);
  dependencies: `androidx.webkit` 1.18.0 added; `make lint` passing; tests
  passing in `make test` 4 → 8 and `make test-device` 14 → 16.

## Beta Commit 283

- **Icons synced from spectra** (`app/src/main/assets/`: `chain/` 54 and
  `crypto/` 55 icons): each follows its issuer's own artwork, as spectra's
  CHANGELOG lists.
- **Every badge draws a hairline inside its disc or tile** (`CoinBadge`,
  `SpectraLayout.BADGE_EDGE_ALPHA` and `badgeEdgeWidth`): 0.5 dp of
  `onSurface` at 0.08, along the chain icons' own continuous tile path
  (before: a white or near-black disc or tile had no visible edge on a page
  of the same tone).
- Measured: 2026-12-01, emulator, Add Wallet's chain list in
  light and dark: the white and near-black tiles show their edge along the
  continuous corner.
- Docs: `AGENTS.md` ("Icons": the hairline).
- Total: 2 .kt files changed (0 new), +49 −1 lines; asset files:
  `assets/chain/` (54 changed) and `assets/crypto/` (55 changed); dependencies
  unchanged; `make lint` and `make test` passing; `make test-device` not run.

## Beta Commit 282

- **Icons synced from spectra** (`app/src/main/assets/`)
  - `crypto/`: `bat`, `just`, `usat`, `vechain`, `leo` and `sui` are
    re-placed on their disc, and `chain/vechain` and `chain/sui` on their
    tile.
  - `chain/ecash` draws eCash's mark without the coin's disc over it.
  - `crypto/` has 49 new icons, the marks of 49 of the 64 tokens spectra's
    catalog adds.
- **SHIB, SNEK, PEPE and FLOKI draw the letter mark** (`assets/crypto/`:
  `shibainu.svg`, `snek.svg`, `pepe.svg` and `floki.svg` removed; spectra's
  catalog names no artwork for them)
- Total: 0 .kt files changed; asset files: `assets/crypto/` (49 icons new,
  6 changed, 4 removed) and `assets/chain/` (3 changed); dependencies
  unchanged; `make lint` passing; `make test` and `make test-device` not
  run.

## Beta Commit 280

- **A progress read that lands after a signature or a broadcast is dropped**
  (`SendSession.refresh`; before: a read the staking page or the composer
  started before the step replaced the newer progress). Core's
  `artifact.revision` says which is newer.
- **A Tor status delivered during a reconnect is kept** (`TorState.reconnect`;
  before: the reconnect's answer, read when it was asked, overwrote a newer
  status from the refresh observer)
- **The Keystore keys are created under one process-wide lock**
  (`KeystoreKey.obtain`; before: two first saves racing on a fresh install
  could each generate the key, the second replacing the first and leaving
  what was sealed under it unreadable)
- **A QR scanner closed before the camera starts leaves it off**
  (`QRScannerDialog`, now on `LifecycleCameraController`; before: the
  camera bound once CameraX initialised even after the dialog had closed,
  and closing blocked the main thread on the provider)
  - A code read after the dialog closes no longer fills the form.
- **A message is read-only while it is signed** (`WalletMessageView`;
  before: text edited during signing showed under the late signature)
- **The endpoints page searches, loads and says when nothing matches**
  (`EndpointCatalogSettingsPage`)
  - A search field: a network's name lists its endpoints, other text the
    endpoints whose address holds it.
  - A loading row until core's directory is read, then "No Endpoints" when
    the source filter leaves none and "No Results" for a search (before: an
    empty page either way).
  - Opened from a network's notice or its diagnostics
    (`Routes.EndpointSettings(chain)`), it lists that network alone and Add
    starts on it (before: every network).
- **A wallet password is typed on the page, never in a dialog**
  - The composer's Sign step shows the field under the review, and Sign
    Transaction waits for it; the confirmation only confirms (`SendView`;
    before: the field was in the confirmation).
  - Staking's Sign Transaction waits for the page's field; the confirmation
    no longer asks for a missing one (`WalletStakingView`).
  - Manage Wallet's seed phrase password is a field in Security above "Show
    Seed Phrase", with the hint as the section's footer (before: a dialog;
    "Show Seed Phrase (Password)" and "Reveal Seed Phrase" are no longer
    looked up). `SecretRevealState` holds no password prompt.
- **Staking's validators are a page** (`StakingValidatorPage`; before: a
  bottom sheet). It is drawn in place of the staking page, so the form and
  its password stay.
- **Addresses read as on iOS** (`readableAddress`, moved to
  `SpectraText.kt`)
  - Core's display form in groups of four in Sign Message, multisig, the
    private-funds and stake addresses, Coins, a saved send's and the amount
    page's recipient, a contact, Save Contact, Add to Another Network, the
    import preview and a payment proof (before: as stored, ungrouped, an EVM
    address without its EIP-55 case).
  - A one-line identifier in a tool (multisig inputs and outputs, token
    accounts, an NFT's, a private payment's or a closing account's
    recipient) is in core's display form.
  - Coins copies the display form.
  - Receive's disabled Copy Address is `CopyButton(enabled = false)` (before:
    a button drawn to look like it).
- **Built-In and Custom are one pill on every page** (`SourceLabel`,
  `SourceFilter`, new in `components/SourceFilter.kt`; before: the endpoints
  page and a network's setup summary wrote them as plain text, and the
  endpoints page and the known tokens each had a filter type of their own)
- **The unlock button shows the device's method** (`LockCard`; before:
  always the fingerprint). Settings' "Use %@" row shows the lock for a
  screen lock as well (before: a password icon). `DeviceBiometry.icon` is
  in `DeviceServices.kt`.
- **Token contracts, provider ids and a contact's address are selectable**
  (`SettingsTokenComponents`, `WalletHeldTokensView`,
  `TokenRegistryDetailPage`, `AddressBookContactPages`)
- **A price alert's condition and Sign Message's mode name their group**
  ("Condition", "Mode", as the segmented row's content description)
- **A notice says data may be out of date** ("Exchange Rates May Be Out of
  Date", "%@ May Be Out of Date"; before: "Degraded Mode")
  - A network's notice gives its last update once, in its message; the
    card's own "Last known healthy sync" line is gone.
- **Chain pickers show the catalog's name** (`ChainSelectionDescriptor`;
  before: the name looked up as a string key) and match a search by core's
  rule and the tags.
- **Speeding up or cancelling a send is worded as on iOS** ("Preparing to
  speed up or cancel the transaction…", "Could not prepare to speed up or
  cancel the transaction: %@")
- **`Navigator.replaceTop` and `formatDuration` are deleted** (no callers)
- **The app needs Android 14** (`minSdk` 34, with core's package linked for
  API 34; before: Android 13, which no longer gets security updates)
- **A secret typed or shown is given only to accessibility tools**
  (`Modifier.sensitiveData`; before: any accessibility service could read
  it, a masked field's included, since Compose gives a secure field's node
  its unmasked text and `FLAG_SECURE` stops only screenshots)
  - `WalletPasswordField`, `MaskedTextField` (a BIP-39 passphrase, a custom
    HMAC key) and `SecretWordField` (a seed word, a private key) are
    sensitive data.
  - So are a shown seed phrase's words, the word suggestions while one is
    typed, and an exported key's text (`SeedPhraseWordGrid`,
    `SeedPhraseEntryView`, `WalletKeyExportPage`).
- **String tables synced from spectra** (`assets/strings/`)
- Measured: 2026-11-29, emulator: the endpoints page showed both
  empty states; a seed phrase with a password revealed from the page's
  field, which was then empty; picking a validator kept the staking amount;
  the scanner dismissed at once left the camera closed (`dumpsys
  media.camera`). The send and staking signatures were not run (no funds).
- Measured: 2026-11-29, emulator, Android 17: a BIP-39 passphrase
  typed in Advanced Options read as its text through uiautomator, where
  Settings' PIN read as dots → a throwaway accessibility service that is not
  a tool read a search field's typed text and Settings' PIN as dots, and
  neither the passphrase field nor its typing events nor any of a revealed
  phrase's 12 words (uiautomator, a tool, read all 12).
- Tests: 6 new
  - secret store 1: racing first uses minting two keys.
  - sensitive data 5: a wallet password, passphrase, seed word or key, or a
    shown seed phrase, held by a node any accessibility service is given;
    and a secure field taken as sensitive without the mark.
- Docs: `ANDROID-UI.md` (mapping: `.pageSheet`, `Picker(.segmented)`,
  `.textSelection`; design baseline: Secrets, Addresses); `README.md`,
  `KOTLIN-BINDINGS.md` and `AGENTS.md` (the minimum, Android 14).
- Total: 55 .kt files changed (2 new), +638 −434 lines; asset and config
  files: `assets/strings/` (`RuntimeStrings`, 3 tables),
  `app/build.gradle.kts`; dependencies unchanged;
  tests passing in `make test` 4 → 4 and `make test-device` 8 → 14.

## Beta Commit 279

- **A staged transaction's fields are core's** (`SendStagesView`; before: the
  page passed the artifact's `preparedDetails` back to core's
  `preparedFields` to have it split into rows)
- **Import formats are worded by core** (`AddWalletEntryPage`, `SetupPage`,
  `WalletSecretStep`, `WalletKeyExportPage`; `WalletSecretFormat.title` is
  removed, which wrote each format's word counts, lengths and prefixes here)
- **Discarding a multisig transaction asks first** (`MultisigSessionView`;
  before: Discard deleted the session and the signatures it had collected
  at once)
- **A wallet page whose actions cannot be read says so**
  (`WalletDetailPage`; before: the failure removed the Send and Receive bar
  and every tool)
  - The actions read before stay, and the error shows with Retry.
  - Pulling down reads the actions again.
- **A network's setup summary that cannot be read says so**
  (`WalletSetupSummaryCard`; before: the card disappeared). The summary read
  before stays, and the error shows with Retry.
- **Manage Wallet says so when its options cannot be read**
  (`WalletAdvancedDetailsPage`; before: the page listed nothing, Delete
  included). The options read before stay, and the error shows with Retry.
- **The Next of the import flow is the send composer's** (`SetupPage`, the
  "Next" key; `import_flow.next` is gone)
- **A price alert's asset picker names an asset as the alert does**
  (`PriceAlertsPage`, `common.assetOnChainFormat`; "%@ on %@" is gone)
- **The Tor footer is the shared one** (`TorSettingsPage`, `tor.footer`;
  `tor.footer.android` is removed from `AndroidStrings`, since spectra-apple
  now says the same), with spectra's other string changes synced into
  `assets/strings/`.
- Total: 11 .kt files changed (0 new), +107 −59 lines; asset files:
  `assets/strings/` (`RuntimeStrings` and `AndroidStrings`, 3 tables each);
  dependencies unchanged; `make lint` passing; tests passing in
  `make test` 4 → 4; `make test-device` 8 → 8, run before the Manage Wallet
  change.

## Beta Commit 278

- **Adding a wallet to another network and discarding an unreadable store
  run to completion** (`WalletCopyPage`, `SpectraRoot`'s unreadable-store
  card, now on `AppState.scope`; before: on the page's scope, so leaving the
  page or recreating the activity, by a rotation, a theme or a language,
  cancelled the call, and core aborted it at its next step)
- **A wallet tool's staged transaction survives its page being composed
  again** (`WalletOperationPage`; before: the session was the page's, so
  after a rotation, a theme change or a visit to another tab, a transaction
  on its Review or Sign step came back to its form, whose Review staged
  another)
  - The page saves the staged artifact's id and resumes it from core.
  - The forms of multisig, Zcash shielded and MWEB sends, Close Account,
    Send NFT and Sign Message keep their fields across a recreation;
    passwords are not saved.
- **A wallet tool's broadcast is followed as a send's is**
  (`SendArtifactStageActionBar`, `AppState.handleBroadcastCompletion`;
  before: only the history was read again, so revoking an approval, sending
  an NFT, closing an account or token accounts, merging coins, refunding
  storage, deleting a key, changing a trust line and Zcash shielded and MWEB
  sends showed no ongoing-send notification, asked no notification
  permission and ran no refresh after the send)
- **Rechecking a transaction that is still failed says so**
  (`AppState.retryUTXOTransactionStatus`, `assets/strings/` synced from
  spectra; before: "Transaction is confirmed.")
- Docs: `ARCHITECTURE.md` ("Navigation": what outlives a page's
  composition).
- Total: 11 .kt files changed, +68 −31 lines; asset files:
  `assets/strings/` (3 tables); dependencies unchanged; `make lint`
  passing; tests passing in `make test` 4 → 4 and `make test-device` 8 → 8.

## Beta Commit 277

- **Turning off the device check, Auto Lock or Confirm Sends asks the device
  owner first** (`SettingsPage`, `AppState.setDeviceProtection`; before: each
  was a plain switch, so whoever held the unlocked device could turn off what
  guards signing, deleting and resetting)
  - A switch the device owner did not allow off stays on, and the section's
    footer says why. Turning one on asks nothing.
- **The window stays secure until the last secret page leaves**
  (`SecureWindow`, `SecureWindowHolds`; before: each cleared `FLAG_SECURE`
  when it left, so in a transition between two pages that hold it, the
  leaving one cleared the flag the arriving one had set)
- **The send composer keeps its staged send when its page is composed
  again** (`SendScreen`; before: disposing the page let the session go, so
  after a rotation or a theme change recreated the activity, a broadcast
  send came back on its Review step, ready to be built, signed and broadcast
  again)
- **A key export is shown only on a page still on screen and in the
  foreground** (`WalletKeyExportPage`, `AppState.exportWalletKey`; before: an
  export finishing after the page stopped was shown on return)
  - `SeedPhraseRevealState` is `SecretRevealState<Secret>`, which the seed
    phrase reveal and the key export share.
  - A failed read of the keys a wallet exports shows its error and Retry
    (before: an empty list).
- **A copied secret leaves the clipboard after its minute while Spectra is
  in the background** (`copySecretToClipboard`, `SecretClipboardExpiry`, new
  receiver in `AndroidManifest.xml`; before: it was cleared only if the clip
  was still the one copied, which an app in the background cannot read, so
  pasting it into another app left it there)
  - Not in the foreground, the clipboard is cleared whatever it holds; in
    the foreground, a clip copied since is still left alone.
  - An alarm times the minute beside the main thread, so a process the
    system froze or ended after Spectra left the foreground still clears it,
    a little late where the system batches alarms (before: the timer waited
    for the process to run again).
- **Hide Balances covers notifications and three wallet tools**
  (`PlatformNotifications`, `WalletHeldTokensView`, `WalletCoinObjectsView`,
  `WalletTrustLinesView`)
  - A large-movement notification states only the percentage while balances
    are hidden (before: the value too).
  - A send's ongoing row posted while balances are hidden shows the mask in
    place of the amount.
  - Held tokens and Sui coin objects show their balance with the reader's
    decimal separator, and all three tools as `BalanceText` (before: always
    shown, the first two as core wrote them).
- **String tables synced from spectra** (`assets/strings/`: "Authenticate to
  turn off a security setting", "Your portfolio rose by %@ since the last
  sync." and "Your portfolio fell by %@ since the last sync.", new)
- Tests: 2 new
  - secure window 1: the flag cleared while another page still holds it.
  - secret clipboard 1: a secret kept when the clipboard cannot be read, or
    a clip copied since cleared.
- Docs: `ARCHITECTURE.md` ("Device authentication").
- Total: 17 .kt files changed (3 new, 1 renamed), +339 −92 lines; asset
  files: `assets/strings/` (3 tables), `AndroidManifest.xml`; dependencies
  unchanged; `make lint` passing; tests passing in `make test` 3 → 4 and
  `make test-device` 7 → 8.

## Beta Commit 276

- **The history note reads "History before <date> isn't kept by the
  network's nodes."** (`HistoryListState.historyKeptSinceNote`,
  `assets/strings/` synced from spectra; before: "Some history before …";
  core now marks a wallet's history cut whenever the node it reads keeps less
  than the whole chain, whether or not the wallet had older transactions)
- Total: 1 .kt file changed, +1 −1 lines; asset files: `assets/strings/`
  (3 tables); dependencies unchanged; `make lint` passing; tests passing in
  `make test` 3 → 3 and `make test-device` 7 → 7.

## Beta Commit 275

- **String tables synced from spectra** (`assets/strings/`: "Endpoint is not
  one of this network's" removed; core no longer gives it, as each
  endpoint's network is checked once, before any request goes to it)
- Total: no Kotlin changed; asset files: `assets/strings/` (3 tables);
  dependencies unchanged; `make lint` passing; tests passing in `make test`
  3 → 3 and `make test-device` 7 → 7.

## Beta Commit 274

- **History says where a wallet's history starts when its network's nodes
  no longer keep older blocks** (`HistoryScreen`,
  `HistoryListState.historyKeptSinceNote`,
  `HistoryPagingState.historyKeptSince`; core's
  `TransactionSnapshot.truncatedHistory`)
  - A note under the list, "Some history before <date> isn't kept by the
    network's nodes.", names the latest such date among the wallets in view.
- Total: 4 .kt files changed, +43 −6 lines; asset files: `assets/strings/`
  (3 tables); dependencies unchanged; `make lint` passing; tests passing in
  `make test` 3 → 3 and `make test-device` 7 → 7.

## Beta Commit 271

- **The send composer's Contacts menu offers the user's other wallets on the
  network** (`AddressEntryRow` `ownWallets`, `SendRecipientPage`; core's
  `ownWalletRecipients`)
  - They are listed under a "Your wallets" heading over the contacts, each at
    the address core gives it, and picking one fills the recipient field.
  - Contacts is disabled only when the network has neither a saved contact nor
    another wallet (before: no saved contact).
- **SPX6900 draws the letter mark** (`app/src/main/assets/crypto/`:
  `spx6900.svg` removed; spectra's catalog names no artwork for it)
- Docs: `ANDROID-UI.md` (Addresses).
- Total: 2 .kt files changed, +65 −20 lines; asset files: `assets/strings/`
  (3 tables), `assets/crypto/spx6900.svg` (removed); dependencies unchanged;
  `make lint` passing; tests passing in `make test` 3 → 3 and
  `make test-device` 7 → 7.

## Beta Commit 270

- **The send composer's Next no longer depends on another redraw to see the
  recipient core accepted** (`SendFlowState.currentRecipient`; before: the
  form a resolution answered was kept outside snapshot state, so Next, read
  while the recipient was unresolved, updated only because the quote's
  progress redrew the composer, and stayed disabled when the quote landed
  first)
- **Receive from a wallet's page opens on that wallet's address**
  (`AppState.beginReceive`, `ReceiveFlowState.opensOnAddress`,
  `ReceiveScreen`; before: with several wallets, the list asking which wallet
  to receive into)
  - An asset's Receive opens on the address of the one wallet on its
    networks, and on the wallet list when several are
    (`AssetGroupDetailScreen`; before: the list whenever several wallets
    could receive anything).
- **A recipient field's buttons sit under it** (`AddressEntryRow`; the send
  composer, a contact and the wallet tools that send)
  - Paste is a filled button, and Scan and Contacts outlined beside it, on a
    line under the field (before: paste, scan and contact icons inside the
    field's end).
  - Scan is disabled on a device without a camera (before: always enabled),
    and Contacts when no contact is saved on the network (before: hidden);
    the contact page still offers no Contacts button.
- **A seed phrase's Advanced Options opens from the setup page's top bar**
  (`DerivationOptionsAction` in `SetupPage`, `WalletSecretStep`; before: a
  card under the import's entry, or a row in the new phrase's card)
  - The action takes the warning colour once an option is changed, and
    "Customized: …" under the phrase names what was changed and opens the
    page (before: the card or row said so, and named the length and wordlist
    in effect otherwise).
  - The page has Back alone (`WalletDerivationOptionsPage`; before: Done as
    well).
- **Add Wallet's setup pages and Send's steps show their title alone**
  (`WalletSetupPage.title` in place of `WalletSetupPageCopy`, `SendFromPage`,
  `SendRecipientPage`; before: a line under each title that restated it or
  what the form below asks)
- **String tables synced from spectra** (`assets/strings/`: the import's
  three Advanced card subtitles and the 13 page subtitles removed)
- Measured: 2026-11-28, emulator: a wallet's Receive opened on its
  address with two wallets; Next enabled beside a valid recipient; the top
  bar's action opened Advanced Options and "Customized: Word Count" showed
  on return; the recipient row drew Paste filled, Scan outlined and Contacts
  disabled with no saved contact; Send's first two steps and Watch Addresses
  showed their title alone.
- Docs: `ANDROID-UI.md` (component map, Addresses, Options behind a form's
  defaults).
- Total: 13 .kt files changed, +199 −226 lines; asset files:
  `assets/strings/` (3 tables); dependencies unchanged; `make lint` passing;
  `make test` passing; `make test-device` not run.

## Beta Commit 269

- **Icons synced from spectra** (`assets/crypto/`: `cosmos`, `sei`,
  `wormhole`, `thegraph`, `gnosis`, `gho`, `merlin`, `sonic`, `decentraland`,
  `astar`, `monero`, `bitcoingold`, `katana`, `rocketpooleth`, `crvusd`,
  `cbeth` and `ecash`; `assets/chain/`: `cosmos-hub`, `sei`, `sonic` and
  `monero`; redrawn)
- **Pinned Assets lists the pins in Home's order, and a search pins more**
  (`PinnedAssetsScreen.kt`; core's `DashboardPins` and
  `MoveDashboardAssetPin`; before: every pinnable asset as a switch, the pins
  first by symbol)
  - A pin is dragged by its handle into another place and removed with its
    minus button; TalkBack moves it with Move Up and Move Down.
  - A search lists every asset in symbol order with a check on the pinned
    ones, and a tap pins or unpins it without moving the row.
  - With nothing pinned, the page says so and points to the search.
  - A catalog asset's row shows its symbol alone (before: with the network
    of one of its deployments).
- **Home, History and Settings have a small title bar, as on iOS**
  (`DashboardScreen`, `HistoryScreen`, `SettingsPage`; `SpectraPage` and
  `SpectraScaffold` lose `large`; before: a `LargeTopAppBar` that collapsed
  as the page scrolled, while the iOS tabs' titles are inline)
- **The chain picker filters by ZK Rollup, Cosmos and Staking**
  (`ChainTag.title` in `ChainRegistry.kt`; core's `ChainTag.ZK_ROLLUP`,
  `COSMOS` and `STAKING`)
- **History says when a wallet's history could not be read**
  (`HistoryListState`, `HistoryPagingState`; core's
  `walletsWithFailedHistory`)
  - A visible wallet whose last read failed shows Unable to load history with
    Retry, in place of No activity yet (before: No activity yet with Load
    more).
  - Load more shows only for a wallet with a page read and pages left, as
    core now reports.
  - Every history run re-reads the transaction snapshot, the diagnostics
    page's included, through one `refreshHistory` (before: only one that
    stored a record, or Load more; the diagnostics page had a copy of its
    own).
- **Launch runs a foreground refresh, as a return to the app does**
  (`AppActivityObserver.onStart`; before: the first start skipped it, and
  the engine tick reads balances alone, so history and pending sends waited
  for a pull to refresh)
- **String tables synced from spectra** (`assets/strings/`: seven sentences
  and `Cosmos` and `ZK Rollup` new, the page's footer replaced; `Pinned
  Assets` and `Pin Assets` reworded in Chinese)
- Docs: `ANDROID-UI.md` (component map, Typography).
- Total: 14 .kt files changed, +275 −110 lines; asset files: `assets/strings/`
  (3 tables), `assets/crypto/` and `assets/chain/` (21 icons); dependencies
  unchanged; tests passing in `make test` 3 → 3 and `make test-device` 7 → 7;
  `make lint` passing.

## Beta Commit 268

- **A wallet's page has Tokens Held** (`WalletHeldTokensView.kt` new,
  `WalletAction.HELD_TOKENS`, `Routes.AddHeldToken`; core's `walletHeldTokens`)
  - It lists every token the address holds: a tracked one by its symbol, any
    other as Unknown Token by its contract.
  - Add to Known Tokens opens the token form with the network, standard and
    contract fixed and the places the network reported filled in
    (`AddCustomTokenPage` takes `editing` and `held`).
- **A receive code is shared as its QR image with its text, and the
  diagnostics bundle as its file** (`shareFile`, `shareQRCode`, a
  `FileProvider` over `res/xml/shared_files.xml`; before: both as text, and
  a bundle larger than a text share carries failed)
- **An accepted send shows an ongoing notification until its outcome**
  (`PlatformNotifications.startSendProgress`, `reconcileSendProgress`, the
  low-importance `sends` channel; iOS shows a Live Activity)
  - It shows the amount, the destination and the time since the send, and
    the system removes it after an hour with no status.
  - A terminal status removes it; where core sends no notification for the
    outcome, it shows Sent or Send failed for five minutes.
  - The launch and each return to the foreground settle the ones whose
    transaction finished while the app was not running.
- **String tables synced from spectra** (`assets/strings/`: eight sentences
  new; `Aggressive`, `Balanced` and `Conservative` removed)
- Docs: `ANDROID-UI.md` (component map, Notifications), `OPEN-ITEMS.md`
  (Parity with spectra-apple removed).
- Total: 16 .kt files changed (1 new), +312 −49 lines; asset files:
  `assets/strings/` (3 tables); config files: `AndroidManifest.xml`,
  `res/xml/shared_files.xml` (new); dependencies unchanged; `make lint`
  passing; tests passing in `make test` 3 → 3 and `make test-device` 7 → 7.

## Beta Commit 267

- **A chain or wallet badge is a rounded square, a coin or token badge a
  disc** (`BadgeKind`, `kind = BadgeKind.CHAIN` wherever the mark is a
  chain's)
  - A chain badge draws spectra's `icons/chain/` from `assets/chain/`
    (before: the native coin's disc from `assets/crypto/`).
  - A badge with no artwork falls back to its letter on its own shape, and
    its shadow takes that shape (before: always a circle).
- **Send's review shows the network's mark beside the network's name**
  (`SendAmountSummaryView`; before: the coin's mark in review, the
  network's while sending)
- **`Chain.artworkName` removed** (`models/ChainRegistry.kt`; nothing read
  it)
- **`scripts/export-android-icons.sh` syncs and checks spectra's
  `icons/chain/` into `assets/chain/`**
- **Icons synced from spectra** (`assets/chain/` new, 92 icons; `arc`,
  `robinhood` and `ton` removed from `assets/crypto/`)
- Docs: `AGENTS.md` (Icons), `scripts/README.md`.
- Total: 17 .kt files changed, +68 −45 lines; asset files:
  `app/src/main/assets/chain/` (92 icons, new), 3 icons removed from
  `assets/crypto/`; config files: `scripts/export-android-icons.sh`;
  dependencies unchanged; `make lint` and `make build` passing; tests
  passing in `make test` 3 → 3; `make test-device` not run.

## Beta Commit 266

- **Crypto Wiki removed** (`wiki` package, `Routes.CryptoWiki` and
  `Routes.ChainWiki`, Settings' Help & About row; a coin's description is on
  its Known Tokens page, a chain's on its network page in Add Wallet)
- **A network's page in Add Wallet has an info button that opens what the
  chain is** (`ChainDetailPage` and `ChainDetailRoute` new,
  `WalletSetupMethodsPage`)
  - The page shows core's description, tags, family, consensus and state
    model from `ChainEntry`; a testnet shows its mainnet's.
  - The button is on the Add Keys page a watched wallet opens too.
- **Known Tokens lists core's `CommittedState.knownTokens`**
  (`TokenPreferencesState.tokens`, `TokenRegistrySettingsPage`,
  `TokenRegistryDetailPage`, `SettingsTokenComponents.kt`)
  - Native coins and test coins are listed, one row per token (before:
    contract tokens only, grouped by token id here).
  - The Network filter lists every network (before: networks that host
    tokens), and a Tag filter offers Stablecoin and Meme.
  - A token's page shows its description, tags and circulation model, and a
    native deployment's standard reads "Native".
  - A token's badge takes the token's colour (before: its network's).
- **A native coin's page on Home has the Token Details button too**
  (`AssetGroupDetailScreen`; before: tokens with a contract deployment only)
- **The chain picker's Chain Info button and its gas-token sheet removed**
  (`AllChainsSelectionPage`, in Add Wallet and a contact's network picker)
- **`SpectraTagRow` is a shared component** (`components/SpectraInputs.kt`;
  before: `WikiTagRow` in the wiki)
- **String tables synced from spectra** (`assets/strings/`:
  `knownTokens.onChains` replaces `wiki.asset.onChains`, `Network Details`
  new; `Crypto Wiki`, `Filter by tag`, `Search coins and chains` and the
  seven strings of the chain picker's Chain Info sheet removed);
  `AndroidStrings` drops `No wiki page` and
  `The Crypto Wiki has no page for this.`
- Measured: 2026-11-28, emulator: Add Wallet → Bitcoin → info
  shows the chain page; Known Tokens lists native coins (ETH on 15 chains),
  and ETH's page shows its description, circulation model and native
  networks; the Add Wallet list's bar holds only Sort and Filter.
- Docs: `ARCHITECTURE.md` (Layout).
- Total: 21 .kt files changed (1 new, 4 removed), +271 −674 lines; resource
  files: `assets/strings/` (6 tables); config files unchanged; dependencies
  unchanged; `make lint` and `make build` passing; tests passing in
  `make test` 3 → 3 and `make test-device` 7 → 7.

## Beta Commit 265

- **The launcher icon is written from spectra's `icons/appicon/`**
  (`scripts/launcher-icon.py` new, run by `scripts/export-android-icons.sh`
  and `make icons`; `res/drawable/ic_launcher_foreground.xml`,
  `ic_launcher_monochrome.xml`, `res/values/ic_launcher_background.xml`)
  - The foreground and the background colour come from
    `SpectraLogo-Light.svg`, the monochrome layer from
    `SpectraLogo-Tinted.svg` (before: drawn by hand after spectra-apple's
    sources).
  - The bars span 32.9–75.1 dp of the 108 dp layer, the source's 1024 units
    on the 72 dp the launcher shows (before: rounded to 33–75 dp).
  - The background colour is `ic_launcher_background`, in a file of its own
    (before: `spectra_icon_background` in `colors.xml`).
  - `make icons` refuses a spectra checkout without `icons/appicon/`, and a
    source that is not a 1024-unit square of the full tile and filled paths.
- **Core's package is linked from `core-android/`** (`app/build.gradle.kts`,
  `.gitignore`; before: `SpectraCoreAndroid/`)
- **`make lint` runs the string scan and the icon check before Android lint**
  (`Makefile`)
  - `scripts/missing-strings.py` runs in it (before: by hand).
  - `scripts/export-android-icons.sh --check`, with `launcher-icon.py
    --check`, fails naming each crypto icon or launcher icon layer that is not
    what the export writes; it writes nothing.
  - It needs `SPECTRA`, a spectra checkout (before: none).
- Docs: `AGENTS.md` (Repositories, CHANGELOG, Platform constraints, Icons,
  Verification), `README.md` (Building, Verification), `KOTLIN-BINDINGS.md`
  (The core package, Changing the Rust API, Common errors), `OPEN-ITEMS.md`
  (Tests and checks), `scripts/README.md` (`export-android-icons.sh`,
  `launcher-icon.py`, `missing-strings.py`).
- Total: 1 .kt file changed, +1 −1 lines (a comment); resource files:
  `res/drawable/` (2 changed), `res/values/ic_launcher_background.xml` (new),
  `res/values/colors.xml`, `res/mipmap-anydpi/ic_launcher.xml`; config
  files: `app/build.gradle.kts`, `.gitignore`, `Makefile`; scripts
  `scripts/launcher-icon.py` (new), `scripts/export-android-icons.sh`;
  dependencies unchanged; `make lint` and `make build` passing; tests passing
  in `make test` 3 → 3; `make test-device` not run.

## Beta Commit 264

- **47 crypto icons show their projects' current marks**
  (`app/src/main/assets/crypto/`, from spectra's library; spectra's
  `docs/audits/icons-2026-11-27/`)
- **AERO draws Aero's token mark** (`app/src/main/assets/crypto/`: `aero.svg`
  replaces `aerodrome.svg`; spectra's catalog lists the Aero token in place
  of the legacy Aerodrome AERO)
- **Blast's and USDB's icons are removed** (`app/src/main/assets/crypto/`:
  `blast.svg`, `usdb.svg`; spectra no longer catalogues Blast, which shut its
  L2 down on 2026-11-04)
- Total: no .kt files changed; asset files: `app/src/main/assets/crypto/`
  (47 changed, 1 new, 3 removed); dependencies unchanged; `make lint` and
  `make build` passing; tests passing in `make test` 3 → 3 and `make
  test-device` 7 → 7.

## Beta Commit 263

- **The shared string tables are spectra's, and this app's own sentences
  have tables of their own** (`app/src/main/assets/strings/`,
  `AppLocalization`, `scripts/export-android-strings.sh`, `make strings`)
  - `RuntimeStrings.<locale>.json` are synced from spectra's `strings/` by
    `make strings SPECTRA=<spectra>` (before: copies of spectra-apple's
    tables, with this app's sentences added by hand).
  - The 15 sentences only this app shows are in `AndroidStrings.<locale>.json`,
    which `AppLocalization` reads together with the shared table of the same
    language (before: in the copied `RuntimeStrings` tables).
  - `scripts/missing-strings.py` reads both tables, and also fails on an
    `AndroidStrings` key the shared table has and on one a language lacks.
- Measured: 2026-11-27, emulator, app language zh-Hans: the home page
  (shared table), "Screen Lock" in Settings and the Tor page footer
  (`AndroidStrings`) read in Chinese.
- Docs: `AGENTS.md` (Repositories, Docs table, Strings), `ANDROID-UI.md`
  (Words), `OPEN-ITEMS.md` ("The string tables are copies" removed),
  `scripts/README.md`.
- Total: 1 .kt file changed, +14 −10 lines; asset files:
  `app/src/main/assets/strings/RuntimeStrings.*.json`,
  `AndroidStrings.en.json`, `.zh-Hans.json`, `.zh-Hant.json` (new); config
  and scripts: `Makefile`, `scripts/missing-strings.py`,
  `scripts/export-android-strings.sh` (new); dependencies unchanged; tests
  passing in `make test` 3 → 3; `make test-device` not run.

## Beta Commit 262

- **Core's endpoint messages are translated as core now words them**
  (`app/src/main/assets/strings/RuntimeStrings.*.json`, spectra-apple's
  tables)
  - "Endpoint is not one of this network's" (before: "Endpoint is not this
    network's indexer").
  - "no check for this API and its declared capabilities" (before: "no health
    check for the declared capabilities").
  - "no explorer serves this chain's transaction history" is deleted; core no
    longer gives it.
- Total: no .kt files changed; asset files:
  `app/src/main/assets/strings/RuntimeStrings.en.json`, `.zh-Hans.json`,
  `.zh-Hant.json`; dependencies unchanged; tests passing in `make test`
  3 → 3 and `make test-device` 7 → 7.

## Beta Commit 261

- Docs: `AGENTS.md` "CHANGELOG" (the rules written out here instead of
  pointing to spectra's; `Total:` names dependencies and says which test
  target was not run); `CHANGELOG.md` (every section checked against its
  commit: `+X −Y lines` in `Total:` counts the .kt files' lines, Beta Commits
  257 to 259 state their dependencies and the test targets not run, packed
  entries split, an unchanged `README.md` claim removed from Beta Commit
  254).
- Total: No code changed.

## Beta Commit 259

- **Thirty-seven icons** (`app/src/main/assets/crypto/`), synced from core's
  library: 37 of the 44 tokens core's catalog adds (the other seven name no
  artwork).
- Total: no .kt files changed; data files: `app/src/main/assets/crypto/` (37
  new); dependencies unchanged; `make test` and `make test-device` not run.

## Beta Commit 258

- **Source directories leave out the root package** (`app/src/main/kotlin/`,
  `app/src/test/kotlin/`, `app/src/androidTest/kotlin/`): `dev.spectra.send`
  is `send/`, as Kotlin's coding conventions recommend; packages are unchanged
  (before: `dev/spectra/send/`).
- Docs: `AGENTS.md` (Kotlin conventions), `ARCHITECTURE.md` (Layout).
- Total: 160 .kt files moved, no line changed; data and config files: none;
  dependencies unchanged; tests passing in `make test` 3 → 3
  (`make test-device` not run).

## Beta Commit 257

- **A network fee is labelled with the asset it is paid in**
  (`Chain.feeSymbol`; `models/AmountPresentation.kt` `formattedNetworkFee`,
  `compactNetworkFee`; `send/SendNetworkStep.kt`): core's
  `ChainEntry.fee_symbol`, VTHO on VeChainThor (before: the coin's symbol,
  VET).
- **The new import formats and derivation profiles have titles**
  (`WalletSecretFormat.title`, `DerivationProfile.title`): Algorand's 25-word
  mnemonic, Tezos's `edsk` key, a Stark key, Hedera's DER key, and the ECDSA
  and EVM profiles, in all three languages.
- **Twenty-five icons** (`app/src/main/assets/crypto/`), synced from core's
  library: 24 of the 25 mainnets core adds (Kava's icon was already there)
  and VTHO.
- **The named-account hint names no NEAR term**
  (`wallets/WalletSecretStep.kt`): the import checks that the key controls the
  account (before: "one of its full-access keys"), as Hedera's named accounts
  also use the field.
- **Core's 35 new sentences are translated** (`app/src/main/assets/strings/`,
  spectra-apple's tables): the refusals and import messages of the 25 mainnets
  core adds, and the text memo's per-network length.
- Docs: `scripts/README.md` (`missing-strings.py`, which no Makefile target
  runs); `CHANGELOG.md` (the sections from "Restore the Android starting
  point" to Beta Commit 256, matched to their commits).
- Total: 19 .kt files changed, +53 −40 lines; data files:
  `app/src/main/assets/strings/` (3), `app/src/main/assets/crypto/` (25 new);
  dependencies unchanged; tests passing in `make test` 3 → 3 and
  `make test-device` 7 → 7.

## Beta Commit 256

- **The Android app is spectra-apple's, page for page, in Compose and
  Material 3** (`app/src/main/kotlin/dev/spectra/`; before: a `MainActivity`
  stub)
  - Home, History and Settings tabs, each with its own Navigation 3 back stack;
    a page's flow is pushed on the tab it started from and the navigation bar
    shows only at a tab's root.
  - Every iOS page is ported: dashboard and notices, wallets (create, import,
    watch, detail, advanced, key export, copy to a network, funds finder),
    wallet tools, staking, send and receive, history and the transaction page,
    settings, diagnostics and the crypto wiki; a QR image and a diagnostics
    bundle are shared as text, and a send has a notification instead of a
    Live Activity (`docs/OPEN-ITEMS.md`).
  - `AppState` is the process's one store, its projections adopted from core
    with one writer each and every edit a command through `StateCommandQueue`,
    as spectra-apple's (`docs/ARCHITECTURE.md`).
  - Core's database is `spectra_state.db` in the no-backup directory, and the
    six preferences only Android keeps are the `settings.platform` shared
    preferences (`app/WalletServiceBridge.kt`, `app/AppUserPreferences.kt`).
  - One orange accent as Material 3's `primary`, no dynamic colour, and the iOS
    spacing and radius steps (`components/`, `docs/ANDROID-UI.md`).
- **Secrets are sealed with Android Keystore keys** (`app/SecureStores.kt`
  `KeystoreSecretStore`)
  - Each value is AES-256-GCM sealed under a Keystore key and written under
    the no-backup directory, named by its key's SHA-256; the device key is
    wrapped by a second key, in StrongBox where the device has one.
  - Both keys work only while the device is unlocked and ask for no
    authentication; storing a secret or wrapping the device key on a device
    without a screen lock is refused, and nothing in the app is backed up or
    transferred (`allowBackup="false"`, data extraction rules).
- **Device authentication is `BiometricPrompt`** with strong biometrics or the
  screen lock (`app/DeviceServices.kt`)
  - It is asked for secret material always, and for unlocking, sends,
    deleting and resetting when the settings ask.
  - The lock, and a store this build cannot read with its discard, cover the
    app in a full-screen dialog.
  - The recents screen never shows the app's content.
- **A recovery phrase or private key on screen keeps the window out of
  screenshots, recordings and recents** (`components/SpectraScaffold.kt`
  `SecureWindow`, `FLAG_SECURE`).
- **A copied secret is marked sensitive and cleared after 60 s**
  (`components/SpectraInputs.kt` `copySecretToClipboard`).
- **Android services**
  - Price alerts, large movements and a send's final status are notifications
    on Transactions and Price Alerts channels (`app/PlatformNotifications.kt`).
  - QR codes are drawn with ZXing and scanned with CameraX
    (`components/QRCodes.kt`).
  - Core's refresh policy reads the validated or metered network, Data Saver,
    power saving and the battery, and the app refreshes on returning to the
    foreground (`app/DeviceServices.kt`, `app/SpectraApplication.kt`).
- **The Gradle project is at the repository's root** (before: `kotlin/`)
  - `minSdk` 33, `targetSdk` 37, `compileSdk` 37.2, `versionName` 0.1
    (before: 26, 34, 34, 1.0).
  - Versions are kept in a version catalog, `gradle/libs.versions.toml`, and
    the build runs on the Gradle 9.9.2 wrapper.
  - A release build is minified and resource-shrunk by R8, keeping JNA and the
    UniFFI bindings (`app/proguard-rules.pro`).
- **Core is linked as `SpectraCoreAndroid/`** (`app/build.gradle.kts`)
  - The package spectra's `make android` builds; its libraries and Kotlin
    bindings are added to the app's sources.
  - A build without it, or a release build with a dev one, stops with what to
    do.
- **The string tables are spectra-apple's `RuntimeStrings`**
  (`app/src/main/assets/strings/`)
  - `models/AppLocalization.kt` reads them with Apple's format specifiers.
  - 20 sentences, in all three languages, hold wording only Android has.
  - The system's per-app language setting offers the three languages
    (`res/xml/locales_config.xml`).
- **Core's crypto icons are app assets** (`app/src/main/assets/crypto/`, 123
  SVGs), synced by `scripts/export-android-icons.sh` and drawn with
  AndroidSVG.
- **The launcher icon is the iOS icon's bars on black, with a themed
  monochrome layer** (`res/drawable/`, `res/mipmap-anydpi/`).
- **Make targets** `lint`, `test`, `test-device`, `build`, `release`,
  `install` and `icons`.
- **`scripts/missing-strings.py` finds a looked-up sentence a table lacks.**
- Tests: 10 new
  - Secret store 5: a missing value read as present, a value stored in the
    clear or in another class's directory, a delete that leaves it, a device
    key stored unwrapped, a corrupt or tampered wrapping read as a key.
  - Core 2: the library failing to load through JNA, a fresh store opening
    with data.
  - Strings 3: Apple's specifiers read wrongly by Java's formatter.
- Docs: `README.md` "Development" (new; the introduction rewritten);
  `AGENTS.md` "Repositories", "Docs", "Verification", "Platform constraints",
  "Kotlin conventions", "Strings", "Icons" (new), "CHANGELOG", "Status"
  (removed); `docs/ARCHITECTURE.md`, `docs/ANDROID-UI.md`,
  `docs/KOTLIN-BINDINGS.md`, `docs/OPEN-ITEMS.md`, `scripts/README.md` (new).
- Total: 161 .kt files changed (160 new, 1 deleted), +31314 −27 lines; data
  and config files: the Gradle build (`settings.gradle.kts`,
  `build.gradle.kts`, `app/build.gradle.kts`, `gradle.properties`,
  `gradle/libs.versions.toml`, the wrapper's 4 files; `kotlin/`'s 3 .kts and
  its manifest deleted), `app/proguard-rules.pro`,
  `app/src/main/AndroidManifest.xml`, `app/src/main/res/` (9 new,
  `values/strings.xml` moved from `kotlin/`), `app/src/main/assets/`
  (`strings/` 4, `crypto/` 123, `BuyProviders.json`), `Makefile`,
  `.gitignore`, `scripts/export-android-icons.sh`,
  `scripts/missing-strings.py`; dependencies: Android Gradle plugin 8.2.0 →
  9.5.2, Kotlin 1.9.22 → 2.4.21 (the Compose compiler plugin; `kotlin-android`
  removed), Compose `ui` 1.6.0 and `material3` 1.3.0 → Compose BOM 2026.11.01,
  `activity-compose` 1.8.2 → 1.13.0, JNA 5.14.0 → 5.19.1, added `core-ktx`,
  `lifecycle-runtime-compose`, `lifecycle-process`, Navigation 3, `biometric`,
  `fragment-ktx`, CameraX, `material-icons-extended`,
  `kotlinx-coroutines-android`, ZXing, AndroidSVG, and for tests JUnit 4.13.2,
  `kotlinx-coroutines-test`, AndroidX Test and Compose `ui-test-junit4`; tests
  passing in `make test` 0 → 3 and `make test-device` 0 → 7.

## Beta Commit 254

- **`docs/CHANGELOG.md` records what each commit changed, newest first, from
  Beta Commit 37 on**, written from the git history; `AGENTS.md` gains a
  "CHANGELOG" section on how it is written and tidied before a commit, and its
  Git rule points there.
- **`scripts/build-android.sh` and `scripts/bindgen-android.sh` are deleted**
  (both built the `ffi/` crate, which spectra no longer has, so neither
  ran).
- Docs: `CHANGELOG.md` (new); `AGENTS.md` "Git", "CHANGELOG" (new).
- Total: no .kt files changed; data and config files:
  `scripts/build-android.sh`, `scripts/bindgen-android.sh` (deleted);
  dependencies unchanged; no tests.

## Beta Commit 251

- **The README no longer assumes where the spectra checkout is** (`README.md`):
  Android work builds core from a spectra checkout as a `cdylib` for each
  Android ABI, as spectra's `make apple` builds a package for spectra-apple
  (before: from `../Spectra`).
- **spectra's `AGENTS.md` applies once the app builds against core**
  (`AGENTS.md`): its Rule 0 and Funds and keys cover everything here (before:
  add `@../Spectra/AGENTS.md` to `CLAUDE.md`).
- Docs: `README.md`; `AGENTS.md` "Status".
- Total: No code changed.

## Beta Commit 250

- **Android work starts from a spectra checkout beside this repository instead
  of a `spectra/` submodule** (`README.md`): core is built from `../Spectra`,
  with spectra's `scripts/build-apple-package.sh` as the model, and the bindings
  come from its `tools/uniffi-bindgen`.
- **`AGENTS.md` says to load `@../Spectra/AGENTS.md` once the app builds against
  core** (before: `@spectra/AGENTS.md` once `spectra/` is a submodule).
- Docs: `README.md`; `AGENTS.md` "Status".
- Total: No code changed.

## Restore the Android starting point

- **This repository starts from the Android files as they were before Beta
  Commit 236**: the Compose `MainActivity` stub with its Gradle setup in
  `kotlin/`, and `scripts/build-android.sh` and `scripts/bindgen-android.sh`,
  restored unchanged.
- **`README.md` says the app is not started and where the work begins**: none of
  it builds, because the scripts compile an `ffi/` crate that core no longer
  has; work starts by taking spectra as the `spectra/` git submodule, building
  `spectra/core` as a `cdylib` for each Android ABI, and generating bindings
  with `spectra/tools/uniffi-bindgen --language kotlin`.
- **`AGENTS.md`, `CLAUDE.md`, `LICENSE` and `.gitignore` added**
  - `AGENTS.md`, which `CLAUDE.md` loads: no commit or push unless asked, and
    spectra's rules to be loaded once `spectra/` is a submodule.
  - `LICENSE`: GPL-3.0.
  - `.gitignore`: Gradle and Android Studio output, the generated bindings and
    the native libraries.
- Docs: `README.md`, `AGENTS.md` and `CLAUDE.md` (new).
- Total: 1 .kt file changed (1 new), +27 −0 lines; data and config files:
  `kotlin/build.gradle.kts`, `kotlin/settings.gradle.kts`,
  `kotlin/app/build.gradle.kts`, `kotlin/app/src/main/AndroidManifest.xml`,
  `kotlin/app/src/main/res/values/strings.xml`, `scripts/build-android.sh`,
  `scripts/bindgen-android.sh`, `.gitignore`, `LICENSE`; dependencies as before
  Beta Commit 236; test functions unchanged at 0.

## Beta Commit 236

- **Android app removed**: `kotlin/` (the `MainActivity` stub and its Gradle
  setup) and both scripts are deleted, leaving no files.
- Total: 1 .kt file changed (1 deleted), +0 −27 lines; data and config files:
  `kotlin/build.gradle.kts`, `kotlin/settings.gradle.kts`,
  `kotlin/app/build.gradle.kts`, `kotlin/app/src/main/AndroidManifest.xml`,
  `kotlin/app/src/main/res/values/strings.xml`, `scripts/build-android.sh`,
  `scripts/bindgen-android.sh` (all deleted); dependencies: all removed; test
  functions unchanged at 0.

## Beta Commit 231

- **Placeholder `Bindings` and `WalletStore` removed**
  (`kotlin/app/src/main/kotlin/dev/spectra/core/`): the app is the
  `MainActivity` stub alone.
- Total: 2 .kt files changed (2 deleted), +0 −18 lines; data and config files:
  none; dependencies unchanged; test functions unchanged at 0.

## Beta Commit 214

- **The `WalletStore` placeholder names core's `ResidentState` as the state it
  will hold** (before: `CoreAppState`); comment only.
- Total: 1 .kt file changed, +1 −1 lines; data and config files: none;
  dependencies unchanged; test functions unchanged at 0.

## Beta Commit 175

- **The comment on the release-built binding generator stands on its own**
  (`scripts/bindgen-android.sh`): the build profile does not reach the generated
  bindings, so it only makes generation faster (before: it referred to
  `bindgen-ios.sh`).
- Total: no .kt files changed; data and config files:
  `scripts/bindgen-android.sh`; dependencies unchanged; test functions
  unchanged at 0.

## Beta Commit 145

- **`bindgen-android.sh` runs the binding generator as a release build** (`cargo
  run --release`) against the debug library; the generated bindings are the
  same.
- Total: no .kt files changed; data and config files:
  `scripts/bindgen-android.sh`; dependencies unchanged; test functions
  unchanged at 0.

## Beta Commit 43

- **`Kotlin/` renamed to `kotlin/`**; the output paths in both scripts follow.
- Total: 3 .kt files moved, no line changed; data and config files: `kotlin/`
  (5 moved), `scripts/build-android.sh`, `scripts/bindgen-android.sh`;
  dependencies unchanged; test functions unchanged at 0.

## Beta Commit 37

- **Android app skeleton** (`Kotlin/`)
  - A Compose `MainActivity` that shows "Spectra".
  - `dev.spectra.core.Bindings`, which loads `libspectra_core`, and an empty
    `WalletStore`, both placeholders for the UniFFI bindings.
  - `compileSdk` and `targetSdk` 34, `minSdk` 26.
- **Scripts that build core for Android** (`scripts/`)
  - `build-android.sh` compiles the `ffi/` crate with `cargo-ndk` for arm64-v8a,
    armeabi-v7a and x86_64 and copies `libspectra_core.so` into `jniLibs/`;
    `--release` builds the release profile.
  - `bindgen-android.sh` builds the `ffi/` crate for the host and generates
    Kotlin UniFFI bindings into `Kotlin/app/src/main/kotlin/uniffi/`.
- Total: 3 .kt files changed (3 new), +45 −0 lines; data and config files:
  `Kotlin/build.gradle.kts`, `Kotlin/settings.gradle.kts`,
  `Kotlin/app/build.gradle.kts`, `Kotlin/app/src/main/AndroidManifest.xml`,
  `Kotlin/app/src/main/res/values/strings.xml`, `scripts/build-android.sh`,
  `scripts/bindgen-android.sh`; dependencies: added Android Gradle plugin
  8.2.0, Kotlin Android 1.9.22, `activity-compose` 1.8.2, Compose `ui` 1.6.0,
  `material3` 1.3.0, JNA 5.14.0; test functions unchanged at 0.