package com.precipite.spectra.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.precipite.spectra.app.LocalAppState
import com.precipite.spectra.app.LocalNavigator
import com.precipite.spectra.app.Routes
import com.precipite.spectra.components.SourceFilter
import com.precipite.spectra.components.SourceLabel
import com.precipite.spectra.components.SpectraCard
import com.precipite.spectra.components.SpectraEmptyStateCard
import com.precipite.spectra.components.SpectraLayout
import com.precipite.spectra.components.SpectraLazyPage
import com.precipite.spectra.components.SpectraLoadingRow
import com.precipite.spectra.components.SpectraSearchField
import com.precipite.spectra.components.SpectraSwitchRow
import com.precipite.spectra.components.pageItem
import com.precipite.spectra.components.secondaryText
import com.precipite.spectra.components.spectraRowPadding
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.ChainCatalog
import com.precipite.spectra.models.CoreReferenceTables
import com.precipite.spectra.models.displayName
import com.precipite.spectra.models.userErrorMessage
import kotlinx.coroutines.CancellationException
import uniffi.spectra_core.AppSettingUpdate
import uniffi.spectra_core.Chain
import uniffi.spectra_core.EndpointDirectoryEntry
import uniffi.spectra_core.chainMatchesSearch
import uniffi.spectra_core.endpointCapabilityId

/**
 * Every endpoint Spectra asks, by network: the catalog's and the user's,
 * searched by network or address. A custom endpoint can be edited or removed
 * from its menu; a built-in one is the catalog's. Opened for [chain], from a
 * notice about that network's reads, it lists that network alone.
 */
