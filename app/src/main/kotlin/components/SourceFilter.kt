package com.precipite.spectra.components

import androidx.compose.runtime.Composable
import com.precipite.spectra.models.AppLocalization

/**
 * Which entries a catalog list shows by where they came from: the ones that
 * ship with Spectra or the user's own. The known tokens and the endpoints
 * filter by it.
 */
enum class SourceFilter(private val key: String) {
    ALL("All"),
    BUILT_IN("Built-In"),
    CUSTOM("Custom"),
    ;

    val title: String get() = AppLocalization.string(key)

    fun admits(isBuiltIn: Boolean): Boolean = when (this) {
        ALL -> true
        BUILT_IN -> isBuiltIn
        CUSTOM -> !isBuiltIn
    }
}

/** Whether an entry ships with Spectra or was added by the user, as a pill. */
@Composable
fun SourceLabel(isBuiltIn: Boolean) {
    SpectraPill((if (isBuiltIn) SourceFilter.BUILT_IN else SourceFilter.CUSTOM).title)
}
