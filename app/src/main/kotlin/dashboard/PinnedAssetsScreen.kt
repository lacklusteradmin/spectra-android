package com.precipite.spectra.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.components.CoinBadge
import com.precipite.spectra.components.SpectraEmptyStateCard
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraPage
import com.precipite.spectra.components.SpectraRowGroup
import com.precipite.spectra.components.SpectraSearchField
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.AssetPresentationCatalog
import uniffi.spectra_core.DashboardPinOption

/**
 * The assets Home's Assets list leads with: the pins in their order, dragged
 * into another or removed, and a search of every asset to pin one more.
 */
@Composable
internal fun PinnedAssetsScreen() {
    val app = LocalAppState.current
    var searchText by rememberSaveable { mutableStateOf("") }
    var isConfirmingReset by rememberSaveable { mutableStateOf(false) }
    val query = searchText.trim()
    val pins = app.dashboardPins
    SpectraPage(
        title = AppLocalization.string("Pinned Assets"),
        actions = {
            TextButton(onClick = { isConfirmingReset = true }) { Text(AppLocalization.string("Reset")) }
        },
    ) {
        SpectraSearchField(searchText, { searchText = it }, AppLocalization.string("Search assets"))
        if (query.isEmpty()) {
            PinnedRows(
                pinned = pins.pinned,
                onMove = { tokenId, before -> app.moveDashboardAssetPin(tokenId, before) },
                onUnpin = { app.setDashboardAssetPinned(false, it) },
            )
        } else {
            // In an order pinning does not change, so a row stays under the
            // finger: a tap pins it, or unpins a ticked one.
            val results = pins.options.filter { it.matches(query) }
            if (results.isEmpty()) {
                SpectraEmptyStateCard(
                    title = AppLocalization.format("No Results for “%@”", query),
                    message = AppLocalization.string("Check the spelling or try a new search."),
                    icon = Icons.Outlined.Search,
                )
            } else {
                SpectraRowGroup(items = results) { option ->
                    ResultRow(option) { app.setDashboardAssetPinned(!option.isPinned, option.tokenId) }
                }
            }
        }
    }
    if (isConfirmingReset) {
        AlertDialog(
            onDismissRequest = { isConfirmingReset = false },
            title = { Text(AppLocalization.string("Pin only the default assets again?")) },
            confirmButton = {
                TextButton(onClick = {
                    isConfirmingReset = false
                    app.resetPinnedDashboardAssets()
                }) {
                    Text(AppLocalization.string("Reset Pins"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { isConfirmingReset = false }) { Text(AppLocalization.string("Cancel")) }
            },
        )
    }
}

/**
 * The pins, dragged by their handles into a new order. The rows drawn are
 * core's order, or the one a drag is making until core's arrives, so a row
 * does not spring back in between; `onMove` names the pin that moved and the
 * one it now sits before.
 */
@Composable
private fun PinnedRows(
    pinned: List<DashboardPinOption>,
    onMove: (tokenId: String, before: String?) -> Unit,
    onUnpin: (tokenId: String) -> Unit,
) {
    if (pinned.isEmpty()) {
        SpectraEmptyStateCard(
            title = AppLocalization.string("No pinned assets"),
            message = AppLocalization.string("Search for an asset to pin it."),
            icon = Icons.Outlined.PushPin,
        )
        return
    }
    val latest by rememberUpdatedState(pinned)
    val move by rememberUpdatedState(onMove)
    var order by remember { mutableStateOf(pinned) }
    var dragged by remember { mutableStateOf<String?>(null) }
    var offset by remember { mutableFloatStateOf(0f) }
    val heights = remember { mutableStateMapOf<String, Int>() }
    val dividerPx = with(LocalDensity.current) { DividerDefaults.Thickness.toPx() }
    LaunchedEffect(pinned) { if (dragged == null) order = pinned }

    fun reorder(from: Int, to: Int) {
        order = order.toMutableList().apply { add(to, removeAt(from)) }
    }
    fun commit(tokenId: String) {
        val ids = order.map { it.tokenId }
        if (ids != latest.map { it.tokenId }) move(tokenId, ids.getOrNull(ids.indexOf(tokenId) + 1))
    }
    // The dragged row trades places with a neighbour once it is past half of it.
    fun follow() {
        val index = order.indexOfFirst { it.tokenId == dragged }
        if (index < 0) return
        val next = order.getOrNull(index + 1)?.let { heights[it.tokenId] }?.plus(dividerPx)
        val previous = order.getOrNull(index - 1)?.let { heights[it.tokenId] }?.plus(dividerPx)
        if (next != null && offset > next / 2) {
            reorder(index, index + 1)
            offset -= next
        } else if (previous != null && offset < -previous / 2) {
            reorder(index, index - 1)
            offset += previous
        }
    }
    fun drop() {
        val tokenId = dragged ?: return
        dragged = null
        offset = 0f
        commit(tokenId)
    }

    Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s)) {
        SpectraRowGroup(items = order) { option ->
            val index = order.indexOfFirst { it.tokenId == option.tokenId }
            val isDragged = option.tokenId == dragged
            // The group composes rows by position, so after a swap this
            // handle draws the neighbour while the drag goes on. Keyed on the
            // row, the gesture would restart and drop the drag; it reads which
            // row it holds when the drag starts instead.
            val tokenId by rememberUpdatedState(option.tokenId)
            val moveUp = AppLocalization.string("Move Up")
            val moveDown = AppLocalization.string("Move Down")
            PinnedRow(
                option = option,
                modifier = Modifier
                    .onSizeChanged { heights[option.tokenId] = it.height }
                    .zIndex(if (isDragged) 1f else 0f)
                    .graphicsLayer {
                        translationY = if (isDragged) offset else 0f
                        shadowElevation = if (isDragged) 6.dp.toPx() else 0f
                    }
                    .background(if (isDragged) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                    .semantics {
                        customActions = listOfNotNull(
                            CustomAccessibilityAction(moveUp) {
                                reorder(index, index - 1)
                                commit(option.tokenId)
                                true
                            }.takeIf { index > 0 },
                            CustomAccessibilityAction(moveDown) {
                                reorder(index, index + 1)
                                commit(option.tokenId)
                                true
                            }.takeIf { index < order.lastIndex },
                        )
                    },
                handle = Modifier.pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = {
                            dragged = tokenId
                            offset = 0f
                        },
                        onDragEnd = { drop() },
                        onDragCancel = { drop() },
                    ) { change, amount ->
                        change.consume()
                        offset += amount.y
                        follow()
                    }
                },
                onUnpin = { onUnpin(option.tokenId) },
            )
        }
        Text(
            AppLocalization.string("Pinned assets lead the Assets list in this order and are never hidden as small balances."),
            style = MaterialTheme.typography.bodySmall,
            color = secondaryText,
            modifier = Modifier.padding(horizontal = SpectraLayout.rowHorizontal),
        )
    }
}

