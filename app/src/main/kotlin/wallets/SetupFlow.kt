package com.precipite.spectra.wallets

import com.precipite.spectra.models.AppLocalization
import uniffi.spectra_core.WalletSetupMethod

/**
 * Ordered wallet-setup pages. Navigation and the step indicator derive from
 * this list.
 */
data class SetupFlow(val pages: List<WalletSetupPage>) {
    /** Linear index of [page] within this flow, or `null` for a page this flow does not visit. */
    fun index(page: WalletSetupPage): Int? = pages.indexOf(page).takeIf { it >= 0 }

    /**
     * Page to advance to from [current], or `null` if already at the end
     * (the primary action then submits instead of routing).
     */
    fun next(current: WalletSetupPage): WalletSetupPage? {
        val i = index(current) ?: return null
        return pages.getOrNull(i + 1)
    }

    companion object {
        /**
         * The pages for adding a wallet by [method]. The network was chosen
         * before the form opened, so no flow asks for it.
         */
        fun forMethod(method: WalletSetupMethod): SetupFlow = when (method) {
            // A new phrase is checked straight after it is written down, while
            // the paper is still in hand; the name and password come last.
            WalletSetupMethod.CREATE_PHRASE -> SetupFlow(
                listOf(WalletSetupPage.SEED_PHRASE, WalletSetupPage.BACKUP_VERIFICATION, WalletSetupPage.WALLET_NAME),
            )
            WalletSetupMethod.IMPORT_PHRASE, WalletSetupMethod.IMPORT_PRIVATE_KEY ->
                SetupFlow(listOf(WalletSetupPage.SEED_PHRASE, WalletSetupPage.WALLET_NAME))
            WalletSetupMethod.WATCH_ADDRESSES, WalletSetupMethod.WATCH_ACCOUNT_XPUB,
            WalletSetupMethod.WATCH_VIEW_KEY, WalletSetupMethod.WATCH_MULTISIG,
            -> SetupFlow(listOf(WalletSetupPage.WATCH_ADDRESSES, WalletSetupPage.WALLET_NAME))
        }

        /** Edit existing wallet: a single page, the name field. */
        val editWallet = SetupFlow(listOf(WalletSetupPage.WALLET_NAME))
    }
}

/** A page of the wallet-setup flow; [SetupFlow] lists them in order for each import method. */
enum class WalletSetupPage {
    WATCH_ADDRESSES,
    SEED_PHRASE,
    BACKUP_VERIFICATION,

    /** The name, and the optional password a wallet with a secret may take. */
    WALLET_NAME,
    ;

    /**
     * What the page calls itself, its heading alone: what it asks for is the
     * form under it. Exhaustive so every new page must supply one.
     *
     * The page alone does not decide what it is called — "seed phrase" reads
     * as *record* one when creating a wallet and *enter* one when importing —
     * so the title takes the mode alongside the page.
     */
    fun title(mode: WalletDraftMode): String = when (this) {
        WALLET_NAME -> if (mode == WalletDraftMode.Edit) {
            AppLocalization.string("import_flow.editWalletTitle")
        } else {
            AppLocalization.string("import_flow.name_your_wallet")
        }
        BACKUP_VERIFICATION -> AppLocalization.string("import_flow.backupVerificationTitle")
        WATCH_ADDRESSES -> when (mode) {
            WalletDraftMode.Setup(WalletSetupMethod.WATCH_ACCOUNT_XPUB) -> AppLocalization.string("Watch Account")
            WalletDraftMode.Setup(WalletSetupMethod.WATCH_MULTISIG) -> AppLocalization.string("Watch Multisig")
            WalletDraftMode.Setup(WalletSetupMethod.WATCH_VIEW_KEY) -> AppLocalization.string("Watch with View Key")
            else -> AppLocalization.string("import_flow.watchAddressesTitle")
        }
        SEED_PHRASE -> when (mode) {
            WalletDraftMode.Setup(WalletSetupMethod.IMPORT_PRIVATE_KEY) -> AppLocalization.string("import_flow.enterPrivateKeyTitle")
            WalletDraftMode.Setup(WalletSetupMethod.CREATE_PHRASE) -> AppLocalization.string("import_flow.recordSeedPhraseTitle")
            else -> AppLocalization.string("import_flow.enterSeedPhraseTitle")
        }
    }
}

/**
 * A wallet added with a phrase or a key may seal it under a password; a
 * watched one has nothing to seal, and a rename changes no secret.
 */
val WalletDraftMode.takesWalletPassword: Boolean
    get() = when (this) {
        is WalletDraftMode.Setup -> when (method) {
            WalletSetupMethod.CREATE_PHRASE, WalletSetupMethod.IMPORT_PHRASE, WalletSetupMethod.IMPORT_PRIVATE_KEY -> true
            else -> false
        }
        WalletDraftMode.Edit -> false
    }
