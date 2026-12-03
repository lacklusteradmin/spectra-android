package com.precipite.spectra.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.PersistableBundle
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isSensitiveData
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.ChainCatalog
import com.precipite.spectra.models.color
import com.precipite.spectra.models.entry
import com.precipite.spectra.models.reviewWarningMessages
import com.precipite.spectra.models.title
import com.precipite.spectra.models.userErrorMessage
import kotlinx.coroutines.delay
import uniffi.spectra_core.AddressBookEntry
import uniffi.spectra_core.Chain
import uniffi.spectra_core.ChainTag
import uniffi.spectra_core.OwnWalletRecipient
import uniffi.spectra_core.SendArtifact
import uniffi.spectra_core.chainMatchesSearch
import uniffi.spectra_core.readScannedAddress
import java.io.File

// ── Clipboard ────────────────────────────────────────────────────────────

/** Put [text] on the clipboard. */
fun copyToClipboard(context: Context, text: String, label: String = "Spectra") {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText(label, text))
}

/** How long a copied secret stays on the clipboard if nothing replaces it. */
const val SECRET_CLIPBOARD_LIFETIME_MILLIS = 60_000L

/**
 * Put a secret — a seed phrase, a private or spend key — on the clipboard,
 * marked sensitive so the system's paste preview hides it, and clear it
 * after a minute ([SecretClipboardExpiry]).
 */
fun copySecretToClipboard(context: Context, secret: String) {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return
    val clip = ClipData.newPlainText("Spectra", secret).apply {
        description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
    }
    clipboard.setPrimaryClip(clip)
    SecretClipboardExpiry.schedule(context, clip.description.timestamp)
}

/**
 * Copies [value] and says so for a moment: the icon turns to a check. With a
 * [title] it is a tonal button; without, an icon button for the end of a row.
 */
@Composable
fun CopyButton(value: String, modifier: Modifier = Modifier, title: String? = null, wide: Boolean = false, enabled: Boolean = true) {
    val context = LocalContext.current
    var didCopy by remember { mutableStateOf(false) }
    LaunchedEffect(didCopy) {
        if (didCopy) {
            delay(1500)
            didCopy = false
        }
    }
    val copy = {
        copyToClipboard(context, value)
        didCopy = true
    }
    val icon = if (didCopy) Icons.Outlined.Check else Icons.Outlined.ContentCopy
    if (title != null) {
        FilledTonalButton(onClick = copy, modifier = if (wide) modifier.fillMaxWidth() else modifier, enabled = enabled) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            SpectraGap()
            Text(if (didCopy) AppLocalization.string("Copied") else title)
        }
    } else {
        IconButton(onClick = copy, modifier = modifier, enabled = enabled) {
            Icon(
                icon,
                contentDescription = AppLocalization.string(if (didCopy) "Copied" else "Copy"),
                tint = if (enabled) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
        }
    }
}

