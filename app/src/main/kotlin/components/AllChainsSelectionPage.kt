package com.precipite.spectra.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.precipite.spectra.models.AppLocalization
import com.precipite.spectra.models.chainTagPickerOrder
import uniffi.spectra_core.Chain
import uniffi.spectra_core.ChainTag

/**
 * Every chain in one list, ordered by popularity or name and narrowed by a
 * tag filter and a search: iOS's `AllChainsSelectionView`. Test networks join
 * the list from the app bar's menu, beside the sort: an option for the few
 * who want them, not a card every user reads past.
 *
 * The caller passes [descriptors] in popular order and keeps the search
 * [query], so a page drawn in place of the one that asked keeps it; [onBack]
 * is that page's way back. [selectedChains] are checked; with [disclosure]
 * every row ends in a chevron instead, for a list whose choice opens a page.
 * [footer] sits under the list. Built lazily: the catalog runs to hundreds
 * of rows.
 */
@Composable
fun AllChainsSelectionPage(
    title: String,
    descriptors: List<ChainSelectionDescriptor>,
    query: String,
    onQueryChange: (String) -> Unit,
    onPick: (Chain) -> Unit,
    modifier: Modifier = Modifier,
    selectedChains: Set<Chain> = emptySet(),
    disclosure: Boolean = false,
    onBack: (() -> Unit)? = rememberBackAction(),
    footer: (@Composable () -> Unit)? = null,
) {
    var order by rememberSaveable { mutableStateOf(ChainPickerOrder.POPULAR) }
    var filterTag by rememberSaveable { mutableStateOf<ChainTag?>(null) }
    var showsTestNetworks by rememberSaveable { mutableStateOf(false) }
    var isShowingMenu by remember { mutableStateOf(false) }
    val filter = ChainPickerFilter(filterTag)
    val trimmedQuery = query.trim()
    val rows = descriptors.picked(filter, trimmedQuery, order, showsTestNetworks)
    // "All", then every tag some row carries. Test networks are the menu's
    // switch, not a filter.
    val filters = remember(descriptors) {
        listOf(ChainPickerFilter.ALL) + chainTagPickerOrder
            .filter { tag -> tag != ChainTag.TESTNET && descriptors.any { tag in it.tags } }
            .map { ChainPickerFilter(it) }
    }
    SpectraLazyPage(
        title = title,
        modifier = modifier,
        onBack = onBack,
        actions = {
            Box {
                IconButton(onClick = { isShowingMenu = true }) {
                    Icon(Icons.Outlined.FilterList, contentDescription = AppLocalization.string("Sort and Filter"))
                }
                DropdownMenu(expanded = isShowingMenu, onDismissRequest = { isShowingMenu = false }) {
                    Text(
                        AppLocalization.string("Sort"),
                        style = MaterialTheme.typography.labelMedium,
                        color = secondaryText,
                        modifier = Modifier.padding(horizontal = SpectraLayout.Space.l, vertical = SpectraLayout.Space.xs),
                    )
                    SortItem(AppLocalization.string("Popular"), Icons.Outlined.Whatshot, order == ChainPickerOrder.POPULAR) {
                        order = ChainPickerOrder.POPULAR
                        isShowingMenu = false
                    }
                    SortItem(AppLocalization.string("Name"), Icons.AutoMirrored.Outlined.Sort, order == ChainPickerOrder.NAME) {
                        order = ChainPickerOrder.NAME
                        isShowingMenu = false
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(AppLocalization.string("Show test networks")) },
                        onClick = { showsTestNetworks = !showsTestNetworks },
                        leadingIcon = {
                            Icon(
                                if (showsTestNetworks) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                contentDescription = null,
                            )
                        },
                    )
                }
            }
        },
    ) {
        pageItem { SpectraSearchField(query, onQueryChange, AppLocalization.string("import_flow.search_chains")) }
        pageItem {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(SpectraLayout.Space.s),
                contentPadding = PaddingValues(horizontal = SpectraLayout.Space.xxs),
            ) {
                items(filters, key = { it.tag?.name ?: "all" }) { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { filterTag = item.tag },
                        label = {
                            Text(item.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                        },
                    )
                }
            }
        }
        when {
            rows.isNotEmpty() -> lazyRowGroup(rows, key = { it.chain }) { descriptor ->
                ChainSelectionRow(
                    descriptor = descriptor,
                    isSelected = descriptor.chain in selectedChains,
                    onClick = { onPick(descriptor.chain) },
                    disclosure = disclosure,
                )
            }
            trimmedQuery.isNotEmpty() -> pageItem {
                SpectraEmptyStateCard(
                    title = AppLocalization.format("No Results for “%@”", trimmedQuery),
                    message = AppLocalization.string("Check the spelling or try a new search."),
                    icon = Icons.Outlined.Search,
                )
            }
            else -> pageItem {
                SpectraEmptyStateCard(
                    title = AppLocalization.string("import_flow.no_chains_selected"),
                    message = "",
                    icon = Icons.Outlined.CheckCircle,
                )
            }
        }
        if (footer != null) pageItem { footer() }
    }
}

@Composable
private fun SortItem(title: String, icon: ImageVector, isSelected: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(title) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        trailingIcon = if (isSelected) {
            { Icon(Icons.Outlined.Check, contentDescription = AppLocalization.string("Selected"), tint = MaterialTheme.colorScheme.primary) }
        } else {
            null
        },
        onClick = onClick,
    )
}