@Composable
private fun PinnedRow(option: DashboardPinOption, modifier: Modifier, handle: Modifier, onUnpin: () -> Unit) {
    Row(
        modifier = modifier.spectraRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
    ) {
        PinOptionLabel(option, Modifier.weight(1f))
        IconButton(onClick = onUnpin) {
            Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = AppLocalization.string("Unpin"), tint = secondaryText)
        }
        Box(modifier = handle.size(40.dp), contentAlignment = Alignment.Center) {
            Icon(Icons.Outlined.DragHandle, contentDescription = null, tint = secondaryText)
        }
    }
}

@Composable
private fun ResultRow(option: DashboardPinOption, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .toggleable(value = option.isPinned, role = Role.Checkbox, onValueChange = { onToggle() })
            .spectraRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
    ) {
        PinOptionLabel(option, Modifier.weight(1f))
        Icon(
            if (option.isPinned) Icons.Outlined.CheckCircle else Icons.Outlined.AddCircleOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

/** The badge, the name, and the symbol with where a custom token lives. */
@Composable
private fun PinOptionLabel(option: DashboardPinOption, modifier: Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.m),
    ) {
        CoinBadge(artworkName = option.artworkName, fallbackText = option.symbol, color = option.color, size = 34.dp)
        Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
            Text(option.name, style = MaterialTheme.typography.bodyLarge)
            Text(option.subtitleText, style = MaterialTheme.typography.bodySmall, color = secondaryText)
        }
    }
}

/** The catalog colour of the deployment a pin option names. */
val DashboardPinOption.color: Color get() = AssetPresentationCatalog.color(deploymentId)

/** The symbol, and where a custom token lives; a catalog asset's pin covers every network, so it names none. */
private val DashboardPinOption.subtitleText: String
    get() = subtitle?.let { AppLocalization.format("dashboard.pinnedAsset.symbolSubtitle", symbol, it) } ?: symbol

/** Whether a search finds it, by symbol, name or where a custom token lives. */
private fun DashboardPinOption.matches(query: String): Boolean =
    symbol.contains(query, ignoreCase = true) ||
        name.contains(query, ignoreCase = true) ||
        subtitle?.contains(query, ignoreCase = true) == true