/** A row that copies [value] wherever it is tapped and ends in the copy icon. */
@Composable
fun CopyRow(value: String, modifier: Modifier = Modifier, padded: Boolean = true, content: @Composable RowScope.() -> Unit) {
    val context = LocalContext.current
    var didCopy by remember { mutableStateOf(false) }
    LaunchedEffect(didCopy) {
        if (didCopy) {
            delay(1500)
            didCopy = false
        }
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = AppLocalization.string("Copy")) {
                copyToClipboard(context, value)
                didCopy = true
            }
            .then(if (padded) Modifier.spectraRowPadding() else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
    ) {
        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, content = content)
        Icon(
            if (didCopy) Icons.Outlined.Check else Icons.Outlined.ContentCopy,
            contentDescription = AppLocalization.string(if (didCopy) "Copied" else "Copy"),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

// ── Links and sharing ────────────────────────────────────────────────────

/** Open [url] in the browser, as a link does on iOS. `false` when nothing can open it. */
fun openExternalUrl(context: Context, url: String): Boolean = try {
    context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
}

/**
 * Hand [text] to the system share sheet, as iOS's share sheet does. `null`
 * once the sheet is up; otherwise why it could not open.
 */
fun shareText(context: Context, text: String, subject: String? = null): String? = try {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
        if (subject != null) putExtra(Intent.EXTRA_SUBJECT, subject)
    }
    context.startActivity(
        Intent.createChooser(send, AppLocalization.string("Share")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    null
} catch (error: RuntimeException) {
    // Nothing to share with, or a payload larger than the system hands on.
    error.localizedMessage ?: error.toString()
}

/**
 * Hand [file], one of those `res/xml/shared_files.xml` names, to the system
 * share sheet, with [text] beside it for a destination that takes both, as
 * iOS's share sheet takes a receive code's image and its text. `null` once
 * the sheet is up; otherwise why it could not open.
 */
fun shareFile(context: Context, file: File, mimeType: String, text: String? = null, subject: String? = null): String? = try {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        if (text != null) putExtra(Intent.EXTRA_TEXT, text)
        if (subject != null) putExtra(Intent.EXTRA_SUBJECT, subject)
        // The chooser previews and grants what the clip names.
        clipData = ClipData.newRawUri(file.name, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(send, AppLocalization.string("Share")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    null
} catch (error: RuntimeException) {
    // Nothing to share with, or a file outside the shared paths.
    error.localizedMessage ?: error.toString()
}

// ── Address entry ────────────────────────────────────────────────────────

/**
 * An address typed, pasted, scanned or picked from the address book: the
 * field every page that asks for a recipient uses. A scanned code is read by
 * core against [chain], so a payment URI yields its address and a code for
 * another network is refused rather than pasted in. [readScan] reads the
 * whole payment request instead, as the send composer does.
 *
 * The field takes the whole width, and Paste, Scan and Contacts sit under it
 * as buttons of one height, on one line while they fit: Paste filled, the
 * others outlined beside it, as on iOS, where Paste is the system control. A
 * button that cannot be used here — no camera, nothing to pick on [chain] —
 * is disabled rather than gone. [contacts] is `null` where the page offers
 * none: a contact's own address. [ownWallets] are the user's other wallets on
 * [chain], each at the address core gave it, which the send composer's
 * Contacts menu lists under a heading of their own over the contacts.
 */
@Composable
fun AddressEntryRow(
    title: String,
    text: String,
    onTextChange: (String) -> Unit,
    chain: Chain,
    modifier: Modifier = Modifier,
    contacts: List<AddressBookEntry>? = null,
    ownWallets: List<OwnWalletRecipient> = emptyList(),
    isError: Boolean = false,
    supportingText: String? = null,
    readScan: ((String) -> String)? = null,
) {
    val context = LocalContext.current
    var isScanning by remember { mutableStateOf(false) }
    var scanProblem by remember { mutableStateOf<String?>(null) }
    var showsContacts by remember { mutableStateOf(false) }
    val hasCamera = remember { context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
        OutlinedTextField(
            value = text,
            onValueChange = { onTextChange(it.filterNot { c -> c == '\n' || c == '\r' }) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(title) },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            isError = isError,
            supportingText = supportingText?.let { { Text(it) } },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
            verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
        ) {
            AddressEntryButton(Icons.Outlined.ContentPaste, AppLocalization.string("Paste"), isPrimary = true) {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                if (pasted != null) onTextChange(pasted.trim())
            }
            AddressEntryButton(
                Icons.Outlined.QrCodeScanner,
                AppLocalization.string("Scan"),
                spoken = AppLocalization.string("Scan QR Code"),
                enabled = hasCamera,
            ) { isScanning = true }
            if (contacts != null) {
                Box {
                    AddressEntryButton(
                        Icons.Outlined.Contacts,
                        AppLocalization.string("Contacts"),
                        enabled = contacts.isNotEmpty() || ownWallets.isNotEmpty(),
                    ) { showsContacts = true }
                    DropdownMenu(expanded = showsContacts, onDismissRequest = { showsContacts = false }) {
                        val pick = { address: String ->
                            onTextChange(address)
                            showsContacts = false
                        }
                        if (ownWallets.isEmpty()) {
                            contacts.forEach { contact -> AddressEntryMenuItem(contact.name, contact.address, pick) }
                        } else {
                            AddressEntryMenuHeading(AppLocalization.string("Your wallets"))
                            ownWallets.forEach { wallet -> AddressEntryMenuItem(wallet.name, wallet.address, pick) }
                            if (contacts.isNotEmpty()) {
                                HorizontalDivider()
                                AddressEntryMenuHeading(AppLocalization.string("Contacts"))
                                contacts.forEach { contact -> AddressEntryMenuItem(contact.name, contact.address, pick) }
                            }
                        }
                    }
                }
            }
        }
    }
    if (isScanning) {
        QRScannerDialog(
            onDismiss = { isScanning = false },
            onScan = { payload ->
                isScanning = false
                try {
                    onTextChange(readScan?.invoke(payload) ?: readScannedAddress(chain, payload))
                } catch (error: Exception) {
                    scanProblem = userErrorMessage(error)
                }
            },
            onUnavailable = {
                isScanning = false
                scanProblem = AppLocalization.string(
                    "QR scanning is unavailable right now. Check camera permission and try again.",
                )
            },
        )
    }
    scanProblem?.let { problem ->
        AlertDialog(
            onDismissRequest = { scanProblem = null },
            confirmButton = { TextButton(onClick = { scanProblem = null }) { Text(AppLocalization.string("OK")) } },
            title = { Text(AppLocalization.string("Scan QR Code")) },
            text = { Text(problem) },
        )
    }
}

/**
 * A recipient in [AddressEntryRow]'s Contacts menu. The menu is the network's
 * already; the address tells two recipients of one name apart.
 */
@Composable
private fun AddressEntryMenuItem(name: String, address: String, onPick: (String) -> Unit) {
    DropdownMenuItem(
        text = {
            Column {
                Text(name)
                Text(shortAddress(address), style = MaterialTheme.typography.bodySmall, color = secondaryText)
            }
        },
        onClick = { onPick(address) },
    )
}

/** A heading over a group of [AddressEntryRow]'s Contacts menu, at the items' inset. */
@Composable
private fun AddressEntryMenuHeading(title: String) {
    Text(
        title,
        modifier = Modifier.padding(horizontal = SpectraLayout.Space.m, vertical = SpectraLayout.Space.s),
        style = MaterialTheme.typography.labelMedium,
        color = secondaryText,
    )
}

/** One of [AddressEntryRow]'s buttons: an icon and a word, filled for the primary one and outlined otherwise. */
@Composable
private fun AddressEntryButton(
    icon: ImageVector,
    title: String,
    spoken: String? = null,
    isPrimary: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val modifier = if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier
    val padding = PaddingValues(horizontal = SpectraLayout.Space.m, vertical = SpectraLayout.Space.xs)
    val content: @Composable RowScope.() -> Unit = {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        SpectraGap(SpectraLayout.Space.xs)
        Text(title)
    }
    if (isPrimary) {
        Button(onClick = onClick, modifier = modifier, enabled = enabled, contentPadding = padding, content = content)
    } else {
        OutlinedButton(onClick = onClick, modifier = modifier, enabled = enabled, contentPadding = padding, content = content)
    }
}

// ── Secrets ──────────────────────────────────────────────────────────────

/**
 * Marks a node that holds a secret — a password, a passphrase, a seed word
 * or a key, typed or shown — as sensitive data: only an accessibility tool
 * such as TalkBack is given the node and its events, and any other
 * accessibility service never reads it (Android 14, the app's minimum). A masked field needs it
 * too: Compose gives a secure field's node its unmasked text, where a
 * View's password field gives its dots. `FLAG_SECURE` keeps a secret out of
 * screenshots, not out of accessibility services. The mark is the node's
 * own and no child inherits it, so it goes on each node that holds the
 * secret.
 */
fun Modifier.sensitiveData(): Modifier = semantics { isSensitiveData = true }

/**
 * A seed word or secret typed in a field that turns off every keyboard aid
 * that reads or learns what is typed: no suggestions, no autocorrect, no
 * personalised learning. Keyboards treat a password field as incognito.
 * The field is [sensitiveData].
 */
@Composable
fun SecretWordField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    isError: Boolean = false,
    singleLine: Boolean = true,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: () -> Unit = {},
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.sensitiveData(),
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        isError = isError,
        singleLine = singleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(onAny = { onImeAction() }),
    )
}

/**
 * A wallet's password, typed where a step needs it: masked, and with every
 * keyboard aid that learns what is typed turned off. [state] is the
 * caller's, made with `remember { TextFieldState() }` rather than
 * `rememberTextFieldState()`, so the password is never written to the saved
 * instance state; the caller clears it once used. The field is
 * [sensitiveData].
 */
@Composable
fun WalletPasswordField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = AppLocalization.string("Wallet Password"),
    placeholder: String? = null,
    enabled: Boolean = true,
) {
    OutlinedSecureTextField(
        state = state,
        modifier = modifier.fillMaxWidth().sensitiveData(),
        enabled = enabled,
        label = label?.let { { Text(it) } },
        placeholder = placeholder?.let { { Text(it) } },
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
    )
}

// ── Search ───────────────────────────────────────────────────────────────

/**
 * The search field at the top of a page's content, where iOS keeps its
 * `.searchable` bar on screen: typed without capitals or corrections,
 * cleared from its end.
 */
@Composable
fun SpectraSearchField(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(onClick = { onValueChange("") }) {
                    Icon(Icons.Outlined.Close, contentDescription = AppLocalization.string("Clear"))
                }
            }
        } else {
            null
        },
        singleLine = true,
        shape = MaterialTheme.shapes.extraLarge,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            imeAction = ImeAction.Search,
        ),
        keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
    )
}

