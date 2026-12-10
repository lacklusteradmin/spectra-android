package com.precipite.spectra.wallets.tools

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.components.SpectraColors
import com.precipite.spectra.components.SpectraLabel
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.userErrorMessage
import com.precipite.spectra.wallets.title
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uniffi.spectra_core.MoneroKeyImageImport
import uniffi.spectra_core.WalletAction
import uniffi.spectra_core.WalletState

/**
 * A view-only Monero wallet's key images, imported from the file the wallet
 * holding the spend key exports. Core checks each against the output it
 * names and scans again; the sync below shows that scan.
 */
@Composable
internal fun MoneroKeyImagesView(wallet: WalletState) {
    val app = LocalAppState.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var imported by remember { mutableStateOf<MoneroKeyImageImport?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }
    var imports by remember { mutableIntStateOf(0) }

    fun importFile(uri: Uri) {
        scope.launch {
            isWorking = true
            error = null
            imported = null
            try {
                // A file that cannot be opened reads as empty, which core
                // refuses as no key image file.
                val file = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                } ?: ByteArray(0)
                imported = app.bridge.ready().importMoneroKeyImages(wallet.id, file)
                imports += 1
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = userErrorMessage(failure)
            } finally {
                isWorking = false
            }
        }
    }

    val chooser = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::importFile)
    }

    SpectraPage(title = WalletAction.IMPORT_KEY_IMAGES.title) {
        ToolSection(
            footer = AppLocalization.string(
                "A view-only wallet does not see what it spends. Export the key images from the wallet that holds the spend key (export_key_images in monero-wallet-cli) and choose the file here; the wallet then scans again from its restore height.",
            ),
        ) {
            Button(onClick = { chooser.launch(arrayOf("*/*")) }, enabled = !isWorking, modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
                    Text(AppLocalization.string("Choose Key Image File"))
                    if (isWorking) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                }
            }
            imported?.let { result ->
                SpectraLabel(
                    text = AppLocalization.format(
                        "Key images matched to this wallet's outputs: %1\$lld of %2\$lld.",
                        result.matched.toLong(),
                        result.inFile.toLong(),
                    ),
                    icon = Icons.Outlined.CheckCircle,
                    color = SpectraColors.semantic.success,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        error?.let { WalletToolErrorSection(it) }
        // Drawn again after an import, which starts the scan over.
        key(imports) { MoneroSyncView(walletId = wallet.id) }
    }
}