@Composable
internal fun EndpointCatalogSettingsPage(chain: Chain? = null) {
    val app = LocalAppState.current
    val navigator = LocalNavigator.current
    // `null` until core's directory is first read.
    var entries by remember { mutableStateOf<List<EndpointDirectoryEntry>?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var sourceFilter by rememberSaveable { mutableStateOf(SourceFilter.ALL) }
    var searchText by rememberSaveable { mutableStateOf("") }
    val customEndpoints = app.appSettings.customEndpoints
    val onlyMine = app.appSettings.customEndpointsOnly
    LaunchedEffect(customEndpoints) {
        try {
            entries = app.bridge.ready().endpointDirectory()
            loadError = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            loadError = userErrorMessage(error)
        }
    }

    val directory = entries.orEmpty()
    val query = searchText.trim()
    /** Each mainnet with its testnets, as the catalog groups them. */
    fun networks(section: Chain): Set<Chain> = CoreReferenceTables.endpointGroups(section).map { it.chainId }.toSet() + section
    /**
     * A section's entries the filter keeps: all of them when the search names
     * its network, as the chain pickers match one, else those whose address
     * holds the search.
     */
    fun visibleEntries(section: Chain): List<EndpointDirectoryEntry> {
        val chains = networks(section)
        val named = query.isEmpty() || chains.any { chainMatchesSearch(it, query) }
        return directory.filter { entry ->
            entry.record.chainId in chains &&
                sourceFilter.admits(entry.isBuiltIn) &&
                (named || entry.record.endpoint.contains(query, ignoreCase = true))
        }
    }
    val sections = ChainCatalog.mainnets
        .filter { section -> chain == null || chain in networks(section) }
        .mapNotNull { section -> visibleEntries(section).takeIf { it.isNotEmpty() }?.let { section to it } }

    SpectraLazyPage(
        title = AppLocalization.string("endpoints.navigationTitle"),
        actions = {
            IconButton(onClick = {
                (chain?.takeIf { it in endpointNetworks } ?: endpointNetworks.firstOrNull())?.let { navigator.push(Routes.AddCustomEndpoint(it)) }
            }) {
                Icon(Icons.Outlined.Add, contentDescription = AppLocalization.string("endpoints.addEndpointTitle"))
            }
            SourceFilterMenu(sourceFilter, onSelect = { sourceFilter = it })
        },
    ) {
        pageItem { SpectraSearchField(searchText, { searchText = it }, AppLocalization.string("Search network or endpoint")) }
        loadError?.let { error -> pageItem { FormSection { row { FormErrorRow(error) } } } }
        if (entries == null && loadError == null) {
            pageItem { SpectraCard { SpectraLoadingRow(AppLocalization.string("Loading"), Modifier.padding(SpectraLayout.cardPadding)) } }
        } else if (entries != null && sections.isEmpty()) {
            pageItem {
                if (query.isEmpty()) {
                    SpectraEmptyStateCard(
                        title = AppLocalization.string("No Endpoints"),
                        message = AppLocalization.string(
                            if (sourceFilter == SourceFilter.CUSTOM) {
                                "Endpoints you add are listed here."
                            } else {
                                "No endpoints match the selected filter."
                            },
                        ),
                        icon = Icons.Outlined.FilterList,
                    )
                } else {
                    SpectraEmptyStateCard(
                        title = AppLocalization.format("No Results for “%@”", query),
                        message = AppLocalization.string("Check the spelling or try a new search."),
                        icon = Icons.Outlined.Search,
                    )
                }
            }
        }
        sections.forEach { (section, rows) ->
            pageItem(key = section) {
                FormSection(title = section.displayName) {
                    val groups = CoreReferenceTables.endpointGroups(section)
                    if (groups.size > 1) {
                        groups.forEach { group ->
                            val groupRows = rows.filter { it.record.chainId == group.chainId }
                            if (groupRows.isNotEmpty()) {
                                row {
                                    Text(
                                        group.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.spectraRowPadding(),
                                    )
                                }
                                groupRows.forEach { entry -> row { EndpointRow(entry) } }
                                if (offersOnlyMine(group.chainId, directory, onlyMine)) row { OnlyMineToggle(group.chainId) }
                            }
                        }
                    } else {
                        rows.forEach { entry -> row { EndpointRow(entry) } }
                        if (offersOnlyMine(section, directory, onlyMine)) row { OnlyMineToggle(section) }
                    }
                }
            }
        }
    }
}

/**
 * Only the user's endpoints on one network: offered once there is one to
 * use, since with none the network would have nothing to ask — or while it
 * is on, so it can be turned off.
 */
private fun offersOnlyMine(chain: Chain, entries: List<EndpointDirectoryEntry>, onlyMine: List<Chain>): Boolean =
    chain in onlyMine || entries.any { !it.isBuiltIn && it.record.chainId == chain }

@Composable
private fun OnlyMineToggle(chain: Chain) {
    val app = LocalAppState.current
    SpectraSwitchRow(
        title = AppLocalization.string("Use only my endpoints"),
        checked = chain in app.appSettings.customEndpointsOnly,
        onCheckedChange = { app.updateSetting(AppSettingUpdate.CustomEndpointsOnly(chain, it)) },
    )
}

/** An endpoint: its URL, its API and what it serves, and where it came from. */
@Composable
private fun EndpointRow(entry: EndpointDirectoryEntry) {
    val app = LocalAppState.current
    val navigator = LocalNavigator.current
    var isShowingMenu by remember { mutableStateOf(false) }
    val tags = listOf(entry.apiName) + entry.record.capabilities.map {
        AppLocalization.string("endpointCapability.${endpointCapabilityId(it)}")
    }
    Row(
        modifier = Modifier.spectraRowPadding(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
    ) {
        SelectionContainer(Modifier.weight(1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(SpectraLayout.Space.xxs)) {
                Text(entry.record.endpoint, style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace), maxLines = 3)
                Text(tags.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = secondaryText)
                SourceLabel(entry.isBuiltIn)
            }
        }
        if (!entry.isBuiltIn) {
            Box {
                IconButton(onClick = { isShowingMenu = true }) {
                    Icon(Icons.Outlined.MoreVert, contentDescription = AppLocalization.string("Actions"))
                }
                DropdownMenu(expanded = isShowingMenu, onDismissRequest = { isShowingMenu = false }) {
                    DropdownMenuItem(
                        text = { Text(AppLocalization.string("Edit")) },
                        leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
                        onClick = {
                            isShowingMenu = false
                            navigator.push(SettingsRoute.EditEndpoint(entry))
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(AppLocalization.string("Remove"), color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            isShowingMenu = false
                            app.updateSetting(AppSettingUpdate.RemoveCustomEndpoint(entry.record.chainId, entry.record.endpoint))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceFilterMenu(selected: SourceFilter, onSelect: (SourceFilter) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val isFiltered = selected != SourceFilter.ALL
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(
                if (isFiltered) Icons.Filled.FilterList else Icons.Outlined.FilterList,
                contentDescription = AppLocalization.string("Filters"),
                tint = if (isFiltered) MaterialTheme.colorScheme.primary else LocalContentColor.current,
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            MenuHeader(AppLocalization.string("Source"))
            SourceFilter.entries.forEach { filter ->
                CheckedMenuItem(filter.title, selected == filter) {
                    onSelect(filter)
                    expanded = false
                }
            }
        }
    }
}