// ── Rows ─────────────────────────────────────────────────────────────────

/** A row that opens a page: an icon, a title, an optional value and a chevron. */
@Composable
fun SpectraNavigationRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    value: String? = null,
    tint: Color? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .spectraRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tint ?: MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = tint ?: Color.Unspecified)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = secondaryText)
            }
        }
        if (value != null) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = secondaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(
            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A row that ends in its switch; the whole row toggles. */
@Composable
fun SpectraSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .spectraRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = secondaryText)
            }
        }
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

/**
 * A number stepped within [range], as iOS's `Stepper`: its label, then a
 * minus and a plus button. The caller pads it as its row or card does.
 */
@Composable
fun SpectraStepper(
    text: String,
    value: Double,
    range: ClosedFloatingPointRange<Double>,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    step: Double = 1.0,
    enabled: Boolean = true,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
) {
    val contentColor = if (enabled) LocalContentColor.current else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = style, color = contentColor, modifier = Modifier.weight(1f))
        IconButton(
            onClick = { onValueChange((value - step).coerceIn(range)) },
            enabled = enabled && value > range.start,
        ) { Icon(Icons.Outlined.Remove, contentDescription = AppLocalization.string("Decrease")) }
        IconButton(
            onClick = { onValueChange((value + step).coerceIn(range)) },
            enabled = enabled && value < range.endInclusive,
        ) { Icon(Icons.Outlined.Add, contentDescription = AppLocalization.string("Increase")) }
    }
}

