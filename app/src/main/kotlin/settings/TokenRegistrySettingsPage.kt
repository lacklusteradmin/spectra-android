package com.precipite.spectra.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.app.Routes
import com.precipite.spectra.components.SourceFilter
import com.precipite.spectra.components.SpectraEmptyStateCard
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraLazyPage
import com.precipite.spectra.components.SpectraSearchField
import com.precipite.spectra.components.lazyRowGroup
import com.precipite.spectra.components.pageItem
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.ChainCatalog
import com.precipite.spectra.models.displayName
import com.precipite.spectra.models.title
import com.precipite.spectra.models.tokenTagFilterOrder
import uniffi.spectra_core.Chain
import uniffi.spectra_core.KnownToken
import uniffi.spectra_core.TokenTag

/** Every token the wallet knows — the catalog's and the user's — searchable and filtered. */
@Composable
internal fun TokenRegistrySettingsPage() {
    val tokens = LocalAppState.current.tokenPreferences
    val navigator = LocalNavigator.current
    var searchText by rememberSaveable { mutableStateOf("") }
    // `null` includes every chain.
    var chainFilter by rememberSaveable { mutableStateOf<Chain?>(null) }
    var sourceFilter by rememberSaveable { mutableStateOf(SourceFilter.ALL) }
    var tagFilter by rememberSaveable { mutableStateOf<TokenTag?>(null) }
    val known = tokens.tokens
    val shown = remember(known, chainFilter, sourceFilter, tagFilter, searchText) {
        filteredTokens(known, chainFilter, sourceFilter, tagFilter, searchText)
    }
    SpectraLazyPage(
        title = AppLocalization.string("Known Tokens"),
        actions = {
            FilterMenu(
                chainFilter = chainFilter,
                sourceFilter = sourceFilter,
                tagFilter = tagFilter,
                onChainFilter = { chainFilter = it },
                onSourceFilter = { sourceFilter = it },
                onTagFilter = { tagFilter = it },
            )
            IconButton(onClick = { navigator.push(SettingsRoute.TokenForm()) }) {
                Icon(Icons.Outlined.Add, contentDescription = AppLocalization.string("New Token"))
            }
        },
    ) {
        pageItem {
            SpectraSearchField(searchText, { searchText = it }, AppLocalization.string("Search name, symbol, chain, or address"))
        }
        tokens.error?.let { error ->
            pageItem { DismissibleErrorNotice(error, onDismiss = { tokens.error = null }) }
        }
        when {
            shown.isNotEmpty() -> lazyRowGroup(shown, key = { it.tokenId }) { token ->
                KnownTokenRow(
                    token,
                    modifier = Modifier.clickable(role = Role.Button) { navigator.push(Routes.TokenDetail(token.tokenId)) },
                )
            }
            known.isEmpty() -> pageItem {
                Box(Modifier.fillMaxWidth().padding(vertical = SpectraLayout.Space.xl), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            searchText.isBlank() -> pageItem {
                SpectraEmptyStateCard(
                    title = AppLocalization.string("No matching tokens."),
                    message = AppLocalization.string("No known tokens match the selected filters."),
                    icon = Icons.Outlined.FilterList,
                )
            }
            else -> pageItem {
                UnavailableContent(
                    title = AppLocalization.string("No matches found"),
                    icon = Icons.Outlined.SearchOff,
                    message = AppLocalization.string("Try a different filter or search term."),
                )
            }
        }
    }
}

@Composable
private fun FilterMenu(
    chainFilter: Chain?,
    sourceFilter: SourceFilter,
    tagFilter: TokenTag?,
    onChainFilter: (Chain?) -> Unit,
    onSourceFilter: (SourceFilter) -> Unit,
    onTagFilter: (TokenTag?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val isFiltered = chainFilter != null || sourceFilter != SourceFilter.ALL || tagFilter != null
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                if (isFiltered) Icons.Filled.FilterList else Icons.Outlined.FilterList,
                contentDescription = AppLocalization.string("Filters"),
                tint = if (isFiltered) MaterialTheme.colorScheme.primary else androidx.compose.material3.LocalContentColor.current,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MenuHeader(AppLocalization.string("Network"))
            // Every network's own coin is a known token, so every network is an option.
            (listOf<Chain?>(null) + ChainCatalog.all).forEach { chain ->
                CheckedMenuItem(chain?.displayName ?: AppLocalization.string("All"), chainFilter == chain) {
                    onChainFilter(chain)
                    expanded = false
                }
            }
            HorizontalDivider()
            MenuHeader(AppLocalization.string("Source"))
            SourceFilter.entries.forEach { filter ->
                CheckedMenuItem(filter.title, sourceFilter == filter) {
                    onSourceFilter(filter)
                    expanded = false
                }
            }
            HorizontalDivider()
            MenuHeader(AppLocalization.string("Tag"))
            (listOf<TokenTag?>(null) + tokenTagFilterOrder).forEach { tag ->
                CheckedMenuItem(tag?.title ?: AppLocalization.string("All"), tagFilter == tag) {
                    onTagFilter(tag)
                    expanded = false
                }
            }
            if (isFiltered) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text(AppLocalization.string("Clear Filters")) },
                    onClick = {
                        onChainFilter(null)
                        onSourceFilter(SourceFilter.ALL)
                        onTagFilter(null)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun MenuHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = secondaryText,
        modifier = Modifier.padding(horizontal = SpectraLayout.Space.l, vertical = SpectraLayout.Space.xs),
    )
}

@Composable
internal fun CheckedMenuItem(title: String, isChecked: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(title) },
        onClick = onClick,
        trailingIcon = if (isChecked) {
            { Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
    )
}

/** Core's list, in core's order, narrowed by the filters and the search. */
private fun filteredTokens(
    known: List<KnownToken>,
    chainFilter: Chain?,
    sourceFilter: SourceFilter,
    tagFilter: TokenTag?,
    searchText: String,
): List<KnownToken> {
    val query = searchText.trim().lowercase()
    return known.filter { token ->
        if (chainFilter != null && token.deployments.none { it.chainId == chainFilter }) return@filter false
        if (!sourceFilter.admits(token.isBuiltIn)) return@filter false
        if (tagFilter != null && tagFilter !in token.tags) return@filter false
        if (query.isEmpty()) return@filter true
        val haystack = (
            listOf(token.symbol, token.name, token.coingeckoId, token.coinpaprikaId) + token.deployments.flatMap { entry ->
                listOf(entry.chainId.displayName, entry.tokenStandard?.displayName ?: "", entry.contract)
            }
            ).joinToString(" ").lowercase()
        haystack.contains(query)
    }
}