/** A small rounded label inside a card: a symbol, a tag, a status. */
@Composable
fun SpectraPill(text: String, modifier: Modifier = Modifier, color: Color? = null) {
    Text(
        text,
        modifier = modifier
            .clip(CircleShape)
            .background(color?.copy(alpha = 0.16f) ?: MaterialTheme.colorScheme.surfaceContainerHighest)
            .padding(horizontal = SpectraLayout.Space.s, vertical = SpectraLayout.Space.xs),
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        color = color ?: secondaryText,
        maxLines = 1,
    )
}

/** A page's tags in a row that scrolls sideways when they outrun the card. */
@Composable
fun SpectraTagRow(titles: List<String>, color: Color) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xs),
    ) {
        titles.forEach { SpectraPill(it, color = color) }
    }
}

/** What core warns of in a reviewed transaction, one line each. */
@Composable
fun ReviewWarnings(artifact: SendArtifact) {
    artifact.reviewWarningMessages.forEach { reason ->
        Row(horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = SpectraColors.semantic.warning, modifier = Modifier.size(20.dp))
            Text(reason, style = MaterialTheme.typography.bodyMedium, color = SpectraColors.semantic.warning)
        }
    }
}

// ── Chain pickers ────────────────────────────────────────────────────────

/** One chain as the chain pickers draw it, projected once from its catalog row. */
data class ChainSelectionDescriptor(
    val chain: Chain,
    val title: String,
    /** The chain's native symbol. */
    val symbol: String,
    val artworkName: String?,
    val color: Color,
    /** In `listChainTags()` order, from core. */
    val tags: List<ChainTag>,
    val popularRank: Int,
) {
    val isTestnet: Boolean get() = ChainTag.TESTNET in tags

    /** The tags as one line under the chain's name. */
    val tagLine: String get() = tags.joinToString(" · ") { it.title }

    /** Core's match — name, symbol, keywords, tags — or what its tags are called in the reader's language. */
    fun matches(query: String): Boolean =
        chainMatchesSearch(chain, query) ||
            tags.any { it.title.contains(query, ignoreCase = true) }

    companion object {
        fun of(chain: Chain): ChainSelectionDescriptor? {
            val entry = chain.entry ?: return null
            return ChainSelectionDescriptor(
                chain = chain,
                title = entry.name,
                symbol = entry.coinSymbol,
                artworkName = entry.artworkName,
                color = entry.color.color,
                tags = entry.tags,
                popularRank = entry.popularRank.toInt(),
            )
        }

        /**
         * [chains] in the catalog's popular order. A testnet shares its
         * mainnet's rank, so catalog order breaks the tie and it follows.
         */
        fun popularOrder(chains: List<Chain> = ChainCatalog.all): List<ChainSelectionDescriptor> =
            chains.withIndex()
                .mapNotNull { (index, chain) -> of(chain)?.let { index to it } }
                .sortedWith(compareBy({ it.second.popularRank }, { it.first }))
                .map { it.second }
    }
}

/** How the chain picker orders its rows. */
enum class ChainPickerOrder { POPULAR, NAME }

/** Which rows the chain picker shows: all, or one tag's. */
data class ChainPickerFilter(val tag: ChainTag?) {
    val title: String get() = tag?.title ?: AppLocalization.string("All")

    companion object {
        val ALL = ChainPickerFilter(null)
    }
}

/**
 * The rows a picker shows. Test networks appear while the picker shows them,
 * each after its mainnet — or when a search finds nothing else: a test
 * network asked for by name is the answer, not "No Results".
 */
fun List<ChainSelectionDescriptor>.picked(
    filter: ChainPickerFilter,
    query: String,
    order: ChainPickerOrder,
    showsTestNetworks: Boolean,
): List<ChainSelectionDescriptor> {
    fun matching(showsTests: Boolean) = filter { row ->
        if (row.isTestnet && !showsTests) return@filter false
        if (query.isNotEmpty() && !row.matches(query)) return@filter false
        filter.tag == null || filter.tag in row.tags
    }
    val rows = matching(showsTestNetworks)
    val shown = if (rows.isEmpty() && !showsTestNetworks && query.isNotEmpty()) matching(true) else rows
    return when (order) {
        ChainPickerOrder.POPULAR -> shown
        ChainPickerOrder.NAME -> shown.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    }
}

/** One chain in a picker: badge, name, tags, gas token and a trailing mark. */
@Composable
fun ChainSelectionRow(
    descriptor: ChainSelectionDescriptor,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    disclosure: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick).spectraRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
    ) {
        CoinBadge(descriptor.artworkName, descriptor.symbol, descriptor.color, size = 36.dp, kind = BadgeKind.CHAIN)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            Text(
                descriptor.title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(descriptor.tagLine, style = MaterialTheme.typography.bodySmall, color = secondaryText, maxLines = 1)
        }
        SpectraPill(descriptor.symbol)
        if (disclosure) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (isSelected) {
            Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        } else {
            Spacer(Modifier.size(24.dp))
        }
    }
}
